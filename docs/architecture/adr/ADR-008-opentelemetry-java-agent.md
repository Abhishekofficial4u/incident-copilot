# ADR-008: Trace services with the OpenTelemetry Java agent and a Collector

Status: accepted
Date: 2026-12-15

## Context

The copilot needs traces to see how a request moves through the services: which call was
slow, which one failed, and whether the trouble started in an HTTP call, a database query or
a Kafka hop. Every service must produce them in the same format, and the destination will
change (Jaeger now, ClickHouse in week 3, a managed backend in the cloud later).

## Options considered

1. **Micrometer Tracing in each service** (Spring's own API with an OpenTelemetry bridge).
   Works well inside Spring, but each library (JDBC, Kafka, HTTP clients) needs its own
   setup, and every service carries tracing dependencies and configuration.
2. **OpenTelemetry Java agent** attached at startup (`-javaagent:`). Instruments HTTP
   servers and clients, JDBC, Kafka producers and consumers and logging without code changes.
   Configured with standard `OTEL_*` environment variables.
3. **Manual spans in code.** Full control; far too much code for the value.

For the destination: services could send straight to Jaeger, or to an **OpenTelemetry
Collector** that forwards to whatever backend is configured.

## Decision

Option 2, sending OTLP to a Collector. Locally the Collector forwards traces to Jaeger.
The agent version is pinned in the root `build.gradle.kts` and downloaded from Maven Central
by `./gradlew otelAgent`. Services get the agent from `scripts/run-local.*` today and from
the container image in week 13.

## Consequences

- Application code stays free of tracing code; the same jar runs with or without tracing.
- One trace follows an order through order-svc, inventory-svc, payment-svc, Kafka and
  notify-svc, because the agent passes the trace context in HTTP and Kafka headers.
- The agent adds `trace_id` and `span_id` to the logging context, so every log line can be
  matched to its trace. The log pattern prints them.
- Changing the backend (ClickHouse, AWS) only changes the Collector's config, not the services.
- Startup is a few seconds slower with the agent attached. Unit tests run without it.
- Metrics and logs export through the agent are off for now (`OTEL_METRICS_EXPORTER=none`,
  `OTEL_LOGS_EXPORTER=none`); week 3 turns them on with ClickHouse as the store.
