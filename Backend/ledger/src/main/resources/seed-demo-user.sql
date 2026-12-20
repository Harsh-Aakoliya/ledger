-- Seed two dummy users on the Dev/testing branch only.
-- Safe to re-run: it deletes and recreates these two mobile numbers.
--
-- Login:
--   9000000001  Demo User     full data
--   9000000002  Empty User    no banks, categories, cards, or transactions
--
-- Requires migrate-user-categories.sql and migrate-cards.sql to already be applied.

BEGIN;

INSERT INTO banks (bank_name)
VALUES ('HDFC Bank'), ('SBI'), ('ICICI Bank'), ('Cash')
ON CONFLICT (bank_name) DO NOTHING;

-- Remove previous demo data, children first.
DELETE FROM transactions
WHERE bank_user_id IN (
    SELECT bu.bank_user_id
    FROM bank_users bu
    JOIN users u ON u.user_id = bu.user_id
    WHERE u.mobile_number IN ('9000000001', '9000000002')
);

DELETE FROM card_categories
WHERE card_id IN (
    SELECT c.card_id
    FROM cards c
    JOIN users u ON u.user_id = c.user_id
    WHERE u.mobile_number IN ('9000000001', '9000000002')
);

DELETE FROM cards
WHERE user_id IN (SELECT user_id FROM users WHERE mobile_number IN ('9000000001', '9000000002'));

DELETE FROM transaction_categories
WHERE user_id IN (SELECT user_id FROM users WHERE mobile_number IN ('9000000001', '9000000002'));

DELETE FROM bank_users
WHERE user_id IN (SELECT user_id FROM users WHERE mobile_number IN ('9000000001', '9000000002'));

DELETE FROM users
WHERE mobile_number IN ('9000000001', '9000000002');

INSERT INTO users (mobile_number, name)
VALUES ('9000000001', 'Demo User'),
       ('9000000002', 'Empty User');

-- Demo User banks: three active, one removed. Removed-bank transactions stay in the list.
INSERT INTO bank_users (user_id, bank_id, opening_balance, is_active)
SELECT u.user_id, b.bank_id, v.opening, v.active
FROM users u
JOIN (
    VALUES
        ('HDFC Bank', 50000.00, TRUE),
        ('SBI', 10000.00, TRUE),
        ('Cash', 2000.00, TRUE),
        ('ICICI Bank', 8000.00, FALSE)
) AS v(bank_name, opening, active) ON TRUE
JOIN banks b ON b.bank_name = v.bank_name
WHERE u.mobile_number = '9000000001';

INSERT INTO transaction_categories (user_id, category)
SELECT u.user_id, v.category
FROM users u
JOIN (
    VALUES
        ('Salary'),
        ('Interest'),
        ('Rent received'),
        ('Shopping'),
        ('Uber'),
        ('Ola'),
        ('Metro'),
        ('Rent paid'),
        ('Food'),
        ('Stocks'),
        ('SIP'),
        ('Insurance'),
        ('Gift'),
        ('Bonus')
) AS v(category) ON TRUE
WHERE u.mobile_number = '9000000001';

INSERT INTO cards (user_id, card_name)
SELECT u.user_id, v.card_name
FROM users u
JOIN (
    VALUES
        ('Income'),
        ('Expenses'),
        ('Investment'),
        ('Travelling')
) AS v(card_name) ON TRUE
WHERE u.mobile_number = '9000000001';

INSERT INTO card_categories (card_id, category_id)
SELECT c.card_id, cat.category_id
FROM users u
JOIN cards c ON c.user_id = u.user_id
JOIN transaction_categories cat ON cat.user_id = u.user_id
JOIN (
    VALUES
        ('Income', 'Salary'),
        ('Income', 'Interest'),
        ('Income', 'Rent received'),
        ('Income', 'Bonus'),          -- on the card, but no transactions
        ('Expenses', 'Shopping'),
        ('Expenses', 'Uber'),         -- also on Travelling
        ('Expenses', 'Ola'),
        ('Expenses', 'Metro'),
        ('Expenses', 'Rent paid'),
        ('Expenses', 'Food'),
        ('Investment', 'Stocks'),
        ('Investment', 'SIP'),
        ('Investment', 'Insurance'),
        ('Travelling', 'Uber'),
        ('Travelling', 'Ola'),
        ('Travelling', 'Metro')
) AS v(card_name, category) ON c.card_name = v.card_name AND cat.category = v.category
WHERE u.mobile_number = '9000000001';

