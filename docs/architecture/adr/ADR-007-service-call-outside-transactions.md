# ADR-007: No remote calls inside database transactions

Status: accepted
Date: 2026-12-15

## Context

order-svc must save an order and ask inventory-svc to reserve stock. Wrapping both in one
`@Transactional` method is tempting, but then a database connection stays checked out for as
long as inventory-svc takes to answer. If inventory-svc slows down, order-svc's connection
pool empties and order-svc fails too: a cascading failure.

## Options considered

1. **One transaction around everything.** Simple; cascades under latency.
2. **Save PENDING, call, save the outcome**, each save in its own short transaction, with
   timeouts on the call and an idempotent reservation API so retries are safe.
3. **Asynchronous saga over Kafka.** Most resilient, but more moving parts than week 1 needs.

## Decision

Option 2. The HTTP client has a 1 s connect timeout and a 2 s read timeout. inventory-svc
returns the existing reservation when called again with the same order id. Outcomes map to
`CONFIRMED` / `REJECTED` / `FAILED`.

## Consequences

- A slow inventory-svc makes orders fail fast (503) instead of taking order-svc down.
- An order can be left `PENDING` if order-svc crashes between the two saves; a later reconciler
  (or the saga in option 3) can clean these up.
- Chaos scenario 4 (connection-pool exhaustion) can be created deliberately by reintroducing the
  anti-pattern, which makes it a good diagnosis test.
