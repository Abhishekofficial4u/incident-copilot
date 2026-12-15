# order-svc

Accepts customer orders: reserves their stock in inventory-svc, charges them through
payment-svc, and announces confirmed orders on Kafka. It is the entry point of the demo
system and the service whose errors users would notice first.

## Responsibilities

- **Owns:** database `orders` (tables `orders`, `order_line`); endpoints under
  `/api/v1/orders`; Kafka topic `orders.events` (it is the only writer).
- **Does not:** store stock (inventory-svc), talk to the card network (payment-svc) or send
  emails (notify-svc).

## How it fits

- **Upstream:** clients (curl, Swagger UI, the k6 load test).
- **Downstream:** inventory-svc and payment-svc over HTTP; Kafka topic `orders.events`
  (read by notify-svc); its own Postgres database.

## API

Full, live documentation: <http://localhost:8081/swagger-ui.html>.

| Method | Path | Purpose | Responses |
| --- | --- | --- | --- |
| POST | `/api/v1/orders` | Place an order: reserve stock, then charge | 201 confirmed · 400 invalid · 402 payment declined · 409 out of stock · 503 a dependency is unavailable |
| GET | `/api/v1/orders/{id}` | Get an order | 200 · 404 |
| GET | `/api/v1/orders?customerId=` | A customer's orders, newest first | 200 |

Request body (`paymentMethod` is optional and defaults to `tok_visa`; see payment-svc for
the test tokens):

```json
{"customerId": "c-1", "lines": [{"sku": "SKU-MOUSE", "quantity": 2}], "paymentMethod": "tok_visa"}
```

Every order is saved, whatever the outcome. Non-201 responses are RFC 9457 problems that
include `orderId`, `orderStatus`, `failureCode` and a `Location` header, so the order can be
looked up.

## How placing an order works

```mermaid
sequenceDiagram
    participant C as Client
    participant O as order-svc
    participant I as inventory-svc
    participant P as payment-svc
    participant K as Kafka
    C->>O: POST /api/v1/orders
    O->>O: save PENDING
    O->>I: POST /api/v1/reservations
    I-->>O: 201 reservation id + total price
    O->>P: POST /api/v1/payments (total)
    P-->>O: 201 authorized
    O->>O: save CONFIRMED
    O-)K: OrderConfirmed (orders.events)
    O-->>C: 201 order
```

No database transaction is open during the HTTP calls (ADR-007). Outcomes:

| What happened | Status | `failureCode` | HTTP | Stock |
| --- | --- | --- | --- | --- |
| Reserved and paid | `CONFIRMED` | | 201 | Held |
| inventory-svc says 409/404 | `REJECTED` | `OUT_OF_STOCK` | 409 | Nothing held |
| inventory-svc timeout, refused, 5xx | `FAILED` | `INVENTORY_UNAVAILABLE` | 503 | Nothing held |
| payment-svc says 402 | `REJECTED` | `PAYMENT_DECLINED` | 402 | Released |
| payment-svc timeout, refused, 5xx | `FAILED` | `PAYMENT_UNAVAILABLE` | 503 | Released |

When payment does not succeed, order-svc calls `DELETE /api/v1/reservations/{id}` so the
stock is not held forever. If that call also fails it is logged at ERROR and the stock stays
held (see Known limits).

The `OrderConfirmed` event is published after the order is saved, keyed by order id. If
Kafka is unreachable the order still succeeds and the failure is logged at ERROR (ADR-009).

Code: `order/OrderService.java`, `inventory/InventoryClient.java`, `payment/PaymentClient.java`,
`events/OrderEventPublisher.java`.

## Data

| Table | Holds | Key columns |
| --- | --- | --- |
| `orders` | One row per order | `id` (PK), `customer_id`, `status`, `total_cents`, `payment_method`, `reservation_id`, `payment_id`, `failure_code`, `failure_reason`, `version` |
| `order_line` | Products in an order | `order_id` (FK), `sku`, `quantity` |

`order_line.sku` is not a foreign key: products live in inventory-svc's database (ADR-006).
The total is priced by inventory-svc when stock is reserved, so order-svc never keeps its
own price list.

