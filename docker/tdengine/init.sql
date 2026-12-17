-- TDengine 基准测试对象（时序库，普通表首列必须为 TIMESTAMP）。
-- 通过 docker exec -i taos 导入，不挂载本地文件。

DROP DATABASE IF EXISTS demo;
CREATE DATABASE IF NOT EXISTS demo KEEP 365 DURATION 10 DAYS 1;
USE demo;

CREATE TABLE IF NOT EXISTS object_test (
    ts          TIMESTAMP,
    id          INT,
    name        VARCHAR(100),
    amount      DOUBLE,
    remark      VARCHAR(200)
);

INSERT INTO object_test VALUES
    ('2026-01-01 09:00:00', 1, 'alpha',   10.5,  'first'),
    ('2026-01-02 09:00:00', 2, 'beta',    20.0,  NULL),
    ('2026-01-03 09:00:00', 3, 'gamma',   30.25, 'third'),
    ('2026-01-04 09:00:00', 4, 'delta',   40.0,  NULL),
    ('2026-01-05 09:00:00', 5, 'epsilon', 50.75, 'fifth'),
    ('2026-01-06 09:00:00', 6, 'zeta',    60.0,  NULL);

CREATE TABLE IF NOT EXISTS complex_types (
    ts       TIMESTAMP,
    id       INT,
    payload  VARCHAR(500)
);

INSERT INTO complex_types VALUES ('2026-01-01 09:00:00', 1, '{"k":"v","n":7}');
