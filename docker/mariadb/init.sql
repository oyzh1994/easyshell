-- MariaDB 测试对象
-- Docker 首次初始化时由 /docker-entrypoint-initdb.d 自动执行
-- JSON 在 MariaDB 中是 LONGTEXT 别名，CHECK 约束在 10.2+ 生效

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE DATABASE IF NOT EXISTS demo
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_general_ci;
USE demo;

-- 便于脚本重复执行
DROP TRIGGER IF EXISTS trg_users_normalize_insert;
DROP TRIGGER IF EXISTS trg_users_normalize_update;
DROP EVENT IF EXISTS ev_demo_heartbeat;
DROP FUNCTION IF EXISTS fn_add;
DROP PROCEDURE IF EXISTS sp_noop;
DROP VIEW IF EXISTS v_users;
DROP VIEW IF EXISTS v_complex_types;
DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS complex_types;
DROP TABLE IF EXISTS users;

CREATE TABLE users (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    name VARCHAR(64) NOT NULL COMMENT '用户名',
    email VARCHAR(255) DEFAULT NULL COMMENT '邮箱',
    age INT DEFAULT 18 COMMENT '年龄',
    balance DECIMAL(12, 2) DEFAULT 0.00 COMMENT '余额',
    active TINYINT(1) DEFAULT 1 COMMENT '是否启用',
    avatar LONGBLOB COMMENT '头像',
    profile JSON COMMENT '扩展信息',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_email (email),
    KEY idx_users_name (name),
    CONSTRAINT chk_users_age CHECK (age >= 0),
    CONSTRAINT chk_users_balance CHECK (balance >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户表';

CREATE TABLE orders (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    order_no VARCHAR(64) NOT NULL COMMENT '订单号',
    amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00 COMMENT '金额',
    status VARCHAR(16) NOT NULL DEFAULT 'NEW' COMMENT '状态',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_orders_order_no (order_no),
    KEY idx_orders_user_id (user_id),
    CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES users (id)
        ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '订单表';

-- 复杂类型表：覆盖数值/字符/二进制/日期时间/枚举/JSON/空间类型，含虚拟列(VIRTUAL)与存储生成列(STORED)
-- 字段定义与 EasyShell 复杂数据 fixture 测试保持一致，便于设计表/数据导入导出/信息页展示验证
-- MariaDB 的 JSON 是 LONGTEXT 别名；空间与生成列在 10.2+ 可用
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

INSERT INTO users (name, email, age, balance, active, profile)
VALUES ('alice', 'a@example.com', 20, 10.50, 1, '{"level": 1}'),
       ('bob', 'b@example.com', 30, 20.00, 0, '{"level": 2}');

INSERT INTO orders (user_id, order_no, amount, status)
VALUES (1, 'ORD-0001', 99.00, 'PAID'),
       (2, 'ORD-0002', 20.00, 'NEW');

-- 复杂类型样例数据：正常值 / 负数边界 / 全 NULL 与空串 / 特殊字符（中文、emoji、引号、斜杠）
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

CREATE OR REPLACE VIEW v_complex_types AS
SELECT id, c_tiny, c_int, c_big, c_decimal, c_char, c_varchar, c_enum, c_json, c_virtual, c_stored
FROM complex_types;

CREATE OR REPLACE VIEW v_users AS
SELECT id, name, email, age, active
FROM users;

CREATE FUNCTION fn_add(a INT, b INT)
    RETURNS INT
    DETERMINISTIC
    COMMENT '加法函数'
    RETURN a + b;

CREATE PROCEDURE sp_noop()
    COMMENT '空过程'
    SELECT 1;

CREATE TRIGGER trg_users_normalize_insert
    BEFORE INSERT
    ON users
    FOR EACH ROW
    SET NEW.email = LOWER(NEW.email);

CREATE TRIGGER trg_users_normalize_update
    BEFORE UPDATE
    ON users
    FOR EACH ROW
    SET NEW.email = LOWER(NEW.email);

CREATE EVENT ev_demo_heartbeat
    ON SCHEDULE EVERY 1 DAY
    ON COMPLETION PRESERVE
    DO UPDATE users SET active = active WHERE id = -1;

SET FOREIGN_KEY_CHECKS = 1;
