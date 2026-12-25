# 通用 JDBC 兼容模式收尾清单

> 状态：已收尾（2026-12-20）。P0/P1/P3 全部完成，P2 已按兼容模式定位处理与取舍；用户确认保留运行 SQL 文件、接入 LLM 工具、补齐通用导入/导出，并明确转储/传输不做，见 P2-5 / P2-7 / P2-8 / P2-9 与「明确不支持」
> 创建日期：2026-12-20
> 基线分支：`Jdbc`（`39d565c6b fix(jdbc): 修复 YEAR 与 JSON 列记录展示及保存`）
> 处理方式：按 P0 → P1 → P2 → P3 顺序逐项处理，完成后勾选并补充改动文件与验证结果。
> 关联文档：`jdbc-driver-extension-backlog.md`（驱动体系待办）、`jdbc-record-page-unify.md`（统一记录页）、`jdbc-generic-protocol.md`（通用 JDBC 说明）。

## 处理规则

- **P0 收尾阻断**：可见入口点击报错/空操作、连接与驱动解析缺陷、测试编译阻塞，收尾前必须处理。
- **P1 正确性/一致性**：去重键、执行计划、驱动展示、深分页等真实缺陷，收尾前处理。
- **P2 能力缺口**：按「通用 JDBC 兼容模式」定位逐项判断，低成本的补齐，其余明确列入「明确不支持」。
- **P3 文档与回归**：过时注释、支持清单、变更说明与实库回归扩展。
- 不删除旧代码：旧入口/旧方法整段注释并注明取代说明。

---

## P0 收尾阻断

### [x] P0-1 记录页「导入/导出」按钮对通用 JDBC 点击必报错

- **现状**：`ShellDBRecordTabController.init` 只判断 `target != null` 就显示 `importExportBox`；通用 JDBC 表页/视图页均可见。但 `ShellDataAdapters.of(ShellJdbcClient)` 返回 `null`，`AbstractShellDBDataController.adapterOf` 直接抛 `IllegalStateException("unsupported data provider: ...")`。
- **方案**：`ShellRecordTarget` 增加能力位 `importExport()`（默认 `true`）；`ShellRecordTargets.TargetBuilder` 对 `DBDialect.JDBC` 返回 `false`；记录页据此隐藏整个导入/导出按钮组。
- **验收**：JDBC 表/视图记录页不再显示导入/导出；其他方言保持原样。
- **改动文件**：`../src/main/java/cn/oyzh/easyshell/db/record/ShellRecordTarget.java`、`ShellRecordTargets.java`、`src/main/java/cn/oyzh/easyshell/tabs/db/record/ShellDBRecordTabController.java`
- **验证**：`JdbcTargetCapabilityTest.recordTargetHidesImportExport` 通过；`mvn -o test-compile` 通过。

### [x] P0-2 查询结果页「导出记录」按钮对通用 JDBC 是静默空操作

- **现状**：`shellDBQuerySelectTab.fxml` 的 `ExportSVGGlyph` 始终显示；`ShellQueryTargets` 的 JDBC 分支没有配置 `.export(...)`，`TargetBuilder.exportData` 在 `exportOp == null` 时什么都不做。
- **方案**：`ShellQueryTarget` 增加能力位 `exportable()`（默认 `true`），`ShellQueryTargets.TargetBuilder` 对 `DBDialect.JDBC` 返回 `false`；结果页 FXML 导出图标加 `fx:id="export"`，控制器按能力位隐藏。
- **验收**：JDBC 查询结果页不再显示导出图标；其他方言保持原样。
- **改动文件**：`../src/main/java/cn/oyzh/easyshell/db/query/ShellQueryTarget.java`、`ShellQueryTargets.java`、`src/main/java/cn/oyzh/easyshell/tabs/db/query/ShellDBQuerySelectTabController.java`、`src/main/resources/tabs/db/query/shellDBQuerySelectTab.fxml`
- **验证**：`JdbcTargetCapabilityTest.queryTargetHidesExport` 通过；`JdbcQueryScopeTest` 2 项通过。

### [x] P0-3 「运行 SQL 文件」入口固定提示不支持

