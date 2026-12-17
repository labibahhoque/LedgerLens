
CREATE TABLE payments (
    id BIGSERIAL PRIMARY KEY,

    user_id BIGINT NOT NULL,
    source_account_id BIGINT NOT NULL,
    destination_account_id BIGINT NOT NULL,

    amount BIGINT NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'BDT',

    idempotency_key VARCHAR(255) NOT NULL,
    request_hash VARCHAR(64) NOT NULL,

    status VARCHAR(30) NOT NULL DEFAULT 'CREATED',

    provider_reference VARCHAR(255),
    failure_reason VARCHAR(500),

    ledger_transaction_id BIGINT UNIQUE,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_payment_user
        FOREIGN KEY (user_id) REFERENCES users(id),

    CONSTRAINT fk_payment_source_account
        FOREIGN KEY (source_account_id) REFERENCES accounts(id),

    CONSTRAINT fk_payment_destination_account
        FOREIGN KEY (destination_account_id) REFERENCES accounts(id),

    CONSTRAINT fk_payment_ledger_transaction
        FOREIGN KEY (ledger_transaction_id)
        REFERENCES ledger_transactions(id),

    CONSTRAINT uq_payment_user_idempotency
        UNIQUE (user_id, idempotency_key),

    CONSTRAINT chk_payment_amount
        CHECK (amount > 0),

    CONSTRAINT chk_payment_different_accounts
        CHECK (source_account_id <> destination_account_id),

    CONSTRAINT chk_payment_status
        CHECK (status IN (
            'CREATED',
            'PENDING',
            'SUCCESS',
            'FAILED',
            'UNKNOWN'
        ))
);

CREATE INDEX idx_payments_user_id
    ON payments(user_id);

CREATE INDEX idx_payments_source_account
    ON payments(source_account_id);

CREATE INDEX idx_payments_destination_account
    ON payments(destination_account_id);

CREATE INDEX idx_payments_status
    ON payments(status);

CREATE INDEX idx_payments_created_at
    ON payments(created_at);
