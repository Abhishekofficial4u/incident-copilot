# Runbook template

Copy into `docs/operations/runbooks/<alert-name>.md` (from week 12). Runbooks are also loaded
into the copilot's knowledge store, so the AI agent reads the same page people do.

```markdown
# Runbook: <alert name>

Severity: SEV2   Owner: <service>   Dashboard: <link>

## What this alert means
## User impact
## First 5 minutes
1. Check ...
2. Run query ...
## Likely causes and fixes
| Symptom | Cause | Fix |
| --- | --- | --- |
## Escalate when
## Related incidents
```
