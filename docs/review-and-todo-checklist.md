# EasyShell 代码审查与遗留 TODO 整改清单

> 更新时间：2027-01-02
> 范围：`easyshell`、`base`、`fx-base` 三仓库中 `cn.oyzh` 开头或所属的 `cn.oyzh.*` 活动源码、测试与 i18n 资源。
> 约定：`[x]` 表示已完成并验证，`[ ]` 表示待处理。

## 一、代码审查整改（已完成）

- [x] 三仓库活动代码与测试的顶层类 Javadoc 补齐 `@author oyzh`、`@since` 首次提交日期。
- [x] 清理 `@Override` 方法上重复的 Javadoc，保留接口或父类注释。
- [x] 清理活动 `cn.oyzh` 代码中的 `var`、全限定符、`printStackTrace()`、控制台日志和行尾空白、连续空行。
- [x] 日志与异常文案统一使用 `JulLog` 和英文描述。
- [x] 补齐 ZK、DuckDB、分页等界面文案 i18n，并同步 8 套语言资源。
- [x] 清理 `ShellFileUtil` 与 `FileNameUtil` 重复的路径工具方法并迁移调用。
- [x] 按规则将停用类归档到 `legacy/`，旧局部实现保留注释并说明取代方式。
- [x] 修复 `StyleUtil.removeStyle()` 调用错误并补齐样式解析保护。
- [x] 统一 `PageBox`、`PagePane` 分页文案和按钮提示的国际化。
- [x] 更新 AGENTS 与 Java 风格规范/审计脚本：方法之间及类成员之间必须保留且只保留单个空行，不多也不少；修复近期改动及连续空行文件 8 个。
- [x] 三仓库编译、`I18nResourceIntegrityTest`、`FileUiBusinessMatrixTest`、`ShellZKAuthConfigTest` 等定向测试通过，`git diff --check` 为 0 错误。

已知保留项：

- `fx-tty/.../ghostty/bindings/*` 为 jextract 生成代码，不按手写代码规范整改。
- `base-zookeeper` 主体为 vendored `org.apache.zookeeper` / `org.apache.jute` 源码。
- `legacy/` 归档代码不参与活动代码审查。
- 数据匹配、正则、LLM 语言名及 Prompt 示例中的中文字面量按数据内容保留。

待持续整改：

- [ ] 方法及类成员之间单空行存量整改：2027-01-01 审查 `easyshell` `src` 还有 1779 处成员间缺失空行（362 文件），按「涉及修改的代码按此格式把关」逐个收敛；全量机械修复可执行 `python skills/database-integration-testing/scripts/java_style_audit.py fix --check blank --apply`。

## 二、TODO / FIXME 清理（90 处 + 2 处待清理说明）

### 2.1 时间戳处理 TODO（12 处）

- [x] `db2/object/Db2Record.java`
- [x] `greatsql/object/GreatsqlRecord.java`
- [x] `kingbase/object/KingbaseRecord.java`
- [x] `mariadb/object/MariadbRecord.java`
- [x] `mysql/object/MysqlRecord.java`
- [x] `oceanbase/object/OceanbaseRecord.java`
- [x] `opengauss/object/OpenGaussRecord.java`
- [x] `oracle/object/OracleRecord.java`
- [x] `polardbx/object/PolardbxRecord.java`
- [x] `postgresql/object/PostgresqlRecord.java`
- [x] `sqlserver/object/SqlServerRecord.java`
- [x] `tidb/object/TidbRecord.java`

验收要点：确认现有时间戳默认表达式处理逻辑与注释一致，去除已完成的 TODO 标记或补齐清晰说明，并跑记录默认值相关测试。

### 2.2 文件控制器监听事件 TODO（2 处）

- [x] `controller/file/ShellFileViewController.java` 文本编辑区监听事件
- [x] `controller/file/ShellFileViewController.java` 音频布局监听事件

验收要点：确认监听器已经实现后清理过时 TODO，避免留下无意义标记。

### 2.3 数据 Handler「去除特定架构」TODO（62 处）

- [x] `data/dameng/handler/ShellDamengDataDumpHandler.java`（6 处）
- [x] `data/dameng/handler/ShellDamengDataTransportHandler.java`（6 处）
- [x] `data/db2/handler/ShellDb2DataDumpHandler.java`（6 处）
- [x] `data/db2/handler/ShellDb2DataTransportHandler.java`（4 处）
- [x] `data/kingbase/handler/ShellKingbaseDataDumpHandler.java`（1 处）
- [x] `data/kingbase/handler/ShellKingbaseDataTransportHandler.java`（6 处）
- [x] `data/opengauss/handler/ShellOpenGaussDataDumpHandler.java`（1 处）
- [x] `data/opengauss/handler/ShellOpenGaussDataTransportHandler.java`（6 处）
- [x] `data/oracle/handler/ShellOracleDataDumpHandler.java`（6 处）
- [x] `data/oracle/handler/ShellOracleDataTransportHandler.java`（6 处）
- [x] `data/postgresql/handler/ShellPostgresqlDataDumpHandler.java`（1 处）
- [x] `data/postgresql/handler/ShellPostgresqlDataTransportHandler.java`（6 处）
- [x] `data/sqlserver/handler/ShellSqlServerDataDumpHandler.java`（1 处）
- [x] `data/sqlserver/handler/ShellSqlServerDataTransportHandler.java`（6 处）

验收要点：逐处确认已有 `removeSchema` / `replaceSchema` / `replaceSchemaForDdl` / `sqlDefinition` 等新实现取代旧正则；保留旧实现注释按规则补充取代说明，不再保留 TODO 标记。

### 2.4 SMB bc 库与旧安全提供者（3 处）

- [x] `smb/ShellSMBAesCmac.java`
- [x] `smb/ShellSMBSecurityProvider.java`

验收要点：确认两个类均标注 `@Deprecated` 且活动代码无引用，按仓库规则整文件归档到 `legacy/src/main/java/cn/oyzh/easyshell/smb/`；清理 `ShellSMBClient` 未使用 import。

### 2.5 反射说明类 TODO（8 处 / 7 个文件）

- [x] `driver/ShellDriverClassLoaders.java`
- [x] `module/ShellProtocolModules.java`
- [x] `mongo/ShellMongoDriverCompat.java`
- [x] `mongo/script/MongoScriptUtil.java`
- [x] `terminal/zk2/ZKCommandRegistry.java`（2 处）
- [x] `util/dameng/ShellDamengDataUtil.java`
- [x] `webdav/ShellWebdavSardine.java`

验收要点：反射属于必须保留的兼容手段，将 `TODO(reflect)` 转换为普通设计说明注释，解释不能移除的原因，不改变运行逻辑。

### 2.6 服务监控相关 TODO（2 处）

- [x] `ssh/server/ShellServerExec.java` 监控采集资源消耗说明
- [x] `ssh/server/ShellServerExec.java` deepin 下 `free` 输出回退说明

验收要点：确认已有缓存、同步/异步控制及 `free` 原始输出回退逻辑后，将 TODO 标记改为准确说明。

### 2.7 其他清理项

- [x] `access/jet/ShellAccessJetHelper.java` 注释中 FIXME 字面量改为普通异常描述
- [x] `controller/driver/ShellDriverController.java` 旧行内安装实现说明去掉“待清理”
- [x] `controller/driver/ShellDriverVersionController.java` 旧版本查找实现说明去掉“待清理”

### 2.8 第一项验证

- [x] 活动 `src/main/java/cn/oyzh` 与 `src/test/java/cn/oyzh` 中 TODO/FIXME 检索为 0（仅保留明确设计说明）。
- [x] `git diff --check` 为 0 错误。
- [x] `easyshell` `mvn -o -q -DskipTests test-compile` 成功。
- [x] 相关定向测试通过：`NewRecordDefaultValueTest`、`JdbcRecordDefaultTest`、`ShellServerExecTest`、`ShellDriverVersionRefreshTest`、`ShellDriverFxmlTest`、`ShellAccessArchitectureTest`、`SqlServerDataScopeTest`、`SMBTest#test1` 共 52 项全部通过。

### 2.9 MQTT v3 接入与统一协议类型验证（2026-12-28）

- [x] `ShellPrototype` 统一为 `MQTT = "Mqtt"`，移除 `MQTTV5` 与 `isMqttV5Type`，公共 MQTT 分支统一使用 `isMqttType()`。
- [x] MQTT 子版本通过 `ShellConnect` extras 的 `mqttProtocolVersion` 保存 `5.0`、`3.1.1`、`3.1`，新增和编辑页共用 MQTT 页面并支持切换子版本。
- [x] MQTT v3 客户端与 Paho MQTTv3 驱动声明（`mqttv3` 1.2.5）已接入，公共 DTO、工具和页面下沉到 `mqtt` 包，V3 实现位于 `mqttv3`，V5 实现保留在 `mqttv5`。
- [x] 定向单测、UI、驱动声明测试及 Docker 真实回归通过：MQTT v3 协议矩阵 18/18 PASS、MQTT v5 协议矩阵 20/20 PASS、V5 客户端集成测试通过。
### 2.10 Dolt 专用协议接入与验证（2026-12-29）

