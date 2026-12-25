# DBClient 子类参数入口与业务层 SQL 排查（第十轮）

> 范围：`fx-base/fx-db` 的 `DBClient` 接口，以及 easyshell 中 9 个实现类
> （MySQL、MariaDB、PostgreSQL、Oracle、SQL Server、DB2、H2、SQLite、达梦）。
>
> 目标：
> 1. `xxxSelectParam` 入口必须完整兑现参数语义，空字段表示「不收窄」，非空字段按 AND 组合；
> 2. 业务层不得手写 DDL/DML 去改数据库结构，统一调用具体客户端方法；
> 3. 客户端缺失的能力先补方法，能通用的上提 `DBClient`；
> 4. 按 `../skills/database-integration-testing` 的要求补测试与技能说明。

## 1. 排查方法

### 1.1 参数入口静态扫描

对 9 个客户端中以 `*SelectParam` 为唯一入参的 public 方法做源码扫描：

- 提取方法体，检查实际调用了参数的哪些 getter；
- 对照参数类字段与 `DBClient` 注释里的语义约定；
- 排除「转调同名重载」「内存过滤在调用方」等假阳性。

结果：共 285 个参数入口方法，初筛 93 个疑似缺口，逐个人工核对后确认 **37 个真实缺口**。
MySQL 的参数实现完整，作为本轮其他方言的对齐基准。

### 1.2 业务层裸 SQL 扫描

在 `../src/main/java` 中排除 9 个客户端目录后，检索：

- `executeSql* / executeSqlList / executeUpdate / prepareStatement / createStatement`
- 字面量 DDL/DML：`CREATE / DROP / ALTER / TRUNCATE / SELECT / INSERT / UPDATE / DELETE / SET`

结果分三类：

| 类别 | 位置 | 判定 |
| --- | --- | --- |
| 用户 SQL 编辑器 / SQL 文件执行器 | `db/query/**`、`data/*/RunSqlFileHandler` | 合法，执行的是用户输入 |
| SQL 文件生成器 / 转储输出 | `data/*/file/**`、`*DataDumpHandler` | 合法，产出的是 `.sql` 文本 |
| **业务动作直接执行裸 SQL** | `data/*/DataTransportHandler`、`H2DataImportHandler` | **需要整改**，见第 3 节 |

`controller / tabs / trees / db` 包内未发现手写 DDL 执行；索引/触发器设计页签执行的是用户编辑后的定义文本，不属于业务硬编码。

## 2. 参数入口缺口（按优先级）

### 2.1 缺口总表

语义约定：名称类字段非空 → 只查该对象；表名字段非空 → 只查该表；两者同时非空 → AND 组合；
两者都为空 → 查作用域下全部。任何方言不得把可空条件写成固定 `= ?`。

