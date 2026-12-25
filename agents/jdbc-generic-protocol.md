# 通用 JDBC 兼容模式说明

> 日期：2026-12-20
> 适用范围：连接类型 `ShellPrototype.JDBC`（`DBDialect.JDBC`）
> 待办与收尾记录：`jdbc-generic-protocol-closeout.md`

## 1. 定位

通用 JDBC 兼容模式不针对某一种具体数据库产品，只依赖标准 JDBC API（`DatabaseMetaData`、`Statement`、`ResultSet`）驱动任意兼容驱动。所有 SQL 与元数据不做方言级加工；库（catalog）与模式（schema）层级按驱动实际元数据能力自动探测并降级展示。

完整方言（MySQL、PostgreSQL、Oracle 等）仍走各自专属协议；通用 JDBC 是一条兜底与兼容通道，能力范围小于专属协议。

## 2. 支持能力

| 能力 | 说明 |
|---|---|
| 连接与驱动 | 按驱动清单加载驱动；自动解析驱动线（见 §4） |
| 库/模式浏览 | 按 `getCatalogs()` / `getSchemas()` 能力自动选择层级；无层级时退化为单作用域 |
| 表/视图 | 列表、只读信息、DDL 查看 |
| 记录编辑 | 表记录页增删改查、过滤、分页、字段信息；视图在驱动可更新时开放编辑 |
| 查询 | SQL 编辑器、执行、多结果、补全索引（库/模式/表/视图/函数/过程）；补全按连接与作用域隔离，支持模式前缀 |
| 执行计划 | MySQL/MariaDB/TiDB/PostgreSQL/Kingbase/openGauss/H2/DuckDB/ClickHouse/Trino/HSQLDB/Derby/DM 等使用 `EXPLAIN`；SQLite 使用 `EXPLAIN QUERY PLAN`；SQL Server、Oracle、DB2 提示不支持 |
| 终端 | 交互执行、`USE`/`SHOW` 等作用域切换、补全（关键字 + 库/模式 + 表 + 视图 + 函数 + 过程） |
| 运行 SQL 文件 | 复用统一运行文件页（`JdbcDataAdapter` + `ShellJdbcDataRunSqlFileHandler`）：按库或「库.模式」作用域执行 UTF-8 SQL 文件，支持遇错继续、进度与消息汇总；入口位于标签页工具栏、根节点及数据库/模式节点 |
| 数据导出 | 复用统一导出页（`JdbcDataAdapter` + `ShellJdbcDataExportHandler` + `ShellJdbcDataFormatter`）：按库或「库.模式」分页读取表/视图记录，导出 SQL、JSON、XML、CSV、HTML、Excel、TXT；SQL 使用驱动引号与标准字面量，无需方言脚本。入口位于表/视图节点右键与表/视图分组右键 |
| 查询结果导出 | 结果页导出按钮可用：直接使用查询结果记录写入导出文件，不再回表查询；入口位于查询结果页工具栏 |
| 数据导入 | 复用统一导入页（`JdbcDataAdapter` + `ShellJdbcDataImportHandler`）：JSON、XML、CSV、TXT、Excel 经通用读取器解析，逐行以 `ShellJdbcClient.insertRow` 参数化绑定写入（字段能力自动规整日期/JSON/二进制/布尔/数值）；支持追加/复制模式（复制先 `DELETE` 清空目标表）与遇错继续；入口位于记录页导入按钮与表分组右键 |
| LLM 工具 | `ShellJdbcLLMTools`（`jdbc_*`）：`jdbc_get_database_info` 报告实际数据库类型/版本/驱动/作用域格式；`jdbc_execute_sql`/`_raw`、作用域/表/视图/索引、表/视图 DDL、`jdbc_explain_sql`；系统提示附带连接名、驱动线与已连接时的实际数据库类型 |
| 索引/触发器/例程/类型 | 只读查询与 DDL 展示；无模式层级驱动在库/根节点也提供类型分组 |
| 记录列类型 | 类型化参数绑定、生成列只读识别、YEAR/JSON/金额等通用值规整 |
| 错误展示 | 单条语句失败逐个检查结果，不只依赖整体成功标记 |

