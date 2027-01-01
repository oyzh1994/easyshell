# Apache Hive 专用协议接入：调研、设计与验证说明

## 1. 目标与边界

- 目标：把 Apache Hive 作为与 Oracle / MySQL / QuestDB / CrateDB 同级的一等数据库协议接入 EasyShell，使用 `ShellPrototype.HIVE` / `DBDialect.HIVE` 自有客户端、连接管理器、对象模型、DDL 生成器、树节点、标签页、连接页、查询补全、终端、数据工作流与 LLM 工具，**不写入通用 JDBC 兼容协议**，不复用通用 JDBC 的渲染与执行路径。
- 驱动：`org.apache.hive:hive-jdbc:4.0.1@standalone`（`org.apache.hive.jdbc.HiveDriver`），在 `driver/drivers.json` 中独立声明 `hive-jdbc`（`type=HIVE`、`tags=[standard]`、默认端口 `10000`、URL 模板 `jdbc:hive2://{host}:{port}/{database}`），不进入通用 JDBC 兼容模板 `templates`。
- 非目标：Hive 定位为离线数仓 SQL-on-Hadoop 引擎，不模拟 MySQL/PostgreSQL 的 OLTP 事务语义。Hive 非 ACID 表不支持行级 `UPDATE`/`DELETE`，不支持数据库改名、索引/触发器/函数/过程/序列/枚举/自增主键/外键/CHECK 约束等能力；EasyShell 在树分组、设计页、记录页、客户方法与 QA 矩阵中显式隐藏或标记不支持，不静默伪造成功。
- 图标：`HiveSVGGlyph`（fx-base）+ 纯 `<path>` 的 `/fx-svg/database/hive.svg`，连接引导页卡片、类型下拉、树根节点与连接列表统一使用。

## 2. Hive 4.0.1 特性调研（真库实测）