- **现状**：`shellJdbcTab.fxml` 工具栏按钮与 `ShellJdbcRootTreeItem` 根节点菜单都调用 `ShellJdbcViewFactory.runSqlFile`，方法固定 `MessageBox.warn(operationNotSupport)`；打开后还会因缺少数据适配器失败。
- **方案**：JDBC 标签页工具栏与根节点右键菜单移除该入口（旧 XML/调用整段注释保留并说明原因）；`ShellJdbcTabController.runSqlFile` 注释保留；`ShellJdbcViewFactory.runSqlFile` 保留方法并注明当前无 UI 入口；写入「明确不支持」清单。
- **验收**：JDBC 页面与根节点菜单均不再出现「运行 SQL 文件」。
- **改动文件**：`../src/main/resources/tabs/jdbc/shellJdbcTab.fxml`、`src/main/java/cn/oyzh/easyshell/trees/jdbc/root/ShellJdbcRootTreeItem.java`、`src/main/java/cn/oyzh/easyshell/tabs/jdbc/ShellJdbcTabController.java`、`src/main/java/cn/oyzh/easyshell/util/jdbc/ShellJdbcViewFactory.java`
- **验证**：`mvn -o test-compile` 通过。
- **后续调整（2026-12-20）**：用户确认运行 SQL 文件与数据库类型关系不大，保留该业务；已恢复入口并补齐适配器与执行处理器，见 P2-7。

### [x] P0-4 自动选驱动可能选到未安装/非默认驱动线

- **现状**：`ShellJdbcHelper.connConfig` 对未显式指定驱动的连接走 `inferDriverId(url)`，只取 `matchDrivers(url)` 第一条（按 `drivers.json` 顺序）。重叠示例：MySQL URL 会先命中 `mysql-6-or-later`（其次 `mysql-5.x`、`tidb-jdbc`）；H2 先命中 `h2-2-to-2.4` 而非默认 `h2-2.5-or-later`；PG URL 还会命中 `questdb-jdbc`。
- **方案**：`inferDriverId` 委托 `ShellJdbcHelper.selectDriverId`：已安装活跃版本（其中默认驱动优先）> 清单声明 `default` > 清单顺序第一条。
- **验收**：只装 MySQL 5 驱动时 MySQL URL 选到 `mysql-5.x`；装了默认驱动时优先默认线；单元测试覆盖。
- **改动文件**：`../src/main/java/cn/oyzh/easyshell/jdbc/ShellJdbcHelper.java`；新增 `src/test/java/cn/oyzh/easyshell/jdbc/JdbcDriverSelectionTest.java`
- **验证**：`JdbcDriverSelectionTest` 5 项通过。

### [x] P0-5 连接校验绕过了 openGauss/Kingbase 防挂起保护

- **现状**：`ShellJdbcConnManager.isValid` 对 `jdbc:opengauss:` / `jdbc:kingbase8:` 只做 `isClosed()`，避免 `PgStatement.killTimerTask` 互锁；但 `ShellJdbcClient.isConnected()` 与 `start()` 仍直接调 `connection.isValid(...)`。
- **方案**：两处统一改为走 `connManager.isValid(connection)`。
- **验收**：openGauss/Kingbase 连接启动与状态轮询不再调用驱动的 `isValid`；其他方言行为不变。
- **改动文件**：`../src/main/java/cn/oyzh/easyshell/jdbc/ShellJdbcClient.java`
- **验证**：`mvn -o test-compile` 通过；`JdbcQueryScopeTest` 等定向回归通过。

### [x] P0-6 测试源码编译阻塞

- **现状**：`ShellJdbcDriverCoreTest` 引用 `JdbcDriverClassLoaderPool`、`ManagedDriverClassLoader`，但本地仓库 `fx-db-1.3.8.jar` 是旧包（源码有、jar 无），导致每次跑测试都要临时改名绕过。
- **方案**：在 `fx-base` 执行 `mvn -o -pl fx-db -am -DskipTests install` 重新安装；确认 `fx-db-1.3.8.jar` 已包含上述类后，在 easyshell 执行 `mvn -o test-compile`。
- **验收**：不临时改名测试文件即可通过 `test-compile`。
- **改动文件**：无代码改动；重新安装本地 `io.github.oyzh1994:fx-db:1.3.8`（`fx-base` 源码另有 P3-1 注释更新，未提交）
- **验证**：`unzip -l fx-db-1.3.8.jar` 可见 `JdbcDriverClassLoaderPool` 与 `ManagedDriverClassLoader`；easyshell `mvn -o test-compile` 通过。

