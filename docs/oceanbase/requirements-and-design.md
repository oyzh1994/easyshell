# OceanBase 数据库管理功能需求与设计

## 1. 文档目的

本文档定义 EasyShell 将 OceanBase 作为**独立数据库协议**接入的需求范围、能力边界、分层设计与测试口径。目标是在不改动通用 JDBC 兼容模式（`oceanbase-jdbc` 兼容驱动条目仍保留但升级为标准驱动）的前提下，提供与 MySQL / MariaDB / 达梦同一层级的原生连接、浏览、设计、查询、终端与数据流转体验。

## 2. 目标用户

- 使用 OceanBase 社区版 / 企业版（MySQL 兼容模式）的开发与运维人员；
- 需要在 EasyShell 中像 MySQL / MariaDB 一样管理库、表、视图、索引、触发器、存储过程、函数与表数据的开发者；
- 通过 LLM 工具查询 OceanBase 元数据与执行 SQL 的高级用户。

## 3. 功能范围

### 3.1 本期范围

| 能力 | 说明 |
| --- | --- |
| 连接管理 | 新增连接向导中的 OceanBase 卡片、连接编辑/更新、连接存储、连接树节点、连接测试、SSL 开关 |
| 独立协议入口 | `ShellPrototype.OCEANBASE`（值 `Oceanbase`）、`ShellOceanbaseClient`、`ShellOceanbaseConnManager`、`ShellOceanbaseHelper`、`ShellOceanbaseLLMTools` |
| 连接驱动 | OceanBase Connector/J `com.oceanbase:oceanbase-client:2.4.19`，`com.oceanbase.jdbc.Driver`，默认端口 2881，URL 模板 `jdbc:oceanbase://{host}:{port}/{database}` |
| 方言枚举 | `DBDialect.OCEANBASE`（`connectionScope=DATABASE`、`scopeLevel=DATABASE`），`SqlDatabase.OCEANBASE`、`OceanBaseSqlDialect`、`SqlLexicalProfile.MYSQL` |
| 对象浏览 | 库、表、视图、索引、列、约束、触发器、存储过程、函数；能力注册表 `OCEANBASE_OBJECTS` |
| 对象设计 | 表/列/索引/外键/检查/触发器/视图/函数/过程的新增、修改、重命名、克隆、删除 DDL 生成 |
| 查询页 | SQL 执行、结果分类（只对真正返回结果集的语句开结果 tab）、SQL 美化、EXPLAIN、结果记录 CRUD、补全索引 |
| 终端 | `OceanbaseTerminalPane`（终端名 `oceanbase`）及命令补全处理器 |
| 数据流转 | 导出/导入（文本、Excel、JSON）、表传输、dump 转储、运行 SQL 文件 |
| 记录页 | 基于 `ShellRecordTarget` 的表记录增删改查、过滤、分页、可更新视图写入（事件不支持） |
| LLM 工具 | 连接创建类型 `oceanbase`（别名 `ob`）、`get_open_database_versions`、`oceanbase_tool.txt` 内置工具与 SQL 执行工具 |
| 图标 | `fx-plus` 的 `OceanbaseSVGGlyph` 与 `fx-svg/database/oceanbase.svg` |

### 3.2 明确不在本期范围

- Oracle 兼容模式租户的专有语法（`SqlLexicalProfile` 仍为 MySQL 词法）；
- 分布式集群 OBServer/OBProxy 拓扑运维（租户、Unit、副本管理）；
- 分布式事务、分区表的专用设计界面（沿用 MySQL 系的通用能力边界）；
- 通用 JDBC 兼容模式仍作为兜底保留，不作为 OceanBase 主入口。

## 4. 核心流程

1. 用户在连接树点击「OceanBase」向导卡片 → `ShellAddConnectGuidController` → `ShellViewFactory.addOceanbaseConnect` → `ShellAddOceanbaseConnectController` 校验并保存连接。
2. 打开连接 → `ShellOceanbaseTab.of(connect)` → `ShellOceanbaseClient.start()` → `ShellOceanbaseConnManager` 通过 `ShellDBProviderConfig.apply(connConfig, connect, "OCEANBASE")` 选择 `oceanbase-jdbc` 标准驱动 → 以 `jdbc:oceanbase://host:port/db` 建立连接。
3. 树展开 → `ShellOceanbaseDatabaseTreeItem` → `ShellOceanbaseClient.selectDatabases/selectTables/selectViews/...` → 元数据来自 `information_schema` 与 `SHOW CREATE ...`。
4. 查询/终端/设计页/LLM 均通过 `ShellOceanbaseClient` 这一真实入口执行 SQL 与元数据读取，不直连驱动。

## 5. OceanBase（MySQL 模式）能力边界

