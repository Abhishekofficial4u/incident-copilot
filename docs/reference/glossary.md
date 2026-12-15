# Glossary

Terms as this project uses them, alphabetical.

| Term | Meaning |
| --- | --- |
| **ADR** | Architecture decision record: a short document recording one decision and why. |
| **Anomaly** | A signal (latency, error rate, a log pattern) that is far from its normal baseline. |
| **Baseline** | The normal value of a signal for a service at a given time, learned from history. |
| **Chaos scenario** | A failure injected on purpose, with a known true cause, used to test diagnosis. |
| **Collector (OpenTelemetry)** | A process that receives telemetry from services, batches it and forwards it to one or more backends. |
| **Confirmed / Rejected / Failed order** | Stock reserved and paid / a business "no" (no stock, card declined) / a dependency could not answer (system fault). |
| **Consumer group / lag** | Kafka consumers sharing the work of reading a topic / how many messages they are behind. |
| **Dead-letter topic (DLT)** | A topic where messages that could not be processed are parked, so they do not block the rest. |
| **Correlation** | Ranking candidate causes by timing, dependency distance and change risk, without AI. |
| **Flyway** | Tool that applies versioned SQL migrations to a database at startup. |
| **Event** | A message announcing that something happened (for example `OrderConfirmed`), published to Kafka. |
| **Idempotent** | Safe to repeat: doing it twice has the same effect as once (reserving or paying with the same order id; handling the same event id). |
| **Jaeger** | Open-source trace viewer, used locally to look at traces. |
| **k6** | Open-source load-testing tool; tests are JavaScript files. |
| **Incident** | A group of related anomalies that need attention, with a lifecycle and a root cause. |
| **Java agent** | A jar loaded with `-javaagent:` that adds behaviour (here, tracing) to an application without code changes. |
| **MTTD / MTTR** | Mean time to detect / to resolve an incident. |
| **OpenTelemetry (OTel)** | Vendor-neutral standard and tools for producing logs, metrics and traces. |
| **OTLP** | OpenTelemetry Protocol: how services send telemetry to a Collector (gRPC on 4317, HTTP on 4318). |
| **Outbox (transactional)** | Writing an event to a table in the same transaction as the data, then publishing it from there, so neither is lost. |
| **p95 latency** | The response time that 95% of requests are faster than. |
| **Payment token** | A stand-in for card details (for example `tok_visa`); services never see card numbers. |
| **Problem detail** | Standard JSON error body (RFC 9457) with `type`, `title`, `status`, `detail`. |
| **RCA** | Root-cause analysis: finding the underlying cause, not just the symptom. |
| **Redpanda** | A Kafka-compatible broker, used locally because it is a single small container. |
| **Reservation** | Stock held for one order in inventory-svc. |
| **Runbook** | Step-by-step guide for responding to a specific alert. |
| **SKU** | Stock keeping unit: the product identifier. |
| **Span / trace** | A span is one timed operation; a trace is the tree of spans for one request across services. |