---

## P1 正确性 / 一致性

### [x] P1-1 记录页去重键只含模式名，跨库同名模式可能复用错记录页

- **现状**：`ShellDBTabIdentity.sameRecordSource` 比对的 `target.scope()` 是展示作用域（JDBC 分层驱动只有模式名）；`db1.public` 与 `db2.public` 的同名表可能被当成同一页。`ShellJdbcTabPane.getRecordTab` 也仅比对对象名 + `scopeName()`。
- **方案**：`sameRecordSource` 对 `DBDialect.JDBC` 额外比对来源树节点的库名（`dbName()`）；`ShellJdbcTabPane.getRecordTab` 改为委托 `ShellDBTabIdentity.sameRecordSource`。
- **验收**：同一连接下两个库的同名模式同名表可分别打开独立记录页。
- **改动文件**：`../src/main/java/cn/oyzh/easyshell/tabs/db/ShellDBTabIdentity.java`、`src/main/java/cn/oyzh/easyshell/tabs/jdbc/ShellJdbcTabPane.java`
- **验证**：`mvn -o test-compile` 通过。

### [x] P1-2 `explainSql` 统一加 `EXPLAIN ` 前缀对部分方言不通用

- **现状**：`ShellJdbcClient.explainSql` 统一执行 `EXPLAIN <sql>`，对 SQL Server、Oracle、DB2 等语法不兼容。
- **方案**：新增 `explainSqlPrefix(dbName, schema)`：SQLite 用 `EXPLAIN QUERY PLAN `；SQL Server / Oracle / DB2 返回 null，此时直接以 `I18nHelper.operationNotSupport()` 作为错误消息返回，不再发送错误 SQL；其余方言继续使用 `EXPLAIN `。
- **验收**：至少 MySQL / PostgreSQL / H2 / SQLite 可用；不支持的方言有明确提示。
- **改动文件**：`../src/main/java/cn/oyzh/easyshell/jdbc/ShellJdbcClient.java`
- **验证**：`mvn -o test-compile` 通过（SQL Server/Oracle/DB2 的明确失败提示未做实库断言，代码路径为纯前缀判定）。

### [x] P1-3 连接首页驱动一栏不显示自动解析到的驱动

- **现状**：`ShellJdbcHomeTabController` 只读显式 `jdbc.driver.id`，未显式选择时为空。
- **方案**：`ShellJdbcHelper.resolvedDriver(connect)` 复用 `connConfig` 的解析结果，并补齐活跃版本（优先用户默认版本，其次已装最高版本）；首页驱动一栏改为展示该文本，不写回连接配置。
- **验收**：自动解析的连接首页能看到实际驱动线与版本。
- **改动文件**：`../src/main/java/cn/oyzh/easyshell/jdbc/ShellJdbcHelper.java`、`src/main/java/cn/oyzh/easyshell/tabs/jdbc/home/ShellJdbcHomeTabController.java`
- **验证**：`mvn -o test-compile` 通过；驱动选择逻辑由 `JdbcDriverSelectionTest` 覆盖。

### [x] P1-4 `selectRecords` 深分页先遍历再跳过

- **现状**：`ShellJdbcClient.selectRecords` 用 ResultSet 从头遍历跳过 `start` 行，大表深分页性能差。
- **方案**：分页且 `limit > 0` 时设置 `statement.setMaxRows(start + limit)`（防 int 溢出），让驱动提前停止返回多余行。
- **验收**：翻到较深页时分页结果不变，驱动读取行数受控。
- **改动文件**：`../src/main/java/cn/oyzh/easyshell/jdbc/ShellJdbcClient.java`
- **验证**：`mvn -o test-compile` 通过；分页逻辑保持 `start/limit` 语义不变，现有记录页用例可按原样运行。

---

## P2 能力缺口（按兼容模式定位逐项取舍）

### [x] P2-1 序列支持缺失 — 明确不支持

