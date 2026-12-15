# notify-svc

Tells customers about their orders. It reads order events from Kafka and sends one
notification per event. It is the first asynchronous service in the demo shop: if it is
slow or down, orders still succeed, and the backlog shows up as consumer lag instead.

## Responsibilities

- **Owns:** database `notifications` (table `notification`); Kafka consumer group
  `notify-svc`; endpoint `/api/v1/notifications`.
- **Does not:** call any other service. It only reacts to events.

## How it fits

- **Upstream:** Kafka topic `orders.events`, written by order-svc.
- **Downstream:** the delivery channel (simulated: a log line, where a real system would call
  an email provider); its own Postgres database; dead-letter topic `orders.events.DLT`.

## Events consumed

| Topic | Event type | Action |
| --- | --- | --- |
| `orders.events` | `OrderConfirmed` | Send an "order confirmed" email |
| `orders.events` | anything else | Ignored (logged at DEBUG) |

The event format is described in the docs: Reference → Events (`docs/reference/events.md`).
Unknown fields are ignored, so order-svc can add fields without breaking this service.

## Delivery guarantees

- **Duplicates:** Kafka delivers at least once, so the same event can arrive twice. Each
  notification stores the event's `eventId` in a unique column, and a second arrival is
  skipped. Result: at most one notification per event.
- **Failures:** a message that fails is retried twice, one second apart. A message that can
  never succeed (not JSON, required field missing) is not retried. Either way it is then
  written to `orders.events.DLT` (same partition), with the error in `kafka_dlt-*` headers,
  and the consumer moves on. One bad message never blocks the others.

## API

Full, live documentation: <http://localhost:8084/swagger-ui.html>.

| Method | Path | Purpose | Responses |
| --- | --- | --- | --- |
| GET | `/api/v1/notifications?customerId=` | Notifications sent to a customer, newest first | 200 |

## Data

| Table | Holds | Key columns |
| --- | --- | --- |
| `notification` | One row per sent message | `id` (PK), `event_id` (unique), `customer_id`, `order_id`, `channel`, `subject`, `sent_at` |

## Run locally

```bash
docker compose up -d --wait
./gradlew :demo-services:notify-svc:bootRun      # port 8084
```

## Configuration

| Key (application.yml) | Environment variable | Default | Meaning |
| --- | --- | --- | --- |
| `server.port` | `PORT` | `8084` | HTTP port |
| `spring.datasource.url` | `DB_URL` | `jdbc:postgresql://localhost:5432/notifications` | Database |
| `spring.datasource.username` | `DB_USER` | `copilot` | Database user (local only) |
| `spring.datasource.password` | `DB_PASSWORD` | `copilot` | Database password (local only) |
| `spring.kafka.bootstrap-servers` | `KAFKA_BOOTSTRAP_SERVERS` | `localhost:19092` | Kafka (Redpanda) address |
| `orders.events-topic` | `ORDERS_EVENTS_TOPIC` | `orders.events` | Topic to read |

## Testing

```bash
./gradlew :demo-services:notify-svc:test
```

| Test | Covers |
| --- | --- |
| `NotificationServiceTest` | Message text and total; duplicate events are skipped |
| `NotifyIntegrationTest` | Real Redpanda and Postgres (Testcontainers): an event delivered twice gives one notification; a broken message lands on `orders.events.DLT` |

## Observability

| Signal | Where | Why it matters |
| --- | --- | --- |
| Consumer lag of group `notify-svc` | Redpanda Console → Consumer groups | Grows when this service is slow or down |
| Messages in `orders.events.DLT` | Redpanda Console → Topics | Each one is an event that was not handled |
| Log `Sending orders.events-… to orders.events.DLT` (WARN) | stdout | Why a message was dead-lettered |
| Span `orders.events process` | Jaeger | Same trace as the order that caused it |

## Known limits and next steps

- Delivery is simulated (a log line). A real provider (for example Amazon SES) would plug
  into `NotificationSender`.
- Nothing replays the dead-letter topic yet; for now inspect it in Redpanda Console.
