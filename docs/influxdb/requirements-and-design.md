# InfluxDB 数据库专用协议接入：需求与设计

> 状态：已按 JDBC 接入方式重做并完成真实服务 + Docker + JavaFX 界面 + 能力矩阵回归（未提交 Git）。
> 日期：2027-01-02
> 范围：InfluxDB 1.8.x，通过外置 JDBC 驱动 `net.suteren.jdbc.influxdb:influxdb-jdbc:0.2.6`（`net.suteren.jdbc.influxdb.InfluxDbDriver`）接入；保留 EasyShell **专用协议**客户端/界面/语法差异处理，不复用通用 JDBC 兼容模式，也不在业务代码中直连 HTTP 端点。

## 1. 目标与边界

### 1.1 目标

- 在 EasyShell 中新增 `INFLUXDB` 连接类型，支持从连接引导页、新增/编辑连接表单创建并连接 InfluxDB。
- 提供独立于通用 JDBC 的专用客户端 `ShellInfluxdbClient`（基于外置 InfluxDB JDBC 驱动，通过 `Connection`/`Statement`/`ResultSet` 执行 InfluxQL），以及专用连接配置、连接管理器、数据适配器、树、查询编辑器、查询结果、终端、LLM 工具与数据导入导出链路。
- 正确区分 InfluxQL 与标准 SQL，不将 InfluxDB 伪装成关系型数据库：不提供通用 JDBC 兼容模式模板，不生成标准 SQL DDL；按项目 JDBC 驱动接入规范登记 `drivers.json`，并在 `about.fxml` 依赖页补充驱动条目。
- 图标 `InfluxDBSVGGlyph` 采用品牌色 `#22ADF6` 的纯 `<path>` SVG。

### 1.2 明确不支持（InfluxDB 1.8 引擎限制）

- 标准 SQL 的 `INSERT` / `UPDATE`、`CREATE TABLE` / `ALTER TABLE`、表设计页。
- 视图、用户定义二级索引、外键、CHECK/UNIQUE 约束、触发器、存储过程、函数、序列、事件、注释、生成列、默认值。
- schema 层级：InfluxDB 只有 database → measurement 两层；隐藏系统库 `_internal`。
- 驱动 0.2.6 未提供 JDBC API 的行协议写入与分组多 series 的完整 JDBC 语义，客户端在驱动连接内部补齐（详见 3.2）。

## 2. 调研结论与协议差异

### 2.1 与关系型数据库的关键差异

| 维度 | MySQL / PostgreSQL / Oracle（JDBC） | InfluxDB 1.8（本接入） |
| --- | --- | --- |
| 通信方式 | JDBC 驱动 + SQL | 外置 InfluxDB JDBC 驱动（`jdbc:influxdb:http(s)://host:port`）；客户端通过 JDBC `Statement` 执行 InfluxQL，写入经驱动连接内置客户端提交行协议（业务代码不直连 HTTP 端点） |
| 查询语言 | 标准 SQL | InfluxQL（`SELECT ... FROM "m" WHERE "tag"='v' AND time >= ...`、`SHOW ...`、`DROP MEASUREMENT`、`DELETE FROM`、`SELECT ... INTO`、`EXPLAIN`） |
| 写入 | `INSERT INTO ... VALUES ...` | 行协议：`measurement,tag=value field=1.0,count=2i,ok=true 时间戳` |
| 表结构 | 固定 schema、DDL 可改 | measurement 隐式 schema，由写入数据点决定；field 类型冲突会写入失败 |
| 主键 | 单/联合主键 | 每个 series 唯一由 `time` + tag 集合定位；`time` 为主键列 |
| 标识符转义 | 反引号/双引号/方括号按方言 | 双引号标识符，字符串单引号；行协议中 measurement/tag 转义空格、逗号、等号，字符串 field 转义双引号与反斜杠 |
| 作用域 | 库/模式/表 | 数据库/measurement；查询、记录、终端均以 database 为作用域 |
| 删除 | `DELETE`/`TRUNCATE` | `DELETE FROM "m" [WHERE ...]`、`DROP MEASUREMENT "m"` |
| 端口 | 3306/5432/1521 等 | 8086（默认），认证可关闭（测试环境无认证，密码允许为空） |