- **现状**：未覆写 `selectSequences`，root/database/schema 节点均无序列分组，补全与 DDL 均无序列；仅 `nextval` 默认值主键的新增回读可用。
- **处理**：标准 JDBC 没有序列元数据 API，各驱动差异大；按「通用 JDBC 兼容模式」定位不补齐，列入「明确不支持」清单。

### [x] P2-2 终端补全仍是弱化版 — 已补齐函数/过程

- **现状**：终端补全只有关键字 + 库/模式 + 表 + 视图，没有函数/过程（查询补全已包含）。
- **方案**：`ShellDBTerminalCompleteHandler.jdbcObjects` 增加 `selectFunctionsSimple` / `selectProceduresSimple` 候选，分类为 `FUNCTION` / `PROCEDURE`，与查询补全对齐。
- **改动文件**：`../src/main/java/cn/oyzh/easyshell/db/terminal/ShellDBTerminalCompleteHandler.java`
- **验证**：`mvn -o test-compile` 通过；`JdbcTerminalCompletionLiveTest` 断言不依赖候选总数，PostgreSQL 实库可用时可直接回归。

### [x] P2-3 类型分组只挂在 schema 节点 — 已挂到库/根节点

- **现状**：root/database 节点没有类型分组，对有库无模式层级的驱动看不到类型。
- **方案**：`ShellJdbcDatabaseTreeItem.createGroupNodes` 与 `ShellJdbcRootTreeItem.createGroupNodes` 增加 `ShellDBTypesTreeItem`（复用 `ShellJdbcScopeItemTreeItem` 已实现的只读类型能力）。
- **改动文件**：`../src/main/java/cn/oyzh/easyshell/trees/jdbc/database/ShellJdbcDatabaseTreeItem.java`、`src/main/java/cn/oyzh/easyshell/trees/jdbc/root/ShellJdbcRootTreeItem.java`
- **验证**：`mvn -o test-compile` 通过。

### [x] P2-4 事件与检查约束未支持 — 明确不支持

- **现状**：`isSupportFeature(DBFeature)` 恒 `false`，`selectChecks` 未实现，树里也没有事件/检查约束分组。
- **处理**：明确列为「不支持」；不展示对应分组与入口。

### [x] P2-5 LLM 工具接入通用 JDBC — 已接入

- **现状**：`llm/tool` 只有 9 个方言工具，通用 JDBC 没有基于 `AbstractJdbcLLMTools` 的实现。
- **方案**：
  - 新增 `ShellJdbcLLMTools extends AbstractJdbcLLMTools<ShellJdbcClient>`，工具前缀 `jdbc_`：`jdbc_get_database_info`（实际数据库类型/产品版本/驱动/库模式层级/当前作用域/作用域格式）、`jdbc_get_server_version`、`jdbc_execute_sql`、`jdbc_execute_sql_raw`、`jdbc_list_scopes`、`jdbc_list_tables`、`jdbc_list_views`、`jdbc_show_create_table`、`jdbc_show_create_view`、`jdbc_list_indexes`、`jdbc_explain_sql`。
  - 作用域可选：支持 schema 层级时按 `database.schema` 解析，仅库的驱动按库名解析，无层级驱动按当前连接执行；`systemMessage` 追加连接名、驱动线以及连接已建立时的实际数据库类型与版本，并提示先调用 `jdbc_get_database_info`。
  - 新增 `../src/main/resources/llm/jdbc_tool.txt` 提示词；`ShellJdbcTab implements LLMTabCapability` 注册工具工厂。
  - 修复 `LLMDBToolsUtil.formatResult` 未处理 `ShellJdbcQueryResult` 导致 `execute_sql` 查询只返回 `OK` 的问题；`ShellJdbcClient` 增加 `executeSqlRaw(database, schema, sql)` 及按作用域解析的 `executeSqlRaw(name, sql)` 覆写。
- **验收**：LLM 工具可获取实际数据库类型；MySQL 按库作用域、PostgreSQL 按 `库.模式` 作用域执行 SQL、读取元数据与 DDL。
- **改动文件**：`../src/main/java/cn/oyzh/easyshell/jdbc/ShellJdbcLLMTools.java`、`ShellJdbcClient.java`、`ShellJdbcHelper.java`、`src/main/java/cn/oyzh/easyshell/llm/LLMDBToolsUtil.java`、`src/main/java/cn/oyzh/easyshell/tabs/jdbc/ShellJdbcTab.java`、`src/main/resources/llm/jdbc_tool.txt`；新增测试 `JdbcLLMToolsTest.java`、`JdbcLLMToolsLiveTest.java`
- **验证**：`JdbcLLMToolsTest` 3 项通过；`JdbcLLMToolsLiveTest`（MySQL 13306 / PostgreSQL 15432）2 项通过。

