# DBClient 子类 UI 层全量巡检（第十轮，2026-12-05）

> 目标：对 9 个 JDBC 方言客户端（MySQL、MariaDB、PostgreSQL、Oracle、SQL Server、DB2、H2、SQLite、达梦）
> 逐库做一轮**真实、走 UI 层入口**的覆盖性验证：导入、导出、传输、转储、运行文件，以及表 / 视图 / 函数 /
> 过程 / 事件 / 序列 / 索引 / 触发器 / 检查 的新增、重命名、修改、克隆、删除。发现缺陷即修，每完成一个库提交一次。

## 1. 工具链前置（本轮踩到，必须先做）

| 现象 | 根因 | 处理 |
| --- | --- | --- |
| `mvn test-compile` 大面积报「找不到符号 `dropTableIfExists(String,String,String)` / `dropViewIfExists` / `dropTypeIfExists(...,boolean)` / `dropObjectIfExists`」 | `~/.m2` 里的 `io.github.oyzh1994:fx-db:1.3.8` 是旧包，缺 fx-base 本地源码里已上提的「不存在则跳过」模板方法 | 在 `fx-base` 执行 `mvn -o -pl fx-db -am install -DskipTests` 后重新编译 easyshell |
| javac 警告 `Mutating final fields` | 本机 JDK 27 + fx-base `release 25` | 仅告警，不影响 |

结论：**改动 fx-base 后必须先装 `fx-db` 再跑 easyshell 测试**，否则报错指向 easyshell 源码，容易被误判为方言缺陷。

## 2. 环境清单（源自 `/Users/oyzh/Desktop/EasyShell-连接-2026-12-05.json`，只取本地 / docker）

| 方言 | 端点 | 账号 | 容器 / 文件 | 状态 |
| --- | --- | --- | --- | --- |
| SQLite | 本地文件 | - | 临时库 + `~/.easyshell_dev/db`、`~/Desktop/导出数据/easyshell.db` | 文件存在 |
| H2 | 文件 / `127.0.0.1:19092` | sa | `~/.easyshell_dev/easyshell.h2.mv.db`；`easyshell-h2` | 容器在跑 |
| MySQL | 127.0.0.1:13306 | root/123456（子用户 oyzh/oyzh1） | `silly_hamilton`(mysql) | 容器在跑 |
| MariaDB | 127.0.0.1:33306 | root/123456 | `friendly_mirzakhani`(mariadb) | 容器在跑 |
| PostgreSQL | 127.0.0.1:15432 | postgres/postgres@2026，库 postgres | `easyshell-pg` | 容器在跑 |
| 达梦 | 127.0.0.1:15237 / 15238（MySQL 兼容） | SYSDBA/SYSDBA，子用户 oyzh/123456789 | `practical_ishizaka`、`suspicious_perlman` | 容器在跑 |
| Oracle 11g | 127.0.0.1:21521 | SYSTEM/easyshell@2026，服务 XE | `easyshell-oracle11` | 容器在跑 |
| Oracle 23c | 127.0.0.1:31521 | SYSTEM/easyshell@2026，服务 FREEPDB1 | `easyshell-oracle23` | 容器在跑 |
| SQL Server | 127.0.0.1:14333 | sa/easyshell@2026 | `easyshell-sqlserver` | 容器在跑 |
| DB2 | 127.0.0.1:15000 | db2inst1/easyshell，库 TESTDB | `easyshell-db2` | 容器在跑 |

驱动目录 `~/.easyshell_dev/drivers`：db2-jcc、dm8、h2-2.5、mariadb、mysql-26.10、oracle-23；
PostgreSQL / SQL Server / SQLite 走随包或 Maven 依赖。

## 3. UI 层入口（本轮验证的「真实调用」路径）

数据工作流在 2026-12-01 已收敛为「公共页面 + 适配器」，各库旧的
`controller/<dialect>/data/*Controller` 与 `data/<dialect>/handler/*` 直接耦合已注释停用。真实链路是：

```
ShellDBData{Export,Import,Dump,Transport,RunFile}Controller
  → AbstractShellDBDataController.adapterOf(client)         // ShellDataAdapters.of(client)
  → ShellDataAdapter（9 个实现）
      ├─ scopes / objects / exportObjects / columns / version / defaultScope
      ├─ create{Export,Import,Dump,Transport,RunFile}Handler(client, scope)
      └─ apply{Export,Import,Transport}Handler(...)          // 参数回填
  → Data*Handler.doAction()                                 // fx-db 处理器基类
```

对象族（表/视图/函数/过程/事件/序列/索引/触发器/检查）没有独立的数据工作流页面，UI 入口是
`tabs/<dialect>/**DesignTabController` + `trees/<dialect>/**` + `controller/db/ShellDB*ControlHelper`，
其业务最终都落在 `Shell<Dialect>Client` 的契约方法上，因此这类用例以「客户端契约 + 设计页参数对象」为入口。

### 3.1 各库传输对象族（`ShellDataCapabilitiesRegistry`）

| 方言 | 传输对象族 | 文件库 |
| --- | --- | --- |
| MySQL / MariaDB | 表、视图、函数、过程、触发器、事件 | 否 |
| PostgreSQL / Oracle / SQL Server / DB2 / 达梦 | 自定义类型、表、视图、函数、过程、触发器、序列 | 否 |
| H2 | 表、视图、函数、序列 | 是 |
| SQLite | 表、视图 | 是 |

导出格式统一 `sql/json/xml/csv/html/xls/xlsx/txt`；导入格式 `json/xml/csv/txt/excel`（`xlsx`→`excel`）。

## 4. 现状覆盖表（已有真实测试）