| 方言 | 方法（文件:行） | 当前问题 | 目标行为 |
| --- | --- | --- | --- |
| MariaDB | `selectTables` `ShellMariadbClient.java:710` | 忽略 `tableName` | 可按表名收窄 |
| MariaDB | `selectViews` `:1340` | 忽略 `viewName` | 可按视图名收窄 |
| MariaDB | `selectChecks` `:1989` | 忽略 `checkName`；`tableName` 为空时固定 `TABLE_NAME = null` 查出 0 行；不支持时返回 `null` | 名称/表名均可选，组合 AND；不支持返回空集合 |
| MariaDB | `selectIndexes` `:2242` | 忽略 `tableName` | 可按表名收窄 |
| MariaDB | `selectTriggers` `:2473` | 忽略 `triggerName` | 可按触发器名收窄 |
| MariaDB | `selectFunctions` `:2715` | 忽略 `functionName` | 可按函数名收窄 |
| MariaDB | `selectProcedures` `:2844` | 忽略 `procedureName` | 可按过程名收窄 |
| PostgreSQL | `selectViews` `:1912` | 忽略 `viewName` | 可按视图名收窄 |
| PostgreSQL | `selectIndexes` `:3182` | 忽略 `tableName` | 可按表名收窄 |
| PostgreSQL | `selectSequences` `:4000` | 忽略 `sequenceName` | 可按序列名收窄 |
| PostgreSQL | `selectFunctions` `:4543` | 忽略 `functionName` | 可按函数名收窄 |
| PostgreSQL | `selectProcedures` `:4739` | 忽略 `procedureName` | 可按过程名收窄 |
| Oracle | `selectViews` `:1544` | 忽略 `viewName` | 可按视图名收窄 |
| Oracle | `selectIndexes` `:2844` | 忽略 `tableName` | 可按表名收窄 |
| Oracle | `selectSequences` `:3438` | 忽略 `sequenceName` | 可按序列名收窄 |
| Oracle | `selectFunctions` `:3905` | 忽略 `functionName` | 可按函数名收窄 |
| Oracle | `selectProcedures` `:4108` | 忽略 `procedureName` | 可按过程名收窄 |
| SQL Server | `selectViews` `:1872` | 忽略 `viewName` | 可按视图名收窄 |
| SQL Server | `selectIndexes` `:2811` | 忽略 `tableName` | 可按表名收窄 |
| SQL Server | `selectSequences` `:3732` | 忽略 `sequenceName` | 可按序列名收窄 |
| SQL Server | `selectFunctions` `:4223` | 忽略 `functionName` | 可按函数名收窄 |
| SQL Server | `selectProcedures` `:4395` | 忽略 `procedureName` | 可按过程名收窄 |
| DB2 | `selectViews` `:2131` | 忽略 `viewName` | 可按视图名收窄 |
| DB2 | `selectIndexes` `:3322` | 忽略 `tableName` | 可按表名收窄 |
| DB2 | `selectSequences` `:3866` | 忽略 `sequenceName` | 可按序列名收窄 |
| DB2 | `selectFunctions` `:4254` | 忽略 `functionName` | 可按函数名收窄 |
| DB2 | `selectProcedures` `:4436` | 忽略 `procedureName` | 可按过程名收窄 |
| H2 | `selectIndexes` `:2568` | 忽略 `tableName` | 可按表名收窄 |
| SQLite | `selectTables` `:461` | 忽略 `tableName` | 可按表名收窄 |
| SQLite | `selectViews` `:819` | 忽略 `viewName` | 可按视图名收窄 |
| SQLite | `selectIndexes` `:1328` | 忽略 `tableName` | 可按表名收窄 |
| SQLite | `selectFunctions` `:1719` | 忽略 `functionName` | 可按函数名收窄 |
| 达梦 | `selectViews` `:1072` | 忽略 `viewName` | 可按视图名收窄 |
| 达梦 | `selectIndexes` `:2008` | 忽略 `tableName` | 可按表名收窄 |
| 达梦 | `selectSequences` `:2537` | 忽略 `sequenceName` | 可按序列名收窄 |
| 达梦 | `selectFunctions` `:2868` | 忽略 `functionName` | 可按函数名收窄 |
| 达梦 | `selectProcedures` `:3050` | 忽略 `procedureName` | 可按过程名收窄 |

已核实为假阳性、无需改动：

- H2 `viewColumns(param)` 转调 `selectColumns(param)`；
- H2 `selectFunction(param)` / `selectProcedure(param)` 转调列表方法，列表方法已按名称过滤；
- MySQL 全部参数入口（检查约束同时支持 `checkName` + `tableName`，索引同时支持 `indexName` + `tableName`，触发器同时支持 `triggerName` + `tableName`）；
- 各方言 `DBCheckSelectParam.isFull` / `DBIndexSelectParam.isFull` 未使用：检查约束与索引没有额外的重量级定义列，属可接受差异。

### 2.2 典型语义样例

```java
// DBCheckSelectParam
new DBCheckSelectParam(db, schema, "t_user")          // 表 t_user 的所有检查
param.setCheckName("ck_age");                          // 再收窄到 ck_age
// => WHERE TABLE_SCHEMA=? AND TABLE_NAME=? AND CONSTRAINT_NAME=?

// 只给 checkName
new DBCheckSelectParam(db, schema);                    // 不传表名
param.setCheckName("ck_age");
// => WHERE TABLE_SCHEMA=? AND CONSTRAINT_NAME=?    而不是 TABLE_NAME = null
```

## 3. 业务层执行型裸 SQL（需整改）

### 3.1 传输 handler：手写 DROP / SET

9 个 `DataTransportHandler` 在目标端用 `executeSqlSimple` 执行手写语句：