- [x] fx-base/fx-db 新增 `DBDialect.DOLT`，并同步驱动工具、外键/索引策略、SQL 解析器、安全类型下拉与列/数据工具；fx-plus 新增 `DoltSVGGlyph` 与 `Dolt.svg`。
- [x] easyshell 新增 `dolt` 全套专用协议包（对象、数据、查询、设计页、终端、树、控制器、数据适配器与 LLM 工具模板），`ShellDoltClient` 独立实现 MySQL 协议连接与元数据；driver 清单 `dolt-jdbc` 为 `standard` 专用协议，不归入通用 JDBC 兼容模板。
- [x] 按实测区分 Dolt 方言：无序列，支持 EVENT 与 CHECK（`isSupportFeature` 仅返回 `EVENT`/`CHECK`，实测生效）；`SHOW FULL COLUMNS.Type` 剥离 `COLLATE` 后缀；`DoltColumn` 修复无括号类型与 ENUM/SET 嵌套子项解析递归/数字解析异常；事件改为 `USE` 切库 + `SHOW EVENTS`/`SHOW CREATE EVENT`；视图按简单单表投影映射基表恢复编辑，多表/复合主键保持只读；补齐 `ShellViewDefinitionUtil` 未加引号列别名回退解析。
- [x] 新增 Docker `docker/dolt`（`dolthub/dolt-sql-server:latest` 2.9.1，端口 13309，库 `demo`，幂等 `init.sql`）并写入 `docker/README.md`、`docs/regression-runbook.md` 与本 skill。
- [x] 新增 Dolt 集成测试 4 类（契约 8、数据工作流 7、视图基表映射 2、UI/FXML 3，共 20 用例全通过）；QA 矩阵加入 DOLT 车道，协议、极端数据、导入导出、传输、清空/截断及静态矩阵全部通过（导入导出 2 个 SKIP 为通用文本/Excel 格式限制）。

### 2.11 ClickHouse 专用协议接入验证（2026-12-28）

- [x] ClickHouse 以专用协议接入（`ShellClickhouseClient`、树/页签/终端/数据工作流/LLM 工具/连接页/`ClickhouseSVGGlyph`），驱动清单标记为 `standard`，不归入通用 JDBC 兼容模式。
- [x] 8 语言 i18n 同步并通过 `I18nResourceIntegrityTest`；`ClickhouseProtocolArchitectureTest` 6/6、`ClickhouseProtocolIntegrationTest` 3/3 真库通过。
- [x] 定向矩阵回归：`TableDesignMatrixTest` 500 PASS / 0 FAIL / 21 SKIP、`TerminalProtocolMatrixTest` 68 PASS / 0 FAIL / 34 SKIP、`ShellTreeArchitectureTest` 36/36，其余定向用例通过；`IndexMethodDialectMatrixTest` 2 项既有 DAMENG 断言失败与本任务无关。
- [x] 2026-12-28 补测：新增真实 JavaFX 集成测试 `ClickhouseUiIntegrationTest`（8/8），连同架构 6/6、真库协议 3/3、数据工作流 6/6，ClickHouse 合计 23/23 PASS；该轮修复树查找自递归、索引存在判断、只读 SETTINGS 误改、视图空白高级页签与表选项重复注释。
- [x] 2026-12-29 修复汇总并回归：字段/索引改名与唯一索引处理、数组/Map 值展示与回写、查询结果主键更新、简单视图基表映射编辑、转储脚本跨库恢复；ClickHouse 全量 5 测试类 + 查询索引作用域 42/42 PASS（GUI 12/12）。
## 三、后续计划

- [ ] 扩大 Docker / 本地真实环境回归覆盖：etcdv3、MQTT v5、Zookeeper、DB2、Oracle、PostgreSQL、Kingbase、openGauss、DuckDB 等。（NoSQL 主力矩阵、SQL Server/PostgreSQL/MySQL/MariaDB/GreatSQL/PolarDB/openGauss/Kingbase 等已覆盖；Oracle、DB2 容器当前未运行，最近一次 JDBC 矩阵因此失败，其余专项矩阵仍按需补跑）
- [x] 整理可重复执行的回归命令清单与测试结果记录，见 [regression-runbook.md](regression-runbook.md)。
- [x] 评估 EtcdV2、早期 MQTT 协议版本的接入。（MQTT 3.1/3.1.1 已接入，与 MQTT v5 统一为 MQTT 协议类型并通过 extras 子版本区分；EtcdV2 已接入：新增 `base-etcd` 模块实现 JDK HttpClient v2 客户端，EasyShell 统一为 `Etcd` 协议并通过 extras 的 `etcdProtocolVersion` 区分 v3/v2，公共页面与 DTO 下沉到 `etcd` 包）
- [x] 评估文件监听/自动刷新功能缺口及剩余文案国际化范围，见 [file-watch-i18n-assessment.md](file-watch-i18n-assessment.md)。
- [x] 将审查例外与质量检查规则补充到 `AGENTS.md` / 项目文档，见仓库根目录 `AGENTS.md` 的“审查例外与质量门禁”。
### 2.10 Firebird 专用协议接入验证（2026-12-29）

- [x] Firebird 走专用协议（`SqlDatabase/DBDialect/SqlDialect`、`ShellFirebirdClient/ConnManager/LLMTools`、专用树/标签/查询/数据处理器/FXML/图标 `FirebirdSVGGlyph`），驱动 `firebirdsql`/Jaybird 6.0.7 独立声明，不写入通用 JDBC。
- [x] 真库语法修正：连接 URL `jdbc:firebirdsql://host:port//path?charSet=UTF8`；自增列 `GENERATED BY DEFAULT AS IDENTITY` 必须在 `NOT NULL` 前；源码 BLOB 不做超长 VARCHAR CAST；删除走 `DROP FUNCTION/PROCEDURE/SEQUENCE/INDEX`（无 IF EXISTS）；外键规则 RESTRICT 归一为 NO ACTION；子表查询取外键约束表；已有列新增自增改序列+触发器。
- [x] 转储/运行 SQL 真库闭环通过：表建表语句与注释/索引拆分执行、父表拓扑排序、触发器完整 DDL、转储重跑零异常。
- [x] 后续真库问题修复并回归：Firebird 单作用域菜单/查询保存、例程模板与参数模式、索引定义回查与克隆、时区/布尔字面量转储、运行 SQL 容错续跑、域/视图/序列/例程元数据、全对象数据传输（含触发器完整元数据、PSQL 整体执行、identity 生成器重置）。
- [x] `docker/firebird` 交付 Dockerfile/docker-compose/create-database.sql/init.sql/docker.txt/README；新增 Firebird 真库、初始化脚本、全量数据传输与架构回归测试共 5 个测试类，定向测试通过；提交前审查完成。

### 2.12 InterSystems IRIS 专用协议接入验证（2026-12-30）

