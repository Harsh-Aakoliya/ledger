-- Default banks the app can link. Re-running is safe.
INSERT INTO banks (bank_name)
VALUES
    ('HDFC Bank'),
    ('SBI'),
    ('ICICI Bank'),
    ('Axis Bank'),
    ('Cash'),
    ('Varachha'),
    ('BOB')
ON CONFLICT (bank_name) DO NOTHING;
