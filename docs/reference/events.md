# Events (Kafka topics)

Services announce things that happened by writing events to Kafka (Redpanda locally). This
page is the contract: topic names, who writes and reads them, and the exact shape of each event.

## Topics

| Topic | Partitions | Key | Written by | Read by | Holds |
| --- | --- | --- | --- | --- | --- |
| `orders.events` | 3 | order id | order-svc | notify-svc | Order lifecycle events |
| `orders.events.DLT` | 3 | same as original | notify-svc | people (Redpanda Console) | Messages notify-svc could not process |

Keying by order id keeps every event for one order on one partition, in order.
Locally the topics are created by the `topics-init` job in `docker-compose.yml`.

## Rules every event follows

- JSON, UTF-8.
- Always has `eventId` (UUID, unique per event), `eventType`, `schemaVersion` and
  `occurredAt` (ISO-8601 UTC).
- Consumers must ignore fields they do not know, so producers can add fields freely.
- Removing or renaming a field, or changing its meaning, needs a new `schemaVersion`.
- Delivery is at least once: consumers must expect duplicates and use `eventId` to skip them.

## `OrderConfirmed` (schemaVersion 1)

Written when an order has stock reserved and payment authorized.

```json
{
  "eventId": "6f1c8a6e-6a3e-4a7b-9d55-0f6c3b2f2f11",
  "eventType": "OrderConfirmed",
  "schemaVersion": 1,
  "occurredAt": "2026-12-15T07:15:42.123Z",
  "orderId": "1f0e3c2a-8b4d-4c1e-9a7f-2d6b5e4c3a21",
  "customerId": "c-1",
  "totalCents": 5998,
  "currency": "USD",
  "lines": [{ "sku": "SKU-MOUSE", "quantity": 2 }]
}
```

| Field | Type | Meaning |
| --- | --- | --- |
| `orderId` | UUID | The order, as in order-svc |
| `customerId` | string | Who placed it |
| `totalCents` | integer | Amount charged, in cents |
| `currency` | string | ISO 4217 code |
| `lines` | array | Products (`sku`) and units (`quantity`) |

## Dead-letter records

A record on `orders.events.DLT` is the original message, unchanged, plus headers added by
Spring Kafka that say why it failed, for example `kafka_dlt-exception-fqcn`,
`kafka_dlt-exception-message`, `kafka_dlt-original-topic` and `kafka_dlt-original-offset`.