以 OceanBase CE 4.3.5.1（MySQL 兼容模式，版本串 `5.7.25-OceanBase_CE-v4.3.5.1`，`obclient -h127.0.0.1 -P2881 -uroot@test`）真库探测为准：

| 能力 | 结论 | 产品处理 |
| --- | --- | --- |
| 库/表/视图/索引/触发器/过程/函数 | 支持 | 原生接入 |
| 事件（EVENT） | **不支持**：`CREATE EVENT`、`SHOW CREATE EVENT` 均报语法错误 1064 | `ShellOceanbaseClient.isSupportFeature(EVENT)` 返回 `false`，连接树不加载事件分组，能力注册表 `OCEANBASE_OBJECTS` 不含 EVENT，测试不含事件用例 |
| 序列（SEQUENCE） | 未纳入本期能力边界：`CREATE SEQUENCE` 语句可执行，但无 `SHOW CREATE SEQUENCE` 回读语法，客户端不提供序列管理 | 不声明序列对象，沿用表/视图/索引/约束/触发器/例程对象集 |
| 例程参数模式 | 函数仅支持 IN 参数（`OUT`/`INOUT` 报语法错误 1064）；存储过程支持 `IN`/`OUT`/`INOUT`，`INFORMATION_SCHEMA.PARAMETERS.PARAMETER_MODE` 可回读 | `OceanbaseRoutineParam` 按过程/函数生成参数定义，契约测试改为验证存储过程参数模式 |
| 视图可更新性 | `INFORMATION_SCHEMA.VIEWS.IS_UPDATABLE` 存在，`CREATE OR REPLACE VIEW` 可用，`SHOW CREATE VIEW` 可用；`INFORMATION_SCHEMA.VIEW_TABLE_USAGE` 可用（`VIEW_ROUTINE_USAGE` 不存在） | 记录页 `ViewScenario` 按可更新视图验证；视图依赖优先 `VIEW_TABLE_USAGE`，缺失时解析视图定义 |
| 元数据回读 | `SHOW CREATE TABLE/VIEW/TRIGGER/FUNCTION/PROCEDURE` 均可用；`SET SESSION information_schema_stats_expiry=0` 可用；会话 `sql_mode='ANSI_QUOTES'` 可用 | `ShellOceanbaseHelper` 沿用 MySQL 系回读 SQL |
| 系统库过滤 | `oceanbase`、`mysql`、`information_schema`、`performance_schema`、`__recyclebin` 等 | `selectDatabases` 按 MySQL 系规则过滤 |
| SSL | Connector/J 属性 `useSsl`、`trustServerCertificate` | `ShellOceanbaseConnManager` 映射 `useSsl=true` + `trustServerCertificate=true` |
| 代理/跳板 | 复用 `ShellDBProxyTunnel` 本地隧道 | 不写入 MariaDB 专有的 `_proxy*` 属性 |

## 6. 分层设计

### 6.1 base（`base-common`）

- `SqlDatabase`：新增 `OCEANBASE` 枚举值；
- `OceanBaseSqlDialect extends AbstractSqlDialect`：固定 `SqlDatabase.OCEANBASE` + `SqlLexicalProfile.MYSQL`；
- `SqlDialects`：注册方言并解析 `OCEANBASE`、`OB` 别名。

### 6.2 fx-base（`fx-db`、`fx-plus`）

- `DBDialect.OCEANBASE`：`connectionScope=DATABASE`、`scopeLevel=DATABASE`、`wrapable=true`、`quoted=true`，与 MYSQL/MARIADB 同组；
- `DBUtil`、`DBColumnUtil`、`DBDataUtil`、`JdbcDriverUtil`、索引/外键/安全类型下拉、SQL 解析器（Druid 归入 `DbType.mysql`）全部补充 `OCEANBASE` 分支；
- `fx-plus`：新增 `OceanbaseSVGGlyph` 与 `oceanbase.svg`。

### 6.3 easyshell

- `oceanbase/**` 独立包：`ShellOceanbaseClient`（连接、库/表/视图/索引/约束/触发器等元数据、SQL 执行、记录、批量写入）、`ShellOceanbaseConnManager`、`ShellOceanbaseHelper`、`ShellOceanbaseLLMTools`、对象模型 `oceanbase/object/*`、生成器 `oceanbase/generator/*`、数据适配器 `OceanbaseDataAdapter`；
- 页面与树：`controller/oceanbase/**`、`tabs/oceanbase/**`、`trees/oceanbase/**`、`terminal/oceanbase/**`、`query/oceanbase/**`、`fx/oceanbase/**`、`popups/oceanbase/**`、`data/oceanbase/**`；
- 共享层按 `ShellPrototype.OCEANBASE` / `DBDialect.OCEANBASE` 分派：`EasyShellApp`、`ShellConnect`、`ShellConnectStore`、`ShellClientUtil`、`ShellViewFactory`、`ShellTabPane` 树节点与目标工厂、`ShellDataAdapters`、`ShellDataCapabilitiesRegistry`、`ShellLLMTools`、`LLMDBToolsUtil`、驱动/图标映射等；
- 资源：`fxml/{connect/,}oceanbase/**`、`llm/oceanbase_tool.txt`、`llm/internal_*.txt`；
- `driver/drivers.json`：`oceanbase-jdbc` 由 `compat` 标签升级为 `standard`，名称改为 `OceanBase`，协议保持 `jdbc`，Maven 坐标 `com.oceanbase:oceanbase-client:2.4.19`。

