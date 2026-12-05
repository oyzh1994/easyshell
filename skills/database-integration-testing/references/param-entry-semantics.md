# 查询参数入口语义与业务层 SQL 边界

本参考约束两件事：`DBClient` 各 `xxSelectParam` 入口必须真正实现参数语义；
业务层不得手写结构变更 SQL。两者都被 `DBClientScopeArchitectureTest` 与各方言契约测试守护。

## 1. 参数语义（唯一约定）

每个查询参数对象的作用域字段与收窄字段按下表解释，**不允许把空字段拼成固定谓词**：

| 字段形态 | 语义 |
| --- | --- |
| `dbName` + `schema`（通用作用域） | 限定查询范围；方言按 `applyScope` 折算为自身主作用域 |
| 名称字段（`indexName`、`triggerName`、`checkName`、`viewName`、`functionName`、`procedureName`、`sequenceName`、`eventName`、`typeName`） | 非空 → 只查该对象 |
| 表名字段（`tableName`） | 非空 → 只查该表下的全部对象 |
| 名称 + 表名同时非空 | AND 组合；不匹配时返回空集合 |
| 名称 + 表名都为空 | 查作用域下全部 |

实现要点：

- 建 `StringBuilder` 拼基础 SQL，**仅当字段非空时**追加 `AND ... = ?`，参数索引用独立计数器
  （`int paramIndex = 2`），不要用 `1`/`2` 之类常量，避免与循环变量或后续追加条件冲突。
- 局部变量名不要与结果集循环变量同名（`tableName` vs `MariadbIndex index` 曾导致“已定义变量”编译错）。
- 方言不支持某类对象时返回 `List.of()`，**不要返回 `null`**（调用方普遍直接 `stream()`/`isEmpty()`）。
- 取结果集字段时用当前行对象，不要用入参局部变量（`check.setTableName(resultSet.getString("TABLE_NAME"))`）。
- 转调（单对象入口委托列表入口再取首条）视为已实现参数语义，静态扫描的假阳性需人工确认。

### 典型反例（真实缺陷，已修复）

MariaDB `selectChecks` 原实现固定拼接 `AND tc.TABLE_NAME = ?`：

- 不传表名 → 绑定 `null` → 恒查 0 行，检查约束页签永远为空；
- 传表名 → 只能查该表，无法按约束名定位。

修复后 `tableName` / `checkName` 均可选，`NULL` 判断下沉到 SQL 拼接而非绑定。

### 自检方法

按方法签名里的参数变量名精确核对 getter 使用（`\bparam\.getXxx\(\)`），
不要把 `index.getTableName()` 之类结果集访问误计为参数使用。
扫描结果需人工复核转调与内存过滤，避免把“委托给列表入口”判成缺口。

仓库已内置该检查，直接运行即可，不必临时写脚本：

```bash
python tools/dbclient-param-audit.py             # 参数入口缺口，有缺口退出码 1
python tools/dbclient-param-audit.py --raw-ddl   # 业务层裸 SQL，与架构测试同口径
python tools/dbclient-param-audit.py --show mariadb:710,1340
```

“仅转调”的入口（方法体只有 `return this.xxx(param)`）被单独归入“待人工确认”，
需打开被调方法确认收窄逻辑，确认无问题后不要把它记成缺口。

## 2. 业务层 SQL 边界

允许手写 SQL 的场景（不整改）：

| 场景 | 位置 |
| --- | --- |
| 用户 SQL 编辑器 / 执行 SQL 文件 | `db/query/**`、`*RunSqlFileHandler` |
| 生成 SQL 文本（转储、导出、脚本预览） | `data/*/file/**`、`*DataFormatter`、`*DataDumpHandler`、`*SqlTypeFileWriter` |
| 由 `showCreateXxx` 取得的对象定义 | 迁移/导入时 `executeSqlSimple(definition)` |

必须改用客户端方法的场景：

| 手写 SQL | 客户端入口 |
| --- | --- |
| `DROP TABLE/VIEW/INDEX/TRIGGER/SEQUENCE/EVENT [IF EXISTS]` | `dropTableIfExists` / `dropViewIfExists` / `dropIndexIfExists` / `dropTriggerIfExists` / `dropSequenceIfExists` / `dropEventIfExists` |
| `DROP FUNCTION/PROCEDURE` | `dropFunctionIfExists` / `dropProcedureIfExists`（重载方言的签名删除仍走方言 `*Util.dropRoutineSql`） |
| `DROP TYPE/DOMAIN/CLASS [FORCE|CASCADE]` | `dropTypeIfExists(database, schema, typeName, objectType[, cascade])` |
| 只持有对象类型字符串，需按类型删除 | `dropObjectIfExists(database, schema, objectName, objectType[, cascade])` |
| `DELETE FROM <table>` | `clearTable(database, schema, table)` |
| `SET FOREIGN_KEY_CHECKS = 0/1` | `setForeignKeyChecks(database, enabled)` |
| `SET IDENTITY_INSERT <table> ON/OFF` | `setIdentityInsert(database, schema, table, enabled)` |
| `ALTER SEQUENCE ... RESTART WITH n` / `SELECT setval(...)` | `restartSequence(database, schema, sequenceName, nextValue)` |

### 会话级开关必须与批量语句同一条连接

`SET FOREIGN_KEY_CHECKS`、`SET IDENTITY_INSERT` 都是会话级的，
`DBConnManager` 按连接作用域缓存连接（`scopeConnections`），
因此同一 `(database, schema)` 下的 `executeSqlSimple` 与 `insertBatch` 共用物理连接。

导入/迁移处理器同时缓存插入语句时，切换开关前必须先 `doBatchInsert()` 落盘：