## 3. 明确不支持（通用兼容模式）

以下能力不提供，界面入口应隐藏或在文档中明示：

- **数据工作流**：转储、传输（经确认不做：标准 JDBC 没有通用的对象/数据导出与跨连接传输语义，强行实现会退化为方言假设；运行 SQL 文件、数据导入/导出与查询结果导出已支持）。
- **对象编辑**：建库/建模式、表/视图/索引/触发器/例程/类型的增删改、重命名、克隆（`supportObjectEdit=false`，树菜单已屏蔽）。
- **事件、检查约束、序列**：未接入树分组、补全与 DDL 展示。

> 以上为当前定位下的有意收缩；如后续需要开放，应在对应适配器（`ShellDataAdapters` / 对象 DDL 生成 / 树分组）补齐后，再移除对应入口隐藏逻辑。运行 SQL 文件与数据导入/导出已通过 JDBC 适配器支持；转储/传输已确定不做，界面不提供入口，`JdbcDataAdapter` 误调时抛 `UnsupportedOperationException`。

## 4. 驱动清单与自动解析

- 驱动清单：`../src/main/resources/driver/drivers.json`；类型过滤见 `ShellJdbcDriverContext.SUPPORTED_TYPES`。
- 显式指定驱动：连接 `extras` 中保存 `jdbc.driver.id` / `jdbc.driver.version` / `jdbc.driver.source`（`ShellDBProviderConfig`）。
- 自动选择（`ShellJdbcHelper.connConfig` → `selectDriverId`），同一 URL 命中多条驱动线时按优先级：
  1. 已安装活跃版本的驱动线（其中默认驱动优先）；
  2. 清单声明的 `default` 驱动线；
  3. 清单顺序第一条。
- 重叠示例：`jdbc:mysql://` 命中 `mysql-6-or-later` / `mysql-5.x` / `tidb-jdbc`；`jdbc:h2:` 命中 `h2-2-to-2.4` / `h2-2.5-or-later`；`jdbc:postgresql://` 命中 `postgresql-42` / `questdb-jdbc`。
- 连接首页展示实际解析到的驱动线与活跃版本（`ShellJdbcHelper.resolvedDriver`）。
- 驱动按 `driverId + version + source` 隔离 ClassLoader；运行目录默认 `~/.easyshell_dev/drivers/`。

## 5. 关键代码位置

- 客户端与连接：`../src/main/java/cn/oyzh/easyshell/jdbc/ShellJdbcClient.java`、`ShellJdbcConnManager.java`、`ShellJdbcHelper.java`
- 对象树：`../src/main/java/cn/oyzh/easyshell/trees/jdbc`
- 页面：`../src/main/java/cn/oyzh/easyshell/tabs/jdbc`、`src/main/resources/tabs/jdbc/`
- 查询与补全：`../src/main/java/cn/oyzh/easyshell/query/jdbc`、`src/main/java/cn/oyzh/easyshell/util/jdbc/ShellJdbcQueryUtil.java`
- 记录与查询目标适配：`../src/main/java/cn/oyzh/easyshell/db/record/ShellRecordTargets.java`、`src/main/java/cn/oyzh/easyshell/db/query/ShellQueryTargets.java`
- 运行 SQL 文件：`../src/main/java/cn/oyzh/easyshell/db/data/adapter/JdbcDataAdapter.java`、`src/main/java/cn/oyzh/easyshell/data/jdbc/handler/ShellJdbcDataRunSqlFileHandler.java`、`src/main/java/cn/oyzh/easyshell/util/jdbc/ShellJdbcViewFactory.java`
- 数据导入/导出：`../src/main/java/cn/oyzh/easyshell/db/data/adapter/JdbcDataAdapter.java`、`src/main/java/cn/oyzh/easyshell/data/jdbc/handler/ShellJdbcDataExportHandler.java`、`ShellJdbcDataImportHandler.java`、`src/main/java/cn/oyzh/easyshell/data/jdbc/file/ShellJdbcDataFormatter.java`、`src/main/java/cn/oyzh/easyshell/jdbc/ShellJdbcClient.java`（`qualifiedTableName`/`insertRow`）
- LLM 工具：`../src/main/java/cn/oyzh/easyshell/jdbc/ShellJdbcLLMTools.java`、`src/main/resources/llm/jdbc_tool.txt`、`src/main/java/cn/oyzh/easyshell/tabs/jdbc/ShellJdbcTab.java`
- 终端补全：`../src/main/java/cn/oyzh/easyshell/db/terminal/ShellDBTerminalCompleteHandler.java`（`jdbcObjects`）