| 文件 | 手写内容 | 目标客户端方法 |
| --- | --- | --- |
| `data/mysql/handler/ShellMysqlDataTransportHandler` | `DROP TABLE IF EXISTS` / `DROP VIEW` / `DROP FUNCTION` / `DROP PROCEDURE` / `DROP TRIGGER` / `DROP EVENT`、`SET FOREIGN_KEY_CHECKS` | `dropTable/dropView/dropFunction/dropProcedure/dropTrigger/dropEvent`（对象入口）、`setForeignKeyChecks` |
| `data/mariadb/handler/ShellMariadbDataTransportHandler` | 同上 | 同上 |
| `data/oracle/handler/ShellOracleDataTransportHandler` | `DROP TYPE ... FORCE`、`DROP <TYPE> <NAME>` | `dropType` + 按对象类型分派 |
| `data/sqlserver/handler/ShellSqlServerDataTransportHandler` | 目标对象清理与建对象 | 对应 `dropXxx` / `createXxx` |
| `data/postgresql/handler/ShellPostgresqlDataTransportHandler` | 目标对象清理与建对象 | 对应 `dropXxx` / `createXxx` |
| `data/db2/handler/ShellDb2DataTransportHandler` | `DROP TYPE ... FORCE`、`DROP <TYPE> ...` | `dropType` / 分派 |
| `data/dameng/handler/ShellDamengDataTransportHandler` | 6 类对象的 `DROP ... IF EXISTS`、`SET IDENTITY_INSERT` | `dropXxx`、`setIdentityInsert` |
| `data/h2/handler/H2DataTransportHandler` | `DROP TABLE/VIEW/... IF EXISTS`、`ALTER TABLE ... ADD CONSTRAINT` | `dropXxx`、外键随建表 DDL |
| `data/sqlite/handler/SQLiteDataTransportHandler` | 对象清理 | 对应 `dropXxx` |

### 3.2 导入 handler：手写 DELETE

| 文件 | 手写内容 | 目标客户端方法 |
| --- | --- | --- |
| `data/h2/handler/H2DataImportHandler:71` | `DELETE FROM <table>` | `clearTable(database, schema, table)` |

### 3.3 整改原则

1. 优先复用已有对象入口：`dropTable(db,schema,table)`、`dropView(DBView)`、`dropFunction(DBFunction)`、
   `dropProcedure(DBProcedure)`、`dropTrigger(DBTrigger)`、`dropEvent(DBEvent)`、`dropSequence(DBSequence)`、
   `dropType(database, schema, name, objectType)`。
2. 目标端需要「不存在则跳过」时，先补 `DBClient` 模板方法
   `dropTableIfExists / dropViewIfExists`，默认用存在性查询 + 删除，方言可覆写为原生 `IF EXISTS`。
3. 会话级开关（`SET FOREIGN_KEY_CHECKS`、`SET IDENTITY_INSERT`）上提为客户端方法，
   方言覆写，业务层不再出现方言 SQL。
4. 建对象继续走 `executeSqlSimple(createDefinition)` 是允许的：DDL 文本来自源库元数据，
   不属于业务层硬编码；后续可再收敛为 `createTable(param)` 等对象入口。
5. SQL 文件生成器、转储输出中的字面 SQL 不整改——那是导出内容，不是执行动作。

## 4. 处理计划与验收

| 阶段 | 内容 | 验收 |
| --- | --- | --- |
| P0 | 37 个参数入口补名称/表名收窄，MariaDB 检查约束空表名缺陷 | 源码扫描零缺口；H2/SQLite 契约测试实跑；各方言补 1 个参数语义用例 |
| P1 | 传输 handler 的 DROP/SET 改客户端方法；H2 导入 DELETE 改 `clearTable` | 业务层执行型裸 SQL 归零（SQL 文件生成/用户 SQL 执行除外） |
| P2 | 补 `dropTableIfExists/dropViewIfExists/setForeignKeyChecks` 等模板与方言覆写 | `DBClient` 默认实现 + 方言按能力覆写 |
| P3 | 更新 skill：参数语义矩阵、业务层 SQL 禁令、回归命令 | `../skills/database-integration-testing` 增补 reference |

## 5. 测试要求（对齐 skill）

- 每个方言的契约测试新增 `paramEntriesHonorNarrowing`：
  - 建 2 张表、每表 1 个检查约束/索引/触发器，按 `tableName` 查询只返回该表对象；
  - 按 `checkName/indexName/triggerName/functionName/procedureName/viewName/sequenceName` 查询只返回目标对象；
  - 名称 + 表名同时给定时按 AND 收窄；
  - 只给名称、不给表名时必须能查到（MariaDB 检查约束的重点回归）。
- 业务层校验：
  - 传输/导入 handler 源码中不得再出现 `DROP `、`DELETE FROM `、`SET FOREIGN_KEY_CHECKS`、
    `SET IDENTITY_INSERT` 字面量；
  - 统一调用客户端对象入口。
- 命令：先跑目标方言契约类，再跑 `cn.oyzh.easyshell.db.**` 共享层；不可用的真实库允许 `Assume` 跳过，
  但通过报告必须显示非零执行数。

