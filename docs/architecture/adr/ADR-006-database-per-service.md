# ADR-006: Database per demo service: PostgreSQL + Flyway

Status: accepted
Date: 2026-12-15

## Context

Demo services must behave like real microservices so that realistic failures (slow queries,
lock waits, pool exhaustion) can be injected and diagnosed.

## Options considered

1. **One shared database and schema.** Easy joins, but services become coupled and one
   service's lock can block another, which blurs root causes.
2. **One database per service** on a shared Postgres server.

## Decision

Each demo service owns its own PostgreSQL database (`orders`, `inventory`) on one Postgres
server locally. Services never read another service's tables; they call its API.
Schemas are created and changed only by **Flyway** migrations in the service
(`src/main/resources/db/migration`); Hibernate runs with `ddl-auto: validate`.
Every table and column gets a `COMMENT ON` so the data dictionary can be generated.

Why PostgreSQL and not Oracle here: the demo services stand in for a typical company's
application databases; Oracle is reserved for the copilot's knowledge store (ADR-002).

## Consequences

- Clear ownership; failures stay local to one service, which makes diagnosis well defined.
- No cross-service joins or foreign keys (for example `order_line.sku` is not a foreign key).
- Schema history is reviewable in Git.
