-- openGauss 5.1.0 测试对象初始化脚本
-- 不挂载文件，容器 healthy 后经标准输入导入（以 gaussdb 用户连接 gaussdb 库）：
--   docker exec -i easyshell-opengauss sh -c \
--     'export GAUSSHOME=/usr/local/opengauss LD_LIBRARY_PATH=/usr/local/opengauss/lib:/usr/local/opengauss/lib64; \
--      $GAUSSHOME/bin/gsql -h 127.0.0.1 -p 5432 -U gaussdb -W OpenGauss@2026 -d gaussdb' < init.sql
-- 脚本可重复执行：先删除再重建对象，样例数据随表重建。

CREATE SCHEMA IF NOT EXISTS demo;

-- 清理旧对象
DROP TABLE IF EXISTS demo.complex_types CASCADE;
DROP TABLE IF EXISTS demo.trigger_target CASCADE;
DROP TABLE IF EXISTS demo.object_test CASCADE;
DROP VIEW IF EXISTS demo.v_object_test;
DROP SEQUENCE IF EXISTS demo.seq_demo;
DROP FUNCTION IF EXISTS demo.fn_add(integer, integer) CASCADE;
DROP FUNCTION IF EXISTS demo.fn_object_test_audit() CASCADE;
DROP PROCEDURE IF EXISTS demo.sp_reset_status(VARCHAR) CASCADE;
DROP PROCEDURE IF EXISTS demo.sp_noop() CASCADE;
DROP TYPE IF EXISTS demo.mood CASCADE;
DROP TYPE IF EXISTS demo.t_address CASCADE;
-- openGauss 不支持 DROP DOMAIN，域类型用 DROP TYPE 删除
DROP TYPE IF EXISTS demo.t_code CASCADE;

CREATE SEQUENCE demo.seq_demo START WITH 100 INCREMENT BY 1;

-- 自定义类型（3 个）：枚举、复合类型、域类型
CREATE TYPE demo.mood AS ENUM ('happy', 'ok', 'sad');

CREATE TYPE demo.t_address AS (
    province VARCHAR(32),
    city VARCHAR(64),
    zip VARCHAR(16)
);

CREATE DOMAIN demo.t_code AS VARCHAR(32);

COMMENT ON TYPE demo.mood IS '心情枚举';
COMMENT ON TYPE demo.t_address IS '地址复合类型';
COMMENT ON DOMAIN demo.t_code IS '业务编码域类型';

-- 对象测试表：主键、唯一约束、自引用外键、检查约束、索引
CREATE TABLE demo.object_test (
    id BIGINT NOT NULL DEFAULT nextval('demo.seq_demo') PRIMARY KEY,
    code VARCHAR(32) NOT NULL CONSTRAINT uq_object_test_code UNIQUE,
    name VARCHAR(64) NOT NULL,
    parent_code VARCHAR(32),
    status VARCHAR(16) NOT NULL DEFAULT 'NEW',
    amount NUMERIC(12, 2) NOT NULL DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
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
    action_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_trigger_target_ref_id ON demo.trigger_target (ref_id);

COMMENT ON TABLE demo.trigger_target IS '触发器目标表';

-- 触发器函数：记录 object_test 的插入/更新
CREATE OR REPLACE FUNCTION demo.fn_object_test_audit()
    RETURNS trigger
    LANGUAGE plpgsql
AS $$
BEGIN
    IF TG_OP = 'INSERT' THEN
        INSERT INTO demo.trigger_target (ref_id, action) VALUES (NEW.id, 'INSERT');
    ELSE
        INSERT INTO demo.trigger_target (ref_id, action) VALUES (NEW.id, 'UPDATE');
    END IF;
    RETURN NULL;
END;
$$;

CREATE TRIGGER trg_object_test_insert
    AFTER INSERT ON demo.object_test
    FOR EACH ROW EXECUTE PROCEDURE demo.fn_object_test_audit();

CREATE TRIGGER trg_object_test_update
    AFTER UPDATE ON demo.object_test
    FOR EACH ROW EXECUTE PROCEDURE demo.fn_object_test_audit();

-- 标量函数
CREATE OR REPLACE FUNCTION demo.fn_add(a integer, b integer)
    RETURNS integer
    LANGUAGE sql
AS $$
    SELECT a + b;
$$;

-- 存储过程（2 个）：openGauss 使用原生 PL/SQL 体，不支持 LANGUAGE plpgsql + $$ 包裹，也没有 RETURNS
CREATE OR REPLACE PROCEDURE demo.sp_noop()
AS
BEGIN
    NULL;
END;
/

CREATE OR REPLACE PROCEDURE demo.sp_reset_status(p_code IN VARCHAR(32))
AS
BEGIN
    UPDATE demo.object_test SET status = 'NEW' WHERE code = p_code;
END;
/

-- openGauss 不支持 COMMENT ON PROCEDURE，过程注释通过 COMMENT ON FUNCTION 写入
COMMENT ON FUNCTION demo.sp_noop() IS '空过程';
COMMENT ON FUNCTION demo.sp_reset_status(VARCHAR) IS '重置状态过程';

-- 视图
CREATE VIEW demo.v_object_test AS
SELECT id, code, name, parent_code, status, amount, created_at
FROM demo.object_test
WHERE status <> 'CLOSED';

-- 按业务角色授权给业务用户 gaussdb
GRANT USAGE ON SCHEMA demo TO gaussdb;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA demo TO gaussdb;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA demo TO gaussdb;
GRANT EXECUTE ON ALL FUNCTIONS IN SCHEMA demo TO gaussdb;

-- 样例数据：特殊字符、空串、NULL
INSERT INTO demo.object_test (code, name, parent_code, status, amount) VALUES
    ('ROOT', 'Root Node', NULL, 'ACTIVE', 100.00),
    ('CHILD-1', 'Child Node 1', 'ROOT', 'NEW', 10.50),
    ('CHILD-2', 'Child Node 2', 'ROOT', 'CLOSED', 0.00),
    ('EMPTY', '', NULL, 'NEW', 0.00),
    ('QUOTE', 'O''Brien "quoted"', NULL, 'ACTIVE', 3.14),
    ('NULL-PARENT', 'Null Parent Sample', NULL, 'NEW', 0.00);

-- 复杂类型测试表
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
    c_datetime TIMESTAMP,
    c_timestamp TIMESTAMP,
    c_binary BYTEA,
    c_varbinary BYTEA,
    c_blob BYTEA,
    c_json JSON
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
     decode('01020304', 'hex'), decode('DEADBEEF', 'hex'), decode('CAFE', 'hex'),
     '{"k":"v","n":1}');