| 方言 | 契约生命周期 | 复杂类型 | 导出/导入 | 传输 | 转储/运行文件 | 设计页 |
| --- | --- | --- | --- | --- | --- | --- |
| MySQL | `MysqlClientContractIntegrationTest`（表/视图/索引触发器/外键/例程/事件/批量/收窄） | `MysqlComplexDataIntegrationTest`（复杂列编辑、JSON、全格式导入导出、跨库传输） | 有 | 有 | 无 | `MysqlGeneratedColumnIntegrationTest` |
| MariaDB | `MariadbClientContractIntegrationTest` | `MariadbComplexDataIntegrationTest` | 有 | 有 | 无 | 生成列 |
| PostgreSQL | `PostgresqlClientContractIntegrationTest`（含序列/类型/克隆/模式改名） | `PostgresqlCustomTypeIntegrationTest`、`...DataFormat*Test` | 有（含 UI 适配器入口 `PostgresqlDataWorkflowUiIntegrationTest`） | 有（同左） | 有（同左，整库/仅结构/单表 + 跨模式运行文件） | 生成列/序列/触发器体 |
| Oracle | `OracleClientContractIntegrationTest`（11g + 23c 参数化） | `OracleComplexDataIntegrationTest`（12 例，含 UDT、虚拟列、序列、克隆） | 有（含 UI 适配器入口 `OracleDataWorkflowUiIntegrationTest`） | 有（同左） | 有（同左，整库/仅结构/单表 + 跨用户运行文件） | 有 |
| SQL Server | `SqlServerClientContractIntegrationTest` | `SqlServerIntegrationTest`（18 例，含 dump/run-file/全库 dump/传输/设计） | 有（含 UI 适配器入口 `SqlServerDataWorkflowUiIntegrationTest`） | 有（同左） | 有（同左，整库/仅结构/单表 + 跨模式运行文件） | `SqlServerDesignUiTest` |
| DB2 | `Db2ObjectLifecycleClientIntegrationTest`（14 例全对象族） | `Db2ComplexTypeClientIntegrationTest`、`Db2TableDesignClientIntegrationTest` | 有（含 UI 适配器入口 `Db2DataWorkflowUiIntegrationTest`） | 有（同左） | 有（同左，整库/仅结构/单表 + 跨模式运行文件） | 有 |
| H2 | `H2ClientContractIntegrationTest` | `H2ComplexTableIntegrationTest`、`H2DesignAndDataTest` | 有 | 有 | 部分 | 有 |
| SQLite | `SqliteClientContractIntegrationTest`（10 例） | `SQLiteComplexDataIntegrationTest`、`SQLiteDesignAndDataTest` | 有 | 无 | 无 | 有 |
| 达梦 | `DamengClientContractIntegrationTest` | `DamengComplexDataIntegrationTest`、生成列 | 有（含 UI 适配器入口 `DamengDataWorkflowUiIntegrationTest`） | 有（同左） | 有（同左，整库/仅结构/单表 + 跨模式运行文件） | 生成列 |

### 4.1 已确认缺口

1. **适配器层零真实覆盖**：`ShellDataAdapter`（9 实现）没有任何真实库测试。`ShellDBDataFxmlTest` 只校验能力注册表与
   FXML 装配，不断言 `scopes/objects/exportObjects/columns/version` 的真实返回，也不跑 `create*Handler` +
   `apply*Handler` + `doAction()`。
2. **转储 / 运行文件**只在 SQL Server 有端到端用例（`clientDumpRunSqlFileAndGoBatches`、`clientFullSchemaDumpRestoresAllObjectKinds`），
   其余 8 个方言没有「dump 全库 → 新库运行文件 → 对象族数量对齐」的闭环。
3. **契约默认空实现 119 处未分诊**（`tools/dbclient-param-audit.py --silent-entries`）：
   MySQL 18、MariaDB 20、PostgreSQL 9、Oracle 11、SQL Server 9、DB2 4、H2 13、SQLite 25、达梦 10。
   其中一部分是数据库确实不支持（MySQL 无序列/类型、SQLite 无序列/类型/过程），按 skill 要求应显式抛异常而不是静默空实现；
   另一部分是方言支持但未覆写（如 H2 的 `showCreateProcedure`、达梦的 `restartSequence`）。
4. **对象族重命名/克隆覆盖不均**：索引与触发器在多数方言只有「建/删」，没有 rename/clone；
   检查约束只有 DB2 矩阵里覆盖。
5. **SQLite 导出路径作用域可疑**：`SQLiteDataExportHandler.exportTable` 调
   `client.selectRecords(null, null, tableName, ...)`，作用域写死 null，附加库（`ATTACH`）导出可能取错库。
6. **传输页的「空选择」与「未指定」必须区分**：`ShellDataTransportSelection.contains` 用
   `null` 表示旧入口未指定（回退为补齐依赖），空列表表示明确取消全部。处理器若不读选择字段
   直接遍历全模式，就会出现「全部取消勾选仍然全量搬运」——PostgreSQL 序列命中过，
   其余方言在逐库巡检时要逐个确认（Oracle 已确认正确）。

## 5. 每库完成定义（DoD）

一个方言算「本轮完成」，以下四项都要有真实库证据：

1. **适配器元数据**：`ShellDataAdapters.of(client)` 解析到正确适配器；`scopes/defaultScope/version/objects/exportObjects/columns`
   对真实库返回非空且与客户端查询一致（含「同名表与视图都能被导出页看到」）。
2. **数据工作流闭环**：
   - 导出：`sql/json/xml/csv/html/xls/xlsx/txt` 8 种格式全部落盘，且 sql/json/xml/csv/txt 内容含表名与关键值；
   - 导入：`json/xml/csv/txt/excel` 5 种格式导回重建表后，客户端重读校验复杂列（LOB/二进制/小数精度/NULL 与空串）；
   - 转储：`dumpType=1`（整库）+ `dumpType=2`（单表）+ `dataType` 全量/仅结构；
   - 运行文件：用转储产物在新作用域执行，对象族数量与源库对齐；
   - 传输：按能力表覆盖每个对象族，目标库重查对象 + 数据。
3. **对象族生命周期**：表、视图、函数、过程、事件、序列、索引、触发器、检查，按方言支持范围覆盖
   新增 / 修改 / 重命名 / 克隆 / 删除，且每一步都用 catalog 重查 + 行为验证（视图可查、例程可调、索引生效、触发器触发）。
4. **收尾**：夹具 schema/表/对象清理干净，无残留行；`git commit` 一次（仅该方言）。

## 6. 执行顺序与记录

顺序：SQLite（本地文件）→ H2（文件 + tcp）→ MySQL → MariaDB → PostgreSQL → 达梦 → Oracle 11g/23c → SQL Server → DB2。

### 6.1 SQLite

新增 `cn.oyzh.easyshell.data.sqlite.SqliteDataWorkflowUiIntegrationTest`（8 例，全部通过真实库文件）：