### 2.2 InfluxDB 1.8.10 实测引擎行为（决定实现细节）

1. `SHOW DATABASES` 含 `_internal`，接入层统一过滤，不暴露给树、补全与查询索引。
2. 无认证时 `admin` + 空密码可直接访问；密码框不能设必填。
3. `SHOW MEASUREMENTS WITH MEASUREMENT = ...` 的参数必须是双引号标识符（`quote(name)`），不是单引号字符串。
4. 只选 tag 不选 field 的查询（如 `SELECT "host" FROM "m"`）即使 series 存在也可能返回空结果，这是引擎语义，不是客户端丢数据。
5. `SELECT "usage" FROM "m"` 自动附带 `time` 列；`SELECT COUNT(*)` 返回 `time` + `count` 列。
6. 无符号字段 `f_uint=8u` 在该版本被服务端拒绝（`invalid number`），客户端不生成 unsigned 字面量。
7. 相同 series + time 重复写入会合并/覆盖字段，形成幂等点。
8. `DELETE FROM "m"` 清空全部数据后，measurement 的 field/tag schema 可能不可见（`selectColumns` 返回空）。
9. `INSERT INTO`、`UPDATE`、`CREATE TABLE`、`CREATE VIEW`、`CREATE INDEX` 等标准 SQL/关系型 DDL 均被服务端拒绝。
10. `SELECT * INTO "dst" FROM "src" GROUP BY *` 可保留 tags/fields，用于 measurement 克隆与重命名（先写目标再删原 measurement）。
11. 多语句可用 `;` 分隔执行，结果按语句顺序返回；错误在对应语句结果中给出。
12. 时间戳精度：行协议默认纳秒；记录页 `Timestamp` 以毫秒承载并转为纳秒写入。

## 3. 架构设计

### 3.1 分层与模块

- **base（base-common）**：`SqlDatabase.INFLUXDB`、`InfluxdbSqlDialect`、`SqlLexicalProfile.INFLUXDB`（反斜杠转义、非 `#` 注释、非反引号/方括号/美元/`q'` 引用）、`SqlDialects` 识别 `INFLUXDB` / `INFLUX` / `INFLUXQL` 别名。
- **fx-base（fx-db）**：`DBDialect.INFLUXDB(true, false, DATABASE, DATABASE, false)`——支持 database、不支持 schema、按 DATABASE 作用域、不走单连接复用、索引不随表删除。
- **fx-base（fx-plus）**：`InfluxDBSVGGlyph` + `fx-svg/database/influxdb.svg`（纯 path，圆柱 + I 标识，fill `#22ADF6`，无 defs/渐变/rect/style）。
- **easyshell 主工程**：
  - 驱动登记：`driver/drivers.json` 新增 `influxdb-jdbc`（`type=INFLUXDB`、`maven=net.suteren.jdbc.influxdb:influxdb-jdbc:0.2.6`、`driverClass=net.suteren.jdbc.influxdb.InfluxDbDriver`、默认端口 8086、自动下载）；`ShellJdbcDriverContext.SUPPORTED_TYPES` 加入 `INFLUXDB`；`about.fxml` 依赖页追加 `InfluxDB Client` 与 `https://github.com/konikvranik/jdbc-influxdb`。
  - 客户端：`ShellInfluxdbClient`、`ShellInfluxdbConnManager`、`ShellInfluxdbConnConfig`、`ShellInfluxdbHelper`、`InfluxdbSqlUtil` 等，位于 `cn.oyzh.easyshell.influxdb`；连接管理器通过 `DBConnManager.openConnection(url, props)` 使用隔离驱动建立 JDBC 连接。
  - 领域对象：`InfluxdbDatabase`、`InfluxdbTable`、`InfluxdbColumn`、`InfluxdbRecord`、`InfluxdbRecordProperty`、`InfluxdbRecordFilter`、`InfluxdbRecordPrimaryKey` 等。
  - 查询：`ShellInfluxdbQueryResult`、`ShellInfluxdbQueryEditor`、`ShellInfluxdbQueryTokenAnalyzer`、`ShellInfluxdbQueryPromptPopup`、`ShellInfluxdbQueryUtil`。
  - 终端：`ShellInfluxdbTerminalPane`、`ShellInfluxdbTerminalManager`。
  - 数据适配：`InfluxdbDataAdapter` 注册到 `ShellDataAdapters`；导入导出处理器位于 `data/influxdb/handler`、格式器 `data/influxdb/file/ShellInfluxdbDataFormatter`、SQL/行协议工具 `ShellInfluxdbDataSqlUtil`。
  - 树与标签页：`ShellInfluxdbTreeView` / `ShellInfluxdbRootTreeItem` / `ShellInfluxdbDatabaseTreeItem` / `ShellInfluxdbTableTreeItem` / `ShellInfluxdbTabPane` / `ShellInfluxdbTab` / `ShellInfluxdbHomeTab` 及各控制器。
  - 连接界面：`ShellAddInfluxdbConnectController`、`ShellUpdateInfluxdbConnectController` 及 `fxml/connect/influxdb/{shellAddInfluxdbConnect,shellUpdateInfluxdbConnect}.fxml`；引导页 `ShellAddConnectGuid.fxml` 卡片 `userData="influxdb"` 使用 `InfluxDBSVGGlyph`。
  - LLM：`ShellInfluxdbLLMTools` + `resources/llm/influxdb_tool.txt`，并接入 `ShellLLMTools`、`LLMDBToolsUtil` 与内部提示词 `internal_capabilities.txt` / `internal_protocols.txt` / `internal_tool.txt`。

