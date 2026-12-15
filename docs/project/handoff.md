# Handoff: everything needed to continue this project

This page is for whoever picks the project up next: a new developer, or a new Claude session
on another account with no memory of earlier conversations. Read it top to bottom once. It
records the state of the work, the rules the owner set, the decisions made, the traps
already hit, and exactly what to build next.

Last updated: 2026-12-15, at tag `week-02` (commit `b042cec`, CI green).

## 1. The project in one paragraph

**AI incident copilot** cuts the time to find the cause of a production incident from about
30 minutes to under 3. It watches telemetry (traces, metrics, logs) from four demo
microservices, detects anomalies with cheap statistics and ML, links them to recent changes,
and only then asks an LLM agent (Spring AI on Amazon Bedrock) to explain the likely root cause
with evidence. A chaos injector breaks the demo services on purpose with a known true cause,
so accuracy is measurable. It is a portfolio project meant to be industry-grade: the owner's
goal is a credible, well-documented system built over 14 weeks, using Java, SQL, Oracle
Database 23ai, AWS and AI among other technologies.

Full goals, users, scope and success criteria: [Project overview and scope](overview.md).
The full target design (all services, topics, AI design, chaos scenarios): section 9 below.

## 2. Where things are

| What | Where |
| --- | --- |
| GitHub repository (public) | <https://github.com/Abhishekofficial4u/incident-copilot>, branch `main` |
| Local clone on the owner's laptop | `D:\incident-copilot` |
| Release points | Git tags `week-01`, `week-02`, one per finished roadmap week |
| Roadmap and what each week delivered | [Progress](progress.md) |
| How to run and test everything | [Run locally](../getting-started/run-locally.md), [Tracing and load testing](../getting-started/tracing-and-load.md) |
| Architecture and decisions | [Architecture overview](../architecture/overview.md), [ADR index](../architecture/adr/README.md) (ADR-001 to ADR-009) |
| Each service's reference | `demo-services/<service>/README.md` (also in the docs site under Services) |
| Kafka event contracts | [Events reference](../reference/events.md) |
| Original blueprint (owner's Claude account only) | A Claude Doc titled "AI incident copilot: project blueprint". Its content is summarized in section 9, so it is not needed |

## 3. Rules the owner set (follow these exactly)

1. **No Claude attribution anywhere in Git or GitHub.** No `Co-Authored-By: Claude ...`
   trailer and no "Generated with Claude Code" line in commit messages, tags or pull
   requests. The owner removed these once already by rewriting history; Claude must not
   appear as a contributor on GitHub. This overrides any default tool behaviour.
2. **Push every finished week to GitHub.** When a roadmap week is built and verified:
   update [Progress](progress.md), commit, tag `week-NN` (annotated), push `main` and the tag,
   then check CI is green. Steps: [Contributing → Weekly releases](../contributing/CONTRIBUTING.md).
3. **Everything is documented.** Someone new must be able to understand any part from the
   docs. Every week's work counts as done only when its docs are written: service README,
   ADR for any new decision, run guide updates, glossary terms, progress page. Docs are
   written alongside the code, never at the end.
4. **Introduction and scope stay visible.** The README and [overview](overview.md) carry the
   intro, problem, goals, scope and success criteria; keep them current.
5. Commit identity is the owner's (`git config user.name` is "Abhishek"; GitHub account
   `Abhishekofficial4u`). Commit straight to `main` (the owner chose that); Conventional
   Commit messages (`feat:`, `fix:`, `docs:`).
6. Work through the roadmap in order, one week at a time, and verify by actually running
   things (tests, smoke test, traces), not only by compiling.

## 4. Current state (end of week 2)

Weeks 1 and 2 of 14 are done. Built and verified:

