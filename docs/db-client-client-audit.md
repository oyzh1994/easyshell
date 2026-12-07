# DBClient 子类排查（第九轮之后）

> 目标：9 个 JDBC 客户端（MySQL、MariaDB、PostgreSQL、Oracle、SQL Server、DB2、H2、SQLite、达梦）统一收敛到
> `DBClient` 的「库 + 模式 + 参数对象」契约，清理可推导/重复的实现，修复方言硬实现，逐个方言跑真实集成测试。

## 1. 最近 5 天的重构脉络

### fx-base（fx-db）

| 提交 | 意图 |
| --- | --- |
| `a315adec` / `13c43ee3` / `d5694423` | 列模型与列类型判断上提到公共模型 |
| `212f0fdc` / `83a75998` | 数据库对象公共结构、客户端公共能力上提 |
| `3c8fcb4d` | `param` 类改为作用域必填，`DBClient` 契约收敛到 param 方法 |
| `83eb4309` | `DBClient` 统一作用域双参契约，支持方言泛型列 |
| `9cb6be15` | 补通用默认实现（索引查询参数支持表名收窄） |
| `4a31c8ab` | 字段/类型/序列查询收敛为查询参数入口 |
| `7a45a96f` | 触发器/类型定义命名对齐 `showCreateXxx`，`selectParentTables` 收敛三参模板 |
| `19781be9` | 下线 `executeSql(schema, sql)`、`insertBatch(dbName, list)`、`executeSqlSimple(schema, sql)` |
| `4b809a8d` | 事件模型与事件操作上提，创建/修改改参数入口 |

主线：**作用域从「单参 scope」收敛为「dbName + schema」双参；对象查询从「多参数」收敛为「xxSelectParam」；
可推导逻辑下沉到 `DBClient` 默认方法，方言只保留真正有差异的实现。**

### easyshell

对应跟随改造：`8add63d37`、`5df3f3ec2`、`0233ebddb`、`a06f73fd7`、`8c34c906e`；
另有 H2/SQLite 双作用域专项：`c24241eda`、`f1d17237f`、`91004a6db`。

## 2. 契约现状

`DBClient` 约 200 个方法（162 个方法名），核心约定：

1. **作用域方法**：`xxx(String database, String schema, ...)`，由 `applyScope(param, database, schema)` 做方言折算
   （`DBScopeLevel`：DATABASE 级填 `dbName`、SCHEMA 级填 `schema`）。
2. **param 入口**：对象查询/设计统一 `xxx(XxxParam ...)`；能由 param 推导的便捷重载放在 `DBClient` 默认方法里。
3. **模板方法**：`tableSize/viewSize/procedureSize/functionSize/sequenceSize/existView/existType/existTrigger/
   selectParentTables/selectForeignKeyTables/insertBatch(database, schema, sqlList)` 等均有默认实现。
4. **工厂与方言声明**：`getDialect()`、`newEvent()`、`isSupportFeature()` 由客户端声明。

## 3. 客户端现状

| 方言 | 文件行数 | `@Override` 数 |
| --- | --- | --- |
| MySQL | 4320 | 88 |
| MariaDB | 4156 | 86 |
| PostgreSQL | 6744 | 106 |
| Oracle | 5607 | 100 |
| SQL Server | 5942 | 107 |
| DB2 | 5651 | 109 |
| H2 | 3910 | 92 |
| SQLite | 2819 | 78 |
| 达梦 | 3646 | 93 |

注：`@Override` 数由源码直接统计；本轮已把能加的契约覆盖方法全部补齐，收窄参数的重载（如 `createDatabase(PostgresqlDatabase)`、`createTable(SQLiteTable)`）无法加注解，属正常重载。

## 4. 问题分类

### A. 与 `DBClient` 模板重复、可直接删除的覆写

| 方言 | 方法 | 现状 | 处理 |
| --- | --- | --- | --- |
| MySQL/MariaDB/SQLite | `alertSequence(param)` | 空方法体 + 注释 | 删除，走默认空实现 |
| MySQL/MariaDB | `insertBatch(database, schema, sqlList)` | `scopeOf` 后转调私有三参 | 删除，改由模板转调四参覆写 |
| H2 | `sequenceSize(dbName, schema)` | `selectSequences(param).size()`，等价模板 | 删除 |
| 全部方言 | 其余重复覆写 | 已逐个核对 | 无剩余可直接删除项（剩余覆写均有方言语义，见 E 节） |

### B. 遗留「两级/单作用域」入口

第九轮遗留的 `(String schema, ...)` / `(String dbName, ...)` 旧签名已全部迁移或注释下线，本轮逐方言核对结果：

| 方言 | 旧签名 | 目标 |
| --- | --- | --- |
| MySQL/MariaDB | `insertBatch(dbName, sqlList, newConnection)` | 四参覆写 |
| MySQL/MariaDB | `listRoutineParam(dbName, name, type)`、`listFunctionParam(dbName, name)`、`listProcedureParam(dbName, name)` | 注释下线（`DBClient` 已有三/四参模板） |
| PostgreSQL/Oracle/SQL Server/DB2/达梦 | `cloneTable(schema, ...)`、`cloneView/cloneFunction/cloneProcedure(schema, ...)` | 逻辑移入三级签名，旧壳下线（**PG/DB2/达梦/Oracle/SQL Server 全部已下线**） |
| PostgreSQL/Oracle/SQL Server/DB2 | `listRoutineParam(schema, ...)`、`listFunctionParam(schema, name)`、`listProcedureParam(schema, name)` | 同上（**PG/DB2/Oracle/SQL Server 全部已下线**） |
| PostgreSQL/Oracle/SQL Server/DB2/达梦 | `renameSequence(schema, old, new)` | 同上（**PG/DB2/达梦/Oracle/SQL Server 全部已下线**） |
| PostgreSQL/Oracle/SQL Server | `insertBatch(schema, sqlList, newConnection)` | 四参覆写（**PG/SQL Server/MySQL/MariaDB/H2/SQLite/DB2/Oracle/达梦 均为四参覆写**） |

非接口成员的 UI 便利方法（如 H2 `showCreate(name)`、SQLite `showCreate(dbName, objectName)`、`selectRowCount(name)`)
保留，但需在注释里标明「树节点/UI 便利入口」，避免被误当作契约成员。

### C. 需要补的 param 实现（方言返回空默认值）

逐个方言比对 `DBClient` 返回 `null`/`List.of()`/`0` 的默认方法与客户端实现，补齐真正可支持的 param 入口。

结论：9 个方言的表/视图/索引/触发器/列/记录 param 入口均已覆盖；SQLite 无序列与存储过程，
对应 param 查询按方言如实返回空集合，未做假实现。`cloneTable`/`cloneView`/`cloneFunction`/
`cloneProcedure` 在 9 个方言均已实现或显式声明不支持（SQLite 函数/过程克隆抛
`UnsupportedOperationException`，不返回假成功）。