### 3.2 专用协议（基于外置 JDBC 驱动，非通用 JDBC 兼容模式）约束

- `ShellInfluxdbClient` 不继承 `ShellJdbcClient`；`ShellInfluxdbConnManager` 不继承 `ShellJdbcConnManager`；`ShellInfluxdbConnConfig` 不继承 `ShellJdbcConnConfig`，避免进入通用 JDBC 兼容模式与标准 SQL 模板生成。
- `ShellJdbcDriverContext.SUPPORTED_TYPES` 与 `drivers.json` 登记 `INFLUXDB` / `influxdb-jdbc`，连接走隔离驱动；驱动页分组 `INFLUXDB -> InfluxDB`。
- `ShellInfluxdbTab` 通过 `ShellBaseTabController` + 专用 FXML 加载，不经由 JDBC 树/标签页。
- 关系型模板 SQL 生成（`createTable` 等）在 InfluxDB 客户端上明确失败/不提供，避免生成非法标准 SQL。
- 驱动 0.2.6 缺陷与绕行（均为真实服务 Probe 后落地的实现细节）：
  1. 连接 URL 为 `jdbc:influxdb:http://host:port` / `jdbc:influxdb:https://host:port`；`user`/`password`/`database` 通过 `Properties` 传入；数据库作用域通过独立 JDBC 连接 + `recordScope(db, null)` 维护。
  2. `Statement.executeQuery` 对 DDL/DML 同样返回空结果集（`Statement.execute` 对 DDL 返回 false 不可靠），统一用 `executeQuery` 执行 InfluxQL，并检查 `ResultSet.getWarnings()` 中的结果级错误。
  3. `InfluxDbConnection.nativeSQL` 的表别名正则会把表名后的 `ORDER BY`/`GROUP BY`/`LIMIT` 等误判为别名删除；`ShellInfluxdbHelper.jdbcCompatibleSql` 对无 `WHERE` 的 `SELECT` 注入 `WHERE time >= '1700-01-01T00:00:00Z'` 绕过（对已带 `WHERE` 的语句不修改）。
  4. 双引号标识符含空白（如 `sp ace,comma`）会被同一正则按空白截断；这类 `SELECT` 改由同一 JDBC 连接内置客户端 `query(Query)` 执行并归一化为结果数据，保证 measurement/列名特殊字符往返一致。
  5. 分组查询的多 series 通过标准 `Statement.getMoreResults()` + `ResultSet.beforeFirst()` 遍历完整返回；查询列类型从 `ResultSetMetaData.getColumnLabel` 读取（驱动 `getColumnType` 恒为 0，类型以 measurement 元数据与值推断为准）。
  6. 驱动 0.2.6 未实现 JDBC 写入接口（`executeUpdate` 只执行 InfluxQL，不接受行协议/INSERT 点）；`writeLines` 从 JDBC 连接解包驱动连接后调用连接内置客户端 `write(List<String>)` 写入行协议（纳秒精度），调用前校验可写与空行过滤。
  7. 驱动管理器会把 `Connection` 包成带租约的 JDK 动态代理；写入与特殊标识符查询通过解包代理处理器取得真实 `InfluxDbConnection`，不绕过驱动生命周期管理。
  8. `setReadOnly(false)` 不被驱动支持，客户端只读语义由自身 `isReadonly()`/`checkWritable()` 维护；`setAutoCommit(false)` 不支持事务，连接保持自动提交。

