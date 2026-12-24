-- PolarDB-X 2.4（开源版，MySQL 协议兼容）测试对象初始化脚本
-- 首次启动由容器入口 /opt/easyshell/start.sh 自动导入；已初始化过的数据卷不会重复执行，需要重置时见 docker.txt
-- 镜像 v2.4.2_5.4.19（GalaxySQL CN 5.6.29-PXC-5.4.19-20250825）实测能力边界：
--   表/视图/索引/序列：支持
--   存储过程：支持（CN 5.4.15+）
--   自定义函数：支持（CN 5.4.16+）；PolarDB-X 中为实例级对象，实际存放在 mysql 库中，可用 `demo`.`函数名` 方式创建/调用
--   触发器：不支持（PXC-4500/ERR_PARSER: do not support create trigger）
--   事件：不支持（CREATE EVENT 不持久化，SHOW EVENTS 为空）
--   外键：不支持（PXC-4500/ERR_PARSER: Do not support foreign key）
--   生成列/CHECK 约束：不支持
-- 因此本脚本初始化表、索引、视图、序列、函数、存储过程与样例数据，不创建触发器与事件；
-- EasyShell 对 PolarDB-X 不展示触发器、事件分组。
-- 脚本可重复执行：表/视图/过程/函数先 DROP 再重建；序列不支持 DROP SEQUENCE IF EXISTS，
-- 重复导入前需先手动执行 DROP SEQUENCE seq_object_id（start.sh 已在导入前处理）。
-- 手动重复导入：
--   docker exec easyshell-polardb bash -c '
--     M=/home/polarx/polardbx/build/run/polardbx-engine/u01/mysql/bin/mysql
--     $M --host=127.0.0.1 --port=8527 --user=polardbx_root --password=123456 -e "USE demo; DROP SEQUENCE seq_object_id" 2>/dev/null || true
--     $M --host=127.0.0.1 --port=8527 --user=polardbx_root --password=123456 --default-character-set=utf8mb4 < /opt/easyshell/init.sql'

SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS demo
    DEFAULT CHARACTER SET utf8mb4;
USE demo;

DROP VIEW IF EXISTS v_object_test;
DROP TABLE IF EXISTS complex_types;
DROP TABLE IF EXISTS trigger_target;
DROP TABLE IF EXISTS object_test;

-- 对象测试表：自增主键、唯一键、普通索引
CREATE TABLE object_test (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(32) NOT NULL COMMENT '业务编码（唯一键）',
    name VARCHAR(64) NOT NULL,
    parent_code VARCHAR(32) COMMENT '父编码',
    status VARCHAR(16) NOT NULL DEFAULT 'NEW',
    amount DECIMAL(12, 2) NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_object_test_code (code),
    KEY idx_object_test_name (name),
    KEY idx_object_test_parent_code (parent_code)
) COMMENT = '数据库对象测试表';

-- 触发器目标表（PolarDB-X 暂不支持触发器，仅作为普通对象存在）
CREATE TABLE trigger_target (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    ref_id BIGINT NOT NULL,
    action VARCHAR(16) NOT NULL,
    action_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_trigger_target_ref_id (ref_id)
) COMMENT = '触发器目标表';

-- 视图
CREATE VIEW v_object_test AS
SELECT id, code, name, parent_code, status, amount, created_at
FROM object_test
WHERE status <> 'CLOSED';

-- 样例数据：特殊字符、空串、NULL
INSERT INTO object_test (code, name, parent_code, status, amount) VALUES
    ('ROOT', 'Root Node', NULL, 'ACTIVE', 100.00),
    ('CHILD-1', 'Child Node 1', 'ROOT', 'NEW', 10.50),
    ('CHILD-2', 'Child Node 2', 'ROOT', 'CLOSED', 0.00),
    ('EMPTY', '', NULL, 'NEW', 0.00),
    ('QUOTE', 'O''Brien "quoted"', NULL, 'ACTIVE', 3.14),
    ('NULL-PARENT', 'Null Parent Sample', NULL, 'NEW', 0.00);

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

-- 自定义函数：PolarDB-X 中为实例级对象，存放在 mysql 库；使用库限定名创建/调用
DROP FUNCTION IF EXISTS `demo`.`fn_add`;
CREATE FUNCTION `demo`.`fn_add`(a INT, b INT)
    RETURNS INT
    DETERMINISTIC
    COMMENT '加法函数'
    RETURN a + b;

DROP FUNCTION IF EXISTS `demo`.`fn_label`;
CREATE FUNCTION `demo`.`fn_label`(a VARCHAR(32))
    RETURNS VARCHAR(32)
    DETERMINISTIC
    COMMENT '编码格式化函数'
    RETURN UPPER(a);

-- 存储过程：使用单语句过程，避免 DELIMITER，方便 EasyShell 直接执行
DROP PROCEDURE IF EXISTS `demo`.`sp_noop`;
CREATE PROCEDURE `demo`.`sp_noop`()
    COMMENT '空过程'
    SELECT 1;

DROP PROCEDURE IF EXISTS `demo`.`sp_reset_status`;
CREATE PROCEDURE `demo`.`sp_reset_status`(IN p_code VARCHAR(32))
    COMMENT '重置状态过程'
    UPDATE object_test SET status = 'NEW' WHERE code = p_code;

-- 序列：PolarDB-X 支持 CREATE/SHOW SEQUENCES/NEXTVAL/ALTER/DROP SEQUENCE；
-- 不支持 SHOW CREATE SEQUENCE / information_schema.sequences / DROP SEQUENCE IF EXISTS
CREATE SEQUENCE seq_object_id START WITH 1 INCREMENT BY 1;