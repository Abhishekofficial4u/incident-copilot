# Architecture decision records

An ADR records one significant decision: the context, the options considered, what was chosen
and what it costs. ADRs are never edited after acceptance except to change their status; a new
ADR supersedes an old one. Template: [ADR template](../../doc-templates/adr.md).

| ADR | Decision | Status |
| --- | --- | --- |
| [ADR-001](ADR-001-kafka-event-backbone.md) | Kafka (Redpanda locally) is the event backbone | Accepted |
| [ADR-002](ADR-002-clickhouse-and-oracle.md) | ClickHouse for telemetry, Oracle Database 23ai for knowledge | Accepted |
| [ADR-003](ADR-003-statistics-first-llm-second.md) | Statistical detection first; the LLM only diagnoses | Accepted |
| [ADR-004](ADR-004-read-only-agent-tools.md) | The AI agent has read-only tools; humans approve actions | Accepted |
| [ADR-005](ADR-005-monorepo-and-gradle.md) | One monorepo, one Gradle build | Accepted |
| [ADR-006](ADR-006-database-per-service.md) | Database per demo service: PostgreSQL + Flyway | Accepted |
| [ADR-007](ADR-007-service-call-outside-transactions.md) | No remote calls inside database transactions | Accepted |
| [ADR-008](ADR-008-opentelemetry-java-agent.md) | Trace with the OpenTelemetry Java agent and a Collector | Accepted |
| [ADR-009](ADR-009-events-after-commit-without-outbox.md) | Publish order events after commit, without an outbox (for now) | Accepted |
