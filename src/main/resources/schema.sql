CREATE TABLE IF NOT EXISTS product (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    category VARCHAR(80) NOT NULL,
    description VARCHAR(600) NOT NULL DEFAULT '',
    price NUMERIC(10, 2) NOT NULL CHECK (price > 0),
    offer_price NUMERIC(10, 2),
    weight VARCHAR(40) NOT NULL,
    image_url VARCHAR(1000) NOT NULL,
    stock INTEGER NOT NULL DEFAULT 0 CHECK (stock >= 0),
    badge VARCHAR(40),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS user_account (
    id BIGSERIAL PRIMARY KEY,
    login_identifier VARCHAR(254) NOT NULL UNIQUE,
    email VARCHAR(254) UNIQUE,
    phone_number VARCHAR(20) UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    role VARCHAR(16) NOT NULL CHECK (role IN ('USER', 'ADMIN')),
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE user_account ADD COLUMN IF NOT EXISTS login_identifier VARCHAR(254);
ALTER TABLE user_account ADD COLUMN IF NOT EXISTS phone_number VARCHAR(20);
ALTER TABLE user_account ADD COLUMN IF NOT EXISTS email_verified BOOLEAN NOT NULL DEFAULT FALSE;
UPDATE user_account SET login_identifier = LOWER(email) WHERE login_identifier IS NULL AND email IS NOT NULL;
ALTER TABLE user_account ALTER COLUMN login_identifier SET NOT NULL;
ALTER TABLE user_account ALTER COLUMN email DROP NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS user_account_login_identifier_uq ON user_account (login_identifier);
CREATE UNIQUE INDEX IF NOT EXISTS user_account_phone_number_uq ON user_account (phone_number);

CREATE TABLE IF NOT EXISTS account_email_token (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES user_account(id) ON DELETE CASCADE,
    token_hash CHAR(64) NOT NULL UNIQUE,
    purpose VARCHAR(24) NOT NULL CHECK (purpose IN ('VERIFY_EMAIL', 'RESET_PASSWORD')),
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS customer_order (
    id BIGSERIAL PRIMARY KEY,
    customer_identifier VARCHAR(254) NOT NULL REFERENCES user_account(login_identifier),
    customer_email VARCHAR(254) REFERENCES user_account(email),
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING_PAYMENT',
    subtotal NUMERIC(10, 2) NOT NULL,
    delivery_charge NUMERIC(10, 2) NOT NULL,
    total NUMERIC(10, 2) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE customer_order ADD COLUMN IF NOT EXISTS customer_identifier VARCHAR(254);
UPDATE customer_order o
SET customer_identifier = u.login_identifier
FROM user_account u
WHERE o.customer_identifier IS NULL AND o.customer_email = u.email;
ALTER TABLE customer_order ALTER COLUMN customer_email DROP NOT NULL;
ALTER TABLE customer_order ALTER COLUMN customer_identifier SET NOT NULL;
CREATE INDEX IF NOT EXISTS customer_order_customer_identifier_idx ON customer_order (customer_identifier);

CREATE TABLE IF NOT EXISTS order_item (
    id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES customer_order(id) ON DELETE CASCADE,
    product_id BIGINT NOT NULL REFERENCES product(id),
    product_name VARCHAR(120) NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    unit_price NUMERIC(10, 2) NOT NULL
);

CREATE TABLE IF NOT EXISTS store_settings (
    id INTEGER PRIMARY KEY CHECK (id = 1),
    delivery_charge NUMERIC(10, 2) NOT NULL DEFAULT 49,
    free_delivery_threshold NUMERIC(10, 2) NOT NULL DEFAULT 799
);

INSERT INTO store_settings (id, delivery_charge, free_delivery_threshold)
VALUES (1, 49, 799) ON CONFLICT (id) DO NOTHING;
