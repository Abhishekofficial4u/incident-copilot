# ADR-002: ClickHouse for telemetry, Oracle Database 23ai for knowledge

Status: accepted
Date: 2026-12-15

## Context

The system stores two very different kinds of data:

- **Telemetry**: logs and spans, millions of append-only rows, queried by time range and
  aggregated (p95 latency per minute). Kept for days.
- **Knowledge**: services, dependencies, changes, incidents, hypotheses, runbooks. Thousands of
  rows, relational, updated in transactions, and searched by meaning (similar past incidents).

## Options considered

1. **One PostgreSQL for everything**, with pgvector. Simplest, but row-oriented storage is slow
   and large for heavy telemetry aggregation.
2. **One Oracle for everything.** Strong for knowledge, costly and unnatural for high-volume
   append-only telemetry.
3. **ClickHouse for telemetry plus Oracle Database 23ai for knowledge.**

## Decision

Option 3. ClickHouse's columnar storage, compression and materialized views make per-minute
aggregates over large span tables fast and cheap. Oracle Database 23ai gives transactions,
JSON, and built-in **AI Vector Search** (`VECTOR` columns, vector indexes, `VECTOR_DISTANCE`)
in the same database as the relational incident data, so similarity search needs no separate
vector store. Oracle runs as Autonomous Database on OCI (Always Free tier) in the cloud and as
the free 23ai container locally.

## Consequences

- Each store does what it is best at; queries stay simple.
- Two databases to operate, back up and learn.
- Demonstrates a realistic multi-cloud setup (AWS compute, OCI database).
- The agent's tools hide which store answers a question.
