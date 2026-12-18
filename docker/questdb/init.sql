-- QuestDB 测试对象初始化脚本（PostgreSQL 线协议执行）
-- 容器内没有 psql 客户端，启动后通过临时 PostgreSQL 客户端容器执行（不挂载文件）：
--   docker run --rm -i -e PGPASSWORD=QuestDB@2026 --add-host=host.docker.internal:host-gateway postgres:latest \
--     psql -h host.docker.internal -p 18812 -U easyshell -d qdb -v ON_ERROR_STOP=1 < init.sql
-- 脚本可重复执行：先 DROP 再重建对象，样例数据随表重建。

DROP TABLE IF EXISTS object_test;

CREATE TABLE object_test (
    id LONG,
    code STRING,
    name STRING,
    parent_code STRING,
    status STRING,
    amount DOUBLE,
    created_at TIMESTAMP
) TIMESTAMP(created_at);

INSERT INTO object_test (id, code, name, parent_code, status, amount, created_at) VALUES
    (1, 'ROOT', 'Root Node', NULL, 'ACTIVE', 100.00, '2026-01-02T03:04:05.000000Z'),
    (2, 'CHILD-1', 'Child Node 1', 'ROOT', 'NEW', 10.50, '2026-01-02T03:04:06.000000Z'),
    (3, 'CHILD-2', 'Child Node 2', 'ROOT', 'CLOSED', 0.00, '2026-01-02T03:04:07.000000Z');

DROP TABLE IF EXISTS complex_types;

CREATE TABLE complex_types (
    id LONG,
    c_tinyint BYTE,
    c_smallint SHORT,
    c_int INT,
    c_bigint LONG,
    c_float FLOAT,
    c_double DOUBLE,
    c_char CHAR,
    c_varchar STRING,
    c_text STRING,
    c_bool BOOLEAN,
    c_date TIMESTAMP,
    c_datetime TIMESTAMP,
    c_uuid UUID,
    c_long256 LONG256
) TIMESTAMP(c_datetime);

INSERT INTO complex_types (id, c_tinyint, c_smallint, c_int, c_bigint, c_float, c_double,
    c_char, c_varchar, c_text, c_bool, c_date, c_datetime, c_uuid, c_long256) VALUES
    (1, 12, 1234, 345678, 1234567890123, 1.5, 3.141592653589793,
     'a', 'varchar-value', 'long text with ''quote'' and "double"', true,
     '2026-01-02T00:00:00.000000Z', '2026-01-02T03:04:05.000000Z',
     '00000000-0000-0000-0000-000000000001', '0x1234567890abcdef');
