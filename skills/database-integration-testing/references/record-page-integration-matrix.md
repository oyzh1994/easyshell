# 表记录 / 视图记录页集成测试矩阵

本文档定义「数据记录页」的测试方案。被测入口是 UI 的 `ShellDBRecordTabController`，
经 `ShellRecordTargets.of(表/视图树节点)` 委托到真实 client 的 CRUD。Mongo 文档页不在此范围，
函数/过程设计页也不是记录页。

## 1. 被测链路

```
ShellDBRecordTabController (统一记录页, 表/视图共用)
   ├─ init(target)               -> reload()
   ├─ addRecord()                -> target.newRecord() + 每列默认值 -> recordTable.addItem
   ├─ apply()                    -> created => insertRecord / changed => updateRecord
   ├─ deleteRecord()/deleteRecords() -> 单删/多删 -> target.delete()
   ├─ filter()/setFilters()      -> target.openFilter() -> reload(enabledFilters)
   └─ next/prev/first/last/pageJump -> target.selectPage(pageNo, limit, filters)
          |
          v
ShellRecordTargets.of(tableItem | viewItem)  (TargetBuilder)
   -> ShellDBTableTreeItem / ShellDBViewTreeItem 模板方法
   -> client.selectRecords / selectRecordCount / insertRecord / updateRecord / deleteRecord
   -> <方言>RecordSqlGenerator 生成 SQL -> 真实库
```

关键点：

- 表记录和视图记录**共用同一个 controller 与 target 接口**，差异只有 `view()` /
  `editable()` / `primaryKey()`。视图是否可编辑由 `ShellDBViewTreeItem.isUpdatable()` 决定。
- 视图可编辑性是矩阵固定要求：简单单表视图原生可更新，除 SQLite 等原生只读方言外
  `supportsUpdatableView()` 默认为 `true`，矩阵必须验证 `editable()=true` 且经视图
  UPDATE/INSERT/DELETE 全部落到基表；仅原生不支持的方言可显式覆写为 `false` 并记 SKIP。
- 驱动 `viewTarget()` 必须走 `selectViewsSimple`/`selectView` 读取真实视图对象，
  与 UI 树加载路径一致（含 `updatable` 标记），禁止手工 new 视图对象绕过可更新判定。
- 自增主键：`insert` 走 `RETURN_GENERATED_KEYS`，`DBRecordPrimaryKey.shouldReturnData()`
  为真时把生成键写回 `returnData`；`insertRecord` 之后 controller 用
  `select(key)` 回查并 `copyValues` 刷新整行（含自增 ID）。
- 有主键的更新/删除按主键定位；**无主键表**更新走 `updateByOriginal(data, original)`，
  删除走 `delete(data)` 按整行原始值定位。
- 分页：`selectPage(pageNo, limit, filters)` 生成 `LIMIT ? OFFSET ?`（H2/SQLite），
  count 用独立的 `selectRecordCount`；页码从 0 开始，`start = pageNo * limit`。
- 过滤：`DBRecordFilter(column, value, condition, enabled, joinSymbol)`；
  `enabled=false` 的过滤被 `enabledFilters()` 丢弃；SQL 由 `DBUtil.buildCondition` 拼接。

## 2. 测试分层

| 层 | 入口 | 覆盖 | 稳定性 |
| --- | --- | --- | --- |
| L1 target/真实库 | `ShellRecordTargets.of(真实树节点)` | 增删改查/过滤/分页的真实 SQL 与数据落库 | 高，矩阵主力 |
| L2 UI controller | 反射调用 controller 私有方法 | 新增默认值、apply 遍历、单删/多删编排、分页/过滤回调、标脏 | 中，少量 smoke |

弹窗外壳（`reload()`/`deleteRecord()`/`filter()` 里的 `StageManager.showMask`、
`MessageBox.confirm`、`openFilter`）在无头环境不可驱动，因此 L2 只反射调用无弹窗的
私有实现：`doReload()/addRecord()/apply()/deleteRecords()/setFilters()+doReload()/initDataList()`。
这与表设计页 UI smoke 的取舍一致：跳过外壳，覆盖参数构建与落库链路本身。

## 3. 测试维度与场景

方言 × 对象类型 = 执行轴：`H2 / SQLite` × `表记录 / 视图记录`。

### 3.1 新增 (Insert)

