# DBClient 子类实现补全与查询参数收窄

> 日期：2026-12-05
> 范围：`fx-db/DBClient` 通用模板层、`fx-db/param` 查询参数、easyshell 八个数据库客户端（MySQL、PostgreSQL、SQL Server、DB2、Oracle、达梦、H2、SQLite）
> 目标：把「默认空实现」尽量变成「通用有效实现」，把「方言重复代码」降到只保留差异，把 `param` 里的可选字段真正用起来。

## 1. 分层原则

1. **能由其它契约方法推导的，一律上移到 `DBClient` default**。子类只在方言 SQL 或连接划分不同时才覆写。
2. **数据库能力不存在时保持默认，不硬写**。MySQL 无序列、无自定义类型；Oracle/达梦是单库实例，没有 JDBC 层的建库/删库；MySQL、SQLite 无表空间。这些方法保留接口默认值并补注释，不伪造结果。
3. **`dbName + schema` 是通用作用域**，客户端直接用于 SQL 条件或连接选择，不做额外判断；`tableName` / `checkName` / `triggerName` 等是可选收窄条件，**必须用「非空才拼 AND」**，不能写成固定 `= ?`。
4. `full` 只控制重量级补充信息（建表语句、触发器定义、例程参数），不能影响过滤条件。

## 2. `DBClient` 新增的通用默认实现

| 方法 | 通用实现方式 |
|---|---|
| `database(name)` | 从 `selectDatabases()` 按名称匹配 |
| `schema(dbName, schema)` | 从 `selectSchemas(dbName)` 按名称匹配 |
| `selectPrimaryKeys(db, schema, table)` | 从 `selectColumns(...)` 筛 `isPrimaryKey()` |
| `existAutoIncrement(...)` | 从 `selectColumns(...)` 判断 `getAutoIncrement()` |
| `selectForeignKeyTables(...)` | 遍历简表 + `selectForeignKeys(...)` 非空筛选 |
| `showCreateTrigger(...)` | `selectTriggers(param)` 按名称匹配，`createDefinition` 优先、`definition` 兜底 |
| `showCreateType(...)` | `selectTypes(param)` 按名称匹配取 `createDefinition` |
| `existType(...)` | 基于 `selectTypes(param)` 匹配 |
| `showCreateTable(...)` | 从完整模式 `selectTable(...)` 取 `createDefinition` |
| `showCreateView(...)` | 从完整模式 `selectView(...)` 取 `definition` |
| `showCreateSequence(...)` | 从 `selectSequence(...)` 取 `createDefinition` |
| `getGeneratedKeys(Statement)` | 读 JDBC 生成键第一列 |
| `insertBatch(db, schema, list, newConnection)` | 事务批量执行并返回语句数 |
| `dropView(DBView)` / `clearTable` / `truncateTable` / `dropTable` | 通用 DDL/DML，方言有附加子句时再覆写 |
| `selectSequence(param)` | 从 `selectSequences(param)` 按名称匹配 |
| `sequenceSize(...)` | `selectSequencesSimple(...).size()` |
| `selectViews(param)` | 默认由 `null` 改为 `List.of()`，避免调用方 NPE |
| `selectIndexes(db, schema, table)` | 把 `tableName` 写入 `ShellIndexSelectParam` 下传给方言 |

`ShellIndexSelectParam` 同步新增 `tableName` 字段（原先只有 `indexName`），使索引查询可以按表收窄。

## 3. 参数语义矩阵（本次已落实）