| 能力 | 结论 | 接入策略 |
| --- | --- | --- |
| 连接方式 | HiveServer2 Thrift/JDBC 默认端口 10000，URL `jdbc:hive2://host:port/db`，单库作用域，无 schema 层级 | `ShellHiveConnConfig`/`ShellHiveConnManager` 统一拼装 URL；`supportDatabase=true`、`supportSchema=false`、`connectByDatabase=true`，`scopeName()` 取当前库名 |
| 元数据 | `SHOW DATABASES`、`SHOW TABLES`、`DESCRIBE FORMATTED`、`SHOW CREATE TABLE`、`SHOW PARTITIONS`、`SHOW CREATE VIEW` | `ShellHiveClient` 自解析 `DESCRIBE FORMATTED` 段标记：列/分区列/存储格式/位置/表属性/默认值；`# col_name` 等子标记不再误重置分区段 |
| SQL 方言 | 反引号标识符、反斜杠字符串转义、无 `#` 行注释、`LIMIT/OFFSET` 分页 | `base-common` 新增 `SqlDatabase.HIVE` + `HiveSqlDialect` + `SqlLexicalProfile.HIVE`；fx-db `DBDialect.HIVE`、`JdbcDriverUtil`、`DBBaseSqlParser`、`DBColumnUtil`、`DBUtil`、`DBDataUtil` 映射 |
| 表 DDL | `CREATE [EXTERNAL] TABLE ... STORED AS TEXTFILE/ORC/PARQUET/AVRO/JSONFILE LOCATION ... TBLPROPERTIES (...)`、`PARTITIONED BY (...)`、`DEFAULT` 值、`COMMENT`、表/列属性 | `HiveDdlUtil` + `HiveTableCreateSqlGenerator`/`HiveTableAlertSqlGenerator`；表选项面板维护 EXTERNAL、存储格式、LOCATION、TBLPROPERTIES |
| 表 ALTER | 支持 `ADD COLUMNS`、`CHANGE COLUMN`（改名/改类型/注释，仅允许放宽类型）、`REPLACE COLUMNS`（仅原生 SerDe/TEXTFILE 允许删列）；ORC 删列被 Hive 拒绝 | 客户端生成对应 DDL；`DROP COLUMN` 在 ORC 等不兼容 SerDe 上明确报错，QA 矩阵记录为能力 SKIP/PASS |
| 列类型 | `TINYINT/SMALLINT/INT/BIGINT/FLOAT/DOUBLE/DECIMAL(p,s)/BOOLEAN/STRING/VARCHAR/CHAR/BINARY/DATE/TIMESTAMP/ARRAY/MAP/STRUCT/UNIONTYPE` | `ShellHiveColumnUtil` 注册输入/展示能力；复杂类型读写与展示统一走 `ShellHiveDataUtil`；`UNIONTYPE` 空表 SELECT 结果集行为按 JDBC 实测记为显式 SKIP |
| 分区 | `PARTITIONED BY (col type, ...)`，分区列不进入表数据列定义而由 `DESCRIBE FORMATTED` 的 `# Partition Information` 段回读；`SHOW PARTITIONS` 校验分区 | `HiveColumn.isPartition`/`supportPartition` 仅对可分区基础类型启用；字段扩展面板新增「分区列」复选框，新建列可切换、已有列只读展示；分区列由 `HiveTable` 单独保存并在建表 DDL 生成 `PARTITIONED BY` |
| 记录 | 非 ACID 表 append-only：已有记录只读，支持追加插入与批量导入；不支持 `UPDATE`/`DELETE` | `ShellHiveClient.selectRecords` 强制已有记录只读，`insertRecord`/`insertBatch` 仅执行 `INSERT`；`updateRecord`/`deleteRecord` 抛 `Hive does not support updating/deleting records` / `Hive does not support deleting records`；查询结果 `ShellHiveQueryResult` 记录只读、`isUpdatable()=false` |
| 视图 | `CREATE VIEW ... AS SELECT`、`SHOW CREATE VIEW`、`DROP VIEW [IF EXISTS]`、重命名按重建+删旧；不支持修改视图定义 | `ShellHiveClient` 实现视图 CRUD/改名；`ShellHiveViewTreeItem` 菜单完整、记录页只读；简单单表视图记录仍不可写（Hive 视图非可更新） |
| 查询结果 | 多语句逐条返回结果集；`EXPLAIN` 文本计划；`SELECT version()` 返回 `4.0.1 r3...` | `ShellHiveExecuteResult`/`ShellHiveQueryResult`、补全索引 `ShellHiveQueryUtil`、令牌分析器 `ShellHiveQueryTokenAnalyzer` |
| 终端 | 支持 `SELECT`/`USE db`/`SHOW DATABASES|TABLES` 等标准命令 | `ShellHiveTerminalPane` + `ShellHiveTerminalManager`，补全索引按连接维护 |
| LLM | 工具名 `hive_*`；`hive_tool.txt` 模板 | `ShellHiveLLMTools` + `LLMDBToolsUtil`/`ShellLLMTools` 分派 |

## 3. 分层设计

1. **方言层（base / fx-base 本地模块）**
   - `base-common`：`SqlDatabase.HIVE`、`SqlLexicalProfile.HIVE`、`HiveSqlDialect`、`SqlDialects` 注册；
   - `fx-db`：`DBDialect.HIVE`（`supportDatabase=true`、`supportSchema=false`、`connectByDatabase=true`），`JdbcDriverUtil.guessUrlPatterns("HIVE")` 含 `jdbc:hive2://`，`inferType("jdbc:hive2://...")=HIVE`，`DBUtil.wrap` 输出反引号标识符、`DBColumnUtil`/`DBDataUtil`/`DBBaseSqlParser` 分支；
   - `fx-plus`：`HiveSVGGlyph` + `/fx-svg/database/hive.svg`。
