-- OceanBase CE 4.x（MySQL 兼容模式）初始化脚本
-- 不挂载文件，容器启动完成且日志出现 boot success! 后，以 root@test 连接 demo 库手动导入：
--   docker exec -i easyshell-oceanbase obclient --default-character-set=utf8mb4 -h127.0.0.1 -P2881 -uroot@test -pOceanBase@2026 -Ddemo < init.sql
-- 或先 docker cp init.sql easyshell-oceanbase:/root/init.sql 再 obclient -e "source /root/init.sql"
-- 脚本可重复执行：先 DROP 再重建对象，样例数据随表重建。

SET NAMES utf8mb4;

DROP TRIGGER IF EXISTS trg_object_test_insert;
DROP TRIGGER IF EXISTS trg_object_test_update;
DROP FUNCTION IF EXISTS fn_add;
DROP FUNCTION IF EXISTS fn_label;
DROP VIEW IF EXISTS v_object_test;
DROP VIEW IF EXISTS v_trigger_target;
DROP VIEW IF EXISTS v_complex_types;
DROP TABLE IF EXISTS complex_types;
DROP TABLE IF EXISTS trigger_target;
DROP TABLE IF EXISTS object_test;

-- 对象测试表：自增主键、唯一键、普通索引、自引用外键、检查约束
CREATE TABLE object_test (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(32) NOT NULL COMMENT '业务编码（唯一键/外键引用列）',
    name VARCHAR(64) NOT NULL,
    parent_code VARCHAR(32) COMMENT '父编码',
    owner_code VARCHAR(32) COMMENT '负责人编码',
    status VARCHAR(16) NOT NULL DEFAULT 'NEW',
    amount DECIMAL(12, 2) NOT NULL DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_object_test_code (code),
    KEY idx_object_test_name (name),
    KEY idx_object_test_parent_code (parent_code),
    KEY idx_object_test_owner_code (owner_code),
    CONSTRAINT fk_object_test_parent FOREIGN KEY (parent_code) REFERENCES object_test (code)
        ON UPDATE CASCADE ON DELETE SET NULL,
    CONSTRAINT fk_object_test_owner FOREIGN KEY (owner_code) REFERENCES object_test (code)
        ON UPDATE CASCADE ON DELETE SET NULL,
    CONSTRAINT ck_object_test_amount CHECK (amount >= 0)
) COMMENT = '数据库对象测试表';

-- 触发器目标表：接收 object_test 的插入/更新审计记录
CREATE TABLE trigger_target (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    ref_id BIGINT NOT NULL,
    action VARCHAR(16) NOT NULL,
    action_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    KEY idx_trigger_target_ref_id (ref_id)
) COMMENT = '触发器目标表';

-- 使用单语句触发器，避免 DELIMITER，方便 obclient 与 EasyShell 直接执行
CREATE TRIGGER trg_object_test_insert
    AFTER INSERT
    ON object_test
    FOR EACH ROW
    INSERT INTO trigger_target (ref_id, action) VALUES (NEW.id, 'INSERT');

CREATE TRIGGER trg_object_test_update
    AFTER UPDATE
    ON object_test
    FOR EACH ROW
    INSERT INTO trigger_target (ref_id, action) VALUES (NEW.id, 'UPDATE');

-- 视图
CREATE VIEW v_object_test AS
SELECT id, code, name, parent_code, owner_code, status, amount, created_at
FROM object_test
WHERE status <> 'CLOSED';

CREATE VIEW v_trigger_target AS
SELECT id, ref_id, action, action_at
FROM trigger_target;

-- 样例数据：特殊字符、空串、NULL
INSERT INTO object_test (code, name, parent_code, owner_code, status, amount) VALUES
    ('ROOT', 'Root Node', NULL, NULL, 'ACTIVE', 100.00),
    ('CHILD-1', 'Child Node 1', 'ROOT', 'ROOT', 'NEW', 10.50),
    ('CHILD-2', 'Child Node 2', 'ROOT', 'ROOT', 'CLOSED', 0.00),
    ('EMPTY', '', NULL, NULL, 'NEW', 0.00),
    ('QUOTE', 'O''Brien "quoted"', NULL, 'ROOT', 'ACTIVE', 3.14),
    ('NULL-PARENT', 'Null Parent Sample', NULL, NULL, 'NEW', 0.00);

-- 复杂类型测试表
CREATE TABLE complex_types (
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

INSERT INTO complex_types
    (c_tinyint, c_smallint, c_int, c_bigint, c_float, c_double, c_decimal,
     c_char, c_varchar, c_text, c_bool, c_date, c_time, c_datetime, c_timestamp,
     c_binary, c_varbinary, c_blob, c_json)
VALUES
    (12, 1234, 345678, 1234567890123, 1.5, 3.141592653589793, 12345.678901,
     'abc', 'varchar-value', 'long text with ''quote'' and "double"', true,
     '2026-01-02', '03:04:05', '2026-01-02 03:04:05', '2026-01-02 03:04:05',
     X'01020304', X'DEADBEEF', X'CAFE', '{"k":"v","n":1}');

CREATE VIEW v_complex_types AS
SELECT id, c_tinyint, c_smallint, c_int, c_bigint, c_float, c_double, c_decimal,
       c_char, c_varchar, c_text, c_bool, c_date, c_time, c_datetime, c_timestamp,
       c_json
FROM complex_types;

-- 函数：单 RETURN 语句无需 DELIMITER，方便 obclient 与 EasyShell 直接执行
CREATE FUNCTION fn_add(a INT, b INT)
    RETURNS INT
    DETERMINISTIC
    COMMENT '加法函数'
    RETURN a + b;

CREATE FUNCTION fn_label(a VARCHAR(32))
    RETURNS VARCHAR(32)
    DETERMINISTIC
    COMMENT '编码格式化函数'
    RETURN UPPER(a);
