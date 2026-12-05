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
| PostgreSQL | `PostgresqlClientContractIntegrationTest`（含序列/类型/克隆/模式改名） | `PostgresqlCustomTypeIntegrationTest`、`...DataFormat*Test` | 有 | 无 | 无 | 生成列/序列/触发器体 |
| Oracle | `OracleClientContractIntegrationTest` | `OracleComplexDataIntegrationTest`（12 例，含 UDT、虚拟列、序列、克隆） | 有 | 有 | 有（`OracleSqlLargeValueExportTest` 仅单测） | 有 |
| SQL Server | `SqlServerClientContractIntegrationTest` | `SqlServerIntegrationTest`（18 例，含 dump/run-file/全库 dump/传输/设计） | 有 | 有 | 有 | `SqlServerDesignUiTest` |
| DB2 | `Db2ObjectLifecycleClientIntegrationTest`（11 例全对象族） | `Db2ComplexTypeClientIntegrationTest`、`Db2TableDesignClientIntegrationTest` | 部分 | 部分 | 部分 | 有 |
| H2 | `H2ClientContractIntegrationTest` | `H2ComplexTableIntegrationTest`、`H2DesignAndDataTest` | 有 | 有 | 部分 | 有 |
| SQLite | `SqliteClientContractIntegrationTest`（10 例） | `SQLiteComplexDataIntegrationTest`、`SQLiteDesignAndDataTest` | 有 | 无 | 无 | 有 |
| 达梦 | `DamengClientContractIntegrationTest` | `DamengComplexDataIntegrationTest`、生成列 | 有 | 有 | 部分 | 有 |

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

（待填）

### 6.6 达梦

（待填）

### 6.7 Oracle

（待填）

### 6.8 SQL Server

（待填）

### 6.9 DB2

（待填）
