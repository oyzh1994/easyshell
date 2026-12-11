-- SQLite 表设计深度测试 fixture。
-- 占位符 @PREFIX@ 由测试运行时替换为唯一表名前缀。
-- 覆盖：复合主键、复合外键、自引用、检查、唯一索引、特殊字符与数值边界数据。
-- SQLite 外键/检查写在表级 constraints 中，设计页保存时按同一格式重建。

DROP TABLE IF EXISTS "@PREFIX@_CHILD";
DROP TABLE IF EXISTS "@PREFIX@_PARENT";

CREATE TABLE "@PREFIX@_PARENT" (
    "tenant_id" INTEGER NOT NULL,
    "code" TEXT NOT NULL,
    "name" TEXT NOT NULL,
    "amount" NUMERIC NOT NULL DEFAULT 0,
    "parent_code" TEXT,
    PRIMARY KEY ("tenant_id", "code"),
    CHECK ("amount" >= 0),
    FOREIGN KEY ("tenant_id", "parent_code") REFERENCES "@PREFIX@_PARENT" ("tenant_id", "code") ON UPDATE CASCADE ON DELETE SET NULL
);
CREATE UNIQUE INDEX "UK_@PREFIX@_PARENT_NAME" ON "@PREFIX@_PARENT" ("name");

CREATE TABLE "@PREFIX@_CHILD" (
    "id" INTEGER PRIMARY KEY AUTOINCREMENT,
    "tenant_id" INTEGER NOT NULL,
    "parent_code" TEXT NOT NULL,
    "label" TEXT,
    "score" NUMERIC,
    FOREIGN KEY ("tenant_id", "parent_code") REFERENCES "@PREFIX@_PARENT" ("tenant_id", "code") ON DELETE CASCADE ON UPDATE CASCADE,
    CHECK ("score" >= 0)
);
CREATE INDEX "IDX_@PREFIX@_CHILD_LABEL" ON "@PREFIX@_CHILD" ("label");

INSERT INTO "@PREFIX@_PARENT" ("tenant_id", "code", "name", "amount", "parent_code") VALUES
    (1, 'ROOT', '第一行：中文-😀', 12.345678, NULL),
    (1, 'CHILD', 'quote '' double " slash \\', 0.000001, 'ROOT'),
    (2, 'EMPTY', '', 1, NULL);
INSERT INTO "@PREFIX@_CHILD" ("tenant_id", "parent_code", "label", "score") VALUES
    (1, 'ROOT', 'child-one', 99.9999),
    (1, 'CHILD', 'child-two', 0),
    (2, 'EMPTY', NULL, NULL);