## 7. 接口设计

### 7.1 `ShellOceanbaseClient`

与 `ShellMariadbClient` 同构，实现 `DBClient` 全部契约方法：`selectDatabases/selectTables/selectViews/selectColumns/selectIndexes/selectForeignKeys/selectChecks/selectTriggers/selectFunctions/selectProcedures`、`showCreateTable/View/Trigger/Function/Procedure`、`create/alert/rename/clone/drop` 各对象族、`executeSql`、`executeSqlSimple`、记录 CRUD、`insertBatch`、`paramEntriesHonorNarrowing` 所需的 `xxSelectParam` 参数语义等。

### 7.2 连接配置

- URL：`jdbc:oceanbase://host:port/`，连接时按库拼接 database；
- 用户名：`user@tenant` 形式由用户直接填写（与 obclient 一致）；
- 连接属性：`user`、`password`、`useSsl`、`trustServerCertificate`（SSL 时）、`socketTimeout`、`connectTimeout`、默认环境 `tcpKeepAlive=true`、`serverTimezone=Asia/Shanghai|UTC`；用户自定义 `env` 逐行覆盖；
- 代理：产品代理经 `ShellDBProxyTunnel` 改写主机端口，不写入 `_proxy*` 属性。

## 8. UI 交互

- 连接向导卡片：`OceanBase` + `OceanbaseSVGGlyph`；
- 连接树节点颜色 `#0B4F9C`，类型显示 `Oceanbase`；
- 表/视图/索引/约束/触发器/例程设计页使用 `tabs/oceanbase/**` 与 `fxml/*oceanbase/*` 克隆资源；
- 终端提示符含当前库，`oceanbase` 终端处理器补全表/视图/函数/过程；
- 关于页新增 Oceanbase Client 驱动说明与文档链接。

## 9. 异常与资源管理

- 连接、语句、结果集统一通过 `IOUtil.close` 释放；
- 对象不存在或服务端拒绝时抛出 `ShellException` 并向界面反馈数据库错误码；
- 不支持的引擎能力（事件、序列等）在能力注册表与树节点层面明确不提供入口，测试中显式 SKIP，不伪造成功。

## 10. 兼容性策略

- 不复用 `ShellMysqlClient` / `ShellMariadbClient` 的类型判断，`ShellPrototype.OCEANBASE` 独立分派；
- 通用 JDBC 兼容模式中 `oceanbase-jdbc` 保留为独立标准驱动条目，可被通用 JDBC 连接按 URL 匹配，也可被原生协议按类型选择；
- 克隆自 MariaDB 的 DDL 与元数据 SQL 保持 MySQL 词法，便于在 OceanBase MySQL 模式直接执行。

## 11. 测试范围

- 真库契约与对象生命周期集成测试（`oceanbase/OceanbaseClientContractIntegrationTest`）；
- 记录矩阵真库 lane（`OceanbaseRecordLiveTest`）；
- 终端冒烟（`TerminalSmokeLiveTest` OceanBase lane）；
- 数据导入导出/传输/dump/run-SQL 真库链路；
- 查询页执行与结果分类、补全索引；
- 参数收窄 `paramEntriesHonorNarrowing`；
- 驱动清单单测（`JdbcCompatManifestTest`、`JdbcClientContractIntegrationTest`）回归；
- 反向验证（临时改错断言精确失败，恢复后全绿）。

## 12. 验收标准

1. 连接向导与连接管理可创建、保存、编辑 OceanBase 连接并成功连上 `OceanBase CE 4.3.5.1`；
2. 通过 `ShellOceanbaseClient` 完成库/表/视图/索引/触发器/例程的创建、查询、修改、重命名、克隆、删除并回读；
3. 记录页 CRUD、查询页结果分类、终端、数据导出导入/传输/dump/run-SQL 真库往返全部通过（不支持的项显式 SKIP 并记录原因）；
4. 定向单测与真库矩阵 0 FAIL；
5. 实施与测试报告列明客户端方法、容器/驱动版本、测试类与用例数、格式与复杂类型、SKIP 原因与定向命令。