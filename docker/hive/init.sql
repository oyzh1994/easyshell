-- Apache Hive 4 测试对象初始化脚本（HiveServer2/JDBC 执行）
-- 用法：在 EasyShell 查询页连接 default 库后整段执行本脚本，或容器内执行：
--   docker exec -i easyshell-hive beeline -u "jdbc:hive2://127.0.0.1:10000/default" --silent=true < init.sql
-- 脚本可重复执行：先 DROP VIEW/TABLE IF EXISTS 再重建，样例数据随表重建。
-- Hive 能力边界：不支持外键/CHECK 强制约束、命名索引、触发器、函数/存储过程、序列、事件、枚举/独立类型与自增主键；
--   trigger_target 仅作为审计样例表保留，不创建触发器；对象覆盖表（ORC/PARQUET/TEXTFILE）、分区表与视图。
-- 对象：object_test（4 行）、trigger_target（2 行）、complex_types（3 行）、partitioned_events（3 行、2 个静态分区），
--   视图 v_object_test / v_trigger_target / v_complex_types / v_partitioned_events。

USE `default`;

DROP VIEW IF EXISTS `v_partitioned_events`;
DROP VIEW IF EXISTS `v_complex_types`;
DROP VIEW IF EXISTS `v_trigger_target`;
DROP VIEW IF EXISTS `v_object_test`;
DROP TABLE IF EXISTS `partitioned_events`;
DROP TABLE IF EXISTS `complex_types`;
DROP TABLE IF EXISTS `trigger_target`;
DROP TABLE IF EXISTS `object_test`;

-- 对象测试表：两个根节点 + 两个子节点；parent_code/owner_code 仅保留引用字段（Hive 不强制外键）
CREATE TABLE `object_test` (
    `id` BIGINT,
    `code` STRING COMMENT '业务编码',
    `name` STRING,
    `parent_code` STRING COMMENT '父编码（无外键约束）',
    `owner_code` STRING,
    `status` STRING DEFAULT 'NEW',
    `amount` DECIMAL(12, 2) DEFAULT CAST(0 AS DECIMAL(12, 2)),
    `flag` BOOLEAN DEFAULT TRUE,
    `created_at` TIMESTAMP,
    `tags` ARRAY<STRING>,
    `metadata` MAP<STRING, STRING>
)
COMMENT '数据库对象测试表'
STORED AS ORC;

INSERT INTO `object_test` (
    `id`, `code`, `name`, `parent_code`, `owner_code`, `status`, `amount`, `flag`, `created_at`, `tags`, `metadata`)
VALUES
    (1, 'ROOT-1', 'root one', NULL, NULL, 'ACTIVE', 10.00, TRUE, CAST('2026-01-02 03:04:05' AS TIMESTAMP),
     array('root', 'seed'), map('level', '1', 'label', 'root')),
    (2, 'ROOT-2', 'root two', NULL, NULL, 'NEW', 20.00, FALSE, CAST('2026-01-02 03:04:06' AS TIMESTAMP),
     array('root'), map('level', '1', 'label', 'root2')),
    (3, 'CHILD-1', 'child one', 'ROOT-1', 'ROOT-2', 'NEW', 5.00, TRUE, CAST('2026-01-02 03:04:07' AS TIMESTAMP),
     array('child'), map('level', '2', 'label', 'child1')),
    (4, 'CHILD-2', 'child two', 'ROOT-2', 'ROOT-1', 'CLOSED', 0.00, FALSE, CAST('2026-01-02 03:04:08' AS TIMESTAMP),
     array('child'), map('level', '2', 'label', 'child2'));

-- 触发器目标表：Hive 不支持触发器，仅保留审计样例表与视图供数据页/导出测试使用
CREATE TABLE `trigger_target` (
    `id` BIGINT,
    `ref_id` BIGINT,
    `action` STRING,
    `action_at` TIMESTAMP
)
COMMENT '触发器目标表（Hive 无触发器，仅保留审计样例）'
STORED AS TEXTFILE;

INSERT INTO `trigger_target` (`id`, `ref_id`, `action`, `action_at`)
VALUES
    (1, 1, 'INSERT', CAST('2026-01-02 03:04:05' AS TIMESTAMP)),
    (2, 1, 'UPDATE', CAST('2026-01-02 03:04:06' AS TIMESTAMP));