INSERT INTO transactions (
    bank_user_id, transaction_type, transaction_amount, transaction_category_id,
    transaction_details, transaction_date
)
SELECT bu.bank_user_id, v.txn_type, v.amount, cat.category_id, v.details, v.txn_date
FROM users u
JOIN (
    VALUES
        -- This month: income
        ('HDFC Bank', 'CREDIT', 80000.00, 'Salary', 'This month salary', LEAST(DATE_TRUNC('month', CURRENT_DATE)::date + 1, CURRENT_DATE)),
        ('SBI', 'CREDIT', 250.00, 'Interest', NULL, CURRENT_DATE - 3),
        ('HDFC Bank', 'CREDIT', 15000.00, 'Rent received', 'Flat 12B', CURRENT_DATE - 5),

        -- This month: expenses, including a refund on the same category
        ('HDFC Bank', 'DEBIT', 18000.00, 'Rent paid', 'December rent', CURRENT_DATE - 4),
        ('Cash', 'DEBIT', 350.00, 'Food', 'Lunch', CURRENT_DATE),
        ('HDFC Bank', 'DEBIT', 2200.00, 'Shopping', 'Clothes', CURRENT_DATE - 2),
        ('HDFC Bank', 'CREDIT', 400.00, 'Shopping', 'Returned shirt', CURRENT_DATE - 1),

        -- Shared travel categories: counted on both Expenses and Travelling
        ('Cash', 'DEBIT', 180.00, 'Uber', 'Airport drop', CURRENT_DATE - 1),
        ('SBI', 'DEBIT', 220.00, 'Ola', NULL, CURRENT_DATE - 2),
        ('Cash', 'DEBIT', 60.00, 'Metro', 'Office commute', CURRENT_DATE),

        -- This month: investment
        ('HDFC Bank', 'DEBIT', 5000.00, 'Stocks', 'Index fund buy', CURRENT_DATE - 6),
        ('HDFC Bank', 'DEBIT', 3000.00, 'SIP', NULL, CURRENT_DATE - 6),
        ('HDFC Bank', 'DEBIT', 1200.00, 'Insurance', 'Term plan', CURRENT_DATE - 7),

        -- Not on any card: visible in the transaction list only
        ('Cash', 'DEBIT', 500.00, 'Gift', 'Birthday', CURRENT_DATE - 8),

        -- Previous month: hidden on home cards, visible on card All time
        ('HDFC Bank', 'CREDIT', 80000.00, 'Salary', 'November salary', (DATE_TRUNC('month', CURRENT_DATE) - INTERVAL '1 month')::date + 1),
        ('HDFC Bank', 'DEBIT', 300.00, 'Uber', 'Last month ride', (DATE_TRUNC('month', CURRENT_DATE) - INTERVAL '5 days')::date),

        -- Removed bank: kept in the transaction list, not shown in Banks
        ('ICICI Bank', 'DEBIT', 100.00, 'Food', 'Old ICICI spend', (DATE_TRUNC('month', CURRENT_DATE) - INTERVAL '10 days')::date)
) AS v(bank_name, txn_type, amount, category, details, txn_date) ON TRUE
JOIN banks b ON b.bank_name = v.bank_name
JOIN bank_users bu ON bu.user_id = u.user_id AND bu.bank_id = b.bank_id
JOIN transaction_categories cat ON cat.user_id = u.user_id AND cat.category = v.category
WHERE u.mobile_number = '9000000001';

COMMIT;
