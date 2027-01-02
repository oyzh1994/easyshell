# Trino 专用协议接入：调研、设计与验证说明

## 1. 目标与边界

- **目标**：把 Trino 作为与 Oracle / MySQL / PostgreSQL / Hive 等平级的一等数据库协议接入 EasyShell，使用 `ShellPrototype.TRINO`、`DBDialect.TRINO`、`SqlDatabase.TRINO`、`ShellTrinoClient` 自有客户端、连接配置/管理器、对象模型、DDL 生成器、树节点、标签页、连接页、查询补全、终端、数据工作流与 LLM 工具；**不写入通用 JDBC 兼容协议（`TAG_COMPAT`）**，不复用通用 JDBC 的模板、渲染与执行路径。
- **驱动**：`io.trino:trino-jdbc:484`（`io.trino.jdbc.TrinoDriver`），在 `resources/driver/drivers.json` 中独立声明 `trino-jdbc`（`type=TRINO`、`tags=[standard]`、`urlPatterns=[jdbc:trino://{host}:{port}/{database}]`、默认端口 `8080`、`license=Apache-2.0`、`dependencyMode=declared`），不进入通用 JDBC 兼容模板 `templates`。
- **作用域**：Trino 使用三层结构 `catalog.schema.object`，连接 URL 路径为 `catalog/schema`；客户端把 `{database}` 解释为 `catalog`、`schema` 作为二级模式，对应 `DBDialect.TRINO.supportDatabase=true`、`supportSchema=true`、`connectByDatabase=false`，`scopeName()` 统一输出 `catalog/schema`。
- **非目标/边界**：Trino 是查询引擎，能力取决于 connector。默认 `memory` connector 的表为 append-only，不支持行级 `UPDATE/DELETE/TRUNCATE`、列结构变更、`PRIMARY KEY`、索引/触发器/函数/过程/序列/事件/类型、`CREATE/DROP CATALOG`、`DEFAULT` 列值；EasyShell 对这些能力在树分组、页面、客户端方法与 QA 矩阵中显式隐藏、返回空或抛出明确异常，不静默伪造成功。Docker 环境额外提供 `postgresql` catalog（PostgreSQL 16 容器 `easyshell-trino-pg`）用于验证 `ALTER TABLE ... ADD COLUMN` 等结构变更；EasyShell 的行级更新/删除仍按 append-only 现状保持只读拒绝。
- **图标**：`TrinoSVGGlyph`（fx-base/fx-plus）+ 纯 `<path>` 的 `/fx-svg/database/trino.svg`；连接引导页卡片、类型下拉、树根节点与连接列表统一使用。

## 2. Trino 435 特性调研（真库实测）