### [x] P2-8 数据导出与查询结果导出 — 已补齐通用实现

- **现状**：`JdbcDataAdapter.createExportHandler/applyExportHandler` 抛不支持，`objects/exportObjects/columns/createObjectComboBox` 返回空；表/视图节点无导出菜单，查询结果页导出按钮隐藏（P0-1/P0-2 临时隐藏）。
- **方案**：
  - 新增 `ShellJdbcDataExportHandler`：按作用域（库或「库.模式」）分页读取表/视图记录，支持 SQL/JSON/XML/CSV/HTML/Excel/TXT 全部导出格式；查询结果导出直接写结果记录不再回表。`ShellJdbcDataFormatter` 基于字段能力输出值：日期按字段类型与配置格式、JSON 文本、二进制 `X'..'`/`0x..`、布尔 `TRUE/FALSE`、标识符引用走驱动 `identifierQuote()`；SQL 导出使用 `INSERT INTO <qualified> (cols) VALUES (...);`。
  - `JdbcDataAdapter` 接入 `createExportHandler/applyExportHandler/wrapExportTable/objects(TABLE|VIEW)/exportObjects/columns/createObjectComboBox`；`ShellJdbcClient` 新增 `qualifiedTableName` 复用 `tableQualified` 规则。
  - 恢复入口：`ShellQueryTarget.exportable=true` 并为 JDBC 查询目标配置 `.export(...)`；`ShellRecordTarget.importExport=true`；表/视图节点增加导出菜单，表/视图分组恢复导出/导入菜单；`ShellJdbcSchemaTreeItem.dataScope()` 返回「库.模式」（无库层级返回模式），`ShellJdbcRootTreeItem.dataScope()` 按驱动层级能力返回，确保分层驱动导出/导入定位正确。
- **验收**：MySQL 库作用域与 PostgreSQL 库.模式作用域可导出 CSV/SQL（SQL 可回放），查询结果导出仅包含选中列；JdbcTargetCapabilityTest 断言入口可见。
- **改动文件**：`../src/main/java/cn/oyzh/easyshell/data/jdbc/handler/ShellJdbcDataExportHandler.java`、`src/main/java/cn/oyzh/easyshell/data/jdbc/file/ShellJdbcDataFormatter.java`、`src/main/java/cn/oyzh/easyshell/db/data/adapter/JdbcDataAdapter.java`、`src/main/java/cn/oyzh/easyshell/jdbc/ShellJdbcClient.java`、`src/main/java/cn/oyzh/easyshell/util/jdbc/ShellJdbcViewFactory.java`、`src/main/java/cn/oyzh/easyshell/db/query/ShellQueryTargets.java`、`src/main/java/cn/oyzh/easyshell/db/record/ShellRecordTargets.java`、`src/main/java/cn/oyzh/easyshell/trees/jdbc/{table,view,schema,root}/…`；测试 `JdbcDataWorkflowLiveTest`、`JdbcTargetCapabilityTest`
- **验证**：`JdbcDataWorkflowLiveTest` 2 项、`JdbcTargetCapabilityTest` 2 项通过。

### [x] P2-9 数据导入 — 已补齐通用实现

- **现状**：`JdbcDataAdapter.createImportHandler/applyImportHandler/createImportFile` 抛不支持，记录页导入按钮隐藏。
- **方案**：
  - `ShellJdbcClient` 新增参数化单行插入 `insertRow(database, schema, tableName, columns, values)`：跳过生成列与未给值的自增/序列列，复用 `valuePlaceholder` 与 `ShellJdbcValueUtil.bind` 按字段能力绑定，值映射键忽略大小写。
  - 新增 `ShellJdbcDataImportHandler`：JSON/XML/CSV/TXT/Excel 读取器解析文件，按 `readLimit` 分批读取；复制模式先 `DELETE FROM <qualified>` 清空目标表；逐行 `insertRow`，遇错继续时经 `handleFailure` 统计并继续后续行；字段元数据按表缓存；禁用并行批量插入。
  - `JdbcDataAdapter` 接入导入处理器与参数回填；记录页导入按钮与表分组导入菜单恢复。