### 3.3 客户端行为约定

- **连接**：解析 `host`（兼容 `host:port` 与纯主机）、`user`/`password`、`database`、超时、SSL、代理/跳板；连接状态由 `Connection.isValid(timeout)` 验证；`selectProduct()` 返回 `InfluxDB`，`selectVersion()` 读取 `DatabaseMetaData.getDatabaseProductVersion()`（真实服务为 `1.8.10`）。
- **作用域记录**：`queryData` / `writeLines` 在解析出有效 db 后调用 `connManager.recordScope(db, null)`，使操作后 `currentDatabase()`、连接信息、终端、LLM 当前作用域跟随实际库。
- **数据库**：`selectDatabases()` 过滤 `_internal`；`createDatabase` 重复创建报错；`dropDatabase` 先判断存在性，不存在返回 `false`；`alterDatabase` 不支持返回 `false`。
- **measurement/表**：`selectTables` 通过 `SHOW MEASUREMENTS` 并正确转义；`selectColumns` 合并 `SHOW FIELD KEYS` + `SHOW TAG KEYS` + `time`，列类型为 `TIMESTAMP` / `TAG` / `FLOAT` / `INTEGER` / `BOOLEAN` / `STRING`；`supportCatalogs()` 与 `supportSchemas()` 恒为 `false`。
- **记录读写**：`selectRecords` / `selectRecordCount` / `selectRecord` 按主键（time + tags）拼接条件（`time = ...`、`"tag" = '...'`）；`InfluxdbRecordProperty` 始终保存 `original`，确保只读查询结果也能作为更新/删除条件；`insertBatch` 支持单字符串多行行协议，按换行拆分并跳过空行与 `#` 注释；SQL 关键词（含 `GRANT`/`REVOKE`）先 flush 行协议再执行 SQL，保持顺序；`SELECT *` 完整字段单表结果可更新，聚合查询不可更新；不支持 `createTable`/表设计。
- **measurement 维护**：重命名/克隆走 `SELECT * INTO "dst" FROM "src" GROUP BY *`，清空与截断均走 `DELETE FROM`（InfluxQL 无 `TRUNCATE TABLE`，两者语义等价，保留 measurement），删除走 `DROP MEASUREMENT`；没有独立于数据点的表结构，克隆仅支持含数据，不支持仅结构克隆。
- **能力声明**：`isSupportFeature(DBFeature)` 全部返回 `false`；`selectViews/Indexes/Triggers/Functions/Procedures/Sequences/Events` 返回空；主键仅 `time`。

### 3.4 数据导入导出与传输

- 数据适配器 `InfluxdbDataAdapter` 仅支持 `ShellDataObjectType.TABLE`（measurement），不支持 VIEW/FUNCTION。`ShellDataCapabilitiesRegistry` 新增 `INFLUXDB_OBJECTS = List.of(TABLE)`。
- 导出：CSV / SQL / JSON 统一通过 `ShellInfluxdbDataExportHandler`，执行时使用当前传输库名 `this.dbName`。
- 导入：`ShellInfluxdbDataImportHandler` 使用 `this.dbName`；`ShellInfluxdbDataSqlUtil.lineProtocol` 写入前按列类型转换值（`FLOAT`/`INTEGER`/`BOOLEAN` 等），避免 CSV 字符串直接写入导致 field 类型错误。
- SQL 导出格式：`ShellInfluxdbDataFormatter.insertSql` 输出 InfluxDB 行协议（去掉 `time` 列后用 `ShellInfluxdbHelper.lineProtocol` 生成，保留原纳秒时间戳），不再生成 `INSERT INTO`；可回放导入。
- 转储/运行 SQL 文件：`dump` + `runSqlFile` 可恢复真实测量数据（增删后重跑恢复原行数）。
- 跨库传输：同库传输报 `must be different`；跨库替换目标数据成功。
- **已知限制**：InfluxDB 1.8 在 `DELETE FROM "m"` 清空全部 series 后 measurement schema 不可查。向已有 measurement 追加导入或 copyMode（清空前先读 columns）可工作；向空库/无 schema 的目标进行 append 导入会报 `InfluxDB target table has no columns`，因为行协议本身无需预定义 schema，但当前导入流程依赖列元数据。后续如需支持可改为按源表列直接生成行协议。

