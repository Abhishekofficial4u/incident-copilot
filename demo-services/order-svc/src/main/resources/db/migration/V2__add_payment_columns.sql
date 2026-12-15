-- Week 2: orders are now charged through payment-svc, and failures carry a machine-readable code.

ALTER TABLE orders ADD COLUMN total_cents    BIGINT CHECK (total_cents >= 0);
ALTER TABLE orders ADD COLUMN payment_method VARCHAR(64) NOT NULL DEFAULT 'tok_visa';
ALTER TABLE orders ADD COLUMN payment_id     UUID;
ALTER TABLE orders ADD COLUMN failure_code   VARCHAR(32)
    CHECK (failure_code IN ('OUT_OF_STOCK', 'PAYMENT_DECLINED', 'INVENTORY_UNAVAILABLE', 'PAYMENT_UNAVAILABLE'));

COMMENT ON COLUMN orders.status IS 'PENDING until stock and payment are settled, then CONFIRMED, REJECTED or FAILED';
COMMENT ON COLUMN orders.reservation_id IS 'Reservation id in inventory-svc, set once stock is reserved';
COMMENT ON COLUMN orders.total_cents IS 'Order total in cents, priced by inventory-svc at reservation time';
COMMENT ON COLUMN orders.payment_method IS 'Payment token charged (test tokens only); never a card number';
COMMENT ON COLUMN orders.payment_id IS 'Payment id in payment-svc, set when CONFIRMED';
COMMENT ON COLUMN orders.failure_code IS 'Machine-readable reason when REJECTED or FAILED';
