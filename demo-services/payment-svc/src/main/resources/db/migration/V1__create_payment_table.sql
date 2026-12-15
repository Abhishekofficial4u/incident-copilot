-- payment-svc schema, version 1.

CREATE TABLE payment (
    id             UUID        PRIMARY KEY,
    order_id       VARCHAR(64) NOT NULL UNIQUE,
    customer_id    VARCHAR(64) NOT NULL,
    amount_cents   BIGINT      NOT NULL CHECK (amount_cents > 0),
    currency       VARCHAR(3)  NOT NULL CHECK (currency ~ '^[A-Z]{3}$'),
    payment_method VARCHAR(64) NOT NULL,
    status         VARCHAR(16) NOT NULL CHECK (status IN ('AUTHORIZED', 'DECLINED')),
    auth_code      VARCHAR(32),
    decline_reason VARCHAR(64),
    created_at     TIMESTAMPTZ NOT NULL,
    version        BIGINT      NOT NULL
);
CREATE INDEX payment_customer_idx ON payment (customer_id);
COMMENT ON TABLE  payment IS 'One payment attempt per order; unique order_id makes authorizing idempotent';
COMMENT ON COLUMN payment.amount_cents IS 'Amount charged, in cents';
COMMENT ON COLUMN payment.currency IS 'ISO 4217 currency code';
COMMENT ON COLUMN payment.payment_method IS 'Payment method token (test tokens only); never a card number';
COMMENT ON COLUMN payment.status IS 'AUTHORIZED or DECLINED';
COMMENT ON COLUMN payment.auth_code IS 'Gateway authorization code, when AUTHORIZED';
COMMENT ON COLUMN payment.decline_reason IS 'Gateway decline code, when DECLINED (card_declined, insufficient_funds, amount_over_limit)';
COMMENT ON COLUMN payment.version IS 'Optimistic-lock counter maintained by Hibernate';