### 3.5 树与界面

- 根节点为 `InfluxDBSVGGlyph`；数据库节点使用 `DatabaseSVGGlyph`，展开后固定 3 组：measurement（Tables）、Queries、Terminal；无 Views 分组。
- measurement 菜单由通用表节点模板生成：打开表、设计表、重命名表、清除表、截断表、删除表、转储数据、导出数据、克隆表（仅含数据）、表信息、复制对象（名称/限定名称，限定名称按 InfluxQL 双引号+反斜杠转义）；表分组统一提供「新增表」。为保持交互统一，表设计页对已有 measurement 加载字段、对新增表打开空白设计页，仅保留字段与预览页签；因 measurement 字段/标签由写入点隐式决定且不支持 `CREATE/ALTER TABLE`，预览显示不支持提示，保存时由 `ShellInfluxdbClient.createTable/alertTable` 返回不支持提示（不落库、不改动现有 measurement）；没有独立于数据点的表结构，「仅结构克隆」仍隐藏。
- 主页签 `ShellInfluxdbHomeTab`：展示产品 `InfluxDB`、版本、URL、当前库、只读状态，字段由 `ShellInfluxdbHomeTabController` 绑定。
- 查询标签页：复用通用 `ShellDBQueryMainTab`，由 `ShellQueryTargets` 按数据库节点创建 `DBDialect.INFLUXDB` 目标，编辑器为 `ShellInfluxdbQueryEditor`，支持 InfluxQL 执行、多结果、结果内更新/新增/删除（仅完整字段单表 `SELECT *`）与聚合结果只读。
- 记录标签页：复用 `ShellDBRecordTab`，字段能力由 `ShellInfluxdbColumnUtil` 注册（TIMESTAMP/TAG/STRING/FLOAT/INTEGER/UNSIGNED/BOOLEAN），分页、新增、更新、删除由 `ShellInfluxdbTableTreeItem` / `InfluxdbRecord` 驱动。
- 终端标签页：`ShellDBTerminalTab` 创建 `ShellInfluxdbTerminalPane`，绑定当前客户端与库作用域；补全索引由 `ShellInfluxdbQueryUtil` 管理，`_internal` 不进入索引。
- 连接表单：主机、端口（默认 8086）、数据库（默认 `demo`）、用户名（默认 `admin`）、密码（无 `require`，允许空）、SSL、超时、环境、备注、代理/跳板页；按钮 `testConnect` / `add|update`。引导页 `ShellAddConnectGuid.fxml` 增加 InfluxDB 卡片。
- i18n：新增界面文案走 `I18nHelper` / 资源包，未硬编码中文；`I18nResourceIntegrityTest` 12/12 通过。

### 3.6 LLM 工具

`ShellInfluxdbLLMTools` 仅暴露适用工具：

- `influxdb_get_server_version`
- `influxdb_get_current_scope`（scope/raw 为空回退 `client.currentDatabase()`）
- `influxdb_execute_sql`
- `influxdb_execute_sql_raw`
- `influxdb_list_databases`
- `influxdb_list_tables`
- `influxdb_describe_measurement`
- `influxdb_write_line_protocol`（仅用户明确要求写入/导入时使用）
- `influxdb_explain_sql`

移除不存在的 views/index/create table 工具；`toolText()` 指向 `influxdb_tool.txt`，提示词明确说明 InfluxQL、行协议、不支持标准 SQL 写语句；`scopeRequired=false`、`detailedIndexFormat=false`。`ShellLLMTools.create_connection` 的 type 描述加入 `influxdb`，内部能力/协议/工具提示词同步加入 InfluxDB。

## 4. 测试与环境

### 4.1 真实服务与 Docker

