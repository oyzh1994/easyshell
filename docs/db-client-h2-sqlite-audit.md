# H2 / SQLite 客户端对齐审计

> 范围：`ShellH2Client`、`ShellSqliteClient` 与其余 7 个方言的**方法入口对齐**，
> 覆盖表、库（模式）、视图、函数、过程、序列六类对象。
> 原则：入口设计保持一致，方言本身不具备的能力保留差异并显式拒绝，不做假实现。
> 验证方式：本地文件库真实执行（H2 2.5.252、SQLite 3.54.1.0），不使用 mock。
> 姊妹文档：[db-client-scope-align-h2-sqlite.md](db-client-scope-align-h2-sqlite.md)（作用域 `dbName`/`schema` 对齐与触发器遗留项）。

## 1. 测试环境

| 项 | 值 |
|---|---|
| 驱动目录 | `~/.easyshell_dev/drivers`（H2：`h2-2.5-or-later-remote-2.5.252`；SQLite：`sqlite-3-remote-3.54.1.0`） |
| 数据库文件 | `Files.createTempDirectory(...)` 生成，`@AfterClass` 删除 |
| 连接方式 | `ShellConnect.type = ShellPrototype.H2 / Sqlite`，H2 用 `urlMode=file` |
| 初始化 | 测试类必须显式触发 `ShellJdbcDriverContext` 静态块，否则报 `JDBC provider manager is not configured` |

执行命令：

```bash
mvn -o test -Dtest='H2ClientContractIntegrationTest,H2ComplexTableIntegrationTest,SqliteClientContractIntegrationTest' \
    -Dsurefire.failIfNoSpecifiedTests=false
```

当前结果：H2 契约 11/11、H2 端到端 7/7、SQLite 契约 10/10，全部真实执行且无跳过。

## 2. 对象族覆盖对照

`Y` = 方言覆写契约入口，`D` = 使用契约默认实现，`—` = 该方言无此对象（保留差异）。

| 对象族 | 入口 | H2 | SQLite | 其他方言 | 说明 |
|---|---|---|---|---|---|
| 表 | create/drop/rename/clear/truncate/clone/alert | Y | Y | Y | 一致 |
| 表 | `selectTables(Param)` 收窄 | Y | Y | Y | 已按参数语义实现 |
| 视图 | create/drop/rename/alter/clone/showCreate/columns/records | Y | Y | Y | 一致 |
| 视图 | `dropViewIfExists` | D | D | D | 契约层统一实现，见 3.1 |
| 函数 | create | **Y（本轮补）** | Y | Y | H2 之前只有 `createFunction(H2Routine)` 便捷重载，契约入口空实现 |
| 函数 | drop | Y | **Y（本轮补）** | MySQL 系/DB2 缺（SQLite 按种类分派） | SQLite 无持久化函数，删除需按种类落到视图/生成列 |
| 函数 | showCreate | **Y（本轮补）** | Y | Y | H2 由 `INFORMATION_SCHEMA.ROUTINES` 重建 `CREATE ALIAS` |
| 函数 | rename | Y | — | Y | SQLite 函数即视图/列，无重命名入口 |
| 过程 | create/alert/rename | **显式拒绝（本轮补）** | **显式拒绝（本轮补）** | Y | H2 无存储过程；SQLite 无过程。拒绝优于静默成功 |
| 过程 | select/showCreate | Y（恒空/null） | D（恒空/null） | Y | 只读路径保留，便于通用 UI 复用 |
| 序列 | create/select/showCreate/drop/rename/clone/alert | Y | — | PG/Oracle/SQLServer/DB2/达梦 | SQLite 无序列，契约默认空实现，UI 不展示 |
| 序列 | restart | **Y（本轮补）** | — | PG、SQL Server | 语义：`nextValue` = 下一次 nextval 返回值 |
| 库 | selectDatabases | Y（单库） | Y（main/附加库） | Y | 文件库天然单库 |
| 库 | create/alter/dropDatabase | 仅 drop | 仅 drop | MySQL/PG | 建库=建文件，不在连接内完成 |
| 模式 | create/drop/select | Y | — | PG/Oracle/SQLServer/DB2/达梦/MySQL | SQLite 无模式层级 |
| 模式 | alterSchema（改名） | **Y（本轮补）** | — | MySQL/PG/SQLServer/达梦 | H2 之前只有 `renameSchema(旧,新)`，通用入口返回 false |
| 索引/触发器 | 生命周期 | Y | Y | Y | 一致 |
| 检查约束 | selectChecks | Y | — | MySQL 系 | H2 支持 CHECK；SQLite 不建模 |

## 3. 本轮修复

### 3.1 契约层：`xxxIfExists` 不能传临时构造的基类对象

`dropViewIfExists(db, schema, name)` 原先 `new DBViewBase()` 后调 `dropView`，
而 MySQL/MariaDB/H2 的 `dropView(DBView)` 会强转为各自的 `XxxView` → `ClassCastException`。
H2 真实执行时立即暴露（`DBViewBase cannot be cast to H2View`）。

修复分两层：

1. 契约层改为「按名称查出真实对象再删除」，`dropEventIfExists` 同样改成复用查询结果；
2. 三个方言的 `dropView(String, String, XxxView)` 重载放宽为 `DBView`，彻底去掉强转。

**结论**：`xxxIfExists` 模板的参数是「名称」而非对象时，必须回查真实对象，
不要把基类实例透传给依赖具体实现的方言方法。

