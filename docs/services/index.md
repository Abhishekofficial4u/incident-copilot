# Services

Each service's README is the reference for it: what it owns, its API, data, configuration,
tests, metrics and known limits. They live next to the code and are included here.

| Service | Port | Owns | State |
| --- | --- | --- | --- |
| [order-svc](order-svc.md) | 8081 | Orders, `orders.events` topic | Built (weeks 1–2) |
| [inventory-svc](inventory-svc.md) | 8082 | Products, prices, stock and reservations | Built (weeks 1–2) |
| [payment-svc](payment-svc.md) | 8083 | Payments | Built (week 2) |
| [notify-svc](notify-svc.md) | 8084 | Customer notifications | Built (week 2) |