| 能力 | 结论与实测 | 接入策略 |
| --- | --- | --- |
| 连接方式 | HTTP/JDBC 默认端口 8080；URL `jdbc:trino://host:port/catalog/schema`；`memory/default` 为容器默认作用域 | `ShellTrinoConnConfig`/`ShellTrinoConnManager` 拼装 URL，`ShellTrinoHelper` 负责标识符/字面量；连接页默认 `8080`、数据库 `memory/default` |
| 元数据 | `SHOW CATALOGS`、`SHOW SCHEMAS FROM "catalog"`、`SHOW TABLES FROM "catalog"."schema"`、`information_schema.tables`（`BASE TABLE`/`VIEW`）、`DESCRIBE "catalog"."schema"."name"`、`SHOW CREATE TABLE`、`SHOW CREATE VIEW`、`SHOW COLUMNS` 信息 | `ShellTrinoClient` 直接查询 `information_schema.tables` 获取表/视图与注释；`DESCRIBE` 解析 `Column/Type/Extra/Comment`；`selectTable`/`selectView` 单对象非 full 也加载详情 |
| SQL 方言 | 双引号标识符、单引号字符串（内部单引号双写，反斜杠不是转义符）、无 `#` 行注释；分页**必须** `OFFSET m LIMIT n`（`LIMIT n OFFSET m` 语法报错）；三段限定名 `"catalog"."schema"."table"` | `base-common` 新增 `SqlDatabase.TRINO`、`TrinoSqlDialect`、`SqlLexicalProfile.TRINO` 并注册到 `SqlDialects`（`trino`/`TRINO`/`presto`）；fx-db 新增 `DBDialect.TRINO`，同步 `JdbcDriverUtil`/`DBBaseSqlParser`/`DBColumnUtil`/`DBUtil`/`DBDataUtil` |
| 表 DDL | `CREATE TABLE "catalog"."schema"."table" (...)`；列类型如 `TINYINT/SMALLINT/INTEGER/BIGINT/REAL/DOUBLE/DECIMAL(p,s)/BOOLEAN/VARCHAR(n)/CHAR(n)/VARBINARY/DATE/TIMESTAMP(p)/ARRAY(...)/MAP(...)/ROW(...)`；表注释 `COMMENT ON TABLE ... IS '...'`；**不支持列 DEFAULT** | `TrinoDdlUtil` + `TrinoTableCreateSqlGenerator`/`TrinoTableAlertSqlGenerator`；基础类型由 `ShellTrinoColumnUtil.toDdlType` 输出大写规范形式（`DECIMAL(12, 2)`、`VARCHAR(64)`、`TIMESTAMP(3)`），复杂类型保留 `fullType` |
| 表 ALTER / 改名 / 克隆 | `ALTER TABLE ... RENAME TO "catalog"."schema"."new"` 可用；`ADD COLUMN` 在 `postgresql` catalog 成功并保留已有数据，在 `memory` connector 显式报错 `This connector does not support adding columns`；`DROP/RENAME/ALTER COLUMN` 随 connector 变化；`COMMENT ON TABLE` 可用；`SHOW CREATE TABLE` 表头为不带引号的两段名 | `alterTableStatements` 生成增/删/改列与注释语句（旧列快照保留 `isDeleted()` 列才能生成 `DROP COLUMN`），执行链路统一走 `ShellTrinoClient.alertTable`；改名/克隆/清空/截断/删除均走客户端并记录能力边界 |
| Schema 生命周期 | `CREATE SCHEMA "catalog"."schema"`、`DROP SCHEMA ... CASCADE` 可用；`ALTER SCHEMA "catalog"."old" RENAME TO "new"`（新名**不带 catalog**）在 memory connector 返回 `This connector does not support renaming schemas` | `alterSchema` 按正确语法发 SQL，真实响应返回 false/抛明确 connector 能力错误；`supportSchemaRename()=false` |
| 视图 | `CREATE VIEW "catalog"."schema"."v" SECURITY DEFINER AS ...`、`CREATE OR REPLACE VIEW`、`ALTER VIEW ... RENAME TO "new"`（新名不带 catalog，带三段会语法错误）、`DROP VIEW [IF EXISTS]`、`SHOW CREATE VIEW` | `ShellTrinoViewCreate/AlertSqlGenerator`、`TrinoView`/`TrinoViewUpdateMapping`；`ShellTrinoViewUtil` 按单引号字符串/双引号标识符词法解析简单单表投影视图（`SELECT *`、显式列/别名、可选 WHERE/ORDER BY），聚合/连接/表达式/子查询视图保持只读 |
| 记录 | append-only：已有记录只读，支持追加 `INSERT` 与批量导入；memory connector 不支持 `UPDATE/DELETE/TRUNCATE`；`INSERT ... VALUES` 支持 `ARRAY[...]`、`MAP(ARRAY[...], ARRAY[...])`、`ROW(...)`、`DECIMAL`、`TIMESTAMP` 字面量 | `ShellTrinoClient.selectRecords` 强制已有记录只读、分页用 `OFFSET` 在前 `LIMIT` 在后；`insertRecord`/`insertBatch` 支持多类型/复杂类型；`updateRecord`/`deleteRecord` 抛 `ShellException`；`TrinoRecord`/`TrinoRecordProperty` 只读属性 |
| 查询结果 | 多语句逐条返回；`EXPLAIN` 返回文本计划；`SELECT version()` / 函数/条件/聚合按 Trino 方言解析；查询结果归属为执行 `catalog/schema` | `ShellTrinoExecuteResult`/`ShellTrinoQueryResult`、`ShellTrinoQueryUtil`、`ShellTrinoQueryTokenAnalyzer`；`SELECT *` 单表/简单视图结果可追加（简单视图映射到基表），部分列/连接/聚合/复杂视图只读；`updateQueryRecord/delete` 明确拒绝 |
| 终端与补全 | 支持 `SELECT`、`SHOW CATALOGS/SCHEMAS/TABLES`、`USE catalog.schema` 等标准命令 | `ShellTrinoTerminalPane` + `ShellTrinoTerminalManager`；补全索引按 `catalog.schema` 作用域包含表/视图/模式名；`ShellDBTerminalCompleteHandler` 增加 `trino` 分支 |
| LLM | 工具名 `trino_*`，catalog/schema 作用域与 connector 能力限制写入提示词 | `ShellTrinoLLMTools` + `resources/llm/trino_tool.txt`；`internal_capabilities.txt`、`internal_protocols.txt`、`internal_tool.txt` 同步能力清单 |

