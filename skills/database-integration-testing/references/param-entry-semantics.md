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
