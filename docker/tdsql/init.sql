-- TDSQL（MySQL 协议兼容）测试对象初始化脚本
-- 由 docker-compose.yml 挂载到 /docker-entrypoint-initdb.d/init.sql，容器首次初始化数据目录时自动执行
-- 默认三张表：object_test（外键/检查/索引/触发器）、trigger_target（触发器目标表）、complex_types
--
-- 环境边界：官方 tceforqci/tdsql 镜像不含 TDSQL 服务端，本目录用 MySQL 8.0 作为 MySQL 协议兼容端点，
-- 因此下列对象在本端点都能创建。真实 TDSQL MySQL 版分布式实例的能力差异，见 docker.txt「环境边界」：
--   * 不支持外键、触发器、事件、自定义函数、存储过程、复合语句（BEGIN END / LOOP）、全文索引
--   * 分布式实例建表走 shardkey / DISTRIBUTED BY 语法，例如（MySQL 端点不支持，仅作参考，已注释）：
--       CREATE TABLE obj_shard (id BIGINT NOT NULL, code VARCHAR(32) NOT NULL, PRIMARY KEY (id))
--           DISTRIBUTED BY (code);
--   * TDStore 引擎还不支持虚拟列与 GEOMETRY 类型；集中式实例按社区 MySQL 语法执行
-- 在真实分布式实例上复跑时，只需保留建库、建表、索引、样例数据与视图（视图可用但不推荐）。
--
-- TDSQL 不支持 MySQL 的分区/表空间等对象；枚举/集合用列内 ENUM/SET，自增列使用 AUTO_INCREMENT。

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE DATABASE IF NOT EXISTS demo
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_general_ci;
USE demo;

-- 便于脚本重复执行
DROP TRIGGER IF EXISTS trg_object_test_insert;
DROP TRIGGER IF EXISTS trg_object_test_update;
DROP EVENT IF EXISTS ev_demo_heartbeat;
DROP EVENT IF EXISTS ev_demo_cleanup;
DROP FUNCTION IF EXISTS fn_add;
DROP FUNCTION IF EXISTS fn_label;
DROP PROCEDURE IF EXISTS sp_noop;
DROP PROCEDURE IF EXISTS sp_reset_status;
DROP VIEW IF EXISTS v_object_test;
DROP VIEW IF EXISTS v_trigger_target;
DROP VIEW IF EXISTS v_complex_types;
DROP TABLE IF EXISTS object_test;
DROP TABLE IF EXISTS trigger_target;
DROP TABLE IF EXISTS complex_types;