## 3. 分层设计

1. **方言层（base / fx-base 本地模块，均未提交、已 `mvn -o -q -DskipTests install` 安装）**
   - `base-common`：`SqlDatabase.TRINO`、`SqlLexicalProfile.TRINO`（双引号标识符、非反斜杠转义、无 `#` 注释）、`TrinoSqlDialect`、`SqlDialects` 注册 `trino`/`TRINO`/`presto`。
   - `fx-db`：`DBDialect.TRINO`（支持 catalog/schema、非单库连接）；`JdbcDriverUtil.guessUrlPatterns("TRINO")` 含 `jdbc:trino://`，`inferType("...trino-jdbc...")`/驱动类 `io.trino.jdbc.TrinoDriver` 推断 `TRINO`；`DBUtil.wrap` 使用双引号；`DBUtil.isSqlDialect` 纳入 `TRINO`（记录过滤值加引号）；`DBBaseSqlParser`/`DBColumnUtil`/`DBDataUtil` 分支。
   - `fx-plus`：`TrinoSVGGlyph`、`fx-svg/database/trino.svg`。
2. **协议客户端层（`cn.oyzh.easyshell.trino`）**
   - `ShellTrinoConnConfig` / `ShellTrinoConnManager` / `ShellTrinoHelper`：连接配置、URL `jdbc:trino://host:port/catalog/schema`、驱动解析、双引号标识符、单引号字面量转义、catalog/schema 名称与 `scopeName` 解析。
   - `ShellTrinoClient`（实现 `ShellBaseClient & DBClient`，共约 1850 行）主要方法：`connection(database, schema)`、`start/close`、`databaseName/schemaName/scopeOf/currentDatabase/currentSchema/defaultSchema`、`selectDatabases/databaseNames/database/existDatabase/createDatabase/alterDatabase/dropDatabase`、`selectSchemas/existSchema/createSchema/alterSchema/dropSchema`、`selectTable/selectTables/selectColumns/showCreateTable/createTable/alertTable/renameTable/cloneTable/clearTable/truncateTable/dropTable/dropTableIfExists/existTable`、`selectView/selectViews/viewColumns/showCreateView/createView/alertView/renameView/cloneView/dropView/dropViewIfExists/existView/viewUpdateMapping`、`selectRecords/selectRecord/selectRecordCount/insertRecord/insertBatch/insertQueryRecord/updateRecord/deleteRecord`、`executeSingleSql/executeSql/executeSqlSimple/executeSqlList/explainSql/executeSqlRaw`、`getGeneratedKeys/selectClientCharacter/selectProduct/selectVersion/isSupportFeature/connectName`；不支持对象族（index/check/foreign key/trigger/sequence/function/procedure/type/event）返回空集合。
   - 对象模型：`TrinoDatabase/Schema/Table/Column/View/Record/RecordFilter/RecordProperty/RecordPrimaryKey/ViewUpdateMapping/Index`；工具：`ShellTrinoViewUtil`（简单视图解析）、`ShellTrinoColumnUtil`（类型注册与 DDL 规范类型）、`ShellTrinoDataUtil`（字面量/复杂类型/时区剥离）、`ShellTrinoConditionUtil`、`ShellTrinoNodeUtil`、`ShellTrinoRecordUtil`、`ShellTrinoViewFactory`。
   - 生成器：`TrinoDdlUtil`（建表/改表/改名/克隆/清空/截断/删除/视图提取/三段 `qualifyShowCreateTable`/字段快照）、`TrinoTableCreateSqlGenerator`、`TrinoTableAlertSqlGenerator`、`TrinoViewCreateSqlGenerator`、`TrinoViewAlertSqlGenerator`。
   - 查询/补全：`cn.oyzh.easyshell.query.trino.*`（`ShellTrinoExecuteResult`、`ShellTrinoQueryResult`、`ShellTrinoQueryUtil`、`ShellTrinoQueryTokenAnalyzer`、编辑器、补全提示列表/弹窗）；`ShellTrinoQueryResult.isUpdatable()` 仅对完整字段单表/简单视图可追加。
   - 终端：`cn.oyzh.easyshell.terminal.trino.*`（`ShellTrinoTerminalPane`、`ShellTrinoTerminalManager`）。
   - LLM：`ShellTrinoLLMTools`、`resources/llm/trino_tool.txt`。