### D. 硬实现/疑似缺陷

| 方言 | 位置 | 现象 | 判定 |
| --- | --- | --- | --- |
| 达梦 | `alterSchema` | `try { return true; }`，不执行任何 DDL | 已确认达梦无 `ALTER SCHEMA ... RENAME`，改为显式抛 `ShellException` |
| DB2 | `createDatabase/alterDatabase/dropDatabase` | 抛 `ShellException`（DB2 无 `CREATE DATABASE` 语句，库由实例级 `db2 create db` 创建） | 已确认属明确不支持，非假成功，保留 |
| MySQL | 集成测试 `MysqlComplexDataIntegrationTest` | `JDBC provider manager is not configured` | 测试未触发 `ShellJdbcDriverContext` 静态初始化 |
| MySQL | `MysqlTableCreateLengthTest` | 文本断言 `suggestSize` 全方言缺失 | 既有失败，与本轮 client 契约无关，单独记录 |

### E. 刻意保留（有方言语义）

`existTrigger`/`existType`（scope 双写 + 连接定位）、`tableSize`/`viewSize`/`procedureSize`/`functionSize`
（方言 COUNT 更快）、`showCreateXxx`（DDL 拼装）、`dropView`/`dropIndex`/`insertBatch` 四参（批量策略）、
`executeSqlRaw`（H2/SQLite 自有单参执行）、`clear/drop/truncateTable`（存在性校验）、各 `selectXxx(param)` 实现。

## 5. 测试环境

连接来源：`/Users/oyzh/Desktop/EasyShell-连接-2026-12-05.json`（仅取本地/docker 条目）。

| 方言 | 端点 | 账号 | 容器 |
| --- | --- | --- | --- |
| MySQL | 127.0.0.1:13306 | root/123456 | `silly_hamilton` (mysql) |
| MariaDB | 127.0.0.1:33306 | root/123456 | `friendly_mirzakhani` (mariadb) |
| PostgreSQL | 127.0.0.1:15432 | postgres/postgres@2026，库 postgres | `easyshell-pg` |
| Oracle 11g | 127.0.0.1:21521 | SYSTEM/easyshell@2026，服务 XE | `easyshell-oracle11` |
| Oracle 23c | 127.0.0.1:31521 | SYSTEM/easyshell@2026，服务 FREEPDB1 | `easyshell-oracle23` |
| SQL Server | 127.0.0.1:14333 | sa/easyshell@2026 | `easyshell-sqlserver` |
| DB2 | 127.0.0.1:15000 | db2inst1/easyshell，库 TESTDB | `easyshell-db2` |
| H2 | 127.0.0.1:19092（tcp） | sa | `easyshell-h2` |
| SQLite | 本地文件 | - | 临时文件 |
| 达梦 | 127.0.0.1:15237 | SYSDBA/SYSDBA | `practical_ishizaka` |

测试备查：

- 集成测试启动前必须触发 `cn.oyzh.easyshell.driver.ShellJdbcDriverContext` 静态初始化，否则
  `DBConnManager.providerManager` 为空，连接直接抛 `JDBC provider manager is not configured`。
- 测试均支持 `-D<db>.host/.port/.user/.password` 与环境变量覆盖，默认值即上表。

## 6. 方言处理清单与进度

| 方言 | 上提/清理 | 旧签名迁移 | 真实测试 | 提交 |
| --- | --- | --- | --- | --- |
| MySQL | 完成 | 完成 | 完成 | 完成 |
| MariaDB | 完成 | 完成 | 完成 | 完成 |
| H2 | 完成 | 完成 | 完成 | 完成 |
| SQLite | 完成 | 完成 | 完成 | 完成 |
| PostgreSQL | 完成 | 完成 | 完成 | 完成 |
| SQL Server | 完成 | 完成 | 完成 | 完成 |
| Oracle | 完成 | 完成 | 完成 | 完成 |
| DB2 | 完成 | 完成 | 完成 | 完成 |
| 达梦 | 完成 | 完成 | 完成 | 完成 |

## 7. 验证记录

### 7.1 MySQL（2026-12-05）

改动摘要：

- 共享层：新增 `DBIndexBase` / `DBTypeDefinitionBase`，替换 `DBClient` 中三处匿名
  `new DBIndex() {}` / `new DBTypeDefinition() {}`（不可变 `Map.of()`，第一个 setter 即抛
  `UnsupportedOperationException`），修复 `dropIndex` / `dropType` 便捷重载。
- 共享层：`existTrigger(database, schema, name)` 改为先 `applyScope` 再查询，方言不再需要
  自行折算作用域；`eventIntervalClause` 要求间隔值与单位同时有效，消除
  `+ INTERVAL '0' null`。
- 方言层：`dropIndex(DBIndex)` 在 MySQL/MariaDB 落地（索引名不能带库前缀，表名带库前缀），
  且未给表名时按作用域回查索引所属表。
- 方言层：`dropView` 去掉两级 `dropView(dbName, MysqlView)` 入口，三参实现改用
  `scopeOf` + `executeSqlSimple`，不再自建 Statement；删除与模板等价的 `existTrigger` 覆写。
- 测试：`MysqlTableCreateLengthTest` 的源码文本断言改为断言共享助手
  `ShellDBColumnControlHelper` 并校验各方言委派。

测试类与用例数：

- `MysqlClientContractIntegrationTest` 7 例（表/视图/索引触发器/外键父表/例程/批量插入/事件）
- `MysqlComplexDataIntegrationTest` 5 例（分页查询跳过生成列/复杂列编辑/JSON 编辑/导入导出全格式/跨库传输）
- `MysqlGeneratedColumnIntegrationTest` 3 例
- 回归：`cn.oyzh.easyshell.db.**` + `mysql.**` + `driver.**` 共 158 例通过，1 例跳过
  （`MysqlComplexDataFixtureTest` 依赖外部夹具）

### 7.2 MariaDB（2026-12-05）

改动摘要：

- `insertBatch` 收敛为四参覆写（`database, schema, sqlList, newConnection`），删除三参覆写与
  两参入口，`data/mariadb/handler` 三处调用改四参。
- `listRoutineParam/listFunctionParam/listProcedureParam` 改为
  `(database, schema, name[, type])` 三参实现，客户端内部四处调用同步迁移。
- `dropView` 去掉两级入口，三参实现改用 `scopeOf` + `executeSqlSimple`；树节点改三参调用。
- 删除与 DBClient 模板等价的 `existTrigger` 覆写。
- 修复 `cloneTable` 内 `(schema, schema, ...)` 误用，改为 `(dbName, null, ...)`。
- 清理残留在线上代码里的「单作用域入口」失效 javadoc 块。

