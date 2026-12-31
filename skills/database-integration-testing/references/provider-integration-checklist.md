# Provider Integration Checklist

Use this checklist when adding a database or auditing an incomplete adapter.

## 1. Shared database layer

Verify the generic layer before writing database-specific workarounds:

- `fx-db`: dialect enum, SQL parser mapping, pagination, URL patterns, provider
  selection, metadata placeholders, and connection lifecycle.
- `base-common`: `SqlDatabase`, lexical profile, dialect factory, formatter, splitter,
  terminators, comments, quoted identifiers, and routine bodies.
- Provider registry: driver coordinate, default port, aliases, JDK target,
  dependencies, mirrors, and download metadata.

Each driver version must load in its own class loader. Do not add an implementation
driver class to client business imports merely to make a development test compile.

## 2. EasyShell adapter surface

Compare with a mature adapter and verify all relevant layers:

- prototype/type registration and JDBC type mapping;
- connection manager URL, properties, schema context, proxy/SSL behavior;
- `Shell<Db>Client` object discovery and SQL execution;
- column, record, table, view, index, constraint, sequence, routine, and type models;
- import, export, dump, SQL-file execution, and transport handlers;
- tree items, tabs, popup controllers, view factory, i18n, and SVG resources;
- error classification, ignored-drop behavior, and user-facing diagnostics;
- packaged-provider exclusions so development drivers are not bundled accidentally.

Search for hard-coded driver/catalog syntax copied from another database. Common
examples are Oracle `DUAL`, `ROWID`, `TO_CLOB`, `TO_BLOB`, `DBMS_METADATA`, and
`VARCHAR2`; MySQL backticks and `DELIMITER`; SQL Server `GO`.

## 3. Metadata and DDL

Verify against a live database rather than assuming another dialect's catalog:

- exact precision/scale and JDBC type codes, including negative type codes;
- identity/generated/default/nullability semantics;
- table-space clause and identifier quoting;
- primary-key discovery for tables and updatable/read-only views;
- view text: some catalogs store a full `CREATE VIEW`, while others store only the
  query body;
- routine text and DB2 CLP terminator directives.

Preserve source precision during transport. A source `DECIMAL(18,4)` must not become
`DECIMAL(16,4)` because a catalog field follows Oracle's `DATA_PRECISION` convention.

## 4. Provider-only verification

The live test should configure a temporary JDBC provider manager with the test driver,
then start the client normally. This proves the provider path as well as the adapter.
Restore the application provider manager after the test class.

## 5. Review gate

Before considering the adapter complete:

- no concrete JDBC driver class is needed by ordinary client code;
- provider and database dialect compile together;
- every advertised complex type has a live round trip;
- DDL generated from metadata can recreate the fixture;
- differences that cannot be implemented are documented with database error codes.

## 6. PolarDB-X engine caveats

本项目接入目标是 PolarDB-X（开源分布式版，兼容 MySQL 协议，版本串
`5.6.29-PXC-5.4.13-...`，产品 `Tddl Server (ALIBABA)`），不是阿里云 PolarDB MySQL 版。
PolarDB-X 是分布式代理，目录与 DDL 支持存在自身限制。Detect it from `selectVersion()/selectProduct()`
(`ShellPolardbxClient.isPolardbxServer()`) and gate capabilities explicitly:

- `information_schema.TABLES` does not list views: query `information_schema.VIEWS`
  as the driving table in both `selectView` and `selectViews`;
- `information_schema.VIEWS.IS_UPDATABLE` is always `NO` for simple views, so the
  adapter marks views read-only and record-matrix lanes skip view-write cells;
- `RENAME TABLE` on a view fails with `PXC-4642 Unknown table`; recreate from
  `SHOW CREATE VIEW` with the new name and drop the old view instead;
- `information_schema.check_constraints` is absent; `CHECK` in `CREATE TABLE` is
  accepted but `SHOW CREATE TABLE` then throws `TddlNestableRuntimeException`, so
  `isSupportFeature(CHECK)` must be false;
- `CREATE FUNCTION/PROCEDURE/TRIGGER/EVENT` are rejected (`PXC-4998 ERR_NOT_SUPPORT`,
  or `PXC-4614` when the body reaches the DN); `isSupportFeature(EVENT)` must be false;
- foreign keys fail with `PXC-4500 Do not support foreign key`;
- generated columns lose their expression in `SHOW CREATE TABLE` (only `STORED`
  remains), so treat them as unsupported and skip generated-column fixtures;
- `SHOW FULL COLUMNS` returns the literal string `NULL` as collation for view columns;
  guard `parseCollation` against `"NULL"` and values without `_`;
- `TIMESTAMP` columns are implicitly `NOT NULL DEFAULT CURRENT_TIMESTAMP`, so writing
  `NULL` produces the current time; record-matrix has a separate skipped cell;
- `SET GLOBAL sql_mode` is silently ignored and sessions are not pinned, so
  `ANSI_QUOTES` cannot be relied on: the record driver rewrites `"` identifiers to
  backticks in its SQL executor and scalar/count helpers;
- TINYINT(1) boolean columns may come back as `byte[]`; normalize to `Boolean` in
  `valueStandardization` before SQL literal formatting, otherwise INSERT SQL contains
  `[B@...`;
