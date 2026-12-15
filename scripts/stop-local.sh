#!/usr/bin/env bash
# Stops services started by scripts/run-local.sh (or run-local.ps1).
# Usage: bash scripts/stop-local.sh               # all of them
#        bash scripts/stop-local.sh payment-svc   # only the ones named
set -uo pipefail
cd "$(dirname "$0")/.."

names=("$@")
if [ ${#names[@]} -eq 0 ]; then
  for f in build/run/*.pid; do [ -e "$f" ] && names+=("$(basename "$f" .pid)"); done
fi

for name in "${names[@]}"; do
  f=build/run/$name.pid
  [ -e "$f" ] || { echo "$name: not started by run-local (no $f)"; continue; }
  pid=$(cat "$f")
  if command -v taskkill.exe > /dev/null; then
    taskkill.exe //F //PID "$pid" > /dev/null 2>&1   # Windows (Git Bash): pid files hold Windows ids
  else
    kill "$pid" 2> /dev/null                          # macOS, Linux: graceful shutdown
  fi && echo "stopped $name (pid $pid)" || echo "$name was not running (pid $pid)"
  rm -f "$f"
done
