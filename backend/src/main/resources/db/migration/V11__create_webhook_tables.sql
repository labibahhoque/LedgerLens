
CREATE TABLE webhook_events (
    id BIGSERIAL PRIMARY KEY,

    provider_event_id VARCHAR(255) NOT NULL UNIQUE,

    payment_id BIGINT NOT NULL,

    event_type VARCHAR(100) NOT NULL,

    payload JSONB NOT NULL,

    status VARCHAR(30) NOT NULL DEFAULT 'RECEIVED',

    received_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    processed_at TIMESTAMP,

    failure_reason TEXT
);

CREATE INDEX idx_webhook_payment_id
    ON webhook_events(payment_id);

CREATE INDEX idx_webhook_status
    ON webhook_events(status);
