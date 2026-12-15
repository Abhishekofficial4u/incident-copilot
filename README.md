# Incident Copilot

**An AI-assisted incident response system that finds the root cause of production failures in
minutes, not hours.** It watches a set of microservices, detects when something breaks, links
the failure to the change that most likely caused it, and has an AI agent explain the root
cause with evidence. It then posts the report to Slack and Jira.

> **Status: week 2 of 14.** All four demo services are built and tested, talk over HTTP and
> Kafka, and are traced end to end with OpenTelemetry. See [project progress](docs/project/progress.md). Each finished week is tagged
> `week-NN`.

## The problem

When production breaks, on-call engineers spend most of the incident **diagnosing**, not
fixing: jumping between dashboards, log searches, traces and deploy history. The service that
alerts is often not the one that broke, so people chase symptoms first. Commercial AIOps tools
exist but are expensive and closed. Incident Copilot is an open, explainable version, built end
to end.

**Goal:** cut the time from failure to a correct root cause from about 30 minutes to under 3.

## What it does

1. **Collects** logs, metrics and traces from every service with OpenTelemetry.
2. **Detects** anomalies in real time with statistical baselines and ML, without an LLM.
3. **Correlates** each incident with recent deploys, config changes and upstream failures.
4. **Diagnoses** with an AI agent that uses read-only tools to query logs, traces, metrics,
   deploy diffs, similar past incidents and runbooks, then cites its evidence.
5. **Reports** to Slack (with action buttons a human must approve) and Jira, and drafts the
   postmortem.
6. **Learns** from responder feedback on whether each diagnosis was correct.

## Architecture

```mermaid
flowchart TB
    demo[Demo services<br/>order, inventory, payment, notify] -->|OpenTelemetry| kafka[(Kafka)]
    chaos[Chaos injector] -. breaks on purpose .-> demo
    changes[GitHub deploys,<br/>config changes] --> kafka
    kafka --> ch[(ClickHouse<br/>telemetry)]
    kafka --> detect[Detectors<br/>Flink + ML]
    detect --> incident[Incident +<br/>correlation]
    incident --> ora[(Oracle Database 23ai<br/>incidents, runbooks,<br/>vector search)]
    incident --> agent[RCA agent<br/>Spring AI + Amazon Bedrock]
    agent -. read-only tools .-> ch
    agent -. read-only tools .-> ora
    agent --> out[Slack · Jira · Dashboard]
```

Cheap detectors decide *that* something is wrong; the AI agent only explains *why*, so AI cost
grows with incidents, not traffic. Details: [Architecture overview](docs/architecture/overview.md)
and the [architecture decision records](docs/architecture/adr/README.md).

## Scope

**In scope (v1):** 4 demo services, 10 chaos scenarios with known causes, OpenTelemetry
pipeline, real-time detection, change tracking, incident workflow, non-AI correlation, AI
root-cause agent with vector search, Slack and Jira integration, web dashboard, responder
feedback, AWS + OCI deployment with Terraform and CI/CD, and an automated accuracy evaluation.

**Out of scope (v1):** automatic remediation without human approval, multi-tenant SaaS,
non-OpenTelemetry agents, production-scale load.

**Success means:** correct root cause in at least 8 of 10 failure scenarios, a report within
3 minutes, under 1 false incident a day, under $0.10 of AI cost per incident.

Full goals, users, success criteria, scope, assumptions and risks:
[Project overview and scope](docs/project/overview.md).

## Tech stack

