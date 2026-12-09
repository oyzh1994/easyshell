-- SQLite 测试对象
-- 用法：sqlite3 demo.db < init.sql，或在 EasyShell 中连接 demo.db 后运行 SQL 文件
-- SQLite 没有模式、序列、存储过程和事件，使用 AUTOINCREMENT、视图、触发器和生成列覆盖主要对象
-- 生成列（GENERATED ALWAYS AS）需要 SQLite 3.31+，VIRTUAL/STORED 均支持

PRAGMA foreign_keys = ON;

DROP VIEW IF EXISTS v_users;
DROP VIEW IF EXISTS v_complex_types;
DROP TRIGGER IF EXISTS trg_complex_audit;
DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS complex_audit;
DROP TABLE IF EXISTS complex_types;
DROP TABLE IF EXISTS users;

CREATE TABLE users (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL,
    email TEXT UNIQUE,
    age INTEGER DEFAULT 18 CHECK (age >= 0),
    balance NUMERIC DEFAULT 0,
    active INTEGER DEFAULT 1 CHECK (active IN (0, 1)),
    avatar BLOB,
    profile TEXT CHECK (profile IS NULL OR json_valid(profile)),
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_users_name ON users (name);

CREATE TABLE orders (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL,
    order_no TEXT NOT NULL UNIQUE,
    amount NUMERIC NOT NULL DEFAULT 0,
    status TEXT NOT NULL DEFAULT 'NEW',
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users (id)
        ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE INDEX idx_orders_user_id ON orders (user_id);

-- 复杂类型表：覆盖数值/字符/二进制/日期时间/布尔/JSON/无类型列，含虚拟列(VIRTUAL)与存储生成列(STORED)
-- 字段定义与 EasyShell SQLite 复杂数据 fixture 保持一致
CREATE TABLE complex_types (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    c_small SMALLINT,
    c_int INTEGER,
    c_big BIGINT,
    c_real REAL,
    c_double DOUBLE,
    c_float FLOAT,
    c_numeric NUMERIC,
    c_decimal DECIMAL(30,10),
    c_text TEXT,
    c_varchar VARCHAR(200),
    c_char CHAR(20),
    c_empty_text TEXT,
    c_nullable_text TEXT,
    c_blob BLOB,
    c_empty_blob BLOB,
    c_date DATE,
    c_time TIME,
    c_datetime DATETIME,
    c_boolean BOOLEAN,
    c_json JSON,
    c_any,
    c_virtual TEXT GENERATED ALWAYS AS (upper(c_varchar)) VIRTUAL,
    c_stored TEXT GENERATED ALWAYS AS (c_varchar || '-stored') STORED
);

CREATE INDEX idx_complex_types_varchar ON complex_types (c_varchar);

-- 审计表 + 触发器（SQLite 触发器用 AFTER 回写方式）
CREATE TABLE complex_audit (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    ref_id INTEGER,
    action TEXT,
    action_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TRIGGER trg_complex_audit
AFTER INSERT ON complex_types
FOR EACH ROW
BEGIN
    INSERT INTO complex_audit (ref_id, action) VALUES (NEW.id, 'INSERT');
END;

INSERT INTO users (name, email, age, balance, active, profile)
VALUES ('alice', 'a@example.com', 20, 10.50, 1, '{"level": 1}'),
       ('bob', 'b@example.com', 30, 20.00, 0, '{"level": 2}');

INSERT INTO orders (user_id, order_no, amount, status)
VALUES (1, 'ORD-0001', 99.00, 'PAID'),
       (2, 'ORD-0002', 20.00, 'NEW');

-- 复杂类型样例数据：正常值 / 负数边界 / 空串与 NULL / 特殊字符（中文、emoji、引号、斜杠、换行）
INSERT INTO complex_types (
    c_small, c_int, c_big, c_real, c_double, c_float, c_numeric, c_decimal,
    c_text, c_varchar, c_char, c_empty_text, c_nullable_text, c_blob, c_empty_blob,
    c_date, c_time, c_datetime, c_boolean, c_json, c_any)
VALUES
    (12, 123456, 9223372036854775807, 1.25, 3.141592653589793, 1.5, 10.5, 1234567890.1234567890,
     '中文 😀 文本', '第一行：中文-😀', 'ABCD', '', NULL, X'0001020304050708', X'',
     '2026-11-29', '09:30:15', '2026-11-29 09:30:15', 1, '{"level": 1, "name": "中文 😀"}', 'any value'),
    (-12, -123456, -9223372036854775808, -2.5, -2.718281828459045, -1.5, -10.5, -9999999999.9999999999,
     'quote '' double " slash \', 'quote '' double " slash \', 'wxyz', ' ', 'not null', X'DEADBEEF', NULL,
     '1999-12-31', '23:59:59', '1999-12-31 23:59:59', 0, '{"n": -1, "flag": false}', 42),
    (NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL,
     NULL, NULL, NULL, '', NULL, NULL, X'',
     NULL, NULL, NULL, NULL, NULL, NULL);

CREATE VIEW v_complex_types AS
SELECT id, c_int, c_big, c_decimal, c_text, c_varchar, c_boolean, c_json, c_virtual, c_stored
FROM complex_types;

CREATE VIEW v_users AS
SELECT id, name, email, age, active
FROM users;

-- SQLite 的 BEFORE 触发器不能直接改写 NEW，使用 AFTER 触发器回写
CREATE TRIGGER trg_users_normalize_insert
AFTER INSERT ON users
FOR EACH ROW
WHEN NEW.email IS NOT NULL AND NEW.email <> LOWER(NEW.email)
BEGIN
    UPDATE users SET email = LOWER(email) WHERE id = NEW.id;
END;

CREATE TRIGGER trg_users_normalize_update
AFTER UPDATE OF email ON users
FOR EACH ROW
WHEN NEW.email IS NOT NULL AND NEW.email <> LOWER(NEW.email)
BEGIN
    UPDATE users SET email = LOWER(email) WHERE id = NEW.id;
END;

PRAGMA user_version = 1;