3. **协议 UI 层**
   - 连接页：`ShellAddTrinoConnectController`、`ShellUpdateTrinoConnectController` + `fxml/connect/trino/shellAddTrinoConnect.fxml`、`shellUpdateTrinoConnect.fxml`（默认端口 `8080`、数据库 `memory/default`、用户 `trino`、空密码、连接超时 5 秒，包含共享代理/跳板/OS 类型/驱动面板；FXML 使用共享 `ShellProxyProviderPane`/`ShellJumpProviderPane`）。
   - 引导页：`shellAddConnectGuid.fxml` 增加 Trino 卡片（`userData="trino"`、`TrinoSVGGlyph`，当前 63 张卡片）；`ShellAddConnectGuidController` 调用 `ShellViewFactory.addTrinoConnect`。
   - 主标签页：`tabs/trino/`（`ShellTrinoTab`/`ShellTrinoTabPane`/`ShellTrinoTabController`、`home/ShellTrinoHomeTab*`、`table/ShellTrinoTableOptionsController` 占位面板、`table/ShellTrinoTableColumnExtraController` 列默认值/自增隐藏及对应 FXML）。
   - 树：`trees/trino/`（`ShellTrinoTreeView`、`ShellTrinoRootTreeItem`、`ShellTrinoDatabaseTreeItem`（catalog）、`ShellTrinoSchemaTreeItem`（schema，分组 Tables/Views/Queries/Terminal）、`ShellTrinoTableTreeItem`、`ShellTrinoViewTreeItem`、`ShellTrinoTerminalTreeItem`）；schema 树节点实现 `newTableNode/newViewNode/newTable/newView`。
4. **数据工作流**
   - `TrinoDataAdapter` + `cn.oyzh.easyshell.data.trino.handler.*`（`ShellTrinoDataExportHandler`、`ImportHandler`、`DumpHandler`、`RunSqlFileHandler`、`TransportHandler`）+ `ShellTrinoDataFormatter`、`ShellTrinoDataSqlUtil`；
   - `ShellDataCapabilitiesRegistry` 增加 `TRINO` 条目：对象 `TABLE,VIEW`，导出/导入格式含 SQL/CSV/JSON，dump/run 扩展名 `sql`；`ShellDataAdapters`、`ShellRecordTargets`、`ShellQueryTargets`、`ShellTableTarget`、`ShellViewTarget`、`ShellTerminalTargets`、`ShellDdlHelper`、`ShellLLMTools` 等集中分派接入；
   - 转储：单对象 dump 先判断表，不存在则按视图输出 `DROP VIEW IF EXISTS` + 建视图 SQL；表 dump 输出 `DROP TABLE IF EXISTS` + 带三段限定名的 `SHOW CREATE TABLE` 改写结果 + 批量 `INSERT`，可重复恢复；视图 dump 可恢复到另一 schema；
   - 传输：跨 schema 复制表/视图，视图定义按目标 schema 改写，验证复杂类型 ARRAY/MAP 随表传输后索引与字段值正确；同连接传输拒绝；导出/导入支持 CSV（空字段 typed null/引号）与 JSON、查询结果/表 SQL 导出。
5. **集中分派接线**
   - `ShellPrototype.TRINO`、`ShellConnect.isTrinoType`、`ShellOsTypeComboBox`、`ShellConnectTextField`、`ShellConnectStore`、`ShellClientUtil`、`ShellTabPane`、`ShellViewFactory`、`ShellDBTreeItem`、`ShellDBTerminalCompleteHandler`、`ShellQueryTargets`、`ShellTableTarget`、`ShellViewTarget`、`ShellTerminalTargets`、`ShellRecordTargets`、`ShellDataAdapters`、`ShellDataCapabilitiesRegistry`、`ShellDdlHelper`、`ShellLLMTools`、`LLMDBToolsUtil`、`EasyShellApp`；`about.fxml` 增加 `Trino Client` 依赖与仓库链接；`fx/connect/ShellConnectTextField`、`fx/driver/ShellDriverInfoTableColumn` 等驱动/连接展示适配。
   - 8 种语言 i18n 增加 `shell.trino.*` 键；`llm/trino_tool.txt`、`internal_capabilities.txt`、`internal_protocols.txt`、`internal_tool.txt` 同步 Trino 能力与限定名说明。
   - 源码资源合计：`src/main/java` 中路径含 `trino` 的 Java 文件 63 个，另有 Trino 专用 FXML（连接新增/更新、主标签/首页/表选项/列扩展/查询提示/终端等）与 SVG。