- [x] IRIS 走独立专用协议：`ShellPrototype.IRIS`（值 `"Iris"`）、`DBDialect.IRIS`、`base-common` `IrisSqlDialect` 词法/方言与 fx-db `DBDialect.IRIS` 各组件映射、`cn.oyzh.easyshell.iris` 全套专用包（`ShellIrisClient`/`ShellIrisConnManager`/对象/记录/查询/补全/数据导入导出/转储/传输/树/Tab/统一设计页/终端/LLM 工具与 `iris_tool.txt`），`iris-jdbc` 驱动 `3.11.1` 独立声明且不进通用 JDBC 模板；图标 `IrisSVGGlyph`（纯 `<path>` `iris.svg`）。三仓改动全部保持未 commit / 未 push。
- [x] 真库能力边界与引擎坑修复：`Connection.setSchema` 为 no-op 且 `SET OPTION DEFAULT_SCHEMA` 污染计划缓存，改用 `ShellIrisSqlScopeUtil` 词法补 `"schema".` 限定并同步覆盖 `ShellIrisClient` 执行路径、终端与 LLM `execSqlRawInScope`；补 `LLMDBToolsUtil` 对 `ShellIrisExecuteResult` 的结果格式化分支（此前漏判返回 `"OK"`）；IRIS 不支持例程 `SQL SECURITY` 且表注释/高级页签无实义，`ShellDBTreeItem` 隐藏无效高级页签；修复 `DROP TRIGGER` 前缀 schema 重叠误删；NUMERIC/DECIMAL 精度上限按 16 收窄。
- [x] Docker 环境交付：`docker/iris/`（README.md、docker.txt、init.sql），容器 `easyshell-iris`（镜像 `easyshell/iris-local:2025.3`，`11972:1972` / `15273:52773`，`_SYSTEM / Iris#Pass2026`，命名空间 `USER`，默认 schema `SQLUser`）；`init.sql` 26 批次在真容器连续执行两遍全 OK，触发器/函数/过程行为验证通过，验证后已清理（`LEFTOVER_COUNT=0`）。
- [x] 真库与 GUI 测试：IRIS 专属 9 个测试类 55 项全部 PASS（Client 11、DataWorkflow 10、GUI `IrisDesignAndUiIntegrationTest` 10、LLM 5、生命周期安全 4、参数收窄 5、补全刷新 3、终端 3、架构 4），加补全架构守卫 5 项共 60 项 PASS；数据 QA 四车道（极端 11/0/0、导入导出 23/0/2、传输 14/0/0、清空截断 7/0/0，2 SKIP 为 CSV/Excel 全局格式限制）通过；`JdbcProtocolMatrixTest#irisProtocol` 8 PASS/0 FAIL/1 SKIP（`jdbc-isolation-two-connections` 因 IRIS 默认 `READ UNCOMMITTED` 显式 SKIP）；7 个静态方言矩阵与 109 项共享守卫批次（i18n 12、驱动 19、共享表/例程设计 UI 12+14 等）全部通过。
- [x] 顺带修复的共享测试框架问题：`JdbcProtocolMatrixTest` 的 `jdbc-isolation-two-connections` 将隔离能力 SKIP 检查移到建表之前（修复建表后 SKIP 绕过 finally 的泄漏），`dropTable` 补提交；`ScenarioAssert.runChecked` 修复 `checkThrows` 内已记显式 SKIP 又被补记 PASS 覆盖的问题（`CoverageMatrix` 增加 `cellCount`/`statusAt`）；`IrisParamNarrowingIntegrationTest` 改用抛错的 `executeSqlList` 清理 schema 并按先长后短顺序删除避免前缀重叠；`QueryIndexScopeTest` 查询目标索引计数 20 同步更新为 21。
- [x] 提交前质量门禁：三仓 `git diff --check` 退出码 0、105 个未跟踪新文件行尾空格/CRLF 扫描为 0、154 个改动 Java 文件统一 LF 与单空行且无 `var`/内联 `cn.oyzh.` 全限定名/`@Override` 重复 Javadoc、生产 IRIS 代码 0 `System.out`/`printStackTrace`/硬编码中文；`mvn -o -q -DskipTests test-compile` 通过；最终容器测试 schema 残留 `LEFTOVER_COUNT=0`。详细记录见 `docs/regression-runbook.md` 与 `skills/database-integration-testing` IRIS 专节。
- [x] 空模式目录修复（2026-12-30，未提交）：`ShellIrisClient.selectSchemas`/`existSchema` 合并 JDBC `getSchemas` 与 `%Library.Global_Get(?, '^oddPKG(,"sqlname")', '', 1, 1, 0)` 枚举结果（含空模式，忽略大小写去重，过滤系统名及含 `.` 的历史非法包 sqlname），`createSchema` 改 `CREATE SCHEMA IF NOT EXISTS`；`IrisClientIntegrationTest#t02` 补齐空 schema 创建/重复创建/删除断言，`IrisDesignAndUiIntegrationTest#u08bDatabaseTreeSchemaNodesIncludeEmptySchemaAndRejectDuplicate` 覆盖真实 JavaFX 树节点枚举与重复添加不抛错；IRIS 定向 61/61、共享守卫 109/109、数据 QA 5/5 全部 PASS。详细记录见 `docs/regression-runbook.md`。
- [x] 新增/更新记录日期时间绑定与默认值崩溃修复（2026-12-30，未提交）：修复 `ShellIrisDataUtil.setVal` 对 `java.util.Date`（DateTimeTextField/DateTextField 返回值）直接 `setObject` 报 `-104`、以及 `{ts ...}`/`{d ...}`/带引号或带日期时间串写入 DATE/TIME/TIMESTAMP 触发服务端 `<UNDEFINED>ConvertDATETIMEToTIMESTAMP+34^%qarfunc *day`（SQLCODE `-400`/`-146`）或 `-147` 的问题，按目标列类型统一解析绑定 `setTimestamp`/`setDate`/标准 TIME 字符串，非日期时间空串写 NULL；`ShellIrisHelper.cleanDefaultValue` 将 IRIS `COLUMN_DEF` 的 ObjectScript 内部表达式（`##class(%Library.PosixTime).CurrentTimeStamp(n)`、`+$h`、`$p($h,",",2)`）归一化为 `CURRENT_TIMESTAMP`/`CURRENT_DATE`/`CURRENT_TIME`，DATE 的 `$horolog` 天数默认值还原为公历日期字面量；`IrisRecord.getRecordData` 补充 `ShellRecordUtil.isUnresolvedDefaultExpression` 过滤，新建行预填的未求值默认表达式交由数据库 `DEFAULT` 求值。新增 `ShellIrisTemporalDefaultUnitTest`（4 项）与真库 `IrisTemporalInsertIntegrationTest`（2 项）全部通过，回归 `IrisClientIntegrationTest`（11 项）、`IrisDesignAndUiIntegrationTest`（11 项）全绿，`git diff --check` 为 0。
- [x] 新建/编辑存储过程报 `-51 An SQL statement expected, END found` 修复（2026-12-30，未提交）：IRIS `BEGIN...END` 块内必须至少包含一条可执行 SQL 语句，原默认模板与空白/纯注释过程体生成空块或纯注释块导致 IRIS 报 `-51`；`ShellProcedureTarget.newProcedureDefinition` IRIS 模板改为 `BEGIN SELECT 1; END`，`ShellIrisHelper.normalizeRoutineBody` 对空体、纯注释裸文本及空/纯注释 `BEGIN` 块统一回退为可执行过程体，`routineBodyFromMetadata` 空 `ROUTINE_DEFINITION` 回退体补充 `SELECT 1;` 并规避 `&sql(...)` 提取后的空块，`ShellIrisClient.showCreateProcedure`/`buildRoutineCreateSql` 过程分支显式传 `procedure=true`；`ShellIrisUtil.splitSqlBatches` 改用 `BEGIN`/`CASE` 块栈统计深度，修复过程体含 SQL `CASE...END` 表达式时深度提前归零导致例程在 `;` 处被拆碎的问题。新增 `ShellIrisRoutineBodyUnitTest`（3 项）与真库 `IrisProcedureBodyIntegrationTest`（3 项，含默认/空/注释体建过程与调用、裸 SQL 与 CASE 体副作用、回读后二次保存）全部通过，回归 `ShellDBRoutineDesignUiTest`（14 项）、`IrisClientIntegrationTest`（11 项）、`IrisObjectLifecycleSafetyIntegrationTest`（4 项）全绿。
- [x] IRIS 终端/视图记录/布尔列与 SQL 文件导入修复（2026-12-30，未提交）：IRIS 终端补齐 `use`/`show databases|dbs|schemas|tables` 标准命令；视图树的 `selectViewsSimple` 改为复用完整视图查询保留 `IS_UPDATABLE`，修复可更新视图记录页保存/新增按钮消失；`BooleanTextFiled` 新增可选 1/0 数字风格（默认仍 true/false），仅 IRIS BIT/BOOLEAN 列启用；SQL 文件导出修复 `java.sql.Time`/`java.sql.Date` 字面量为 `HH:mm:ss`/`yyyy-MM-dd`，运行处理器在批量 INSERT 失败后不再跳过后续 DDL。`IrisTerminalIntegrationTest`、`IrisDesignAndUiIntegrationTest`（含 u11/u12/u13）、`IrisDataWorkflowIntegrationTest`（含 w05/w11）、`JdbcColumnTypeTest` 与 fx-base 相关布尔控件测试全部通过。

### 2.13 TDengine 专用协议接入验证（2026-12-31）