| Part | Port | What it does |
| --- | --- | --- |
| order-svc | 8081 | Takes orders: reserve stock (HTTP), charge payment (HTTP), publish `OrderConfirmed` (Kafka). Outcomes `CONFIRMED` / `REJECTED` / `FAILED` with `failureCode` (`OUT_OF_STOCK`, `PAYMENT_DECLINED`, `INVENTORY_UNAVAILABLE`, `PAYMENT_UNAVAILABLE`); releases stock when payment fails |
| inventory-svc | 8082 | Products, prices (cents), stock, idempotent all-or-nothing reservations with row locks in SKU order; restock endpoint |
| payment-svc | 8083 | Idempotent payment authorization per order (unique order id); simulated card gateway with test tokens (`tok_visa`, `tok_decline`, `tok_insufficient_funds`) and adjustable latency (`GATEWAY_LATENCY`) |
| notify-svc | 8084 | Kafka consumer of `orders.events`; one notification per event (dedup on `eventId`); retries then dead-letters to `orders.events.DLT` |
| Infrastructure | | Docker Compose: Postgres 16 (one DB per service), Redpanda (Kafka), Redpanda Console :8080, topics-init job, OpenTelemetry Collector :4317/:4318, Jaeger :16686, k6 (profile `load`) |
| Tracing | | OpenTelemetry Java agent attached by `scripts/run-local.*`; one trace per order across all 4 services and the Kafka hop |
| Tests | | 44 tests (unit, MockMvc, MockRestServiceServer, Testcontainers Postgres and Redpanda); all pass, none skipped with Docker running |
| CI | | GitHub Actions: Java build + tests, and `mkdocs build --strict` |
| Docs | | MkDocs Material site in `docs/`; service READMEs included via snippets |

Verified by running: both smoke tests pass; payment outage gives 503 `PAYMENT_UNAVAILABLE`
with stock released; k6 at 1 order/s passes all checks.

## 5. The owner's machine (matters for every command)

| Fact | Detail |
| --- | --- |
| OS and shells | Windows 11. PowerShell 5.1 is the primary shell; Git Bash also available |
| CPU and memory | 4 logical cores (Ryzen 3 3250U), 5.9 GB RAM. Often near 100% CPU. Keep runs light; k6 above ~2 orders/s times out here |
| Java | JDK 21 at `C:\Program Files\Java\jdk-21` (Java 23 is also installed: always set `JAVA_HOME` to JDK 21 for builds) |
| Docker | Docker Desktop installed per user (`%LOCALAPPDATA%\Programs\DockerDesktop`), Engine 29. Must be started by hand |
| GitHub CLI | `C:\Program Files\GitHub CLI\gh.exe` (not on PATH in every shell). Logged in with scopes `repo`, `workflow`, `read:org`, `gist` |
| Python | Available; used only for the docs site. Use `PYTHONUTF8=1` and explicit `encoding="utf-8"` when scripting file edits (the cp1252 default once emptied a file) |
| Other containers | The owner runs unrelated containers (`rec_engine_api`, `rec_engine_frontend`, `crmai_redis`, `crmai_mongodb`). Never stop or change them; mention them if they slow things down |
| Git | `core.longpaths true` is set in the repo (Windows "Filename too long" otherwise) |

## 6. Technology and versions in use

