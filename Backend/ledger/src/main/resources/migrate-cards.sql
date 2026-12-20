-- Run this on the Dev/testing branch AFTER migrate-user-categories.sql.
-- Do not run it on production until the app that uses cards is ready.
--
-- Cards group one or more categories for visualisation.
-- The same category can belong to more than one card.

BEGIN;

CREATE TABLE IF NOT EXISTS cards (
    card_id     BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NOT NULL REFERENCES users(user_id),
    card_name   VARCHAR(50) NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_cards_user_name
    ON cards (user_id, lower(card_name));
CREATE INDEX IF NOT EXISTS idx_cards_user ON cards (user_id);

CREATE TABLE IF NOT EXISTS card_categories (
    card_id     BIGINT NOT NULL REFERENCES cards(card_id) ON DELETE CASCADE,
    category_id BIGINT NOT NULL REFERENCES transaction_categories(category_id) ON DELETE CASCADE,
    PRIMARY KEY (card_id, category_id)
);

CREATE INDEX IF NOT EXISTS idx_card_categories_category ON card_categories (category_id);

COMMIT;