| 场景 | 断言 |
| --- | --- |
| 全字段插入 | 影响行数 1；按主键回查所有列值一致 |
| 自增列留空 | 生成键非空且唯一；回查行的自增列 = returnData；两次插入 ID 递增 |
| 手工主键插入 | 主键按用户提供值落库；重复主键被拒绝（异常） |
| 默认值填充（UI addRecord） | 列 `supportDefaultValue()` 的默认值被写进新记录；无默认值的列为 null |
| NOT NULL 缺值 | 插入被拒；表行数不变；无半截写入 |
| 特殊数据类型 | 整数/小数/布尔/日期/UUID/JSON/大文本/中文/emoji/引号/反斜杠 原样往返 |

### 3.2 删除 (Delete)

| 场景 | 断言 |
| --- | --- |
| 单删（按主键） | 影响行数 1；目标行消失；其余行数与值不变 |
| 多删（批量选中） | 按 UI `deleteRecords` 顺序逐条删，全部成功；剩余集合精确匹配 |
| 多删中途失败 | 某条删除失败时中断，已删行保留，未删行保留，返回失败信号 |
| 删除后分页 count | count 减 1 / 减 N；末页越界时不会返回幽灵行 |
| 删除 new 记录（未落库） | `deleteRecord` 对 created 行直接返回成功，不产生 DELETE |

### 3.3 编辑 (Update)

| 场景 | 断言 |
| --- | --- |
| 自增主键行更新非主键列 | 按主键定位；只更新 changed 列；主键列未被改写 |
| 普通主键行更新 | changed data 落库；原值以外的列保持不变 |
| 更新主键列 | `isColumnChanged(pk)` 为真时主键进入 update data；回查按新主键命中 |
| 无主键表按原始值更新 | `updateByOriginal` 命中唯一行；其余行不受影响 |
| 清空列（设为 null） | 可空列写 null 落库；NOT NULL 列写 null 被拒且不改数据 |
| 数据类型改写 | 字符串↔数值↔布尔↔null 多次改写，回读与期望一致 |

### 3.4 过滤 (Filter)

| 场景 | 断言 |
| --- | --- |
| 等值过滤 | 仅命中匹配行；count 为命中数 |
| LIKE 模糊 | 前缀/包含匹配；大小写行为按方言记能力开关 |
| NULL / NOT NULL | 命中空值行 / 非空值行 |
| 多条件 AND / OR | joinSymbol 生效；结果集合精确匹配 |
| 禁用条件不生效 | `enabled=false` 的条件被忽略，结果与无条件一致 |
| 过滤 + 分页组合 | 过滤后的分页 count 与分片正确 |

### 3.5 分页 (Paging)

| 场景 | 断言 |
| --- | --- |
| 首页 / 下一页 / 末页 | 各页数据集合与顺序正确，页内 limit 生效 |
| 跳页 | `pageJump` 到指定页；越界页返回空或按方言约定 |
| 尾页不足一页 | 最后一页行数 = 余数；count 仍为总数 |
| 空表分页 | count=0，dataList 空，不抛异常 |
| 数据量边界 | limit=1、limit=总数、limit>总数 三种分页正确 |

### 3.6 视图记录 (View)

| 场景 | 断言 |
| --- | --- |
| 只读视图（原生只读方言） | 仅 SQLite 等原生不支持视图写入的方言：`editable()=false`；UI 隐藏增删改按钮；写入记显式 SKIP |
| 简单单表视图（默认要求） | 除原生只读方言外默认 `editable()=true`；经视图更新/新增/删除均落到基表并回读一致 |
| 视图目标加载 | `viewTarget()` 经真实 `selectViewsSimple`/`selectView` 装载视图，`updatable` 标记与 UI 树一致 |
| 视图过滤/分页 | 与表记录走同一路径，结果正确 |

### 3.7 字段列表元数据 (Column Metadata)

| 场景 | 断言 |
| --- | --- |
| 顺序与位置 | `columns()` 名称/数量/ordinal position 与目录一致；特殊列名不漏列 |
| 主键/自增 | `isPrimaryKey()`/`isAutoIncrement()` 正确；复合主键两列都标记 PK |
| 生成列/虚拟列 | `isGenerated()`/`isVirtual()`/`generatedStorage`/表达式回读正确；简写 `AS (...)` 也识别 |
| 默认值/非空 | `getDefaultValue()`/`isNullable()` 与 DDL 一致 |
| 可写性与标签 | `isDmlWritable()=false`；字段信息标签包含 PK/自增/生成/虚拟 |