| 用例 | 覆盖 |
| --- | --- |
| `adapterMetadataReflectsLiveDatabase` | 适配器解析、`scopes/defaultScope/version`、`objects(TABLE/VIEW)`、`exportObjects`（表 + 视图）、`columns`（表 5 列 / 视图 3 列） |
| `exportsEveryFormatToChosenPath` | `sql/json/xml/csv/html/xls/xlsx/txt` 8 种格式全部落盘在**页面选定路径**，文本格式校验夹具值 |
| `importsEveryFormatThroughAdapter` | `json/xml/csv/txt/excel` 5 种格式导回目标表，重查行数与值 |
| `dumpsWholeDatabaseAndRestoresByRunningFile` | 整库转储 → 新库运行文件 → 表/视图/索引/触发器/数据全部恢复且视图可查 |
| `dumpStructureOnlySkipsRecords` | `dataType=1`（仅结构）不写记录 |
| `transportsTableAndViewThroughAdapter` | 表 + 视图跨库传输，目标库重查数据 |
| `objectFamiliesKeepBehaviorAcrossRenameAndClone` | 视图改定义/重命名（含依赖视图）/克隆；唯一索引克隆后仍强制唯一；触发器克隆后两个都触发、删克隆后只剩原触发器 |
| `checkConstraintFollowsTableDesignEntry` | CHECK 生效 → 设计入口读取子句 → 去掉后放行 → 恢复后重新拒绝（SQLite 以重建表实现） |

本轮修复的缺陷：

1. **导出忽略用户选定的文件路径**（`SqliteDataAdapter` / `H2DataAdapter`）：
   `convertTables` 先 `setFilePath(页面路径)` 再 `setExtension(格式)`，而扩展名的属性监听器会用
   「桌面 + 对象名」重算路径，导致导出文件落到 `~/Desktop/<表名>.<ext>`。
   改为先设扩展名再设路径，并加注释说明顺序依赖。
2. **`executeSqlList` 泄漏手动提交状态**（fx-db `DBClient` 共享层）：
   方法把连接切成 `autoCommit=false` 提交后没有还原，`executeIndexSql` / `executeTriggerSql` / `executeTypeSql`
   走默认实现的所有方言都会把连接留在事务里。表象是「删完触发器后新建的表在另一个连接上看不到」，
   实际风险是后续 DDL/DML 未提交、关闭连接即丢失。改为仅在调用方原本是自动提交时自开事务，
   `finally` 中还原；调用方已在事务中时不再越权提交。
3. **SQLite 导出处理器作用域写死 `null`**：`exportTable` 用 `selectRecords(null, null, ...)`，
   与构造函数收到的 `dbName` 脱节；改为传 `this.dbName`。产品当前只用 `main`（无 ATTACH 入口），
   属潜在问题而非可复现缺陷，一并收敛。

验证命令与结果：

```bash
mvn -o -Dtest=SqliteDataWorkflowUiIntegrationTest test        # 8 例通过
mvn -o -Dtest='cn.oyzh.easyshell.sqlite.*Test,cn.oyzh.easyshell.data.sqlite.*Test,cn.oyzh.easyshell.db.**.*Test' test
# 203 例通过，1 例跳过（SQLiteComplexDataFixtureTest 依赖外部夹具）
```

已知限制：SQLite 无序列/类型/存储过程，`selectSequences`/`selectTypes`/`selectProcedures` 返回空集合；
无 `ALTER INDEX/TRIGGER RENAME`，索引与触发器的「重命名」在 UI 上是「新建 + 删除旧对象」；
`ALTER TABLE ... RENAME` 会重解析整个库的触发器，库内存在悬空触发器时改名会失败（SQLite 行为，已在测试夹具中规避）。


### 6.2 H2

新增 `cn.oyzh.easyshell.data.h2.H2DataWorkflowUiIntegrationTest`（8 例，真实库文件）：

| 用例 | 覆盖 |
| --- | --- |
| `adapterMetadataReflectsLiveSchema` | 模式列表、默认模式、版本；表/视图/**序列/函数**对象族；导出对象含表与视图；表 5 列、视图 3 列 |
| `exportsEveryFormatToChosenPath` | 8 种格式落到页面选定路径，SQL 校验表名，其余校验夹具值 |
| `importsEveryFormatThroughAdapter` | 5 种格式回灌目标表并重查 |
| `dumpsWholeSchemaAndRestoresByRunningFile` | 整库转储 → 新库运行文件：表/视图/索引/触发器/**序列/函数**/数据全部恢复，函数可调用 |
| `dumpStructureOnlySkipsRecords` | `dataType=1` 不写记录 |
| `dumpSingleTableWritesOnlyThatTable` | `dumpType=2` 单表转储 → 恢复后只出现目标表，审计表未被带出 |
| `transportsObjectsToAnotherSchema` | 表、视图、序列、函数四类对象跨模式传输，目标模式重查 + 数据校验 |
| `objectFamiliesKeepBehaviorAcrossRenameAndClone` | 视图改定义/改名/克隆；序列克隆/改名/删除后取值仍可用；别名函数克隆后可调用；触发器克隆后仍触发、删除克隆后不再触发；唯一索引克隆后仍强制唯一；CHECK 约束生效 |

本轮修复的缺陷：

1. **整库转储漏掉序列与函数**（`H2DataDumpHandler.dumpDatabase`）：
   只写了表、索引、视图、触发器。H2 的序列与别名函数在树节点和传输页都是一等对象
   （`ShellDataCapabilitiesRegistry` 的 `H2_OBJECTS` 明确包含 `SEQUENCE`/`FUNCTION`），
   转储后恢复出来的库缺对象，依赖 `NEXT VALUE FOR` 的默认值会直接失效。
   新增 `dumpSequences()` / `dumpFunctions()`，并把它们排在表之前（默认值引用序列、
   生成列/视图引用别名函数）。修复前用例报 `sequence should be restored` 失败。
2. 导出路径被扩展名覆盖（与 SQLite 同源的 `H2DataAdapter` 问题，已随 SQLite 轮提交）。

验证命令与结果：

```bash
mvn -o -Dtest=H2DataWorkflowUiIntegrationTest test    # 8 例通过
mvn -o -Dtest='cn.oyzh.easyshell.h2.*Test,cn.oyzh.easyshell.h2.**.*Test,cn.oyzh.easyshell.data.h2.*Test' test
# 115 例通过
```

已知限制：单表转储不含 `CREATE SCHEMA`，恢复目标库需已存在同名模式（整库转储会写）；
H2 无存储过程，`createProcedure` 明确抛异常；触发器为 Java 触发器（`CREATE FORCE TRIGGER ... AS $$`），
转储时按 `INFORMATION_SCHEMA.TRIGGERS` 重建。


### 6.3 MySQL

新增 `cn.oyzh.easyshell.data.mysql.MysqlDataWorkflowUiIntegrationTest`（10 例，真实容器 `silly_hamilton`，127.0.0.1:13306）：

