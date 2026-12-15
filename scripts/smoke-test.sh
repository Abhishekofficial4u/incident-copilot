#!/usr/bin/env bash
# Places orders covering every outcome, then checks the confirmed order's notification arrived.
# All four services must be running (bash scripts/run-local.sh).
# Usage: bash scripts/smoke-test.sh [order-svc-url] [notify-svc-url]
set -euo pipefail
ORDERS=${1:-http://localhost:8081}
NOTIFY=${2:-http://localhost:8084}
CUSTOMER="smoke-$(date +%s)"
BODY_FILE=$(mktemp)
trap 'rm -f "$BODY_FILE"' EXIT

check() { # name, expected status, body
  local code
  code=$(curl -s -o "$BODY_FILE" -w '%{http_code}' -X POST "$ORDERS/api/v1/orders" \
    -H 'Content-Type: application/json' -d "$3")
  if [[ "$code" == "$2" ]]; then echo "PASS  $1 -> $code"; else echo "FAIL  $1 -> $code (expected $2)"; cat "$BODY_FILE"; echo; exit 1; fi
}

check "in-stock order is confirmed"    201 "{\"customerId\":\"$CUSTOMER\",\"lines\":[{\"sku\":\"SKU-MOUSE\",\"quantity\":1}]}"
check "declined card is rejected"      402 "{\"customerId\":\"$CUSTOMER\",\"lines\":[{\"sku\":\"SKU-MOUSE\",\"quantity\":1}],\"paymentMethod\":\"tok_decline\"}"
check "too many webcams is rejected"   409 "{\"customerId\":\"$CUSTOMER\",\"lines\":[{\"sku\":\"SKU-WEBCAM\",\"quantity\":1000}]}"
check "unknown product is rejected"    409 "{\"customerId\":\"$CUSTOMER\",\"lines\":[{\"sku\":\"SKU-NOPE\",\"quantity\":1}]}"
check "invalid request is refused"     400 '{"customerId":"","lines":[]}'

# notify-svc consumes the event asynchronously; give it up to 15 seconds.
for _ in $(seq 1 15); do
  count=$(curl -s "$NOTIFY/api/v1/notifications?customerId=$CUSTOMER" | grep -o '"eventId"' | wc -l | tr -d ' ')
  [[ "$count" == "1" ]] && break
  sleep 1
done
if [[ "$count" == "1" ]]; then echo "PASS  confirmed order produced exactly one notification"
else echo "FAIL  expected 1 notification for $CUSTOMER, found $count"; exit 1; fi

echo "Smoke test passed. Stop inventory-svc or payment-svc and run it again to see 503 FAILED orders."