测试类与用例数：

- `MariadbClientContractIntegrationTest` 7 例（与 MySQL 同口径的契约覆盖）
- `MariadbComplexDataIntegrationTest` 5 例、`MariadbGeneratedColumnIntegrationTest` 3 例
- `cn.oyzh.easyshell.test.mariadb.MariadbClientIntegrationTest` / `MariadbArchitectureTest` 5 例
- 合计 32 例通过，1 例跳过（`MariadbComplexDataFixtureTest` 依赖外部夹具）

### 7.3 H2（2026-12-05）

改动摘要：

- 共享层：`DBDialect` 新增 `indexDropOnTable()` 能力标志（MySQL/MariaDB/SQL Server 为真）。
  `DBClient.dropIndex(DBIndex)` 按能力分两种语法：索引名不可限定 + `ON 表名`，
  或仅限定模式/库的索引名；前者在缺表名时按作用域回查索引所属表。MySQL/MariaDB 的
  `dropIndex` 覆写因此整体删除，统一走模板。
- 共享层：`existTrigger` 模板在 `applyScope` 之后按名称匹配，方言不必再自行过滤名称；
  H2 的 `existTrigger` 覆写删除。
- 方言层：修复 `cloneTable` 在非默认模式下克隆失败——建表语句改为限定模式，
  记录复制改用 `qualified(schema, ...)`，索引 DDL 新增
  `H2GeneratorUtil.qualifyCreateIndex` 补模式前缀（H2 单连接，未限定会落到默认模式）。

测试类与用例数：

- `H2ClientContractIntegrationTest` 6 例（表/视图/索引触发器/外键父表/序列/批量插入）
- H2 全量 101 例通过（含 `ShellH2ClientTest`、`H2DesignAndDataTest`、`H2ComplexTableIntegrationTest`）
- 跨库回归（db/mysql/mariadb/sqlite/driver）282 例通过，3 例跳过

### 7.4 SQLite（2026-12-05）

改动摘要：

- 客户端入口已在前几轮完成三级参数迁移，本轮核查未发现遗留两级入口或与模板重复的覆写。
- 本轮重点是真实回归：`dropIndex` 走 DBClient 能力分支（库限定索引名、无 `ON` 表名），
  `existTrigger` 走模板（applyScope + 名称匹配），`selectParentTables` 走模板。

测试类与用例数：

- `SqliteClientContractIntegrationTest` 5 例（表/视图/索引触发器/外键父表/批量插入）
- SQLite 全量 97 例通过，1 例跳过（`SQLiteComplexDataFixtureTest` 依赖外部夹具）

### 7.5 PostgreSQL（2026-12-05）

改动摘要：

- 方言层：删除四处遗留两级入口 `insertBatch(schema, sqlList, newConnection)`、
  `listRoutineParam(schema, ...)`、`listFunctionParam(schema, name)`、`listProcedureParam(schema, name)`，
  保留 OID 版本的 `listFunctionParam(long)` / `listProcedureParam(long)`（语义不同，无法上提）；
  删除与模板等价的 `existTrigger` 覆写。
- 方言层：`selectTypes` 未回填作用域，导致 `dropType` 拼出 `DROP TYPE null.mood`；改为从 param 回填
  `dbName` / `schema`。
- 共享层：`DBConnManager.scopeKey(database, schema)` 在库与模式同时为空时返回 `null`，
  直接进 `ConcurrentHashMap` 抛 `Cannot invoke "Object.hashCode()" because "key" is null`；
  改为返回内部空键常量 `""`（PG 的 `existSchema(null, schema)` 首次触发）。
- 共享层：`DBColumnUtil.isIdentityAutoIncrementType` 对 `null` 类型调用 `Set.of(...).contains(null)`
  抛 NPE，改为先判空（PG 类型转储触发）。
- 共享层：新增 `ShellDBDataFormatter.jsonRawValue(column, value, config)` 钩子，
  `ShellDBJsonTypeFileWriter` 改调用它；PG 覆写为 JSON 列只做 `valueStandardization`，
  不再叠加 `TextUtil.escape` + `jsonValue` 的二次序列化（导出值多出反斜杠、`endsWith("\"")` 断言失败）。

测试类与用例数：

- `PostgresqlClientContractIntegrationTest` 7 例（表/视图/索引触发器/外键父表/序列与自定义类型/例程/批量插入）
- PG 全量 46 例通过（含 `PostgresqlDataFormatIntegrationTest` 5 种格式往返、
  `PostgresqlCustomTypeIntegrationTest`、`PostgresqlInsertBatchSqlTest`）
- 数据格式往返用例的 NULL 语义：源表 `dt_demo_misc.c_jsonpath` 存在 NULL 行，JSON 导出保留
  `null` 并回读为 `null`（断言源/导入 NULL 计数一致）；csv/txt 无法区分 NULL 与空串，
  按等价空值处理，仅校验非空值是未二次转义的原始 JSON 文本。

### 7.6 SQL Server（2026-12-05）

改动摘要：

- 方言层：删除 11 处遗留单作用域入口与重复覆写——`selectSequences(schema)`、
  `isViewUpdatable(schema, view)`、`indexes(schema, table)`、`insertBatch(schema, list, bool)`、
  `cloneTable/cloneView/cloneFunction/cloneProcedure(schema, ...)`、
  `listRoutineParam(schema, ...)`、`renameSequence(schema, ...)`，以及自造且按数量判断的
  `existTrigger(database, scope, name)`（改走 `DBClient` 模板：applyScope + 名称匹配）。
- 方言层：`selectSequences(database, schema)` 未把库写入查询参数（恒为 `null`），补齐。
- 方言层：`dropView(DBView)` 在模式为空时静默 return，改为 `DBUtil.wrap(dbName, schema, name)`
  + `executeSqlSimple`，缺模式时按两段名解析默认模式。
- 方言层：`createSchema(DBSchema)` / `alterSchema(DBSchema)` 丢弃 `DBSchema.getDbName()`，
  库参数恒为 `null`，改为取自带库名；`alterSchema` 原本 `try { return true; }` 假成功，
  SQL Server 无原生模式重命名（`ALTER SCHEMA ... TRANSFER` 会让两段式引用集体失效），
  改为返回 `false` 并告警，与 DB2 口径一致。
- 方言层：删除 `showCreateTableLegacy`（263 行死代码，内部还在查 `PG_CATALOG`，无任何调用点）。
- 方言层：`selectTypes(DBTypeSelectParam)` 重构后只查 NAME/IS_TABLE_TYPE，不再组装
  `createDefinition`，导致 `showCreateType` 返回 null、转储别名类型 NPE；补齐别名类型
  （`CREATE TYPE ... FROM <基类型> [NULL|NOT NULL]`）与表类型（列/IDENTITY/DEFAULT/计算列/键）
  的 DDL 组装，并回填 `dbName`/`schema`；`existType` 的三参误把模式当库名，一并修正。