| 用例 | 覆盖 |
| --- | --- |
| `adapterMetadataReflectsLiveDatabase` | 库列表、版本；表/视图/函数/过程/触发器/事件六类对象族；导出对象；字段；能力表确认 MySQL 无序列 |
| `exportsEveryFormatToChosenPath` | 8 种格式落到页面选定路径 |
| `importsEveryFormatThroughAdapter` | 5 种格式回灌 |
| `dumpsWholeDatabaseAndRestoresByRunningFile` | 整库转储 → 新库运行文件：表/视图/函数/过程/触发器/事件/数据全部恢复，函数可调用、视图可查 |
| `dumpStructureOnlySkipsRecords` | 仅结构：不含记录，但仍带例程与事件定义 |
| `dumpSingleTableRestoresOnlyThatTable` | 单表转储 → 恢复只出现目标表，视图未被带出 |
| `transportsEverySupportedObjectType` | 六类对象（表/视图/函数/过程/触发器/事件）跨库传输 + 行为验证 |
| `eventLifecycleCoversCreateAlertRenameCloneDrop` | 事件新建 → 改定义 → 改名（旧名消失）→ 克隆 → 删除 |
| `routineLifecycleCoversCreateAlertCloneRenameDrop` | 函数与过程各自：新建 → 调用 → 改定义（行为变化）→ 克隆调用 → 改名调用 → 删除 |
| `viewIndexTriggerAndCheckKeepBehavior` | 视图改定义/改名/克隆；唯一索引克隆仍强制唯一；触发器建→触发→重建改定义→删除后不再触发；CHECK 新增拒绝违规值、删除后放行 |

本轮修复的缺陷：

1. **`selectEvent` 查不到时返回空壳对象**（fx-db `DBClient`）：
   查询未命中仍返回 `newEventInstance()`，`selectEvent(旧名)` 在改名后依然非空，
   克隆/删除流程会把不存在的事件当成存在。与表/视图/序列/例程已修过的「幻影对象」
   是同一类缺陷，事件入口此前漏修。改为 `resultSet.next()` 为假时返回 `null`。
   修复前用例报 `eventLifecycle...:421` 失败。
2. **既有红测 `MysqlClientContractIntegrationTest.paramEntriesHonorNarrowing`**：
   夹具给自增列加 CHECK，MySQL 直接拒绝（ERROR 3813 `Check constraint ... cannot refer to
   an auto-increment column`）。改为对普通列 `name` 加约束，恢复该用例可跑。

验证命令与结果：

```bash
mvn -o -Dtest=MysqlDataWorkflowUiIntegrationTest test        # 10 例通过
mvn -o -Dtest='cn.oyzh.easyshell.mysql.*Test,cn.oyzh.easyshell.data.mysql.*Test' test
# 41 例通过，1 例跳过（MysqlComplexDataFixtureTest 依赖外部夹具）
```


### 6.4 MariaDB

新增 `cn.oyzh.easyshell.data.mariadb.MariadbDataWorkflowUiIntegrationTest`（10 例，真实容器 `friendly_mirzakhani`，127.0.0.1:33306），
用例与 MySQL 一一对应：元数据（六类对象族、能力表确认无序列）、8 种导出、5 种导入、
整库/仅结构/单表转储、运行文件恢复（含函数/过程/触发器/事件）、六类对象跨库传输、
事件与例程全生命周期、视图/索引/触发器/CHECK 行为验证。

结果：10 例全部通过，未发现 MariaDB 侧新增缺陷（此前 `selectEvent` 幻影对象的
共享层修复同时生效，事件改名后旧名正确消失）。

同时修正既有红测 `MariadbClientContractIntegrationTest.paramEntriesHonorNarrowing`：
与 MySQL 同源问题，MariaDB 同样拒绝自增列上的 CHECK
（`Function or expression 'AUTO_INCREMENT' cannot be used in the CHECK clause`），
夹具改为约束普通列。

验证命令与结果：

```bash
mvn -o -Dtest=MariadbDataWorkflowUiIntegrationTest test    # 10 例通过
mvn -o -Dtest='cn.oyzh.easyshell.mariadb.*Test,cn.oyzh.easyshell.data.mariadb.*Test,cn.oyzh.easyshell.test.mariadb.*Test' test
# 43 例通过，1 例跳过（MariadbComplexDataFixtureTest 依赖外部夹具）
```

已知限制：MariaDB 10.3+ 原生支持 `CREATE SEQUENCE`，但产品未暴露序列对象
（`ShellMariadbClient` 的 `createSequence`/`selectSequences` 仍为契约默认空实现，
能力表 `EVENT_OBJECTS` 也不含 `SEQUENCE`）。这属于**功能缺口**而非回归缺陷，
列入后续 backlog：补序列支持时需同时更新能力表、树节点与传输页。


### 6.5 PostgreSQL

环境：127.0.0.1:15432（docker），`postgres/postgres@2026`，库 `postgres`。
作用域用「库.模式」组合表达（`PostgresqlDataAdapter.SCOPE_SEPARATOR`），
夹具模式 `easyshell_pg_ui`，另有传输目标 `easyshell_pg_ui_t`、还原目标 `easyshell_pg_ui_r` / `easyshell_pg_ui_s`。

新增 `cn.oyzh.easyshell.data.postgresql.PostgresqlDataWorkflowUiIntegrationTest`（9 例）：

