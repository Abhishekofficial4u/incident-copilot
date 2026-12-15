# ADR-003: Statistical detection first; the LLM only diagnoses

Status: accepted
Date: 2026-12-15

## Context

Telemetry volume is far too large to send to a large language model continuously: it would
be slow, expensive, and noisy. But deciding *why* something broke needs reasoning across logs,
traces, changes and history, which is where an LLM helps.

## Options considered

1. **LLM watches everything.** Simple idea, unaffordable and slow in practice.
2. **Only statistics and rules.** Cheap and fast, but explanations are poor.
3. **Two layers:** cheap statistics and ML decide *that* something is wrong; an LLM agent is
   invoked once per incident to work out *why*, pulling only the data it needs.

## Decision

Option 3. Detection uses robust baselines in Flink, an Isolation Forest model and log-template
mining. A non-AI correlation score ranks suspect causes. The LLM agent starts from that ranking
and verifies it with tool calls.

## Consequences

- LLM cost scales with the number of incidents, not with traffic.
- Detection works even if the LLM provider is down; the ranking is posted alone.
- The non-AI ranking is a built-in baseline for measuring what the agent adds.
