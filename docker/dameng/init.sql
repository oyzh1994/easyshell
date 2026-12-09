-- Dameng (DM8) demo objects
-- Run as SYSDBA on a container (fresh or already initialized):
--   cd /home/dmdba/dmdbms/bin
--   ./disql -S SYSDBA/SYSDBA@127.0.0.1:5236 < /tmp/init.sql
-- The script is idempotent: it creates user/schema DEMO (password Demo@2026)
-- and demo objects only when they are missing, and skips existing sample rows.

CREATE USER IF NOT EXISTS DEMO IDENTIFIED BY "Demo@2026";
GRANT DBA TO DEMO;
COMMIT;

SET SCHEMA DEMO;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT IDENTITY(1, 1) NOT NULL,
    name VARCHAR(64) NOT NULL,
    email VARCHAR(255),
    age INT DEFAULT 18,
    balance DECIMAL(12, 2) DEFAULT 0,
    active TINYINT DEFAULT 1,
    avatar BLOB,
    profile CLOB,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT ck_users_age CHECK (age >= 0)
);

CREATE INDEX IF NOT EXISTS idx_users_name ON users (name);

CREATE TABLE IF NOT EXISTS orders (
    id BIGINT IDENTITY(1, 1) NOT NULL,
    user_id BIGINT NOT NULL,
    order_no VARCHAR(64) NOT NULL,
    amount DECIMAL(12, 2) DEFAULT 0,
    status VARCHAR(16) DEFAULT 'NEW',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_orders PRIMARY KEY (id),
    CONSTRAINT uk_orders_no UNIQUE (order_no),
    CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

INSERT INTO users (name, email, age, balance, active, profile)
SELECT 'alice', 'a@example.com', 20, 10.50, 1, '{"level": 1}'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = 'a@example.com');

INSERT INTO users (name, email, age, balance, active, profile)
SELECT 'bob', 'b@example.com', 30, 20.00, 0, '{"level": 2}'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = 'b@example.com');

INSERT INTO orders (user_id, order_no, amount, status)
SELECT u.id, 'ORD-0001', 99.00, 'PAID'
FROM users u
WHERE u.email = 'a@example.com'
  AND NOT EXISTS (SELECT 1 FROM orders WHERE order_no = 'ORD-0001');

INSERT INTO orders (user_id, order_no, amount, status)
SELECT u.id, 'ORD-0002', 20.00, 'NEW'
FROM users u
WHERE u.email = 'b@example.com'
  AND NOT EXISTS (SELECT 1 FROM orders WHERE order_no = 'ORD-0002');

CREATE OR REPLACE VIEW v_users AS
SELECT id, name, email, age, active
FROM users;

CREATE SEQUENCE IF NOT EXISTS seq_order
    INCREMENT BY 1
    START WITH 1
    MINVALUE 1
    MAXVALUE 999999
    CACHE 10
    CYCLE;

COMMENT ON TABLE users IS 'user table';
COMMENT ON COLUMN users.name IS 'user name';
COMMENT ON COLUMN users.email IS 'email';
COMMENT ON COLUMN users.profile IS 'profile json';
COMMENT ON TABLE orders IS 'order table';

CREATE OR REPLACE FUNCTION fn_add(a INT, b INT) RETURN INT AS
BEGIN
    RETURN a + b;
END;
/

CREATE OR REPLACE PROCEDURE sp_noop AS
BEGIN
    NULL;
END;
/

CREATE OR REPLACE TRIGGER trg_users_normalize
BEFORE INSERT OR UPDATE ON users
FOR EACH ROW
BEGIN
    :NEW.email := LOWER(:NEW.email);
END;
/

-- Complex types table: numeric/char/binary/datetime/interval/JSON/XML columns with a virtual column.
-- Column set mirrors the EasyShell Dameng complex-data fixture for design/import/export testing.
CREATE TABLE IF NOT EXISTS complex_types (
    id BIGINT IDENTITY(1, 1) PRIMARY KEY,
    c_tiny TINYINT,
    c_small SMALLINT,
    c_int INT,
    c_big BIGINT,
    c_decimal DECIMAL(30,10),
    c_float FLOAT,
    c_double DOUBLE,
    c_bit BIT,
    c_char CHAR(8),
    c_varchar VARCHAR(200),
    c_varchar2 VARCHAR2(200),
    c_clob CLOB,
    c_text TEXT,
    c_longvarchar LONGVARCHAR,
    c_binary BINARY(8),
    c_varbinary VARBINARY(100),
    c_raw RAW(16),
    c_blob BLOB,
    c_image IMAGE,
    c_longvarbinary LONGVARBINARY,
    c_date DATE,
    c_time TIME,
    c_datetime DATETIME,
    c_timestamp TIMESTAMP,
    c_timestamp_tz TIMESTAMP WITH TIME ZONE,
    c_interval_ym INTERVAL YEAR TO MONTH,
    c_interval_ds INTERVAL DAY TO SECOND,
    c_xml XMLTYPE,
    c_json CLOB,
    c_empty VARCHAR(32) DEFAULT '',
    c_null VARCHAR(32),
    c_virtual VARCHAR(400) GENERATED ALWAYS AS (CONCAT(c_varchar, '-virtual')) VIRTUAL
);

COMMENT ON TABLE complex_types IS 'Complex types test table';
COMMENT ON COLUMN complex_types.c_virtual IS 'Virtual generated column';
CREATE INDEX IF NOT EXISTS idx_complex_types_varchar ON complex_types (c_varchar);

CREATE OR REPLACE VIEW v_complex_types AS
SELECT id, c_int, c_big, c_decimal, c_char, c_varchar, c_json, c_virtual
FROM complex_types;

-- Sample data: normal / negative boundary / all-NULL and empty / special chars.
-- Each INSERT is guarded by a stable fixture key so reruns do not duplicate rows.
INSERT INTO complex_types (
    c_tiny, c_small, c_int, c_big, c_decimal, c_float, c_double, c_bit,
    c_char, c_varchar, c_varchar2, c_clob, c_text, c_binary, c_varbinary,
    c_date, c_time, c_datetime, c_timestamp, c_json, c_empty, c_null)
SELECT
    7, 1234, 123456, 9223372036854775807, 1234567890.1234567890, 1.25, 3.141592653589793, 1,
    'ABCD', 'first row: unicode OK', 'varchar2 value', 'CLOB text', 'TEXT value',
    0x0001020304050708, 0xCAFEBABE,
    '2026-11-29', '09:30:15', '2026-11-29 09:30:15', '2026-11-29 09:30:15',
    '{"level": 1}', '', NULL
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM complex_types WHERE c_int = 123456);

INSERT INTO complex_types (
    c_tiny, c_small, c_int, c_big, c_decimal, c_float, c_double, c_bit,
    c_char, c_varchar, c_raw, c_date, c_time, c_timestamp,
    c_json, c_empty, c_null)
SELECT
    -7, -1234, -123456, -9223372036854775808, -9999999999.9999999999, -2.5, -2.718281828459045, 0,
    'wxyz', 'quote '' double " slash \', 0xFFFF,
    '1999-12-31', '23:59:59', '1999-12-31 23:59:59',
    '{"n": -1, "flag": false}', ' ', 'not null'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM complex_types WHERE c_int = -123456);

INSERT INTO complex_types (c_varchar, c_empty, c_null)
SELECT 'third row: empty/null fixture', '', NULL
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM complex_types WHERE c_varchar = 'third row: empty/null fixture');

COMMIT;
