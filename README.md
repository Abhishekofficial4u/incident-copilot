# Incident Copilot

An AI-assisted incident response system. It watches a set of microservices, detects when
something breaks, links the failure to the change that most likely caused it, and has an AI
agent explain the root cause with evidence, then posts the report to Slack and Jira.

> **Status: week 1 of 14.** The two first demo services (`order-svc`, `inventory-svc`) and the
> local infrastructure are built. Telemetry, detection and the AI agent come next.
> See [project progress](docs/project/progress.md). Each finished week is tagged `week-NN`.

## What works today

| Part | State | Where |
| --- | --- | --- |
| `inventory-svc`: stock levels, reserve and release stock | Done, tested | [`demo-services/inventory-svc`](demo-services/inventory-svc/README.md) |
| `order-svc`: place orders, reserve stock in inventory-svc | Done, tested | [`demo-services/order-svc`](demo-services/order-svc/README.md) |
| Local infrastructure: Postgres, Redpanda (Kafka), Redpanda Console | Done | [`docker-compose.yml`](docker-compose.yml) |
| Documentation site, ADRs, templates, CI | Done | [`docs/`](docs/index.md) |
| Telemetry, detection, incidents, AI agent, dashboard | Planned (weeks 2–14) | [Roadmap](docs/project/progress.md) |

## Quick start

Needs JDK 21 and Docker Desktop. Full guide: [Run locally](docs/getting-started/run-locally.md).

```bash
docker compose up -d --wait                       # Postgres + Redpanda
./gradlew :demo-services:inventory-svc:bootRun    # terminal 1, port 8082
./gradlew :demo-services:order-svc:bootRun        # terminal 2, port 8081
bash scripts/smoke-test.sh                        # places orders end to end
```

API docs while running: <http://localhost:8081/swagger-ui.html> (orders) and
<http://localhost:8082/swagger-ui.html> (inventory).

## Where to start reading

| You are | Read |
| --- | --- |
| New developer | [Run locally](docs/getting-started/run-locally.md) → [Architecture](docs/architecture/overview.md) → the README of the service you will touch |
| Reviewer or interviewer | This page → [Architecture](docs/architecture/overview.md) → [Decisions (ADRs)](docs/architecture/adr/README.md) |
| Contributor | [Contributing](docs/contributing/CONTRIBUTING.md) → [Coding standards](docs/contributing/coding-standards.md) |

## Repository layout

```text
demo-services/     Services the copilot watches (Java 21, Spring Boot 3.5)
  order-svc/         Orders; calls inventory-svc
  inventory-svc/     Stock levels and reservations
infra/local/       Init scripts for local containers
docs/              Documentation site (MkDocs); every decision and component explained
scripts/           Developer scripts (smoke test)
.github/           CI workflow and pull request template
```

## Tech stack (built so far)

Java 21 · Spring Boot 3.5 · Spring Data JPA · Flyway · PostgreSQL 16 · Redpanda (Kafka API) ·
springdoc-openapi · Micrometer + Prometheus · JUnit 5 · Mockito · Testcontainers · Gradle 9 ·
MkDocs Material · GitHub Actions

## License

Not yet chosen.