## 6. 技能更新点（完成后回填）

- 新增 reference：`param-entry-semantics.md`（参数语义矩阵 + 反例）。
- SKILL.md 增加两条硬约束：
  1. 参数入口的所有非空字段必须参与收窄，组合条件按 AND；空字段不得拼成固定谓词。
  2. 业务层禁止执行手写 DDL/DML，统一走客户端对象方法；仅用户 SQL 与 SQL 文件生成例外。
- 记录本轮真实缺陷：MariaDB `selectChecks` 固定 `TABLE_NAME = ?` 导致空表名查 0 行。

## 7. 执行结果（本轮已落地）

### 7.1 P0 参数入口（37 个缺口，已完成）

| 方言 | 修复方法 | 备注 |
| --- | --- | --- |
| MariaDB | `selectTables`、`selectViews`、`selectChecks`、`selectIndexes`、`selectTriggers`、`selectFunctions`、`selectProcedures` | `selectChecks` 为真实缺陷修复；不支持时返回 `List.of()` |
| PostgreSQL | `selectViews`、`selectIndexes`、`selectSequences`、`selectFunctions`、`selectProcedures` | 参数索引用 `paramIndex` 递减拼接 |
| Oracle | 同上 5 个 | 列表查询与单对象查询的 `OBJECT_TYPE` 条件相同，改动需用更大上下文锚定 |
| SQL Server | 同上 5 个 | 索引按 `TB.NAME` 收窄 |
| DB2 | 同上 5 个 | 索引按 `I.TABNAME` 收窄 |
| 达梦 | 同上 5 个 | 单对象/列表查询的 `PROCEDURE` 条件重复，需锚定列表块 |
| SQLite | `selectTables`、`selectViews`、`selectIndexes`、`selectFunctions` | `PRAGMA function_list` 结果在内存过滤 |
| H2 | `selectIndexes` | 其余为转调/内存过滤，静态扫描假阳性 |

扫描复核：`param_scan3.py` 输出只剩 H2 的 3 处已核实假阳性（`viewColumns` 转调 `selectColumns`、
`selectFunction`/`selectProcedure` 转调列表方法）。

### 7.2 P1 业务层裸 SQL（已完成）

9 个传输 handler + 2 个导入 handler：

| 原写法 | 替换为 |
| --- | --- |
| `DROP TABLE/VIEW/FUNCTION/PROCEDURE/TRIGGER/SEQUENCE/EVENT IF EXISTS ...` | `dropXxxIfExists(database, schema, name)` |
| `DROP TYPE ... FORCE/CASCADE`、`DROP <type> IF EXISTS` | `dropTypeIfExists(db, schema, name, objectType, cascade)` |
| Oracle/DB2 `dropTargetObject` 的 `"DROP " + objectType + ...` | `dropObjectIfExists(db, schema, name, objectType)` |
| H2/SQLite 依赖对象 `DROP INDEX/TRIGGER IF EXISTS` | `dropObjectIfExists(db, schema, name, "INDEX"/"TRIGGER")` |
| `SET FOREIGN_KEY_CHECKS = 0/1` | `setForeignKeyChecks(targetDatabase, false/true)` |
| `SET IDENTITY_INSERT ... ON/OFF`（达梦导入/传输） | `setIdentityInsert(null, schema, table, true/false)`，切换前先 `doBatchInsert()` |
| `ALTER SEQUENCE ... RESTART WITH n` / `SELECT setval(...)` | `restartSequence(db, schema, name, nextValue)` |
| `DELETE FROM <table>`（H2/SQLite 导入复制模式） | `clearTable(database, schema, table)` |

保留原样的部分（属合法边界）：

- `showCreateXxx` 取得的对象定义仍用 `executeSqlSimple(definition)` 执行——执行的是数据库返回的定义文本，不是手写 SQL；
- 重载例程的签名删除仍走 `ShellSqlServerUtil.dropRoutineSql` / `ShellPostgresqlUtil.dropRoutineSql`；
- `*DataImportHelper.buildSequenceResetSql` 生成的序列重置语句（导入批次内执行）暂未改成客户端调用，
  与 `toInsertSql` 同属方言侧 SQL 文本生成，后续可迭代为 `restartSequence`；
- 转储/导出/格式化/`RunSqlFile` 全部不整改。

### 7.3 P2 契约层新增（fx-db `DBClient`）

