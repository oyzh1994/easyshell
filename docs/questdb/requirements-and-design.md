# QuestDB 专有协议接入：调研、设计与验证说明

## 1. 目标与边界

- 目标：把 QuestDB 作为与 Oracle / DuckDB / SQLite 同级的一等数据库协议接入 EasyShell，使用
  `ShellPrototype.QUESTDB` / `DBDialect.QUESTDB` 自有客户端、连接管理器、对象模型、DDL 生成器、
  树节点、标签页、连接页、查询补全、终端、数据工作流与 LLM 工具，**不写入通用 JDBC 兼容协议**，
  不复用通用 JDBC 的渲染与执行路径。
- 驱动：复用 PostgreSQL 线协议驱动 `org.postgresql:postgresql:42.7.15`（`org.postgresql.Driver`），
  在 `driver/drivers.json` 中独立声明 `questdb-jdbc`（`type=QUESTDB`、`tags=[standard]`、
  `aliases=[questdb, qdb]`、默认端口 `8812`、URL 模板 `jdbc:postgresql://{host}:{port}/{database}`），
  不放入通用 JDBC 兼容模板；JDBC URL 追加 `preferQueryMode=simple`。
- 非目标：QuestDB 不支持主键、唯一/检查/外键约束、触发器、函数、过程、序列、表/列注释、
  生成列、自增列、列默认值、行级 DELETE，因此不提供对应树分组/设计页/记录页操作，能力在
  代码与矩阵中显式标记为不支持。
- 图标：`QuestDBSVGGlyph`（fx-base）+ 纯 `<path>` 的 `/fx-svg/database/QuestDB.svg`，
  连接引导页卡片、类型下拉、树根节点与连接列表统一使用。

## 2. QuestDB 特性调研（基于 QuestDB 10.4.0 实测）

| 能力 | 结论 | 接入策略 |
| --- | --- | --- |
| 连接方式 | PostgreSQL 线协议，HTTP 端口 9000（客户端 SQL）、PG 端口 8812（默认，`pg.port` 可改） | `ShellQuestdbConnConfig`/`ShellQuestdbConnManager` 统一拼装 URL，单库单连接；`scopeName()` 返回 URL 中的库名 |
| 目录/模式 | 单库（无 catalog/schema 层级） | `supportCatalogs=false`、`supportSchemas=false`，树采用 FLAT 根节点直接挂「表/视图/查询/终端」分组（QuestDB 不支持命名索引对象，不展示索引分组；SYMBOL 列的内联 BITMAP 索引在表设计字段扩展中维护） |
| 元数据 | `tables()`、`views()`、`table_columns()` 提供 designation/partitionBy/ttl/wal/dedup、列类型/精度、索引、designated/upsertKey | 全部直接查询系统表函数，不依赖 JDBC `DatabaseMetaData` 缺失字段；视图列走 `table_columns()` 回退 |
| SQL 方言 | 双引号标识符（大小写敏感，未加引号折叠为大写）、无反斜杠转义、`LIMIT a, b` 为半开区间 | base-common 新增 `SqlDatabase.QUESTDB` + `QuestdbSqlDialect` + `SqlLexicalProfile.QUESTDB`；fx-db `DBDialect.QUESTDB(true, false, SINGLE, DATABASE, false)`，`DBUtil.wrap` 使用双引号 |
| 表 DDL | `CREATE TABLE ... TIMESTAMP(ts) [PARTITION BY ...] [TTL n UNIT] [WAL [DEDUP UPSERT KEYS(...)]] [BYPASS WAL]` | `QuestdbDdlUtil` 生成；未指定时间戳列时不附加任何时序子句 |
| 表 ALTER | 支持 `ADD/DROP/RENAME COLUMN`、`ALTER COLUMN ... TYPE`、`ALTER COLUMN ... ADD/DROP INDEX`、`SET TYPE WAL/BYPASS WAL`、`RENAME TABLE` | 可在线变更走 ALTER；指定时间戳列、分区方式、DEDUP 变更明确拒绝（`does not support ...`）；WAL 切换为延迟转换（见 §6） |
| 列类型 | `BYTE/SHORT/INT/LONG/FLOAT/DOUBLE/STRING(VARCHAR)/CHAR/SYMBOL/BOOLEAN/TIMESTAMP/DATE/UUID/LONG256/BINARY/IPV4/DECIMAL(p,s)` | `ShellQuestdbColumnUtil` 注册全部类型的输入/展示能力；仅 `SYMBOL` 支持 BITMAP 索引（列内联 `INDEX`） |
| 视图 | `CREATE VIEW ... AS (...)`、`CREATE OR REPLACE VIEW`、`SHOW CREATE VIEW`；不支持 RENAME VIEW；服务端不允许直接修改视图（`cannot modify view`） | 修改走 `CREATE OR REPLACE VIEW`；改名走「按原定义重建新视图 + 删除旧视图」；`ShellQuestdbViewUtil` 判定简单单表查询视图并映射回基础表写回（`QuestdbView.isUpdatable`），聚合/连接/计算列等复杂查询保持只读 |
| 记录 | `SELECT`/`INSERT`/`UPDATE` 可用；`UPDATE` 返回候选行数；无主键（记录页更新按全体原值条件 fallback）；无行级 DELETE | `ShellQuestdbClient.insertRecord/updateRecord` 实现；`deleteRecord` 明确报不支持 |
| 查询结果 | 多语句逐个返回结果集；`EXPLAIN` 文本计划 | `ShellQuestdbExecuteResult`/`ShellQuestdbQueryResult`、补全索引 `ShellQuestdbQueryUtil` |
| 终端 | 无 `USE`/库模式切换命令 | `ShellQuestdbTerminalPane` 在当前连接上直接执行 SQL；补全索引按连接维护 |
| LLM | 工具名 `questdb_*`（11 个 `@Tool` 方法）；`questdb_tool.txt` 模板 | `ShellQuestdbLLMTools` + `LLMDBToolsUtil`/`ShellLLMTools` 分派 |

