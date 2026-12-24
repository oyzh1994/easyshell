-- DuckDB 最新测试对象初始化脚本（当前按 2.0.1 验证；版本快照见 init-2.0.1.sql）
-- 用法：在 EasyShell 中连接 duckdb 文件库后运行本 SQL 文件，或用 DuckDB CLI 执行：duckdb demo.duckdb < init.sql
-- DuckDB 是嵌入式单文件数据库，不需要 Docker 容器；库内单 catalog（文件名，内存库为 memory），可包含多个模式
-- 脚本在默认模式 main 下创建主测试对象，并创建 demo 模式演示多模式；可重复执行（先 DROP 再重建）
-- DuckDB 2.0 起支持触发器；存储过程和事件仍不支持，自增使用「序列 + DEFAULT nextval(...)」，函数使用 CREATE MACRO 宏表示
-- 生成列仅支持 VIRTUAL（STORED 不支持）
-- 默认对象：object_test（外键/检查/索引/自增序列/触发器）、trigger_target（审计表）、complex_types（复杂类型/生成列）、demo.demo_note（多模式示例）

-- 便于脚本重复执行：先删依赖对象再删表/序列/类型
DROP VIEW IF EXISTS v_object_test;
DROP VIEW IF EXISTS v_complex_types;
DROP VIEW IF EXISTS demo.v_demo_note;
DROP INDEX IF EXISTS idx_object_test_name;
DROP INDEX IF EXISTS idx_object_test_parent_code;
DROP INDEX IF EXISTS idx_complex_types_varchar;
DROP TABLE IF EXISTS complex_types;
-- 必须先删 object_test：其触发器依赖 trigger_target，先删审计表会触发依赖错误。
DROP TABLE IF EXISTS object_test;
DROP TABLE IF EXISTS trigger_target;
DROP TABLE IF EXISTS demo.demo_note;
DROP SEQUENCE IF EXISTS seq_object_test;
DROP SEQUENCE IF EXISTS seq_complex_types;
DROP SEQUENCE IF EXISTS seq_object;
DROP SEQUENCE IF EXISTS seq_audit;
DROP TYPE IF EXISTS mood;

CREATE SCHEMA IF NOT EXISTS demo;

-- 序列（4 个）：前两个用于表自增列，后两个为独立序列对象
CREATE SEQUENCE seq_object_test START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE seq_complex_types START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE seq_object START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE seq_audit START WITH 1 INCREMENT BY 1;

-- 对象测试表：两条自引用外键、两条检查约束、两条显式索引、自增主键（序列 + DEFAULT）
CREATE TABLE object_test (
    id BIGINT PRIMARY KEY DEFAULT nextval('seq_object_test'),
    code VARCHAR(32) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    parent_code VARCHAR(32),
    owner_code VARCHAR(32),
    status VARCHAR(16) NOT NULL DEFAULT 'NEW',
    amount DECIMAL(12, 2) NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_object_test_parent FOREIGN KEY (parent_code) REFERENCES object_test (code),
    CONSTRAINT fk_object_test_owner FOREIGN KEY (owner_code) REFERENCES object_test (code),
    CONSTRAINT ck_object_test_status CHECK (status IN ('NEW', 'ACTIVE', 'CLOSED')),
    CONSTRAINT ck_object_test_amount CHECK (amount >= 0)
);

CREATE INDEX IF NOT EXISTS idx_object_test_name ON object_test (name);
CREATE INDEX IF NOT EXISTS idx_object_test_parent_code ON object_test (parent_code);

COMMENT ON TABLE object_test IS '数据库对象测试表';
COMMENT ON COLUMN object_test.code IS '业务编码（外键引用列）';
COMMENT ON COLUMN object_test.parent_code IS '父编码（自引用外键）';

INSERT INTO object_test (code, name, parent_code, owner_code, status, amount)
VALUES ('ROOT-1', 'root one', NULL, NULL, 'ACTIVE', 10.00),
       ('ROOT-2', 'root two', NULL, NULL, 'NEW', 20.00);

INSERT INTO object_test (code, name, parent_code, owner_code, status, amount)
VALUES ('CHILD-1', 'child one', 'ROOT-1', 'ROOT-2', 'NEW', 5.00),
       ('CHILD-2', 'child two', 'ROOT-2', 'ROOT-1', 'CLOSED', 0.00);

