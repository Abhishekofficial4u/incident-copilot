# Run locally

By the end of this page you will have all four demo services running against real
infrastructure, and will have placed confirmed, rejected and failed orders. Allow about
20 minutes the first time (Docker images and Gradle dependencies download once).

## 1. Start the infrastructure

Start Docker Desktop first, then from the repository root:

```bash
docker compose up -d --wait
```

| Container | What it is | Address |
| --- | --- | --- |
| `ic-postgres` | Postgres, one database per service | `localhost:5432` |
| `ic-redpanda` | Kafka-compatible broker | `localhost:19092` |
| `ic-redpanda-console` | Web UI for topics, messages and consumer groups | <http://localhost:8080> |
| `ic-topics-init` | One-shot job that creates the Kafka topics, then exits | |
| `ic-otel-collector` | Receives traces from the services (OTLP) | `localhost:4317` / `4318` |
| `ic-jaeger` | Trace viewer | <http://localhost:16686> |

`--wait` returns once every container is healthy (or, for `topics-init`, finished).
Check with `docker compose ps`.

## 2. Build and test

```bash
./gradlew build          # macOS, Linux, Git Bash
.\gradlew.bat build      # Windows PowerShell
```

This compiles, runs every test and builds Javadoc. With Docker running, the integration
tests start their own throwaway Postgres and Redpanda; without Docker they are skipped, not failed.

## 3. Run the services

One command builds the jars, downloads the OpenTelemetry Java agent and starts all four
services in the background, each with tracing:

```bash
bash scripts/run-local.sh            # macOS, Linux, Git Bash
.\scripts\run-local.ps1              # Windows PowerShell
```

It waits until each service reports ready. Logs go to `build/run/<service>.log`.
Stop them with `bash scripts/stop-local.sh` or `.\scripts\stop-local.ps1`; add service names
(for example `payment-svc`) to stop only those.

| Service | Port | Swagger UI |
| --- | --- | --- |
| order-svc | 8081 | <http://localhost:8081/swagger-ui.html> |
| inventory-svc | 8082 | <http://localhost:8082/swagger-ui.html> |
| payment-svc | 8083 | <http://localhost:8083/swagger-ui.html> |
| notify-svc | 8084 | <http://localhost:8084/swagger-ui.html> |

To work on one service, run just that one with `./gradlew :demo-services:<name>:bootRun`
(no tracing agent attached).

## 4. Place orders

Run the smoke test, which exercises every outcome and checks the notification arrives:

```bash
bash scripts/smoke-test.sh                 # macOS, Linux, Git Bash
.\scripts\smoke-test.ps1                   # Windows PowerShell
```

Or by hand:

```bash
curl -i -X POST http://localhost:8081/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{"customerId":"c-1","lines":[{"sku":"SKU-MOUSE","quantity":2}]}'
```

| What you send | What you get | Why |
| --- | --- | --- |
| Products in stock | `201 Created`, `CONFIRMED` | Stock reserved, payment authorized, event published |
| 6 x `SKU-WEBCAM` (only 5 in stock) | `409 Conflict`, `REJECTED`, `OUT_OF_STOCK` | A business "no", not a failure |
| `"paymentMethod":"tok_decline"` | `402 Payment Required`, `REJECTED`, `PAYMENT_DECLINED` | Card declined; the stock is released again |
| Any order while inventory-svc or payment-svc is stopped | `503`, `FAILED` | A system failure: the kind the copilot will detect |

A confirmed order also produces an email notification (simulated):

```bash
curl "http://localhost:8084/api/v1/notifications?customerId=c-1"
```

## 5. See it in traces and under load

[Tracing and load testing](tracing-and-load.md) shows how to follow one order across all four
services in Jaeger and how to send steady traffic with k6.

## Stop and clean up

```bash
bash scripts/stop-local.sh  # stop the services
docker compose down         # stop infrastructure, keep data
docker compose down -v      # stop and delete all data (fresh start)
```

## Troubleshooting

| Symptom | Fix |
| --- | --- |
| `Connection to localhost:5432 refused` | Docker is not running or Postgres is not healthy: `docker compose ps` |
| `database "payments" does not exist` (or `notifications`, `orders`) | The Postgres volume is older than the init script. Either `docker compose down -v` and up again (deletes data), or create it: `docker compose exec postgres psql -U copilot -d postgres -c "CREATE DATABASE payments OWNER copilot"` |
| `Port 8081 already in use` | Another process uses it; stop it or set `PORT=8091` |
| Gradle says no Java 21 toolchain | Set `JAVA_HOME` to a JDK 21 (see [Prerequisites](prerequisites.md)) |
| Integration tests are *skipped* although Docker is running | Testcontainers cannot reach Docker. Run `./gradlew test --info` and look for `Could not find a valid Docker environment`. With Docker Engine 29+, Testcontainers must be 1.21.4 or newer (pinned in the root `build.gradle.kts`) |
| Every order returns 503 | A dependency is not running, or `INVENTORY_URL` / `PAYMENT_URL` points to the wrong place. The `detail` field says which |
| Orders succeed but no notification arrives | notify-svc is not running, or Kafka is unreachable: look for `Failed to publish OrderConfirmed` in `build/run/order-svc.log` |
| `orders.events` has 1 partition instead of 3 | A service created it before `topics-init` ran. Delete it in Redpanda Console and run `docker compose up topics-init` |
| No traces in Jaeger | Services were started without the agent (`bootRun`), or the Collector is down: `curl localhost:13133` should return 200 |
