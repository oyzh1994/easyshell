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

## 9. Apache Hive engine caveats

详见 `SKILL.md` 的「Apache Hive 专用协议接入与真库矩阵 (2027-01-01)」与 `docs/hive/requirements-and-design.md`。
接入或审计 Hive 时重点检查：

- **专用协议**：`ShellHiveClient` 独立实现，不使用通用 JDBC 兼容路径；驱动 `org.apache.hive:hive-jdbc:4.0.1@standalone`
  （`org.apache.hive.jdbc.HiveDriver`）独立 `standard` 条目，URL `jdbc:hive2://{host}:{port}/{database}`。
  本地开发驱动目录必须有 `meta.json`，`ShellJdbcDriverContext.SUPPORTED_TYPES` 必须包含 `"HIVE"`，否则报
  `JDBC provider not installed: hive-jdbc`。
- **库/schema 作用域**：支持库、不支持 schema、按库连接（`supportDatabase=true`、`supportSchema=false`、`connectByDatabase=true`）；
  树按库分组 Tables/Views/Queries/Terminal，不展示索引/触发器/函数/过程等 Hive 不支持对象。
- **元数据解析**：`DESCRIBE FORMATTED` 的 `# col_name`、`# Partition Information`、`# Detailed Table Information` 等段/子标记
  必须区分，子标记不能重置分区段；默认值行是同一行的 `[Column Name:x, Default Value:y]` 两列，需要同时解析；
  单对象 `selectTable`/`selectView` 非 `full` 也必须加载详情，否则树编辑拿不到视图定义/表存储属性。
- **分页与批量写入**：Hive 无序读取（ORC 多任务）下无 `ORDER BY` 的 `LIMIT/OFFSET` 跨查询顺序不稳定，`selectRecords`
  分页时需追加所有基础类型列（跳过 ARRAY/MAP/STRUCT/UNIONTYPE）`ORDER BY ... ASC`；`insertBatch` 必须去掉语句末尾 `;`
  （Hive JDBC `executeUpdate` 报 `extraneous input ';'`）并跳过空 SQL。
- **append-only 记录**：非 ACID 表已有记录只读（记录页/查询结果 `HiveRecord`/`HiveRecordProperty` 只读），
  `updateRecord`/`deleteRecord` 抛 `ShellException`；`ShellRecordTargets` 必须注册 `HIVE -> new HiveRecord(columns)`，
  否则查询目标 `createRecord` 返回 null。`ShellHiveQueryResult.isUpdatable()=false`。
- **DDL/选项坑**：Hive 4 管理表默认翻译为 EXTERNAL（`SHOW CREATE TABLE` 返回 `CREATE EXTERNAL TABLE`），显式 EXTERNAL
  表不支持 `DEFAULT` 约束；`REPLACE COLUMNS` 删列仅原生 SerDe（TEXTFILE）支持，ORC 报 `Replacing columns cannot drop
  columns ... SerDe may be incompatible`；列类型只能放宽；已有表不能改分区列（扩展面板已有列的分区复选框只读展示）；
  FXML 控件 `fx:id` 禁止用保留名 `location`（与 FXMLLoader 保留属性冲突，导致控制器字段未注入），用 `storageLocation`；
  `FXCheckBox` 在 FXML 中使用 `prefHeight` 而非 `realHeight`。
- **数据工作流**：单表 dump 必须包含 `DROP TABLE IF EXISTS db.table;` 才能恢复（Hive translated external 可 purge 数据）；
  跨库传输目标表 DDL 前清空源 `location`，避免源/目标共享 warehouse 目录；视图传输按标识符边界重写来源库限定符
  （跳过字符串字面量），源/目标同连接报 `Source and target Hive connections must be different`。
- **测试环境**：Docker 容器 `easyshell-hive`（`apache/hive:4.0.1`，`10000:10000`/`10002:10002`，账号 `hive` 空密码，
  库 `default`，数据卷 `easyshell-hive-data`）；测试属性 `hive.host/port/user/password/database`，启动等待 healthy；
  GUI 测试 `HiveGuiIntegrationTest` 需覆盖真实树/记录/查询目标/终端与所有 Hive 专用 FXML。

## 10. Trino engine caveats

详见 `docs/trino/requirements-and-design.md` 与 `client-integration-test-matrix.md` 的「2027-01-02 Trino 专用协议接入与真库矩阵」。
接入或审计 Trino 时重点检查：