| 参数类 | 必填作用域 | 可选收窄字段 | 语义 |
|---|---|---|---|
| `DBCheckSelectParam` | dbName + schema | `tableName`、`checkName` | 都不填＝作用域内全部检查；填表＝该表全部检查；再填名＝单个检查 |
| `DBForeignKeySelectParam` | dbName + schema | `tableName` | 不填＝作用域内所有外键（按表分组），填表＝该表外键 |
| `ShellTableSelectParam` | dbName + schema | `tableName`、`full` | 不填表名＝全部表 |
| `ShellViewSelectParam` | dbName + schema | `viewName`、`full` | 同上 |
| `ShellIndexSelectParam` | dbName + schema | `tableName`、`indexName` | 不填表名＝全库索引；未指定索引名时排除主键索引（MySQL） |
| `ShellTriggerSelectParam` | dbName + schema | `tableName`、`triggerName` | 表名与触发器名可组合 |
| `ShellFunctionSelectParam` / `ShellProcedureSelectParam` | dbName + schema | 对应名称、`full` | 按名称收窄 |
| `ShellSequenceSelectParam` | dbName + schema | `sequenceName`、`full` | 按名称收窄 |
| `ShellTypeSelectParam` | dbName + schema | `typeName` | 按名称收窄 |
| `ShellRecordSelectParam` | dbName + schema + `tableName` | `start`/`limit`/`columns`/`filters`/`primaryKey` | 记录分页与过滤 |

## 4. 各客户端改动

### 4.1 MySQL（`ShellMysqlClient`）

- `selectTables(param)`：新增 `tableName` 条件（原实现忽略该字段，始终整库查询）。
- `selectChecks(param)`：`tableName` 由固定条件改为可选；新增 `checkName`；结果表名取自 `TABLE_NAME` 而不是入参（整库查询时原实现会把表名写成 `null`）。
- `selectTriggers(param)`：合并原 if/else 双 SQL，支持 `tableName` + `triggerName`。
- `selectViews(param)`：新增 `viewName` 条件。
- `selectIndexes(param)`：新增 `tableName` 条件；参数绑定改为索引推进，避免条件组合错位。
- `selectForeignKeys(param)`：`tableName` 改为可选（原实现表名为空时 `TABLE_NAME = null` 恒查不到）。
- `selectFunctions` / `selectProcedures`：新增函数名/过程名条件。
- 新增 `createSchema` / `alterSchema` / `dropSchema`：MySQL 中 SCHEMA 即 DATABASE，创建与删除复用 `CREATE/DROP DATABASE`；`alterSchema` 返回 false 并注释说明「模式无独立属性」。

### 4.2 PostgreSQL（`ShellPostgresqlClient`）

- `selectTables`：新增 `tableName` 条件。
- `selectChecks`：`tableName` 改为可选，新增 `checkName`；结果集补 `C.RELNAME AS TABLE_NAME`。
- `selectForeignKeys`：`tableName` 改为可选；结果补 `TC.RELNAME AS TABLE_NAME`；聚合键改为 `表名.约束名`（同模式不同表可重名）。
- `selectTriggers`：合并 if/else 双 SQL，支持 `tableName` + `triggerName`。

### 4.3 SQL Server（`ShellSqlServerClient`）

- `selectTables`：新增 `tableName` 条件。
- `selectChecks`：`tableName` 改为可选，新增 `checkName`，结果补 `T.NAME`。
- `selectForeignKeys`：`tableName` 改为可选，结果补 `T.NAME`，聚合键带表名。
- `selectTriggers`：合并双 SQL，支持 `tableName` + `triggerName`。

### 4.4 DB2（`ShellDb2Client`）

- `selectTables`：新增 `tableName` 条件。
- `selectChecks`：`tableName` 改为可选，新增 `checkName`，结果补 `TABNAME`。
- `selectForeignKeys`：`tableName` 改为可选，结果补 `R.TABNAME`，聚合键带表名。
- `selectTriggers`：合并双 SQL，支持 `tableName` + `triggerName`。

### 4.4 Oracle / 达梦

- `selectTables`：新增 `tableName` 条件。
- `selectChecks`：`tableName` 改为可选，新增 `checkName`（`ALL_CONSTRAINTS.CONSTRAINT_NAME`）。
- `selectForeignKeys`：`tableName` 改为可选，结果补 `AC.TABLE_NAME`，聚合键带表名。
- `selectTriggers`：合并 `param.getTableName() == null` 的 if/else 双 SQL，支持表名 + 触发器名。

### 4.5 H2 / SQLite

