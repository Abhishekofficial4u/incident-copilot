# inventory-svc

Owns products, their prices, stock levels and stock reservations. order-svc calls it to hold
stock for an order and to learn what the order costs.
It is one of the demo services the copilot watches and that chaos scenarios break on purpose.

## Responsibilities

- **Owns:** database `inventory` (tables `inventory_item`, `reservation`, `reservation_line`);
  endpoints under `/api/v1/inventory` and `/api/v1/reservations`.
- **Does not:** know about orders beyond their id, take payments, or ship anything.

## How it fits

- **Upstream:** order-svc calls `POST /api/v1/reservations` and, when payment fails,
  `DELETE /api/v1/reservations/{id}`. The k6 load test calls the restock endpoint.
- **Downstream:** only its own Postgres database.
- **Diagram:** see Architecture overview, "What exists today".

## API

Full, live documentation: <http://localhost:8082/swagger-ui.html> (OpenAPI JSON at `/v3/api-docs`).

| Method | Path | Purpose | Success | Errors |
| --- | --- | --- | --- | --- |
| GET | `/api/v1/inventory` | Stock for all products, sorted by SKU | 200 | |
| GET | `/api/v1/inventory/{sku}` | Stock for one product | 200 | 404 unknown SKU |
| POST | `/api/v1/inventory/{sku}/restock` | Add units, body `{"quantity": 100}` | 200 | 400 invalid, 404 unknown SKU |
| POST | `/api/v1/reservations` | Reserve stock for an order (idempotent per `orderId`) | 201 + `Location` | 400 invalid, 404 unknown SKU, 409 not enough stock |
| GET | `/api/v1/reservations/{id}` | Get a reservation | 200 | 404 |
| DELETE | `/api/v1/reservations/{id}` | Release a reservation, return stock (idempotent) | 200 | 404 |

Example:

```bash
curl -X POST http://localhost:8082/api/v1/reservations \
  -H "Content-Type: application/json" \
  -d '{"orderId":"o-123","lines":[{"sku":"SKU-MOUSE","quantity":2}]}'
```

A 409 response is an RFC 9457 problem with the numbers needed to explain it:

```json
{
  "type": "https://incident-copilot.dev/problems/insufficient-stock",
  "title": "Insufficient stock",
  "status": 409,
  "detail": "Not enough stock for SKU-WEBCAM: requested 6, available 5",
  "sku": "SKU-WEBCAM",
  "requested": 6,
  "available": 5
}
```

## How reserving works

1. If a reservation already exists for the `orderId`, return it unchanged (safe retries).
2. Lock each product row with `SELECT ... FOR UPDATE`, **in SKU order**, so two orders for the
   same products cannot deadlock.
3. For each line, move units from `available_qty` to `reserved_qty`; if any line is short,
   throw and roll back the whole transaction (all or nothing).
4. Record each line's unit price at this moment (`unit_price_cents`), so a later price change
   never alters an existing order. The response includes `totalCents`, which order-svc charges.
5. Save the reservation as `ACTIVE`.

Releasing moves the units back and marks the reservation `RELEASED`.

Code: `reservation/ReservationService.java`, `item/InventoryItem.java`.

## Data

| Table | Holds | Key columns |
| --- | --- | --- |
| `inventory_item` | Stock and price per product | `sku` (PK), `available_qty`, `reserved_qty`, `price_cents`, `version` |
| `reservation` | One per order | `id` (PK), `order_id` (unique), `status` |
| `reservation_line` | Products in a reservation | `reservation_id` (FK), `sku` (FK), `quantity`, `unit_price_cents` |

Migrations: `src/main/resources/db/migration`. `V2__seed_demo_items.sql` loads five demo
products; `SKU-WEBCAM` has only 5 units so rejections are easy to trigger. `V3__add_prices.sql`
adds prices (in cents): keyboard 79.99, mouse 29.99, monitor 249.99, headset 149.99, webcam 89.99.

## Run locally

```bash
docker compose up -d --wait                     # from the repo root
./gradlew :demo-services:inventory-svc:bootRun   # port 8082
```

## Configuration

| Key (application.yml) | Environment variable | Default | Meaning |
| --- | --- | --- | --- |
| `server.port` | `PORT` | `8082` | HTTP port |
| `spring.datasource.url` | `DB_URL` | `jdbc:postgresql://localhost:5432/inventory` | Database |
| `spring.datasource.username` | `DB_USER` | `copilot` | Database user (local only) |
| `spring.datasource.password` | `DB_PASSWORD` | `copilot` | Database password (local only) |
| `spring.datasource.hikari.maximum-pool-size` | `DB_POOL_SIZE` | `10` | Max DB connections |

## Testing

```bash
./gradlew :demo-services:inventory-svc:test
```

| Test | Covers | Needs Docker |
| --- | --- | --- |
| `ReservationServiceTest` | Reserve, idempotency, shortage, unknown SKU, release | No |
| `ReservationControllerTest` | HTTP status codes, validation, problem body | No |
| `InventoryIntegrationTest` | Real Postgres: migrations, locking, all-or-nothing rollback | Yes (skipped without) |

## Observability

| Endpoint | What |
| --- | --- |
| `/actuator/health/liveness`, `/actuator/health/readiness` | Kubernetes probes |
| `/actuator/prometheus` | Metrics, including `http_server_requests_seconds` histograms and `hikaricp_connections_*` |

Logs to watch: `Reserved stock for order ...`, `Reservation rejected: ...` (WARN).

## Known limits and next steps

- No expiry for reservations that are never released (a later reconciler will release them).
- Long-held row locks are a deliberate chaos target (scenario 7, database lock).
- Restocking has no authentication; it is a demo convenience, not a warehouse API.
- Traces come from the OpenTelemetry Java agent (`scripts/run-local.sh`); no code changes needed.