## Run locally

```bash
docker compose up -d --wait
bash scripts/run-local.sh            # all four services, with tracing
# or just this one:
./gradlew :demo-services:order-svc:bootRun       # port 8081
```

## Configuration

| Key (application.yml) | Environment variable | Default | Meaning |
| --- | --- | --- | --- |
| `server.port` | `PORT` | `8081` | HTTP port |
| `spring.datasource.url` | `DB_URL` | `jdbc:postgresql://localhost:5432/orders` | Database |
| `spring.datasource.username` | `DB_USER` | `copilot` | Database user (local only) |
| `spring.datasource.password` | `DB_PASSWORD` | `copilot` | Database password (local only) |
| `spring.datasource.hikari.maximum-pool-size` | `DB_POOL_SIZE` | `10` | Max DB connections (chaos scenario 4 lowers it) |
| `spring.kafka.bootstrap-servers` | `KAFKA_BOOTSTRAP_SERVERS` | `localhost:19092` | Kafka (Redpanda) address |
| `orders.events-topic` | `ORDERS_EVENTS_TOPIC` | `orders.events` | Topic for order events |
| `inventory.client.base-url` | `INVENTORY_URL` | `http://localhost:8082` | Where inventory-svc runs |
| `inventory.client.connect-timeout` | `INVENTORY_CONNECT_TIMEOUT` | `1s` | Time to open a connection |
| `inventory.client.read-timeout` | `INVENTORY_READ_TIMEOUT` | `2s` | Time to wait for an answer |
| `payment.client.base-url` | `PAYMENT_URL` | `http://localhost:8083` | Where payment-svc runs |
| `payment.client.connect-timeout` | `PAYMENT_CONNECT_TIMEOUT` | `1s` | Time to open a connection |
| `payment.client.read-timeout` | `PAYMENT_READ_TIMEOUT` | `3s` | Time to wait for an answer |
| `payment.client.currency` | `CURRENCY` | `USD` | Currency for every order |

The Kafka producer waits at most 2 s for the broker (`max.block.ms`), so a Kafka outage
slows an order by 2 s at worst instead of the client default of 60 s.

## Testing

```bash
./gradlew :demo-services:order-svc:test
```

| Test | Covers |
| --- | --- |
| `OrderServiceTest` | All five outcomes; stock is released after a declined or failed payment; events only for confirmed orders |
| `InventoryClientTest` | Request shape; reservation id and total; 409 → rejection; 5xx → unavailable |
| `PaymentClientTest` | Request shape; 402 → declined with reason; 5xx → unavailable |
| `OrderControllerTest` | 201, 402, 409, 503, 404 and 400 responses, including `failureCode` |

## Observability

| Signal | Where | Why it matters |
| --- | --- | --- |
| Trace of `POST /api/v1/orders` | Jaeger (<http://localhost:16686>) | One trace spans all four services and the Kafka hop |
| `http_server_requests_seconds{uri="/api/v1/orders",status="503"}` | `/actuator/prometheus` | Spikes when inventory-svc or payment-svc is down or slow |
| `http_client_requests_seconds` | `/actuator/prometheus` | Latency of calls to inventory-svc and payment-svc |
| `hikaricp_connections_pending` | `/actuator/prometheus` | Rises during pool exhaustion |
| Log `Order … failed: … unavailable` (ERROR) | stdout | First clue in failure scenarios |
| Log `Failed to publish OrderConfirmed` (ERROR) | stdout | Kafka is unreachable; notifications will be missing |

Log lines carry `[service,trace_id,span_id]` when the OpenTelemetry agent is attached, so a
log line can be matched to its trace.

## Known limits and next steps

- Orders can stay `PENDING` if the service crashes between saves (ADR-007).
- If releasing a reservation fails, the stock stays held; a cleanup job is a later step.
- Events are published after commit without an outbox, so a crash or Kafka outage at that
  moment loses the event (ADR-009).
- No retries yet; the reservation and payment APIs are idempotent, so they can be added safely.