- `selectChecks`：表名为空时遍历作用域下所有表解析（原实现会把空表名直接送进 `showCreate`/`canonicalObjectName`，静默返回空）；新增 `checkName` 过滤。
- `selectForeignKeys`：表名为空时遍历所有表合并（同上）。
- H2 的 `selectChecks` 结果表名取自 `TC.TABLE_NAME`，不再回填入参。

## 5. 能力差异（保持默认，不实现）

| 能力 | 不实现的方言 | 原因 |
|---|---|---|
| 序列 | MySQL、SQLite | 数据库无序列对象 |
| 自定义类型 | MySQL、PostgreSQL、SQL Server、H2、SQLite | 无 Oracle 风格 `CREATE TYPE` |
| 建库/改库/删库 | Oracle、达梦 | 单库实例，JDBC 层无此操作；DB2 为实例级命令（原有注释） |
| 表空间 | MySQL、SQLite | 无独立表空间概念 |
| 独立模式 | MySQL | SCHEMA 与 DATABASE 同义，已映射到库操作 |
| 触发器 | — | 八库均支持并已补齐名称/表名收窄 |

## 6. 回归结果

- 编译：`mvn -o -q compile` 通过（fx-db 已 `install`）。
- 综合回归：`-Dtest='cn.oyzh.easyshell.h2.**,cn.oyzh.easyshell.sqlite.**,cn.oyzh.easyshell.driver.**,cn.oyzh.easyshell.db.**'` → **319 例，0 失败，1 例既有 Skip**。
- 契约测试 `DBClientScopeArchitectureTest` 7/7 通过。

## 7. 遗留

- 部分方言的 `selectIndexes(param)` 尚未把 `tableName` 下推到 SQL（MySQL 已下推），其余方言仍依赖 `DBClient.selectIndexes(db, schema, table)` 的外层过滤，**正确但多查了数据**。
- 各库 `xxxSimple(...)` 覆写暂未逐条删除：多数实现带有方言连接/作用域差异（如 SQL Server 需要 database 建连、H2 需要 `schemaName` 归一），统一改走默认会改变行为，保留为「有差异的覆写」。
- `charsets()` 仅 MySQL 实现；其余方言字符集是库级属性，保持空列表。

## 8. 多参数入口收敛（第二轮）

按「查询参数对象为唯一入口」的口径，把剩余仍有子类重复实现的「多参数列表」方法一并下线：

| 方法 | 处理 |
|---|---|
| `selectColumns(dbName, schema, objectName)` | `DBClient` 注释下线；H2、SQLite 把原三参实现合并进 `selectColumns(DBColumnSelectParam)`（归一化与列级库/模式回填都落到参数版） |
| `selectTypes(database, schema)` | `DBClient` 注释下线；PostgreSQL 把原两参的完整 DDL 构造合并进 `selectTypes(DBTypeSelectParam)`，并支持 `typeName` 收窄 |
| `selectSequence(database, schema, sequenceName)` | `DBClient` 注释下线；DB2、Oracle 把原两参实现改写为参数版，H2 / PostgreSQL / SQL Server 删除纯委派重载 |
| `selectSequence(schema, sequenceName)`（单作用域遗留） | DB2、Oracle、PostgreSQL、SQL Server 一并删除，调用点改用参数对象 |
| `selectPrimaryKeys(schema, tableName)` / `existAutoIncrement(schema, tableName)`（单作用域遗留） | PostgreSQL、SQL Server 删除纯委派壳；Oracle 的两个真实实现并入三参契约（单库实例，库参数仅用于连接定位） |

调用点改造：`selectColumns` / `selectSequence` / `selectTypes` 共约 250 处改为 `new DBxxxSelectParam(...)`（含带泛型见证的调用），覆盖 8 个客户端、树节点、数据搬运 handler、数据适配器与集成测试。

契约测试同步：`DBClientScopeArchitectureTest` 的 `PARAM_ONLY_METHODS` 增补 `selectColumns`、`selectSequence`，新增 `PARAM_ONLY_SCOPE_METHODS`（`selectTypes`）做反向断言；`ShellTypeSharedTest` 改为只断言参数版。

