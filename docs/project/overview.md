# Project overview and scope

Incident Copilot aims to cut the time to find the cause of a production incident from about
30 minutes to under 3. It watches telemetry from a set of microservices, detects anomalies,
links them to recent changes, and has an AI agent explain the likely root cause with evidence.

## The problem

When production breaks, on-call engineers spend most of the incident on **diagnosis**, not on
the fix. They jump between dashboards, search logs, read traces and scroll through deploy
history, trying to answer one question: *what changed, and where did it start?*

The hard part is that the service that alerts is often **not** the service that broke. A slow
database makes an upstream API time out; a retry setting in one service floods another. People
chase the symptom first.

Commercial AIOps tools (for example Datadog Watchdog or PagerDuty AIOps) address this, but they
are expensive and closed: you cannot see how they reached a conclusion. Incident Copilot is an
open, explainable version, built end to end.

## Who it is for

| User | What they need from it |
| --- | --- |
| On-call engineer | A likely root cause, with the evidence, within minutes of an alert |
| Service owner | Which change (deploy, config, flag) most likely caused a regression |
| Engineering lead | Accurate postmortems and a record of recurring causes |
| SRE / platform team | One place that connects telemetry, changes and past incidents |

## How it works, in one paragraph

Demo services emit logs, metrics and traces through OpenTelemetry into Kafka. Statistical and ML
detectors flag anomalies in real time and group them into incidents. A correlation step ranks
suspect causes by timing, service-dependency distance and change risk. An AI agent then
investigates the top suspects with read-only tools (querying logs, traces, metrics, deploy
diffs, similar past incidents and runbooks) and writes a root-cause report with cited evidence,
a confidence score and a suggested fix. The report goes to Slack and Jira; a human approves any
action. See [Architecture overview](../architecture/overview.md).

## Goals

1. Collect logs, metrics and traces from 4 demo services with OpenTelemetry.
2. Detect anomalies (p95 latency, error rate, saturation, new log patterns) within 60 seconds
   of onset.
3. Correlate each anomaly with deploys, config changes and upstream service failures.
4. Produce a root-cause report with evidence links, a confidence score and a suggested fix.
5. Deliver the report to Slack and Jira and draft the postmortem automatically.
6. Measure all of it against failures with a known true cause.

## Success criteria

The project is done when all of these hold, measured over repeated runs of 10 injected failure
scenarios:

| Measure | Target |
| --- | --- |
| Root cause correct as the top hypothesis | at least 8 of 10 scenarios |
| Root cause in the top 3 hypotheses | at least 95% of runs |
| Time from failure to incident opened | under 90 seconds |
| Time from failure to root-cause report | under 3 minutes (median) |
| False incidents during normal traffic | under 1 per day |
| AI cost per incident | under $0.10 |
| Deployment | whole system on AWS EKS with one `terraform apply` and a CI pipeline |
| Documentation | a newcomer can run the system in 30 minutes and find every component, decision, API and table explained |

The AI agent is also compared against two baselines: the correlation ranking alone (no AI) and
the LLM with no tools. The difference shows what the agent actually adds.

## Scope

### In scope (version 1)

| Area | Included |
| --- | --- |
| Demo system | 4 Java services (orders, inventory, payments, notifications) with realistic failure modes |
| Failure injection | 10 scripted chaos scenarios, each recording its true cause for evaluation |
| Telemetry | OpenTelemetry logs, metrics and traces; Kafka; ClickHouse storage, kept 14 days |
| Detection | Statistical baselines (Flink), Isolation Forest, log-pattern mining, alert deduplication |
| Change tracking | Deploys and config changes from GitHub and Kubernetes |
| Incident handling | Grouping anomalies into incidents; lifecycle workflow; Oracle Database 23ai knowledge store |
| Correlation | Non-AI ranking of suspect causes |
| AI diagnosis | Tool-calling agent on Amazon Bedrock with Oracle AI Vector Search over past incidents and runbooks |
| Output | Slack messages with action buttons, Jira tickets, postmortem drafts, web dashboard |
| Feedback | Responders mark hypotheses correct, partial or wrong; feedback improves future results |
| Platform | Docker Compose locally; AWS EKS + OCI Autonomous Database in the cloud; Terraform; CI/CD |
| Security | Keycloak sign-in with roles; secrets manager; PII masking before any AI call |
| Evaluation | Automated accuracy and timing report across chaos runs |

### Out of scope (version 1)

| Excluded | Why | Possible later |
| --- | --- | --- |
| Automatic remediation without human approval | Wrong actions during an incident make it worse ([ADR-004](../architecture/adr/ADR-004-read-only-agent-tools.md)) | Rollback after one-click approval |
| Multi-tenant SaaS, billing | Not needed to prove the idea | Per-team data isolation |
| Agents other than OpenTelemetry | OpenTelemetry is the industry standard | Adapters for vendor agents |
| Production-scale load (thousands of services) | Laptop and small-cluster budget | Sharding and sampling plan in the docs |
| Mobile app | Slack covers on-call alerts | |

## Assumptions and constraints

- **Budget:** cloud cost kept under about $30 per month by running the cloud environment only for
  demos and evaluation, on spot instances, with a budget alert.
- **Time:** 14 weeks at about 15–20 hours a week. See [Progress](progress.md).
- **Data:** no real customer data; all traffic is generated, all failures are injected.
- **AI provider:** Amazon Bedrock, with OCI Generative AI as an alternative; detection keeps
  working if the AI provider is down.

## Risks

| Risk | Effect | Mitigation |
| --- | --- | --- |
| AI states a wrong cause confidently | Responders chase the wrong fix | Every claim must cite evidence ids that are checked; confidence is shown; non-AI ranking as a cross-check |
| Too many false alarms | People ignore the tool | Robust baselines, 3-minute persistence rule, deduplication, false-positive rate tracked |
| Cloud costs grow | Project paused | Local-first development, spot nodes, `terraform destroy` after demos, budget alert |
| Scope creep | Weeks slip | Fixed cut order in the roadmap; chaos evaluation and docs are never cut |