- **验收**：MySQL 库作用域、PostgreSQL 库.模式作用域 CSV/JSON 追加与复制导入成功；重复主键遇错继续时后续正常行写入。
- **改动文件**：`../src/main/java/cn/oyzh/easyshell/data/jdbc/handler/ShellJdbcDataImportHandler.java`、`src/main/java/cn/oyzh/easyshell/jdbc/ShellJdbcClient.java`、`src/main/java/cn/oyzh/easyshell/db/data/adapter/JdbcDataAdapter.java`；测试 `JdbcDataWorkflowLiveTest`
- **验证**：`JdbcDataWorkflowLiveTest` 2 项通过。

### [ ] P2-6 实库回归覆盖不均 — 可选后续项，不阻塞分支收尾

- **现状**：YEAR / JSON / 类型化绑定 / 例程 DDL 集中在 PG、MySQL、Kingbase、openGauss、HSQLDB；ClickHouse、Trino、TDengine、DuckDB、OceanBase、TiDB、QuestDB、Derby 只覆盖基础连接/建表/插查。
- **进展**：已在 `jdbc-generic-protocol.md` 标注当前覆盖范围；本次补充 `JdbcDriverSelectionTest`、`JdbcTargetCapabilityTest` 纯单元用例。专项实库用例（记录保存、查询结果编辑）待相应容器/驱动环境可用时再补；该项为可选扩展项，不影响分支收尾。

### [x] P2-7 保留「运行 SQL 文件」业务（用户确认保留）

- **现状**：P0-3 因缺少通用数据适配器停用了运行 SQL 文件入口并固定提示不支持；但运行 SQL 文件本质与数据库类型关系不大，用户确认保留。
- **方案**：
  - 新增 `JdbcDataAdapter`（`ShellDataAdapters` 注册 `DBDialect.JDBC`）与 `ShellDataCapabilitiesRegistry` 的 JDBC 能力项，仅提供作用域列表/默认作用域与运行文件处理器；导入/导出/转储/传输入口仍隐藏，误调时明确抛 `UnsupportedOperationException`。
  - 新增 `ShellJdbcDataRunSqlFileHandler`：读取 UTF-8 文件，按通用 JDBC 作用域逐条执行，单条失败按「遇到错误继续」开关处理并汇总消息与进度。
  - 恢复 `ShellJdbcViewFactory.runSqlFile` 实现（新增带作用域重载）、JDBC 标签页工具栏、根节点菜单，并在数据库节点、模式节点补充运行 SQL 文件菜单。
- **验收**：JDBC 页面工具栏、根节点、数据库/模式节点均可打开运行 SQL 文件页；MySQL 库作用域、PostgreSQL `库.模式` 作用域可执行 DDL/DML 文件；遇错继续生效。
- **改动文件**：`../src/main/java/cn/oyzh/easyshell/db/data/adapter/JdbcDataAdapter.java`、`ShellDataAdapters.java`、`src/main/java/cn/oyzh/easyshell/db/data/ShellDataCapabilitiesRegistry.java`、`src/main/java/cn/oyzh/easyshell/data/jdbc/handler/ShellJdbcDataRunSqlFileHandler.java`、`src/main/java/cn/oyzh/easyshell/util/jdbc/ShellJdbcViewFactory.java`、`src/main/java/cn/oyzh/easyshell/tabs/jdbc/ShellJdbcTabController.java`、`src/main/resources/tabs/jdbc/shellJdbcTab.fxml`、`src/main/java/cn/oyzh/easyshell/trees/jdbc/root/ShellJdbcRootTreeItem.java`、`src/main/java/cn/oyzh/easyshell/trees/jdbc/database/ShellJdbcDatabaseTreeItem.java`、`src/main/java/cn/oyzh/easyshell/trees/jdbc/schema/ShellJdbcSchemaTreeItem.java`；新增测试 `JdbcRunSqlFileLiveTest.java`
- **验证**：`JdbcRunSqlFileLiveTest` 4 项通过（适配器注册与解析、MySQL 遇错继续、PostgreSQL 带模式 DDL/DML）。

