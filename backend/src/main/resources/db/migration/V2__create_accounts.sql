CREATE TABLE accounts (
    id BIGSERIAL PRIMARY KEY,

    user_id BIGINT NOT NULL,

    account_name VARCHAR(100) NOT NULL,

    account_type VARCHAR(30) NOT NULL,

    currency VARCHAR(3) NOT NULL DEFAULT 'BDT',

    balance BIGINT NOT NULL DEFAULT 0,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_account_user
        FOREIGN KEY (user_id)
        REFERENCES users(id),

    CONSTRAINT chk_account_balance
        CHECK (balance >= 0)
);

CREATE INDEX idx_accounts_user_id
    ON accounts(user_id);