# Glossary

Terms as this project uses them, alphabetical.

| Term | Meaning |
| --- | --- |
| **ADR** | Architecture decision record: a short document recording one decision and why. |
| **Anomaly** | A signal (latency, error rate, a log pattern) that is far from its normal baseline. |
| **Baseline** | The normal value of a signal for a service at a given time, learned from history. |
| **Chaos scenario** | A failure injected on purpose, with a known true cause, used to test diagnosis. |
| **Confirmed / Rejected / Failed order** | Stock reserved / inventory said no (business answer) / inventory could not answer (system fault). |
| **Correlation** | Ranking candidate causes by timing, dependency distance and change risk, without AI. |
| **Flyway** | Tool that applies versioned SQL migrations to a database at startup. |
| **Idempotent** | Safe to repeat: doing it twice has the same effect as once (reserving with the same order id). |
| **Incident** | A group of related anomalies that need attention, with a lifecycle and a root cause. |
| **MTTD / MTTR** | Mean time to detect / to resolve an incident. |
| **OpenTelemetry (OTel)** | Vendor-neutral standard and tools for producing logs, metrics and traces. |
| **p95 latency** | The response time that 95% of requests are faster than. |
| **Problem detail** | Standard JSON error body (RFC 9457) with `type`, `title`, `status`, `detail`. |
| **RCA** | Root-cause analysis: finding the underlying cause, not just the symptom. |
| **Redpanda** | A Kafka-compatible broker, used locally because it is a single small container. |
| **Reservation** | Stock held for one order in inventory-svc. |
| **Runbook** | Step-by-step guide for responding to a specific alert. |
| **SKU** | Stock keeping unit: the product identifier. |
| **Span / trace** | A span is one timed operation; a trace is the tree of spans for one request across services. |
