CREATE TABLE ledger_transactions (
    id BIGSERIAL PRIMARY KEY,
    transaction_reference VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(255) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reversal_of_id BIGINT,

    CONSTRAINT fk_transaction_reversal
        FOREIGN KEY (reversal_of_id)
        REFERENCES ledger_transactions(id)
);

CREATE TABLE journal_entries (
    id BIGSERIAL PRIMARY KEY,
    transaction_id BIGINT NOT NULL,
    account_id BIGINT NOT NULL,
    entry_type VARCHAR(20) NOT NULL,
    amount BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_journal_transaction
        FOREIGN KEY (transaction_id)
        REFERENCES ledger_transactions(id),

    CONSTRAINT fk_journal_account
        FOREIGN KEY (account_id)
        REFERENCES accounts(id),

    CONSTRAINT chk_journal_amount
        CHECK (amount > 0),

    CONSTRAINT chk_journal_entry_type
        CHECK (entry_type IN ('DEBIT', 'CREDIT'))
);

CREATE INDEX idx_journal_transaction_id
    ON journal_entries(transaction_id);

CREATE INDEX idx_journal_account_id
    ON journal_entries(account_id);

CREATE INDEX idx_ledger_transaction_created
    ON ledger_transactions(created_at);