## 3. 分层设计

1. **方言层（base / fx-base 本地模块）**
   - `base-common`：`SqlDatabase.QUESTDB`、`SqlLexicalProfile.QUESTDB`、`QuestdbSqlDialect`；
   - `fx-db`：`DBDialect.QUESTDB(true, false, SINGLE, DATABASE, false)`，`JdbcDriverUtil` 类型映射，
     `DBUtil.wrap` 双引号、`DBColumnUtil`/`DBDataUtil`/`DBBaseSqlParser` 分支。
2. **协议客户端层（`cn.oyzh.easyshell.questdb`）**
   - `ShellQuestdbConnConfig` / `ShellQuestdbConnManager` / `ShellQuestdbHelper`：连接配置、URL、
     PG 驱动解析、标识符引用/字面量转义、元数据读取辅助；
   - `ShellQuestdbClient`：实现 `ShellBaseClient & DBClient`，元数据、建表/改表、清理/截断/删除、
     表克隆、视图 CRUD、字段读写、记录分页/插入/更新、SQL 多语句执行与 EXPLAIN；
   - 对象模型：`QuestdbTable/Column/View/Record/RecordFilter/RecordProperty/RecordPrimaryKey`；
   - 生成器：`QuestdbDdlUtil`、`QuestdbTableCreateSqlGenerator`、`QuestdbTableAlertSqlGenerator`、
     `QuestdbViewCreateSqlGenerator`、`QuestdbViewAlertSqlGenerator`；
   - 查询结果/补全：`ShellQuestdbExecuteResult`、`ShellQuestdbQueryResult`、
     `ShellQuestdbQueryUtil`、`ShellQuestdbQueryTokenAnalyzer`、`ShellQuestdbQueryEditor` 等；
   - 终端：`ShellQuestdbTerminalPane`、`ShellQuestdbTerminalManager`；
   - LLM：`ShellQuestdbLLMTools`、`resources/llm/questdb_tool.txt`。
3. **协议 UI 层**
   - 连接页：`controller/connect/questdb/ShellAddQuestdbConnectController` 与 `ShellUpdateQuestdbConnectController`
     + `fxml/connect/questdb/*.fxml`（无文件路径、无 SSL 专用项，端口默认 8812、库默认 qdb、用户 admin）；
   - 标签页：`tabs/questdb/`（`ShellQuestdbTab`/`ShellQuestdbTabPane`/`ShellQuestdbTabController`、
     `home/ShellQuestdbHomeTab`、`table/ShellQuestdbTableOptionsController` 与
     `ShellQuestdbTableColumnExtraController` 对应 FXML）；
   - 树：`trees/questdb/`（`ShellQuestdbTreeView`、`ShellQuestdbRootTreeItem`、`ShellQuestdbTableTreeItem`、
     `ShellQuestdbViewTreeItem`、`ShellQuestdbTerminalTreeItem`），根节点菜单含 `loadTableInfo`；
   - 工具：`util/questdb/`（列类型/条件/数据/节点/记录/视图/工厂）。
