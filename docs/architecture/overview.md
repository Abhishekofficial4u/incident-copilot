# Architecture overview

Incident Copilot has two halves: **demo services** that behave like a small real e-commerce
system and can be broken on purpose, and the **copilot** that watches them and diagnoses
failures. Week 1 builds the first two demo services; the rest is planned.

## Target system (C4 level 1: context)

```mermaid
flowchart LR
    engineer([On-call engineer])
    subgraph copilot[Incident Copilot]
        direction TB
        detect[Detection]
        rca[AI root-cause agent]
    end
    demo[Demo services]
    github[GitHub]
    slack[Slack]
    jira[Jira]
    bedrock[Amazon Bedrock]

    demo -- telemetry --> copilot
    github -- deploy events --> copilot
    copilot -- root-cause report --> slack
    copilot -- tickets, postmortems --> jira
    rca -- LLM calls --> bedrock
    engineer -- reads, approves --> slack
```

## Target containers (C4 level 2)

```mermaid
flowchart TB
    subgraph demo[Demo services]
        order[order-svc]
        inventory[inventory-svc]
        payment[payment-svc]
        notify[notify-svc]
    end
    chaos[chaos-svc]
    otel[OpenTelemetry Collector]
    kafka[(Kafka / Redpanda)]
    flink[stream-detector<br/>Flink]
    ml[ml-svc<br/>Python]
    ch[(ClickHouse)]
    tracker[change-tracker]
    incident[incident-svc + correlation-svc]
    ora[(Oracle Database 23ai)]
    agent[rca-agent<br/>Spring AI + Bedrock]
    out[notify-gateway: Slack, Jira<br/>web dashboard]

    chaos -. breaks .-> demo
    demo --> otel --> kafka
    kafka --> ch
    kafka --> flink --> kafka
    kafka --> ml
    tracker --> kafka
    tracker --> ora
    kafka --> incident --> ora
    incident --> agent
    agent -. read-only tools .-> ch
    agent -. read-only tools .-> ora
    agent --> out
```

Why this shape: see [ADR-001](adr/ADR-001-kafka-event-backbone.md) (Kafka in the middle),
[ADR-002](adr/ADR-002-clickhouse-and-oracle.md) (two stores),
[ADR-003](adr/ADR-003-statistics-first-llm-second.md) (cheap detection, LLM only to explain) and
[ADR-004](adr/ADR-004-read-only-agent-tools.md) (agent cannot change production).

## What exists today (week 2)

```mermaid
flowchart LR
    client([curl / Swagger UI / smoke test / k6])
    order[order-svc :8081]
    inventory[inventory-svc :8082]
    payment[payment-svc :8083]
    notify[notify-svc :8084]
    pg[(Postgres :5432<br/>db per service)]
    rp[(Redpanda :19092<br/>orders.events, orders.events.DLT)]
    otel[OTel Collector :4318]
    jaeger[Jaeger :16686]

    client -- "POST /api/v1/orders" --> order
    order -- "1 reserve stock<br/>1s connect, 2s read" --> inventory
    order -- "2 charge<br/>1s connect, 3s read" --> payment
    order -- "3 OrderConfirmed" --> rp
    rp --> notify
    order & inventory & payment & notify --> pg
    order & inventory & payment & notify -. traces .-> otel --> jaeger
```

### Placing an order, step by step

1. A client sends `POST /api/v1/orders` to order-svc with a customer, product lines and an
   optional payment token.
2. order-svc saves the order as `PENDING` in its own `orders` database.
3. order-svc calls inventory-svc `POST /api/v1/reservations` with the order id. This call and
   the next are made **outside** any database transaction, so a slow dependency does not
   hold database connections ([ADR-007](adr/ADR-007-service-call-outside-transactions.md)).
4. inventory-svc locks the product rows (`SELECT ... FOR UPDATE`, in SKU order to avoid
   deadlocks), checks stock, moves units from available to reserved, records each line's
   price and returns the reservation with its total. One reservation per order id makes the
   call safe to retry.
5. order-svc calls payment-svc `POST /api/v1/payments` for that total. One payment per order
   id makes this safe to retry too. If payment does not succeed, order-svc releases the
   reservation.
6. order-svc records the outcome, publishes `OrderConfirmed` to Kafka when confirmed
   ([ADR-009](adr/ADR-009-events-after-commit-without-outbox.md)) and answers the client.
7. notify-svc reads the event and sends one notification, skipping duplicates.

| What happened | Order status | `failureCode` | HTTP to client |
| --- | --- | --- | --- |
| Reserved and paid | `CONFIRMED` | | 201 |
| Not enough stock, or unknown product | `REJECTED` | `OUT_OF_STOCK` | 409 problem |
| Card declined | `REJECTED` | `PAYMENT_DECLINED` | 402 problem |
| inventory-svc timeout, refused, 5xx | `FAILED` | `INVENTORY_UNAVAILABLE` | 503 problem |
| payment-svc timeout, refused, 5xx | `FAILED` | `PAYMENT_UNAVAILABLE` | 503 problem |

The difference between `REJECTED` (a normal business answer) and `FAILED` (a system fault)
matters later: only failures should open incidents. `failureCode` tells programs, including
the copilot, which dependency failed without parsing text.

Every step above is recorded as spans in one trace, from the first HTTP request to
notify-svc's database insert ([ADR-008](adr/ADR-008-opentelemetry-java-agent.md);
walkthrough in [Tracing and load testing](../getting-started/tracing-and-load.md)).
Event formats: [Events reference](../reference/events.md).

## Cross-cutting conventions

| Concern | Convention |
| --- | --- |
| Data ownership | Each service owns its database; no shared tables, no cross-database foreign keys ([ADR-006](adr/ADR-006-database-per-service.md)) |
| Schema changes | Flyway migrations in `src/main/resources/db/migration`; Hibernate only validates |
| Errors | RFC 9457 problem details (`application/problem+json`) with a stable `type` URI |
| API versioning | Path prefix `/api/v1` |
| API docs | Generated from code by springdoc-openapi at `/swagger-ui.html` and `/v3/api-docs` |
| Health and metrics | Spring Boot Actuator: `/actuator/health` (with liveness and readiness probes), `/actuator/prometheus` |
| Logs | Every line carries `[service,trace_id,span_id]`; ids are filled in when the OpenTelemetry agent is attached |
| Messaging | Kafka events are JSON with `eventId`, `eventType`, `schemaVersion`, `occurredAt`, keyed by entity id; consumers are idempotent and dead-letter what they cannot process ([Events reference](../reference/events.md)) |
| Money | Whole cents in `BIGINT` / `long`, never floating point |
| Configuration | `application.yml` with `${ENV_VAR:default}` for anything that differs between environments |