回归：`-Dtest='cn.oyzh.easyshell.h2.**,cn.oyzh.easyshell.sqlite.**,cn.oyzh.easyshell.db.**,cn.oyzh.easyshell.driver.**'` → **319 例，0 失败，1 例既有 Skip**。

保留未动：`selectTable` / `selectView` / `selectIndexes` / `selectChecks` / `selectForeignKeys` / `selectFunction` / `selectProcedure` 等多参数入口，子类均无重复实现，只是 `DBClient` 的委派默认，删除收益为零、改动面数百处，暂留。

## 9. selectTriggerDefinition 并入 showCreateTrigger（第三轮）

两个方法是同一能力的双入口：`selectTriggerDefinition` 在各库都只是 `stripTerminator(showCreateTrigger(...))` 的包装，H2 则是 `stripTerminator(showCreate(...))`。按「保留 showCreateTrigger」统一：

- `DBClient`：注释下线 `selectTriggerDefinition(database, schema, triggerName)`；`showCreateTrigger(...)` 的默认实现改为原 `selectTriggerDefinition` 的逻辑（`selectTriggers(param)` 按名称匹配，优先 `createDefinition`，退回 `definition`）。
- 8 个客户端：删除 `selectTriggerDefinition` 覆写（Dameng、DB2、Oracle、PostgreSQL、SQLServer、MySQL、MariaDB、SQLite）。
- H2：把原 `selectTriggerDefinition` 改写成 `showCreateTrigger(database, schema, triggerName)`，内部复用 `showCreate(null, schemaName(...), name)`。
- UI 层：`ShellTriggerTarget.selectTriggerDefinition(String)` 更名为 `triggerDefinition(String)`（语义为「去终止符、可直接编辑的定义」），三个树节点实现改为 `stripTerminator(client.showCreateTrigger(...))`；`renameTrigger`/`cloneTrigger`/触发器设计页签同步改名。
- 测试：`ShellTriggerSharedTest` 改为断言 `showCreateTrigger` 存在、`selectTriggerDefinition` 不存在；`Db2ObjectLifecycleClientIntegrationTest` 改用 `showCreateTrigger`。

回归：`h2.** + sqlite.** + db.** + driver.**` → **319 例，0 失败，1 例既有 Skip**。

## 10. selectTypeDefinition 更名 showCreateType（第四轮）

与 `showCreateTrigger` 命名口径对齐，类型定义查询统一走 `showCreateType`：

- `DBClient`：`selectTypeDefinition(database, scope, typeName)` 下线（原两处注释块合并为一行下线说明），新增默认实现 `showCreateType(database, schema, typeName)`，逻辑不变（`selectTypes(param)` 按名称匹配取 `createDefinition`）。
- 客户端：Oracle、达梦、DB2、SQL Server、PostgreSQL 的五处覆写更名 `showCreateType` 并补 `@Override`；DB2 的 `cloneType`/`renameType` 内部调用同步改名，顺手删掉 `showCreateType` 里未使用的 `scope` 局部变量。
- UI 层：`ShellTypeTarget.selectTypeDefinition(String)` 更名 `showCreateType(String)`（语义为「可直接展示/改写的 DDL」），`renameType`/`cloneType` 默认方法、5 个模式树节点实现、类型设计页签 `initInfo()` 同步改名。
- 测试：`ShellTypeSharedTest` 改为正向断言 `showCreateType`、反向断言 `selectTypeDefinition` 不存在；`ShellTypeRenameSafetyTest` 桩方法与 `Db2ObjectLifecycleClientIntegrationTest` 调用同步改名。

回归：`h2.** + sqlite.** + db.** + driver.**` → **319 例，0 失败，1 例既有 Skip**。

## 11. selectParentTables 收敛为库级三参模板（第五轮）

原两参 `selectParentTables(schema, table)` 只是 `selectParentTables(null, schema, table)` 的转发，而三参在 DBClient 里是空实现、5 个客户端各写一份完全相同的「查外键取引用表」逻辑。