- 本地开发服务：`C:\Users\Administrator\.easyshell_dev\influxdb-1.8.10\influxdb-1.8.10-1\influxd.exe`，端口 `18086`，认证关闭（仅用于开发核验）。
- Docker 环境：`docker/influxdb/`，`docker-compose.yml` 启动 `easyshell-influxdb`（`influxdb:1.8`，`18086:8086`，命名卷 `easyshell-influxdb-data`，healthcheck `/ping`）。
  - `init.sql`：逐条 InfluxQL（DROP/CREATE `demo`、`infl_demo_src`）。
  - `init.points`：行协议样例（`object_test` 3 点、`complex_types` 1 点、`cpu` 2 点）。
  - `init.sh`：等待 `/ping` → 逐行执行 `init.sql` → `/write?db=demo&precision=ns` 写入 `init.points` → 校验 `SHOW DATABASES`、`SELECT *`、`COUNT`。实测 3 条 `object_test` 记录。
  - `docker.txt`：镜像国内源、启动、初始化、连接、验证、自动化测试、清理说明。
- 测试默认连接 `127.0.0.1:18086`，`admin`/空密码；支持属性/环境变量 `INFLUXDB_HOST`、`INFLUXDB_PORT`、`INFLUXDB_USER`、`INFLUXDB_PASSWORD`，以及各测试的库名覆盖。所有集成测试均 `Assume.assumeTrue(isReachable)`，不连接时跳过；结束时清理临时库。最终回归已切换到 Docker 容器运行并全部通过。
- JDBC 驱动安装：测试环境使用 `C:\Users\Administrator\.easyshell_dev\drivers\influxdb-jdbc-remote-0.2.6\`（`influxdb-jdbc-0.2.6.jar` + `meta.json`，`jarFile=influxdb-jdbc-0.2.6.jar`）；应用内也可通过驱动安装页按 `drivers.json` 的 Maven 坐标自动下载。`init.sql` / `init.points` 由 Docker 初始化脚本写入样例数据，EasyShell 连接本身走 JDBC 驱动。

### 4.2 定向测试清单与结果（2027-01-02，Docker InfluxDB 1.8.10）

| 测试类 | 用例数 | 结果 | 覆盖要点 |
| --- | --- | --- | --- |
| `InfluxdbIntegrationArchitectureTest` | 8 | 8/8 PASS | base 方言/词法、fx-db 标志、专用客户端/连接配置/管理器（基于外置 JDBC 驱动，非通用 JDBC 兼容模式）、JDBC 驱动清单（`influxdb-jdbc` / 版本 / 驱动类 / 自动下载 / `SUPPORTED_TYPES`）、`about.fxml` 驱动依赖、源码无 HTTP 端点/`HttpClient` 断言、helper SQL 预处理、SVG 与 `InfluxDBSVGGlyph`、引导卡片、表单/FXML、数据适配器与列类型、LLM 工具与提示词、各入口接线、InfluxQL 与标准 SQL 隔离 |
| `InfluxdbClientIntegrationTest` | 9 | 9/9 PASS | JDBC 连接与元数据版本、数据库生命周期、行协议写入/转义/多行、查询与多语句/EXPLAIN/错误、记录选择/新增/更新/删除、列元数据、主键、measurement 重命名/克隆/清空/删除、作用域记录、版本/产品、表设计保存提示（CREATE/ALTER TABLE 不支持） |
| `InfluxdbDataWorkflowIntegrationTest` | 6 | 6/6 PASS | CSV/SQL/JSON 导出、SQL 行协议导出回放、dump/runSqlFile 恢复、CSV 导入类型转换、跨库传输、同库传输拒绝、LLM 工具调用 |
| `InfluxdbQueryAndUiIntegrationTest` | 2 | 2/2 PASS | 查询补全索引 activate/refresh/release、树根/数据库分组（无 Views、表分组含新增表、measurement 菜单与其他数据库对齐：含设计/清除/截断/复制，克隆仅含数据）、记录页分页/新增/更新/删除、查询目标与结果内 CRUD、聚合只读、终端目标、token analyzer |
| `InfluxdbGuiIntegrationTest` | 1 | 1/1 PASS | 真实 JavaFX Stage：树加载、主页签真实版本/URL/库/只读状态、measurement 节点、打开查询标签页（编辑器/目标/真实执行并渲染结果页签）、打开记录标签页（列 5/分页数据）、打开统一表设计页（已有 measurement 字段 5/新增表空白/仅字段与预览页签/预览提示不支持 DDL）、打开终端标签页（终端面板类型/客户端绑定） |
| `InfluxdbQaMatrixTest` | 1（27 单元格） | 22 PASS / 0 FAIL / 5 SKIP | 13 个场景：数据库生命周期、行协议写入/转义、SELECT 过滤/聚合、SELECT INTO、EXPLAIN/多语句/错误/空 measurement、记录 CRUD、幂等点、重命名/克隆/清空/删除、不支持 DDL、能力声明、数据适配器与 LLM；SKIP 均为引擎明确不支持项（视图、索引/外键/CHECK、触发器/例程/序列/事件、注释/生成列/默认值、标准表设计） |
| `I18nResourceIntegrityTest` | 12 | 12/12 PASS | 8 语言资源完整性/键一致性 |
| `ShellAddConnectGuidFxmlTest` | 6 | 6/6 PASS | 引导页 FXML 与 InfluxDB 卡片 |
| `ShellDriverFxmlTest` | 7 | 7/7 PASS | 驱动页 FXML、InfluxDB 驱动分组/类型映射与驱动条目渲染 |
| `QueryIndexScopeTest` | 7 | 7/7 PASS | 查询索引作用域 |
| `JdbcCompatManifestTest` | 4 | 4/4 PASS | 驱动清单兼容性 |

执行命令（仓库根目录，PowerShell 需给 `-Dtest` 加引号）：

```powershell
mvn -o -q "-Dtest=InfluxdbIntegrationArchitectureTest,InfluxdbClientIntegrationTest,InfluxdbDataWorkflowIntegrationTest,InfluxdbQueryAndUiIntegrationTest,InfluxdbGuiIntegrationTest,InfluxdbQaMatrixTest,I18nResourceIntegrityTest,ShellAddConnectGuidFxmlTest,ShellDriverFxmlTest,QueryIndexScopeTest,JdbcCompatManifestTest" test
```

### 4.3 回归注意事项

- 禁止全量 `mvn test`，只跑定向 `-Dtest=A,B`。
- 本地/CI 须先准备 InfluxDB 1.8 实例（推荐 `docker/influxdb/init.sh`）并安装 `influxdb-jdbc:0.2.6` 驱动到驱动目录，再跑集成测试；`SKIP` 仅出现在 QA 矩阵中明确不支持的 5 项，不表示环境未验证。
- 修改 `base` / `fx-db` / `fx-plus` 后需先 `mvn -o -q ... -DskipTests install` 再编译/测试 easyshell。
- 测试清理只删除临时库（`infl_it_*`、`infl_dw_*`、`infl_ui_*`、`infl_gui_*`、`infl_qa_*`），不动 `demo` 与 `_internal`。

## 5. 文件清单（关键）

- `C:\Users\Administrator\IdeaProjects\base\base-common\src\main\java\cn\oyzh\common\db\{SqlDatabase,SqlLexicalProfile,InfluxdbSqlDialect,SqlDialects}.java`
- `C:\Users\Administrator\IdeaProjects\fx-base\fx-db\src\main\java\cn\oyzh\fx\db\DBDialect.java`
- `C:\Users\Administrator\IdeaProjects\fx-base\fx-plus\src\main\java\cn\oyzh\fx\plus\gui\svg\glyph\database\InfluxDBSVGGlyph.java`、`src\main\resources\fx-svg\database\influxdb.svg`
- `easyshell/src/main/java/cn/oyzh/easyshell/{influxdb,util/influxdb,query/influxdb,data/influxdb,terminal/influxdb,trees/influxdb,tabs/influxdb,controller/connect/influxdb}/**`
- `easyshell/src/main/java/cn/oyzh/easyshell/db/data/adapter/InfluxdbDataAdapter.java`
- `easyshell/src/main/resources/{driver/drivers.json,fxml/about.fxml,llm/influxdb_tool.txt}` 与内部提示词
- `easyshell/src/main/resources/{fxml/connect/influxdb,tabs/influxdb}`
- `easyshell/docker/influxdb/{docker-compose.yml,docker.txt,init.sql,init.points,init.sh}`
- `easyshell/src/test/java/cn/oyzh/easyshell/influxdb/Influxdb*Test.java`