-- 对象测试表：两条自引用外键（表级 FOREIGN KEY，MySQL 协议族会解析但忽略列级 REFERENCES）、
-- 两条检查约束、两条显式索引、两个触发器
CREATE TABLE object_test (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    code VARCHAR(32) NOT NULL COMMENT '业务编码（外键引用列）',
    name VARCHAR(64) NOT NULL COMMENT '名称',
    parent_code VARCHAR(32) DEFAULT NULL COMMENT '父编码',
    owner_code VARCHAR(32) DEFAULT NULL COMMENT '负责人编码',
    status VARCHAR(16) NOT NULL DEFAULT 'NEW' COMMENT '状态',
    amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00 COMMENT '金额',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_object_test_code (code),
    KEY idx_object_test_name (name),
    KEY idx_object_test_parent_code (parent_code),
    CONSTRAINT fk_object_test_parent FOREIGN KEY (parent_code) REFERENCES object_test (code)
        ON UPDATE CASCADE ON DELETE SET NULL,
    CONSTRAINT fk_object_test_owner FOREIGN KEY (owner_code) REFERENCES object_test (code)
        ON UPDATE CASCADE ON DELETE SET NULL,
    CONSTRAINT ck_object_test_status CHECK (status IN ('NEW', 'ACTIVE', 'CLOSED')),
    CONSTRAINT ck_object_test_amount CHECK (amount >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '数据库对象测试表';

-- 触发器目标表：专门用于接收 object_test 的插入/更新审计记录
CREATE TABLE trigger_target (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    ref_id BIGINT UNSIGNED NOT NULL COMMENT '来源记录ID',
    action VARCHAR(16) NOT NULL COMMENT '动作',
    action_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '动作时间',
    PRIMARY KEY (id),
    KEY idx_trigger_target_ref_id (ref_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '触发器目标表';

-- 使用单语句触发器，避免 DELIMITER，方便 EasyShell 直接执行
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

-- 复杂类型表：覆盖数值/字符/二进制/日期时间/枚举/JSON/空间类型，含虚拟列(VIRTUAL)与存储生成列(STORED)
-- 字段定义与 EasyShell 复杂数据 fixture 测试保持一致，便于设计表/数据导入导出/信息页展示验证
CREATE TABLE complex_types (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    c_tiny TINYINT COMMENT '微整数',
    c_utiny TINYINT UNSIGNED COMMENT '无符号微整数',
    c_small SMALLINT COMMENT '短整数',
    c_medium MEDIUMINT COMMENT '中整数',
    c_int INT COMMENT '整数',
    c_uint INT UNSIGNED COMMENT '无符号整数',
    c_big BIGINT COMMENT '长整数',
    c_ubig BIGINT UNSIGNED COMMENT '无符号长整数',
    c_decimal DECIMAL(30,10) COMMENT '高精度小数',
    c_float FLOAT COMMENT '单精度浮点',
    c_double DOUBLE COMMENT '双精度浮点',
    c_bit BIT(13) COMMENT '位类型',
    c_bool BOOLEAN COMMENT '布尔',
    c_date DATE COMMENT '日期',
    c_time TIME(6) COMMENT '时间',
    c_datetime DATETIME(6) COMMENT '日期时间',
    c_timestamp TIMESTAMP(6) NULL COMMENT '时间戳',
    c_year YEAR COMMENT '年份',
    c_char CHAR(8) COMMENT '定长字符',
    c_varchar VARCHAR(100) COMMENT '变长字符',
    c_tinytext TINYTEXT COMMENT '短文本',
    c_text TEXT COMMENT '文本',
    c_mediumtext MEDIUMTEXT COMMENT '中文本',
    c_longtext LONGTEXT COMMENT '长文本',
    c_binary BINARY(8) COMMENT '定长二进制',
    c_varbinary VARBINARY(100) COMMENT '变长二进制',
    c_tinyblob TINYBLOB COMMENT '短二进制',
    c_blob BLOB COMMENT '二进制',
    c_mediumblob MEDIUMBLOB COMMENT '中二进制',
    c_longblob LONGBLOB COMMENT '长二进制',
    c_enum ENUM('alpha','beta','gamma') COMMENT '枚举',
    c_set SET('red','green','blue') COMMENT '集合',
    c_json JSON COMMENT 'JSON',
    c_point POINT COMMENT '点',
    c_linestring LINESTRING COMMENT '线',
    c_polygon POLYGON COMMENT '多边形',
    c_geometry GEOMETRY COMMENT '几何',
    c_empty VARCHAR(32) DEFAULT '' COMMENT '空字符串（区别于 NULL）',
    c_null VARCHAR(32) COMMENT '空值列',
    c_virtual VARCHAR(160) GENERATED ALWAYS AS (CONCAT(`c_varchar`, '-virtual')) VIRTUAL COMMENT '虚拟生成列',
    c_stored VARCHAR(160) GENERATED ALWAYS AS (CONCAT(`c_varchar`, '-stored')) STORED COMMENT '存储生成列',
    PRIMARY KEY (id),
    KEY idx_complex_types_varchar (`c_varchar`),
    KEY idx_complex_types_int (`c_int`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '复杂类型测试表';

INSERT INTO object_test (code, name, parent_code, owner_code, status, amount)
VALUES ('ROOT-1', 'root one', NULL, NULL, 'ACTIVE', 10.00),
       ('ROOT-2', 'root two', NULL, NULL, 'NEW', 20.00);

INSERT INTO object_test (code, name, parent_code, owner_code, status, amount)
VALUES ('CHILD-1', 'child one', 'ROOT-1', 'ROOT-2', 'NEW', 5.00),
       ('CHILD-2', 'child two', 'ROOT-2', 'ROOT-1', 'CLOSED', 0.00);

-- 复杂类型样例数据：正常值 / 负数边界 / 全 NULL 与空串 / 特殊字符（中文、emoji、换行、引号、斜杠）
INSERT INTO complex_types (
    c_tiny, c_utiny, c_small, c_medium, c_int, c_uint, c_big, c_ubig,
    c_decimal, c_float, c_double, c_bit, c_bool,
    c_date, c_time, c_datetime, c_timestamp, c_year,
    c_char, c_varchar, c_tinytext, c_text, c_mediumtext, c_longtext,
    c_binary, c_varbinary, c_tinyblob, c_blob, c_mediumblob, c_longblob,
    c_enum, c_set, c_json, c_point, c_linestring, c_polygon, c_geometry,
    c_empty, c_null)
VALUES
    (7, 200, 1234, 100000, 123456, 4000000000, 9223372036854775807, 18446744073709551615,
     1234567890.1234567890, 1.25, 3.141592653589793, b'1010101010101', 1,
     '2026-11-29', '09:30:15.123456', '2026-11-29 09:30:15.123456', '2026-11-29 09:30:15.123456', 2026,
     'ABCD', '第一行：中文-😀', 'tiny 中文', '文本内容 text', 'medium 文本\n第二行\t😀', 'long 文本',
     0x0001020304050708, 0xCAFEBABE, 0x0102, 0xDEADBEEF, 0x89504E47, 0x000102,
     'alpha', 'red,green', '{"level": 1, "name": "中文 😀", "tags": ["a", "b"]}',
     ST_GeomFromText('POINT(121.47 31.23)'), ST_GeomFromText('LINESTRING(0 0, 1 1, 2 2)'),
     ST_GeomFromText('POLYGON((0 0, 0 1, 1 1, 1 0, 0 0))'), ST_GeomFromText('GEOMETRYCOLLECTION(POINT(1 2))'),
     '', NULL),
    (-7, 0, -1234, -100000, -123456, 0, -9223372036854775808, 0,
     -9999999999.9999999999, -2.5, -2.718281828459045, b'0', 0,
     '1999-12-31', '23:59:59.999999', '1999-12-31 23:59:59.999999', '1999-12-31 23:59:59.999999', 1999,
     'wxyz', '第二行：负数与边界', 'quote '' double " slash \\', 'second text', '边界值 -999', 'long 边界',
     0xFFFFFFFFFFFFFFFF, 0x00FF00FF, 0x00, 0x00010203, 0xFFFFFFFF, 0xFF,
     'gamma', 'blue', '{"n": -1, "flag": false}',
     ST_GeomFromText('POINT(-1.5 100.25)'), ST_GeomFromText('LINESTRING(1 2, 3 4)'),
     ST_GeomFromText('POLYGON((0 0, 2 0, 2 2, 0 2, 0 0))'), ST_GeomFromText('POINT(9 9)'),
     ' ', 'not null'),
    (NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL,
     NULL, NULL, NULL, NULL, NULL,
     NULL, NULL, NULL, NULL, NULL,
     NULL, NULL, NULL, NULL, NULL, NULL,
     NULL, NULL, NULL, NULL, NULL, NULL,
     NULL, NULL, NULL, NULL, NULL, NULL, NULL,
     '', NULL);

CREATE OR REPLACE VIEW v_object_test AS
SELECT id, code, name, parent_code, owner_code, status, amount
FROM object_test;

CREATE OR REPLACE VIEW v_trigger_target AS
SELECT id, ref_id, action, action_at
FROM trigger_target;

CREATE OR REPLACE VIEW v_complex_types AS
SELECT id, c_tiny, c_int, c_big, c_decimal, c_char, c_varchar, c_enum, c_json, c_virtual, c_stored
FROM complex_types;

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

-- 使用单语句过程，避免 DELIMITER，方便 EasyShell 直接执行
CREATE PROCEDURE sp_noop()
    COMMENT '空过程'
    SELECT 1;

CREATE PROCEDURE sp_reset_status(IN p_code VARCHAR(32))
    COMMENT '重置状态过程'
    UPDATE object_test SET status = 'NEW' WHERE code = p_code;

CREATE EVENT ev_demo_heartbeat
    ON SCHEDULE EVERY 1 DAY
    ON COMPLETION PRESERVE
    DO UPDATE object_test SET status = status WHERE id = -1;

CREATE EVENT ev_demo_cleanup
    ON SCHEDULE EVERY 1 DAY
    ON COMPLETION PRESERVE
    DO DELETE FROM trigger_target WHERE action_at < DATE_SUB(NOW(), INTERVAL 1 DAY);

SET FOREIGN_KEY_CHECKS = 1;
