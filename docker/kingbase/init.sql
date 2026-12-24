-- KingbaseES V9 测试对象初始化脚本（本镜像为 sqlserver 兼容模式，支持 schema 与 nextval）
-- 不挂载文件，容器 healthy 后经标准输入导入：
--   docker exec -i easyshell-kingbase bash -lc \
--     "export PATH=/home/kingbase/install/kingbase/bin:\$PATH LD_LIBRARY_PATH=/home/kingbase/install/kingbase/lib; \
--      ksql -U system -d kingbase -p 54321 -v ON_ERROR_STOP=1" < init.sql
-- 或先 docker cp 再执行 ksql -f /tmp/init.sql
-- 脚本可重复执行：先删除再重建对象，样例数据随表重建。

CREATE SCHEMA IF NOT EXISTS demo;

-- 清理旧对象（依赖 object_test 的过程需先于表删除）
DROP PROCEDURE IF EXISTS demo.sp_noop() CASCADE;
DROP PROCEDURE IF EXISTS demo.sp_reset_status(VARCHAR) CASCADE;
DROP TABLE IF EXISTS demo.complex_types CASCADE;
DROP TABLE IF EXISTS demo.trigger_target CASCADE;
DROP TABLE IF EXISTS demo.object_test CASCADE;
DROP VIEW IF EXISTS demo.v_object_test;
DROP SEQUENCE IF EXISTS demo.seq_demo;
DROP FUNCTION IF EXISTS demo.fn_add(integer, integer) CASCADE;
DROP FUNCTION IF EXISTS demo.fn_object_test_audit() CASCADE;
DROP FUNCTION IF EXISTS demo.object_test_trg_object_test_insert_fn() CASCADE;
DROP FUNCTION IF EXISTS demo.object_test_trg_object_test_update_fn() CASCADE;
DROP TYPE IF EXISTS demo.mood CASCADE;
DROP TYPE IF EXISTS demo.t_address CASCADE;
DROP DOMAIN IF EXISTS demo.t_code CASCADE;

CREATE SEQUENCE demo.seq_demo START WITH 100 INCREMENT BY 1;

-- 对象测试表：主键、唯一约束、自引用外键、检查约束、索引
CREATE TABLE demo.object_test (
    id BIGINT NOT NULL DEFAULT nextval('demo.seq_demo') PRIMARY KEY,
    code VARCHAR(32) NOT NULL CONSTRAINT uq_object_test_code UNIQUE,
    name VARCHAR(64) NOT NULL,
    parent_code VARCHAR(32),
    status VARCHAR(16) NOT NULL DEFAULT 'NEW',
    amount NUMERIC(12, 2) NOT NULL DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_object_test_parent FOREIGN KEY (parent_code)
        REFERENCES demo.object_test (code) ON UPDATE CASCADE ON DELETE SET NULL,
    CONSTRAINT ck_object_test_status CHECK (status IN ('NEW', 'ACTIVE', 'CLOSED')),
    CONSTRAINT ck_object_test_amount CHECK (amount >= 0)
);

CREATE INDEX idx_object_test_name ON demo.object_test (name);
CREATE INDEX idx_object_test_parent_code ON demo.object_test (parent_code);

COMMENT ON TABLE demo.object_test IS '数据库对象测试表';
COMMENT ON COLUMN demo.object_test.code IS '业务编码（唯一键、外键引用列）';
COMMENT ON COLUMN demo.object_test.parent_code IS '父编码（自引用外键）';

