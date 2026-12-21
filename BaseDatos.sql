-- ============================================================================
-- File: BaseDatos.sql
-- Description: PostgreSQL DDL, constraints, indexes, and seed data for
--              banking-microservices (customer-service & account-service)
-- Note: Uses separate schemas (customer_schema, account_schema) inside the
--       same PostgreSQL database initialization script for simple Docker init.
--       BCrypt hashes below correspond to seed passwords:
--         - Jose Lema:          1234
--         - Marianela Montalvo: 5678
--         - Juan Osorio:        1245
-- ============================================================================

CREATE SCHEMA IF NOT EXISTS customer_schema;
CREATE SCHEMA IF NOT EXISTS account_schema;

-- ============================================================================
-- 1. CUSTOMER SERVICE BOUNDED CONTEXT (customer_schema)
-- ============================================================================

CREATE TABLE IF NOT EXISTS customer_schema.person (
                                                      id              BIGSERIAL       PRIMARY KEY,
                                                      name            VARCHAR(150)    NOT NULL,
    gender          VARCHAR(20)     NOT NULL,
    age             INTEGER         NOT NULL,
    identification  VARCHAR(30)     NOT NULL UNIQUE,
    address         VARCHAR(255)    NOT NULL,
    phone           VARCHAR(30)     NOT NULL,
    CONSTRAINT chk_person_age    CHECK (age >= 0),
    CONSTRAINT chk_person_gender CHECK (gender IN ('M', 'F', 'OTHER'))
    );

CREATE TABLE IF NOT EXISTS customer_schema.customer (
                                                        id              BIGINT          PRIMARY KEY,
                                                        password        VARCHAR(255)    NOT NULL,
    status          BOOLEAN         NOT NULL DEFAULT TRUE,
    version         BIGINT          NOT NULL DEFAULT 1,
    CONSTRAINT fk_customer_person
    FOREIGN KEY (id) REFERENCES customer_schema.person (id)
    ON DELETE RESTRICT
    );

CREATE INDEX IF NOT EXISTS idx_person_identification
    ON customer_schema.person (identification);

CREATE INDEX IF NOT EXISTS idx_customer_status
    ON customer_schema.customer (status);

-- ============================================================================
-- 2. ACCOUNT SERVICE BOUNDED CONTEXT (account_schema)
-- ============================================================================

-- Local Anti-Corruption Layer (ACL) projection populated via Kafka events
CREATE TABLE IF NOT EXISTS account_schema.customer_ref (
                                                           customer_id     BIGINT          PRIMARY KEY,
                                                           name            VARCHAR(150)    NOT NULL,
    status          BOOLEAN         NOT NULL DEFAULT TRUE,
    version         BIGINT          NOT NULL DEFAULT 1,
    last_event_id   VARCHAR(100),
    updated_at      TIMESTAMPTZ     NOT NULL DEFAULT NOW()
    );

CREATE TABLE IF NOT EXISTS account_schema.account (
                                                      id               BIGSERIAL       PRIMARY KEY,
                                                      account_number   VARCHAR(30)     NOT NULL UNIQUE,
    account_type     VARCHAR(20)     NOT NULL,
    initial_balance  NUMERIC(19, 2)  NOT NULL DEFAULT 0.00,
    current_balance  NUMERIC(19, 2)  NOT NULL DEFAULT 0.00,
    status           BOOLEAN         NOT NULL DEFAULT TRUE,
    customer_id      BIGINT          NOT NULL,
    CONSTRAINT chk_account_type            CHECK (account_type IN ('AHORROS', 'CORRIENTE')),
    CONSTRAINT chk_account_initial_balance CHECK (initial_balance >= 0),
    CONSTRAINT chk_account_current_balance CHECK (current_balance >= 0),
    CONSTRAINT fk_account_customer_ref
    FOREIGN KEY (customer_id) REFERENCES account_schema.customer_ref (customer_id)
    ON DELETE RESTRICT
    );