## 4. 真库实测修正记录

- **fx-base `DBUtil.isSqlDialect` 缺少 `DBDialect.TRINO`**：记录过滤条件值不加单引号，生成 `WHERE name = beta` 被 Trino 当列名报错；补入 `TRINO` 后过滤测试通过，已安装 fx-db 到本地 Maven。
- **分页语法**：Trino 435 不接受 `LIMIT n OFFSET m`，实测必须 `OFFSET m LIMIT n`；`ShellTrinoClient.selectRecords` 改为先生成 OFFSET 再 LIMIT。
- **Schema 改名语法**：`ALTER SCHEMA "catalog"."old" RENAME TO "new"`，新名不得带 catalog；旧实现新名带 catalog 导致语法错误而不是 connector 能力错误，修正后 memory connector 返回 `This connector does not support renaming schemas`。
- **查询结果 catalog/schema 归属**：`DBExecuteResult.parseResult` 的 `fillColumnSource` 会把 JDBC schema 同时写入 `column.dbName`，使 `result.dbName()` 当作 catalog 时取错作用域、`isUpdatable` 恒 false；`ShellTrinoClient.executeSql` 对结果列强制写回执行 catalog/schema，`resolveQueryWriteTarget` 优先使用执行 catalog/schema。修复后 `SELECT * FROM t_sql` 与 `SELECT * FROM "memory"."schema"."view"` 查询结果可追加，简单视图映射回基表成功，已有记录只读，更新/删除抛 `ShellException`。
- **非 ASCII schema 名**：Trino JDBC 将 schema 放入 `X-Trino-Schema` HTTP 请求头，含中文（如 `qa 空格`）会被 HTTP 客户端拒绝；`ShellTrinoClient.connection` 对非 ASCII/不可打印 schema 传 null（SQL 已显式使用 `"catalog"."schema"` 限定名），中文/空格/引号对象标识符测试通过。
- **时间字面量剥离时区**：`ShellTrinoDataUtil.stripTimeZone` 曾把日期中的 `-` 误判为时区分隔符，将 `2026-01-02 03:04:05` 截成 `2026-01` 报非法 TIMESTAMP；已按日期前缀/时间位置区分，同时保留带负时区时间戳（`...-08:00`）的剥离逻辑。
- **复杂类型数组读取**：JDBC 返回 `Object[]` 时 `valueStandardization` 未处理导致数组字面量退化为单元素；新增 `Object[] -> Arrays.asList` 规整。`TrinoQaMatrixTest` 覆盖 `ARRAY(VARCHAR)`、`MAP(VARCHAR, INTEGER)`、`ROW(k VARCHAR, n INTEGER)`、`DECIMAL(14,4)`、`TIMESTAMP(3)` 往返与元数据；跨 schema transport 验证 `cardinality(tags)=2`、`props['k']=7`。
- **复杂类型字面量与空值**：`ShellTrinoDataUtil` 生成 `ARRAY[...]`、`MAP(ARRAY[...], ARRAY[...])`、`ROW(...)` 字面量，CSV 空字段转为 typed `NULL` 并保留单引号/双引号语义；`insertRecord` 省略未提供的复杂列（验证为 NULL），已有记录只读。
- **查询结果/表 SQL 导出三段限定名**：`ShellTrinoDataFormatter.tableReference(columns)` 按 `columns.dbName()/schema()` 生成 `"catalog"."schema"."table"`；`insertSql` 改用 `tableReference`；export handler 将查询导出表名设为 `query_result`，测试断言 `INSERT INTO "memory"."trino_dw_src"."query_result"`。
- **Dump 视图/表限定名**：`ShellTrinoDataDumpHandler` 单对象 dump 先判断表存在，否则判断视图并 `dumpView`；`dumpView` 用视图定义 + `TrinoViewCreateSqlGenerator.createView` 重建并输出 `DROP VIEW IF EXISTS`；`dumpTable` 通过新增 `TrinoDdlUtil.qualifyShowCreateTable(ddl, catalog, schema, table)` 将 `SHOW CREATE TABLE` 的 `CREATE TABLE memory.schema.table` 表头改写为带双引号的三段限定名，dump→runSqlFile 重复恢复 3 行校验通过。
- **表模型/DDL 修正**：`TrinoTableCreateSqlGenerator`/`TrinoTableAlertSqlGenerator` 优先取 `param.getDbName()` 再回退 `table.dbName`（修复 param 限定 catalog 丢失）；`TrinoDdlUtil.alterTableStatements` 旧列快照必须包含 `isDeleted()` 列才生成 `DROP COLUMN`（原先 `effectiveColumns` 过滤掉导致删列遗漏）；`ShellTrinoColumnUtil.toDdlType` 对基础类型输出大写规范形式，复杂类型保留 `fullType`。
- **Schema 树节点**：`ShellTrinoSchemaTreeItem` 原先缺少 `newTableNode/newViewNode/newTable/newView`，Tables/Views 分组创建 null 节点（NPE，GUI 树无表）；已按 PostgreSQL schema 模式补齐，真实树表/视图加载与后续记录/查询/终端测试通过。
- **表注释更新测试**：表注释测试需先 `commentEdit.setComment(loaded.getComment())` 建立 original 快照再设新值，否则 `DBBaseObject.putData` 首次赋值即记为原始值导致无变更；修正后 `COMMENT ON TABLE` 成功并回读“新表注释”。
- **共享守卫表单数量**：新增 Trino 新增/更新连接 FXML 后，`ShellDriverFxmlTest` 的代理/跳板共享面板表单计数从 94/72 更新为 96/74；旧分支 `target/classes/fxml/connect/resp` 残留资源会导致 `ShellDriverFxmlTest#connectFormsLoadSharedPanes` 误报 `resp` 控制器 ClassNotFound，执行 `mvn clean` 后清除（源码已无 `resp` 表单）。

