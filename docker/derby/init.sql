-- Apache Derby 基准测试对象（嵌入式内存库，JVM 退出即清空）。
-- 内存库连接串：jdbc:derby:memory:compat_it;create=true
-- 通过通用 JDBC 客户端建表导入，无需容器、无需挂载文件。

CREATE TABLE object_test (
    id          INTEGER NOT NULL PRIMARY KEY,
    name        VARCHAR(100),
    amount      DECIMAL(12,2),
    created_at  TIMESTAMP,
    remark      VARCHAR(200)
);

INSERT INTO object_test VALUES
    (1, 'alpha',   10.50, '2026-01-01 09:00:00', 'first'),
    (2, 'beta',    20.00, '2026-01-02 10:00:00', NULL),
    (3, 'gamma',   30.25, '2026-01-03 11:00:00', 'third'),
    (4, 'delta',   40.00, '2026-01-04 12:00:00', NULL),
    (5, 'epsilon', 50.75, '2026-01-05 13:00:00', 'fifth'),
    (6, 'zeta',    60.00, '2026-01-06 14:00:00', NULL);

CREATE TABLE complex_types (
    id       INTEGER NOT NULL PRIMARY KEY,
    payload  VARCHAR(500)
);

INSERT INTO complex_types VALUES (1, '{"k":"v","n":7}');
