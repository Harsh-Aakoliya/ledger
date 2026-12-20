-- Reference schema. The backend applies db/migration on startup, so this file is optional.
-- Categories are created by each user from the app.

CREATE TABLE banks (
    bank_id    BIGSERIAL PRIMARY KEY,
    bank_name  VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE users (
    user_id        BIGSERIAL PRIMARY KEY,
    mobile_number  VARCHAR(20) NOT NULL UNIQUE,
    name           VARCHAR(100) NOT NULL,
    registered_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE transaction_categories (
    category_id BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NOT NULL REFERENCES users(user_id),
    category    VARCHAR(50) NOT NULL
);

CREATE UNIQUE INDEX uq_transaction_categories_user_name
    ON transaction_categories (user_id, lower(category));
CREATE INDEX idx_transaction_categories_user ON transaction_categories (user_id);

CREATE TABLE bank_users (
    bank_user_id     BIGSERIAL PRIMARY KEY,
    user_id          BIGINT NOT NULL REFERENCES users(user_id),
    bank_id          BIGINT NOT NULL REFERENCES banks(bank_id),
    opening_balance  NUMERIC(15,2) NOT NULL DEFAULT 0,
    is_active        BOOLEAN NOT NULL DEFAULT TRUE,   -- false = bank removed by user (soft delete)
    linked_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (user_id, bank_id)
);

CREATE TABLE transactions (
    transaction_id           BIGSERIAL PRIMARY KEY,
    bank_user_id             BIGINT NOT NULL REFERENCES bank_users(bank_user_id),
    transaction_type         VARCHAR(6) NOT NULL CHECK (transaction_type IN ('CREDIT', 'DEBIT')),
    transaction_amount       NUMERIC(15,2) NOT NULL CHECK (transaction_amount > 0),
    transaction_category_id  BIGINT NOT NULL REFERENCES transaction_categories(category_id),
    transaction_details      VARCHAR(500),
    transaction_date         DATE NOT NULL,                      -- date chosen by the user
    created_at               TIMESTAMPTZ NOT NULL DEFAULT now(), -- when the row was created
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT now()  -- when the row was last modified
);

CREATE INDEX idx_transactions_bank_user ON transactions(bank_user_id);
CREATE INDEX idx_bank_users_user ON bank_users(user_id);

-- Cards group categories for visualisation. The same category can sit on more than one card.
CREATE TABLE cards (
    card_id     BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NOT NULL REFERENCES users(user_id),
    card_name   VARCHAR(50) NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX uq_cards_user_name ON cards (user_id, lower(card_name));
CREATE INDEX idx_cards_user ON cards (user_id);

CREATE TABLE card_categories (
    card_id     BIGINT NOT NULL REFERENCES cards(card_id) ON DELETE CASCADE,
    category_id BIGINT NOT NULL REFERENCES transaction_categories(category_id) ON DELETE CASCADE,
    PRIMARY KEY (card_id, category_id)
);

CREATE INDEX idx_card_categories_category ON card_categories (category_id);

-- Example seed (edit as you like):
-- INSERT INTO banks (bank_name) VALUES ('HDFC Bank'), ('SBI'), ('ICICI Bank'), ('Axis Bank');