- `DBClient`：下线两参入口（注释一行说明），三参 `selectParentTables(database, schema, table)` 改为通用实现——构造 `DBForeignKeySelectParam` + `applyScope`，`selectForeignKeys(param)` 取 `getReferencedTable()`，过滤空值并去重。
- 客户端：删除 PostgreSQL、Oracle、达梦、DB2 的两参覆写，以及 SQL Server 的两参壳 + 三参实现（逻辑与模板完全一致，无方言差异）。H2、SQLite 也从「返回空列表」自动获得正确结果。
- 调用点：`ShellPostgresqlUtil` / `ShellOracleUtil` / `ShellDamengUtil` / `ShellDb2Util` / `ShellSqlServerUtil` 的表排序逻辑共 9 处改为三参（单库场景传 `null` 库名，或沿用已有 `database` 变量）。
- 契约测试：`OBJECT_SCOPE_METHODS` 增补 `selectParentTables`，新增 `OBJECT_PAIR_ONLY_METHODS = {selectParentTables}` 反向断言各客户端不再声明 `(schema, objectName)` 两参。

回归：`h2.** + sqlite.** + db.** + driver.**` → **319 例，0 失败，1 例既有 Skip**。

## 12. 函数/过程/表的 Simple 查询回归模板（第六轮）

`selectFunctionsSimple`、`selectFunctionSimple`、`selectProceduresSimple`、`selectProcedureSimple`、`selectTableSimple` 在 `DBClient` 都已有模板（构造查询参数 + `full=false` + `applyScope` + 转调 `selectXxx(param)`），但 7 个客户端仍各自写了一份相同的参数装配。

- 删除 23 处覆写：MySQL 4、MariaDB 4、PostgreSQL 4、SQL Server 4、DB2 2、Oracle 2（`selectProceduresSimple` + `selectTableSimple`）、SQLite 3（`selectTableSimple` + 两个函数 Simple）。
- 差异化写法随覆写消失：MySQL/MariaDB 手写 `scopeOf` 后置 `dbName`；Oracle/DB2 手写 `scopeOf` 后置 `schema`；SQL Server 显式把 `dbName` 置空；SQLite 用 `databaseName` 归一化——这些正是 `applyScope` 的职责，方言差异由 `DBDialect.supportDatabase()/supportSchema()` 表达。
- SQLite 的 `selectFunction(DBFunctionSelectParam)` 原先依赖本类 `selectFunctionsSimple` 的具体返回类型，补 `<SQLiteFunction>` 泛型见证。
- 判定为「保留」的同类候选（有方言语义，不是纯重复）：`existTrigger`/`existType`（各自做 `scopeOf`/`databaseName` 折算后同时写 dbName 与 schema，模板目前只直传库与模式，改成 `applyScope` 会改变 PostgreSQL/SQL Server 的连接定位，需实机验证）、`tableSize`/`viewSize`（方言直接 `COUNT`，比模板遍历表列表快）、`showCreateTable/View/Trigger/Type/Sequence`（方言 DDL 拼装）、`dropView`/`dropIndex`/`insertBatch`（转调方言重载）、`executeSqlSimple`（事务/自动提交/分批策略不同）、`executeSqlRaw`（H2/SQLite 忽略 name 走自有单参执行）、`clearTable/dropTable/truncateTable`（`requireExistingObject` 校验）。

回归：`h2.** + sqlite.** + db.** + driver.**` → **319 例，0 失败，1 例既有 Skip**。

## 13. 单作用域执行入口下线（第七轮）

`executeSql(schema, sql)`、`insertBatch(dbName, sqlList)`、`executeSqlSimple(schema, sql)` 三个单作用域重载统一注释下线，只保留（库、模式）双入参版本。

**DBClient**
- 三个方法连同 javadoc 整体注释，各留一行「已下线」说明。
- 下线后 `sectionSql(String)`、`executeSqlSimple(String)` 等单参入口仍保留（内部调用三参版本）。