4. **数据工作流**
   - `QuestdbDataAdapter` + `ShellQuestdbData{Export,Import,Dump,RunSqlFile,Transport}Handler` +
     `ShellQuestdbDataFormatter` / `ShellQuestdbDataSqlUtil`；
   - `ShellDataCapabilitiesRegistry`：导出格式 `sql,json,xml,csv,html,xls,xlsx,txt`，导入格式
     `json,xml,csv,txt,excel`，可传输对象 `TABLE,VIEW`，dump/run 扩展名 `sql`，`fileDatabase=true`；
   - 传输校验：源/目标必须为不同的 QuestDB 连接（按连接 URL 比较，忽略大小写），同连接报
     `Source and target QuestDB connections must be different`。
5. **集中分派接入**
   - `ShellPrototype.QUESTDB`、`ShellConnect`、`ShellOsTypeComboBox`、`ShellConnectTextField`、
     `ShellConnectStore`、`ShellConnectTreeItem`、`ShellClientUtil`、`ShellTabPane`、`ShellViewFactory`、
     `ShellAddConnectGuidController`、`ShellDBTreeItem`、`ShellDBTerminalCompleteHandler`、
     `ShellQueryTargets`、`ShellTableTarget`、`ShellViewTarget`、`ShellTerminalTargets`、
     `ShellDataAdapters`、`ShellDdlHelper`、`ShellExternalTypeMapper`、`EasyShellApp`；
   - 8 种语言 i18n 新增 `shell.questdb.*` 键与 `questdb_tool.txt`、`internal_capabilities/protocols/tool` 能力清单。

## 4. 关键设计决策

- **不使用通用 JDBC 兼容路径**：`ShellClientUtil.newClient`、`ShellConnectTreeItem`、`ShellTabPane`
  等所有分派点显式 `isQuestdbType()` 分支，`ShellClientUtil` 直接 `new ShellQuestdbClient(connect)`，
  连接管理器为 `ShellQuestdbConnManager`，非 `ShellJdbcClient` 子类。
- **单库 FLAT 树**：QuestDB 没有可切换的库/模式，`dbName()` 与 `scope()` 均取 `client.scopeName()`
  （URL 中的库名，如 `qdb`），避免数据页入口传错作用域。
- **显式 BYPASS WAL**：QuestDB 10.4 服务端默认 `cairo.wal.enabled.default=true`，建表时未写 WAL 子句
  的带指定时间戳分区表会被建成 WAL 表。`QuestdbDdlUtil.tableSuffix` 在关闭 WAL 时显式追加
  `BYPASS WAL`，确保设计页「WAL 开关」与实际建表结果一致（矩阵与架构测试均覆盖该回归）。
- **在线变更边界**：指定时间戳列、分区方式、DEDUP 绑定在建表期，改表时由客户端校验并报
  `QuestDB does not support ...`；WAL 切换生成 `SET TYPE WAL/BYPASS WAL`，但服务端为延迟转换
  （写 `_convert` 标记，表重开/服务重启后生效），不作为即时生效操作承诺。
- **视图可更新映射与重建改名**：QuestDB 不支持 `INSERT/UPDATE/DELETE` 视图（报 `cannot modify view`），
  `ShellQuestdbViewUtil.updatableTable` 识别单表简单查询（`*`、字段投影、可带 `WHERE`/`ORDER BY`），
  写入时由 `ShellQuestdbViewTreeItem` 映射回基础表；记录页读取仍走视图，记录页无主键时按全体原值条件更新。
  `QuestdbView.isUpdatable` 按定义是否可映射设置；聚合、连接、计算列等复杂查询保持只读。
  改名因 `RENAME VIEW` 不受支持，采用「按原定义建新视图 + 删除旧视图」。
- **无约束/无注释模型**：`QuestdbColumn` 固定 `nullable=true`、`primaryKey=false`、`autoIncrement=false`、
  `generated=false`、`supportDefaultValue=false`；`selectPrimaryKeys` 恒返回空；`isSupportFeature` 恒返回 false。
