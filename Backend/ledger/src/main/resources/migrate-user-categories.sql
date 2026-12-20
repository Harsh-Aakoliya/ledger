-- Run this on the Dev/testing branch AFTER creating that branch from production.
-- Do not run it on production until the app that uses user-owned categories is ready.
--
-- What it does:
-- 1. Adds user_id to transaction_categories
-- 2. Copies each category a user already used onto that user
-- 3. Points existing transactions at the user's own category
-- 4. Removes leftover global categories
-- 5. Makes category names unique per user

BEGIN;

ALTER TABLE transaction_categories
    ADD COLUMN IF NOT EXISTS user_id BIGINT REFERENCES users(user_id);

ALTER TABLE transaction_categories
    DROP CONSTRAINT IF EXISTS transaction_categories_category_key;

INSERT INTO transaction_categories (category, user_id)
SELECT DISTINCT c.category, bu.user_id
FROM transactions t
JOIN bank_users bu ON bu.bank_user_id = t.bank_user_id
JOIN transaction_categories c ON c.category_id = t.transaction_category_id
WHERE c.user_id IS NULL
  AND NOT EXISTS (
      SELECT 1
      FROM transaction_categories existing
      WHERE existing.user_id = bu.user_id
        AND lower(existing.category) = lower(c.category)
  );

UPDATE transactions t
SET transaction_category_id = owned.category_id
FROM bank_users bu,
     transaction_categories old,
     transaction_categories owned
WHERE t.bank_user_id = bu.bank_user_id
  AND old.category_id = t.transaction_category_id
  AND old.user_id IS NULL
  AND owned.user_id = bu.user_id
  AND lower(owned.category) = lower(old.category);

DELETE FROM transaction_categories
WHERE user_id IS NULL;

ALTER TABLE transaction_categories
    ALTER COLUMN user_id SET NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_transaction_categories_user_name
    ON transaction_categories (user_id, lower(category));

CREATE INDEX IF NOT EXISTS idx_transaction_categories_user
    ON transaction_categories (user_id);

COMMIT;