- [x] TDengine 走独立专用协议而非通用 JDBC：`base-common` 新增 `TdengineSqlDialect`/`SqlDatabase.TDENGINE`/`SqlLexicalProfile.TDENGINE`/`SqlDialects`，fx-base/fx-db 接入 `DBDialect.TDENGINE` 及 URL/工具映射；`drivers.json` 的 `taos-jdbcdriver` 改为 `standard`（驱动 `com.taosdata.jdbc.ws.WebSocketDriver`、URL `jdbc:TAOS-WS://{host}:{port}/{database}`、默认端口 6041、`3.10.1@dist`），从 `JdbcCompatManifestTest` 的通用 JDBC 模板迁移；`JdbcCompatLiveTest` 删除 tdengine 兼容用例；`QaDefaults` 增 TDENGINE/TAOS。
- [x] `cn.oyzh.easyshell.tdengine` 全套专用包与跨包集成点：对象/客户端/连接管理/树/标签/表设计（普通表字段、超级表 TAG 与索引）/记录/查询/补全/数据导入导出/转储/传输/终端/LLM 工具（`llm/tdengine_tool.txt`）/连接新增修改控制器与 6 个 FXML/`TDengineSVGGlyph`（纯 path）/8 语言 6 个新键；旧局部实现保留整段注释，未写入通用 JDBC。
- [x] 真库语义与缺陷修复：`selectTables`/`selectStables` 遍历 ResultSet 时嵌套查询改为先收集关闭再补取 DDL/字段，超级表元数据改查 `information_schema.ins_stables`（`stable_name, table_comment`）；`TdengineDdlUtil.addIndexDefinition` 不再强转 `DBColumn`；`ShellTdengineClient.selectIndexDefinition` 补全索引列名；`rebuildIndex` 适配“同一 TAG 仅一个索引”（先 drop 再建，失败按旧定义恢复并抛 `ShellException`）；JDBC 3.10.1/3.6.0 返回 VARCHAR 为 `byte[]` 时 `ShellTdengineDataUtil` 统一 UTF-8 解码；`ShellRecordTargets` 将超级表记录页设为只读（数据由子表维护）；查询提示移除视图分支；`ShellTdengineTableColumnExtraController` 仅保留 TAG 开关语义。
- [x] 服务端/驱动版本对齐：3.10.1 驱动要求服务端 >= 3.3.6.0，实测 3.3.3.0 连接报 `ERROR (0x2321)`；`docker/tdengine/docker-compose.yml` 与 `docker.txt` 镜像升级到 `tdengine/tdengine:3.3.6.0`；修复 `docker/tdengine/init.sql` 的 `CREATE DATABASE ... DAYS 1` 语法错误为 `KEEP 365 DURATION 10`；真库测试统一改用 `3.10.1` 驱动并通过。
- [x] 克隆表改为业务层副本（2026-12-31）：`cloneTable` 按 `SHOW CREATE` 定义仅替换对象名生成副本（保留编码/压缩/注释/标签定义），普通表与子表按需用 `INSERT INTO ... SELECT` 复制数据并跳过 TAG 列，超级表包含数据时连同子表、标签值与数据一并复制并重建索引（跳过 TDengine 自动首 TAG 索引避免重复冲突），失败按逆序清理已创建对象；恢复 TDengine 克隆表菜单入口，补充 `TdengineProtocolIntegrationTest#cloneTableWorkflow` 与 DDL 改名断言（架构 8/8、协议 6/6、UI 9/9 PASS）。
- [x] 重命名表改为业务层原地迁移（2026-12-31）：`renameTable` 复用克隆流程创建目标表/超级表并复制结构、数据、子表与索引，成功后删除源对象，删除前失败则清理新对象保留源表；恢复 TDengine 重命名表菜单入口，补充 `TdengineProtocolIntegrationTest#renameTableWorkflow`（普通表、超级表及子表重命名）。
- [x] 索引克隆恢复支持（2026-12-31）：撤销 `supportCloneIndex`/`tdengineCloneIndexMessage` 对 TDengine 的隐藏与拦截，恢复索引树克隆入口；因同一 TAG 列只允许一个索引，`ShellIndexTarget.cloneIndex` 对 TDengine 保留原索引，将同定义索引落到同一超级表按声明顺序找到的第一个空闲标签列（无空闲标签列时执行 DDL 前明确报错）；更新 `ShellIndexSharedTest#tdengineIndexCloneKeepsSourceAndUsesFreeTagColumn`/`tdengineIndexCloneRejectedWhenNoFreeTagColumn` 与 `TdengineUiIntegrationTest#indexCloneEntryKeepsSourceAndUsesFreeTagColumnForTdengine` 真库验证。
- [x] 真库/GUI/矩阵回归：TDengine 专属 4 测试类 30/30 PASS（架构 8、协议 5、数据工作流 8、真实 JavaFX GUI 9）；共享守卫 16 类 135/135 PASS（i18n 12、驱动 19、连接引导 6、连接表单 7、树架构 36、查询索引作用域 7 等）；动态矩阵 `RecordMatrixTest`/`TableDesignMatrixTest`/`TerminalProtocolMatrixTest` 3/3 PASS；静态方言矩阵 7 类 19/19 PASS。
- [x] 测试环境与清理：容器 `easyshell-tdengine`（127.0.0.1:16041，root/taosdata）测后仅保留系统库与 `demo`（`object_test` 6 行、`complex_types` 1 行），测试库全部删除；全部改动已提交并推送。

### 2.13 CrateDB 专用协议接入验证（2026-12-31）

- [x] CrateDB 走独立专用协议：`ShellPrototype.CRATEDB`（值 `"CrateDB"`）、`base-common` `CrateDbSqlDialect` / `SqlDatabase.CRATEDB` / `SqlDialects` / `SqlLexicalProfile`、fx-base `DBDialect.CRATEDB(false, true, SINGLE, SCHEMA, false)` 及驱动/索引/外键策略/列工具映射、`cn.oyzh.easyshell.cratedb` 全套专用包（连接配置/辅助/连接管理器/`ShellCrateDBClient`/`ShellCrateDBLLMTools`/DDL 生成器/对象/数据导入导出转储传输运行 SQL 文件/树/页签/表与视图设计/表选项/生成列/查询/终端/LLM 工具模板 `llm/cratedb_tool.txt`），未写入通用 JDBC 兼容模板。图标 `CrateDBSVGGlyph` + 纯 `<path>` `fx-plus/src/main/resources/fx-svg/database/crateDB.svg`。
- [x] 驱动与 i18n：`driver/drivers.json` 新增 `cratedb-jdbc`（`io.crate:crate-jdbc-standalone:2.9.0`，`io.crate.client.jdbc.CrateDriver`，`jdbc:crate://{host}:{port}`，默认端口 5432，`standard`，不在 `templates`）；8 个语言包同步 `shell.cratedb.*` 文案。
- [x] 方言边界实测固化：支持类型/CHECK/复合主键/生成列；无外键/UNIQUE/自增/TIME 列；索引只能内联于 `CREATE TABLE`（FULLTEXT/PLAIN + analyzer），不支持独立 `CREATE/DROP INDEX`、`ALTER COLUMN TYPE`、`ALTER VIEW`、`TRUNCATE TABLE`；写后需 `REFRESH TABLE`（`insertRecord`/`updateRecord`/`deleteRecord`/`clearTable`/`insertBatch` 已处理）；`CLUSTERED BY`/`PARTITIONED BY` 列须在主键内；`column_policy` 默认 `strict`。
- [x] 真库测试暴露并修复的缺陷：`selectVersion` 二次读取缓存泛型推断为 `char[]` 导致 ClassCastException 并弹模态框卡死；`selectColumns` 过滤 `information_schema.columns` 中动态 OBJECT 嵌套子列（`column_name = column_details['name']`）；`CrateDBColumn.copy` 保留 `ARRAY(TEXT)`/`OBJECT(DYNAMIC)` 参数化类型（不再被 `normalizeType` 截断）；`ShellCrateDBDataTransportHandler` 建表前替换源 schema 限定到目标 schema；`insertBatch` 提交后按目标表 `REFRESH TABLE`。
- [x] Docker 环境交付：`docker/cratedb/`（`docker-compose.yml`、`docker.txt`、`README.md`、`init.sql`），容器 `easyshell-cratedb`（`crate:latest` 实测 6.5.4），端口 `15436:5432` / `14200:4200`；`init.sql` 经 `crash` 在真容器连续执行两遍全部 OK，覆盖 `demo.object_test`、`demo.complex_types`（21 列全类型 + 生成列）、两个视图、FULLTEXT/PLAIN 索引与 CHECK 约束；已写入 `docker/README.md`、`docs/regression-runbook.md` 与本 skill。
- [x] 真库回归：`CrateDbProtocolIntegrationTest` 7、`CrateDbLLMToolsIntegrationTest` 5、`CrateDbDesignAndUiIntegrationTest` 6、`CrateDbDataWorkflowIntegrationTest` 5、`CrateDBInitScriptIntegrationTest` 1、真实 JavaFX `CrateDbUiIntegrationTest` 10，合计 34/34 PASS；UI 覆盖主页版本、作用域树与同名表跨 schema 隔离、表设计（列/索引/检查/表选项保存回读/生成列）、视图设计（隐藏注释与空白高级页签）、记录 CRUD 与复杂数组/对象写回、查询执行与结果主键更新、终端标准命令、索引设计保存/重建/改名/新建。
- [x] 共享守卫与入口测试通过（`QueryIndexScopeTest`、`ShellAddConnectGuidFxmlTest`、`ShellDriverFxmlTest`、`I18nResourceIntegrityTest` 等，硬编码计数已同步 CrateDB）；三仓改动保持未 commit / 未 push。

### 2.13 QuestDB 专用协议接入验证（2026-12-31）

