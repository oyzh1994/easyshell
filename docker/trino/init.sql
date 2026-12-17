-- Trino 基准测试对象（写入 memory catalog 的 default schema；memory 连接器重启后数据清空）。
-- 通过 docker exec -i 导入，不挂载本地文件。

DROP TABLE IF EXISTS memory.default.complex_types;
DROP TABLE IF EXISTS memory.default.object_test;

CREATE TABLE memory.default.object_test (
    id          bigint,
    name        varchar(100),
    amount      decimal(12,2),
    created_at  timestamp,
    remark      varchar(200)
);

INSERT INTO memory.default.object_test VALUES
    (1, 'alpha',   10.50, TIMESTAMP '2026-01-01 09:00:00', 'first'),
    (2, 'beta',    20.00, TIMESTAMP '2026-01-02 10:00:00', NULL),
    (3, 'gamma',   30.25, TIMESTAMP '2026-01-03 11:00:00', 'third'),
    (4, 'delta',   40.00, TIMESTAMP '2026-01-04 12:00:00', NULL),
    (5, 'epsilon', 50.75, TIMESTAMP '2026-01-05 13:00:00', 'fifth'),
    (6, 'zeta',    60.00, TIMESTAMP '2026-01-06 14:00:00', NULL);

CREATE TABLE memory.default.complex_types (
    id        bigint,
    payload   varchar(500)
);

INSERT INTO memory.default.complex_types VALUES (1, '{"k":"v","n":7}');
