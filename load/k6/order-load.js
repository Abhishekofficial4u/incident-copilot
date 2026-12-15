// Steady order traffic for the demo shop.
//
// Sends a realistic mix of orders to order-svc at a fixed rate and checks every answer.
// It gives the services a normal "baseline" to compare against when chaos is injected
// (week 10), and it fills Jaeger with traces to explore.
//
// Run with Docker (nothing to install):   docker compose run --rm k6
// Or with a local k6:                     k6 run load/k6/order-load.js
// Settings (environment variables): BASE_URL, INVENTORY_URL, RATE (orders/s), DURATION,
// P95_MS (latency goal for successful orders, default 800; raise it on a slow laptop).

import http from 'k6/http';
import { check } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8081';
const INVENTORY_URL = __ENV.INVENTORY_URL || 'http://localhost:8082';
const RATE = Number(__ENV.RATE || 10);
const DURATION = __ENV.DURATION || '1m';
const P95_MS = Number(__ENV.P95_MS || 800);

export const options = {
  scenarios: {
    orders: {
      executor: 'constant-arrival-rate', // fixed orders per second, however slow the services get
      rate: RATE,
      timeUnit: '1s',
      duration: DURATION,
      preAllocatedVUs: 20,
      maxVUs: 100,
    },
  },
  thresholds: {
    // Every response must be one the mix expects (201, 402 or 409); anything else is an error.
    http_req_failed: ['rate<0.01'],
    checks: ['rate>0.99'],
    'http_req_duration{expected_response:true}': [`p(95)<${P95_MS}`],
  },
};

// 402 (declined) and 409 (out of stock) are correct answers for part of the mix, not failures.
http.setResponseCallback(http.expectedStatuses(201, 402, 409));

// What a typical minute of shopping looks like. weight = share of orders.
const MIX = [
  { weight: 50, name: 'single item', expect: 201, lines: [['SKU-MOUSE', 1]] },
  { weight: 25, name: 'desk setup', expect: 201, lines: [['SKU-KEYBOARD', 1], ['SKU-MOUSE', 1], ['SKU-MONITOR', 1]] },
  { weight: 10, name: 'headset', expect: 201, lines: [['SKU-HEADSET', 2]] },
  { weight: 8, name: 'card declined', expect: 402, lines: [['SKU-MOUSE', 1]], paymentMethod: 'tok_decline' },
  { weight: 7, name: 'too many webcams', expect: 409, lines: [['SKU-WEBCAM', 1000]] },
];
const TOTAL_WEIGHT = MIX.reduce((sum, m) => sum + m.weight, 0);

function pick() {
  let r = Math.random() * TOTAL_WEIGHT;
  for (const m of MIX) {
    r -= m.weight;
    if (r < 0) return m;
  }
  return MIX[0];
}

// Runs once before the test: top up stock so a long run never empties the shelves.
export function setup() {
  for (const sku of ['SKU-MOUSE', 'SKU-KEYBOARD', 'SKU-MONITOR', 'SKU-HEADSET']) {
    const res = http.post(`${INVENTORY_URL}/api/v1/inventory/${sku}/restock`,
      JSON.stringify({ quantity: 100000 }), {
        headers: { 'Content-Type': 'application/json' },
        responseCallback: http.expectedStatuses(200), // restock answers 200, unlike orders
      });
    if (res.status !== 200) throw new Error(`restock ${sku} failed: ${res.status} ${res.body}`);
  }
}

export default function () {
  const m = pick();
  const body = {
    customerId: `load-${__VU}`,
    lines: m.lines.map(([sku, quantity]) => ({ sku, quantity })),
  };
  if (m.paymentMethod) body.paymentMethod = m.paymentMethod;

  const res = http.post(`${BASE_URL}/api/v1/orders`, JSON.stringify(body), {
    headers: { 'Content-Type': 'application/json' },
    tags: { kind: m.name },
  });
  check(res, { [`${m.name}: ${m.expect}`]: (r) => r.status === m.expect });
}