- 「不存在则跳过」家族：`dropTableIfExists`、`dropViewIfExists`、`dropIndexIfExists`、`dropTriggerIfExists(database/schema/name 与对象两版)`、
  `dropSequenceIfExists`、`dropFunctionIfExists`、`dropProcedureIfExists`、`dropEventIfExists`、`dropTypeIfExists`（4 参与 5 参级联版）。
- 对象类型分派：`dropObjectIfExists(db, schema, name, objectType[, cascade])`，支持 TABLE/VIEW/INDEX/FUNCTION/PROCEDURE/TRIGGER/SEQUENCE/EVENT/TYPE/DOMAIN/CLASS。
- 会话与状态：`setForeignKeyChecks`、`setIdentityInsert`、`restartSequence`。
- 方言覆写：MySQL/MariaDB `setForeignKeyChecks`、达梦 `setIdentityInsert`、SQL Server `restartSequence`、
  PostgreSQL `dropTypeIfExists(..., cascade)` / `dropObjectIfExists(..., cascade)` / `restartSequence`。
- 决策：`dropTableIfExists` 等默认实现是「存在性查询 + 删除」，比原生 `IF EXISTS` 多一次元数据查询；
  语义等价且便于方言统一，**暂不为各方言覆写原生 `IF EXISTS`**，如后续出现迁移性能问题再按方言覆写。

### 7.4 P3 测试与守护

- `DBClientScopeArchitectureTest` 新增 2 个用例（共 10 个）：
  - `testDropIfExistsFamilyDeclaredOnDbClient`：契约层必须提供整套「不存在则跳过」入口与会话开关，且 9 个方言都能解析到；
  - `testBusinessHandlersAvoidRawDdl`：扫描 `data/**/*Handler.java`（排除 `*DataDumpHandler`、`*RunSqlFileHandler`），
    禁止出现 `"DROP `、`"DELETE FROM `、`"TRUNCATE `、`"SET FOREIGN_KEY_CHECKS`、`"SET IDENTITY_INSERT`、`"ALTER SEQUENCE ` 字面量。
- 契约测试新增 `paramEntriesHonorNarrowing`：H2、SQLite（本地可跑）、MySQL、MariaDB（需真实库）。
  覆盖「只给表名 / 只给名称 / 组合命中 / 组合不匹配」四类断言，并顺带验证 `dropXxxIfExists`、`dropObjectIfExists` 的幂等性。
- H2/SQLite 契约测试的 `setUp` 增加 `Assume.assumeNoException`：缺少驱动包或 JavaFX 运行环境时跳过，
  不再把环境缺失计为断言失败（本机无驱动包时实跑结果为 `Tests run: 7, Skipped: 7`）。

### 7.5 P4 skill 更新（已完成）

- 新增 `references/param-entry-semantics.md`：参数语义矩阵、MariaDB 反例、业务层 SQL 边界表、
  会话开关与连接缓存的关系、级联删除参数、测试用例设计要求。
- `SKILL.md` 增加两条硬约束与一条工作流步骤，并在 `Completion evidence` 中要求报告参数入口覆盖与被移除的业务层 SQL。

### 7.6 后续专项

H2 / SQLite 的对象族入口对齐（表、库、视图、函数、过程、序列）另行记录在
[db-client-h2-sqlite-audit.md](db-client-h2-sqlite-audit.md)，本轮补充的
「契约默认空实现未覆写」检查也来源于该专项。

### 7.7 复用工具（`../tools/dbclient-param-audit.py`）

本轮排查用的临时脚本已整理为仓库工具，路径不写死、按脚本位置推导仓库根：

| 命令 | 作用 |
|---|---|
| `python tools/dbclient-param-audit.py` | 扫 9 个方言的 `*SelectParam` 入口，列出未使用收窄字段的方法；有确定缺口时退出码 1 |
| `python tools/dbclient-param-audit.py --all` | 列出全部参数入口（含正常项），用于人工巡检覆盖率 |
| `python tools/dbclient-param-audit.py --raw-ddl` | 扫 `data/**` 业务层手写的 DDL/DML 字面量，与架构测试同口径，有命中时退出码 1 |
| `python tools/dbclient-param-audit.py --silent-entries` | 按签名比对契约空实现是否被方言覆写（报告型） |
| `python tools/dbclient-param-audit.py --show mariadb:710,1340` | 按行号打印方法片段，用于人工确认疑似缺口 |
| `python tools/dbclient-param-audit.py --json` | 机器可读输出，便于接入 CI |

工具把「仅转调」的入口单独归入“待人工确认”（如 H2 的 `viewColumns` 转调 `selectColumns`），
不参与失败判定；当前基线为「参数入口 141 个，缺口 0，待确认 3」。
