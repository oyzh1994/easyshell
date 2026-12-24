-- TiDB（MySQL 协议兼容）测试对象初始化脚本
-- 对象结构对齐 docker/mysql/init.sql，并结合 TiDB 7.5.1 实际能力做了适配：
--   * 支持：object_test / trigger_target / complex_types 三张表、自引用外键（强制执行）、唯一键与普通索引、
--     视图、原生序列、ENUM/SET/JSON/大文本/二进制/时间等类型，以及 VIRTUAL/STORED 生成列
--   * CHECK 约束：TiDB 7.5 可以解析但不会持久化或强制执行，脚本保留 MySQL 兼容写法并在此说明
--   * 不支持：触发器、存储函数、存储过程和 EVENT；trigger_target 表及视图保留，并手工补入与 MySQL 触发器结果等价的审计样例数据
--   * 不支持：空间数据类型与空间函数（POINT/LINESTRING/POLYGON/GEOMETRY），complex_types 中对应列省略
-- 容器内只有 tidb-server，没有 mysql 客户端；通过本机已有的 mysql 镜像客户端容器执行（不挂载文件）：
--   首次（root 空密码）：
--     docker run --rm -i --add-host=host.docker.internal:host-gateway mysql:5.7 \
--       mysql -h host.docker.internal -P 14000 -u root --default-character-set=utf8mb4 < init.sql
--   已改密后：
--     docker run --rm -i --add-host=host.docker.internal:host-gateway mysql:5.7 \
--       mysql -h host.docker.internal -P 14000 -u root -pTiDB@2026 --default-character-set=utf8mb4 < init.sql
-- 脚本可重复执行：建库用 IF NOT EXISTS，测试对象先 DROP 再重建。

-- 首次初始化时设置 root 密码（重复执行结果一致）
ALTER USER 'root'@'%' IDENTIFIED BY 'TiDB@2026';

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE DATABASE IF NOT EXISTS demo
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_general_ci;
USE demo;

-- 便于脚本重复执行
DROP VIEW IF EXISTS v_object_test;
DROP VIEW IF EXISTS v_trigger_target;
DROP VIEW IF EXISTS v_complex_types;
DROP SEQUENCE IF EXISTS seq_object;
DROP SEQUENCE IF EXISTS seq_audit;
DROP TABLE IF EXISTS trigger_target;
DROP TABLE IF EXISTS object_test;
DROP TABLE IF EXISTS complex_types;

-- 对象测试表：两条自引用外键、两条检查约束、两条显式索引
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

