-- TiDB（MySQL 协议兼容）测试对象初始化脚本
-- 容器内只有 tidb-server，没有 mysql 客户端；通过本机已有的 mysql 镜像客户端容器执行（不挂载文件）：
--   首次（root 空密码）：
--     docker run --rm -i --add-host=host.docker.internal:host-gateway mysql:5.7 \
--       mysql -h host.docker.internal -P 14000 -u root --default-character-set=utf8mb4 < init.sql
--   已改密后：
--     docker run --rm -i --add-host=host.docker.internal:host-gateway mysql:5.7 \
--       mysql -h host.docker.internal -P 14000 -u root -pTiDB@2026 --default-character-set=utf8mb4 < init.sql
-- 脚本可重复执行：建库用 IF NOT EXISTS，测试表先 DROP 再重建。

-- 首次初始化时设置 root 密码（重复执行结果一致）
ALTER USER 'root'@'%' IDENTIFIED BY 'TiDB@2026';

CREATE DATABASE IF NOT EXISTS demo CHARACTER SET utf8mb4;

DROP VIEW IF EXISTS demo.v_object_test;
DROP TABLE IF EXISTS demo.trigger_target;
DROP TABLE IF EXISTS demo.object_test;

CREATE TABLE demo.object_test (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(32) NOT NULL COMMENT '业务编码（唯一键）',
    name VARCHAR(64) NOT NULL,
    parent_code VARCHAR(32) COMMENT '父编码',
    status VARCHAR(16) NOT NULL DEFAULT 'NEW',
    amount DECIMAL(12, 2) NOT NULL DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_object_test_code (code),
    KEY idx_object_test_name (name),
    KEY idx_object_test_parent_code (parent_code),
    CONSTRAINT ck_object_test_amount CHECK (amount >= 0)
) COMMENT = '数据库对象测试表';

CREATE TABLE demo.trigger_target (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    ref_id BIGINT NOT NULL,
    action VARCHAR(16) NOT NULL,
    action_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    KEY idx_trigger_target_ref_id (ref_id)
) COMMENT = '触发器目标表';

CREATE VIEW demo.v_object_test AS
SELECT id, code, name, parent_code, status, amount, created_at
FROM demo.object_test
WHERE status <> 'CLOSED';

INSERT INTO demo.object_test (code, name, parent_code, status, amount) VALUES
    ('ROOT', 'Root Node', NULL, 'ACTIVE', 100.00),
    ('CHILD-1', 'Child Node 1', 'ROOT', 'NEW', 10.50),
    ('CHILD-2', 'Child Node 2', 'ROOT', 'CLOSED', 0.00),
    ('EMPTY', '', NULL, 'NEW', 0.00),
    ('QUOTE', 'O''Brien "quoted"', NULL, 'ACTIVE', 3.14),
    ('NULL-PARENT', 'Null Parent Sample', NULL, 'NEW', 0.00);

-- 复杂类型测试表
DROP TABLE IF EXISTS demo.complex_types;

CREATE TABLE demo.complex_types (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    c_tinyint TINYINT,
    c_smallint SMALLINT,
    c_int INT,
    c_bigint BIGINT,
    c_float FLOAT,
    c_double DOUBLE,
    c_decimal DECIMAL(18, 6),
    c_char CHAR(8),
    c_varchar VARCHAR(64),
    c_text TEXT,
    c_bool BOOLEAN,
    c_date DATE,
    c_time TIME,
    c_datetime DATETIME,
    c_timestamp TIMESTAMP NULL,
    c_binary VARBINARY(16),
    c_varbinary VARBINARY(64),
    c_blob BLOB,
    c_json JSON
) COMMENT = '复杂类型测试表';

INSERT INTO demo.complex_types
    (c_tinyint, c_smallint, c_int, c_bigint, c_float, c_double, c_decimal,
     c_char, c_varchar, c_text, c_bool, c_date, c_time, c_datetime, c_timestamp,
     c_binary, c_varbinary, c_blob, c_json)
VALUES
    (12, 1234, 345678, 1234567890123, 1.5, 3.141592653589793, 12345.678901,
     'abc', 'varchar-value', 'long text with ''quote'' and "double"', true,
     '2026-01-02', '03:04:05', '2026-01-02 03:04:05', '2026-01-02 03:04:05',
     X'01020304', X'DEADBEEF', X'CAFE', '{"k":"v","n":1}');
