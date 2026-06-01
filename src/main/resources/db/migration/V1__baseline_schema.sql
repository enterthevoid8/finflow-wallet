-- =====================================================================
-- FinFlow Wallet — baseline schema
-- =====================================================================

CREATE TABLE users (
    id            UUID         PRIMARY KEY,
    version       BIGINT       NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ  NOT NULL,
    updated_at    TIMESTAMPTZ  NOT NULL,
    email         VARCHAR(255) NOT NULL,
    phone         VARCHAR(20)  NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    full_name     VARCHAR(150) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    kyc_status    VARCHAR(20)  NOT NULL,
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE
);
CREATE UNIQUE INDEX ix_users_email ON users (email);
CREATE UNIQUE INDEX ix_users_phone ON users (phone);

CREATE TABLE wallets (
    id            UUID         PRIMARY KEY,
    version       BIGINT       NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ  NOT NULL,
    updated_at    TIMESTAMPTZ  NOT NULL,
    user_id       UUID         NOT NULL,
    currency      VARCHAR(3)   NOT NULL,
    balance_minor BIGINT       NOT NULL DEFAULT 0,
    status        VARCHAR(20)  NOT NULL,
    CONSTRAINT fk_wallets_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT ck_wallets_balance_non_negative CHECK (balance_minor >= 0)
);
CREATE UNIQUE INDEX ix_wallets_user_id ON wallets (user_id);

CREATE TABLE wallet_transactions (
    id                    UUID         PRIMARY KEY,
    version               BIGINT       NOT NULL DEFAULT 0,
    created_at            TIMESTAMPTZ  NOT NULL,
    updated_at            TIMESTAMPTZ  NOT NULL,
    reference             VARCHAR(40)  NOT NULL,
    type                  VARCHAR(20)  NOT NULL,
    status                VARCHAR(20)  NOT NULL,
    source_wallet_id      UUID,
    destination_wallet_id UUID,
    amount_minor          BIGINT       NOT NULL,
    currency              VARCHAR(3)   NOT NULL,
    idempotency_key       VARCHAR(80)  NOT NULL,
    description           VARCHAR(255),
    CONSTRAINT ck_txn_amount_positive CHECK (amount_minor > 0)
);
CREATE UNIQUE INDEX ix_txn_reference        ON wallet_transactions (reference);
CREATE UNIQUE INDEX ix_txn_idempotency_key  ON wallet_transactions (idempotency_key);
CREATE INDEX        ix_txn_source_wallet    ON wallet_transactions (source_wallet_id);
CREATE INDEX        ix_txn_dest_wallet      ON wallet_transactions (destination_wallet_id);

CREATE TABLE ledger_entries (
    id                  UUID         PRIMARY KEY,
    version             BIGINT       NOT NULL DEFAULT 0,
    created_at          TIMESTAMPTZ  NOT NULL,
    updated_at          TIMESTAMPTZ  NOT NULL,
    transaction_id      UUID         NOT NULL,
    wallet_id           UUID         NOT NULL,
    direction           VARCHAR(10)  NOT NULL,
    amount_minor        BIGINT       NOT NULL,
    balance_after_minor BIGINT       NOT NULL,
    CONSTRAINT fk_ledger_txn    FOREIGN KEY (transaction_id) REFERENCES wallet_transactions (id),
    CONSTRAINT fk_ledger_wallet FOREIGN KEY (wallet_id)      REFERENCES wallets (id)
);
CREATE INDEX ix_ledger_wallet      ON ledger_entries (wallet_id);
CREATE INDEX ix_ledger_transaction ON ledger_entries (transaction_id);

CREATE TABLE outbox_events (
    id             UUID         PRIMARY KEY,
    version        BIGINT       NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ  NOT NULL,
    updated_at     TIMESTAMPTZ  NOT NULL,
    aggregate_type VARCHAR(60)  NOT NULL,
    aggregate_id   UUID         NOT NULL,
    event_type     VARCHAR(80)  NOT NULL,
    payload        TEXT         NOT NULL,
    status         VARCHAR(20)  NOT NULL,
    attempts       INTEGER      NOT NULL DEFAULT 0
);
CREATE INDEX ix_outbox_status ON outbox_events (status);

CREATE TABLE notifications (
    id             UUID         PRIMARY KEY,
    version        BIGINT       NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ  NOT NULL,
    updated_at     TIMESTAMPTZ  NOT NULL,
    wallet_id      UUID,
    transaction_id UUID         NOT NULL,
    message        VARCHAR(500) NOT NULL,
    read_flag      BOOLEAN      NOT NULL DEFAULT FALSE
);
CREATE INDEX        ix_notifications_wallet ON notifications (wallet_id);
CREATE UNIQUE INDEX ix_notifications_txn    ON notifications (transaction_id);