| Layer | Technology | Status |
| --- | --- | --- |
| Services | Java 21, Spring Boot 3.5, Spring Data JPA, Flyway, PostgreSQL 16 | Built |
| Event bus | Kafka (Redpanda locally, Amazon MSK in cloud), Spring Kafka | Built (order events, dead-letter topic) |
| API and errors | REST, OpenAPI (springdoc), RFC 9457 problem details | Built |
| Metrics and health | Micrometer, Prometheus, Spring Boot Actuator | Built |
| Testing | JUnit 5, Mockito, Testcontainers, k6, Chaos Mesh | Unit, integration and load built |
| Tracing | OpenTelemetry Java agent and Collector, Jaeger (local viewer) | Built |
| Telemetry | Apache Flink, ClickHouse, Grafana | Weeks 3–5 |
| ML | Python, FastAPI, scikit-learn (Isolation Forest), Drain3 | Week 6 |
| Knowledge store | Oracle Database 23ai (AI Vector Search), OCI Autonomous Database | Week 7 |
| Workflow | Temporal | Week 7 |
| AI agent | Spring AI, Amazon Bedrock | Weeks 9–10 |
| Frontend | Next.js, TypeScript | Week 11 |
| Auth | Keycloak (OAuth2 / OIDC) | Week 12 |
| Infrastructure | Docker, Kubernetes (Amazon EKS), Helm, Terraform, Argo CD | Week 13 |
| CI and docs | GitHub Actions, MkDocs Material | Built |

## What works today

| Part | State | Where |
| --- | --- | --- |
| `inventory-svc`: stock levels, reserve and release stock | Done, tested | [`demo-services/inventory-svc`](demo-services/inventory-svc/README.md) |
| `order-svc`: place orders, reserve stock, charge payment, publish `OrderConfirmed` | Done, tested | [`demo-services/order-svc`](demo-services/order-svc/README.md) |
| `payment-svc`: idempotent payment authorization, simulated card gateway | Done, tested | [`demo-services/payment-svc`](demo-services/payment-svc/README.md) |
| `notify-svc`: Kafka consumer, one notification per event, dead-letter topic | Done, tested | [`demo-services/notify-svc`](demo-services/notify-svc/README.md) |
| Tracing: one trace per order across all services and Kafka (Jaeger) | Done | [Tracing and load testing](docs/getting-started/tracing-and-load.md) |
| k6 load test with a realistic order mix | Done | [`load/k6`](load/k6/order-load.js) |
| Local infrastructure: Postgres, Redpanda, Console, OTel Collector, Jaeger | Done | [`docker-compose.yml`](docker-compose.yml) |
| Documentation site, ADRs, templates, CI | Done | [`docs/`](docs/index.md) |
| Telemetry store, detection, incidents, AI agent, dashboard | Planned (weeks 3–14) | [Roadmap](docs/project/progress.md) |

## Quick start

Needs JDK 21 and Docker Desktop. Full guide: [Run locally](docs/getting-started/run-locally.md).

```bash
docker compose up -d --wait        # Postgres, Redpanda, Collector, Jaeger
bash scripts/run-local.sh          # all four services, with tracing (Windows: .\scripts\run-local.ps1)
bash scripts/smoke-test.sh         # every order outcome, end to end
docker compose run --rm k6         # one minute of steady order traffic
```

Then open Jaeger at <http://localhost:16686> to follow an order across the services.
API docs: `http://localhost:808N/swagger-ui.html` (8081 orders, 8082 inventory, 8083 payments,
8084 notifications).

## Where to start reading

| You are | Read |
| --- | --- |
| New developer | [Run locally](docs/getting-started/run-locally.md) → [Architecture](docs/architecture/overview.md) → the README of the service you will touch |
| Reviewer or interviewer | This page → [Project overview and scope](docs/project/overview.md) → [Architecture](docs/architecture/overview.md) → [Decisions](docs/architecture/adr/README.md) |
| Contributor | [Contributing](docs/contributing/CONTRIBUTING.md) → [Coding standards](docs/contributing/coding-standards.md) |
| Anyone continuing the project (including a new AI session) | [Handoff](docs/project/handoff.md): state, rules, conventions, traps, next steps |

## Repository layout

```text
demo-services/     Services the copilot watches (Java 21, Spring Boot 3.5)
  order-svc/         Orders; calls inventory-svc and payment-svc, publishes order events
  inventory-svc/     Products, prices, stock levels and reservations
  payment-svc/       Payment authorization (simulated card gateway)
  notify-svc/        Customer notifications from Kafka events
infra/local/       Config for local containers (Postgres init, OpenTelemetry Collector)
load/k6/           Load test scripts
docs/              Documentation site (MkDocs): overview, architecture, ADRs, services, guides
scripts/           Developer scripts (run, stop, smoke tests)
.github/           CI workflow and pull request template
```

## License

Not yet chosen.