## 6. 测试入口与覆盖

- 纯单元测试（无需数据库）：
  - `JdbcDriverSelectionTest`（驱动线选择优先级）
  - `JdbcTargetCapabilityTest`（记录页导入/导出与查询结果导出入口可见）
  - `JdbcQueryScopeTest`（结果页变更监听键）
  - `JdbcValueUtilTest`、`JdbcColumnTypeTest`、`JdbcRecordPropertyChangeTest`、`JdbcRoutineDdlUtilTest`、`JdbcCompatManifestTest`
  - `JdbcLLMToolsTest`（工具清单、系统提示与未绑定客户端返回）、`JdbcRunSqlFileLiveTest` 中的适配器注册用例
- 实库集成测试（端口不可达时自动跳过）：
  - `JdbcCompatLiveTest`：ClickHouse / TiDB / QuestDB / DuckDB / HSQLDB / Kingbase / openGauss / OceanBase / Trino / TDengine / Derby
  - `JdbcQueryIndexLiveTest`、`JdbcQueryRecordSourceLiveTest`、`JdbcRecordDefaultLiveTest`、`JdbcRecordTypedBindingLiveTest`
  - `JdbcRoutineDdlLiveTest`、`JdbcYearRecordLiveTest`、`JdbcJsonRecordLiveTest`、`JdbcTerminalCompletionLiveTest`
  - `JdbcLLMToolsLiveTest`（MySQL 库作用域 / PostgreSQL 库.模式作用域下的工具调用）、`JdbcRunSqlFileLiveTest`（MySQL 遇错继续 / PostgreSQL 带模式 DDL/DML）
  - `JdbcDataWorkflowLiveTest`（MySQL 库作用域：CSV/SQL/视图/查询结果导出、作用域列表、CSV/JSON 追加与复制导入、遇错继续；PostgreSQL 库.模式作用域：CSV/SQL 导出与 CSV/JSON 导入）
- 运行方式：离线定向执行，禁止全量 `mvn test`：
  `mvn -o -Dtest=JdbcDriverSelectionTest,JdbcTargetCapabilityTest,JdbcQueryScopeTest,JdbcValueUtilTest,JdbcColumnTypeTest,JdbcRecordPropertyChangeTest,JdbcRoutineDdlUtilTest,JdbcCompatManifestTest,JdbcLLMToolsTest,JdbcLLMToolsLiveTest,JdbcRunSqlFileLiveTest,JdbcDataWorkflowLiveTest test`
  > 注意：不要用通配的 `-Dtest=Jdbc*Test`，它还会命中 `qa.protocol` 的驱动协议层 QA 测试（依赖全部数据库容器与字符集环境，不在通用 JDBC 兼容模式范围内）。

### 当前实库覆盖范围

- 记录页保存、YEAR/JSON、类型化绑定、例程 DDL、终端补全：PostgreSQL、MySQL、Kingbase、openGauss、HSQLDB。
- 数据导出/导入（含视图导出、查询结果导出）：MySQL（库作用域）、PostgreSQL（库.模式作用域）。
- ClickHouse、Trino、TDengine、DuckDB、OceanBase、TiDB、QuestDB、Derby：已覆盖基础连接、建表、查询读写；记录页保存与查询结果编辑的专项实库用例仍待补充（见收尾清单 P2-6）。