### 3.8 约束与触发器对记录的影响

| 场景 | 断言 |
| --- | --- |
| 默认值 | 未赋值列走 DB DEFAULT；显式值（含 0）覆盖 DEFAULT；编辑清空写 null |
| 生成列写入 | 新增/编辑时生成列被过滤，值随基础列自动重算；直接 UPDATE 生成列被数据库拒绝 |
| 外键 | 非法父键新增/编辑被拒；父行删除受限；`ON DELETE CASCADE` 生效 |
| CHECK / UNIQUE | 非法金额编辑被拒且原值不变；重复编码新增被拒且行数不变 |
| 触发器 | INSERT/UPDATE/DELETE 都触发审计写入，动作与新值/旧值正确 |

## 4. 能力开关（显式 SKIP，禁止静默跳过）

- `supportsUpdatableView()`：方言是否原生支持可更新视图。**默认 `true`**（H2/PG/MySQL/
  MariaDB/SQLServer/DB2/达梦/Oracle/Access 简单单表视图均可写）；仅原生只读的 SQLite
  （及通用 JDBC 兼容分支）覆写为 `false` 并写明理由，其余方言不得随意回退为只读。
- `supportsUpdatePrimaryKey()`：方言是否允许直接改主键值。
- `supportsJsonType()` / `supportsUuidType()`：特殊字面量类型。
- `caseSensitiveLike()`：LIKE 大小写行为差异。
- `supportsSqlTrigger()`：能否用纯 SQL 建触发器；H2 需要 Java 触发器类，显式 SKIP。
- 虚拟/STORED 生成列按方言能力分别落 lane，未落 lane 的场景显式 SKIP。
- 每个 SKIP 必须在矩阵单元写明理由。

## 5. 运行方式

```bash
# 本地矩阵（H2 + SQLite × 表/视图）
mvn -o -Dtest=RecordMatrixTest test

# UI controller smoke
mvn -o -Dtest=H2RecordUiSmokeTest test

# 过滤器取值语义回归（9 个 SQL 方言，无数据库）
mvn -o -Dtest=RecordFilterValueTest test

# 字段对象元数据与标签回归（9 个 SQL 方言，无数据库）
mvn -o -Dtest=RecordColumnMetadataTest test

# 一次性定向回归（本地矩阵 + UI smoke + 表设计 smoke + 过滤器/元数据语义）
mvn -o -Dtest=RecordFilterValueTest,RecordMatrixTest,RecordColumnMetadataTest,H2RecordUiSmokeTest,H2TableDesignUiSmokeTest,TableDesignMatrixTest test

# 真库（从连接导出文件注入凭据，密码不回显）
# PG_HOST/PG_PORT/PG_USER/PG_PASSWORD/PG_DATABASE 环境变量
mvn -o -Dtest=PostgresqlRecordLiveTest test
```

真库注入沿用 `table-design-integration-matrix.md` 的约定：临时 Python 读取
`/Users/oyzh/Desktop/EasyShell-连接-2026-12-05.json` 中 `connects` 的名称，注入 env 后
调用 Maven；密码不回显、不写源码。

## 6. 判定规则

- FAIL = 真实产品缺陷（SQL 生成错误、数据被静默改写、分页/过滤结果错误、
  自增回写错误、删多删中断语义错误）。
- SKIP = 方言能力不具备，需写明理由，不得静默吞掉。
- 任何新增场景若发现 FAIL，先修最低公共层（SQL 生成器 / client / target），
  再补 statement 级回归，然后重跑矩阵。

## 7. 已实现场景与当前基线

L1 矩阵 `RecordMatrixTest` 注册 16 个场景（H2 × SQLite）：

