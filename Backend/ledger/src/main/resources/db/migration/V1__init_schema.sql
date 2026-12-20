-- Applied automatically by Flyway when the backend starts.
-- Safe on an empty database and on a database that already has these tables.

CREATE TABLE IF NOT EXISTS banks (
    bank_id    BIGSERIAL PRIMARY KEY,
    bank_name  VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS users (
    user_id        BIGSERIAL PRIMARY KEY,
    mobile_number  VARCHAR(20) NOT NULL UNIQUE,
    name           VARCHAR(100) NOT NULL,
    registered_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS transaction_categories (
    category_id BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NOT NULL REFERENCES users(user_id),
    category    VARCHAR(50) NOT NULL
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_transaction_categories_user_name
    ON transaction_categories (user_id, lower(category));
CREATE INDEX IF NOT EXISTS idx_transaction_categories_user ON transaction_categories (user_id);

CREATE TABLE IF NOT EXISTS bank_users (
    bank_user_id     BIGSERIAL PRIMARY KEY,
    user_id          BIGINT NOT NULL REFERENCES users(user_id),
    bank_id          BIGINT NOT NULL REFERENCES banks(bank_id),
    opening_balance  NUMERIC(15,2) NOT NULL DEFAULT 0,
    is_active        BOOLEAN NOT NULL DEFAULT TRUE,
    linked_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (user_id, bank_id)
);

CREATE TABLE IF NOT EXISTS transactions (
    transaction_id           BIGSERIAL PRIMARY KEY,
    bank_user_id             BIGINT NOT NULL REFERENCES bank_users(bank_user_id),
    transaction_type         VARCHAR(6) NOT NULL CHECK (transaction_type IN ('CREDIT', 'DEBIT')),
    transaction_amount       NUMERIC(15,2) NOT NULL CHECK (transaction_amount > 0),
    transaction_category_id  BIGINT NOT NULL REFERENCES transaction_categories(category_id),
    transaction_details      VARCHAR(500),
    transaction_date         DATE NOT NULL,
    created_at               TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_transactions_bank_user ON transactions(bank_user_id);
CREATE INDEX IF NOT EXISTS idx_bank_users_user ON bank_users(user_id);

CREATE TABLE IF NOT EXISTS cards (
    card_id     BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NOT NULL REFERENCES users(user_id),
    card_name   VARCHAR(50) NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_cards_user_name ON cards (user_id, lower(card_name));
CREATE INDEX IF NOT EXISTS idx_cards_user ON cards (user_id);

CREATE TABLE IF NOT EXISTS card_categories (
    card_id     BIGINT NOT NULL REFERENCES cards(card_id) ON DELETE CASCADE,
    category_id BIGINT NOT NULL REFERENCES transaction_categories(category_id) ON DELETE CASCADE,
    PRIMARY KEY (card_id, category_id)
);

CREATE INDEX IF NOT EXISTS idx_card_categories_category ON card_categories (category_id);