## 5. Docker 环境与连接

- **容器**：`easyshell-trino`（`docker/trino/docker-compose.yml`，镜像 `trinodb/trino:435`，端口 `18081:8080`，单节点 coordinator+worker，沿用镜像内置 `memory/tpch/tpcds/jmx`，并挂载 `docker/trino/catalog/postgresql.properties` 提供 `postgresql` catalog；健康检查 `/v1/info` 约 20~40 秒就绪）。配套 PostgreSQL 容器 `easyshell-trino-pg`（`postgres:16`，端口 `15439:5432`，库 `trino_demo`，用户 `trino`、密码 `trino@2026`，卷 `easyshell-trino-pg-data`）。
- **连接**：`127.0.0.1:18081`，用户 `trino`（Trino 默认不校验，可留空），空密码。`memory` catalog 的作用域数据库填 `memory/default`（URL `jdbc:trino://127.0.0.1:18081/memory/default`）；验证加字段用 `postgresql` catalog，作用域数据库填 `postgresql/public`（URL `jdbc:trino://127.0.0.1:18081/postgresql/public`）。
- **驱动**：`io.trino:trino-jdbc:484`（`io.trino.jdbc.TrinoDriver`），本地开发目录 `~/.easyshell_dev/drivers/trino-jdbc-remote-484/trino-jdbc-484.jar` 与 `meta.json`（`id=trino-jdbc`、`type=TRINO`、`driverClass=io.trino.jdbc.TrinoDriver`、`jarFile=trino-jdbc-484.jar`）。容器服务端 435 与 JDBC 驱动 484 独立版本兼容。
- **初始化**：`docker/trino/init.sql` 幂等重建 `memory.default.object_test`（5 列 6 行）、`memory.default.complex_types`（2 列 1 行）、简单投影视图 `memory.default.v_object_test`（6 行）及表 `"postgresql"."public"."pg_object_test"`（3 列 3 行：id/name/amount）；`TrinoInitScriptIntegrationTest` 通过查询页执行链路连续执行两次并校验元数据、样例行与 PG 夹具行数；其余集成测试在独立 schema 创建对象并清理，不污染 default。
- **加字段验证**：EasyShell 连 `postgresql/public` → 展开 `postgresql` catalog / `public` schema / `pg_object_test` → 打开表设计 → 字段页新增列（如 `extra_note`，类型 `VARCHAR`）→ 预览应为 `ALTER TABLE "postgresql"."public"."pg_object_test" ADD COLUMN "extra_note" varchar` → 保存后重新打开设计页或刷新表应看到新列；原 3 行数据保留，`extra_note` 为 NULL。`memory` catalog 的 `object_test` 同样操作仍报 `This connector does not support adding columns`（正常能力限制）。

## 6. 自动化测试与验证