- 方言层：`SqlServerRecord.putValue(String, Object)` 用裸 `new SqlServerColumn(name)` 建属性，
  丢失生成列标记；改为优先取记录自带列元数据，属性只读位对齐 MySQL (`isGenerated`) 与
  Oracle (`isDmlWritable`) 的写法。
- 方言层：`SqlServerTableAlertSqlGenerator` 的「先删主键再改列」判断只看
  `existPrimaryKey`，而 SQL Server 树节点从未置位该标记（仅 MySQL/MariaDB 置位），
  导致改主键列类型直接报 `The object 'PK__...' is dependent on column`；生成器改为
  `existPrimaryKey || 原主键名列表非空`，树节点同步补 `setExistPrimaryKey`。
- 测试：`SqlServerIntegrationTest`、`SqlServerDesignUiTest` 补 `ShellJdbcDriverContext.initialize()`
  （此前直接抛 `JDBC provider manager is not configured`）；旧单作用域调用迁移到三/四/五参签名。

测试类与用例数：

- `SqlServerClientContractIntegrationTest` 7 例（表/视图/索引触发器/外键父表/序列与别名类型/例程/批量插入）
- `SqlServerIntegrationTest` 18 例、`SqlServerDesignUiTest` 15 例
- SQL Server 全量 40 例通过
- 共享层回归 `db.**` + `driver.**` 128 例通过
- 契约测试的模式重建：SQL Server 的 `DROP SCHEMA` 不支持 CASCADE，重跑前需按
  VIEW/PROCEDURE/FUNCTION/TABLE/SEQUENCE/TYPE 逐类清理

### 7.7 Oracle（2026-12-05）

改动摘要：

- 方言层：删除遗留单作用域入口与重复覆写——`selectSequences(schema)`、
  `dropIndex(database, schema, indexName)`、`dropIndex(OracleIndex)`、`existTrigger`、
  `insertBatch(schema, list, bool)`、`insertBatch(database, schema, list)`、
  `listFunctionParam(schema, name)`、`listProcedureParam(schema, name)`；
  `listRoutineParam` 迁为四参 `(database, schema, name, type)`，
  `cloneTable/cloneView/cloneFunction/cloneProcedure` 迁为四/五参并补 `@Override`，
  `renameSequence` 迁为四参，客户端内部 4 处例程参数调用改走 `listRoutineParam`。
- 方言层：`indexes(schema, table)`、`selectIndex(schema, index)` 迁为三级参数
  `(database, schema, ...)`（Oracle 不使用库名，调用点传 `null`），
  同步 schema 树节点、table 树节点与 `ShellOracleLLMTools` 共四处调用。
- 方言层：`selectTypes` 只回填 NAME/TYPECODE，`createDefinition`/`bodyDefinition` 恒空，
  导致 `showCreateType` 返回 null、跨模式传输建类型时 NPE（`String.strip()` 参数为 null）；
  重构时被注释掉的 123 行旧实现一并删除，改为在 `selectTypes` 内直接补齐
  `showCreateType` 所需定义、类型体与依赖排序（被依赖类型在前），并回填 `schema`。
- 方言层：`cloneSequence`/`cloneView` 按固定文本替换 DDL 中的对象名称，23ai 的
  `DBMS_METADATA` 输出带双空格、`EDITIONABLE` 与 `NOKEEP NOSCALE GLOBAL` 后缀，
  替换不命中导致克隆对象仍用原名创建（`renameSequence` 直接报 ORA-00955）；
  改为 `ShellOracleHelper.renameCreateDefinition`：正则定位对象关键字后的名称标识符再改写。
- 方言层：`TIMESTAMP WITH TIME ZONE` 绑定在 ojdbc11(23.26.4) 下
  `OraclePreparedStatementWrapper` 不暴露 `setOracleObject`，改为
  `setObject(index, OffsetDateTime)`（无 ISO 文本时退回 `setString`），修复 23c `ORA-17004`。
- 共享层（fx-db）：`JdbcDriverConnectionProxy.unwrap` 在 `type.isInstance(proxy)` 不成立时
  按名称在真实连接的类型层次中重解析接口；`ShellOracleConnectionWrapper` 的代理接口集合
  加入驱动侧 `oracle.jdbc.OracleConnection`。此前连接是只实现 `JdbcDriverConnection` 的
  JDK 代理，`createOracleArray` 前 `unwrap(OracleConnection)` 抛 `ORA-17177`。
- 方言层：`ShellOracleDataUtil.parameterizedForSql` 的复杂类型 SQL 字面量带源模式所有者前缀
  （`"SRC"."T_ADDR"(...)`），跨模式传输报 `ORA-00904`；改为不带所有者的类型字面量。

测试类与用例数：

- `OracleClientContractIntegrationTest` 14 例（7 用例 × 11g/23c：表/视图/索引触发器/
  外键父表/序列与类型/例程/批量插入）；模式即连接用户，由 SYSTEM 建 `CREATE USER` 并授权，
  用例结束 `DROP USER ... CASCADE`
- `OracleComplexDataIntegrationTest` 24 例（12 用例 × 11g/23c，含复杂类型编辑、
  全格式导入导出、跨模式传输、UDT 视图、虚拟列设计、序列当前值设计）
- `OracleQuerySchemaTest` / `OracleIndexDefinitionTest` / `OracleIndexTreeDisplayTest` /
  `OracleTimestampSqlLiteralTest` / `OracleSqlLargeValueExportTest` 共 13 例
- Oracle 全量 51 例通过
- 版本差异：`C_JSON`/`C_VECTOR` 等原生类型仅 23c 存在，断言需按 `oracle.test.mode` 分段；
  11g 的序列 DDL 不认 `GLOBAL/NOKEEP/NOSCALE`，`showCreateSequence` 走数据字典兜底组装

### 7.8 DB2（2026-12-05）

改动摘要：

- 方言层：清理注释死代码约 760 行（24 个整块 + 方法体内残留），
  `ShellDb2Client` 6368 → 5610 行。
- 方言层：`listRoutineParam` 迁为四参 `(database, schema, name, type)` 并补 `@Override`，
  内部按 `scopeOf` 折算单模式后查询；删除 `listFunctionParam(schema, name)` /
  `listProcedureParam(schema, name)`，客户端内部 4 处调用改走 `listRoutineParam`。
- 方言层：`renameSequence` 迁为四参 `(database, schema, old, new)`；`selectPrimaryKeys`
  补 `@Override`（原文件存在重复注解 + javadoc 缺 `dbName`）。