```java
// 打开：写入前执行
this.doBatchInsert();
this.dbClient.setIdentityInsert(null, this.schema, tableName, true);
...
// 关闭：先把剩余插入落盘，再关开关
this.doBatchInsert();
this.dbClient.setIdentityInsert(null, this.schema, tableName, false);
```

若把开关塞进插入语句列表（`addInsert("SET IDENTITY_INSERT ...")`），
业务层又出现方言 SQL，且 `insertList` 为空时、批量并行拆分时顺序无法保证。

### 级联删除参数

PostgreSQL 删除表/视图/序列/类型时，若存在依赖对象必须显式 `CASCADE`；
迁移在重建类型前目标端可能仍有表引用该类型。因此：

- `dropObjectIfExists(..., "TABLE", true)` / `dropTypeIfExists(..., objectType, true)` 由方言决定是否加
  `CASCADE`（`ShellPostgresqlClient` 覆写），Oracle 的 `FORCE` 语义对应 `cascade=true`；
- 不支持级联的方言忽略该参数，保持自身语义（DB2、SQL Server 传 `false`）。

## 3. 测试要求

每个方言的契约测试必须包含 `paramEntriesHonorNarrowing`，准备两张表各一份同构对象
（检查约束、索引、触发器、视图），断言四类入参：

1. 只给表名 → 只返回该表对象，另一表的同名对象不出现；
2. 只给名称 → 返回 1 条，且归属表正确；
3. 名称 + 匹配表名 → 返回 1 条；
4. 名称 + 不匹配表名 → 返回空集合。

同一用例顺带断言“不存在则跳过”系列（`dropXxxIfExists`、`dropObjectIfExists`）
对缺失对象不抛异常、对存在对象确实删除。

## 4. 文件型数据库（H2 / SQLite）的真实测试

H2 与 SQLite 没有服务端，但集成测试同样必须真实执行，不允许用 mock 推断行为。

- 驱动装在 `~/.easyshell_dev/drivers`（测试态）或 `~/.easyshell/drivers`（生产态），
  目录名形如 `h2-2.5-or-later-remote-2.5.252`，内含 jar 与 `meta.json`；
  缺失驱动时 `JdbcDriverRegistry` 只会空转，不会回退到 classpath。
- 数据库用 `Files.createTempDirectory(...)` 下的新文件，`@AfterClass` 删除。
- 测试类必须显式触发 `ShellJdbcDriverContext` 的静态块，否则报
  `JDBC provider manager is not configured`。只在一个类里初始化会让其它类
  **依赖测试执行顺序**（单独跑失败、全量跑通过），必须每类各自初始化。
- H2 的 `NEXT VALUE` 在同一语句内多次调用返回同一个值；`INFORMATION_SCHEMA.SEQUENCES.BASE_VALUE`
  就是「下一次 nextval 返回值」，`RESTART WITH` 直接使用该语义，不要加增量。
- SQLite 的 `PRAGMA foreign_keys` 是连接级开关；连接按 `(database, schema)` 缓存，
  所以开关对同作用域的后续语句生效。

## 5. 入口对齐的三个陷阱

### 同名不同参：契约入口被「便捷重载」掩盖

H2 只实现了 `createFunction(H2Routine)`，契约入口 `createFunction(DBFunctionCreateParam)`
沿用 `DBClient` 的空实现。调用方按契约调用会「成功返回、函数不存在」。

- 检查方式：按**方法名 + 形参类型**比对，而不是只比对方法名；
  `python tools/dbclient-param-audit.py --silent-entries` 已内置该检查。
- 方言确实不支持时，覆写并抛异常（如 H2/SQLite 的 `createProcedure`），不要留空实现。

### 基类对象透传：只在真实执行时才炸

`dropViewIfExists(db, schema, name)` 早期实现 `new DBViewBase()` 再调 `dropView`，
而 MySQL/MariaDB/H2 的 `dropView` 内部强转为各自的 `XxxView`，真实执行直接
`ClassCastException`。

- 模板方法只有名称时，先 `selectXxx` 查出真实对象再删除。
- 方言侧若只在删除时用到基类属性（库名、模式、名称），把重载参数放宽到基类接口，
  从根上去掉强转。

### 按种类分派：同一入口对应不同真实对象

SQLite 的「函数」可能是视图（表函数视图）、表字段（生成列）或不可持久化的内置函数。
删除入口必须按 `kind` 分派，并对不可删除的种类明确拒绝：

| kind | 真实对象 | 删除动作 |
|---|---|---|
| `TABLE_VIEW` | 视图 | `DROP VIEW`（先做存在性校验） |
| `GENERATED_COLUMN` | 表字段 | `ALTER TABLE ... DROP COLUMN` |
| `BUILTIN` / `SQL_EXPRESSION` | 不存在 | 抛 `UnsupportedOperationException` |

## 6. 会话级开关的方言映射

| 语义 | MySQL / MariaDB | H2 | SQLite | 达梦 | SQL Server |
|---|---|---|---|---|---|
| 关闭外键检查 | `SET FOREIGN_KEY_CHECKS` | `SET REFERENTIAL_INTEGRITY` | `PRAGMA foreign_keys` | — | — |
| 显式插入自增值 | — | 不需要 | — | `SET IDENTITY_INSERT` | `SET IDENTITY_INSERT` |
| 重启序列 | — | `ALTER SEQUENCE ... RESTART WITH` | — | — | `ALTER SEQUENCE ... RESTART WITH` |

统一入口为 `setForeignKeyChecks` / `setIdentityInsert` / `restartSequence`，
业务层不得出现上述任一 SQL 字面量。
