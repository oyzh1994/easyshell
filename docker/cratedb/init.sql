-- CrateDB 测试对象初始化脚本
-- 容器启动后手动执行（脚本通过 docker exec 标准输入送入，不挂载文件）：
--   docker exec -i easyshell-cratedb crash --hosts localhost:4200 -U crate --format raw < init.sql
-- 脚本可重复执行：先删除再重建对象，样例数据随表重建。
-- CrateDB 为单 catalog 多 schema 结构，默认 schema 为 doc；本脚本创建独立 demo schema。
-- 注意：CrateDB 不支持 TIME 列、UNIQUE 外键、CREATE INDEX、ALTER COLUMN TYPE、TRUNCATE TABLE；
-- 索引只能内联在建表语句中声明，源列必须为文本类型；表写入后默认约 1 秒才可见。

CREATE SCHEMA IF NOT EXISTS demo;

DROP VIEW IF EXISTS demo.v_object_test;
DROP VIEW IF EXISTS demo.v_complex_types;
DROP TABLE IF EXISTS demo.object_test;
DROP TABLE IF EXISTS demo.complex_types;

CREATE TABLE demo.object_test
(
    id INTEGER PRIMARY KEY,
    code TEXT NOT NULL,
    name TEXT,
    parent_code TEXT,
    status TEXT DEFAULT 'NEW',
    amount NUMERIC(12, 2),
    flag BOOLEAN DEFAULT true,
    tags ARRAY(TEXT),
    metadata OBJECT(DYNAMIC),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_object_status CHECK (status IN ('NEW', 'ACTIVE', 'CLOSED')),
    INDEX idx_object_code USING FULLTEXT (code) WITH (analyzer = 'standard'),
    INDEX idx_object_name USING PLAIN (name)
)
WITH (column_policy = 'dynamic', number_of_replicas = '0');

INSERT INTO demo.object_test (id, code, name, parent_code, status, amount, flag, tags, metadata)
VALUES
    (1, 'ROOT', 'Root Node', NULL, 'ACTIVE', 100.00, true, ['root', 'seed'], {level = 1, label = 'root'}),
    (2, 'CHILD-1', 'Child Node 1', 'ROOT', 'NEW', 10.50, false, ['child'], {level = 2, label = 'child'}),
    (3, 'CHILD-2', 'Child Node 2', 'ROOT', 'CLOSED', 0.00, true, [], {}),
    (4, 'EMPTY', '', NULL, 'NEW', 0.00, false, NULL, NULL),
    (5, 'QUOTE', 'O''Brien "quoted"', NULL, 'ACTIVE', 3.14, true, ['quote'], {note = 'quote value'}),
    (6, 'NULL-PARENT', 'Null Parent Sample', NULL, 'NEW', 0.00, false, ['null'], {empty = true});

REFRESH TABLE demo.object_test;

CREATE VIEW demo.v_object_test AS
SELECT id, code, name, parent_code, status, amount, flag, tags, created_at
FROM demo.object_test
WHERE status != 'CLOSED';

-- 多类型与生成列测试表：覆盖数值/字符/时间/布尔/IP/地理/对象/数组/生成列
CREATE TABLE demo.complex_types
(
    id INTEGER PRIMARY KEY,
    c_smallint SMALLINT,
    c_integer INTEGER,
    c_bigint BIGINT,
    c_byte BYTE,
    c_real REAL,
    c_double DOUBLE PRECISION,
    c_numeric NUMERIC(18, 6),
    c_char CHARACTER(8),
    c_varchar VARCHAR(64),
    c_text TEXT,
    c_boolean BOOLEAN,
    c_date DATE,
    c_timestamp TIMESTAMP WITHOUT TIME ZONE,
    c_timestamptz TIMESTAMP WITH TIME ZONE,
    c_ip IP,
    c_geo_point GEO_POINT,
    c_geo_shape GEO_SHAPE,
    c_object OBJECT(DYNAMIC),
    c_array ARRAY(INTEGER),
    c_generated INTEGER GENERATED ALWAYS AS c_integer * 2
);

INSERT INTO demo.complex_types (id, c_smallint, c_integer, c_bigint, c_byte, c_real, c_double, c_numeric,
    c_char, c_varchar, c_text, c_boolean, c_date, c_timestamp, c_timestamptz, c_ip, c_geo_point, c_geo_shape,
    c_object, c_array)
VALUES
    (1, 12, 345, 1234567890123, 7, 1.5, 3.141592653589793, 12345.678901,
     'abc', 'varchar-value', 'long text with ''quote'' and "double"', true,
     '2026-01-02', '2026-01-02 03:04:05', '2026-01-02 03:04:05+08:00', '192.168.1.10',
     'POINT (1 2)', {type = 'Point', coordinates = [1.0, 2.0]},
     {k = 'v', n = 1}, [1, 2, 3]);

REFRESH TABLE demo.complex_types;

CREATE VIEW demo.v_complex_types AS
SELECT id, c_integer, c_text, c_boolean, c_generated
FROM demo.complex_types;