**子类**
- SQLite 的 `insertBatch(dbName, sqlList)` 是真实实现（逐条 `executeUpdate` 累计更新行数，单文件固定串行），已迁移为 `insertBatch(database, schema, sqlList, newConnection)` 覆写；原 `insertBatch(dbName, sqlList, parallel)` 转调壳一并删除。
- Oracle、SQL Server 的 `insertBatch(schema, sqlList)` 是纯委派壳，直接删除。
- 其余 8 处 `executeSql`/`executeSqlSimple` 两参覆写在历史改造中已注释，无需再动。

**调用点（328 处）**
- 按方言的 `DBScopeLevel` 折算，保证与旧行为完全等价：`DATABASE` 级（MySQL、MariaDB、SQLite）落到库位 → `(x, null, sql)`；`SCHEMA` 级（H2、Oracle、达梦、DB2、PostgreSQL、SQL Server）落到模式位 → `(null, x, sql)`。
- 分布：SQL Server 100、Oracle 67、达梦 50、MariaDB 44、MySQL 37、DB2 16、H2 12、PostgreSQL 2、SQLite 1。其中 `executeSql` 24 处、`executeSqlSimple` 304 处。
- SQLite 三个数据 handler 的 `insertBatch(dbName, sqlList, boolean)` 改调四参版本（库位传 `dbName`、模式位 `null`、末位沿用原 `parallel`）。

**刻意保留**
- `ShellH2RootTreeItem.executeSql(String schema, String sql)` 与 `ShellQueryTargets` 里的 `item.executeSql(...)`：这是 UI 树节点自己的便利方法（内部已转调客户端三参），不是 `DBClient` 接口成员。

**契约测试**
- 新增 `SINGLE_SCOPE_ONLY_METHODS = {executeSql, executeSqlSimple}`，反向断言 9 个客户端不再声明 `(String, String)`；另断言 `insertBatch(String, List)` 已不存在。

回归：`h2.** + sqlite.** + db.** + driver.**` → **319 例，0 失败，1 例既有 Skip**。

## 14. 事件（调度器事件）上提到 DBClient（第八轮）

MySQL、MariaDB 的事件处理原本各写一份，仅 SQL 生成器里的方言常量不同。按「方言无差异的逻辑下沉、方言有差异的保留」统一上提。

**fx-db**
- `DBEvent` 接口补全：名称/库/模式（复用 `DBNameObject`、`DBDatabaseObject`、`DBSchemaObject`）+ 调度类型、循环值/类型、执行时间、起止时间、起止循环值/类型、事件状态、定义者、完成时动作、注释、事件主体、创建定义；派生 `isOnTimeType`/`isRecurringType`/`isEnable`/`isPreserve`，格式化 `executeAt(dialect)`/`starts(dialect)`/`ends(dialect)`，以及 `initStatus`/`copyEvent`。
- `DBClient` 新增事件区块：`newEvent()` 工厂、`selectEvents(param)`、`selectEvents/selectEventsSimple(database, schema)`、`selectEvent(param)`、`selectEvent/selectEventSimple(database, schema, name)`、`eventSize`、`showCreateEvent`、`createEvent`、`alertEvent`、`dropEvent`、`renameEvent`、`cloneEvent`，以及 `eventCreateSql`/`eventAlertSql`/`eventDefinitionSql`/`eventStatusClause`（DDL 拼装）。
- 单作用域入口（`selectEvents(dbName)`、`selectEvent(dbName, name)`、`eventSize(dbName)`、`showCreateEvent(dbName, name)`、`renameEvent(dbName, ...)`、`cloneEvent(dbName, ...)`）不再保留。

**easyshell**
- `MysqlEvent`、`MariadbEvent` 薄化为 `extends DBObject implements DBEvent, ObjectCopier, ObjectComparator`，只保留 `copy`/`compare`，字段与访问器全部由 `DBEvent` 提供。
- 8 个客户端 Event 方法全部删除，只保留 `newEvent()` 返回本方言的实例。
- 删除 4 个重复的 SQL 生成器（`MysqlEventCreateSqlGenerator`、`MysqlEventAlertSqlGenerator`、`MariadbEventCreateSqlGenerator`、`MariadbEventAlertSqlGenerator`），设计页签改用 `client.eventCreateSql(...)` / `eventAlertSql(...)`。
- 树节点、数据适配器、Dump/Transport handler、Query 索引、集成测试共 20 余处调用改为（库、模式）双参。
- `ShellDBEventTreeItem`、`ShellDBEventGroupTreeItem` 的泛型上界由 `DBName` 收紧为 `DBEvent`。