| 用例 | 覆盖 |
| --- | --- |
| `adapterMetadataReflectsLiveSchema` | `库.模式` 作用域拆分/拼装、`scopes` 含目标模式、`defaultScope`/`version`；表/视图/序列/函数/过程/触发器/**自定义类型**七类对象族；`exportObjects` 只含物理表（不含视图）；表 5 列、视图 3 列 |
| `exportsEveryFormatToChosenPath` | 8 种格式落到页面选定路径，SQL 校验表名，文本格式校验夹具值 |
| `importsEveryFormatThroughAdapter` | 5 种格式回灌 `t_import_*` 后重查行数与值 |
| `dumpsWholeSchemaAndRestoresByRunningFile` | 整库转储 → **另一模式**运行文件：表/视图/索引/触发器/序列/函数/过程/自定义类型/数据全部恢复，函数可调用，**触发器在新模式下正常触发**（审计写入被改写到新模式），源模式未被污染 |
| `dumpStructureOnlySkipsRecords` | `dataType=1` 不写记录 |
| `dumpSingleTableWritesOnlyThatTable` | `dumpType=2` 单表转储不含审计表，能单独还原到空模式 |
| `transportsObjectsToAnotherSchema` | 七类对象族跨模式传输，目标模式重查 + 数据/函数行为校验 |
| `transportOnlyMovesSelectedObjects` | **只勾函数时，序列/表/自定义类型都不能被搬走**（回归护栏） |
| `objectFamiliesKeepBehaviorAcrossRenameAndClone` | 视图改定义/改名/克隆；序列克隆/改名（`nextval` 取值验证）；函数克隆/改名；过程克隆；触发器克隆后双触发、删克隆后单触发；唯一索引克隆后仍强制唯一；自定义类型建表引用后删表删类型；CHECK 约束拒绝非法值 |

本轮修复的缺陷：

1. **传输忽略序列勾选**（`ShellPostgresqlDataTransportHandler.transportSequences`）：
   方法只遍历 `selectSequences(...)` 的**全模式**结果，从不读 `this.sequences`，
   于是页面把序列全部取消勾选也照样全量搬运；同类问题在 Oracle 处理器里是对的
   （只遍历 `this.sequences`）。改为：`this.sequences != null` 时严格按勾选传输
   （空列表＝一个都不传），只有 `null`（旧入口未指定选择）才回退为「补齐全模式序列」。
   `transportOnlyMovesSelectedObjects` 就是这条的护栏——回退该修复后该例会报
   `unselected sequence must not be transported expected null, but was:<PostgresqlSequence@...>`。

调研中被排除的**误报**（记录以免后续重复踩）：

- 「整库转储丢失普通索引」：`ShellPostgresqlDataDumpHandler` 没有 `dumpIndex()`，但
  `ShellPostgresqlClient.showCreateTable` 在表 DDL 末尾已拼出 `CREATE [UNIQUE] INDEX`，
  转储恢复后索引确实存在。曾按此假设加了 `dumpIndex()`，实测用例全绿但会在同一份转储里
  重复写一次 `CREATE INDEX`（靠前置 `DROP INDEX IF EXISTS` 才不报错），已回退。

验证命令与结果：

```bash
mvn -o -Dtest=PostgresqlDataWorkflowUiIntegrationTest test      # 9 例通过
mvn -o -Dtest='cn.oyzh.easyshell.postgresql.*Test,cn.oyzh.easyshell.data.postgresql.*Test' test
# 60 例通过
```

已知限制与差异：

- **导出页只列物理表**：`PostgresqlDataAdapter.exportObjects` 返回 `selectTables`，且
  `wrapExportTable` 直接强转 `ShellDataExportTable`，视图不是该类型会 CCE，因此视图不进
  导出列表（与 MySQL 一致；SQLite/H2 通过自建导出对象可以导视图）。视图数据目前只能走
  传输或 SQL 编辑器导出。这是「跨方言不一致」而非本方言缺陷，若要统一需改
  `wrapExportTable` 契约。
- **单表转储不写 `CREATE SCHEMA`**：`dumpType=2` 的产物要求目标模式已存在（UI 上由页面
  选定作用域保证）；整库转储同样不写 `CREATE SCHEMA`，与 H2 单表转储同类行为。
- **整库转储会带上全模式自定义类型**：`dumpType=1/2` 都调用 `dumpType()`，单表转储里也会
  出现模式内全部枚举/域/复合类型（不是只带表依赖的类型），属可接受的冗余。
- 运行文件处理器按转储文件头的 `Source Schema` 重写模式限定（含 `"sch".` 双引号形式与
  `pg_get_serial_sequence('"sch"."tbl"', ...)` 字符串字面量），因此跨模式还原可用。

### 6.6 达梦

环境：127.0.0.1:15237（docker），`SYSDBA/SYSDBA`。模式级方言：`database` 恒为 `null`，
模式名承载作用域，标识符大写加双引号。夹具模式 `ESDM_UI`，另有 `ESDM_UI_T`（传输）、
`ESDM_UI_R`（整库还原）、`ESDM_UI_S`（单表还原）。

新增 `cn.oyzh.easyshell.data.dameng.DamengDataWorkflowUiIntegrationTest`（9 例）：

| 用例 | 覆盖 |
| --- | --- |
| `adapterMetadataReflectsLiveSchema` | 模式列表、版本、`defaultScope`（确认为 `null`，见已知限制）；表/视图/序列/函数/过程/触发器/自定义类型七类对象族；能力表确认**无事件**；`exportObjects` 只含物理表；表 5 列、视图 3 列 |
| `exportsEveryFormatToChosenPath` | 8 种格式落到页面选定路径，SQL 校验表名，文本格式校验夹具值 |
| `importsEveryFormatThroughAdapter` | 5 种格式回灌 `T_IMPORT_*` 后重查行数与值（导入模式用页面默认的 `1`＝追加） |
| `dumpsWholeSchemaAndRestoresByRunningFile` | 整库转储 → **另一模式**运行文件：表/视图/索引/触发器/序列/函数/过程/自定义类型/数据全部恢复，视图可查，触发器在新模式正常触发且只触发一次，源模式未被污染 |
| `dumpStructureOnlySkipsRecords` | `dataType=1` 不写记录 |
| `dumpSingleTableWritesOnlyThatTable` | `dumpType=2` 单表转储不含审计表，能单独还原到空模式 |
| `transportsObjectsToAnotherSchema` | 七类对象族跨模式传输，目标模式重查 + 数据校验 |
| `transportOnlyMovesSelectedObjects` | 只勾函数时，序列/表/自定义类型都不能被搬走（达梦此处本来就正确，留作护栏） |
| `objectFamiliesKeepBehaviorAcrossRenameAndClone` | 视图改定义/改名/克隆；序列克隆/改名（`NEXTVAL` 取值验证，达梦改名走克隆+删除）；函数克隆/改名；过程克隆；触发器克隆后双触发、删克隆后单触发；唯一索引克隆后仍强制唯一；自定义类型建表引用后删表删类型；CHECK 约束拒绝非法值 |

本轮修复的缺陷：

1. **整库/单表转储丢失普通索引**（`ShellDamengDataDumpHandler`）：
   表定义取自 `DBMS_METADATA.GET_DDL('TABLE', ...)`，其中只有列、约束与存储子句，
   普通索引在语句之外；处理器没有对应的转储步骤，恢复后索引全丢。
   补 `dumpIndex(table)`：按表查索引 → 取 `DBMS_METADATA.GET_DDL('INDEX', ...)` →
   剥掉模式限定（与表一致，靠运行文件切模式落库）→ `DROP INDEX IF EXISTS` + `CREATE`。
   回退该修复，`dumpsWholeSchemaAndRestoresByRunningFile` 立刻报 `index should be restored`。
2. **约束自带索引被重复写出**（同一处，随修复 1 暴露）：
   主键/唯一约束会自动建索引，系统命名形如 `INDEX33593929`，且 `INDEX_TYPE` 不是 `PRIMARY`，
   所以 `selectIndexes` 会返回它。若照抄进转储，目标库建完表后同列再建索引会被达梦拒绝
   （`此列列表已索引`），`continueWithErrors=false` 时整个还原直接中断。
   为此给 `ShellDamengClient` 增加 `selectConstraintIndexNames()`（查 `ALL_CONSTRAINTS`
   的 `P`/`U` 约束 `INDEX_NAME`），转储时跳过这类索引。
   该缺陷由既有用例 `DamengComplexDataIntegrationTest.dumpsUserDefinedTypesBeforeTables`
   捕获（UDT 表是 `IDENTITY` 主键），修复后该用例恢复绿色。
3. **运行文件把 INSERT 攒到最后才执行**（`ShellDamengDataRunSqlFileHandler`）：
   处理器遇到 `INSERT INTO` 只入队，仅在文件末尾（或 `SET IDENTITY_INSERT` 边界）批量落盘，
   执行 `DROP`/`COMMENT`/`CREATE` 前都不落盘。结果是转储里的数据在**触发器、视图建好之后**才灌入：
   触发器对还原数据额外触发（审计表多出 2 行），「先插数据再建视图/触发器」的脚本顺序也被打乱。
   改为在每个非 INSERT 执行点前先 `doBatchInsert()`（`SET IDENTITY_INSERT` 行除外，自增窗口需保留），
   与 PostgreSQL 运行文件处理器的顺序语义对齐。回退该修复，触发器断言变红
   （`expected:<1> but was:<3>`）。

验证命令与结果：

```bash
mvn -o -Dtest=DamengDataWorkflowUiIntegrationTest test      # 9 例通过
mvn -o -Dtest='cn.oyzh.easyshell.dameng.*Test,cn.oyzh.easyshell.data.dameng.*Test' test
# 41 例通过，1 例跳过（DamengComplexDataFixtureTest 依赖外部夹具）
```

已知限制：

- **`defaultScope` 返回 `null`**：导出/导入/传输页打开时「数据库」下拉框没有预选项，
  需用户手动选择模式（Oracle、DB2、MySQL 适配器同样返回 `null`，SQLite 返回 `main`）。
  达梦的登录用户通常就是默认模式，可考虑返回 `ShellConnect.getUser()`，但涉及多模式用户的
  预期行为，本轮只记录不改。
- **同一列列表不能建两个索引**：克隆唯一索引时不能沿用同一列集，用例改用更宽的键
  （`(NAME)` 与 `(NAME, AMOUNT)`）验证克隆语义；这是达梦引擎限制，不是产品缺陷。
- `adapter.columns()` 把模式名同时塞进 `DBColumnSelectParam` 的库名与模式名两个槽位，
  当前 `selectColumns` 只读模式名所以无害，但语义上应传 `null`。
- 单表转储同样会带上模式内全部自定义类型（`dumpType()` 对 `dumpType=1/2` 都调用）。

### 6.7 Oracle

环境：11g `127.0.0.1:21521/XE`、23c `127.0.0.1:31521/FREEPDB1`，
SYSTEM/`easyshell@2026` 建用户，业务用户口令 `Easyshell2026`。
Oracle 只有模式层级（模式即用户），`database` 恒为 `null`；每次运行随机生成 4 个模式：
源 `EU11S*/EU23S*`、传输目标 `T*`、整库还原 `R*`、单表还原 `N*`。

新增 `cn.oyzh.easyshell.data.oracle.OracleDataWorkflowUiIntegrationTest`（9 例 ×2 实例，`@Parameterized`，
用 `-Doracle.test.mode=11g|23c` 可只跑一个）：

| 用例 | 覆盖 |
| --- | --- |
| `adapterMetadataReflectsLiveSchema` | 模式列表、版本、`defaultScope`（确认为 `null`）；表/视图/序列/函数/过程/触发器/自定义类型七类对象族；能力表确认无事件；`exportObjects` 只含物理表；表 5 列、视图 3 列 |
| `exportsEveryFormatToChosenPath` | 8 种格式落到页面选定路径，SQL 校验表名，文本格式校验夹具值 |
| `importsEveryFormatThroughAdapter` | 5 种格式回灌 `T_IMPORT_*` 后重查行数与值（导入模式用页面默认的 `1`＝追加） |
| `dumpsWholeSchemaAndRestoresByRunningFile` | 整库转储 → **另一个用户（模式）**运行文件：表/视图/索引/触发器/序列/函数/过程/自定义类型/数据全部恢复，视图可查、函数可调用，触发器在目标模式正常触发，源模式未污染 |
| `dumpStructureOnlySkipsRecords` | `dataType=1` 不写记录 |
| `dumpSingleTableWritesOnlyThatTable` | `dumpType=2` 单表转储不含审计表，能单独还原到空模式 |
| `transportsObjectsToAnotherSchema` | 七类对象族跨模式传输，目标模式重查 + 数据校验 |
| `transportOnlyMovesSelectedObjects` | 只勾函数时，序列/表/自定义类型都不能被搬走（护栏） |
| `objectFamiliesKeepBehaviorAcrossRenameAndClone` | 视图改定义/改名/克隆；序列克隆/改名（`NEXTVAL`）；函数与过程克隆；触发器克隆后双触发、删克隆后单触发；唯一索引克隆后仍强制唯一；自定义类型建表引用后删表删类型；CHECK 约束拒绝非法值 |

本轮修复的缺陷：

1. **整库/单表转储丢失普通索引**（`ShellOracleDataDumpHandler`）：
   与达梦同源——表定义来自 `DBMS_METADATA.GET_DDL('TABLE', ...)`，不含普通索引，处理器没有
   对应的转储步骤。补 `dumpIndex(table)`：按表查索引 → `selectIndexDefinition` →
   `ShellOracleUtil.removeSchema` → 条件删除 + `CREATE`。
   回退该修复，`dumpsWholeSchemaAndRestoresByRunningFile` 报 `index should be restored`。
   注：Oracle 的 `selectIndexes` 本身已排除主键/唯一约束、LOB、域索引与函数索引，
   不需要像达梦那样额外过滤约束索引。
2. **`DROP INDEX` 的「不存在则跳过」漏了 `ORA-01418`**（`ShellOracleHelper.buildDropIfExistsSql`）：
   该模板只容忍 `-942/-2289/-4043/-4080/-32794`，而 Oracle 删不存在的索引用的是
   `ORA-01418`，于是转储里的索引段在目标库直接抛错。补上 `-1418`，并同步
   `isObjectNotExists` 的判定。
3. **Oracle 不允许同一列列表建两个索引**（用例写法，不是产品缺陷）：
   夹具已在 `(NAME)` 上建了索引，生命周期用例改用 `(MEMO)` 建唯一索引、
   `(NAME, AMOUNT)` 作克隆索引；这与达梦的限制同类，写入 skill 失败模式。

验证命令与结果：

```bash
mvn -o -Dtest=OracleDataWorkflowUiIntegrationTest -Doracle.test.mode=11g test   # 9 例通过
mvn -o -Dtest=OracleDataWorkflowUiIntegrationTest -Doracle.test.mode=23c test   # 9 例通过
mvn -o -Dtest='cn.oyzh.easyshell.oracle.*Test,cn.oyzh.easyshell.data.oracle.*Test' test
```

已知限制：

- **`defaultScope` 返回 `null`**（与达梦、DB2、MySQL 一致）：页面打开时需手动选模式。
- 转储产物一律剥掉模式限定，靠「运行文件由谁执行」决定落到哪个模式；因此跨模式还原必须换连接，
  不能用同一个连接改模式名（这是 Oracle 模式即用户的必然结果）。
- `DBMS_METADATA.GET_DDL` 的输出含 `STORAGE`/`TABLESPACE` 等物理子句，跨实例还原时若目标库
  没有同名表空间会失败（本轮两个实例都用 `USERS`，未触发）。

### 6.8 SQL Server

环境：`127.0.0.1:14333`，`sa/easyshell@2026`。
SQL Server 一个连接只对应一个库，页面「数据库」下拉项是 `库.模式` 组合作用域
（`SqlServerDataAdapter.scopeName/scopeDatabase/scopeSchema`）。
测试自建库 `EASYSHELL_SQLSRV_UI`，四个模式：夹具 `ES_UI`、传输目标 `ES_UI_T`、
整库还原 `ES_UI_R`、单表还原 `ES_UI_S`。

新增 `cn.oyzh.easyshell.data.sqlserver.SqlServerDataWorkflowUiIntegrationTest`（9 例）：

| 用例 | 覆盖 |
| --- | --- |
| `adapterMetadataReflectsLiveSchema` | `库.模式` 作用域拆装、`scopes()` 含夹具作用域、`defaultScope()` 带分隔符、版本；表/视图/序列/函数/过程/触发器/自定义类型七类对象族；`exportObjects` 只含物理表；表 5 列 |
| `exportsEveryFormatToChosenPath` | 8 种格式落到页面选定路径，SQL 校验表名，文本格式校验夹具值 |
| `importsEveryFormatThroughAdapter` | 5 种格式回灌 `t_import_*` 后重查行数与值（导入模式 `1`＝追加，目标表为空） |
| `dumpsWholeSchemaAndRestoresByRunningFile` | 整库转储 → **另一个模式**运行文件：表/视图/索引/触发器/序列/函数/过程/自定义类型/CHECK/数据全部恢复；恢复后的 CHECK 仍拒绝负值；触发器在目标模式触发且写入的是目标模式的审计表；源模式与源审计表均未污染 |
| `dumpStructureOnlySkipsRecords` | `dataType=1` 不写记录 |
| `dumpSingleTableWritesOnlyThatTable` | `dumpType=2` 单表转储不含审计表，可单独还原到空模式，索引随表定义一起恢复 |
| `transportsObjectsToAnotherSchema` | 七类对象族跨模式传输（表连数据、索引随表定义、序列重启到源当前值），目标模式重查 + 数据/函数求值/触发器行为校验 |
| `transportOnlyMovesSelectedObjects` | 只勾函数时，序列/表/视图/自定义类型都不能被搬走（护栏） |
| `objectFamiliesKeepBehaviorAcrossRenameAndClone` | 表克隆（带数据）/改名；视图改定义/改名/克隆；序列克隆/改名（`NEXT VALUE FOR`）；函数与过程克隆+改名；触发器新增后双触发、删除后单触发；唯一索引克隆后仍强制唯一；自定义类型建表引用后删表删类型；CHECK 拒绝负值 |

本轮修复的缺陷：

1. **传输忽略序列勾选**（`ShellSqlServerDataTransportHandler.transportSequences`）：
   该方法无条件按 `selectSequences` 全量传输，完全不读 `this.sequences`。
   页面 `collectObjects()` 每次都会把七类对象族全部传下来（未勾选为空列表），
   于是「只勾函数」的传输会把模式内所有序列一起搬走。改为勾选列表优先、`null` 才回退全量。
   回退该修复，`transportOnlyMovesSelectedObjects` 报
   `unselected sequence must not be transported expected null, but was:<SqlServerSequence@...>`。
   这与 PostgreSQL 是同一处缺陷，说明「传输处理器必须读选择字段」要逐方言核一遍。

验证命令与结果：

```bash
mvn -o -Dtest=SqlServerDataWorkflowUiIntegrationTest test   # 9 例通过，3.4s
mvn -o -Dtest='SqlServer*Test,cn.oyzh.easyshell.db.data.SqlServerDataScopeTest,cn.oyzh.easyshell.query.sqlserver.SqlServerQuerySourceTest' test
# 68 例通过（含既有 SqlServerIntegrationTest 18 例、SqlServerDesignUiTest 15 例、契约 12 例）
```

已知限制 / 观察：

- **适配器 `columns()` 对视图返回空**：实现走 `SYS.COLUMNS JOIN SYS.TABLES`，视图不在
  `SYS.TABLES` 里。当前唯一调用点是导出页（对象只来自物理表），所以不构成 UI 缺陷，
  与 PG 的「`exportObjects` 只返回物理表」同属「导出链路只处理表」的边界。
- **单表转储也会带上模式内全部自定义类型**：`doActionInternal` 的 `dumpType == 2` 分支
  先调 `dumpType()` 再转储目标表。自定义类型是表结构的依赖，这里是有意为之，
  但意味着「单表转储」并非严格只含一张表。
- 表的普通索引**不需要**额外转储步骤：`ShellSqlServerClient.showCreateTable` 末尾已经拼
  `CREATE [UNIQUE] [CLUSTERED|NONCLUSTERED] INDEX ...`，与 PostgreSQL 同构。
  这是排查达梦/Oracle 索引缺口时必须先确认的一点，否则会写出重复的 `CREATE INDEX`。

### 6.9 DB2

环境：`127.0.0.1:15000/TESTDB`，`db2inst1/easyshell`。
DB2 只有模式层级，页面「数据库」下拉项就是模式名，`Db2DataAdapter.defaultScope` 返回 `null`
（打开页面必须手选模式）。四个模式：夹具 `ESDB2UI`、传输目标 `ESDB2UIT`、
整库还原 `ESDB2UIR`、单表还原 `ESDB2UIS`。

测试需要先把 jcc 注册进测试态 provider（`JdbcDriverManager.importCustom` +
`DBConnManager.configureProvider`），与既有 DB2 测试保持一致。

新增 `cn.oyzh.easyshell.data.db2.Db2DataWorkflowUiIntegrationTest`（9 例）：

| 用例 | 覆盖 |
| --- | --- |
| `adapterMetadataReflectsLiveSchema` | 模式即作用域、`defaultScope` 为 `null`、版本；表/视图/序列/函数/过程/触发器/自定义类型七类对象族；`exportObjects` 只含物理表；表 5 列 |
| `exportsEveryFormatToChosenPath` | 8 种格式落到页面选定路径，SQL 校验表名，文本格式校验夹具值 |
| `importsEveryFormatThroughAdapter` | 5 种格式回灌 `T_IMPORT_*` 后重查行数与值（XML 的 NULL 与空串占位符解码也在校验范围内） |
| `dumpsWholeSchemaAndRestoresByRunningFile` | 整库转储 → **另一个模式**运行文件：表/视图/索引/触发器/序列/函数/过程/自定义类型/CHECK/数据全部恢复；CHECK 仍拒绝负值；触发器在目标模式触发且写目标模式的审计表；源模式与源审计表未污染 |
| `dumpStructureOnlySkipsRecords` | `dataType=1` 不写记录但仍带表 DDL（含 CHECK） |
| `dumpSingleTableWritesOnlyThatTable` | `dumpType=2` 单表转储不含审计表，可单独还原到空模式，索引随表恢复 |
| `transportsObjectsToAnotherSchema` | 七类对象族跨模式传输（表连数据、普通索引单独搬运），目标模式重查 + 数据/函数求值/触发器行为校验 |
| `transportOnlyMovesSelectedObjects` | 只勾函数时，序列/表/视图/自定义类型都不能被搬走（护栏；DB2 的传输处理器本来就按勾选分发，本轮确认无缺口） |
| `objectFamiliesKeepBehaviorAcrossRenameAndClone` | 表克隆（带数据）/改名；视图改定义/改名/克隆；序列克隆/改名（`NEXT VALUE FOR`）；函数与过程克隆+改名；触发器新增后双触发、删除后单触发；唯一索引克隆后仍强制唯一；自定义类型建表引用后删表删类型；CHECK 拒绝负值 |

本轮修复的缺陷（DB2 是缺口最多的一个方言）：

1. **建表定义完全不含 CHECK 约束**（`ShellDb2Helper.readTableConstraints`）：
   该方法的 `SYSCAT.TABCONST` 查询只取 `TYPE IN ('P','U')`，`TYPE='K'` 的检查约束被忽略，
   于是转储、传输、克隆都会静默丢 CHECK。补 `readCheckConstraints`，表达式从
   `SYSCAT.CHECKS.TEXT` 读，并剥掉末尾的语句终结符（否则生成的是 `CHECK (...;)`）。
2. **引用生成列的 CHECK 无法重建**：DB2 拒绝此类约束（`SQLCODE=-548` / `SQLSTATE=42621`），
   `CREATE TABLE` 与 `ALTER TABLE ADD CONSTRAINT` 都一样。`DEMO.COMPLEX_TYPES` 上就有一条
   `CHECK ("VIRTUAL_TEXT" = (VARCHAR_VALUE || '-virtual'))`，直接导致克隆与传输建表失败。
   这类约束的语义已由生成表达式本身保证，按生成列名跳过。
   回退该修复，`Db2ObjectLifecycleClientIntegrationTest` 报 `SQLCODE=-548`。
3. **整库转储丢序列**（`ShellDb2DataDumpHandler.dumpSequence`）：
   用了 `selectSequencesSimple`，而 DB2 只在 `param.isFull()` 时填充 `createDefinition`，
   于是 dump 里只有 `DROP SEQUENCE` 没有 `CREATE SEQUENCE`，还原后序列全部消失。
   改为 `DBSequenceSelectParam` 显式 `setFull(true)`。
4. **整库/单表转储与传输丢普通索引**：`getTableDefinition` 按 `SYSCAT` 重建列、主键/唯一约束、
   外键，不含普通索引。新增 `ShellDb2Client.selectPlainIndexNames`（排除 `UNIQUERULE='P'`
   与和 `P`/`U` 约束同名的支撑索引），转储补 `dumpIndex`、传输补 `transportIndexes`。
5. **XML 导入把 NULL 占位符写进数值列**（`ShellDb2DataImportHandler`）：
   XML 读取器用 `__EASYSHELL_NULL__` / `__EASYSHELL_EMPTY__` 区分 NULL 与空串，
   绑定参数路径会解码，但 DB2 的批量 SQL 路径直接拼字符串，导致
   `INSERT ... VALUES ('__EASYSHELL_NULL__')` 写进 `DECIMAL` 列，DB2 报 `SQLCODE=-420`。
   在拼 SQL 前按文件格式解码（XML 用 `decodeXmlValue`，定界文本用 `decodeDelimitedValue`）。
6. **索引定义为空时执行了空 SQL**（`ShellDb2Helper.getIndexDefinition`）：
   元数据接口有时只返回一个 `;`，`stripDefinitionTerminator` 之后才是真正的空定义，
   但判空发生在剥离之前，于是兜底的 `buildIndexDefinition` 被跳过，调用方执行空语句，
   DB2 报 `-4462 未使用标记来传递 SQL`。改为先剥离再判空，两侧调用点也加了空定义护栏。

验证命令与结果：

```bash
mvn -o -Dtest=Db2DataWorkflowUiIntegrationTest test            # 9 例通过，5.6s
mvn -o -Dtest='cn.oyzh.easyshell.db2.*Test,cn.oyzh.easyshell.data.db2.*Test' test
# 105 例通过（含既有 Db2ComplexTypeClientIntegrationTest 13 例、Db2ObjectLifecycleClientIntegrationTest 14 例、
# Db2DdlSyntaxTest 22 例、Db2IntegrationTest 20 例）
```

已知限制 / 观察：

- **`defaultScope` 返回 `null`**（与 Oracle、达梦、MySQL 一致）：页面打开时需手动选模式。
- DB2 的转储产物一律剥掉模式限定，跨模式还原靠「运行文件在哪个作用域执行」决定归属；
  因此没有 Oracle 那种「必须换连接」的限制。
- 单表转储同样会带上模式内全部自定义类型（`dumpType == 2` 分支先调 `dumpType()`），
  与 SQL Server 同构，属有意为之。