- [x] QuestDB 走独立专用协议：`base-common` 新增 `SqlDatabase.QUESTDB` / `SqlLexicalProfile.QUESTDB` / `QuestdbSqlDialect`；fx-db 新增 `DBDialect.QUESTDB(true, false, SINGLE, DATABASE, false)` 与 `JdbcDriverUtil`、`DBUtil`、`DBColumnUtil`、`DBDataUtil`、`DBBaseSqlParser` 分支；`cn.oyzh.easyshell.questdb` 全套专用包（`ShellQuestdbClient`/`ShellQuestdbConnManager`/`ShellQuestdbLLMTools`/对象/DDL 生成器/查询/补全/数据工作流/树/Tab/终端/连接页/FXML/`questdb_tool.txt`），`questdb-jdbc` 驱动 `42.7.15` 标记为 `standard` 且不进通用 JDBC 模板；图标 `QuestDBSVGGlyph`（纯 `<path>` `QuestDB.svg`）。未写入通用 JDBC 兼容路径。
- [x] 真库实测缺陷修复：`QuestdbDdlUtil.tableSuffix` 关闭 WAL 时显式输出 `BYPASS WAL`（QuestDB 10.4 默认 `cairo.wal.enabled.default=true`，否则分区表仍建为 WAL 表）；`ShellQuestdbDataUtil.literal(value, column)` 对 DECIMAL/NUMERIC 列输出 `CAST('值' AS DECIMAL(p,s))`，修复裸小数字面量被解析为 DOUBLE 写 DECIMAL 列报 `inconvertible types: DOUBLE -> DECIMAL` 及 `DECIMAL = STRING` 无匹配运算符的问题，覆盖导入/转储/传输/查询导出/记录页 SQL。
- [x] 能力边界与行为记录：不支持主键/唯一/检查/外键、触发器、例程、序列、表列注释、生成列、自增列、默认值、行级 DELETE、视图更新与 `RENAME VIEW`；`SET TYPE WAL/BYPASS WAL` 为延迟转换（重启或表重开后生效）；`TTL n DAYS` 归一化回读为 `1 WEEK`；`UPDATE` 返回候选行数；无主键记录页按全部原值条件更新。以上均写入 `docs/questdb/requirements-and-design.md`、QA 矩阵 SKIP 单元格与 `docs/regression-runbook.md`。
- [x] 测试覆盖：新增 `QuestdbClientIntegrationTest`（4）、`QuestdbDataWorkflowIntegrationTest`（8，含全格式导出/导入往返、导入错误停止/继续、转储重复恢复、跨实例表/视图传输与同连接拒绝、混合 SQL 文件）、`QuestdbQueryAndUiIntegrationTest`（2，真实 JavaFX 树/查询目标/终端与补全索引生命周期）、`QuestdbIntegrationArchitectureTest`（9，含 `BYPASS WAL` 与 DECIMAL `CAST` 回归断言）、`QuestdbQaMatrixTest`（HTML/矩阵报告：28 PASS / 0 FAIL / 7 SKIP，SKIP 均为数据库能力限制）；共享守卫与静态方言/UI 矩阵回归通过。
- [x] 提交前质量门禁：三仓 `git diff --check` 退出码 0；新增主代码无 `var`、无代码内全限定类名、无 `printStackTrace()`/`System.out`、无硬编码中文文案（i18n 8 语言同步且 `I18nResourceIntegrityTest` 通过）；`@Override` 方法无 Javadoc；`mvn -o -q compile` 通过；`tools/dbclient-param-audit.py --raw-ddl` 无业务层手写 DDL。

### 2.14 FX 组件属性 UI 线程安全同参方法规范审查（2027-01-01）

- [x] `AGENTS.md` 第 16 条与“活动代码质量扫描”补充规则：Java 代码（非 FXML）操作 FX 组件属性优先使用 `fx-plus` 的 UI 线程安全同参方法，缺少时先在 `fx-plus` 补齐。
- [x] `fx-base/fx-plus` 补充安全方法：`TextAdapter`（`text`/`graphic`/`promptText`/`editable`/`textFill`/`wrapText`）、`StateAdapter`（`disable(boolean)`/`visible`/`managed`/`focusTraversable`/`mouseTransparent`/`background`/`cursor`）、`TipAdapter`（`tipText`/`tipKeyCombination`/线程安全 `setTipText`）、`NodeAdapter`（`onAction`/`onContextMenuRequested`）、`LayoutAdapter`（`padding`），以及 `FXComboBox`/`FXTab`/`FXMenuItem`/`FXTableCell`/`FXHBox`/`FXVBox`/`FXTableColumn`/`FXListView`/`FXSplitPane`/`FXButton`/`FXViaFolder` 等组件同参安全方法。
- [x] `easyshell` 批量替换业务代码中对 FX 组件的直接 setter 调用为对应安全方法（含 `text`/`progress`/`selected`/`disable`/`visible`/`managed`/`tipText`/`cursor`/`spacing`/`padding`/`graphic`/`closable`/`accelerator`/`converter` 等）。
- [x] 质量门禁：`fx-plus` 完整重编译安装、`easyshell` `mvn -o -q -DskipTests test-compile` 通过；`ShellDBFxmlBindingTest`、`ShellDataDBTextFieldTest` 定向测试通过；改动 Java 文件统一 LF 且 `git diff --check` 无实际空白错误；当前保持未提交状态。

### 2.15 CockroachDB 专用协议接入验证（2027-01-01）

- [x] CockroachDB 走独立专用协议而非通用 JDBC：`ShellPrototype.COCKROACHDB`、`base-common` 新增 `SqlDatabase.COCKROACHDB` / `SqlLexicalProfile.COCKROACHDB` / `CockroachDbSqlDialect` 并在 `SqlDialects` 注册；fx-db 接入 `DBDialect.COCKROACHDB(true, true, DATABASE_SCHEMA, SCHEMA, false)`、`DBUtil`/`DBDataUtil`/`DBColumnUtil`/`DBBaseSqlParser`/`DBDruidSqlParser`、自增/索引方法/外键策略下拉框与 `JdbcDriverUtil`（含 `crdb` 别名）；`cn.oyzh.easyshell.cockroachdb` 全套专用包、连接控制器/FXML、数据工作流、查询/终端/树/页签、LLM 工具 `llm/cockroachdb_tool.txt`、8 语言 i18n；图标 `CockroachDBSVGGlyph` + `fx-svg/database/cockroachdb.svg`。`drivers.json` 的 `cockroachdb-jdbc`（`org.postgresql:postgresql:42.7.15`，`org.postgresql.Driver`，默认端口 26257）为 `standard`，不在通用 JDBC 模板中。
- [x] Docker 与初始化：`docker/cockroachdb/`（`docker-compose.yml`、`docker.txt`、`README.md`、`init.sql`），容器 `easyshell-cockroachdb`（`cockroachdb/cockroach:latest-v25.4` 实测 v25.4.24，26257/18080，insecure root，库 defaultdb，卷 `easyshell-cockroachdb-data`）；`init.sql` 可重复执行，覆盖 `demo.t_item`、`demo.t_parent`、`demo.t_item_tag`、`demo.t_no_pk`、`demo.complex_types`、枚举类型、序列、索引（含部分索引）、视图、函数与过程，真容器连续两遍 exit 0；已更新 `docker/README.md`。
- [x] 真库实测修复：`isSupportFeature` 仅 CHECK 返回 true 并覆写 `isSupportTriggerFeature()` 返回 false；`selectIndexes` 回填 `dbName`/`schema`；`pg_am` `prefix`→BTREE、`inverted`→INVERTED，生成器与 `showCreateTable` 输出 `CREATE INVERTED INDEX`（不带 `USING`）；`truncateTable` 改用 `TRUNCATE TABLE` 后按 `pg_attribute.attidentity IN ('a','d')` 显式 `SETVAL(PG_GET_SERIAL_SEQUENCE(?, ?), 1, false)` 重置；`executeSqlRaw(name, sql)` 非空 `name` 使用 `connection(name)` 修复 raw SQL search_path；`DBIndexMethodComboBox` 对 COCKROACHDB 仅保留 `""`/`BTREE`；连接表单默认 26257/root/defaultdb；`cockroachdb_tool.txt` 移除触发器创建指导；清理旧注释。
- [x] 简单视图可编辑：CockroachDB 视图不可直接 DML，新增 `CockroachDBSqlUtil` 解析 `view_definition`（兼容三段式表名/模式前缀投影/别名/WHERE）与 `CockroachDBViewUpdateMapping`，仅单基表单非生成主键映射可编辑；`ShellCockroachDBViewTreeItem` 应用映射并改写增改删、生成列/表达式列只读，聚合/连接/子查询/复合主键视图只读；`CockroachDBSqlUtilTest` 7/7、契约映射测试 PASS、真实 GUI 视图记录增改删 PASS。
- [x] 序列禁用循环：真库确认 CRDB v25.4.24 `CREATE/ALTER SEQUENCE ... CYCLE` 报 `unimplemented: CYCLE option is not supported`，`NO CYCLE`/省略可执行；`ShellCockroachDBSchemaTreeItem.supportsSequenceField(CYCLE)` 返回 false 禁用设计页循环复选框，创建/修改生成器不输出 CYCLE，客户端元数据固定 `cycle=false` 且 `showCreateSequence` 不含 CYCLE；新增 `CockroachDBSequenceSqlGeneratorTest` 2/2，契约用例覆盖旧 `cycle=true` 对象创建与回读，GUI 用例验证循环/顺序复选框禁用、修改保存成功且无 CYCLE（契约 19/19、GUI 8/8）。
- [x] 运行 SQL 文件/转储修复：`CockroachDBDumpRunSqlFileTest` 3/3 通过，覆盖同库跨模式、跨库（独立目标库 + `test2` 模式）与真实 `demo` 模式跨库恢复；恢复枚举类型、命名序列默认值、身份列、生成列、无主键表、视图/函数/过程并验证继续写入；`selectSequences` 仅排除身份列内部序列（`ATTIDENTITY IN ('a','d')`），保留克隆表归属列的普通序列；转储头新增 `Source Database`，运行 SQL 文件与数据传输入口通过 `replaceDatabase` 先重写跨库三段式限定再重写模式限定（含 REGCLASS 字面量），修复视图/过程体 `unknown schema`；同时保留 `DROP TYPE/DOMAIN ... CASCADE` 修复、`information_schema.views.view_definition` 视图定义读取、身份列 `DEFAULT`+`IDENTITY` 冲突修复、命名序列 `nextval` 不转伪 `SERIAL`、隐藏 `rowid` 主键过滤、目标库/模式自动创建；DataTransport/DataImportExport CockroachDB 矩阵回归 14 PASS / 23 PASS+2 SKIP。
- [x] 真库回归：`CockroachDBClientContractIntegrationTest` 19/19（含序列禁用循环与简单视图映射）、`CockroachDBRecordLiveTest` 57 PASS/0 FAIL/2 SKIP、`CockroachDBProcedureParamModeSqlTest` PASS、`CockroachDBLLMToolsIntegrationTest` 5/5、`CockroachDBProtocolArchitectureTest` 8/8、真实 JavaFX `CockroachDBUiIntegrationTest` 8/8（含序列设计禁用循环）；QA live 矩阵 `JdbcProtocolMatrixTest#cockroachdbProtocol` 9 PASS、`DataExtremeLiveMatrixTest#cockroachdbExtremeData` 11 PASS、`DataImportExportLiveMatrixTest#cockroachdbImportExport` 23 PASS/2 SKIP、`DataTransportLiveMatrixTest#cockroachdbTransport` 14 PASS、`TableClearTruncateMatrixTest#cockroachdbClearTruncate` 7 PASS。
- [x] 共享守卫与收尾：`ShellAddConnectGuidFxmlTest`（卡 54→55、DATABASE 28→29、加入 `cockroachdb`）、`QueryIndexScopeTest`（26→27）、`ShellDriverFxmlTest`（proxy 78→80、jump 56→58）、`I18nResourceIntegrityTest` 等通过；新增 Java 文件样式审计 author/since/blank/fqref/override-doc/param 为 0，`@since` 统一 `2027-01-01`；文档 `docs/cockroachdb/requirements-and-design.md`、`docs/regression-runbook.md`、`docs/review-and-todo-checklist.md` 与 skill 已更新；容器已清理 `probe_db`，defaultdb 仅保留 `demo` 与系统模式；三仓改动保持未 commit / 未 push。