-- 复杂类型表：覆盖数值/字符/二进制/日期时间/布尔/数组/映射/结构体
-- Hive 无 JSON/XML/UUID/INTERVAL/枚举/生成列类型，对应场景由 STRING/STRUCT/MAP 等承接
CREATE TABLE `complex_types` (
    `id` BIGINT,
    `c_tinyint` TINYINT,
    `c_smallint` SMALLINT,
    `c_int` INT,
    `c_bigint` BIGINT,
    `c_float` FLOAT,
    `c_double` DOUBLE,
    `c_decimal` DECIMAL(18, 6),
    `c_boolean` BOOLEAN,
    `c_char` CHAR(8),
    `c_varchar` VARCHAR(64),
    `c_text` STRING,
    `c_binary` BINARY,
    `c_date` DATE,
    `c_timestamp` TIMESTAMP,
    `c_array` ARRAY<STRING>,
    `c_map` MAP<STRING, INT>,
    `c_struct` STRUCT<name: STRING, score: DOUBLE>
)
COMMENT '复杂类型测试表'
STORED AS PARQUET;

-- 复杂类型样例：正常值（含中文/引号） / 负数与边界值 / 空串与 NULL
-- Hive 多行 VALUES 要求各行推导类型完全一致，含 NULL/复杂类型的样例按行拆分写入
INSERT INTO `complex_types` (
    `id`, `c_tinyint`, `c_smallint`, `c_int`, `c_bigint`, `c_float`, `c_double`, `c_decimal`,
    `c_boolean`, `c_char`, `c_varchar`, `c_text`, `c_binary`, `c_date`, `c_timestamp`,
    `c_array`, `c_map`, `c_struct`)
VALUES
    (1, 12, 1234, 123456, 1234567890123, 1.25, 3.141592653589793, 12345.678901,
     TRUE, 'ABCD', '第一行：中文', '中文 文本 with \'quote\' and "double"', CAST('abc' AS BINARY),
     CAST('2026-01-02' AS DATE), CAST('2026-01-02 03:04:05' AS TIMESTAMP),
     array('root', 'seed'), map('level', 1, 'code', 2),
     named_struct('name', 'alpha', 'score', CAST(1.5 AS DOUBLE)));

INSERT INTO `complex_types` (
    `id`, `c_tinyint`, `c_smallint`, `c_int`, `c_bigint`, `c_float`, `c_double`, `c_decimal`,
    `c_boolean`, `c_char`, `c_varchar`, `c_text`, `c_binary`, `c_date`, `c_timestamp`,
    `c_array`, `c_map`, `c_struct`)
VALUES
    (2, -12, -1234, -123456, -9223372036854775808, -2.5, -2.718281828459045, -999999.999999,
     FALSE, 'wxyz', 'quote \' double " slash \\', '边界值', CAST('DEADBEEF' AS BINARY),
     CAST('1999-12-31' AS DATE), CAST('1999-12-31 23:59:59' AS TIMESTAMP),
     array('x'), map('flag', 0), named_struct('name', 'beta', 'score', CAST(-0.5 AS DOUBLE)));

INSERT INTO `complex_types` (`id`, `c_varchar`)
VALUES (3, '');

-- 分区表：静态分区写入，演示 PARTITIONED BY 与 SHOW PARTITIONS
CREATE TABLE `partitioned_events` (
    `id` BIGINT,
    `event_type` STRING,
    `payload` STRING
)
COMMENT '分区表测试（静态分区）'
PARTITIONED BY (`dt` STRING, `region` STRING)
STORED AS ORC;

INSERT INTO `partitioned_events` PARTITION (`dt`='2026-01-02', `region`='cn')
VALUES (1, 'login', 'alpha'), (2, 'logout', 'beta');

INSERT INTO `partitioned_events` PARTITION (`dt`='2026-01-03', `region`='us')
VALUES (3, 'login', 'gamma');

-- 视图（4 个）：Hive 视图为只读
CREATE VIEW `v_object_test` AS
SELECT `id`, `code`, `name`, `parent_code`, `owner_code`, `status`, `amount`, `flag`, `created_at`, `tags`, `metadata`
FROM `object_test`;

CREATE VIEW `v_trigger_target` AS
SELECT `id`, `ref_id`, `action`, `action_at`
FROM `trigger_target`;

CREATE VIEW `v_complex_types` AS
SELECT `id`, `c_int`, `c_decimal`, `c_char`, `c_varchar`, `c_boolean`, `c_date`, `c_timestamp`,
       `c_array`, `c_map`, `c_struct`
FROM `complex_types`;

CREATE VIEW `v_partitioned_events` AS
SELECT `id`, `event_type`, `payload`, `dt`, `region`
FROM `partitioned_events`;
