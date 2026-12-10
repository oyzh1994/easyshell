-- Dameng (DM8) demo objects
-- Run as SYSDBA on a container (fresh or already initialized):
--   cd /home/dmdba/dmdbms/bin
--   ./disql -S SYSDBA/SYSDBA@127.0.0.1:5236 < /tmp/init.sql
-- The script is idempotent: it creates user/schema DEMO (password Demo@2026)
-- and demo objects only when they are missing, and skips existing sample rows.
-- 默认三张表：object_test（外键/检查/索引/触发器）、trigger_target（触发器目标表）、complex_types
-- DM 没有 MySQL EVENT 对象，事件类对象仅由 MySQL/MariaDB 初始化脚本提供。
-- 自定义类型用 CREATE TYPE 创建：对象类型在 ALL_OBJECTS 中显示为 CLASS，集合类型显示为 TYPE。

CREATE USER IF NOT EXISTS DEMO IDENTIFIED BY "Demo@2026";
GRANT DBA TO DEMO;
COMMIT;

SET SCHEMA DEMO;

-- 序列（2 个）
CREATE SEQUENCE IF NOT EXISTS seq_object
    INCREMENT BY 1
    START WITH 1
    MINVALUE 1
    MAXVALUE 999999
    CACHE 10
    CYCLE;

CREATE SEQUENCE IF NOT EXISTS seq_audit
    INCREMENT BY 1
    START WITH 1
    MINVALUE 1
    MAXVALUE 999999
    CACHE 10
    CYCLE;

-- 自定义类型（2 个）：对象类型（CLASS）与集合类型（TYPE）
-- OR REPLACE 保证脚本可重复执行；两种类型都会出现在 EasyShell 的类型树中
CREATE OR REPLACE TYPE type_address AS OBJECT (
    province VARCHAR(32),
    city VARCHAR(64),
    zip VARCHAR(16)
);
/

CREATE OR REPLACE TYPE type_code_list AS TABLE OF VARCHAR(32);
/

-- 对象测试表：两条自引用外键、两条检查约束、两条显式索引
CREATE TABLE IF NOT EXISTS object_test (
    id BIGINT IDENTITY(1, 1) NOT NULL,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(64) NOT NULL,
    parent_code VARCHAR(32),
    owner_code VARCHAR(32),
    status VARCHAR(16) DEFAULT 'NEW' NOT NULL,
    amount DECIMAL(12, 2) DEFAULT 0 NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_object_test PRIMARY KEY (id),
    CONSTRAINT uk_object_test_code UNIQUE (code),
    CONSTRAINT fk_object_test_parent FOREIGN KEY (parent_code) REFERENCES object_test (code) ON DELETE SET NULL,
    CONSTRAINT fk_object_test_owner FOREIGN KEY (owner_code) REFERENCES object_test (code) ON DELETE SET NULL,
    CONSTRAINT ck_object_test_status CHECK (status IN ('NEW', 'ACTIVE', 'CLOSED')),
    CONSTRAINT ck_object_test_amount CHECK (amount >= 0)
);

CREATE INDEX IF NOT EXISTS idx_object_test_name ON object_test (name);
CREATE INDEX IF NOT EXISTS idx_object_test_parent_code ON object_test (parent_code);

COMMENT ON TABLE object_test IS 'database object test table';
COMMENT ON COLUMN object_test.code IS 'business code referenced by self foreign keys';

-- 触发器目标表：专门用于接收 object_test 的插入/更新审计记录
CREATE TABLE IF NOT EXISTS trigger_target (
    id BIGINT IDENTITY(1, 1) NOT NULL,
    ref_id BIGINT NOT NULL,
    action VARCHAR(16) NOT NULL,
    action_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_trigger_target PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS idx_trigger_target_ref_id ON trigger_target (ref_id);

COMMENT ON TABLE trigger_target IS 'trigger target table';

-- 触发器（2 个）：写入触发器目标表
CREATE OR REPLACE TRIGGER trg_object_test_insert
AFTER INSERT ON object_test
FOR EACH ROW
BEGIN
    INSERT INTO trigger_target (ref_id, action) VALUES (:NEW.id, 'INSERT');
END;
/

CREATE OR REPLACE TRIGGER trg_object_test_update
AFTER UPDATE ON object_test
FOR EACH ROW
BEGIN
    INSERT INTO trigger_target (ref_id, action) VALUES (:NEW.id, 'UPDATE');
END;
/

INSERT INTO object_test (code, name, parent_code, owner_code, status, amount)
SELECT 'ROOT-1', 'root one', NULL, NULL, 'ACTIVE', 10
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM object_test WHERE code = 'ROOT-1');

INSERT INTO object_test (code, name, parent_code, owner_code, status, amount)
SELECT 'ROOT-2', 'root two', NULL, NULL, 'NEW', 20
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM object_test WHERE code = 'ROOT-2');

INSERT INTO object_test (code, name, parent_code, owner_code, status, amount)
SELECT 'CHILD-1', 'child one', 'ROOT-1', 'ROOT-2', 'NEW', 5
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM object_test WHERE code = 'CHILD-1');

INSERT INTO object_test (code, name, parent_code, owner_code, status, amount)
SELECT 'CHILD-2', 'child two', 'ROOT-2', 'ROOT-1', 'CLOSED', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM object_test WHERE code = 'CHILD-2');

-- 视图（3 个）
CREATE OR REPLACE VIEW v_object_test AS
SELECT id, code, name, parent_code, owner_code, status, amount
FROM object_test;

CREATE OR REPLACE VIEW v_trigger_target AS
SELECT id, ref_id, action, action_at
FROM trigger_target;

-- 函数（2 个）
CREATE OR REPLACE FUNCTION fn_add(a INT, b INT) RETURN INT AS
BEGIN
    RETURN a + b;
END;
/

CREATE OR REPLACE FUNCTION fn_label(a VARCHAR(32)) RETURN VARCHAR(32) AS
BEGIN
    RETURN UPPER(a);
END;
/

-- 过程（2 个）
CREATE OR REPLACE PROCEDURE sp_noop AS
BEGIN
    NULL;
END;
/

CREATE OR REPLACE PROCEDURE sp_reset_status(p_code IN VARCHAR(32)) AS
BEGIN
    UPDATE object_test SET status = 'NEW' WHERE code = p_code;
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