Trino 专项 9 个测试类共 **53 个测试全部通过（0 failure / 0 error / 0 skip）**；共享守卫 9 个测试类共 **90 个测试全部通过**；合计 **143 个测试 0 失败 0 错误 0 跳过**（`mvn -o -q clean test -Dtest=...`，2027-01-02）。

| 测试类 | 执行数 | 内容与结果 |
| --- | --- | --- |
| `TrinoClientIntegrationTest` | 9 | 每方法重建独立 schema；连接/catalog 元数据、schema 生命周期与 connector 限制、表设计回读/克隆/不支持 ALTER、append-only 记录与显式拒绝、视图 replace/rename/记录追加、SQL 执行/EXPLAIN/结果分类、终端作用域简写执行、不支持对象与 feature flags、select 参数收窄（name-only/table-only/schema/组合/不匹配）；9/9 PASS |
| `TrinoDataWorkflowIntegrationTest` | 6 | 适配器注册与能力元数据、查询结果导出与 CSV/JSON 导入读回、含空字段/引号 CSV 导入、dump→runSqlFile 恢复对象与数据、dump 视图恢复到另一 schema、跨 schema 表/视图传输（复杂 ARRAY/MAP 验证）；6/6 PASS |
| `TrinoQaMatrixTest` | 6 | 作用域与方言解析（`trino`/`TRINO`/`presto`、双引号/单引号/无 `#` 注释）、复杂类型 array/map/row/decimal/timestamp 往返与元数据、支持/不支持 SQL 矩阵、中文/空格/单引号/双引号标识符与特殊表名、简单/表达式/JOIN 视图追加与只读边界、双连接并发隔离；6/6 PASS |
| `TrinoGuiIntegrationTest` | 5 | 图标/Glyph/SVG 纯 path、连接页默认 8080 与 `memory/default`/更新页、引导页 Trino 卡（递归查找 `TrinoSVGGlyph`）、10 个专用/共享 FXML 控制器加载、表选项占位与列扩展默认值/自增隐藏、真实树（root→catalog→schema→Tables/Views/Queries/Terminal 4 分组）、表记录只读+追加、视图映射追加、查询目标方言/`memory/trino_gui` 作用域/导出操作绑定/`SELECT *` 追加与更新删除拒绝、终端目标 `ShellTrinoTerminalPane` 绑定 client/作用域、补全索引范围含表和视图；5/5 PASS |
| `TrinoInitScriptIntegrationTest` | 1 | 通过 `DBSqlParser + executeSql` 两次执行 `docker/trino/init.sql`（幂等）、表 6 行/复杂表 1 行/视图 6 行/PG 夹具表 3 行、`object_test` 5 列元数据与首行查询、`v_object_test` 元数据/更新映射与 `SHOW CREATE VIEW`；1/1 PASS |
| `TrinoAlterTableIntegrationTest` | 1 | `postgresql` catalog 真库加字段：`selectTable` 回读 3 列 → `alertTable` 生成并执行 `ADD COLUMN` → 回读 4 列含 `extra_note`、原 2 行保留、追加带新列记录查询成功；同时断言 `updateRecord`/`deleteRecord` 仍抛 `ShellException`（更新、删除保持 append-only 现状）；1/1 PASS |
| `TrinoIntegrationArchitectureTest` | 6 | base 方言/词法、`DBDialect`/URL 推断/引号包裹、原型/连接判定、`TrinoSVGGlyph` 与 SVG 纯 path、`drivers.json` 为 standard 非 compat、about/guid/FXML 接线、专用协议不引用 `ShellJdbcClient`/`jdbcCompat`/反引号、schema 树 4 分组不含索引、数据层无 Hive 分区残留、63 类专用源码与资源存在；6/6 PASS |
| `TrinoDdlUtilTest` | 10 | 建表三段引用与双引号、无列拒绝、创建生成器写入 SqlBuilder、改表生成改名/增删改列/类型/注释、无变更空语句、alert 生成器拼接、视图创建/replace、视图生成器、`SHOW CREATE` 规范化与视图 SQL 提取、基础/复杂列类型；10/10 PASS |
| `ShellTrinoViewUtilTest` | 9 | 通配投影、显式列、别名+过滤、表别名通配、CREATE VIEW 头、引号关键字列、拒绝复杂视图、单引号转义字符串解析、拒绝表达式投影；9/9 PASS |
| 共享守卫 `I18nResourceIntegrityTest` | 12 | 8 语言资源完整性（含 Trino 新增键）；12/12 PASS |
| `ShellDriverFxmlTest` | 7 | 所有连接表单加载共享代理/跳板面板并加载控制器；代理/跳板计数 96/74；7/7 PASS |
| `ShellProtocolDriverTest` | 19 | 协议驱动清单与类型校验；19/19 PASS |
| `DesignTabCompletionArchitectureTest` | 1 | 设计页补全架构守卫；1/1 PASS |
| `ShellTreeArchitectureTest` | 36 | 树节点/工厂架构守卫；36/36 PASS |
| `ShellDBPopupArchitectureTest` | 4 | 数据库弹窗架构守卫；4/4 PASS |
| `ShellAddConnectGuidFxmlTest` | 6 | 引导页 63 张卡片/32 张数据库卡含 Trino；6/6 PASS |
| `QueryIndexScopeTest` | 7 | 查询补全范围计数（30 项）与 Trino 作用域；7/7 PASS |
| `JdbcCompatManifestTest` | 4 | 通用 JDBC 兼容清单不含 Trino，`trino-jdbc` 为 standard；4/4 PASS |