- 方言层：`selectTypes` 只回填 NAME/TYPECODE，`createDefinition` 恒空，导致
  `showCreateType` 返回 null、类型克隆/变更 NPE；改为在 `selectTypes` 内补齐
  `ShellDb2Helper.getTypeDefinition` 与 `schema`。
- 方言层（DB2 两段名）：`alertType`/`renameType` 用 `DBUtil.wrap(dbName, schema, name)`
  拼出 `null."SCHEMA"."NAME"` 三段名（DB2 类型/序列/索引只接受两段），报 `SQLCODE=-204`；
  改为一律 `DBUtil.wrap(scopeOf(dbName, schema), name, DBDialect.DB2)`。
- 方言层：`Db2TableAlertSqlGenerator` 的「先删主键再改列」前置判断只看
  `existPrimaryKey`，而 DB2 树节点未置位该标记，改复合判断
  `existPrimaryKey || 主键列表非空`，树节点同步补 `setExistPrimaryKey`；
  此前改主键列类型直接 `SQLCODE=-624`。
- 方言层：`ShellDb2DataFormatter` 缺失 `xmlValue` 覆写，导出 XML 全格式时空串被写成
  `<></>`（导入端 `NULL_STRING expected null, but was:<>`）；补
  `xmlValue` 调 `ShellDb2DataImportHelper.encodeXmlValue`。
- 测试：`Db2ObjectLifecycleClientIntegrationTest` 新增 `contractEntriesUseThreeLevelParameters`
  （父表查询三参、`insertBatch` 四参、`listRoutineParam` 四参与 `listFunctionParam` 默认实现）；
  `Db2ComplexTypeClientIntegrationTest` 的 HTML 断言改为 `alpha O&apos;Reilly`
  （HTML 输出按 XML 规则转义单引号）。

测试类与用例数：

- `Db2ObjectLifecycleClientIntegrationTest` 15 例（表/视图/索引触发器/外键父表/序列与类型/
  例程/批量插入/三级参数契约）
- `Db2ComplexTypeClientIntegrationTest` 13 例、`Db2DdlSyntaxTest` 22 例、
  `Db2IntegrationTest` 20 例、`Db2RecordTableSelectionTest` 1 例
- DB2 全量 96 例通过（`mvn -o test -Dtest='cn.oyzh.easyshell.db2.**'`）
- 契约测试的模式（`ESDB2`/`ESDB2DST`）需按 VIEW/TABLE/SEQUENCE/TYPE 逐类清理，
  `DROP SCHEMA ... RESTRICT` 要求模式为空

### 7.9 达梦（2026-12-05）

改动摘要：

- 方言层：清理注释死代码约 800 行（整块旧实现 + 方法体内残留的旧 SQL 分支、`isDbaRole()`
  死分支、`existIndex` 的块注释实现），`ShellDamengClient` 4442 → 3646 行；
  补齐 19 处缺失的 `@Override`（`alertFunction`、`selectTriggers/selectSequences/selectTables/
  selectColumns/selectRecords/insertRecord/updateRecord/showCreateXxx/selectTable/selectView/
  selectIndexDefinition/dropTrigger` 等），让契约签名由编译器校验。
- 方言层：下线遗留两级入口 `selectSequences(String schema)`，调用点改为参数化查询
  （`DamengDataAdapter`、`ShellDamengDataDumpHandler`）。
- 方言层：`selectTypes` 只查 NAME/OBJECT_TYPE，`createDefinition` 恒空，导致
  `showCreateType` 返回 null、类型转储/传输静默跳过、`dumpsUserDefinedTypesBeforeTables` 直接 NPE；
  改为在 `selectTypes` 内用 `ALL_SOURCE`（类与对象类型均适用）回填建类型语句，
  `DBMS_METADATA.GET_DDL('TYPE', ...)` 兜底（VARRAY/嵌套表），并按依赖关系排序。
  实测 `DBMS_METADATA` 对 `CLASS` 类型报「未找到对象或不允许查询系统定义的内部索引」。
- 方言层：克隆视图/函数/过程/序列/表改为统一的正则改名助手
  （新增 `db/ShellDdlHelper`，Oracle 助手改为委派同一实现），不再按固定文本替换对象名称；
  表克隆额外改写自引用（外键、检查约束）。
- 方言层：`alterSchema` 原本 `return true` 假成功；实测达梦不支持 `ALTER SCHEMA ... RENAME`，
  改为显式抛 `ShellException("达梦不支持修改模式，请删除后重建")`。
- 方言层：`dropSchema` 把 `(dbName, schema)` 误传给三参 `DBUtil.wrap`，生成
  `DROP SCHEMA null."SCHEMA" CASCADE`（语法错误），改为先 `scopeOf` 再包装、走默认连接。
- 方言层：`dropTrigger` 改 `scopeOf` + 两段名；`cloneTable` 仅在存在自增列时开关
  `SET IDENTITY_INSERT`（普通表执行该语句直接语法错误），并使用限定表名。
- 方言层：`CREATE SEQUENCE` 生成器把起始值写成 `CURRENT VALUE n`（达梦只认 `START WITH n`），
  建序列直接报「第 1 行, 第 N 列附近出现错误」，已修正。
- 方言层：字段字典对复杂类型只给出 Java 值时，结构体属性未按字符类型加引号
  （导出为 `ADDRESS_T(alpha St,24680)`），导入/传输抛「第 1 行, 第 N 列[St]附近出现错误」；
  `ShellDamengDataUtil.complexAttributeLiteral` 改为按 Java 类型判定并递归处理嵌套结构体/数组。
- 方言层：`selectTable`/`selectView`/`selectSequence`/`selectFunction`/`selectProcedure`
  查不到时返回空对象而不是 null（`existXxx` 与删除流程会误判为存在），统一改为返回 null；
  例程体按 `AS/IS` 分隔行提取，避免 `substring(indexOf+4)` 在 DDL 不含分隔行时越界。
- 测试：新增 `DamengClientContractIntegrationTest` 8 例（表/视图/索引触发器/外键父表/
  序列与类型/例程/批量插入/模式改名显式拒绝）；三个达梦集成测试类补
  `ShellJdbcDriverContext.initialize()`（此前单独运行必报 `JDBC provider manager is not configured`，
  仅在全包运行时被其它测试类顺带初始化）。

测试类与用例数：

- `DamengClientContractIntegrationTest` 8 例
- `DamengComplexDataIntegrationTest` 7 例（复杂列编辑、全格式导入导出、UDT 导入导出/传输/转储顺序）
- `DamengGeneratedColumnIntegrationTest` 2 例、`DamengGeneratedColumnTest` 6 例、
  `DamengComplexDataUnitTest` 1 例、`ShellDamengQueryCompletionTest` 7 例