### 2.16 Tendis 专用协议接入验证（2027-01-01）

- [x] Tendis 以独立协议接入并复用 Redis RESP2 客户端栈：新增 `ShellPrototype.TENDIS`（值 `"Tendis"`）、`isTendisType()` 及 `cn.oyzh.easyshell.{tendis,controller/tendis,controller/connect/tendis,tabs/tendis,trees/tendis,terminal/tendis,query/tendis,data/tendis,dto/tendis,domain/tendis,event/tendis,exception/tendis,filter/tendis,fx/tendis,fx/svg/glyph/tendis,popups/tendis,store/tendis,util/tendis}` 全套实现（共 186 个 Java 文件），连接向导、连接树、Tab、LLM 工具/提示词、驱动清单、连接筛选与 SSL/外部类型映射同步接线。
- [x] Tendis 2.8 协议差异适配：连接配置使用 `serverDefaultProtocol()` 跳过 `HELLO` 仅 `AUTH`；版本比较改为语义化三段解析并剥离 `-rocksdb-v8.5.3` 后缀；`ROLE` 不支持时回退 `INFO replication`；`COMMAND INFO` 无参发送 `COMMAND` 获取全量信息；`COMMAND LIST` 不可用时回退 `commandInfo()`；`MEMORY USAGE` 不支持时返回 `null` 并在键信息显示 `N/A`；`tendis_commands.json` 校正 `COMMAND INFO/COUNT`、`PF*` 可用版本并将 `MOVE` 标记为不可用，右键菜单与能力门控隐藏 `MOVE/COPY`。
- [x] 图标与界面资源：fx-plus `TendisSVGGlyph` 指向 `/fx-svg/protol/Tendis.svg` 并重新安装 `fx-plus 1.3.8`；新增 47 个 Tendis FXML（连接表单、主标签、首页、服务端监控子页、键/数据类型页、查询页、终端页、弹窗）；8 个语言包各新增 150 个 `shell.tendis.*` 键；`ShellTendisFxmlTest` 全部 FXML 加载与 `fx:id` 注入、图标渲染及真实首页数据绑定通过。
- [x] LLM 与驱动配置：`ShellTendisLLMTools` 8 个 `@Tool` 工具统一 `tendis_*` 命名，`llm/tendis_tool.txt` 覆盖全部工具（含 `tendis_execute_command_in_database`），`internal_protocols.txt`、`drivers.json`（`redis.clients:jedis:8.1.0`）同步登记；About 依赖页复用既有 Redis/Jedis 条目不重复声明。
- [x] Docker 环境与样例数据：新增 `docker/tendis/`（`docker-compose.yml`、`example/tendis-example-compose.yml`、`README.md`、`sample-data.txt`、`seed.py`），镜像 `tencentdbforkv/tendisplus:latest`（amd64，端口 `16381->51002`，`CLUSTER=no`、`REDIS_PASSWORD=123456`）；`seed.py` 仅用 Python 标准库经 RESP2 写入并逐项校验 `easyshell:sample:*`（db0/db1 隔离、TTL、UTF-8），真实例复跑幂等通过；已更新 `docker/README.md` 与 `docs/regression-runbook.md`。
- [x] 真实环境与矩阵回归：真实 TendisPlus `v2.8.0-rocksdb-v8.5.3`（Windows Docker 主机 + Mac `127.0.0.1:16381` TCP 转发）上 `TendisProtocolMatrixTest` 9/9、`TendisFullMatrixTest` 21/21、`TendisUiBusinessMatrixTest` 8/8、`ShellTendisFxmlTest` 11/11 PASS；共享矩阵 Tendis 场景经典案例 5/5、数据流转 5/5、终端冒烟 3/3、UI 业务 2/2 PASS；最终定向回归批次 180 项 0 失败 7 跳过（均为其它协议端点不可达或 live LLM 未开启的既有场景）。
- [x] 提交前审查与门禁：`ShellViewFactory` 仅保留 Tendis 新增方法（还原批量日志替换噪声）、移除 About 重复依赖、Tendis 新文件 `@since` 统一 `2027-01-01`、消除全限定类名、活动代码无 `printStackTrace()/System.out/var/硬编码中文`；`git diff --check` 退出码 0，新增文件无 CRLF/行尾空白。

### 2.17 Apache Hive 专用协议接入验证（2027-01-01）

