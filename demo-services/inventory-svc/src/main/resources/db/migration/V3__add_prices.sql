-- Adds prices so orders have an amount to charge (payment-svc, week 2).
-- Money is stored as whole cents (BIGINT) to avoid floating-point rounding.

ALTER TABLE inventory_item ADD COLUMN price_cents BIGINT NOT NULL DEFAULT 0 CHECK (price_cents >= 0);
COMMENT ON COLUMN inventory_item.price_cents IS 'Price of one unit in cents';

ALTER TABLE reservation_line ADD COLUMN unit_price_cents BIGINT NOT NULL DEFAULT 0 CHECK (unit_price_cents >= 0);
COMMENT ON COLUMN reservation_line.unit_price_cents IS 'Unit price at reservation time, in cents; later price changes do not affect it';

UPDATE inventory_item SET price_cents = 7999  WHERE sku = 'SKU-KEYBOARD';
UPDATE inventory_item SET price_cents = 2999  WHERE sku = 'SKU-MOUSE';
UPDATE inventory_item SET price_cents = 24999 WHERE sku = 'SKU-MONITOR';
UPDATE inventory_item SET price_cents = 14999 WHERE sku = 'SKU-HEADSET';
UPDATE inventory_item SET price_cents = 8999  WHERE sku = 'SKU-WEBCAM';
