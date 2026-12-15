# ADR-009: Publish order events after commit, without an outbox (for now)

Status: accepted
Date: 2026-12-15

## Context

When an order is confirmed, order-svc must save it and publish `OrderConfirmed` to Kafka.
The database and Kafka cannot share one transaction. Whatever we choose, one of the two can
succeed while the other fails.

## Options considered

1. **Publish after the database commit.** Simple. If Kafka is down, or order-svc crashes
   between the commit and the send, the event is lost and no notification is sent.
2. **Transactional outbox.** Write the event to an `outbox` table in the same transaction as
   the order; a relay (polling or Debezium change data capture) publishes it. No lost events,
   but a new table, a relay process and more to operate.
3. **Publish first, then commit.** Worse: consumers can see an order that was never saved.

## Decision

Option 1 for now. The producer is idempotent (`enable.idempotence=true`, `acks=all`) and
fails fast (`max.block.ms=2000`), and a failed send is logged at ERROR with the order id.
Every event carries a unique `eventId`, so consumers already handle duplicates, which keeps
the door open for option 2.

## Consequences

- A Kafka outage never fails an order; it costs at most 2 s per order and loses those events.
- Lost events are visible: ERROR logs from order-svc, and confirmed orders without a
  notification. This is a useful, realistic failure for the copilot to diagnose.
- Moving to an outbox later changes only order-svc's publishing code; the event format and
  notify-svc stay the same.
