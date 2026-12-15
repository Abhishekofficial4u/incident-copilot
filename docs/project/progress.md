# Progress

Fourteen-week plan; each week ends with something that runs.

| Week | Phase | Goal | State |
| --- | --- | --- | --- |
| 1 | Foundation | Monorepo, Gradle build, Docker Compose (Postgres, Redpanda), order-svc and inventory-svc, docs site | **Done** |
| 2 | Foundation | payment-svc, notify-svc, k6 load script, OpenTelemetry agent and Collector | **Done** |
| 3 | Telemetry | Collector to Kafka, ClickHouse tables and sink, Grafana | Next |
| 4 | Telemetry | chaos-svc with first 3 scenarios, Oracle 23ai ground truth | Planned |
| 5 | Detection | Flink baselines, `anomaly.detected` events | Planned |
| 6 | Detection | ml-svc: Isolation Forest, log templates, Redis dedup | Planned |
| 7 | Incidents | incident-svc with Temporal, Oracle schema, change-tracker | Planned |
| 8 | Incidents | correlation-svc scoring, service graph | Planned |
| 9 | AI agent | Spring AI on Bedrock, first tools, report schema | Planned |
| 10 | AI agent | Remaining tools, vector search, guardrails | Planned |
| 11 | Product | Slack and Jira, Next.js dashboard | Planned |
| 12 | Product | Auth, feedback, postmortems, all 10 scenarios | Planned |
| 13 | Cloud | Terraform (AWS + OCI), Helm, CI/CD to EKS | Planned |
| 14 | Launch | Evaluation, results, demo video | Planned |

## Week 1 delivered

- Gradle 9 multi-project build with shared conventions (Java 21, Spring Boot 3.5).
- `inventory-svc`: stock, idempotent all-or-nothing reservations with row locking.
- `order-svc`: orders with CONFIRMED / REJECTED / FAILED outcomes, timeouts, problem details.
- Flyway migrations with column comments; demo catalogue.
- 21 tests: 19 unit and HTTP tests, 2 Postgres integration tests (Testcontainers).
- Docker Compose: Postgres with per-service databases, Redpanda, Redpanda Console.
- Docs: run guide, architecture with diagrams, 7 ADRs, service READMEs, templates,
  contributing guides, glossary; MkDocs site; CI workflow; PR template; smoke tests.

## Week 2 delivered

- `payment-svc`: payment authorization, idempotent per order (unique order id, race-safe),
  simulated card gateway with test tokens and adjustable latency for chaos tests.
- `notify-svc`: reads `orders.events`, sends one notification per event (duplicates skipped
  by event id), retries then dead-letters bad messages to `orders.events.DLT`.
- `order-svc`: charges orders after reserving stock, releases stock when payment fails,
  machine-readable `failureCode`, 402 for declined cards, publishes `OrderConfirmed`.
- `inventory-svc`: prices in cents, price recorded per reservation line, order totals,
  restock endpoint.
- OpenTelemetry Java agent on every service, Collector, Jaeger: one trace per order across
  four services and the Kafka hop; trace ids in every log line.
- k6 load script with a realistic order mix and pass/fail thresholds.
- Docker Compose: topic setup job, Collector, Jaeger, k6. Run and stop scripts for bash and PowerShell.
- 44 tests (all passing, none skipped with Docker running), including Postgres and Redpanda
  integration tests.
- Docs: payment-svc and notify-svc READMEs, events reference, tracing and load guide,
  ADR-008 (OpenTelemetry agent) and ADR-009 (events without outbox), updated run guide.

Verified locally: both smoke tests pass; a payment-svc outage gives 503
`PAYMENT_UNAVAILABLE` with the stock released; k6 at 1 order/s passes every check with no
unexpected responses. Higher rates on the development laptop (4 cores, mostly busy with
other containers) cause inventory timeouts, which the run guide explains.