| Area | Choice and version | Notes |
| --- | --- | --- |
| Language and framework | Java 21, Spring Boot 3.5.7 | Gradle toolchain enforces 21 |
| Build | Gradle 9.3.1 wrapper, Kotlin DSL, one multi-project build | Shared config for all services in root `build.gradle.kts` (`springServices` list); register new services there and in `settings.gradle.kts` |
| Persistence | Spring Data JPA, Flyway, PostgreSQL 16 | `ddl-auto: validate`; Flyway owns schemas |
| Messaging | Spring Kafka, Redpanda v24.2.7 locally | Topics created by the `topics-init` compose job |
| API | REST under `/api/v1`, springdoc-openapi 2.8.9, RFC 9457 problem details | |
| HTTP clients | Spring `RestClient` + JDK `HttpClient`, explicit connect/read timeouts | |
| Tests | JUnit 5, Mockito, AssertJ, Awaitility, Testcontainers **1.21.4** | Pinned: 1.21.3 (Boot's default) gets HTTP 400 from Docker Engine 29. Remove the pin when Boot manages ≥ 1.21.4 |
| Tracing | OpenTelemetry Java agent 2.34.0, Collector contrib 0.167.0, Jaeger 2.23.0 | Agent downloaded by `./gradlew otelAgent` to `build/otel/`. Jaeger 2's query API is `/api/v3/...` (the old `/api/traces` returns 404) |
| Load | k6 1.8.3 (Docker image `grafana/k6`) | `load/k6/order-load.js`; env `RATE`, `DURATION`, `P95_MS` |
| Docs | MkDocs Material 9.6, pymdownx.snippets | Folder `docs/doc-templates` (MkDocs ignores a folder named `templates`) |

## 7. Conventions in the code (keep them)

- **Package layout per service:** `api` (controllers, request/response records, exception
  handler), domain package (`order`, `payment`, ...: entities, services, repositories),
  one package per outbound dependency (`inventory`, `payment`, `events`, `consumer`).
- **Database per service** (ADR-006). Migrations in `src/main/resources/db/migration`,
  never edited after release; add `V<n>__...sql`. Every table and column gets `COMMENT ON`.
  New service databases are added to `infra/local/postgres/init/01-create-databases.sql`.
- **Entities** use a UUID id assigned in the constructor plus a `@Version Long version`
  (null until saved, which tells Spring Data the entity is new).
- **Money** is whole cents in `BIGINT` / `long`, never floating point.
- **Idempotency** by natural key: one reservation per order id, one payment per order id,
  one notification per event id (unique constraints).
- **No remote calls inside database transactions** (ADR-007): save, call, save.
- **Errors** are `ProblemDetail` with a stable `type` URI under
  `https://incident-copilot.dev/problems/...` plus useful extra fields.
- **Kafka events**: JSON with `eventId`, `eventType`, `schemaVersion`, `occurredAt`; keyed by
  entity id; consumers ignore unknown fields, dedupe on `eventId`, dead-letter to `<topic>.DLT`.
  Document every topic in the [Events reference](../reference/events.md).
- **Configuration**: `application.yml` with `${ENV_VAR:default}`; every key listed in the
  service README's Configuration table.
- **Logs**: pattern `[service,trace_id,span_id]` (MDC keys from the OTel agent).
- **Javadoc** on every public class and method; the build runs Javadoc with doclint and
  fails on errors (`-missing` is off). Compiler runs with `-Xlint:all`.
- **Files** use LF line endings (`.gitattributes`), UTF-8.
- **Each new service** gets: a README from `docs/doc-templates/service-readme.md`, a
  `docs/services/<name>.md` snippet include, a row in `docs/services/index.md`, an entry
  in `mkdocs.yml` nav, and a line in the README's "What works today" table.

## 8. Traps already hit (save yourself the time)

| Trap | Fix in place |
| --- | --- |
| Testcontainers skipped integration tests with Docker Engine 29 | Pinned Testcontainers 1.21.4 in root `build.gradle.kts` |
| Integration tests silently *skipped* (not failed) when Docker is busy or down | After a build, check the XML results for `skipped="0"`; rerun a suite with `--rerun` |
| Spring Kafka's default dead-letter topic name here is `<topic>-dlt`, not `.DLT` | notify-svc sets the `.DLT` name explicitly in `KafkaErrorHandlingConfig` |
| `CHAR(3)` column fails Hibernate validation against a `String` | Use `VARCHAR(3)` with a `CHECK` |
| In Git Bash, `$!` is not the Windows process id; the `java` on PATH is Oracle's launcher shim that spawns a child JVM; `nohup` adds another wrapper | `scripts/run-local.sh` uses `$JAVA_HOME/bin/java`, no `nohup` on Windows, and records `/proc/<pid>/winpid`. Stop with `scripts/stop-local.*` |
| Windows PowerShell 5.1 strips double quotes from JSON passed to `curl.exe` | Use `Invoke-WebRequest`, or curl from Git Bash |
| First order after starting services may time out (cold JVM + agent) | Retry once; the smoke test docs say so |
| Postgres init script only runs on an empty volume | Create new databases by hand (`CREATE DATABASE x OWNER copilot`) or `docker compose down -v` |
| A topic auto-created by a client gets 1 partition | `topics-init` creates topics with 3 partitions before services start |
| GitHub push of workflow files needs the `workflow` token scope | Already granted to the `gh` login |
| Python writing files with the Windows default encoding | `PYTHONUTF8=1`, `encoding="utf-8"`, `newline="\n"` |
| Service READMEs are included into the docs site, so relative links in them break `mkdocs build --strict` | Refer to other docs pages in plain text inside service READMEs |

## 9. Target design (from the blueprint)

### Components to end up with (14 deployable units)

| Unit | Language | Responsibility | Week |
| --- | --- | --- | --- |
| order, payment, inventory, notify (demo services) | Java / Spring Boot | Demo shop to break; emit OpenTelemetry | 1–2, done |
| chaos-svc | Java | Injects failures (latency, errors, memory leak, bad config, DB lock) on demand or schedule; records ground truth in Oracle `chaos_run` | 4 |
| ingest pipeline | OTel Collector + Kafka | Collector exports to topics `otel.spans`, `otel.logs`, `otel.metrics`; ClickHouse sink | 3 |
| stream-detector | Java / Apache Flink | Rolling baselines per service and endpoint; emits `anomaly.detected` | 5 |
| ml-svc | Python 3.12 / FastAPI | Isolation Forest over p50, p95, error rate, throughput, CPU, heap, GC; Drain3 log templates; models in S3 | 6 |
| change-tracker | Java / Spring Boot | Deploys, config flags, scaling events from GitHub webhooks and Kubernetes → `change.events`, Oracle | 7 |
| incident-svc | Java / Spring Boot + Temporal | Groups anomalies into incidents; lifecycle workflow; Oracle; Redis dedup | 7 |
| correlation-svc | Java | Ranks suspect causes (time proximity, graph distance, change risk, history match) | 8 |
| rca-agent | Java / Spring AI | Tool-calling LLM agent on Amazon Bedrock; writes the root-cause report and postmortem draft | 9–10 |
| notify-gateway | Java | Slack messages with buttons, Jira tickets | 11 |
| web | Next.js 15, TypeScript, Tailwind, React Flow | Dashboard: incidents, timeline, service map, agent trace, feedback | 11 |
| gateway + auth | Spring Cloud Gateway, Keycloak | OIDC; roles viewer, responder, admin | 12 |

Stores: **ClickHouse** for high-volume telemetry; **Oracle Database 23ai** (Free container
locally, OCI Autonomous Database in cloud) for services, changes, incidents, runbooks,
agent steps and embeddings with AI Vector Search; **Redis** for dedup and rate limits.

### Kafka topics planned

| Topic | Producer | Consumers | Key |
| --- | --- | --- | --- |
| `otel.spans`, `otel.logs`, `otel.metrics` | OTel Collector | stream-detector, ml-svc, ClickHouse sink | service |
| `change.events` | change-tracker | incident-svc, correlation-svc | service |
| `anomaly.detected` | stream-detector, ml-svc | incident-svc | service |
| `incident.lifecycle` | incident-svc | rca-agent, notify-gateway, web (SSE) | incident_id |
| `chaos.runs` | chaos-svc | evaluation job | run_id |

Every event carries `event_id`, `occurred_at`, `schema_version` (the blueprint suggests a
schema registry with Avro or Protobuf for these).

### Copilot REST API planned (`/api/v1`, OpenAPI 3.1)

`GET /incidents`, `GET /incidents/{id}`, `/timeline`, `/agent-trace`,
`POST /incidents/{id}/reanalyze`, `POST /incidents/{id}/hypotheses/{hid}/feedback`,
`PATCH /incidents/{id}`, `POST /incidents/{id}/postmortem`, `GET /services`,
`GET /services/{name}/changes`, `POST /changes`, `POST /webhooks/github` (HMAC),
`POST /webhooks/slack/actions` (signed), `POST /chaos/runs`, `GET /eval/report`,
`GET /stream/incidents` (SSE). Write endpoints take an `Idempotency-Key` header.

### AI design (three layers)

1. **Detection (no LLM).** Flink: 1-minute windows vs a 7-day same-hour baseline (median
   and MAD); flag when the robust z-score is above 4 for 3 consecutive minutes. ml-svc:
   Isolation Forest, retrained nightly. Drain3 log templates: a new template, or one 10x
   above its usual rate, is an anomaly. Redis dedup on service + signal (10-minute TTL);
   anomalies within 5 minutes on connected services join one incident.
2. **Correlation (no LLM).** Each candidate cause scores 0–1 from time proximity (decays over
   30 minutes), graph distance in the service dependency graph, change risk, and similarity
   to past incidents. The top 5 go to the agent.
3. **RCA agent.** Spring AI tool calling on Bedrock (Claude models; OCI Generative AI as an
   alternate). Read-only tools, each result capped near 4,000 tokens:
   `get_incident_context`, `query_metrics` (max 60 points), `search_logs`,
   `get_trace_breakdown`, `list_changes`, `get_commit_diff`, `find_similar_incidents`
   (Oracle vector search), `search_runbooks`, `get_dependencies`. Loop stops at a final
   answer, 12 tool calls or 90 seconds; every step saved in `agent_step`. Output
   `RcaReport`: summary, hypotheses[] (cause, confidence, evidence[], ruled_out_because),
   blast_radius, suggested_fix, rollback_candidate, next_checks[]; parsed into a Java record,
   one retry on invalid output.

Guardrails: mask secrets and personal data before any LLM call; read-only tools, a rollback
is only a Slack button a human clicks (ADR-004); cost cap per incident (about 200k tokens);
version prompts in Git and store `model_id` and `prompt_ver` on each hypothesis; if Bedrock
fails, post the correlation ranking marked "no AI analysis". Learning loop: responders mark
hypotheses correct, partial or wrong; resolved incidents are embedded for similarity search.

### Chaos scenarios and evaluation

| # | Scenario | Injection | Correct root cause |
| --- | --- | --- | --- |
| 1 | Bad deploy | payment-svc build that throws on a null field | That deploy in payment-svc |
| 2 | Slow query | Drop an index on the inventory table | Missing index |
| 3 | Memory leak | Flag that caches every request | Feature flag in notify-svc |
| 4 | Connection pool exhaustion | Hikari pool size 2 (`DB_POOL_SIZE`) | Config change |
| 5 | Downstream latency | 2 s delay on inventory-svc | Network delay on inventory-svc (alert fires on order-svc) |
| 6 | Retry storm | Lower timeout + aggressive retries in order-svc | order-svc retry config (alert fires on payment-svc) |
| 7 | Database lock | Long transaction holding a row lock | Blocking transaction |
| 8 | Expired credential | Rotate a secret without updating the service | Stale secret in notify-svc |
| 9 | CPU throttling | Lower Kubernetes CPU limit | Resource limit change |
| 10 | Noise | Normal traffic peak | No incident should open |

Run each 5 times under k6 load. Targets: top-1 accuracy ≥ 80%, top-3 ≥ 95%, detect < 90 s,
diagnose < 3 min, false positives < 1 per day, cost < $0.10 per incident. Compare against
two baselines: correlation ranking alone, and the LLM without tools.

### Roadmap (weeks 3 to 14)

| Week | Build | Show at the end |
| --- | --- | --- |
| 3 | Collector → Kafka topics; ClickHouse tables with Kafka engine sink; Grafana on ClickHouse; turn on agent metrics and logs export | Live p95 and error-rate dashboard |
| 4 | chaos-svc with scenarios 1, 2 and 5; `chaos_run` ground truth in Oracle 23ai Free | Break a service on command and see it in Grafana |
| 5 | Flink job: windows, robust z-score baselines, `anomaly.detected` | Anomaly events within 60 s of a failure |
| 6 | ml-svc: Isolation Forest, Drain3; Redis dedup | Fewer false alarms; new log patterns flagged |
| 7 | incident-svc with Temporal; Oracle schema; change-tracker with GitHub webhooks | Incidents grouped and stored with related changes |
| 8 | correlation-svc scoring; service dependency graph from traces | Ranked suspect list per incident |
| 9 | Spring AI on Bedrock; first 5 tools; `RcaReport` | Agent writes a report for scenario 1 |
| 10 | Remaining tools; Oracle vector search; PII masking; cost caps | Correct reports on scenarios 1, 2, 5 |
| 11 | notify-gateway (Slack, Jira); Next.js dashboard | Failure to Slack message end to end |
| 12 | Keycloak auth and roles; feedback; postmortems; scenarios 6–10 | Full feature set locally |
| 13 | Terraform (AWS + OCI), Helm, GitHub Actions, Argo CD, deploy to EKS | Running on AWS from one pipeline |
| 14 | 50 chaos runs; accuracy and timing report; baselines; README; 5-minute demo video | Public repo, results table, demo video |

If time runs short, cut in this order: Temporal (plain state machine), Argo CD (deploy from
Actions), Jira, OCI (Oracle Free container on EKS). Never cut the chaos evaluation or the docs.
Cloud cost: spot nodes, run only for demos, `terraform destroy` after, AWS Budget alert at $30/month.

## 10. Next step: week 3 in detail

Goal: telemetry lands in ClickHouse through Kafka, and Grafana shows live p95 latency and
error rate per service.

1. **Turn on metrics and logs** from the agent: in `scripts/run-local.*` drop
   `OTEL_METRICS_EXPORTER=none` and `OTEL_LOGS_EXPORTER=none` (ADR-008 says week 3 does this).
2. **Collector → Kafka:** add the `kafka` exporter (contrib image already has it) with three
   pipelines writing `otel.spans`, `otel.logs`, `otel.metrics` to Redpanda (`redpanda:9092`).
   Choose the encoding (OTLP JSON is easiest for ClickHouse's Kafka engine; OTLP protobuf is
   smaller): record the choice in a new ADR. Keep the Jaeger export for traces. Add the topics
   to `topics-init`.
3. **ClickHouse** container in `docker-compose.yml` (pin a version, add a healthcheck), with
   SQL under `infra/local/clickhouse/`: Kafka engine tables reading the topics, materialized
   views flattening into MergeTree tables (spans, logs, metrics) partitioned by day, ordered
   by service and time, with a TTL. Mind memory: the laptop has under 6 GB.
4. **Grafana** container with the ClickHouse data source and a provisioned dashboard
   (p95 latency and error rate per service and endpoint, request rate, Kafka consumer lag).
   Remember the blueprint moves Grafana to port 3001 later (the web app takes 3000).
5. **Verify:** run k6 at a low rate, see rows arrive in ClickHouse
   (`SELECT count() FROM ...`), watch the dashboard, stop payment-svc and see the error rate jump.
6. **Docs:** update run guide and tracing guide, events reference (the `otel.*` topics),
   new ADR(s), a data page for the ClickHouse tables, glossary terms, README tech table and
   "What works today", architecture diagram, progress page.
7. **Release:** commit (no Claude trailer), tag `week-03`, push, check CI.

## 11. Known limits and open items

- Orders can stay `PENDING` if order-svc crashes between saves; no reconciler yet (ADR-007).
- If releasing a reservation fails, the stock stays held; no cleanup job yet.
- `OrderConfirmed` is published after commit without an outbox; a Kafka outage loses events (ADR-009).
- No retries on service calls yet (the APIs are idempotent, so retries are safe to add; the retry-storm chaos scenario will use them).
- Restock endpoint has no authentication (demo only); auth comes in week 12.
- No license chosen yet; ask the owner before adding one.
- The documentation plan in the blueprint also calls for: markdownlint and a link checker in
  CI, AsyncAPI-generated event docs, a data dictionary (SchemaSpy), runbooks, model card,
  evaluation reports and a CHANGELOG (release-please). Add them in the weeks the roadmap gives.

## 12. How to work with the owner

- They want progress week by week, pushed to GitHub after each verified week.
- They want everything explained in the docs so anyone can follow it.
- They read short status updates; keep chat replies brief and put detail in the docs.
- Ask before deleting files outside the repo, changing their other projects or containers,
  or anything that spends money (AWS, OCI).