- 达梦全量 32 例通过，1 例跳过（`DamengComplexDataFixtureTest` 依赖外部夹具）
- 达梦基线对比：改动前 `transportsUserDefinedTypes`、`exportsAndImportsUserDefinedTypes` 已失败，
  `dumpsUserDefinedTypesBeforeTables` NPE，`tearDown` 因 `DROP SCHEMA null."SCHEMA"` 失败，均在本次修复
- 共享层回归：Oracle 11g/23c 各 51 例通过（`ShellOracleHelper` 改名助手改为委派共享实现后复跑）

### 7.10 PostgreSQL 契约收敛（2026-12-05）

改动摘要：

- 方言层：下线 7 处遗留两级入口——`selectSequences(String schema)`、`selectSequences(database, schema)`、
  `indexes(schema, tableName)`、`cloneTable/cloneView/cloneFunction/cloneProcedure(schema, ...)`、
  `renameSequence(schema, old, new)`，调用点改走三级/参数入口
  （`ShellPostgresqlDataDumpHandler`、`ShellPostgresqlDataTransportHandler`、`PostgresqlDataAdapter`、
  `ShellPostgresqlLLMTools`）。
- 方言层：`indexes(database, schema, tableName)` 与 `DBClient.selectIndexes(database, schema, tableName)`
  语义重复（后者额外过滤 `INDISVALID`），删除前者，4 处调用点改为模板入口
  （`showCreateTable` 内部、`ShellPostgresqlLLMTools`、schema/table 两个树节点）。
- 方言层：删除单参 `existSchema(String)`——PG 是库 + 模式分层、连接按库划分，单参恒查默认库，
  语义模糊；改为只保留 `existSchema(database, schema)`（与 `dropSchema(database, schema)` 对齐），
  测试调用点同步改两参。
- 方言层：`selectTable`/`selectView`/`selectSequence`/`selectFunction`/`selectProcedure` 查不到时
  返回空对象而不是 null（`existView` 模板与删除/克隆流程会误判为已存在，出现假成功），统一改为返回 null。
- 方言层：补齐 60 处缺失的 `@Override`（44 → 107），把契约签名交给编译器校验；顺带发现并记录
  `createDatabase(PostgresqlDatabase)`/`alterDatabase(PostgresqlDatabase)` 是收窄参数的重载而非覆写
  （MySQL/SQL Server 同形，属各方言扩展字段的既有设计，本轮不改）。
- 测试：`PostgresqlClientContractIntegrationTest` 扩到 12 例，新增
  `missingObjectsReturnNull`（查不到必须 null）、`cloneTableWithRecords`（含数据克隆）、
  `schemaRename`（`ALTER SCHEMA ... RENAME TO` 往返）、`routineClone`（函数/过程克隆后可查询且可调用）、
  `indexTwoLevelEntry`（`selectIndexes(database, schema, table)` 与参数入口结果一致）。
- 测试：`PostgresqlCustomTypeIntegrationTest`、`PostgresqlDataFormatIntegrationTest` 的默认密码是空串，
  触发 `Assume.assumeFalse(password.isBlank())` 被整类跳过（长期假绿），改为与其它 PG 测试一致的
  `postgres@2026` 后真正执行并通过。

测试类与用例数：

- `PostgresqlClientContractIntegrationTest` 12 例
- PG 全量 51 例通过、0 跳过（改动前 44 例执行 + 2 例整类跳过；本轮新增 5 例契约用例，另 2 例恢复执行）
- 共享层回归：`ShellTriggerSharedTest` 18、`ShellTypeSharedTest` 17、`ShellIndexSharedTest` 16、
  `DBClientScopeArchitectureTest` 8、`QueryIndexScopeTest` 4，合计 63 例通过

### 7.11 SQL Server 契约收敛（2026-12-05）

改动摘要：

- 方言层：下线 4 处遗留入口——三参 `insertBatch(database, schema, sqlList)`（与 `DBClient` 模板等价）、
  `selectSequences(database, schema)`（改为参数化查询，`SQL Server` 的 `selectSequences(param)`
  恒定回填 `createDefinition`，无需 `full`）、`indexes(database, schema, tableName)`
  （`DBClient.selectIndexes` 模板已覆盖且过滤更严）、单参 `existSchema(String)`
  （库 + 模式方言，单参恒查默认库）。
- 方言层：`cloneTable` 把 `(schema, schema, tableName)` 传给 `DBColumnSelectParam`，
  克隆含数据表时连接直接报 `Cannot open database "SCHEMA"`（把模式当库名），改为 `(database, schema, tableName)`。
- 方言层：`showCreateView/Function/Procedure` 直接返回 `sys.sql_modules.definition`，
  而 SQL Server 的 `sp_rename` **不改写模块文本**——重命名后再导出或克隆会重建出旧名称对象
  （实测 `cloneView` 在改名后创建了旧名视图、目标视图不存在）；改为在 `moduleDefinition`
  中用 `ShellDdlHelper.renameCreateDefinition` 按当前对象名重写语句头，`cloneView` 也改用同一助手。
- 共享层：`ShellDdlHelper` 的建对象正则补充 `OR ALTER`（SQL Server 2016+ 写法）。
- 方言层：`selectTable/selectView/selectSequence/selectFunction/selectProcedure` 查不到时返回空对象
  而不是 null，`existXxx` 与删除/克隆流程会误判为存在；统一改为返回 null。此改动同时暴露了
  上面的 `cloneView` 假成功（旧断言被空对象掩盖）。
- 方言层：补齐 47 处 `@Override`（56 → 107）。`createDatabase(SqlServerDatabase)` /
  `alterDatabase(SqlServerDatabase)` 属收窄参数重载，无法加注解（与 MySQL/PG 同形）。
- 测试：`SqlServerClientContractIntegrationTest` 扩到 12 例，新增 `missingObjectsReturnNull`、
  `cloneTableWithRecords`、`schemaRenameIsExplicitlyUnsupported`（`alterSchema` 必须显式返回 false）、
  `routineClone`、`indexTwoLevelEntry`；`SqlServerIntegrationTest` 的单参 `existSchema` 调用改两参。

测试类与用例数：

- `SqlServerClientContractIntegrationTest` 12 例、`SqlServerIntegrationTest` 18 例、
  `SqlServerDesignUiTest` 15 例，SQL Server 全量 45 例通过、0 跳过
- 共享层回归：`cn.oyzh.easyshell.db.**` 100 例通过
- 跨方言回归（`ShellDdlHelper` 改动）：Oracle 11g 51 例（19 例按测试模式跳过）、
  达梦 + DB2 合计 128 例通过（1 例外部夹具跳过）

### 7.12 Oracle 与 DB2 收口（2026-12-05）

改动摘要：

