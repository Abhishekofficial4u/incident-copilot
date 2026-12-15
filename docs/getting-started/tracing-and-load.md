# Tracing and load testing

This page shows two things the incident copilot depends on: **traces**, which show where a
request spent its time, and **steady load**, which gives the system a normal baseline that
problems stand out against. It assumes the services are running (see [Run locally](run-locally.md)).

## How tracing is wired

```mermaid
flowchart LR
    subgraph Services["Services (each with the OpenTelemetry Java agent)"]
        O[order-svc]
        I[inventory-svc]
        P[payment-svc]
        N[notify-svc]
    end
    O -- HTTP --> I
    O -- HTTP --> P
    O -- Kafka orders.events --> N
    O & I & P & N -- OTLP traces --> C[OpenTelemetry Collector :4318]
    C --> J[Jaeger :16686]
```

- `scripts/run-local.*` starts each service with `-javaagent:build/otel/opentelemetry-javaagent.jar`.
  The agent records a **span** for every HTTP request, outgoing HTTP call, SQL statement and
  Kafka send or receive, with no tracing code in the services (ADR-008).
- The agent passes the trace id along in HTTP headers (`traceparent`) and Kafka record
  headers, so every span for one order lands in **one trace**, even across the Kafka hop.
- Spans go to the Collector, which batches them and forwards to Jaeger. In week 3 the same
  Collector will also write to ClickHouse, where the copilot reads them.

Agent settings (environment variables set by the run script):

| Variable | Value | Why |
| --- | --- | --- |
| `OTEL_SERVICE_NAME` | e.g. `order-svc` | Names the service in every span |
| `OTEL_EXPORTER_OTLP_ENDPOINT` | `http://localhost:4318` | The Collector (OTLP over HTTP) |
| `OTEL_RESOURCE_ATTRIBUTES` | `service.namespace=incident-copilot,deployment.environment.name=local` | Groups services; separates local from cloud |
| `OTEL_METRICS_EXPORTER`, `OTEL_LOGS_EXPORTER` | `none` | Traces only for now; metrics and logs come in week 3 |

## Follow one order

1. Place an order:

    ```bash
    curl -s -X POST http://localhost:8081/api/v1/orders \
      -H "Content-Type: application/json" \
      -d '{"customerId":"trace-demo","lines":[{"sku":"SKU-KEYBOARD","quantity":1}]}'
    ```

2. Open Jaeger at <http://localhost:16686>, choose service **order-svc**, operation
   **POST /api/v1/orders**, and click **Find Traces**.
3. Open the newest trace. You should see one tree containing:

| Span | Service | What it is |
| --- | --- | --- |
| `POST /api/v1/orders` | order-svc | The incoming request (root span) |
| `OrderRepository.save` → `INSERT orders.orders` | order-svc | Saving the order (repository call, then the SQL) |
| `POST` → `POST /api/v1/reservations` | order-svc → inventory-svc | Reserving stock, including `SELECT inventory.inventory_item` (the row lock) |
| `POST` → `POST /api/v1/payments` | order-svc → payment-svc | Charging the card (about 50 ms of simulated gateway time) |
| `orders.events publish` | order-svc | Sending `OrderConfirmed` to Kafka |
| `orders.events process` | notify-svc | Handling the event and saving the notification |

Every log line also carries the ids, for example
`[order-svc,4bf92f3577b34da6a3ce929d0e0e4736,00f067aa0ba902b7]`. Paste the trace id into
Jaeger's search box to jump from a log line to its trace.

### See a failure in a trace

Stop payment-svc (`bash scripts/stop-local.sh payment-svc` or `.\scripts\stop-local.ps1 payment-svc`)
and place another order. The order fails with 503 `PAYMENT_UNAVAILABLE`. The trace shows the payment call in red with the connection error,
followed by `DELETE /api/v1/reservations/{id}` releasing the stock. Start everything again
with the run script.

### Slow down payments

Stop payment-svc (as above) and start it again with a slow simulated gateway:

```bash
GATEWAY_LATENCY=2500ms java -javaagent:build/otel/opentelemetry-javaagent.jar \
  -jar demo-services/payment-svc/build/libs/payment-svc-0.1.0-SNAPSHOT.jar
```

(The run script normally sets the `OTEL_*` variables; set at least `OTEL_SERVICE_NAME=payment-svc`.)
Orders now take about 2.5 s, and the payment span is clearly the wide one. Above 3 s
(`PAYMENT_READ_TIMEOUT` in order-svc) orders fail with 503 `PAYMENT_UNAVAILABLE`.

## Send steady load with k6

`load/k6/order-load.js` sends a fixed number of orders per second with a realistic mix:

| Share | Order | Expected answer |
| --- | --- | --- |
| 50% | 1 mouse | 201 |
| 25% | Keyboard, mouse and monitor | 201 |
| 10% | 2 headsets | 201 |
| 8% | Mouse, card declined (`tok_decline`) | 402 |
| 7% | 1000 webcams | 409 |

Before starting, it restocks the in-stock products so long runs never empty the shelves.
It fails the run if more than 1% of responses are unexpected, if any check fails more
than 1% of the time, or if the 95th percentile of successful orders exceeds `P95_MS`
(800 ms by default).

!!! note "On a small laptop"
    Four JVMs with the tracing agent plus six containers need about 4 CPU cores and 6 GB of
    free memory. On less, responses slow down, inventory calls pass order-svc's 2 s timeout
    and orders fail with 503 `INVENTORY_UNAVAILABLE`: the same symptom a real overloaded
    system shows. Start with `RATE=1` or `RATE=2`, raise `P95_MS`, and close other
    containers you do not need.

Run it with Docker (no install needed):

```bash
docker compose run --rm k6
```

Change the rate or length with environment variables, for example 25 orders per second for 5 minutes:

```bash
RATE=25 DURATION=5m docker compose run --rm k6
```

Or, with k6 installed locally: `k6 run load/k6/order-load.js`.

While it runs, watch:

- Jaeger: thousands of traces; sort by duration to find the slowest.
- Redpanda Console (<http://localhost:8080>): messages on `orders.events`, and the
  `notify-svc` consumer group's lag staying near zero.
- `http://localhost:8081/actuator/prometheus`: request counts and latency histograms.

The k6 summary at the end lists each check, the request rate and latency percentiles.