- Docker image `polardbx/polardb-x:2.x` (test fixture currently 2.4.2): CN listens on 8527 (`polardbx_root/123456`);
  GMS on 4886; DDL is very slow (30 s to minutes) so live tests need timeouts >= 300 s
  via `-Dpolardbx.timeout`, and both `Client.connectTimeOut` and `client.start(ms)` must
  be raised (passing 5000 to `start` overrides it back to a 5 s socket timeout).

## 7. InterSystems IRIS engine caveats

详见 `SKILL.md` 的「InterSystems IRIS 专用协议接入与真库矩阵 (2026-12-30)」。审计 IRIS 或同类
namespace + schema 双层模型的方言时重点检查：

- `Connection.setSchema` 是否真生效（IRIS 为 no-op）；**禁用 `SET OPTION DEFAULT_SCHEMA`**
  （污染计划缓存跨 schema 串数据），改用 `ShellIrisSqlScopeUtil` 词法补 `"schema".` 前缀，
  并确认客户端 SQL 执行、终端、查询和 LLM `execSqlRawInScope` 全部走同一作用域工具。
- LLM 链路：`LLMDBToolsUtil.formatResult` 的 `instanceof` 链包含新方言结果类（否则 `execute_sql`
  静默返回 `"OK"`，必须用真库断言返回行内容）；schema scope 的 `execSqlRawInScope` 覆写为
  `defaultDatabase()` + 限定 SQL。
- 类型与脚本字面量：布尔列用 `BIT`（裸 `BOOLEAN` 当用户类报 #5373）；精度上限 16；
  日期时间写 ISO 字符串字面量（`DATE '...'`/`0x...`/`X'...'` 会被 `%qpar` 参数化破坏）；
  列注释用内联 `%Description`；无表级 CHECK/SEQUENCE/多行 VALUES/例程 `SQL SECURITY`
  （对应 `isSupportFeature` 与高级页签隐藏）。例程参数名/`:hostVar` 无下划线，函数返回先
  `SELECT ... INTO :r` 再 `RETURN :r`；`DROP FUNCTION/PROCEDURE` 不带括号。
- 触发器与 schema 清理：`DROP TRIGGER` 有前缀 schema 重叠误删风险（客户端守卫 + 全限定名）；
  空 schema 不在 `SCHEMATA`/`getSchemas` 中列出，`selectSchemas`/`existSchema` 必须合并
  `%Library.Global_Get` 读取的 `^oddPKG(,"sqlname")`（过滤系统名与含 `.` 的非法历史名），
  `createSchema` 用 `CREATE SCHEMA IF NOT EXISTS`；测试后清理用会抛错的 `executeSqlList`
  `DROP SCHEMA ... CASCADE` 而非吞异常的 `executeSqlSimple`，且先删长名 schema。
- IRIS 默认隔离级别 `READ UNCOMMITTED`：脏读验证场景记显式 SKIP，且能力 SKIP 检查必须放在
  `createTable` 之前，避免绕过 `try/finally` 清理泄漏测试表；新协议接入同步更新硬编码方言/目标计数断言。

## 8. QuestDB engine caveats

详见 `SKILL.md` 的「QuestDB 专用协议接入与真库矩阵 (2026-12-31)」与 `docs/questdb/requirements-and-design.md`。
接入或审计 QuestDB 时重点检查：

- **专用协议**：`ShellQuestdbClient` 独立实现，不使用通用 JDBC 兼容路径；驱动是 PostgreSQL 线协议
  `org.postgresql.Driver`（`questdb-jdbc` 独立 `standard` 条目），URL 必须带 `preferQueryMode=simple`。
- **单库无 schema**：`supportCatalogs/supportSchemas=false`，树为 FLAT 根节点；`scopeName()` 取 URL 库名。
- **WAL 默认与 BYPASS WAL**：服务端 `cairo.wal.enabled.default=true`，建表关闭 WAL 必须显式 `BYPASS WAL`；
  WAL 表 DDL/DML 异步生效需轮询；`SET TYPE WAL/BYPASS WAL` 是延迟转换（`_convert` 标记，表重开/重启后生效）。
- **DECIMAL 字面量**：裸小数字面量是 DOUBLE，写入 DECIMAL 列报 `inconvertible types: DOUBLE -> DECIMAL(p,s)`；
  `DECIMAL = '字符串'` 无匹配运算符。SQL 字面量必须走 `ShellQuestdbDataUtil.literal(value, column)`
  输出 `CAST('值' AS DECIMAL(p,s))`（导入/转储/传输/导出格式化器/记录页 SQL 共用一个入口）。
- **TTL 归一化**：`TTL 7 DAYS` 回读 `ttlValue=1, ttlUnit=WEEK`，按总量断言。
- **不支持项**：主键/唯一/CHECK/外键/触发器/函数/过程/序列/注释/生成列/自增/默认值/行级 DELETE 均不支持，
  目录查询返回空且记录页删除报 `does not support row-level DELETE`；视图只读，改名按重建+删除旧视图实现。
- **双实例传输测试**：第二实例必须关闭 `line.tcp.enabled=false` 与 `http.min.enabled=false`，
  源/目标连接必须 URL 不同，测试覆盖同连接拒绝。
- **测试编译限制**：本机安全策略阻止读取 `GreatsqlViewPrimaryKeyLiveTest.java` 时，用
  `mvn -o -q compile` + surefire 报告的 `java.class.path` 对测试源 `javac` + `mvn -o -q surefire:test`。
