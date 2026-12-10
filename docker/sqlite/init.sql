-- SQLite 测试对象
-- 用法：sqlite3 demo.db < init.sql，或在 EasyShell 中连接 demo.db 后运行 SQL 文件
-- SQLite 没有模式、序列、存储过程、独立类型和事件；这里用 AUTOINCREMENT、视图、触发器和生成列覆盖主要对象
-- 生成列（GENERATED ALWAYS AS）需要 SQLite 3.31+，VIRTUAL/STORED 均支持
-- 默认三张表：object_test（外键/检查/索引/触发器）、trigger_target（触发器目标表）、complex_types

PRAGMA foreign_keys = ON;

DROP VIEW IF EXISTS v_object_test;
DROP VIEW IF EXISTS v_trigger_target;
DROP VIEW IF EXISTS v_complex_types;
DROP TRIGGER IF EXISTS trg_object_test_insert;
DROP TRIGGER IF EXISTS trg_object_test_update;
DROP TRIGGER IF EXISTS trg_complex_audit;
DROP TABLE IF EXISTS object_test;
DROP TABLE IF EXISTS trigger_target;
DROP TABLE IF EXISTS complex_types;
DROP TABLE IF EXISTS users;
DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS complex_audit;

-- 对象测试表：两条自引用外键、两条检查约束、两条显式索引
CREATE TABLE object_test (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    code TEXT NOT NULL UNIQUE,
    name TEXT NOT NULL,
    parent_code TEXT,
    owner_code TEXT,
    status TEXT NOT NULL DEFAULT 'NEW' CHECK (status IN ('NEW', 'ACTIVE', 'CLOSED')),
    amount NUMERIC NOT NULL DEFAULT 0 CHECK (amount >= 0),
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (parent_code) REFERENCES object_test (code)
        ON UPDATE CASCADE ON DELETE SET NULL,
    FOREIGN KEY (owner_code) REFERENCES object_test (code)
        ON UPDATE CASCADE ON DELETE SET NULL
);

CREATE INDEX idx_object_test_name ON object_test (name);
CREATE INDEX idx_object_test_parent_code ON object_test (parent_code);

-- 触发器目标表：专门用于接收 object_test 的插入/更新审计记录
CREATE TABLE trigger_target (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    ref_id INTEGER NOT NULL,
    action TEXT NOT NULL,
    action_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_trigger_target_ref_id ON trigger_target (ref_id);

-- 触发器（2 个）：SQLite 使用 AFTER 触发器回写目标表
CREATE TRIGGER trg_object_test_insert
AFTER INSERT ON object_test
FOR EACH ROW
BEGIN
    INSERT INTO trigger_target (ref_id, action) VALUES (NEW.id, 'INSERT');
END;

CREATE TRIGGER trg_object_test_update
AFTER UPDATE ON object_test
FOR EACH ROW
BEGIN
    INSERT INTO trigger_target (ref_id, action) VALUES (NEW.id, 'UPDATE');
END;

INSERT INTO object_test (code, name, parent_code, owner_code, status, amount)
VALUES ('ROOT-1', 'root one', NULL, NULL, 'ACTIVE', 10.00),
       ('ROOT-2', 'root two', NULL, NULL, 'NEW', 20.00);

INSERT INTO object_test (code, name, parent_code, owner_code, status, amount)
VALUES ('CHILD-1', 'child one', 'ROOT-1', 'ROOT-2', 'NEW', 5.00),
       ('CHILD-2', 'child two', 'ROOT-2', 'ROOT-1', 'CLOSED', 0.00);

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

-- 视图（3 个）
CREATE VIEW v_object_test AS
SELECT id, code, name, parent_code, owner_code, status, amount
FROM object_test;

CREATE VIEW v_trigger_target AS
SELECT id, ref_id, action, action_at
FROM trigger_target;

CREATE VIEW v_complex_types AS
SELECT id, c_int, c_big, c_decimal, c_text, c_varchar, c_boolean, c_json, c_virtual, c_stored
FROM complex_types;

PRAGMA user_version = 1;
