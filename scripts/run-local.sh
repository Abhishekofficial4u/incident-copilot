#!/usr/bin/env bash
# Builds and starts all four demo services in the background, each with the OpenTelemetry
# Java agent, so their traces show up in Jaeger (http://localhost:16686).
# Needs the infrastructure running first: docker compose up -d --wait
# Logs: build/run/<service>.log   Stop with: bash scripts/stop-local.sh [service ...]
set -euo pipefail
cd "$(dirname "$0")/.."

./gradlew -q bootJar otelAgent
mkdir -p build/run
AGENT=build/otel/opentelemetry-javaagent.jar
# Prefer JAVA_HOME's java: the "java" on PATH can be a launcher that starts the real JVM as
# a child process, and then the recorded pid would not be the service.
JAVA=${JAVA_HOME:+$JAVA_HOME/bin/}java
# nohup keeps services alive after this terminal closes. Git Bash on Windows does not need it,
# and with it the recorded pid would be nohup's instead of Java's.
NOHUP=nohup
[ -d /proc/self ] && [ -r /proc/self/winpid ] && NOHUP=

start() { # service-name
  local name=$1 jar
  jar=$(ls demo-services/"$name"/build/libs/"$name"-*.jar | grep -v -- '-plain.jar' | head -1)
  OTEL_SERVICE_NAME=$name \
  OTEL_EXPORTER_OTLP_ENDPOINT=${OTEL_EXPORTER_OTLP_ENDPOINT:-http://localhost:4318} \
  OTEL_RESOURCE_ATTRIBUTES=service.namespace=incident-copilot,deployment.environment.name=local \
  OTEL_METRICS_EXPORTER=none OTEL_LOGS_EXPORTER=none \
    $NOHUP "$JAVA" -javaagent:"$AGENT" -jar "$jar" > build/run/"$name".log 2>&1 &
  local pid=$!
  # In Git Bash on Windows, $! is Git Bash's own id; record the Windows process id instead,
  # so the pid file also works with PowerShell's Stop-Process and scripts/stop-local.ps1.
  [ -r /proc/$pid/winpid ] && pid=$(cat /proc/$pid/winpid)
  echo "$pid" > build/run/"$name".pid
  echo "started $name (pid $(cat build/run/"$name".pid)), log: build/run/$name.log"
}

for s in inventory-svc payment-svc order-svc notify-svc; do start "$s"; done

echo "waiting for services to become ready..."
for port in 8082 8083 8081 8084; do
  for _ in $(seq 1 90); do
    curl -sf "http://localhost:$port/actuator/health/readiness" > /dev/null && { echo "  :$port ready"; break; }
    sleep 2
  done
done
