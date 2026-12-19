-- Microsoft Access 测试对象初始化脚本
-- 用法：在 EasyShell 中新建 Access 连接指向一个 .accdb/.mdb 文件（文件不存在时勾选 createIfMissing 自动创建），
--       连接后使用“运行 SQL 文件”执行本脚本；也可按分号拆开逐条执行。
-- Microsoft Access 是单文件数据库，无需 Docker 容器；单文件单连接、无 catalog/schema。
-- 本脚本面向「新建的空库」：在一个不存在的 .accdb 路径上建连接（createIfMissing=true），连接后再执行本脚本。
-- 开头的 DROP TABLE IF EXISTS 对空库静默跳过；注意 UCanAccess 5.4.0 的已知缺陷：对「已存在的表」执行
-- DROP TABLE IF EXISTS 会留下幽灵元数据，导致随后同名 CREATE 失败。因此重复初始化请删除 .accdb 文件重建，
-- 或在 EasyShell 中先删除相关表再运行（客户端删除走元数据检测，可正确清理）。
-- 对象：object_test（外键/检查/唯一键/索引）、complex_types（数值/字符/二进制/日期时间/布尔全类型 + 特殊字符样例）。
-- 能力限制：Access 视图为保存的 SELECT 查询，需经 EasyShell 视图设计页（Jackcess 写 MSysQueries）创建，
--           UCanAccess 的 SQL 不支持 CREATE VIEW，故本脚本不含视图；触发器/函数/过程/序列/事件/独立类型同样不支持。
-- 方言坑：布尔用 YESNO（BIT 列插入 TRUE/FALSE 会报 General error）；时间用 DATETIME 而非 TIME 字面量；
--         外键用普通两表引用（UCanAccess 对自引用外键 + ON DELETE CASCADE 建表后首次写入会崩连接，故不采用）。

-- ===== 清理旧对象（幂等）=====
DROP TABLE IF EXISTS object_test;
DROP TABLE IF EXISTS dept_lookup;
DROP TABLE IF EXISTS complex_types;

-- ===== 引用字典表：提供非自引用外键目标 =====
CREATE TABLE `dept_lookup` (
    `id`   COUNTER PRIMARY KEY,
    `code` TEXT(20) NOT NULL,
    `name` TEXT(50),
    CONSTRAINT `uq_dept_code` UNIQUE (`code`)
);

-- ===== 对象测试表：外键 + 两条检查约束 + 唯一键 + 索引 =====
CREATE TABLE `object_test` (
    `id`          COUNTER PRIMARY KEY,
    `code`        TEXT(50) NOT NULL,
    `name`        TEXT(100),
    `dept_id`     LONG,
    `parent_code` TEXT(50),
    `status`      TEXT(20) DEFAULT 'NEW',
    `amount`      DECIMAL(14,2) DEFAULT 0,
    `active`      YESNO,
    `created_at`  DATETIME,
    `remark`      MEMO,
    CONSTRAINT `ck_object_status` CHECK (`status` IN ('NEW', 'ACTIVE', 'CLOSED')),
    CONSTRAINT `ck_object_amount` CHECK (`amount` >= 0),
    CONSTRAINT `uq_object_code` UNIQUE (`code`),
    CONSTRAINT `fk_object_dept` FOREIGN KEY (`dept_id`) REFERENCES `dept_lookup` (`id`) ON DELETE CASCADE
);

CREATE INDEX `idx_object_name` ON `object_test` (`name`);
CREATE INDEX `idx_object_parent_code` ON `object_test` (`parent_code`);
CREATE UNIQUE INDEX `uq_object_code_idx` ON `object_test` (`code`);

-- ===== 样例基础数据 =====
INSERT INTO `dept_lookup` (`code`, `name`) VALUES ('D01', '研发部');
INSERT INTO `dept_lookup` (`code`, `name`) VALUES ('D02', '市场部');

INSERT INTO `object_test` (`code`, `name`, `dept_id`, `parent_code`, `status`, `amount`, `active`, `created_at`, `remark`)
VALUES ('ROOT-1', 'root one', 1, NULL, 'ACTIVE', 10.50, TRUE, #2026-11-29 09:30:00#, '第一行/第二行');
INSERT INTO `object_test` (`code`, `name`, `dept_id`, `parent_code`, `status`, `amount`, `active`, `created_at`, `remark`)
VALUES ('ROOT-2', 'root two', 2, NULL, 'NEW', 20.00, FALSE, #2026-01-02 10:00:00#, NULL);
INSERT INTO `object_test` (`code`, `name`, `dept_id`, `parent_code`, `status`, `amount`, `active`, `created_at`, `remark`)
VALUES ('CHILD-1', 'child one', 1, 'ROOT-1', 'ACTIVE', 5.25, TRUE, #2026-11-30 11:00:00#, '中文 😀 引号 '' 斜杠 \');

-- ===== 复杂类型表：覆盖数值/字符/二进制/日期时间/布尔，含特殊字符、空串与 NULL 样例 =====
-- 字段定义与项目内 Access 复杂数据 fixture 对齐；BIT/TIME 在 UCanAccess 5.4.0 写入有缺陷，改用 YESNO/DATETIME。
CREATE TABLE `complex_types` (
    `id`            COUNTER PRIMARY KEY,
    `c_small`       SMALLINT,
    `c_int`         LONG,
    `c_double`      DOUBLE,
    `c_decimal`     DECIMAL(18,2),
    `c_currency`    CURRENCY,
    `c_text`        TEXT(255),
    `c_varchar`     TEXT(200),
    `c_char`        TEXT(20),
    `c_empty_text`  TEXT(50),
    `c_memo`        MEMO,
    `c_bool`        YESNO,
    `c_date`        DATE,
    `c_datetime`    DATETIME,
    `c_binary`      BINARY(16),
    `c_varbinary`   VARBINARY(255),
    `c_ole`         OLE
);

CREATE INDEX `idx_complex_varchar` ON `complex_types` (`c_varchar`);

-- 正常值 + 特殊字符（中文/emoji/单引号/斜杠）
INSERT INTO `complex_types`
    (`c_small`, `c_int`, `c_double`, `c_decimal`, `c_currency`, `c_text`, `c_varchar`, `c_char`,
     `c_empty_text`, `c_memo`, `c_bool`, `c_date`, `c_datetime`, `c_binary`, `c_varbinary`)
VALUES
    (12, 123456, 3.141592653589793, 1234.56, 99.99, '中文 😀 文本', '第一行：中文-😀', 'ABCD',
     '', 'memo line 1', TRUE, #2026-11-29#, #2026-11-29 09:30:00#, X'0001020304050708', X'DEADBEEF');

-- 负数边界 + 引号/斜杠特殊字符
INSERT INTO `complex_types`
    (`c_small`, `c_int`, `c_double`, `c_decimal`, `c_currency`, `c_text`, `c_varchar`, `c_char`,
     `c_empty_text`, `c_memo`, `c_bool`, `c_date`, `c_datetime`, `c_varbinary`)
VALUES
    (-12, -123456, -2.718281828459045, -9999.99, -1.00, 'quote '' double " slash \', 'quote '' double " slash \',
     'wxyz', ' ', 'memo line 2', FALSE, #1999-12-31#, #1999-12-31 23:59:59#, X'010203');

-- 空串与 NULL 样例
INSERT INTO `complex_types`
    (`c_small`, `c_int`, `c_double`, `c_decimal`, `c_text`, `c_empty_text`, `c_memo`, `c_bool`)
VALUES
    (NULL, NULL, NULL, NULL, NULL, '', NULL, NULL);