- **WAL 异步可见性**：WAL 表的 DDL/DML 由 WAL apply 线程异步生效，测试与设计页回读使用轮询等待，
  不能假定提交后立即可见。

## 5. 测试环境与验证

### 5.1 本地 QuestDB 实例

- 服务端：`~/.easyshell_dev/questdb-server/questdb-10.4.0.jar`
- 源实例（`root/`）：HTTP `19000`、PostgreSQL 线协议 `18812`；账号 `easyshell / QuestDB@2026`，库 `qdb`
- 目标实例（`root2/`）：HTTP `19001`、PostgreSQL 线协议 `18813`；`conf/server.conf` 额外关闭
  `line.tcp.enabled=false`（9000 端口为第一实例的 HTTP 端口）与 `http.min.enabled=false`
  （9003 端口为 min-http，第一实例已占用，否则第二个实例启动失败）
- 启动命令：`java --add-exports=java.base/jdk.internal.vm=ALL-UNNAMED --enable-native-access=ALL-UNNAMED -jar questdb-10.4.0.jar -d .`（工作目录为对应 `root`/`root2`）
- 驱动目录：`~/.easyshell_dev/drivers/questdb-jdbc-remote-42.7.15/{postgresql-42.7.15.jar,meta.json}`

### 5.2 自动化测试与结果

| 测试类 | 内容 | 结果 |
| --- | --- | --- |
| `QuestdbClientIntegrationTest` | 连接/元数据、表设计生命周期（建表时序选项/列回读/增删改列/索引/WAL 开关拒绝/克隆改名称/清空删除）、记录 CRUD 与更新 fallback、多语句执行与分页、视图生命周期 | 4/4 PASS |
| `QuestdbDataWorkflowIntegrationTest` | 适配器注册与能力、查询结果导出（csv/sql/json）、表分页导出与 CSV 导入、全导出格式与导入往返（json/xml/csv/txt/excel）+ xls 经 excel 通道、导入错误停止/继续、转储与运行 SQL 文件（含重复恢复）、跨实例表/视图传输与同连接拒绝、混合 SQL 文件执行 | 8/8 PASS |
| `QuestdbQueryAndUiIntegrationTest` | 查询补全索引生命周期（激活/刷新表、视图/刷新索引/释放/隔离）、真实 JavaFX 树分组/菜单/查询目标/终端目标/令牌分析器 | 2/2 PASS |
| `QuestdbIntegrationArchitectureTest` | 方言与词法、DBDialect/客户端/适配器接线、驱动清单/图标/引导页、控制器/FXML/8 语言 i18n、入口分派源码断言、LLM 工具与方法名、列类型能力、DDL 时序子句（含 `BYPASS WAL`）、DECIMAL 字面量 CAST、FXML 加载 | 9/9 PASS |
| `QuestdbQaMatrixTest` | QA 能力矩阵（CoverageMatrix 输出）：建表基础/全类型列/分区+TTL/WAL+DEDUP/时序校验/DECIMAL 列插入更新与条件比较/列增删改名改类型/索引切换/WAL 切换与改名/截断克隆/视图生命周期/EXPLAIN；不支持能力显式 SKIP | 28 PASS / 0 FAIL / 7 SKIP |
| 回归基线 | `I18nResourceIntegrityTest`、`ShellTreeArchitectureTest`、`DesignTabCompletionArchitectureTest`、`JdbcCompatManifestTest`、`ShellAddConnectGuidFxmlTest`、`ShellDriverFxmlTest`、`ShellProtocolDriverTest` 及静态方言/组件矩阵 | 全 PASS（详见 `docs/regression-runbook.md`） |

`QuestdbQaMatrixTest` 7 个 SKIP 均为 QuestDB 数据库能力限制，并在矩阵单元格写明原因：主键、独立索引对象、
CHECK/FOREIGN KEY、触发器/例程/序列/事件、表列注释、生成列/自增/默认值、`SET TYPE WAL` 即时回读。

### 5.3 离线编译说明

本机存在安全策略阻止读取 `src/test/java/cn/oyzh/easyshell/greatsql/GreatsqlViewPrimaryKeyLiveTest.java`，
导致 `mvn test-compile` / `mvn test` 无法整目录编译测试。验证采用：