| 场景 | 覆盖 |
| --- | --- |
| `column-metadata` | 顺序/position、主键/自增、生成/虚拟列、默认值、标签、复合主键/特殊列名 |
| `default-value` | 默认值生效、显式值覆盖、编辑清空、identity 显式赋值 |
| `generated-column` | 生成列新增计算、编辑重算、不可写、SQLite 简写 VIRTUAL 生成列 |
| `constraint-effects` | 外键/CHECK/UNIQUE 拒绝、父行删除受限、级联删除、失败原子性 |
| `trigger-effects` | SQLite 触发器 INSERT/UPDATE/DELETE 审计副作用；H2 显式 SKIP |
| `insert-record` | 自增键回写/递增、手工主键、重复主键、NOT NULL 失败、特殊类型 |
| `delete-record` | 单删、多删、删未落库 created 行 |
| `multi-delete-failure` | 复刻 `deleteRecords()` 逐条删除与首失败中断；已删/未删行精确断言 |
| `update-record` | 自增主键行更新、清空列、类型改写、主键更新 |
| `no-primary-key` | 无主键表按 original 更新/删除，不影响其它行 |
| `data-types` | 整数/长整数/小数/布尔/文本/日期时间，特殊字符与 NULL 往返 |
| `filter-record` | 等值、LIKE、NULL/NOT NULL、AND、disabled、过滤+分页 |
| `advanced-filter` | BETWEEN、IN、OR、OR/AND 优先级、空连接符默认 AND、过滤 count 一致性 |
| `paging-record` | 首页/跳页/末页、无重复无遗漏、limit 边界、空表 |
| `view-record` | 视图 target/列数、分页、过滤、只读判定、可更新视图经视图更新/新增/删除落基表 |
| `composite-record` | 批量新增→多删→编辑→过滤分页→数据指纹→失败更新原子性 |

当前基线：**121 PASS / 0 FAIL / 3 SKIP**（H2 视图可编辑写入 PASS；仅 SQLite 视图写入
显式 SKIP）。SKIP 分别为 SQLite 只读视图写入、H2 纯 SQL 触发器 lane、非 SQLite 的
VIRTUAL 生成列 lane，均写明理由。

L2 `H2RecordUiSmokeTest`（4/4）真实加载 `shellDBRecordTab.fxml`，注入真实 target 后：
- 表格加载真实行、apply 初始禁用、有主键表不误报缺失主键；
- `addRecord()` → 填值 → `apply()` 落库 → `deleteRecords()` 删除，UI 与库同步；
- `setFilters()` + `doReload()` 过滤，`initDataList(1)` 跳第二页；
- 视图记录加载，无主键表显示缺失主键警告。

无库单测 `RecordColumnMetadataTest` 覆盖 9 个 SQL 方言字段对象的主键、自增、生成、
虚拟标记与字段信息标签；`RecordFilterValueTest` 覆盖 9 方言过滤器取值语义，均通过。

PG 真库 lane `PostgresqlRecordLiveTest`（独立 schema `easyshell_pg_record_live`）
复用 15 个可移植场景（含 `ViewScenario`），当前 **59 PASS / 0 FAIL / 1 SKIP**。
`DeleteScenario` 因使用 PG 不支持的 `GROUP_CONCAT` 未纳入。

## 8. 真库发现的真实缺陷与修复

PG lane 首次运行出现 `NAME = '='`、`BETWEEN null`、`AMT >= '>='`，根因不是 SQL 生成器，
而是方言 `RecordFilter.value()`：当 `valueBox == null` 时返回了 `condition.getValue()`
（运算符文本 `=`/`>=`），而不是 `setValue()` 注入的值。H2/SQLite 早已用
`if (valueBox == null) return value;` 规避，其余 7 个 SQL 方言仍有此问题。

已统一修复：`PostgresqlRecordFilter`、`MysqlRecordFilter`、`MariadbRecordFilter`、
`SqlServerRecordFilter`、`OracleRecordFilter`、`Db2RecordFilter`、`DamengRecordFilter`。
并新增 `RecordFilterValueTest`（9 个 SQL 方言，无库）锁住语义，避免后续方言复制粘贴回退。

测试侧另补两类方言差异：
- PostgreSQL BOOLEAN 可回读为 `t/f`，`equalsBoolean` 兼容 `true/false/1/0/t/f`；
- `joinSymbol` 属于**前一条**生效条件（读取后拼到下一条之前），OR 必须设在 f1 上。

字段元数据与约束场景又发现并修复三类真实缺陷：

1. **SQLite 字段位置缺失**：`PRAGMA table_xinfo` 用 `cid`（0 基）给出字段顺序，
   `ShellSqliteClient.selectColumns()` 没有写入 `position`。记录/设计页字段列表因此
   缺少顺序元数据。已改为 `position = cid + 1`，与 H2/PG 对齐。
