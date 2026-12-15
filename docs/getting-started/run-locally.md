# Run locally

By the end of this page you will have both demo services running against a real database and
will have placed confirmed, rejected and failed orders. Allow about 15 minutes the first time.

## 1. Start the infrastructure

Start Docker Desktop first, then from the repository root:

```bash
docker compose up -d --wait
```

This starts Postgres (with one database per service), Redpanda and Redpanda Console.
`--wait` returns once every container reports healthy. Check with `docker compose ps`.

## 2. Build and test

```bash
./gradlew build          # macOS, Linux, Git Bash
.\gradlew.bat build      # Windows PowerShell
```

This compiles, runs every test and builds Javadoc. With Docker running, the integration
tests start their own throwaway Postgres; without Docker they are skipped, not failed.

## 3. Run the services

Use two terminals. Start inventory first, because order-svc calls it.

```bash
./gradlew :demo-services:inventory-svc:bootRun   # http://localhost:8082
./gradlew :demo-services:order-svc:bootRun       # http://localhost:8081
```

On first start each service runs its Flyway migrations. inventory-svc also loads a demo
catalogue of five products (see `V2__seed_demo_items.sql`).

Check both are healthy:

```bash
curl http://localhost:8082/actuator/health
curl http://localhost:8081/actuator/health
```

## 4. Place orders

Run the smoke test, which exercises all three outcomes:

```bash
bash scripts/smoke-test.sh                 # macOS, Linux, Git Bash
pwsh scripts/smoke-test.ps1                # Windows PowerShell
```

Or by hand:

```bash
curl -i -X POST http://localhost:8081/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{"customerId":"c-1","lines":[{"sku":"SKU-MOUSE","quantity":2}]}'
```

| What you send | What you get | Why |
| --- | --- | --- |
| Products in stock | `201 Created`, status `CONFIRMED` | Stock reserved in inventory-svc |
| 6 x `SKU-WEBCAM` (only 5 in stock) | `409 Conflict`, status `REJECTED` | A business "no", not a failure |
| Any order while inventory-svc is stopped | `503 Service Unavailable`, status `FAILED` | A system failure: the kind the copilot will detect |

Try the last row: stop inventory-svc (Ctrl+C) and send an order. This is the first
failure scenario the copilot will learn to diagnose.

## 5. Explore

| URL | What |
| --- | --- |
| <http://localhost:8081/swagger-ui.html> | order-svc API, try requests in the browser |
| <http://localhost:8082/swagger-ui.html> | inventory-svc API |
| <http://localhost:8081/actuator/prometheus> | Metrics the copilot will read (latency, errors) |
| <http://localhost:8080> | Redpanda Console (topics arrive in week 3) |

## Stop and clean up

```bash
docker compose down       # stop, keep data
docker compose down -v    # stop and delete all data (fresh start)
```

## Troubleshooting

| Symptom | Fix |
| --- | --- |
| `Connection to localhost:5432 refused` | Docker is not running or Postgres is not healthy: `docker compose ps` |
| `database "orders" does not exist` | The volume was created before the init script existed: `docker compose down -v`, then up again |
| `Port 8081 already in use` | Another process uses it; stop it or set `PORT=8091` |
| Gradle says no Java 21 toolchain | Set `JAVA_HOME` to a JDK 21 (see [Prerequisites](prerequisites.md)) |
| Integration tests are *skipped* although Docker is running | Testcontainers cannot reach Docker. Run `./gradlew test --info` and look for `Could not find a valid Docker environment`. With Docker Engine 29+, Testcontainers must be 1.21.4 or newer (pinned in the root `build.gradle.kts`) |
| Every order returns 503 | inventory-svc is not running, or `INVENTORY_URL` points to the wrong place |