- **专用协议**：`ShellTrinoClient` 独立实现，不进入通用 JDBC `TAG_COMPAT`；`ShellPrototype.TRINO` / `DBDialect.TRINO` / `SqlDatabase.TRINO` 全链路映射；`driver/drivers.json` 声明 `trino-jdbc`（`type=TRINO`、`tags=[standard]`、`io.trino:trino-jdbc:484`、URL `jdbc:trino://{host}:{port}/{database}`、默认端口 8080），`{database}` 填 `catalog/schema`；本地驱动目录 `~/.easyshell_dev/drivers/trino-jdbc-remote-484/` 需要 jar 与 `meta.json`。
- **作用域与语法**：`supportDatabase=true`（catalog）、`supportSchema=true`（schema）；标识符用双引号包裹、字面量用单引号且内部单引号双写；分页必须 `OFFSET m LIMIT n`；schema 改名 `ALTER SCHEMA "catalog"."old" RENAME TO "new"`（新名不带 catalog）。
- **连接头限制**：Trino JDBC 把 schema 放进 `X-Trino-Schema` HTTP 头，含中文/不可打印字符会被 HTTP 客户端拒绝；`ShellTrinoClient.connection` 对非 ASCII schema 传 null，SQL 中始终显式写 `"catalog"."schema"."object"` 限定名。
- **结果归属与可更新判断**：`DBExecuteResult.parseResult` 的 `fillColumnSource` 会把 JDBC schema 写入 `column.dbName`；Trino 查询结果必须由 `ShellTrinoClient.executeSql` 写回执行 catalog/schema，`resolveQueryWriteTarget` 优先采用执行 catalog/schema；查询追加沿用 `DBBaseSqlParser.isFullColumn` 仅识别 `SELECT *` 的完整字段投影约定，部分列/聚合/连接/复杂视图保持只读。
- **复杂类型与数据字面量**：`ARRAY/MAP/ROW/DECIMAL/TIMESTAMP` 通过 `ShellTrinoDataUtil` 生成 Trino 字面量；JDBC `Object[]` 结果在 `valueStandardization` 中转换为 `Arrays.asList`，否则数组退化为单元素；`stripTimeZone` 需保留日期中的 `-`，只剥离时间末尾时区后缀；`ShellTrinoColumnUtil.toDdlType` 输出大写规范基础类型（如 `DECIMAL(12, 2)`、`VARCHAR(64)`、`TIMESTAMP(3)`），复杂类型保留 `fullType`。
- **DDL / dump / export**：`TrinoTableCreateSqlGenerator`/`TrinoTableAlertSqlGenerator` 优先使用 `param.getDbName()` 否则回退 `table.dbName`（保留 catalog）；`TrinoDdlUtil.alterTableStatements` 旧列快照需包含被删除列；`SHOW CREATE TABLE` 表头仅两段且不带引号，dump 前用 `TrinoDdlUtil.qualifyShowCreateTable` 改写为带引号的三段限定名；单对象 dump 需先判表、不存在则按 `dumpView` 输出 `DROP VIEW IF EXISTS` + `TrinoViewCreateSqlGenerator.createView`；`ShellTrinoDataFormatter.tableReference` 输出 `"catalog"."schema"."table"`。
- **记录与视图**：memory connector 表 append-only（已有记录只读、`UPDATE/DELETE/TRUNCATE` 抛 `ShellException`，支持 `INSERT`）；`ShellTrinoViewUtil` 按单引号字符串/双引号标识符修正词法解析简单单表投影视图（`SELECT *`/别名/WHERE/ORDER BY）并映射写入基表，已有记录只读，聚合/连接/表达式视图只读；`ShellTrinoSchemaTreeItem` 必须实现 `newTableNode/newViewNode/newTable/newView`，分组固定 Tables/Views/Queries/Terminal。
- **共享层**：`fx-base` `DBDialect.TRINO` 必须加入 `DBUtil.isSqlDialect`、`JdbcDriverUtil.guessUrlPatterns`/`inferType`、`DBBaseSqlParser`、`DBColumnUtil`、`DBDataUtil`；图标 `TrinoSVGGlyph` + `/fx-svg/database/trino.svg`（纯 path）；FXML 连接页默认端口 8080、数据库 `memory/default`、连接引导页 Trino 卡；`ShellDriverFxmlTest` 的代理/跳板表单数量随新增连接表单同步更新（当前 96/74）。
- **测试环境**：`easyshell-trino`（`trinodb/trino:435`，`18081:8080`，`memory/default`）；`docker/trino/init.sql` 幂等重建 `object_test`、`complex_types`；Trino 专项 8 类 57 测试 + 共享守卫 9 类 90 测试 = 147 全通过；`tools/dbclient-param-audit.py` 已登记 Trino。
