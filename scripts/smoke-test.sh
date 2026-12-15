#!/usr/bin/env bash
# Places three orders and checks each outcome. Both services must be running.
# Usage: bash scripts/smoke-test.sh [order-svc-url]
set -euo pipefail
ORDERS=${1:-http://localhost:8081}

check() { # name, expected status, body
  local code
  code=$(curl -s -o /tmp/smoke-body.json -w '%{http_code}' -X POST "$ORDERS/api/v1/orders" \
    -H 'Content-Type: application/json' -d "$3")
  if [[ "$code" == "$2" ]]; then echo "PASS  $1 -> $code"; else echo "FAIL  $1 -> $code (expected $2)"; cat /tmp/smoke-body.json; echo; exit 1; fi
}

check "in-stock order is confirmed" 201 '{"customerId":"smoke","lines":[{"sku":"SKU-MOUSE","quantity":1}]}'
check "too many webcams is rejected" 409 '{"customerId":"smoke","lines":[{"sku":"SKU-WEBCAM","quantity":6}]}'
check "unknown product is rejected"  409 '{"customerId":"smoke","lines":[{"sku":"SKU-NOPE","quantity":1}]}'
check "invalid request is refused"   400 '{"customerId":"","lines":[]}'
echo "Smoke test passed. Stop inventory-svc and run it again to see 503 FAILED orders."