2. **协议客户端层（`cn.oyzh.easyshell.hive`）**
   - `ShellHiveConnConfig` / `ShellHiveConnManager` / `ShellHiveHelper`：连接配置、URL、驱动解析、标识符引用与字面量转义；
   - `ShellHiveClient`：实现 `ShellBaseClient & DBClient`，连接/元数据（库、表、视图、列、分区、存储格式）、建表/改表/清空/截断/删除/克隆表、视图 CRUD、记录分页（只读）与追加、批量插入（去语句尾分号）、多语句执行与 EXPLAIN；`selectView`/`selectTable` 单对象查询即使非 `full` 也补全详情（视图定义/表存储与注释等），避免树编辑拿到空定义；
   - 对象模型：`HiveTable/Column/View/Record/RecordProperty/RecordPrimaryKey/Index` 等；
   - 生成器：`HiveDdlUtil`、`HiveTableCreateSqlGenerator`、`HiveTableAlertSqlGenerator`、`HiveViewCreateSqlGenerator`、`HiveViewAlertSqlGenerator`；
   - 查询/补全：`cn.oyzh.easyshell.query.hive.*`（`ShellHiveExecuteResult`、`ShellHiveQueryResult`、`ShellHiveQueryUtil`、`ShellHiveQueryTokenAnalyzer`、编辑器等）；
   - 终端：`cn.oyzh.easyshell.terminal.hive.*`；
   - LLM：`ShellHiveLLMTools`、`resources/llm/hive_tool.txt`。
3. **协议 UI 层**
   - 连接页：`controller/connect/hive/ShellAddHiveConnectController`、`ShellUpdateHiveConnectController` + `fxml/connect/hive/*.fxml`（默认端口 10000、库 `default`、用户 `hive`、空密码、连接超时 5 秒，含 SSL 模式/OS 类型/驱动/代理/跳板面板）；
   - 标签页：`tabs/hive/`（`ShellHiveTab`/`ShellHiveTabPane`/`ShellHiveTabController`、`home/ShellHiveHomeTab*`、`table/ShellHiveTableOptionsController`、`table/ShellHiveTableColumnExtraController` 及对应 FXML）；
   - 树：`trees/hive/`（`ShellHiveTreeView`、`ShellHiveRootTreeItem`、`ShellHiveDatabaseTreeItem`、`ShellHiveTableTreeItem`、`ShellHiveViewTreeItem`、`ShellHiveTerminalTreeItem`）；数据库节点分组固定为 Tables/Views/Queries/Terminal，不展示索引/触发器/函数/过程等 Hive 不支持对象；
   - 工具：`util/hive/`（列类型/条件/数据/节点/记录/视图/工厂）。
4. **数据工作流**
   - `HiveDataAdapter` + `cn.oyzh.easyshell.data.hive.handler.*`（导出/导入/转储/运行 SQL 文件/传输）+ `ShellHiveDataFormatter` / `ShellHiveDataSqlUtil` / `ShellHiveDataDumpHandler` / `ShellHiveDataTransportHandler`；
   - `ShellDataCapabilitiesRegistry` 新增 HIVE 条目：对象 `TABLE,VIEW`、导出/导入格式按 SQL 系配置、dump/run 扩展名 `sql`、`fileDatabase=true`；
   - 转储：单表 dump 输出 `DROP TABLE IF EXISTS db.table;` + `SHOW CREATE TABLE` + `INSERT`，可重复恢复；
   - 传输：目标表生成前清空源表 `location`，由目标库仓库目录重新分配，避免源/目标共享数据目录导致重复；视图传输对来源库限定符做标识符边界感知改写 `rewriteViewDefinition`（跳过字符串字面量），源/目标必须不同连接，同连接报 `Source and target Hive connections must be different`。
5. **集中分派接入**
   - `ShellPrototype.HIVE`、`ShellConnect.isHiveType`、`ShellOsTypeComboBox`、`ShellConnectTextField`、`ShellConnectStore`、`ShellConnectTreeItem(Value)`、`ShellClientUtil`、`ShellTabPane`、`ShellViewFactory`、`ShellAddConnectGuidController`、`ShellDBTreeItem`、`ShellDBTerminalCompleteHandler`、`ShellQueryTargets`、`ShellTableTarget`、`ShellViewTarget`、`ShellTerminalTargets`、`ShellRecordTargets`（补充 HIVE 记录工厂，修复查询页追加记录空指针）、`ShellDataAdapters`、`ShellDdlHelper`、`ShellExternalTypeMapper`、`EasyShellApp`、`ShellJdbcDriverContext`（`SUPPORTED_TYPES` 增加 `"HIVE"`，修复 `JDBC provider not installed: hive-jdbc`）；
   - 8 种语言 i18n 新增 `shell.hive.*` 键；`llm/hive_tool.txt`、`llm/internal_capabilities.txt`、`internal_protocols.txt`、`internal_tool.txt` 同步 Hive 能力清单。