- [x] Hive 走独立专用协议而非通用 JDBC：`base-common` `HiveSqlDialect`/`SqlDatabase.HIVE`/`SqlLexicalProfile.HIVE`/`SqlDialects`，fx-base/fx-db `DBDialect.HIVE`（支持库、不支持 schema、按库连接）、URL 推断与标识符/列/数据工具映射，`ShellPrototype.HIVE` 与 `ShellConnect.isHiveType`；`drivers.json` 的 `hive-jdbc`（`org.apache.hive:hive-jdbc:4.0.1@standalone`、`org.apache.hive.jdbc.HiveDriver`、`jdbc:hive2://{host}:{port}/{database}`、默认端口 10000）为 `standard` 且不在通用 JDBC `templates`；`ShellJdbcDriverContext.SUPPORTED_TYPES` 补 `"HIVE"`。
- [x] 新增 `HiveSVGGlyph`（fx-plus）与纯 `<path>` `/fx-svg/database/hive.svg`；`cn.oyzh.easyshell.hive`、`util/hive`、`query/hive`、`terminal/hive`、`data/hive`、`controller/connect/hive`、`trees/hive`、`tabs/hive`、`HiveDataAdapter` 全套专用包，`llm/hive_tool.txt` 与能力清单、8 语言 `shell.hive.*` 键同步；集中入口/状态/树/查询/终端/数据适配器/能力注册表/记录工厂等接线完整。
- [x] Docker 环境交付：`docker/hive/docker-compose.yml`、`docker/hive/docker.txt`、`docker/hive/init.sql`（容器 `easyshell-hive`，镜像 `apache/hive:4.0.1`，`10000:10000`/`10002:10002`，卷 `easyshell-hive-data`，账号 `hive` 空密码，库 `default`；初始化 `object_test`/`trigger_target`/`complex_types`/`partitioned_events` 与 4 视图，覆盖 ORC/PARQUET/TEXTFILE 和静态分区）；本地开发驱动 `hive-jdbc-remote-4.0.1` 补 `meta.json`；写入 `docker/README.md`、`docs/hive/requirements-and-design.md`、`docs/regression-runbook.md`、`skills/database-integration-testing` 与 checklist。
- [x] 真库缺陷修复：`selectTable`/`selectView` 非 full 加载详情；`DESCRIBE FORMATTED` 分区段与同行双列默认值解析；分页 SQL 追加基础列 `ORDER BY` 保证稳定；`insertBatch` 去尾分号；表/视图已有记录只读，查询结果完整字段单表/简单单表投影视图支持追加记录（部分列/连接/聚合/复杂视图不可追加，`UPDATE`/`DELETE` 抛异常）；简单单表投影视图（通配/显式列/别名）经 `ShellHiveViewUtil` + `HiveViewUpdateMapping` 映射到基表追加记录，聚合/连接/子查询/计算列等复杂视图只读；`ShellRecordTargets` 补 HIVE 记录工厂修复查询页新增记录空指针；表选项 `fx:id=location` 改名 `storageLocation`、`FXCheckBox` 改 `prefHeight`；单表 dump 补 `DROP TABLE IF EXISTS`；跨库传输清空目标表 LOCATION、视图定义按边界重写来源库限定符；字段扩展面板新增「分区列」并限制已有列只读展示。
- [x] 真库/GUI/矩阵回归：`HiveInitScriptIntegrationTest`（通过查询链路重复执行 init.sql，验证幂等、对象/分区/视图/行数，含 `SELECT * FROM complex_types` 查询结果可追加）、`HiveClientIntegrationTest`（含简单/别名视图查询结果追加、部分列/复杂视图查询不可追加）、`HiveIntegrationArchitectureTest` 6/6、`HiveGuiIntegrationTest` 6/6（真实 JavaFX 树/菜单/记录只读与追加/查询目标/终端/补全索引 + 6 个 Hive 专用 FXML 与 4 个共享 FXML + 连接页默认值与 getHost + 表选项/字段扩展面板）、`HiveQaMatrixTest` 39 PASS / 0 FAIL / 8 SKIP（SKIP 为 Hive 能力边界）、`HiveDataWorkflowIntegrationTest` 4 方法（适配器元数据、查询/表导出与 CSV/JSON 导入往返、dump/runSqlFile、跨库表/视图传输）均 PASS；共享守卫 `I18nResourceIntegrityTest`、`JdbcCompatManifestTest`、`ShellAddConnectGuidFxmlTest`、`ShellDriverFxmlTest` 通过。
- [x] 改动保持未 commit / 未 push；测后清理临时日志与测试表，`git diff --check` 与最终编译/定向测试记录见 `docs/regression-runbook.md`。
- [x] Hive 运行 SQL 文件 / SHOW CREATE 默认约束重放修复（2027-01-01，未提交）：Hive 4.0.1 `SHOW CREATE TABLE` 会在无分号的 `CREATE [EXTERNAL] TABLE ... TBLPROPERTIES (...)` 后追加多条不可重放的 `ALTER TABLE ... CHANGE COLUMN ... CONSTRAINT  DEFAULT ... ENABLE NOVALIDATE RELY;`，转储后按分号切分会把 CREATE 与首个 ALTER 粘成一条，且 `CONSTRAINT  DEFAULT` 语法本身被 Hive parser 拒绝；另带 DEFAULT 的翻译表为 `CREATE EXTERNAL TABLE`，Hive 禁止 External 表默认约束，直接重放 `ALTER ... CHANGE COLUMN ... DEFAULT` 同样受限。`HiveDdlUtil` 新增 `parseDefaultExpressionsFromShowCreate`、`normalizeShowCreateTable`、`normalizeShowCreateStatements`，在 `ShellHiveClient.showCreate` 与 `ShellHiveDataRunSqlFileHandler` 中把默认约束 ALTER 剥离并把原始默认表达式内联回 CREATE 列定义（COMMENT 前），存在默认约束时将翻译的 EXTERNAL 还原为 `CREATE TABLE`，输出单条仅一个分号的 DDL；历史坏 dump 语句在解析后合并 CREATE/粘连 ALTER/孤立默认约束 ALTER，兼容旧文件直接重放。新增 `HiveDdlUtilTest`（4）、`HiveClientIntegrationTest#showCreateTableNormalizesDefaultsForReplay`、`HiveDataWorkflowIntegrationTest#dumpAndRunSqlFileWithDefaults` 均 PASS；非 GUI 全量定向回归 32/32 PASS（QA 矩阵 39 PASS / 0 FAIL / 8 SKIP），`HiveGuiIntegrationTest` 6/6 PASS，`git diff --check` 0 错误；详见 `docs/regression-runbook.md`。
- [x] Hive 复杂类型 INSERT 字面量修复（2027-01-01，未提交）：运行 dump 到 `complex_types` 报 `Expected 18 columns ... select produces 1 columns. Error encountered near token '1.5'`，根因是 Hive 4 `INSERT ... VALUES` 中 `named_struct` 的 FLOAT/DOUBLE 字段使用裸数值会被错误解析，空 `map()` 又会推断为 `map<string,string>` 导致与强类型 MAP 列不匹配；`ShellHiveDataUtil.literalToken` 对复杂字面量内 FLOAT/DOUBLE 统一输出 `CAST(x AS FLOAT/DOUBLE)`，整数经 `numberLiteral` 校验，`arrayLiteral`/`mapLiteral` 对空容器按完整类型输出 `CAST(array() AS ...)`/`CAST(map() AS ...)`。新增真库 `HiveDataWorkflowIntegrationTest#dumpAndRunSqlFileWithComplexTypes`（ARRAY/MAP/STRUCT DOUBLE、正负浮点、空 MAP、缺失复杂列，断言 CAST 字面量并转储重放恢复）PASS；非 GUI 定向回归 33/33 PASS（QA 矩阵 39 PASS / 0 FAIL / 8 SKIP），`HiveGuiIntegrationTest` 6/6 PASS；详见 `docs/regression-runbook.md`。
- [x] Hive 表传输含 DEFAULT 表的 EXTERNAL/DEFAULT 冲突修复（2027-01-01，未提交）：传输 `object_test` 到 `test4` 报 `Constraints are disallowed with External tables. Only RELY is allowed`，根因是 Hive 4 将托管表元数据翻译为 `EXTERNAL_TABLE`（`TRANSLATED_TO_EXTERNAL`），传输沿用源表 `isExternal()` 生成 `CREATE EXTERNAL TABLE`，而 Hive 禁止 External 表携带 DEFAULT 约束。`HiveDdlUtil.createTableSql` 检测到 external 且存在非空默认值列时自动生成托管 `CREATE TABLE`，并移除 `TRANSLATED_TO_EXTERNAL`/`external.table.purge` 翻译属性；新增 `HiveDdlUtilTest#createTableDowngradesTranslatedExternalWithDefaults`，扩展 `HiveDataWorkflowIntegrationTest#transportTablesAndViews` 覆盖含 DEFAULT/ARRAY 的统一传输与默认值校验，均 PASS；非 GUI 34/34 PASS（QA 矩阵 39 PASS / 0 FAIL / 8 SKIP），`HiveGuiIntegrationTest` 6/6 PASS；详见 `docs/regression-runbook.md`。
- [x] Hive CSV 导入空字段修复（2027-01-01，未提交）：导入 CSV 报 `Invalid decimal value:`，根因是空字段以空字符串传入非字符类型列，`decimalLiteral` 对空串做 `new BigDecimal("")` 抛错，DATE/TIMESTAMP 也会生成空字面量；`ShellHiveDataUtil.literal` 对非 STRING/VARCHAR/CHAR 类型的空白字符串统一返回 `NULL`（字符串列保留空串），`decimalLiteral` 增加空串守卫，`isNullComplexValue` 将空白字符串视为复杂类型空值并在插入时省略。新增真库 `HiveDataWorkflowIntegrationTest#importCsvWithEmptyTypedValues` 覆盖空 DECIMAL/DATE/TIMESTAMP/ARRAY、空字符串列及正常 DECIMAL 回读，PASS；非 GUI 定向回归 35/35 PASS（QA 矩阵 39 PASS / 0 FAIL / 8 SKIP），`HiveGuiIntegrationTest` 6/6 PASS；详见 `docs/regression-runbook.md`。

### 2.18 Garnet 专用协议接入验证（2027-01-02）