-- 触发器审计表：DuckDB 2.0 支持语句级触发器和过渡表
CREATE TABLE trigger_target (
    id BIGINT PRIMARY KEY DEFAULT nextval('seq_audit'),
    ref_id BIGINT,
    action VARCHAR(16) NOT NULL,
    action_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

COMMENT ON TABLE trigger_target IS '触发器目标表';

CREATE TRIGGER trg_object_test_insert
AFTER INSERT ON object_test
REFERENCING NEW TABLE AS n
FOR EACH STATEMENT
INSERT INTO trigger_target (ref_id, action)
SELECT id, 'INSERT' FROM n;

CREATE TRIGGER trg_object_test_update
AFTER UPDATE ON object_test
REFERENCING OLD TABLE AS o NEW TABLE AS n
FOR EACH STATEMENT
INSERT INTO trigger_target (ref_id, action)
SELECT n.id, 'UPDATE'
FROM o JOIN n ON o.id = n.id;

CREATE TRIGGER trg_object_test_delete
AFTER DELETE ON object_test
REFERENCING OLD TABLE AS o
FOR EACH STATEMENT
INSERT INTO trigger_target (ref_id, action)
SELECT id, 'DELETE' FROM o;

-- 独立类型：ENUM（供 complex_types.c_enum 使用）
CREATE TYPE mood AS ENUM ('happy', 'sad', 'neutral');

-- 复杂类型表：覆盖数值/字符/二进制/日期时间/布尔/JSON/UUID/区间/列表/结构/映射/枚举，含虚拟生成列
CREATE TABLE complex_types (
    id BIGINT PRIMARY KEY DEFAULT nextval('seq_complex_types'),
    c_tinyint TINYINT,
    c_smallint SMALLINT,
    c_int INTEGER,
    c_bigint BIGINT,
    c_hugeint HUGEINT,
    c_decimal DECIMAL(30, 10),
    c_real REAL,
    c_double DOUBLE,
    c_boolean BOOLEAN,
    c_char CHAR(20),
    c_varchar VARCHAR(200),
    c_text TEXT,
    c_empty_text VARCHAR(32) DEFAULT '',
    c_nullable_text VARCHAR(32),
    c_blob BLOB,
    c_empty_blob BLOB,
    c_date DATE,
    c_time TIME,
    c_timestamp TIMESTAMP,
    c_timestamptz TIMESTAMPTZ,
    c_interval INTERVAL,
    c_json JSON,
    c_uuid UUID,
    c_list INTEGER[],
    c_struct STRUCT(name VARCHAR, score DOUBLE),
    c_map MAP(VARCHAR, INTEGER),
    c_enum mood,
    c_virtual VARCHAR GENERATED ALWAYS AS (upper(c_varchar)) VIRTUAL
);

COMMENT ON TABLE complex_types IS '复杂类型测试表';
COMMENT ON COLUMN complex_types.c_virtual IS '生成列：大写';
CREATE INDEX IF NOT EXISTS idx_complex_types_varchar ON complex_types (c_varchar);

-- 复杂类型样例数据：正常值 / 负数与边界值 / 全 NULL 与空串 / 特殊字符（中文、emoji、引号、斜杠、换行）
INSERT INTO complex_types (
    c_tinyint, c_smallint, c_int, c_bigint, c_hugeint, c_decimal, c_real, c_double, c_boolean,
    c_char, c_varchar, c_text, c_empty_text, c_nullable_text, c_blob, c_empty_blob,
    c_date, c_time, c_timestamp, c_timestamptz, c_interval, c_json, c_uuid,
    c_list, c_struct, c_map, c_enum)
VALUES
    (12, 1234, 123456, 9223372036854775807, 123456789012345678901234567890, 1234567890.1234567890,
     1.25, 3.141592653589793, TRUE,
     'ABCD', '第一行：中文-😀', '中文 😀 文本', '', NULL, from_hex('0001020304050708'), from_hex(''),
     DATE '2026-11-29', TIME '09:30:15', TIMESTAMP '2026-11-29 09:30:15',
     TIMESTAMPTZ '2026-11-29 09:30:15+08:00', INTERVAL '2 months 3 days',
     '{"level": 1, "name": "中文 😀"}'::JSON, UUID '12345678-1234-5678-1234-567812345678',
     [1, 2, 3], struct_pack(name := 'alpha', score := 1.5), map(['k1', 'k2'], [1, 2]), 'happy'),
    (-12, -1234, -123456, -9223372036854775808, -123456789012345678901234567890, -9999999999.9999999999,
     -2.5, -2.718281828459045, FALSE,
     'wxyz', 'quote '' double " slash \', 'line1' || chr(10) || 'line2 中文', ' ', 'not null',
     from_hex('DEADBEEF'), NULL,
     DATE '1999-12-31', TIME '23:59:59', TIMESTAMP '1999-12-31 23:59:59',
     TIMESTAMPTZ '1999-12-31 23:59:59-05:00', INTERVAL '-1 months',
     '{"n": -1, "flag": false}'::JSON, UUID '87654321-4321-8765-4321-876543218765',
     CAST([] AS INTEGER[]), struct_pack(name := NULL, score := -0.5),
     map(CAST([] AS VARCHAR[]), CAST([] AS INTEGER[])), 'sad'),
    (NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL,
     NULL, NULL, NULL, '', NULL, from_hex(''), NULL,
     NULL, NULL, NULL, NULL, NULL, NULL, NULL,
     NULL, NULL, NULL, NULL);

-- 视图（3 个）：DuckDB 视图为只读关系
CREATE OR REPLACE VIEW v_object_test AS
SELECT id, code, name, parent_code, owner_code, status, amount
FROM object_test;

CREATE OR REPLACE VIEW v_complex_types AS
SELECT id, c_int, c_decimal, c_char, c_varchar, c_boolean, c_json, c_uuid, c_enum, c_virtual
FROM complex_types;

-- 多模式示例：demo 模式下的表与视图
CREATE TABLE demo.demo_note (
    id INTEGER PRIMARY KEY,
    note VARCHAR(200) NOT NULL
);

INSERT INTO demo.demo_note (id, note)
VALUES (1, '多模式测试：demo'),
       (2, '第二行：特殊字符 '' " \');

CREATE OR REPLACE VIEW demo.v_demo_note AS
SELECT id, note
FROM demo.demo_note;

-- 函数（宏，2 个）：DuckDB 无存储过程，使用 CREATE MACRO 表示标量函数
CREATE OR REPLACE MACRO fn_add(a, b) AS a + b;

CREATE OR REPLACE MACRO fn_label(code) AS
CASE WHEN code IS NULL THEN NULL ELSE upper(code) END;