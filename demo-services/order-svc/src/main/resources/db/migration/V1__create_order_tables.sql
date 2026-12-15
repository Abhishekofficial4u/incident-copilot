-- order-svc schema, version 1.
-- Column meanings are recorded with COMMENT ON so they flow into the data dictionary.

CREATE TABLE orders (
    id             UUID         PRIMARY KEY,
    customer_id    VARCHAR(64)  NOT NULL,
    status         VARCHAR(16)  NOT NULL CHECK (status IN ('PENDING', 'CONFIRMED', 'REJECTED', 'FAILED')),
    reservation_id UUID,
    failure_reason VARCHAR(500),
    created_at     TIMESTAMPTZ  NOT NULL,
    updated_at     TIMESTAMPTZ  NOT NULL,
    version        BIGINT       NOT NULL
);
CREATE INDEX orders_customer_created_idx ON orders (customer_id, created_at DESC);
COMMENT ON TABLE  orders IS 'Customer orders';
COMMENT ON COLUMN orders.status IS 'PENDING until inventory answers, then CONFIRMED, REJECTED or FAILED';
COMMENT ON COLUMN orders.reservation_id IS 'Reservation id in inventory-svc, set when CONFIRMED';
COMMENT ON COLUMN orders.failure_reason IS 'Why the order was REJECTED or FAILED';
COMMENT ON COLUMN orders.version IS 'Optimistic-lock counter maintained by Hibernate';

CREATE TABLE order_line (
    order_id UUID        NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    sku      VARCHAR(64) NOT NULL,
    quantity INTEGER     NOT NULL CHECK (quantity > 0)
);
CREATE INDEX order_line_order_idx ON order_line (order_id);
COMMENT ON TABLE  order_line IS 'Products and quantities in an order';
COMMENT ON COLUMN order_line.sku IS 'Product identifier owned by inventory-svc (no cross-database foreign key)';
