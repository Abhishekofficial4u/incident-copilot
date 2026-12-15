-- inventory-svc schema, version 1.
-- Column meanings are recorded with COMMENT ON so they flow into the data dictionary.

CREATE TABLE inventory_item (
    sku           VARCHAR(64)  PRIMARY KEY,
    name          VARCHAR(200) NOT NULL,
    available_qty INTEGER      NOT NULL CHECK (available_qty >= 0),
    reserved_qty  INTEGER      NOT NULL DEFAULT 0 CHECK (reserved_qty >= 0),
    version       BIGINT       NOT NULL DEFAULT 0
);
COMMENT ON TABLE  inventory_item IS 'Stock level per product';
COMMENT ON COLUMN inventory_item.sku IS 'Product identifier (stock keeping unit)';
COMMENT ON COLUMN inventory_item.available_qty IS 'Units that can still be sold';
COMMENT ON COLUMN inventory_item.reserved_qty IS 'Units held for open orders';
COMMENT ON COLUMN inventory_item.version IS 'Optimistic-lock counter maintained by Hibernate';

CREATE TABLE reservation (
    id         UUID        PRIMARY KEY,
    order_id   VARCHAR(64) NOT NULL UNIQUE,
    status     VARCHAR(16) NOT NULL CHECK (status IN ('ACTIVE', 'RELEASED')),
    created_at TIMESTAMPTZ NOT NULL
);
COMMENT ON TABLE  reservation IS 'Stock held for one order; one row per order id makes reserving idempotent';
COMMENT ON COLUMN reservation.order_id IS 'Order id from order-svc';
COMMENT ON COLUMN reservation.status IS 'ACTIVE = stock held, RELEASED = stock returned';

CREATE TABLE reservation_line (
    reservation_id UUID        NOT NULL REFERENCES reservation (id) ON DELETE CASCADE,
    sku            VARCHAR(64) NOT NULL REFERENCES inventory_item (sku),
    quantity       INTEGER     NOT NULL CHECK (quantity > 0)
);
CREATE INDEX reservation_line_reservation_idx ON reservation_line (reservation_id);
COMMENT ON TABLE reservation_line IS 'Products and quantities inside a reservation';