-- 触发器目标表：TiDB 不支持触发器，保留表结构用于对象浏览与视图验证
CREATE TABLE trigger_target (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    ref_id BIGINT UNSIGNED NOT NULL COMMENT '来源记录ID',
    action VARCHAR(16) NOT NULL COMMENT '动作',
    action_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '动作时间',
    PRIMARY KEY (id),
    KEY idx_trigger_target_ref_id (ref_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '触发器目标表';

INSERT INTO object_test (code, name, parent_code, owner_code, status, amount)
VALUES ('ROOT-1', 'root one', NULL, NULL, 'ACTIVE', 10.00),
       ('ROOT-2', 'root two', NULL, NULL, 'NEW', 20.00);

INSERT INTO object_test (code, name, parent_code, owner_code, status, amount)
VALUES ('CHILD-1', 'child one', 'ROOT-1', 'ROOT-2', 'NEW', 5.00),
       ('CHILD-2', 'child two', 'ROOT-2', 'ROOT-1', 'CLOSED', 0.00);

-- TiDB 7.5 不支持 CREATE TRIGGER；手工补入与 MySQL AFTER INSERT 触发器一致的审计样例数据
INSERT INTO trigger_target (ref_id, action)
SELECT id, 'INSERT' FROM object_test ORDER BY id;

-- 复杂类型表：对齐 MySQL 脚本字段（省略 TiDB 不支持的空间类型列），含虚拟列(VIRTUAL)与存储生成列(STORED)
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
    c_empty VARCHAR(32) DEFAULT '' COMMENT '空字符串（区别于 NULL）',
    c_null VARCHAR(32) COMMENT '空值列',
    c_virtual VARCHAR(160) GENERATED ALWAYS AS (CONCAT(`c_varchar`, '-virtual')) VIRTUAL COMMENT '虚拟生成列',
    c_stored VARCHAR(160) GENERATED ALWAYS AS (CONCAT(`c_varchar`, '-stored')) STORED COMMENT '存储生成列',
    PRIMARY KEY (id),
    KEY idx_complex_types_varchar (`c_varchar`),
    KEY idx_complex_types_int (`c_int`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '复杂类型测试表';

-- 复杂类型样例数据：正常值 / 负数边界 / 全 NULL 与空串 / 特殊字符（中文、emoji、换行、引号、斜杠）
INSERT INTO complex_types (
    c_tiny, c_utiny, c_small, c_medium, c_int, c_uint, c_big, c_ubig,
    c_decimal, c_float, c_double, c_bit, c_bool,
    c_date, c_time, c_datetime, c_timestamp, c_year,
    c_char, c_varchar, c_tinytext, c_text, c_mediumtext, c_longtext,
    c_binary, c_varbinary, c_tinyblob, c_blob, c_mediumblob, c_longblob,
    c_enum, c_set, c_json,
    c_empty, c_null)
VALUES
    (7, 200, 1234, 100000, 123456, 4000000000, 9223372036854775807, 18446744073709551615,
     1234567890.1234567890, 1.25, 3.141592653589793, b'1010101010101', 1,
     '2026-11-29', '09:30:15.123456', '2026-11-29 09:30:15.123456', '2026-11-29 09:30:15.123456', 2026,
     'ABCD', '第一行：中文-😀', 'tiny 中文', '文本内容 text', 'medium 文本\n第二行\t😀', 'long 文本',
     0x0001020304050708, 0xCAFEBABE, 0x0102, 0xDEADBEEF, 0x89504E47, 0x000102,
     'alpha', 'red,green', '{"level": 1, "name": "中文 😀", "tags": ["a", "b"]}',
     '', NULL),
    (-7, 0, -1234, -100000, -123456, 0, -9223372036854775808, 0,
     -9999999999.9999999999, -2.5, -2.718281828459045, b'0', 0,
     '1999-12-31', '23:59:59.999999', '1999-12-31 23:59:59.999999', '1999-12-31 23:59:59.999999', 1999,
     'wxyz', '第二行：负数与边界', 'quote '' double " slash \\', 'second text', '边界值 -999', 'long 边界',
     0xFFFFFFFFFFFFFFFF, 0x00FF00FF, 0x00, 0x00010203, 0xFFFFFFFF, 0xFF,
     'gamma', 'blue', '{"n": -1, "flag": false}',
     ' ', 'not null'),
    (NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL,
     NULL, NULL, NULL, NULL, NULL,
     NULL, NULL, NULL, NULL, NULL,
     NULL, NULL, NULL, NULL, NULL, NULL,
     NULL, NULL, NULL, NULL, NULL, NULL,
     NULL, NULL, NULL,
     '', NULL);

-- 视图（3 个）
CREATE VIEW v_object_test AS
SELECT id, code, name, parent_code, owner_code, status, amount
FROM object_test;

CREATE VIEW v_trigger_target AS
SELECT id, ref_id, action, action_at
FROM trigger_target;

CREATE VIEW v_complex_types AS
SELECT id, c_tiny, c_int, c_big, c_decimal, c_char, c_varchar, c_enum, c_json, c_virtual, c_stored
FROM complex_types;

-- 序列（2 个；TiDB 支持原生 SEQUENCE，MySQL/MariaDB 没有该对象）
CREATE SEQUENCE seq_object
    START WITH 1
    INCREMENT BY 1
    MINVALUE 1
    MAXVALUE 999999
    CACHE 1
    CYCLE;

CREATE SEQUENCE seq_audit
    START WITH 1
    INCREMENT BY 1
    MINVALUE 1
    MAXVALUE 999999
    CACHE 1
    CYCLE;

-- 能力差异说明：TiDB 7.5 不支持 CREATE TRIGGER / FUNCTION / PROCEDURE / EVENT，
-- 以下对象不写入可执行 DDL（与 EasyShell TiDB 能力边界一致，树中不展示对应分组，SHOW TRIGGERS 为空）：
--   fn_add、fn_label、sp_noop、sp_reset_status
--   ev_demo_heartbeat、ev_demo_cleanup
--
-- object_test 的两个 MySQL 兼容触发器定义仅作对照保留（取消注释会在 TiDB 报 1064 语法错误）：
-- CREATE TRIGGER trg_object_test_insert
--     AFTER INSERT
--     ON object_test
--     FOR EACH ROW
--     INSERT INTO trigger_target (ref_id, action) VALUES (NEW.id, 'INSERT');
--
-- CREATE TRIGGER trg_object_test_update
--     AFTER UPDATE
--     ON object_test
--     FOR EACH ROW
--     INSERT INTO trigger_target (ref_id, action) VALUES (NEW.id, 'UPDATE');

SET FOREIGN_KEY_CHECKS = 1;