2. **SQLite 简写生成列被误判**：SQLite 官方允许 `col AS (expr) VIRTUAL`，而解析正则
   只认 `GENERATED ALWAYS AS (...)`；同时 `VIRTUAL/STORED` 只写进 storage，未落到
   `isVirtual()`。已扩展 `SQLiteColumnDefinitionParser.GENERATED`，并让
   `SQLiteColumn.setGeneratedStorage()` 同步维护 virtual 标记。
3. **PG 显式 identity/serial 值被静默丢弃**：`PostgresqlRecord.getRecordData()` 与
   `ShellPostgresqlClient.skipInsertColumn()` 原先无条件跳过自增/序列列，导致
   `GENERATED BY DEFAULT AS IDENTITY`、`SERIAL` 的显式主键值不进入 INSERT。
   已统一为“空值或仍等于序列默认值才交给数据库生成”；`GENERATED ALWAYS AS IDENTITY`
   的非法显式值仍由数据库拒绝。

## 9. 官方资料依据

- PostgreSQL Data Definition / Constraints / Generated Columns：
  <https://postgresql.org/docs/current/static/ddl.html>、
  <https://postgresql.org/docs/current/ddl-generated-columns.html>
  - `GENERATED ALWAYS AS IDENTITY` 禁止普通 INSERT/UPDATE 显式写值；
    `BY DEFAULT` 允许显式值。
  - 生成列不可直接写，默认值只在插入时生效。
  - 主键/外键/CHECK/UNIQUE 的语义与约束验证时机。
- SQLite Generated Columns：<https://sqlite.org/gencol.html>
  - `VIRTUAL`/`STORED` 差异；简写 `AS (expr)` 默认 VIRTUAL。
  - 生成列不能写、不能带 DEFAULT、不能做主键。
  - 生成列不进 `PRAGMA table_info`，需用 `table_xinfo`（项目已使用）。
- H2 Features / System Tables / SQL Grammar：
  <https://h2database.com/html/features.html>、
  <https://h2database.com/html/systemtables.html>、
  <https://h2database.com/html/grammar.html>
  - `IS_IDENTITY`、`IDENTITY_GENERATION`、`IS_GENERATED`、`GENERATION_EXPRESSION`
    的目录字段来源。
  - `GENERATED ALWAYS/BY DEFAULT AS IDENTITY` 与生成列的默认语义。
- MySQL/MariaDB 生成列与 SQLServer 计算列遵循同类规则：生成列不可直接写，
  虚拟列不落存储；9 方言字段对象标记由 `RecordColumnMetadataTest` 统一锁定。
- SQLServer computed column / `IDENTITY_INSERT`：
  <https://learn.microsoft.com/en-us/sql/relational-databases/tables/computed-columns>
  - 计算列不能作为 INSERT/UPDATE 目标；`GENERATED ALWAYS AS` 列默认只读。
  - `IDENTITY_INSERT` 需会话级开启，且同一会话同时只能对一张表开启。
- DB2 标识列/生成列：<https://www.ibm.com/docs/zh/db2/10.1.0?topic=concepts-auto-numbering-identifier-columns>
  - `GENERATED ALWAYS AS IDENTITY` 不允许普通 INSERT 显式赋值；
    `GENERATED BY DEFAULT` 才允许。
  - 主键/唯一键列必须显式 `NOT NULL`（SQLCODE=-542 / SQLSTATE=42831），
    测试夹具因此统一用 `primaryKeyColumnDdl()`。
- Oracle Database SQL Reference：<https://docs.oracle.com/en/database/oracle/oracle-database/>
  - `GENERATED BY DEFAULT AS IDENTITY` 可显式赋值，`GENERATED ALWAYS` 不可；
    序列回读需按会话当前值处理。
  - `BOOLEAN` 不可用 PL/SQL 之外的普通 SQL 列类型，测试夹具改用 `NUMBER(1)`。

## 10. 全方言真库基线与二次深入验证

第二轮不再只依赖内存库/PG，而是把方言差异收敛到 `DialectProfile` + `RecordDriver`
能力方法（生成列语法、布尔/时间/大整数类型、日期字面量、显式 identity 能力、主键
NOT NULL 要求），再逐方言跑真库。当前基线（2026-12-12）：

