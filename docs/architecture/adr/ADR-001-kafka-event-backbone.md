# ADR-001: Kafka is the event backbone

Status: accepted
Date: 2026-12-15

## Context

Telemetry, anomalies, change events and incident updates flow between many components.
Producers and consumers will be added over 14 weeks, evaluation needs to replay past data,
and telemetry arrives in bursts during incidents (exactly when the system must not drop it).

## Options considered

1. **Direct HTTP between services.** Simple, but every new consumer changes a producer, there
   is no replay, and a slow consumer slows the producer.
2. **A message queue such as RabbitMQ.** Good routing, but messages disappear once consumed,
   so replay for evaluation is hard.
3. **Kafka.** A durable, partitioned log. Consumers read independently at their own pace and
   can re-read from any offset. Industry standard for telemetry pipelines; Flink and the
   OpenTelemetry Collector both support it natively.

## Decision

Use Kafka. Locally, run **Redpanda**, which speaks the Kafka protocol in a single small
container (no ZooKeeper or KRaft quorum to manage). In AWS, use Amazon MSK. Application code
uses only the standard Kafka client, so the broker can be swapped without code changes.

## Consequences

- New consumers (detectors, the dashboard) attach without touching producers.
- Chaos runs can be replayed through new detector versions to compare accuracy.
- One more system to run and monitor; consumer lag becomes a key health metric.
- Events need schemas and versioning (planned: Avro or Protobuf in `schemas/`).
