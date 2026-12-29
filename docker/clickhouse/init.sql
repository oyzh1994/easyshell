-- ClickHouse 测试对象初始化脚本（MergeTree 引擎，主键不强制唯一，仅用于浏览与查询测试）
-- 容器启动后手动执行（脚本通过 docker exec 标准输入送入，不挂载文件）：
--   docker exec -i easyshell-clickhouse clickhouse-client --user easyshell --password 'ClickHouse@2026' --multiquery < init.sql
-- 脚本可重复执行：先删除再重建对象，样例数据随表重建。
-- ClickHouse 不支持传统 B-Tree 索引与外键/检查/触发器约束；表设计页保留“索引”页签用于数据跳过索引
-- （INDEX name expr TYPE type GRANULARITY n），外键/检查/触发器页签已隐藏；示例见下方 object_test 的 idx_object_code。

CREATE DATABASE IF NOT EXISTS demo;

DROP VIEW IF EXISTS demo.v_object_test;
DROP TABLE IF EXISTS demo.object_test SYNC;

CREATE TABLE demo.object_test
(
    id UInt64,
    code String,
    name String,
    parent_code Nullable(String),
    status String DEFAULT 'NEW',
    amount Decimal(12, 2) DEFAULT 0,
    created_at DateTime DEFAULT now(),
    INDEX idx_object_code code TYPE bloom_filter(0.01) GRANULARITY 4
)
ENGINE = MergeTree
ORDER BY id
COMMENT '数据库对象测试表';

INSERT INTO demo.object_test (id, code, name, parent_code, status, amount) VALUES
    (1, 'ROOT', 'Root Node', NULL, 'ACTIVE', 100.00),
    (2, 'CHILD-1', 'Child Node 1', 'ROOT', 'NEW', 10.50),
    (3, 'CHILD-2', 'Child Node 2', 'ROOT', 'CLOSED', 0.00),
    (4, 'EMPTY', '', NULL, 'NEW', 0.00),
    (5, 'QUOTE', 'O''Brien "quoted"', NULL, 'ACTIVE', 3.14),
    (6, 'NULL-PARENT', 'Null Parent Sample', NULL, 'NEW', 0.00);

CREATE VIEW demo.v_object_test AS
SELECT id, code, name, parent_code, status, amount, created_at
FROM demo.object_test
WHERE status != 'CLOSED';

-- 二进制与复杂类型测试表
DROP TABLE IF EXISTS demo.complex_types SYNC;

CREATE TABLE demo.complex_types
(
    id UInt32,
    c_tinyint Int8,
    c_int Int32,
    c_bigint Int64,
    c_float Float32,
    c_double Float64,
    c_decimal Decimal(18, 6),
    c_char FixedString(8),
    c_varchar String,
    c_text String,
    c_bool Bool,
    c_date Date,
    c_datetime DateTime,
    c_uuid UUID,
    c_json String,
    c_array Array(Int32)
)
ENGINE = MergeTree
ORDER BY id;

INSERT INTO demo.complex_types VALUES
    (1, 12, 345678, 1234567890123, 1.5, 3.141592653589793, 12345.678901,
     'abc', 'varchar-value', 'long text with ''quote'' and "double"', true,
     '2026-01-02', '2026-01-02 03:04:05', '00000000-0000-0000-0000-000000000001',
     '{"k":"v","n":1}', [1, 2, 3]);