- **参数收窄与契约审计**：`tools/dbclient-param-audit.py` 已登记 `("trino", "ShellTrinoClient")`；`selectTables`/`selectViews` 对 `DBTableSelectParam`/`DBViewSelectParam` 按 catalog、schema、对象名收窄，`selectColumns` 透传 `tableName`，`ShellTrinoClient#selectParamsHonorNarrowing` 覆盖 name-only、schema/table、组合与不匹配输入；`--silent-entries` 中 Trino 剩余 43 项均为 DBClient 默认空实现且 Trino 不支持的对象族/能力（index/check/foreign key/trigger/sequence/function/procedure/type/event、charset/collation/owner/password、clone/rename/restart/alert 等），`viewColumns` 委托 `selectColumns` 被脚本标为 `getTableName` 缺失属误报，已在 reference 记录。
- **验证命令**：见 `docs/regression-runbook.md` 的「Trino 专用协议回归」；复跑前确认 `easyshell-trino` 为 `healthy` 且已导入 `docker/trino/init.sql`，否则测试会因端点不可达失败（不静默 skip 真库断言；环境 Assume 仅用于连接前探测）。

## 7. 已知能力边界（显式失败/只读，非静默成功）

- **connector 能力边界**：`memory` connector 为 append-only，已有记录只读，`UPDATE`/`DELETE`/`TRUNCATE`、列 `ADD/DROP/RENAME/ALTER`、`PRIMARY KEY`、`DEFAULT` 列值均明确报错并被测试断言数据保留；`postgresql` connector 已实测支持 `ALTER TABLE ADD COLUMN` 与 SQL 级 UPDATE/DELETE，但 EasyShell `ShellTrinoClient.updateRecord/deleteRecord` 按当前产品行为仍统一拒绝，记录层保持只读追加；其他 connector（Hive/Iceberg 等）能力随 connector 变化。
- **对象族限制**：索引/检查约束/外键/触发器/函数存储过程/序列/事件/类型/枚举/自增主键等不支持，客户端选择方法返回空集合，schema 树仅展示 Tables/Views/Queries/Terminal 四分组，DDL 与设计页面隐藏不适用入口。
- **Schema 改名**：SQL 已按 Trino 语法生成，但 memory connector 返回 `This connector does not support renaming schemas`；`supportSchemaRename()` 为 false。
- **查询与视图追加范围**：沿用现有框架 `DBBaseSqlParser.isFullColumn` 约定，仅识别 `SELECT *`（不把 `SELECT id, name` 视作完整字段投影）；`SELECT *` 的单表与简单单表投影视图可追加，部分列/连接/聚合/表达式/子查询/复杂视图只读；视图追加映射到基表，已有记录只读，更新/删除抛 `ShellException`。
- **表 DDL 复杂度限制**：Trino 建表仅支持列定义与注释，不支持 `DEFAULT`、自增、主键/索引/外键；表选项面板为空占位，列扩展面板仅展示默认值占位（隐藏自增），不生成非法语法。
- **SQL 导出表名语义**：查询结果导出 SQL 的 `INSERT INTO` 表名遵循 export handler 设定的导出表名（`query_result`）并带执行 catalog/schema 三段限定，不指向原始查询来源表。
- **版本/环境**：服务端镜像 `trinodb/trino:435`，JDBC 驱动 `484`；旧分支残留 `target/classes/fxml/connect/resp` 需 `mvn clean` 清理，不属于 Trino 代码问题。