-- 触发器目标表
CREATE TABLE demo.trigger_target (
    id BIGINT NOT NULL DEFAULT nextval('demo.seq_demo') PRIMARY KEY,
    ref_id BIGINT NOT NULL,
    action VARCHAR(16) NOT NULL,
    action_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_trigger_target_ref_id ON demo.trigger_target (ref_id);

COMMENT ON TABLE demo.trigger_target IS '触发器目标表';

-- 触发器函数：INSERT/UPDATE 分别维护，避免设计器按单个触发器回显时共用 TG_OP 分支
CREATE OR REPLACE FUNCTION demo.object_test_trg_object_test_insert_fn()
    RETURNS trigger
    LANGUAGE plpgsql
AS $$
BEGIN
    INSERT INTO demo.trigger_target (ref_id, action) VALUES (NEW.id, 'INSERT');
    RETURN NULL;
END;
$$;

CREATE OR REPLACE FUNCTION demo.object_test_trg_object_test_update_fn()
    RETURNS trigger
    LANGUAGE plpgsql
AS $$
BEGIN
    INSERT INTO demo.trigger_target (ref_id, action) VALUES (NEW.id, 'UPDATE');
    RETURN NULL;
END;
$$;

CREATE TRIGGER trg_object_test_insert
    AFTER INSERT ON demo.object_test
    FOR EACH ROW EXECUTE FUNCTION demo.object_test_trg_object_test_insert_fn();

CREATE TRIGGER trg_object_test_update
    AFTER UPDATE ON demo.object_test
    FOR EACH ROW EXECUTE FUNCTION demo.object_test_trg_object_test_update_fn();

-- 标量函数
CREATE OR REPLACE FUNCTION demo.fn_add(a integer, b integer)
    RETURNS integer
    LANGUAGE sql
AS $$
    SELECT a + b;
$$;

-- 存储过程：无参空过程、带 IN 参数的更新过程（plpgsql，结构与 EasyShell 过程设计器生成一致）
CREATE PROCEDURE demo.sp_noop()
LANGUAGE plpgsql
AS $$
BEGIN
    NULL;
END;
$$;

CREATE PROCEDURE demo.sp_reset_status(p_code VARCHAR(32))
LANGUAGE plpgsql
AS $$
BEGIN
    UPDATE demo.object_test SET status = 'NEW' WHERE code = p_code;
END;
$$;

COMMENT ON PROCEDURE demo.sp_noop() IS '空存储过程';
COMMENT ON PROCEDURE demo.sp_reset_status(VARCHAR) IS '按业务编码重置对象状态的存储过程';

-- 视图
CREATE VIEW demo.v_object_test AS
SELECT id, code, name, parent_code, status, amount, created_at
FROM demo.object_test
WHERE status <> 'CLOSED';

-- 样例数据：特殊字符、空串、NULL
INSERT INTO demo.object_test (code, name, parent_code, status, amount) VALUES
    ('ROOT', 'Root Node', NULL, 'ACTIVE', 100.00),
    ('CHILD-1', 'Child Node 1', 'ROOT', 'NEW', 10.50),
    ('CHILD-2', 'Child Node 2', 'ROOT', 'CLOSED', 0.00),
    ('EMPTY', '', NULL, 'NEW', 0.00),
    ('QUOTE', 'O''Brien "quoted"', NULL, 'ACTIVE', 3.14),
    ('NULL-PARENT', 'Null Parent Sample', NULL, 'NEW', 0.00);

-- 复杂类型测试表（sqlserver 兼容模式下二进制统一用 VARBINARY，JSON 存 TEXT）
CREATE TABLE demo.complex_types (
    id BIGINT NOT NULL DEFAULT nextval('demo.seq_demo') PRIMARY KEY,
    c_tinyint SMALLINT,
    c_smallint SMALLINT,
    c_int INTEGER,
    c_bigint BIGINT,
    c_float REAL,
    c_double DOUBLE PRECISION,
    c_decimal NUMERIC(18, 6),
    c_char CHAR(8),
    c_varchar VARCHAR(64),
    c_text TEXT,
    c_bool BOOLEAN,
    c_date DATE,
    c_time TIME,
    c_datetime DATETIME,
    c_timestamp DATETIME,
    c_binary VARBINARY(16),
    c_varbinary VARBINARY(64),
    c_blob VARBINARY(64),
    c_json TEXT
);

COMMENT ON TABLE demo.complex_types IS '复杂类型测试表';

INSERT INTO demo.complex_types
    (c_tinyint, c_smallint, c_int, c_bigint, c_float, c_double, c_decimal,
     c_char, c_varchar, c_text, c_bool, c_date, c_time, c_datetime, c_timestamp,
     c_binary, c_varbinary, c_blob, c_json)
VALUES
    (12, 1234, 345678, 1234567890123, 1.5, 3.141592653589793, 12345.678901,
     'abc', 'varchar-value', 'long text with ''quote'' and "double"', true,
     '2026-01-02', '03:04:05', '2026-01-02 03:04:05', '2026-01-02 03:04:05',
     decode('01020304', 'hex')::varbinary, decode('DEADBEEF', 'hex')::varbinary,
     decode('CAFE', 'hex')::varbinary,
     '{"k":"v","n":1}');

-- 自定义类型：枚举、复合类型、域类型（EasyShell 类型树分别按 pg_type.typtype 的 e/c/d 展示）
CREATE TYPE demo.mood AS ENUM ('happy', 'ok', 'sad');

CREATE TYPE demo.t_address AS (
    province VARCHAR(32),
    city VARCHAR(64),
    zip VARCHAR(16)
);

CREATE DOMAIN demo.t_code AS VARCHAR(32);

COMMENT ON TYPE demo.mood IS '心情枚举类型';
COMMENT ON TYPE demo.t_address IS '地址复合类型';
COMMENT ON DOMAIN demo.t_code IS '业务编码域类型';