1. `mvn -o -q compile` 编译主代码；
2. 用最近一次 surefire 报告 XML 中的 `java.class.path` 对目标测试源执行 `javac -d target/test-classes`；
3. `mvn -o -q surefire:test -Dtest=<类名>` 直接运行已编译测试（不触发测试编译）。

## 6. 实测约束与落地补充（QuestDB 10.4.0）

- **WAL 默认开启**：`cairo.wal.enabled.default=true`，分区表默认 WAL；关闭 WAL 必须 `BYPASS WAL`（已修）。
- **WAL 异步**：WAL 表 DDL/DML 异步生效，元数据与数据断言需轮询等待。
- **WAL 切换延迟**：`ALTER TABLE ... SET TYPE WAL/BYPASS WAL` 返回成功但只写 `_convert` 标记，
  表目录 `walEnabled` 在表重开/服务重启后才变化；非分区表切换报 `Cannot convert non-partitioned table`。
- **TTL 归一化**：建表 `TTL 7 DAYS` 回读为 `ttlValue=1, ttlUnit=WEEK`，不能按原值直接比较。
- **UPDATE 语义**：`UPDATE` 返回候选行数而非实际更新行数；表无主键，记录页按全部原值条件更新。
- **查询结果编辑**：QuestDB 无主键，查询结果仅完整字段（`SELECT *`）的单表或简单单表查询视图可编辑，
  写入使用 `ShellQuestdbQueryResult.updatableTable`（视图映射回基础表），字段子集、聚合、连接、复杂视图保持只读。
- **TIMESTAMP 时区**：QuestDB 存储 UTC，pgjdbc 返回的无时区 `Timestamp` 字段即 UTC 值，
  pgjdbc 简单查询模式绑定 `Timestamp` 时又带本地偏移（如 `+08`），回读原值做更新条件会匹配 0 行；
  `readRecord` 与 `ShellQuestdbQueryResult.normalizeValue` 均按 UTC 字段还原为真实时刻，
  保证记录页/查询结果回读后按原值更新可命中。
- **LONG256 不可更新**：QuestDB `UPDATE` 报 `Column type LONG256 not supported for updates`（包括更新为 NULL），
  现有记录的 LONG256 字段在记录页/查询结果中只读，新增记录仍可填写；`updateRecord` 兜底剔除 LONG256 更新值。
- **参数绑定细节**：`UPDATE ... SET` 的 BYTE 列需 `CAST(? AS BYTE)`（直接绑定参数报 `INT/SHORT -> BYTE` 不可转换）；
  非文本列（数值/时间/布尔/UUID/LONG256/IPV4/BINARY）空白输入按 NULL 绑定，避免空串作为 STRING 触发
  `inconvertible types` 或 `invalid IPv4 format`；BINARY 非空值无法通过 PG 简单协议更新。
- **无行级 DELETE**：`deleteRecord` 报 `QuestDB does not support row-level DELETE`。
- **DECIMAL 字面量**：`UPDATE`/`INSERT` 中裸小数字面量被 QuestDB 解析为 DOUBLE，写入 DECIMAL 列报
  `inconvertible types: DOUBLE -> DECIMAL(12,2)`；且 `DECIMAL = '字符串'` 比较无匹配运算符
  （`there is no matching operator '=' with the argument types: DECIMAL(12,2) = STRING`）。
  `ShellQuestdbDataUtil.literal(value, column)` 对 DECIMAL/NUMERIC 列统一输出
  `CAST('值' AS DECIMAL(p,s))`，导入/转储/传输/查询导出/记录页 SQL 全部走该入口（已修，矩阵与架构测试覆盖）；
  记录页 PreparedStatement 直接绑定 `BigDecimal` 可正常插入/更新。
- **视图可更新**：简单单表查询视图经基础表写入（记录页可新增、修改；无主键按原值条件更新），
  复杂查询视图只读；`RENAME VIEW` 不支持，按原定义重建。行级 DELETE 本身不受 QuestDB 支持。
- **标识符大小写**：双引号标识符区分大小写；未加引号标识符会折叠为大写，测试统一使用双引号小写名。
- **LIMIT 分页**：`LIMIT a, b` 为半开区间，分页偏移由客户端换算。
- **无模式切换**：`DBDialect.QUESTDB` 为 `SINGLE` 连接 + `DATABASE` 作用域，无 schema 层级；
  `applyScope` 为空操作，`databaseNames` 返回空列表。