## 4. 真库实测修正记录

- **驱动注册**：`ShellJdbcDriverContext.SUPPORTED_TYPES` 原缺少 `"HIVE"`，驱动中心无法加载 `hive-jdbc`；本地开发目录还需 `meta.json`（`id=hive-jdbc`、`type=HIVE`、`protocols=["jdbc"]`、`driverClass=org.apache.hive.jdbc.HiveDriver`、`jarFile=hive-jdbc-4.0.1-standalone.jar`、`depFiles=[]`）。
- **表/视图单对象详情**：`selectView`、`selectTable` 非 `full` 也加载详情，保证树节点编辑/查看拿到视图定义、表存储格式、LOCATION、表属性与注释。
- **DESCRIBE FORMATTED 解析**：分区段与默认值解析修复；默认值实际同行返回 `[Column Name:x, Default Value:y]`，已同时解析两列并回读到 `HiveColumn.defaultValue`。
- **记录分页稳定性**：Hive 无序读取（如 ORC 多任务）下 `LIMIT/OFFSET` 跨查询顺序不稳定，`ShellHiveClient.selectRecords` 在 `limit>=0 || start>0` 且 columns 非空时追加基础类型列 `ORDER BY ... ASC`（跳过 ARRAY/MAP/STRUCT/UNIONTYPE），保证分页导出不重复、不遗漏。
- **INSERT 批量尾分号**：导入生成的 SQL 以 `;` 结尾，Hive JDBC `executeUpdate` 报 `extraneous input ';'`；`insertBatch` 统一 `HiveDdlUtil.stripSemicolon` 并跳过空语句。
- **已有记录只读与查询结果只读**：非 ACID 表 append-only，记录页/查询结果已有记录属性 `isReadonly=true`；查询目标新增记录工厂 `ShellRecordTargets` 支持 `HIVE -> HiveRecord`，`queryTarget.createRecord` 不再返回 null；`updateRecord`/`deleteRecord` 明确抛 `ShellException`。
- **表选项 FXML id 冲突**：`fx:id="location"` 与 FXMLLoader 保留属性 `location`（FXML 资源 URL）冲突，导致 `ShellHiveTableOptionsController` 的 location 字段未注入、表选项面板无法加载；已改名为 `storageLocation`，GUI 测试覆盖面板加载与 EXTERNAL/存储格式/位置/表属性回写。`FXCheckBox` 在 FXML 中不能使用 `realHeight`（改为 `prefHeight`）。
- **视图传输 LOCATION 与库限定**：复制目标表 DDL 前清空 `sourceTable.location`；视图定义按需重写来源库标识符限定，避免目标库视图仍指向源库表。
- **Hive 4 EXTERNAL/DEFAULT/列删除限制**：Hive 4 管理表默认翻译为 EXTERNAL（`SHOW CREATE TABLE` 返回 `CREATE EXTERNAL TABLE`）；显式 EXTERNAL 表不接受 `DEFAULT` 约束；`REPLACE COLUMNS` 删列仅原生 SerDe（TEXTFILE）支持，ORC 报 `Replacing columns cannot drop columns ... SerDe may be incompatible`，已在 QA 矩阵按能力 SKIP/断言记录；不能把连接拒绝或环境未就绪当 PASS。

## 5. Docker 环境与连接