| 真库 lane | 结果 |
| --- | --- |
| `PostgresqlRecordLiveTest` | **59 PASS / 0 FAIL / 1 SKIP** |
| `MysqlFamilyRecordLiveTest` / MySQL | **59 PASS / 0 FAIL / 2 SKIP** |
| `MysqlFamilyRecordLiveTest` / MariaDB | **59 PASS / 0 FAIL / 2 SKIP** |
| `MultiDialectRecordLiveTest` / SQLServer | **59 PASS / 0 FAIL / 3 SKIP** |
| `MultiDialectRecordLiveTest` / DB2 | **59 PASS / 0 FAIL / 3 SKIP** |
| `MultiDialectRecordLiveTest` / 达梦 | **59 PASS / 0 FAIL / 3 SKIP** |
| `MultiDialectRecordLiveTest` / Oracle | **60 PASS / 0 FAIL / 2 SKIP** |

合计 **414 PASS / 0 FAIL / 16 SKIP**；本地 H2+SQLite 仍为 **121 PASS / 0 FAIL / 3 SKIP**。
SKIP 均写明方言能力理由（视图写入、纯 SQL 触发器、VIRTUAL 生成列、显式 identity 等），
没有静默跳过。

二次深入时还用 DB2 原生 CLI 与线程栈做过根因确认，而非把慢查询当超时处理：
Java 主线程栈停在 DB2 JCC 的 `statement.execute`，CLI 执行同一条 CREATE TABLE 却瞬时成功。
进一步用原生 JDBC 复现发现连接关闭时报 `ERRORCODE=-4471`（事务仍活动），
证明产品 SQL 执行入口把连接改成手动提交后从未提交，连续 DDL 会遗留锁并互相挂住。

由此新增/确认的真实产品修复：

1. **SQL 执行入口事务语义**：DB2、MySQL、MariaDB、Oracle、达梦的 `executeSql()`
   改为读取原 autoCommit、执行期使用自动提交、finally 恢复；PG/SQLServer 已是此语义。
   避免 DML 被关闭连接回滚，也消除 DB2 DDL 锁等待。
2. **Oracle 显式 identity/序列值**：`ShellOracleClient.insertRecord()` 不再无条件过滤
   默认值序列列；`getAutoIncrementCurrVal()` 与回读分支兼容 identity/序列两种默认值来源。
3. **跨方言显式自增**：PG/MySQL/MariaDB/SQLServer/DB2/达梦/Oracle 统一为
   “空值或仍等于序列默认值才跳过 INSERT 列”，显式值必须落库。
4. **MySQL/MariaDB 字段元数据**：`DECIMAL(18,4)` 见逗号即拆分精度，不再解析崩溃；
   `position` 改为 1-based，与其余方言一致。
5. **测试助手修正**：`RecordOps.insert()` 统一用 `primaryKey.data()` 返回主键，
   覆盖“只写 returnData”与“回写时同步设置 data”两种方言实现；
   `SimpleLiveDbDriver.execute()` 失败时带出数据库错误码和语句，禁止静默失败。


## 11. 视图可编辑性纳入矩阵默认要求 (2026-12-19)

- `RecordDriver.supportsUpdatableView()` 默认改为 `true`，仅 SQLite 原生只读覆写为
  `false`；`ViewScenario` 对支持方言要求 `target.editable()=true` 并经视图执行
  UPDATE（改 NAME 落到基表）、INSERT（新增 ID=4 落到基表）、DELETE（删除落基表）。
- 各测试驱动 `viewTarget()` 改为走 `selectViewsSimple`/`selectView` 加载真实视图对象
  （与 UI `ShellDBViewsTreeItem.selectViewsSimple` 同路径），避免手工 new 视图对象时
  `updatable` 恒为 false 只测到只读分支；视图不存在时显式抛错。
- 修复 Oracle `selectView`/`selectViews`：完整与简略加载（full=false，树节点列表路径）
  原先无条件 `view.setUpdatable(true)`，现统一读取 `ALL_VIEWS.READ_ONLY` 判定，避免
  `WITH READ ONLY` 视图被误判可编辑。
- 真库验证（2026-12-19）：H2/SQLite 本地矩阵 121 PASS/3 SKIP；PG 59/1；MySQL 59/2；
  MariaDB 59/2；SQLServer 59/3；DB2 59/3；达梦 59/3；Oracle 60/2，全部 0 FAIL；
  各支持方言 `view-record` 5/5 PASS（含 `view-insert-delete`），仅 SQLite 的
  `view-insert-delete` 显式 SKIP。Access 简单查询视图可写由
  `AccessClientIntegrationTest#viewRecordColumnsAndRows` 覆盖。