---

## P3 文档与回归整理

### [x] P3-1 过时注释更新

- `ShellJdbcTabPane` 类注释改为「主页、查询、表/视图记录与终端；对象设计编辑页不提供，索引/触发器/例程/类型只读信息展示」。
- `fx-base` 的 `DBDialect.JDBC` 注释同步改为「支持 SQL 执行、记录增删改与只读信息展示，不含对象编辑设计」。
- **改动文件**：`../src/main/java/cn/oyzh/easyshell/tabs/jdbc/ShellJdbcTabPane.java`、`fx-base/fx-db/src/main/java/cn/oyzh/fx/db/DBDialect.java`

### [x] P3-2 补充通用 JDBC 说明与变更记录

- 新增 `jdbc-generic-protocol.md`：支持能力、明确不支持清单、驱动清单与自动解析规则、关键代码位置、测试入口与当前实库覆盖范围。
- `changes/v1.2.8.md` 新特性新增通用 JDBC 兼容模式条目。

---

## 明确不支持（通用 JDBC 兼容模式）

以下能力按当前定位不提供，入口与文档均已按此处理：

- **数据工作流**：转储、传输（经用户确认不做：标准 JDBC 没有通用的对象/数据转储与跨连接传输语义，强行实现会退化为方言假设；运行 SQL 文件见 P2-7，数据导入/导出与查询结果导出见 P2-8/P2-9）。
- **事件、检查约束、序列**。
- 对象编辑：建库/建模式、表/视图/索引/触发器/例程/类型的增删改、重命名、克隆；视图记录页按驱动只读能力开放或只读。

---

## 处理记录

- 2026-12-20：创建清单，按 P0 → P1 → P2 → P3 完成处理。P0 6 项、P1 4 项、P3 2 项全部完成，P2 中终端补全函数/过程、类型分组挂库/根节点已补齐，其余按兼容模式定位列为不支持或保留待办（P2-6 实库覆盖扩展）。
- 验证：`mvn -o test-compile` 通过；定向单测（JdbcDriverSelectionTest、JdbcTargetCapabilityTest、JdbcQueryScopeTest、JdbcValueUtilTest、JdbcColumnTypeTest、JdbcRecordPropertyChangeTest、JdbcRoutineDdlUtilTest、JdbcCompatManifestTest）共 35 项通过。
- 2026-12-20（后续）：按用户确认恢复「运行 SQL 文件」入口与业务（P2-7），接入通用 JDBC 的 LLM 工具（P2-5），并补充对应测试与文档；详见 P2-5 / P2-7。
- 2026-12-20（继续完善）：补齐通用 JDBC 数据导出（含查询结果导出）与数据导入（P2-8/P2-9），恢复记录页、表/视图节点、表/视图分组与查询结果页对应入口，并修正分层驱动数据作用域；`JdbcDataWorkflowLiveTest`（MySQL/PostgreSQL 实库 2 项）与 `JdbcTargetCapabilityTest`（2 项）通过。
- 2026-12-20（收尾）：用户确认转储/传输不做；清理能力位与页面控制器的过时注释（`ShellQueryTarget` / `ShellRecordTarget` / `ShellQueryTargets` / `ShellRecordTargets` / 查询与记录页控制器）；`JdbcDataWorkflowLiveTest` 补充视图导出（`exportViewObjects` + 视图分页导出）与作用域列表断言，并重新通过。
- 收尾定向回归：`Jdbc*Test` 运行时排除 `qa.protocol`（`JdbcProtocolDeepTest`/`JdbcProtocolMatrixTest` 为驱动/服务器协议层既有 QA，非本次改动，其失败均为容器未启动或 MySQL 字符集环境问题）；`cn.oyzh.easyshell.jdbc` 包全部测试类 + `llm.tool.JdbcLLMTools*` 共 92 项通过。其中 `JdbcCompatLiveTest.kingbase` 初次失败为 Kingbase 容器 `demo.object_test` 遗留一行历史数据（id=130，6→7 行），清理该行及对应 `trigger_target` 审计行后 12/12 通过。
