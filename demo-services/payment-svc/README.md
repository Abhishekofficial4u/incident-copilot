# payment-svc

Authorizes payments for orders against a simulated card gateway. order-svc calls it after
stock is reserved. It is the slowest dependency in the demo shop on purpose, which makes it
the natural place to inject latency during chaos tests.

## Responsibilities

- **Owns:** database `payments` (table `payment`); endpoints under `/api/v1/payments`.
- **Does not:** know about stock or orders beyond the order id; never sees or stores card
  numbers (only payment tokens such as `tok_visa`).

## How it fits

- **Upstream:** order-svc over HTTP.
- **Downstream:** the card gateway (simulated in-process by `SimulatedPaymentGateway`); its own Postgres database.

## API

Full, live documentation: <http://localhost:8083/swagger-ui.html>.

| Method | Path | Purpose | Responses |
| --- | --- | --- | --- |
| POST | `/api/v1/payments` | Authorize a payment for an order | 201 authorized · 400 invalid · 402 declined |
| GET | `/api/v1/payments/{id}` | Get a payment | 200 · 404 |
| GET | `/api/v1/payments?orderId=` | Get the payment for an order | 200 · 404 |

Request body:

```json
{"orderId": "…", "customerId": "c-1", "amountCents": 5998, "currency": "USD", "paymentMethod": "tok_visa"}
```

A decline is a business answer, not an error: it is stored and returned as an RFC 9457
problem with status 402 and a `declineReason` field.

## Idempotency

There is at most one payment per order id (unique column `payment.order_id`). Calling
`POST /api/v1/payments` again for the same order returns the stored payment and never
charges twice. If two calls race, the database keeps one row and the loser returns it.

## Test payment tokens

The simulated gateway behaves like a payment provider's test mode:

| `paymentMethod` | Result | `declineReason` |
| --- | --- | --- |
| `tok_visa`, `tok_mastercard`, any other `tok_…` | Authorized, with an `AUTH-nnnnnn` code | |
| `tok_decline` | Declined | `card_declined` |
| `tok_insufficient_funds` | Declined | `insufficient_funds` |
| any token, amount above `payment.gateway.max-amount-cents` | Declined | `amount_over_limit` |

A value that is not a token (for example a card number) is refused with 400.

## Data

| Table | Holds | Key columns |
| --- | --- | --- |
| `payment` | One row per order's payment attempt | `id` (PK), `order_id` (unique), `amount_cents`, `currency`, `status`, `auth_code`, `decline_reason`, `version` |

Money is stored in whole cents (`BIGINT`), never as floating point.

## Run locally

```bash
docker compose up -d --wait
./gradlew :demo-services:payment-svc:bootRun     # port 8083
```

Or start every service with tracing: `bash scripts/run-local.sh` (see Getting started →
Run locally).

## Configuration

| Key (application.yml) | Environment variable | Default | Meaning |
| --- | --- | --- | --- |
| `server.port` | `PORT` | `8083` | HTTP port |
| `spring.datasource.url` | `DB_URL` | `jdbc:postgresql://localhost:5432/payments` | Database |
| `spring.datasource.username` | `DB_USER` | `copilot` | Database user (local only) |
| `spring.datasource.password` | `DB_PASSWORD` | `copilot` | Database password (local only) |
| `spring.datasource.hikari.maximum-pool-size` | `DB_POOL_SIZE` | `10` | Max DB connections |
| `payment.gateway.latency` | `GATEWAY_LATENCY` | `50ms` | Delay added to every authorization; raise it to simulate a slow provider |
| `payment.gateway.max-amount-cents` | `GATEWAY_MAX_AMOUNT_CENTS` | `500000` | Larger charges are declined |

## Testing

```bash
./gradlew :demo-services:payment-svc:test
```

| Test | Covers |
| --- | --- |
| `PaymentServiceTest` | Authorized and declined outcomes; a retry never calls the gateway again |
| `SimulatedPaymentGatewayTest` | Every test token and the amount limit |
| `PaymentControllerTest` | 201, 402 and 400 (card number instead of a token) |
| `PaymentIntegrationTest` | Real Postgres (Testcontainers): migration, idempotency per order, stored declines |

## Observability

| Signal | Where | Why it matters |
| --- | --- | --- |
| `http_server_requests_seconds{uri="/api/v1/payments"}` | `/actuator/prometheus` | Latency rises with `GATEWAY_LATENCY`; status 402 counts declines |
| Span `POST /api/v1/payments` | Jaeger | Shows how much of an order's time is spent in payment |
| Log `Payment … declined for order …` (WARN) | stdout | Decline reasons, one line each |

## Known limits and next steps

- Authorize only: no capture, refund or void yet.
- The gateway is simulated in-process; a real provider would be called over HTTP behind
  the same `PaymentGateway` interface.
- One currency per shop (`payment.client.currency` in order-svc).