- 容器：`easyshell-hive`（`docker/hive/docker-compose.yml`，镜像 `apache/hive:4.0.1`，端口 `10000:10000`（HiveServer2/JDBC）、`10002:10002`（Web UI），卷 `easyshell-hive-data`，健康检查探测 10000）。
- 连接：`127.0.0.1:10000`，库 `default`，用户 `hive`，密码空；JDBC URL `jdbc:hive2://127.0.0.1:10000/default`。
- 驱动：本地开发目录 `~/.easyshell_dev/drivers/hive-jdbc-remote-4.0.1/` 需同时有 `hive-jdbc-4.0.1-standalone.jar` 与 `meta.json`（字段见 `docker/hive/docker.txt`）。
- 初始化：Hive 集成测试在 `default` 库临时创建 `hn_*` 表/视图/数据库并自清理，不依赖额外 `init.sql`。

## 6. 自动化测试与验证

| 测试类 | 内容 | 结果 |
| --- | --- | --- |
| `HiveClientIntegrationTest` | 连接/数据库、表设计（分区/存储格式/LOCATION/DEFAULT/注释）与 ALTER、分区表记录只读/追加、视图生命周期 | 4/4 PASS |
| `HiveDataWorkflowIntegrationTest` | 适配器注册与能力元数据、查询结果/表导出与 CSV/JSON 导入往返（含分页导出、尾分号修复）、dump/runSqlFile 重复恢复、跨库表/视图传输与同连接拒绝 | 4 方法均 PASS（整类合并耗时较长，单独方法结果见 runbook） |
| `HiveQaMatrixTest` | QA 能力矩阵：基础建表、反引号标识符、17 类型覆盖与复杂类型读取、分区+5 存储格式+EXTERNAL+SHOW PARTITIONS、DEFAULT、ALTER 列（add/rename+widen/comment、TEXTFILE REPLACE COLUMNS 删列、ORC 删列拒绝、窄化拒绝）、截断/克隆/改名/SHOW CREATE/DROP、视图生命周期、数据库生命周期、append-only 记录、查询/EXPLAIN/非法 SQL/版本/库列表、不支持能力显式 SKIP | PASS（无 FAIL；SKIP 均为 Hive 能力限制，见矩阵日志） |
| `HiveIntegrationArchitectureTest` | base 方言/词法、DBDialect/URL 推断/标识符包裹、原型/连接判定、图标/SVG 资源、drivers.json 非通用条目、about/guid/FXML 接线、28 个 Hive 专用类加载、8 语言 i18n 键、LLM 模板、无模板残留 | 6/6 PASS |
| `HiveGuiIntegrationTest` | 图标/Glyph/SVG 纯 path、主 Tab 契约、连接引导卡片、连接新增/更新页默认值与 getHost、专用+共享 FXML 加载、表选项读写、字段分区/默认值扩展面板、真实 Hive 树（4 分组+表/视图菜单）、表记录只读与追加、查询目标方言/作用域/导出操作/append-only 查询结果/新增记录/更新删除拒绝、终端目标与 token 分析器、补全索引生命周期 | 6/6 PASS |
| 共享守卫 | `I18nResourceIntegrityTest`、`JdbcCompatManifestTest`、`ShellAddConnectGuidFxmlTest`、`ShellDriverFxmlTest` 等 | 早期已通过；收尾按 runbook 复核记录 |

## 7. 已知能力边界（QA 矩阵显式 SKIP）

- 行级 `UPDATE`/`DELETE`（非 ACID 表不支持，客户端抛明确异常）；查询结果只读、不可编辑保存，仅支持记录页/查询目标追加。
- 命名索引对象、外键、CHECK 约束、触发器、函数/过程、序列、枚举、自增主键等 Hive 不支持能力：树分组不展示，客户端能力查询返回空，矩阵记为显式 SKIP。
- 分区列只能在建表时定义，已有表不支持通过 ALTER 修改分区列；已有列的「分区列」勾选框在扩展面板中不可编辑，仅展示分区归属。
- 数据库不支持改名/属性修改（`alterDatabase` 抛异常）；不支持视图定义 ALTER，按新建+删旧改名。
- ORC 等非原生 SerDe 表不支持通过 `REPLACE COLUMNS` 删除列；Hive 拒绝窄化列类型。
- `UNIONTYPE` 空表 `SELECT` JDBC 行为按空表实测记录为显式 SKIP（旧探针非空表曾报类型错误），DDL 与元数据覆盖为 PASS。