CREATE TABLE IF NOT EXISTS account_schema.movement (
                                                       id               BIGSERIAL       PRIMARY KEY,
                                                       date             TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    movement_type    VARCHAR(20)     NOT NULL,
    amount           NUMERIC(19, 2)  NOT NULL,
    balance          NUMERIC(19, 2)  NOT NULL,
    account_id       BIGINT          NOT NULL,
    CONSTRAINT chk_movement_type    CHECK (movement_type IN ('DEPOSIT', 'WITHDRAWAL')),
    CONSTRAINT chk_movement_amount  CHECK (amount <> 0),
    CONSTRAINT chk_movement_balance CHECK (balance >= 0),
    CONSTRAINT fk_movement_account
    FOREIGN KEY (account_id) REFERENCES account_schema.account (id)
    ON DELETE RESTRICT
    );

CREATE TABLE IF NOT EXISTS account_schema.idempotency_key (
                                                              idempotency_key  VARCHAR(100)    PRIMARY KEY,
    movement_id      BIGINT,
    request_fingerprint VARCHAR(128),
    created_at       TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_idempotency_movement
    FOREIGN KEY (movement_id) REFERENCES account_schema.movement (id)
    ON DELETE SET NULL
    );

ALTER TABLE account_schema.idempotency_key
    ADD COLUMN IF NOT EXISTS request_fingerprint VARCHAR(128);

CREATE INDEX IF NOT EXISTS idx_account_customer_id
    ON account_schema.account (customer_id);

CREATE INDEX IF NOT EXISTS idx_account_number
    ON account_schema.account (account_number);

CREATE INDEX IF NOT EXISTS idx_movement_account_date
    ON account_schema.movement (account_id, date);

CREATE INDEX IF NOT EXISTS idx_movement_date
    ON account_schema.movement (date);

-- ============================================================================
-- 3. SEED DATA (Use Cases 1 & 2)
--    Default values applied for gender, age, and identification (ADR-11)
-- ============================================================================

INSERT INTO customer_schema.person (id, name, gender, age, identification, address, phone)
VALUES
    (1, 'Jose Lema',          'M', 32, '1001001001', 'Otavalo sn y principal',  '098254785'),
    (2, 'Marianela Montalvo', 'F', 29, '1001001002', 'Amazonas y NNUU',         '097548965'),
    (3, 'Juan Osorio',        'M', 35, '1001001003', '13 junio y Equinoccial',  '098874587')
    ON CONFLICT (id) DO NOTHING;

-- Advance sequence past seeded IDs so subsequent POST /clientes don't collide
SELECT setval(pg_get_serial_sequence('customer_schema.person', 'id'),
              COALESCE((SELECT MAX(id) FROM customer_schema.person), 1), TRUE);

-- Passwords hashed with BCrypt (1234, 5678, 1245)
INSERT INTO customer_schema.customer (id, password, status, version)
VALUES
    (1, '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', TRUE, 1),
    (2, '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', TRUE, 1),
    (3, '$2a$10$EixZaYVK1fsbw1ZfbX3OXePaWxn96p36WQoeG6Lruj3vjPGga31lW', TRUE, 1)
    ON CONFLICT (id) DO NOTHING;

-- Mirror seed rows into account_schema.customer_ref for initial consistency
INSERT INTO account_schema.customer_ref (customer_id, name, status, version, last_event_id)
VALUES
    (1, 'Jose Lema',          TRUE, 1, 'seed-customer-1'),
    (2, 'Marianela Montalvo', TRUE, 1, 'seed-customer-2'),
    (3, 'Juan Osorio',        TRUE, 1, 'seed-customer-3')
    ON CONFLICT (customer_id) DO NOTHING;

-- Initial accounts (Use Case 2)
INSERT INTO account_schema.account (id, account_number, account_type, initial_balance, current_balance, status, customer_id)
VALUES
    (1, '478758', 'AHORROS',   2000.00, 2000.00, TRUE, 1),
    (2, '225487', 'CORRIENTE',  100.00,  100.00, TRUE, 2),
    (3, '495878', 'AHORROS',      0.00,    0.00, TRUE, 3),
    (4, '496825', 'AHORROS',    540.00,  540.00, TRUE, 2)
    ON CONFLICT (account_number) DO NOTHING;

SELECT setval(pg_get_serial_sequence('account_schema.account', 'id'),
              COALESCE((SELECT MAX(id) FROM account_schema.account), 1), TRUE);