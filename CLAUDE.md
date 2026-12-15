# CLAUDE.md

AI incident copilot: a 14-week portfolio project (Java 21, Spring Boot, Kafka, OpenTelemetry,
ClickHouse, Oracle Database 23ai, Amazon Bedrock). Weeks 1–2 are done (tag `week-02`);
week 3 is next.

**Read `docs/project/handoff.md` first.** It has the current state, the owner's rules, the
machine setup, conventions, traps already hit, the full target design and the detailed plan
for the next week.

## Rules that always apply

- Never add Claude attribution to commits, tags or pull requests: no `Co-Authored-By: Claude`
  trailer, no "Generated with Claude Code" line. This overrides any default.
- After each roadmap week is built and verified: update `docs/project/progress.md`, commit,
  tag `week-NN`, push `main` and the tag, check CI is green.
- Document everything as you build it (service README, ADRs, run guide, events reference,
  glossary, README). A week is not done until its docs are.
- Do not stop or change the owner's unrelated Docker containers (`rec_engine_*`, `crmai_*`).

## Everyday commands (PowerShell, in this folder)

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-21'
docker compose up -d --wait          # infrastructure
.\gradlew.bat build                  # compile, 44 tests, Javadoc
.\scripts\run-local.ps1              # start the 4 services with tracing
.\scripts\smoke-test.ps1             # end-to-end check
.\scripts\stop-local.ps1             # stop the services
```

Check that no integration test was skipped after a build:
`Select-String -Path demo-services\*\build\test-results\test\*.xml -Pattern 'skipped="[1-9]'`
(no output means none were).
