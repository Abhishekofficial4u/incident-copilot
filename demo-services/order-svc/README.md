# order-svc

Accepts customer orders and reserves their stock in inventory-svc. It is the entry point of
the demo system and the service whose errors users would notice first.

## Responsibilities

- **Owns:** database `orders` (tables `orders`, `order_line`); endpoints under `/api/v1/orders`.
- **Does not:** store stock (inventory-svc does) or take payments (payment-svc, week 2).

## How it fits

- **Upstream:** clients (curl, Swagger UI, k6 load tests from week 2).
- **Downstream:** inventory-svc over HTTP; its own Postgres database.

## API

Full, live documentation: <http://localhost:8081/swagger-ui.html>.

| Method | Path | Purpose | Responses |
| --- | --- | --- | --- |
| POST | `/api/v1/orders` | Place an order and reserve stock | 201 confirmed · 400 invalid · 409 rejected · 503 inventory unavailable |
| GET | `/api/v1/orders/{id}` | Get an order | 200 · 404 |
| GET | `/api/v1/orders?customerId=` | A customer's orders, newest first | 200 |

Every order is saved, whatever the outcome, and the 409 and 503 responses include its
`orderId` and a `Location` header so it can be looked up.

## How placing an order works

1. Save the order as `PENDING` (own short transaction).
2. Call inventory-svc `POST /api/v1/reservations` with the order id. Timeouts: 1 s connect,
   2 s read. No database transaction is open during this call (ADR-007).
3. Save the outcome:

| inventory-svc | Exception in order-svc | Status | HTTP |
| --- | --- | --- | --- |
| 201 | none | `CONFIRMED` | 201 |
| 409 or 404 | `StockUnavailableException` | `REJECTED` | 409 |
| timeout, refused, 5xx | `InventoryUnavailableException` | `FAILED` | 503 |

Code: `order/OrderService.java`, `inventory/InventoryClient.java`.

## Data

| Table | Holds | Key columns |
| --- | --- | --- |
| `orders` | One row per order | `id` (PK), `customer_id`, `status`, `reservation_id`, `failure_reason`, `version` |
| `order_line` | Products in an order | `order_id` (FK), `sku`, `quantity` |

`order_line.sku` is not a foreign key: products live in inventory-svc's database (ADR-006).

## Run locally

```bash
docker compose up -d --wait
./gradlew :demo-services:inventory-svc:bootRun   # start this first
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
| `inventory.client.base-url` | `INVENTORY_URL` | `http://localhost:8082` | Where inventory-svc runs |
| `inventory.client.connect-timeout` | `INVENTORY_CONNECT_TIMEOUT` | `1s` | Time to open a connection |
| `inventory.client.read-timeout` | `INVENTORY_READ_TIMEOUT` | `2s` | Time to wait for an answer |

## Testing

```bash
./gradlew :demo-services:order-svc:test
```

| Test | Covers |
| --- | --- |
| `OrderServiceTest` | CONFIRMED, REJECTED and FAILED outcomes |
| `InventoryClientTest` | HTTP request shape; 409 → rejection with inventory's message; 5xx → unavailable |
| `OrderControllerTest` | 201, 409, 503, 404 and 400 responses |

## Observability

| Signal | Where | Why it matters |
| --- | --- | --- |
| `http_server_requests_seconds{uri="/api/v1/orders",status="503"}` | `/actuator/prometheus` | Spikes when inventory-svc is down or slow |
| `http_client_requests_seconds{client_name="localhost"}` | `/actuator/prometheus` | Latency of calls to inventory-svc |
| `hikaricp_connections_pending` | `/actuator/prometheus` | Rises during pool exhaustion |
| Log `Order ... failed: inventory-svc unavailable` (ERROR) | stdout | First clue in failure scenario 5 |

## Known limits and next steps

- Orders can stay `PENDING` if the service crashes between the two saves (see ADR-007).
- No payment step yet (payment-svc arrives in week 2).
- No retries yet; the reservation API is idempotent, so they can be added safely.