- [x] Garnet 以独立协议接入并复用 Redis RESP2/RESP3 客户端栈：新增 `ShellPrototype.GARNET`（值 `"Garnet"`）、`isGarnetType()` 及 `cn.oyzh.easyshell.{garnet,controller/garnet,controller/connect/garnet,tabs/garnet,trees/garnet,terminal/garnet,query/garnet,data/garnet,dto/garnet,domain/garnet,event/garnet,exception/garnet,filter/garnet,fx/garnet,popups/garnet,store/garnet,util/garnet}` 全套实现（新增 235 个文件，含 181 个 Java 文件与 47 个 FXML），连接向导、连接树、Tab、LLM 工具/提示词、驱动清单、连接筛选、SSL/外部类型映射与 8 个语言包各 150 个 `shell.garnet.*` 键同步接线。
- [x] Garnet 2.2.15 协议差异适配：`INFO server` 同时提供 `garnet_version` 与 `redis_version`，界面展示 Garnet 版本（2.2.15），命令门控使用 Redis 兼容版本（7.4.3）；`used_memory` 缺失时回退 `total_main_store_size`→`proc_private_memory_size`→`used_memory_rss`→`proc_physical_memory_size`，`used_memory_human` 按字节格式化；`keyspace_hits/misses` 回退 `total_found/total_notfound`，网络指标回退 `instantaneous_net_input_KBps/output_KBps`；`databases()` 改为读取 `CONFIG GET databases`（16 库）并对集群/哨兵/失败回退 1；`COMMAND/COMMAND INFO/COMMAND DOCS` 大写命令名统一规范化为小写；`COMMAND LIST` 不可用时回退 `commandInfo()`；`INFO cpu/errorstats` 缺失容错；`ROLE` 正常返回 master 并保留 INFO replication 回退。
- [x] 命令能力与 UI 门控：`garnet_commands.json` 以 `redis_commands.json` 335 条为基底按真实 Garnet `COMMAND` 表校正，255 条保留可用版本、80 条（Stream/JSON 模块/`COPY`/`MOVE`/`SORT`/`RANDOMKEY`/`WAIT`/`BGREWRITEAOF`/`COMMAND LIST` 等不支持命令）置 `99.0.0`；`ShellGarnetVersionUtil` 额外显式禁用 `json.get`、`json.set`、`object freq`（Garnet 返回不支持访问频次）；键类型选择与筛选移除 Stream/JSON，新增键索引同步调整为 HYPERLOGLOG/COORDINATE/BITMAP；`MEMORY USAGE` 与 `OBJECT ENCODING/IDLETIME/REFCOUNT` 可用。
- [x] 图标与界面资源：修复 fx-base `garnet.svg` 将原无 `<path>` 的 polygon/polyline 菱形分面改写为 4 个分离 `<path>` 分面（单色可识别且非实心块、多彩由主题色板分配），更新 `GarnetSVGGlyph` 注释并重新安装 `fx-plus 1.3.8`；`ShellGarnetFxmlTest` 覆盖 47 个 FXML 加载、`fx:id` 注入、图标渲染、协议图标工厂、共享 resp 键类型图标、真实首页数据绑定与连接表单。
- [x] LLM 与驱动配置：`ShellGarnetLLMTools` 工具统一 `garnet_*` 命名，`llm/garnet_tool.txt` 覆盖全部工具，`internal_protocols.txt`、`drivers.json`（`redis.clients:jedis:8.1.0`）、`JdbcCompatManifestTest`、`LLMToolsLiveRegressionTest` 同步登记；外部类型映射 `garnet -> Garnet / 默认端口 6379`。
- [x] Docker 环境与样例数据：重写 `docker/garnet/`（`docker-compose.yml`、`example/garnet-example-compose.yml`、`README.md`、`sample-data.txt`、`seed.py`），镜像 `ghcr.io/microsoft/garnet:latest`（Garnet 2.2.15，arm64/amd64 可用，端口 `16383->6379`，`--auth Password --password 123456 --max-databases 16 --memory 256m --checkpointdir /data --lua --metrics-sampling-freq 1`，`ulimit memlock=-1`）；`seed.py` 仅用 Python 标准库经 RESP2 写入并逐项校验 `easyshell:sample:*`（db0/db1 隔离、TTL、UTF-8），真实容器经 `docker compose up -d` 启动后连续两遍复跑幂等通过；已更新 `docker/README.md`、`README.md`、`README_EN.md`、`docs/regression-runbook.md`、`changes/1.3/v1.3.0.md`。
- [x] 真实环境与矩阵回归：真实 Microsoft Garnet 2.2.15（Redis 兼容 7.4.3，本机 arm64 Docker Compose 环境 `127.0.0.1:16383`）上 `GarnetProtocolMatrixTest` 9/9、`GarnetFullMatrixTest` 21/21、`GarnetUiBusinessMatrixTest` 8/8、`ShellGarnetFxmlTest` 13/13 PASS；共享矩阵 Garnet 场景经典案例 5/5、数据流转 5/5、终端冒烟 3/3、UI 业务 2/2 PASS；`JdbcCompatManifestTest` 4/4、`LLMToolsLiveRegressionTest` 9 项 0 失败 2 跳过；静态/GUI 守卫批次 92/92 PASS，合并批次 90 项 0 失败 3 跳过（均为其它协议端点不可达或 live LLM 未开启的既有场景）。
- [x] 提交前审查与门禁：新增 181 个 Java 文件 `@since` 统一 `2027-01-02`；`java_style_audit.py` 扫描新增 Java 文件 author/since/blank/fqref/override-doc/param/reflect 均为 0；无 `var`/全限定类名，主代码无活动 `System.out`/`printStackTrace()`/硬编码中文（仅保留历史注释）；`git diff --check` 退出码 0；全部改动保持未 commit / 未 push（等待用户明确提交指令）。

### 2.19 KVRocks 专用协议接入验证（2027-01-02）

- [x] KVRocks 以独立协议接入并复用 Redis RESP2 客户端栈：新增 `ShellPrototype.KVROCKS`（值 `"KVRocks"`）、`isKVRocksType()` 及 `cn.oyzh.easyshell.{kvrocks,controller/kvrocks,controller/connect/kvrocks,tabs/kvrocks,trees/kvrocks,terminal/kvrocks,query/kvrocks,data/kvrocks,dto/kvrocks,domain/kvrocks,event/kvrocks,exception/kvrocks,filter/kvrocks,fx/kvrocks,popups/kvrocks,store/kvrocks,util/kvrocks}` 全套实现，连接向导、连接树、Tab、LLM 工具/提示词、驱动清单（默认端口 6666）、连接筛选、SSL/外部类型映射同步接线。
- [x] KVRocks 2.17.0 协议差异适配：`INFO server` 同时提供 `kvrocks_version` 与 `redis_version`，新增 `getKVRocksVersion()` 展示实际版本 `2.17.0`、`getRedisVersion()` 作为命令门控兼容版本 `7.0.0`，`getServerVersion()` 返回兼容版本；`INFO memory` 缺少 `used_memory` 时回退 `used_memory_rss`/`used_memory_rss_human`；`databases()` 读取 `CONFIG GET redis-databases`（缺省/0 返回 1）；多库 db0 `DBSIZE` 混入其他库键，`dbSize()` 在多库下改用 `SCAN` 精确统计当前库；`OBJECT ENCODING/IDLETIME/REFCOUNT` 不可用时返回 `null` 并在键信息显示 `N/A`；`kvrocks_commands.json` 基于 `redis_commands.json` 生成并按真实 `COMMAND` 能力将 `ACL/MODULE/COMMAND LIST/COMMAND DOCS/OBJECT 子命令` 标为 `99.0.0`，`MOVE` 因实测返回 1 但不迁移键也标记不可用，跨库 `COPY`（KVRocks 不支持 `DB` 选项）按 `copy db` 能力门控拒绝，同库 `COPY` 正常执行。
- [x] 图标与界面资源：fx-plus `KVRocksSVGGlyph`（`KVRocksSVGGlyph` 使用 `/fx-svg/protol/kvrocks.svg`，原文件为内嵌位图无法被 `SVGLoader` 解析，已重建为可渲染的矢量路径并重新安装 `fx-plus 1.3.8`）；新增 47 个 KVRocks FXML（连接表单、主标签、首页、服务端监控子页、键/数据类型页、查询页、终端页、弹窗）；8 个语言包各新增 150 个 `shell.kvrocks.*` 键；`ShellKVRocksFxmlTest` 全部 FXML 加载与 `fx:id` 注入、图标渲染（非空且非实心块）及真实首页数据绑定通过。
- [x] LLM 与驱动配置：`ShellKVRocksLLMTools` 8 个 `@Tool` 工具统一 `kvrocks_*` 命名，`llm/kvrocks_tool.txt` 覆盖全部工具（含 `kvrocks_execute_command_in_database`），`internal_protocols.txt`、`drivers.json`（`redis.clients:jedis:8.1.0`）同步登记；About 依赖页复用既有 Redis/Jedis 条目不重复声明。
- [x] Docker 环境与样例数据：新增 `docker/kvrocks/`（`docker-compose.yml`、`example/kvrocks-example-compose.yml`、`README.md`、`sample-data.txt`、`seed.py`），镜像 `apache/kvrocks:latest`（2.17.0，端口 `16382->6666`，`--requirepass 123456 --redis-databases 16`）；`seed.py` 仅用 Python 标准库经 RESP2 写入并逐项校验 `easyshell:sample:*`（db0/db1 隔离、`COPY` 副本、TTL、UTF-8），真实例连续复跑两次幂等通过；已更新 `docker/README.md`、`README.md`、`README_EN.md`、`docs/regression-runbook.md` 与 `changes/1.3/v1.3.0.md`。
- [x] 真实环境与矩阵回归：真实 Apache KVRocks `2.17.0`（RocksDB `11.8.1`，Mac `127.0.0.1:16382`）上 `KVRocksProtocolMatrixTest` 9/9 PASS、`KVRocksFullMatrixTest` 21/21 PASS、`KVRocksUiBusinessMatrixTest` 8/8 PASS、`ShellKVRocksFxmlTest` 13/13 PASS；共享矩阵 KVRocks 场景经典案例 5/5、数据流转 5/5、终端冒烟 3/3、UI 业务 2/2 PASS；共享 `ShellDriverFxmlTest`、`ShellAddConnectGuidFxmlTest`、`JdbcCompatManifestTest` 等回归通过。
- [x] 提交前审查与门禁：KVRocks 新增文件 `@since` 统一 `2027-01-02`、活动代码无 `printStackTrace()/System.out/var/硬编码中文`；新增 Java 文件样式审计 author/since/blank/fqref/override-doc/param 为 0；`git diff --check` 通过，新增文件无 CRLF/行尾空白；所有改动保持未 commit / 未 push。