### 3.2 H2：补齐可支持但缺失的入口

| 方法 | 实现 | 说明 |
|---|---|---|
| `createFunction(DBFunctionCreateParam)` | 委托 `createFunction(H2Routine)` | 修复「调用成功但函数不存在」 |
| `showCreateFunction(DBFunction)` | `INFORMATION_SCHEMA.ROUTINES` → `CREATE ALIAS` | 重建 DDL，`ROUTINE_DEFINITION`/`EXTERNAL_NAME`/`IS_DETERMINISTIC` |
| `restartSequence(db, schema, name, next)` | `ALTER SEQUENCE ... RESTART WITH` | `BASE_VALUE` 即下一次取值，不做增量偏移 |
| `alterSchema(DBSchema)` | 按 `originalName → name` 调 `renameSchema` | 与其他方言共用同一入口 |
| `setForeignKeyChecks(db, enabled)` | `SET REFERENTIAL_INTEGRITY TRUE/FALSE` | 与 MySQL `FOREIGN_KEY_CHECKS` 等语义 |
| `create/alert/renameProcedure` | 抛 `ShellException` | H2 无存储过程，明确拒绝 |

### 3.3 H2：数据传输对齐（函数、序列）

之前 H2 只能传表与视图，函数（别名）与序列无处可选。本轮：

- `ShellDataCapabilitiesRegistry` 为 H2 单独定义 `H2_OBJECTS`（表、视图、函数、序列），SQLite 仍保持表与视图；
- `H2DataAdapter.objects()` 支持 `FUNCTION`/`SEQUENCE`，并把两类对象传入 handler；
- `H2DataTransportHandler` 先传序列与函数（可能被表定义、生成列、视图引用），再传表与视图；
  序列按来源 `BASE_VALUE` 重启，保证目标端下一个取值一致。

### 3.4 SQLite：函数删除与生命周期闭环

`createFunction` 支持三种形态：表函数视图（真实是视图）、生成列、SQL 表达式模板。
之前没有 `dropFunction`，删除只能下发 `DROP FUNCTION`（SQLite 非法语法）。本轮实现按种类分派：

| kind | 删除动作 |
|---|---|
| `TABLE_VIEW` | `DROP VIEW`（复用视图存在性校验） |
| `GENERATED_COLUMN` | `ALTER TABLE ... DROP COLUMN` |
| `BUILTIN` / `SQL_EXPRESSION` | 抛 `UnsupportedOperationException`（不可持久化） |

同时补 `setForeignKeyChecks` → `PRAGMA foreign_keys = ON/OFF`，
并让 `create/alert/renameProcedure` 显式拒绝。

## 4. 保留的方言差异（不做假实现）

| 能力 | H2 | SQLite | 理由 |
|---|---|---|---|
| 存储过程 | 无 | 无 | 只有别名函数（H2）/ 无（SQLite），创建入口显式拒绝 |
| 序列 | 有 | 无 | SQLite 无 sequence，契约默认返回空集合 |
| 模式 | 有 | 无 | SQLite 以库为作用域，`schema` 恒为空 |
| 自定义类型 | 无 | 无 | H2 2.x 仅 `CREATE DOMAIN`，未纳入本轮范围 |
| 建/改数据库 | 不支持 | 不支持 | 文件库；`dropDatabase` 已有方言实现 |
| `setIdentityInsert` | 不需要 | 不需要 | H2 允许显式插入 identity 值，SQLite 无 identity |
| 字符集、表空间 | 无 | 无 | 方言差异 |
| 函数重命名 | 支持 | 不支持 | SQLite 函数落在视图/列上，由视图入口处理 |

## 5. 复用检查

```bash
# 参数收窄缺口（有确定缺口才返回 1）
python tools/dbclient-param-audit.py

# 契约默认空实现但方言未覆写（报告型，含「方言本就不支持」的条目，需人工分诊）
python tools/dbclient-param-audit.py --silent-entries

# 业务层手写 DDL/DML（与架构测试同口径）
python tools/dbclient-param-audit.py --raw-ddl
```

`--silent-entries` 是本轮新增：H2 的 `createFunction` 正是「契约默认空实现 + 方言只提供同名不同参重载」
才漏掉的，按**签名（名称 + 形参类型）**比对才能发现。

## 6. 测试清单

| 测试类 | 用例 | 覆盖点 |
|---|---|---|
| `H2ClientContractIntegrationTest` | `restartSequenceResetsNextValue` | 重启后 `BASE_VALUE` = 传入值；空值静默、缺失序列报错 |
| 同上 | `functionLifecycle` | 契约入口建函数、`showCreateFunction` 重建 DDL、删除后不可见 |
| 同上 | `alterSchemaRenamesThroughContractEntry` | 统一入口改名 |
| 同上 | `foreignKeySwitchAndUnsupportedProcedures` | 外键开关；过程创建被拒绝 |
| 同上 | `paramEntriesHonorNarrowing` | 表/索引/检查/视图四类收窄 + `xxxIfExists` 幂等 |
| `H2ComplexTableIntegrationTest` | `testTransportFunctionsAndSequences` | 函数与序列端到端传输，序列取值保持一致 |
| `SqliteClientContractIntegrationTest` | `functionLifecycleDropsKindSpecificObject` | 表函数视图、生成列两种函数的创建与删除；内置函数拒绝删除 |
| 同上 | `foreignKeyChecksToggle` | `PRAGMA foreign_keys` 开/关可读回 |