- 方言层：`selectTable`/`selectView`/`selectSequence`/`selectFunction`/`selectProcedure`
  查不到时返回空对象而不是 null（`existXxx`、删除与克隆流程会误判对象仍存在），
  两个客户端各 5 处统一改为返回 null——这是本轮在达梦/PostgreSQL/SQL Server 都出现的
  同一类缺陷，至此 5 个方言全部收敛。
- 方言层：补齐缺失的 `@Override`——Oracle 36 处（63 → 100）、DB2 11 处（98 → 109），
  契约签名交由编译器校验。
- 判定保留（方言语义必需，非遗留两级入口）：
  - `existSchema(String)`：Oracle/DB2 是单模式方言（`DBDialect(..., false, true, SCHEMA, SCHEMA, ...)`），
    模式即作用域，单参是唯一自然签名；PostgreSQL/SQL Server 因库 + 模式分层已改为两参。
  - `resetSchemaConnection(String)`：按模式失效连接缓存，键就是模式名。
  - `describeUserTablespaces(String)`：`USER_USERS` / `SYSCAT` 按当前连接用户查询默认/临时表空间，
    同样以模式为连接键。
  - `existObject(schema, name, type)`：Oracle 走 `ALL_OBJECTS`、DB2 按类型分派到 `SYSCAT.*`，
    两边目录视图完全不同；曾尝试上提为 `DBClient` 四参模板再分派到 `existTable/existView/...`，
    但 Oracle 的 `existTable` 仍是注释死代码，模板会落回`false`，故保留方言实现并记录原因。

测试类与用例数：

- Oracle 11g 51 例、Oracle 23c 51 例通过（各 19 例按测试模式跳过）
- DB2 96 例通过、0 跳过
- 共享层 `cn.oyzh.easyshell.db.**` 100 例、PostgreSQL 51 例、SQL Server 45 例、达梦 32 例回归通过

### 7.13 MySQL 复核（2026-12-05）

改动摘要：

- 方言层：`selectTable`/`selectView`/`selectFunction`/`selectProcedure` 查不到时返回空对象，
  统一改为返回 null（与其余 5 个方言对齐）；MySQL 无序列，`selectSequence` 走 `DBClient` 模板。
- 方言层：补齐 41 处 `@Override`（45 → 88）。
- 测试：`DatabaseValueStandardizationTest.standardizesMysqlDriverValues` 期望
  `BIT` 列 `true` 规整化为 `byte[]{1}`，但 MySQL Connector/J 8 对 `BIT(1)` 直接返回 `Boolean`，
  产品链路（`MysqlComplexDataIntegrationTest` 的 `c_bool` 断言、传输拼 SQL）也按 `Boolean` 工作，
  该断言自加入起就未通过（基线同样 `ClassCastException`）；按实际驱动行为改为断言 `Boolean.TRUE`。

测试类与用例数：

- `cn.oyzh.easyshell.mysql.**` 30 例、`data.**` + `db.**` 合计 177 例通过（26 例依赖外部夹具跳过）

### 7.14 MariaDB 复核（2026-12-05）

改动摘要：

- 方言层：`selectTable`/`selectView`/`selectFunction`/`selectProcedure` 查不到时返回空对象，
  统一改为返回 null；与 MySQL 同形，`selectTable` 的判定放在 `isFull` 生成 DDL 之前，
  避免对不存在的表调用 `SHOW CREATE TABLE`。
- 方言层：补齐 43 处 `@Override`（41 → 84）。

测试类与用例数：

- `cn.oyzh.easyshell.mariadb.**` 27 例通过、1 例跳过（外部夹具）

### 7.15 H2 复核（2026-12-05）

改动摘要：

- 方言层：`selectTable`/`selectView`/`selectFunction`/`selectProcedure`/`selectSequence` 本就走
  `stream().findFirst().orElse(null)`，已满足「查不到返回 null」；无需改动。
- 方言层：补上 `database(String)` 缺失的 `@Override`（H2 用连接配置构造库对象，覆盖模板实现）。

测试类与用例数：

- `cn.oyzh.easyshell.h2.**` 101 例通过、0 跳过

### 7.16 SQLite 复核（2026-12-05）

改动摘要：

- 方言层：补齐 31 处 `@Override`（47 → 78），覆盖 `tableSize`/`viewSize`/`procedureSize`/
  `functionSize`、`database(String)`、5 个 `selectXxx`、`showCreateXxx`、`existView`/
  `existTrigger`/`dropTrigger`/`selectIndexDefinition`、记录增删改查、`selectColumns`、
  `createTable(param)`/`alertTable`/`alertFunction`、`renameTable`/`clearTable`/
  `truncateTable`/`dropTable`。
- 排查确认：`selectTable`/`selectView`/`selectFunction` 本就在目录无行时返回 `null`，
  不存在六个大方言的空对象缺陷；SQLite 无序列与存储过程，对应方法由模板返回空集合/`null`。
  `cloneTable`、`cloneView`、`renameView`（含依赖视图卸载/重建）此前已实现，本轮只补注解与测试。
- 判定保留（SQLite 内部便捷入口，`DBClient` 无对应模板，非遗留两级契约入口）：
  `showCreate(String objectName)`、`showCreate(String database, String objectName)`、
  `selectRowCount(String objectName[, String filter])`、`executeSqlSimple(String sql)`
  （单参版本在 `DBClient` 已下线，此处为 SQLite 本地便捷方法）。
- 测试：契约测试由 5 例扩到 8 例，新增
  - `missingObjectsReturnNull`：不存在的表/视图/函数返回 `null`，`existView`/`existIndex`/`existTrigger` 为 `false`；
  - `cloneTableWithRecordsAndIndex`：克隆后结构与 2 行数据一致、索引跟随、源表保留；
  - `renameViewKeepsDependentViews`：重命名被引用视图后，依赖视图仍可查询。

测试类与用例数：

- `cn.oyzh.easyshell.sqlite.**` 105 例通过、1 例跳过（外部夹具）

### 7.17 对象参数优先（2026-12-05）

按「一个对象一个方法」收敛零散参数，避免 `(database, schema, name, tableName, ...)` 这类签名继续扩散。

`DBClient` 契约调整：

- 新增对象入口（子类实现点）：
  `showCreateTable(DBTable)`、`showCreateView(DBView)`、`showCreateIndex(DBIndex)`、
  `showCreateFunction(DBFunction)`、`showCreateProcedure(DBProcedure)`、
  `showCreateSequence(DBSequence)`、`showCreateTrigger(DBTrigger)`、`showCreateEvent(DBEvent)`；
  `existIndex(DBIndex)`、`existTrigger(DBTrigger)`。
- 停用并注释下线：`dropIndex(database, schema, indexName)`、
  `dropIndex(database, schema, indexName, tableName)`、
  `dropTrigger(database, schema, triggerName, tableName)`；删除类操作统一走
  `dropIndex(DBIndex)` / `dropTrigger(DBTrigger)`（`dropFunction`/`dropProcedure`/`dropSequence`/
  `dropEvent`/`dropType` 此前已是对象入口）。
