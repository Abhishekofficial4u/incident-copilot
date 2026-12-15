-- notify-svc schema, version 1.

CREATE TABLE notification (
    id          UUID          PRIMARY KEY,
    event_id    UUID          NOT NULL UNIQUE,
    customer_id VARCHAR(64)   NOT NULL,
    order_id    UUID          NOT NULL,
    channel     VARCHAR(16)   NOT NULL,
    subject     VARCHAR(200)  NOT NULL,
    body        VARCHAR(2000) NOT NULL,
    sent_at     TIMESTAMPTZ   NOT NULL,
    version     BIGINT        NOT NULL
);
CREATE INDEX notification_customer_sent_idx ON notification (customer_id, sent_at DESC);
COMMENT ON TABLE  notification IS 'Messages sent to customers';
COMMENT ON COLUMN notification.event_id IS 'Kafka event that caused it; unique, so a redelivered event is not sent twice';
COMMENT ON COLUMN notification.order_id IS 'Order id in order-svc (no cross-database foreign key)';
COMMENT ON COLUMN notification.channel IS 'Delivery channel, for example EMAIL';
COMMENT ON COLUMN notification.version IS 'Optimistic-lock counter maintained by Hibernate';
