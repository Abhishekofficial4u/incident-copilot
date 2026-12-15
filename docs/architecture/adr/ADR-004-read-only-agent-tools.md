# ADR-004: The AI agent has read-only tools; humans approve actions

Status: accepted
Date: 2026-12-15

## Context

The agent could be given tools that act: roll back a deploy, restart a pod, change a flag.
LLMs can be wrong with confidence, and an incorrect action during an incident makes it worse.

## Options considered

1. **Fully autonomous remediation.** Fastest when right; dangerous when wrong.
2. **Read-only tools; actions as suggestions** that a person approves with one click in Slack.

## Decision

Option 2. Every agent tool only reads (metrics, logs, traces, changes, diffs, past incidents,
runbooks). A suggested rollback is shown with its evidence; executing it requires a human click,
which is recorded in the audit log.

## Consequences

- No action without a person; safe to run against real systems.
- Slightly slower mitigation than full automation.
- Auto-remediation with approval stays a possible later step.