- `showCreateXxx` 的旧三参方法保留为 `@Deprecated` 转发：方言内部仍有约 128 处调用，
  一次性改签名会把方言实现体全部打散；新代码与业务层已全部迁移到对象入口，
  旧签名只做兼容，不再作为实现点。
- fx-db 新增 `DBTableBase`/`DBViewBase`/`DBFunctionBase`/`DBProcedureBase`/`DBSequenceBase`/
  `DBTriggerBase`/`DBEventBase`，与既有 `DBIndexBase` 一起支撑「按名称临时构造对象」的兼容转发。

方言层：

- 9 个客户端把 `showCreateTable/View/Function/Procedure/Sequence/Trigger` 与 `dropTrigger`
  的覆写签名改为对象参数，方法体开头从对象取 `dbName/schema/name`，SQL 拼装逻辑不变。
- 补 `DBTable`/`DBTrigger`/`DBFunction` 等缺失 import；H2、SQLite 修正参数对象与局部变量同名冲突。

UI/业务层：

- `ShellIndexTarget`/`ShellTriggerTarget` 改为对象入口：
  `selectIndexDefinition(DBIndex)`、`dropIndex(DBIndex)`、`renameIndex(DBIndex, newName)`、
  `cloneIndex(DBIndex, newName)`；触发器同名改造。
- `ShellIndexTreeItem`/`ShellTriggerTreeItem`/两个设计页签直接传当前对象，不再传 name+tableName。
- `ShellSqliteTableDesignTabController`、`ShellH2TableDesignTabController` 删除手写
  `DROP INDEX/DROP TRIGGER` SQL，改为 `client.dropIndex/dropTrigger(对象)`；
  创建索引/触发器从 `executeSqlSimple` 改为 `executeIndexSql`/`executeTriggerSql`。
- 9 个 `ShellXxxLLMTools` 与 7 个数据搬运 handler 的 `showCreateXxx(db, schema, name)`
  全部改为构造对象后调用对象入口。

测试：

- 契约测试、共享层测试改用对象签名，并新增反向断言：方言类不得再声明
  `showCreateTrigger(3参)`、`dropTrigger(4参)`、`renameIndex/renameTrigger/3参`。
- 回归：`cn.oyzh.easyshell.sqlite.**` + `db.**` + `data.**` 252 例通过（26 例外部夹具跳过）；
  `cn.oyzh.easyshell.h2.**` 101 例通过；fx-base 全量编译通过。

### 7.18 泛型收敛评估与方法按功能排序（2026-12-05）

#### 1. `? extends` → `<T extends>` 的实测结论

尝试把 `DBClient` 中 9 处 `List<? extends X>` / `DBQueryResults<? extends X>` 改为泛型方法
（`<T extends X> List<T>` / `<T extends DBQueryResult> DBQueryResults<T>`）后，
`easyshell` 出现 36 处编译错误，集中在 `selectRecords` / `viewRecords`：

```
ShellMysqlClient 中的 selectRecords(DBRecordSelectParam<?,?>) 和 DBClient 中的
selectRecords(DBRecordSelectParam<?,?>) 具有相同疑符, 但两者均不覆盖对方
```

原因是方言以**具体类型**收窄覆写（`List<MysqlRecord> selectRecords(...)`），
而泛型父方法的返回类型 `List<T>` 无法被子类型 `List<MysqlRecord>` 替换。

结论：**`? extends` 是“方言收窄返回”的唯一合法写法，保留**。
单对象参数契约（`showCreateXxx(DBObject)` 等）与泛型通配符无关，不受影响。
该试验已回滚，仅保留结论记录。

#### 2. 方法按功能分组排序

`DBClient` 由原先的 14 个分节整合为 16 个功能组，组内统一按
「查询 → 单对象查询 → 存在性 → 创建 → 修改 → 重命名 → 克隆 → 清空/截断 → 删除
 → 定义（showCreate）→ 执行相关 SQL → 统计 → 辅助」排列：

连接与属性 / 库与模式 / 表 / 视图 / 字段 / 约束与键 / 索引 / 触发器 / 类型 /
序列 / 例程（函数/过程）/ 记录 / SQL 执行 / 事件 / 元信息 / 特性

9 个方言客户端建立同样的功能组（无对应对象时该组自然不出现），并修正排序前的方法错位：

- 视图区里混入 `createTable`/`alertTable`/`renameTable`；
- 索引区里混入 `createView`/`alterView` 与 `createType`/`renameType`/`dropType`；
- 序列区里混入 `cloneTable`/`cloneView`/`cloneFunction`/`cloneProcedure`；
- 例程区里混入 `showCreateFunction`/`showCreateProcedure`；
- SQL 执行区里混入 `selectSequence`/`renameSequence`/`dropSchema`。

排序规则：

- 构造器固定在类首；字段、静态块保留在类头不动；
- 私有辅助方法跟随其上方最近的契约方法，保持“实现紧邻声明”；
- 被注释掉的旧方法块跟随相邻方法，不参与语义排序。

#### 3. Javadoc 补齐

- `DBClient`：20 处缺失 Javadoc 人工补写（`newConnection`、`connection(DBScope)`、
  `getConnManager`、`dropSchema`、`selectView`、`selectForeignKeys` 及 12 个
  `@Deprecated` 过渡入口，过渡入口注明替代的对象入口）。
- 9 个方言客户端：573 处按签名生成（`mysql` 25、`mariadb` 26、`postgresql` 36、
  `oracle` 83、`sqlserver` 65、`db2` 143、`h2` 76、`sqlite` 47、`dameng` 72），
  统一为 `@param` / `@return` 格式；`@Deprecated` 过渡入口标注替代方法。

#### 4. 解析器要点

方法边界识别必须先做**注释与字符串屏蔽**，否则以下写法会让成员切分错位：

- 整块注释掉的旧方法（`/* public boolean existIndex(...) { ... } */`）；
- `@Override` 与声明之间残留空行；
- 跨行方法签名（参数列在下一行）；
- 文本块 `"""` 中的 SQL 花括号。

#### 5. 回归

- `cn.oyzh.easyshell.db.**` + `sqlite.**` + `h2.**`：306 例通过、1 例跳过；
- `data.**` 合并回归：353 例通过、26 例跳过（外部夹具）；
- 真实库契约测试：MySQL 7、MariaDB 7、PostgreSQL 12、SQL Server 12、
  DB2 14、达梦 8、Oracle 11g 14（7 例按模式跳过）；
- `fx-db` 49 例，2 例为既有失败（`DataHandlerProcessedTest` 的 List 实现类断言，
  与本轮无关）。