**顺带修复**
- 生成建/改事件语句时原来取 `event.getStatus()`（`DBBaseObject` 的变更标识，恒为 null），状态子句从未生成；已改为 `event.getEventStatus()` 并规范化 `ENABLED/DISABLED/SLAVESIDE_DISABLED` → `ENABLE/DISABLE/DISABLE ON SLAVE`。
- `isEnable()` 原为 `equalsIgnoreCase("ENABLE", status)`，库里取到的 `ENABLED` 判不中；改为 `equalsAnyIgnoreCase(status, "ENABLE", "ENABLED")`。

**契约测试**：新增 `testEventEntryDeclaresDatabaseAndSchema`，断言 MySQL/MariaDB 存在双参入口、单作用域入口不存在。

回归：`h2.** + sqlite.** + db.** + driver.**` → **320 例，0 失败，1 例既有 Skip**。

## 15. 事件创建/修改改为参数入口（第九轮）

事件查询（`DBEventSelectParam`）在第八轮已经是参数入口，创建/修改仍沿用「库、模式、事件对象」三参，与表/视图/函数/过程/序列的设计入口不一致。

**fx-db**
- 新增 `param/DBEventCreateParam<T extends DBEvent>`（`DBScopeBase` 子类，持有 `event`，提供 `getEvent`/`event()`/`setEvent`/`getEventName`/`setEventName`），构造方式与 `DBFunctionCreateParam`、`DBProcedureCreateParam`、`DBSequenceCreateParam` 一致：`(String dbName, String schema)` + `setEvent`。
- 新增 `param/DBEventAlertParam<T extends DBEvent> extends DBEventCreateParam<T>`，与 `DBFunctionAlertParam`、`DBViewAlertParam` 同构（无额外字段时留空子类）。
- `createEvent(DBEventCreateParam<?>)`、`alertEvent(DBEventAlertParam<?>)` 取代三参入口；库/模式直接从参数对象取。
- `dropEvent(DBEvent)` 改为只接收事件对象，与 `dropView(DBView)`、`dropSequence(DBSequence)`、`dropFunction/Procedure(...)` 对齐。
- DDL 拼装同样收参数：`eventCreateSql(DBEventCreateParam<?>)`、`eventAlertSql(DBEventAlertParam<?>)`、`eventDefinitionSql(String, DBEventCreateParam<?>)`；库名优先取参数对象的 `dbName`，为空时回退到事件自身，保证 UI 新建尚未落库时也能拼出完整限定名。`eventStatusClause(DBEvent)` 保持对象入参（纯状态映射）。
- `renameEvent`/`cloneEvent` 保持「库、模式、旧名、新名」，与 `renameView`/`cloneView`/`renameSequence` 等一致。

**easyshell**
- `ShellMysqlDatabaseTreeItem`、`ShellMariadbDatabaseTreeItem` 的 `createEvent`/`alertEvent` 内部构造参数对象，`dropEvent` 直接转事件对象。
- MySQL/MariaDB 事件设计页签的预览改为构造 `DBEventCreateParam`/`DBEventAlertParam` 再调 `eventCreateSql`/`eventAlertSql`。
- `MariadbClientIntegrationTest` 同步改为参数入口。

**契约测试**：`testEventEntryDeclaresDatabaseAndSchema` 增加 `createEvent(DBEventCreateParam)`、`alertEvent(DBEventAlertParam)`、`dropEvent(event)` 的存在性断言，以及三个旧入口（`create/alert/drop(database, schema, event)`）的反向断言。

回归：`h2.** + sqlite.** + db.** + driver.**` → **320 例，0 失败，1 例既有 Skip**。
