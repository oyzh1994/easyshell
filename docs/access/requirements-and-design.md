# Microsoft Access 数据库管理功能需求与设计

## 1. 文档目的

本文档记录 Microsoft Access（`.accdb` / `.mdb`）经 UCanAccess JDBC 驱动接入 EasyShell 的能力调研结论、功能范围、架构设计、UI 显隐规则、异常策略、测试矩阵与验收标准。

Access 是**文件型桌面数据库**，与 SQLite 同属单文件单连接模型，但其 SQL 方言、对象模型和驱动能力与 SQLite/MySQL 差异很大。设计以 `docs/sqlite/requirements-and-design.md` 与通用 JDBC 兼容模式（`docs/jdbc-driver-extension-backlog.md`、`cn.oyzh.easyshell.jdbc`）为参照，**只展示完整支持的能力，不完整支持的设计器/管理入口一律隐藏**。

## 2. 能力调研（UCanAccess 5.1.3 实测）

调研驱动：`io.github.spannm:ucanaccess:5.1.3`（`ucanaccess-5.1.3-uber.jar`，内置 shaded Jackcess 5.1.0 与 HSQLDB 2.7.4，纯 Java）。
调研方式：真实创建 `.accdb` / `.mdb` 文件，经 JDBC 逐项执行 DDL/DML/元数据/事务/错误场景探针（探针不入库）。

### 2.1 连接与文件

| 项目 | 结论 |
| --- | --- |
| URL | `jdbc:ucanaccess://<绝对路径>`；URL 参数以 `;key=value` 追加 |
| 新建文件 | 目标不存在时打开会失败；需带 `;newDatabaseVersion=V2010`（`.accdb`）或 `V2003`（`.mdb`）创建 |
| 驱动类 | `net.ucanaccess.jdbc.UcanaccessDriver` |
| 产品/版本 | `getDatabaseProductName()=UCanAccess driver for Microsoft Access databases using HSQLDB`，`getDatabaseProductVersion()=V2010 [VERSION_14]`（`.mdb` 为 V2003 等） |
| 并发 | 同一文件可被多个连接同时打开；写操作互不感知隔离（Jackcess 直写） |
| 加密/密码 | 创建支持 `;password=xxx`；**但无密码也能打开加密库**（驱动/Jackcess 语义限制），不作为安全能力承诺；连接表单不提供密码字段，环境参数可手写 `password=xxx` |
| 只读 | 驱动不识别 `readOnly=true`（告警 `Unknown driver property readOnly`，仍可写）；**只读由客户端层强制**：拦截 DDL/DML，记录页与查询页写入报只读错误 |
| 锁/错误后状态 | 某些不可恢复错误（如外键关系悬空、同表多个 AutoNumber 等驱动内部异常）发生后 UCanAccess 会关闭底层连接；此时包装连接仍可能报告 `isClosed()=false`、`isValid()=true`，但后续元数据/查询报 `UCAExc:::5.1.3 connection exception: closed`。因此 `ShellAccessConnManager.isValid` 除 `isClosed/isValid` 外还执行一次轻量元数据探针（`getMetaData().getTables(null, null, "__easyshell_access_probe__", ["TABLE"])`）捕获异常返回 false，由 `DBConnManager` 重建连接 |

### 2.2 标识符与 SQL 方言

| 项目 | 结论 |
| --- | --- |
| 标识符引号 | 元数据 `getIdentifierQuoteString()` 返回反引号 `` ` ``；`` `name` `` 与 `[name]` 均可用；**双引号 `"name"` 不可作标识符**（报 `unexpected token`），双引号在 UCanAccess 中被当作字符串字面量 |
| 大小写 | `storesUpperCaseIdentifiers()=true`；元数据查询大小写不敏感（`getColumns("p")` 与 `getColumns("P")` 均可用），自定义大小写表 `CaseTbl` 也能命中；返回的列名保留原始大小写 |
| 字符串引号 | 单引号；`WHERE code = "a"` 也可执行（双引号字符串） |
| 日期字面量 | `#yyyy-MM-dd#` 支持（`WHERE created > #2020-01-01#`）；`NOW()` 支持 |
| 分页 | `TOP n`、`LIMIT n`、`LIMIT n OFFSET m`、`OFFSET m ROWS FETCH NEXT n ROWS ONLY` 均支持 |
| 参数化 | `PreparedStatement` 的 SELECT/INSERT/UPDATE/DELETE 正常；**DDL 必须使用普通 `Statement`**（PreparedStatement 执行 DDL 会告警并可能失败） |
| 系统目录 | `information_schema.*` 是 HSQLDB 目录（含大量系统视图），不能直接当成 Access 对象列表；对象发现一律走 `DatabaseMetaData.getTables/getColumns/...` |
| `getCatalogs()`/`getSchemas()` | 抛 `SQLFeatureNotSupportedException`，无库/模式层级 |
| 名称长度 | `getMaxColumnNameLength=128` |

### 2.3 数据类型

Access 列类型与 JDBC 映射（`getColumns` 实测）：

| Access 类型（DDL 可用名） | JDBC `TYPE_NAME` | `DATA_TYPE` | 说明 |
| --- | --- | --- | --- |
| `COUNTER` / `AUTOINCREMENT` | `INTEGER` | 4 | 自增主键；DDL 列定义可用 `COUNTER`/`AUTOINCREMENT`，`ORIGINAL_TYPE` 给出原始类型；但 `IS_AUTOINCREMENT` **恒为 `NO`**（驱动不报告自增），`DBColumn.isAutoIncrement()` 为 false，生成键回填改由客户端 `shouldReturnGeneratedKeys` 钩子处理 |
| `LONG` / `INTEGER` / `INT` | `INTEGER` | 4 | 32 位整数 |
| `SMALLINT` | `SMALLINT` | 5 | 16 位整数 |
| `BYTE` | `TINYINT` | -6 | 字节 |
| `DOUBLE` | `DOUBLE` | 8 | 双精度 |
| `SINGLE` / `FLOAT` / `REAL` | `REAL`/`FLOAT` | 8 | 单精度（映射为浮点） |
| `NUMERIC(p,s)` / `DECIMAL(p,s)` | `DECIMAL` | 3 | 定点小数（`COLUMN_SIZE=100`、`DECIMAL_DIGITS=s`） |
| `CURRENCY` | `DECIMAL` | 3 | 货币，4 位小数 |
| `TEXT(n)` / `VARCHAR(n)` | `VARCHAR` | 12 | `COLUMN_SIZE=n` |
| `MEMO` / `LONGVARCHAR` | `LONGVARCHAR`（长文本以 `LONGVARCHAR`/`VARCHAR` 呈现） | 12 | 长文本（UTF-8 含 emoji/NUL 完整往返） |
| `DATETIME` / `DATE` / `TIME` | `TIMESTAMP` / `DATE` / `TIME` | 93/91/92 | 日期时间 |
| `YESNO` / `BOOLEAN` / `BIT` | `BOOLEAN` | 16 | 布尔 |
| `BINARY(n)` / `VARBINARY(n)` | `VARBINARY`/`BINARY` | -3/-2 | 二进制 |
| `OLE` | `LONGVARBINARY`/`BLOB` | 2004 | OLE 对象/大二进制 |
| `GUID` | `VARCHAR` | 12 | GUID 文本，插入 `{...}` 格式 |

DDL 中不可用的类型名：`OLEOBJECT`、`LONGCHAR`、`LONGBINARY`、`IDENTITY(1,1)`（报 `type not found` / `unexpected token: (`）。DDL 使用上表左列名称。

### 2.4 DDL 能力实测

| 语句 | 结果 | 备注 |
| --- | --- | --- |
| `CREATE TABLE ... (col TYPE ... , [CONSTRAINT name] PRIMARY KEY/UNIQUE/FOREIGN KEY/CHECK ...)` | 支持 | `COUNTER PRIMARY KEY`、复合主键（表级 `PRIMARY KEY (a, b)`）、`DEFAULT`、`NOT NULL`、`CHECK (val > 0)`、单列 `UNIQUE`、`FOREIGN KEY (col) REFERENCES t(col)` 全部生效并在写入时强制校验 |
| `CREATE TABLE ... AS SELECT ...` | 支持 | 驱动支持（CREATE_TABLE_AS_SELECT） |
| `ALTER TABLE t ADD [COLUMN] c TYPE [DEFAULT ...]` | 支持 | 表已有数据时新增 NOT NULL 列必须带 DEFAULT，否则驱动/客户端报错；空表允许无默认的 NOT NULL 列 |
| `ALTER TABLE t RENAME TO t2` | 支持 | 可用新名继续访问 |
| `ALTER TABLE t ADD CONSTRAINT fk FOREIGN KEY (...) REFERENCES p(...)` | 支持 | 受现有数据约束校验；需数据类型匹配（`COUNTER` 列映射为 INTEGER，引用列须同为 `COUNTER` 或可比较整型） |
| `ALTER TABLE t ADD CONSTRAINT ... PRIMARY KEY (...)` | 支持（驱动声明命令） | 需表无主键（有则驱动告警忽略） |
| `ALTER TABLE t DROP CONSTRAINT fk` | 不支持（仅 Hibernate 模式） | 报 `UnsupportedOperationException` |
| `ALTER TABLE t ALTER COLUMN c TYPE(...)` / `MODIFY COLUMN` | **不支持** | 报 `type not found` / `Feature not supported` |
| `ALTER TABLE t DROP COLUMN c` | **不支持** | `SQLFeatureNotSupportedException: Feature not supported` |
| `CREATE [UNIQUE] INDEX idx ON t (c)` | **支持**（须用 `Statement`） | 建立后 `getIndexInfo` 可读；唯一索引与唯一约束语义一致 |
| `DROP INDEX idx` | **不支持** | `Feature not supported` |
| `DROP TABLE t` | 支持 | `DROP TABLE t CASCADE` 不识别；带外键引用时的行为受驱动限制，删除后可能残留关系记录导致后续连接异常，客户端测试按顺序删除子表 |
| `CREATE VIEW` / `DROP VIEW` / `CREATE OR REPLACE VIEW` | **不支持** | `Feature not supported`；保存查询（Access Query）由 Access 客户端维护，UCanAccess 只加载读取 |
| 触发器 / 存储过程 / 函数 / 序列 / 事件 / 类型 | **不存在** | Access 无对应对象；`getFunctions/getProcedures` 返回的是 HSQLDB 内建函数（251 个函数、10 个过程），客户端必须过滤为空 |
| 表/列注释 | **不支持** | 无 `COMMENT ON`，元数据 `REMARKS` 恒空 |
| 自增重置（ALTER TABLE ... AUTOINCREMENT） | 驱动支持 `ALTER TABLE t ALTER COLUMN id COUNTER(n,n)` / `DISABLE/ENABLE AUTOINCREMENT ON t` 语法（`DDLType` 声明），本期未在 UI 暴露 | 列为有限能力，矩阵只覆盖已实现路径 |

### 2.5 DML 与事务

| 项目 | 结论 |
| --- | --- |
| `INSERT`/`UPDATE`/`DELETE`/`SELECT` | 支持；`INSERT INTO t DEFAULT VALUES` 可用 |
| 生成主键 | `Statement.RETURN_GENERATED_KEYS` 可用，`getGeneratedKeys()` 返回自增 `COUNTER` 值（`PreparedStatement` 连续插入依次返回 1、2）；列元数据 `IS_AUTOINCREMENT` 恒 `NO`，因此客户端按「主键无数据即需回填」覆写 `shouldReturnGeneratedKeys(param)` |
| 批量 | `addBatch`/`executeBatch` 返回正常更新计数；`ShellAccessClient.insertBatch` 只读拦截 |
| 事务 | `setAutoCommit(false)` + `commit`/`rollback` 对 DML 生效；**DDL 隐式提交不可回滚**（事务内 `CREATE TABLE` 回滚后表仍存在） |
| 空串与 NULL | 文本列插入空串按 Access 语义存储，读取可能为 `NULL`（Access 文本空串与 NULL 不区分）；矩阵未将空串作为强约束，按驱动实际往返值断言 |
| 约束错误信息 | `UcanaccessSQLException: UCAExc:::5.1.3 integrity constraint violation: ...`，被包装为 `ShellException` 保留原消息 |

### 2.6 视图 / 保存查询（只读）

- Access 的“查询”对象中 `SELECT` / `UNION` / `CROSSTAB` 类型会被 UCanAccess 加载为 HSQLDB 视图，可通过 `SELECT * FROM [查询名]` 读取；动作查询（追加/更新/删除/生成表）加载为过程，不可作为视图查询。
- UCanAccess 与 Jackcess 均**不提供创建/修改/删除保存查询的公开 API**（`CREATE VIEW` 报不支持，Jackcess 只有 `getQueries()` 读取）。
- 因此 Access **视图只支持浏览**：列表（`DatabaseMetaData.getTables` 的 `VIEW` 类型）、字段、定义（`VIEW_DEFINITION`，失败则留空）与只读数据页；**不支持新建/设计/删除/重命名/克隆视图**，对应菜单和设计页全部不展示。

### 2.7 元数据 API 实测

| API | 结果 |
| --- | --- |
| `getTables(null, null, "%", null)` | 仅返回用户表（实测 1 张表返回 1 行，无系统表、无 HSQL 系统视图）；表类型 `TABLE`；保存查询出现后预期为 `VIEW` |
| `getTables(catalog, schema, pattern, types)` | 支持；名称模式大小写不敏感 |
| `getColumns` | 支持；返回 `COLUMN_NAME/TYPE_NAME/DATA_TYPE/COLUMN_SIZE/DECIMAL_DIGITS/IS_NULLABLE/IS_AUTOINCREMENT/ORDINAL_POSITION` 及 `ORIGINAL_TYPE`；`COLUMN_DEF` 对数值默认值可回显（如 `LONG DEFAULT 0` 返回 `0`），**并非恒 null**；`IS_AUTOINCREMENT` 恒 `NO`；`IS_NULLABLE` 对 NOT NULL 列正确返回 `NO`（实测 `code TEXT(20) NOT NULL` → NO） |
| `getPrimaryKeys` | 支持；返回 `COLUMN_NAME` 与 `PK_NAME`（如 `SYS_PK_10366`） |
| `getIndexInfo` | 支持；返回主键索引（唯一）与 `CREATE INDEX` 建立的索引（含 `NON_UNIQUE`、列、序号） |
| `getImportedKeys` / `getExportedKeys` | 支持；`getImportedKeys(null,null,"t")` 实测返回 `FK_NAME/FKTABLE/FKCOL/PKTABLE/PKCOL/KEY_SEQ/UPDATE_RULE/DELETE_RULE`（如 CASCADE=0、NO ACTION=3） |
| `getTypeInfo` | 返回 25 种标准 JDBC 类型（HSQL 映射），非 Access 类型全集 |
| `getFunctions` / `getProcedures` | 返回 HSQL 内建例程（不可暴露给用户） |
| `isValid` | **不可靠**：底层会话被关闭后包装连接仍可能报告 `isClosed()=false`、`isValid()=true`，需在使用前做一次元数据访问探针（见 `ShellAccessConnManager.isValid`） |

### 2.8 能力结论汇总

| 能力 | 支持程度 | 说明 |
| --- | --- | --- |
| 连接/新建/打开/关闭 | 完整 | 新建需 `newDatabaseVersion`；只读由客户端强制 |
| SQL 查询/多语句/事务（DML） | 完整 | DDL 隐式提交；错误后可能需重连 |
| 表浏览、字段、主键、索引、外键、表 DDL 查看 | 完整 | 表注释不可用；数值默认值可回显；自增属性元数据不报告 |
| 记录增删改查、分页、条件过滤、生成主键 | 完整 | 空串/NULL Access 语义需按真值断言 |
| 一般 SQL 记录编辑（`executeSql` DDL/DML） | 完整（受 SQL 方言限制） | DDL 走 Statement；只读拦截写入 |
| 表 DDL（CREATE/DROP/RENAME/ADD COLUMN/CREATE INDEX） | 有限支持（客户端 API 提供） | 支持复合主键、CHECK、外键与索引后建；ALTER COLUMN/DROP COLUMN/DROP INDEX 不支持；不提供表设计器 UI |
| 视图 / 保存查询 | 只读浏览 | 不能新建/修改/删除 |
| 索引 | 只读展示（可在客户端 `createTable` 建表参数中随表创建） | 无单独改/删入口；不提供索引设计器 |
| 触发器 / 函数 / 过程 / 序列 / 事件 / 类型 / 注释 | 不支持 | 一律返回空、隐藏相关 UI |
| 导入/导出/dump/运行 SQL 文件/传输 | 不提供（沿用通用 JDBC 兼容模式） | 数据工作流适配器为 null，入口隐藏 |
| 表设计器 / 视图设计器 / 函数设计器 | 不提供 | 相关菜单、分组、页签隐藏 |
| 终端 | 提供 | `show tables` / `show databases` / `use` / `help` / `clear` + SQL，语义与通用 JDBC 终端一致但单库 |

## 3. 目标与非目标

### 3.1 目标

- 新建/编辑/测试/打开/关闭 Access 连接，支持 `.accdb`/`.mdb` 文件选择、按需创建（按扩展名选择 `V2010`/`V2003`）、只读打开（客户端强制）。
- 通过 `ShellAccessClient` 提供 `DBClient` 契约：表/视图/字段/主键/索引/外键元数据、SQL 执行、记录 CRUD、有限 DDL。
- 复用通用 JDBC 兼容模式的标签页、树、记录页、查询页、终端页与主页，按 Access 能力**隐藏**不支持的组件（索引/触发器/函数/过程分组、设计器入口、数据工作流入口、视图编辑菜单）。
- 驱动注册到 `drivers.json`、驱动类型清单与安装界面。
- 完整矩阵测试：客户端契约真库集成测试、DDL/元数据/记录/错误恢复/只读/并发/文件创建矩阵、架构与 UI 显隐断言、驱动清单测试。

### 3.2 明确不在本期范围

- 表设计器、视图设计器、函数设计器、索引/触发器设计器。
- 数据导入/导出/dump/运行 SQL 文件/连接间传输（通用 JDBC 兼容模式同样未提供数据适配器）。
- Access 密码/加密管理（UCanAccess 对加密库的校验不严，不能作为安全边界）。
- 链接表（Linked Table）、宏、模块、报表、窗体。
- Access 97 及更早格式（UCanAccess 仅支持 Access 2000+；Access 97 只读且支持有限）。
- 动作查询创建与执行管理（Access 保存查询的增删改）。

## 4. 总体架构

```
UI 层（复用 JDBC 兼容栈）
  ShellAddAccessConnectController / ShellUpdateAccessConnectController / FXML
  ShellJdbcTab / ShellJdbcTabController / ShellJdbcTabPane / ShellJdbcTreeView / ShellJdbcRootTreeItem
  ShellJdbcTableTreeItem / ShellJdbcViewTreeItem / ShellJdbcHomeTab / ShellJdbcTerminalPane
  ShellDBRecordTab / ShellDBQueryMainTab（经 ShellRecordTargets / ShellQueryTargets / ShellTerminalTargets 分派）
        │
客户端层（cn.oyzh.easyshell.access）
  ShellAccessClient extends ShellJdbcClient implements DBClient
    ├─ getDialect() = DBDialect.ACCESS
    ├─ getConnManager() = ShellAccessConnManager
    ├─ supportCatalogs()/supportSchemas() = false
    ├─ selectFunctions/selectProcedures/selectTriggers/selectTypes → 空
    ├─ 只读拦截（DDL/DML/记录写操作）
    ├─ 连接失效重连（供 executeSql / 记录方法统一取连接）
    └─ 有限 DDL（createTable 含索引后建/alertTable/dropTable/renameTable/clearTable）
  ShellAccessConnManager extends ShellJdbcConnManager
  ShellAccessConnConfig extends ShellJdbcConnConfig
  ShellAccessHelper（连接配置构建、URL/路径校验、环境解析）
        │
基础层
  fx-db: DBDialect.ACCESS、DBUtil/DBColumnUtil/DBBaseSqlParser 方言分支
  base-common: SqlDatabase.ACCESS、SqlLexicalProfile.ACCESS、AccessSqlDialect、SqlDialects.parse
  驱动: drivers.json ucanaccess 条目（uber 制品）
```

### 4.1 作用域模型

- `DBDialect.ACCESS(true, false, DBConnectionScope.SINGLE, DBScopeLevel.DATABASE, false)`：单文件单连接，无模式层级；`database` 仅在概念上存在，树根直接挂对象分组（与 SQLite 一致）。
- `ShellAccessClient.currentCatalog()` / `currentSchema()` 返回 null，避免 SQL 生成出现 `` `main`.`t` `` 之类的非法三段名；`ShellJdbcHelper.displayDatabase(null)` 负责界面展示默认库名。
- 所有 `dbName`/`schema` 入参在 Access 客户端内忽略，始终访问连接的单一文件。

### 4.2 连接与创建流程

1. 连接引导选择 Access（新增卡片），打开 `ShellAddAccessConnectController`。
2. 用户选择已有文件或输入新路径；`createIfMissing` 默认开启；`readOnly` 默认关闭；路径必须以 `.accdb`/`.mdb`（不区分大小写）结尾；否则提示。
3. 构建 `ShellConnect`：`type=ShellPrototype.ACCESS`、`host=规范化绝对路径`、`environment` 默认 `createIfMissing=true`、`osType=ACCESS`、`connectTimeOut`、驱动来源经 `ShellDriverProviderPane` 写入 extras（`jdbc.driver.id/version/source`）。
4. `ShellAccessHelper.connConfig(connect)` 生成 `ShellAccessConnConfig`：
   - `filePath = host`；`url = jdbc:ucanaccess://<path with '/' >`
   - `createIfMissing = env(createIfMissing, true)`；`readOnly = connect.isReadonly()`
   - 环境 `key=value` 行解析为附加 URL 参数（如 `password=xxx`、`jackcessOpener=...`、`newDatabaseVersion=V2010`）。
5. `ShellAccessConnManager.initConnection`：若文件不存在且允许创建 → 校验父目录并打开带 `;newDatabaseVersion=...` 的 URL 完成创建；存在则校验为普通文件后打开；不存在且不允许创建 → 抛可读异常。
6. `ShellAccessClient.start` → 父类流程（连接有效性、标识符引号预热、状态转为 CONNECTED、注册 `ShellClientChecker`）。
7. 标签页分派 `ShellTabPane.connectionOpened` → `ShellJdbcTab.of(connect)`（标题后缀 `(ACCESS)`），树根不显示库/模式层级，直接挂表/视图/查询/终端分组。

### 4.3 只读策略

- 驱动不支持只读 URL 属性，因此只读在客户端层强制：
  - `executeSql` / `executeSingleSql` / `explainSql`：SQL 拆分后逐条判断，若为只读连接且语句非查询（`SqlAnalyzer` 的查询识别按 `SqlDatabase.ACCESS`，另含 `SELECT/SHOW/EXPLAIN` 等）→ 不执行，返回失败结果（消息含 `read-only`）。
  - `createTable/alertTable/dropTable/renameTable/clearTable/truncateTable/insertRecord/updateRecord/deleteRecord/insertBatch` 直接抛 `ShellException("Access connection is read-only")`。
  - 只读标志来自 `ShellAccessConnConfig` / `ShellConnect.isReadonly()`，界面只读展示由 JDBC 主页现有 `readOnly` 字段展示。

### 4.4 连接失效与重连

- UCanAccess 在部分不可恢复错误后会关闭内部 HSQLDB 会话（后续报 `connection exception: closed`），但包装连接仍可能报告 `isClosed()=false`、`isValid()=true`。因此 `ShellAccessConnManager.isValid(Connection)` 依次检查 `isClosed()`、`isValid(timeout)`，并执行一次轻量元数据探针 `getMetaData().getTables(null, null, "__easyshell_access_probe__", ["TABLE"])`，捕获任意异常返回 `false`。
- 连接重建由父类 `DBConnManager.connection()` 在 `isValid` 返回 false 时自动触发一次；不建议在每条 SQL 失败后盲目重连（会掩盖真实错误），SQL 本身失败返回常规错误结果，下一次访问入口检测到连接失效后自动恢复。

### 4.5 有限 DDL（客户端 API）

基于 UCanAccess 实测支持集合实现（全部入口先 `checkWritable()`）：
- `createTable(DBTableCreateParam)`：由表设计参数生成 `CREATE TABLE`（列、类型、非空、默认值、单列/复合主键；Access 不支持表/列注释，忽略）。支持 `CHECK`、`UNIQUE`、外键（`CONSTRAINT ... FOREIGN KEY (...) REFERENCES ... [(...)]` + `ON DELETE/UPDATE CASCADE|SET NULL|SET DEFAULT`）与索引后建（`CREATE [UNIQUE] INDEX ... ON ...`，主键/唯一索引后建）。外键有效性使用专用 `isValidForeignKey`（校验名称、列、引用表、引用列），不复用要求 `referencedDatabase` 非空的 `DBForeignKeyBase.isInvalid()`，避免单文件外键被静默丢弃。
- `alertTable(DBTableAlertParam)`：
  - 新增列：`ALTER TABLE ... ADD COLUMN ...`，拒绝主键/自增列（`"Access does not support: ALTER PRIMARY KEY ..."`）；表非空且新列 `NOT NULL` 无默认值时报 `"Access requires a DEFAULT value when adding NOT NULL column <name> to a non-empty table"`（空表允许无默认）。
  - 重命名：`ALTER TABLE \`old\` RENAME TO \`new\``。
  - 列删除（非本次新建）/列修改/索引/CHECK/外键/触发器变更返回明确不支持异常（`ShellException("Access does not support: <op>")`），不静默成功。
- `renameTable`：`ALTER TABLE \`old\` RENAME TO \`new\``。
- `dropTable` / `dropTableIfExists` / `truncateTable` / `clearTable`：`DROP TABLE`、`DELETE FROM`（Access 无 `TRUNCATE`）。
- `showCreateIndex`：从元数据 `selectIndexDefinition` 生成定义文本。
- `dropIndex` / `dropIndexIfExists` / `cloneTable`：明确抛不支持异常。
- 视图/触发器/类型/序列/函数/过程/事件的全部创建、修改、删除、克隆、执行 SQL 入口：明确抛不支持异常；相关查询列表恒返回空。
- `ddlType` 映射：`COUNTER/AUTOINCREMENT → COUNTER`；`LONG/INTEGER/BIGINT/INT → LONG`；`SMALLINT/BYTE → SMALLINT`；`DOUBLE/FLOAT/REAL/SINGLE → DOUBLE`；`DECIMAL/NUMERIC(p,s)`（精度上限 28）；`TEXT/VARCHAR(n)`（1..255，否则 `MEMO`）；`MEMO/CLOB/LONGVARCHAR → MEMO`；`DATETIME/TIMESTAMP → DATETIME`；`DATE`/`TIME`；`BOOLEAN/YESNO/BIT → YESNO`；`BINARY(n)`/`VARBINARY`/`BLOB/OLE`；未知类型回退 `TEXT(255)`。
> 以上 DDL 仅作为客户端契约能力与矩阵测试对象，UI 不提供表/索引设计器入口（沿用 JDBC 兼容模式隐藏策略）。

### 4.6 元数据与显示

- `selectTables` / `selectTable` / `selectViews` / `selectView` / `selectColumns` / `selectPrimaryKeys` / `selectIndexes` / `selectForeignKeys` 复用父类标准 JDBC 元数据实现（已实测兼容 UCanAccess）。
- `selectFunctions` / `selectProcedures` / `selectTriggers` / `selectTypes` / `selectSequences` 一律返回空列表（拒绝暴露 HSQLDB 内建例程与类型）。
- `isSupportFeature(DBFeature)` 恒 false（CHECK/EVENT 均无设计器）。
- `selectProduct()` 返回驱动产品名（含 UCanAccess），`selectVersion()` 返回 Access 版本串（如 `V2010 [VERSION_14]`）。
- `identifierQuote()` 使用反引号 `` ` ``（元数据返回，覆盖以防驱动差异）。

## 5. UI 组件显隐清单

| 组件/入口 | Access 处理 | 原因 |
| --- | --- | --- |
| 连接引导卡片 "Access" | 显示 | 新增连接入口 |
| 连接表单：文件路径、只读、不存在时创建、超时、环境、备注、驱动 | 显示 | 文件型连接 |
| 连接表单：主机/端口/用户/密码/数据库/SSL/代理 | 隐藏（表单不提供） | 单文件本地连接 |
| 树分组：表、视图、查询、终端 | 显示 | 支持浏览与 SQL |
| 树分组：索引、触发器、函数、过程（以及类型/事件） | 隐藏 | 无对应对象或只读不支持设计 |
| 表右键：打开数据、表信息、复制 | 显示 | 支持 |
| 表右键：设计、清空、截断、删除、重命名、克隆、导出、dump、导入、传输 | 隐藏 | 无表设计器/数据工作流 |
| 视图右键：打开数据、视图信息、复制 | 显示 | 视图只读浏览 |
| 视图右键：设计、删除、重命名、克隆、导出等 | 隐藏 | 视图不可写 |
| 记录页：分页、过滤、新增、修改、删除、提交/丢弃 | 显示（只读连接时由只读状态禁止编辑） | 表记录 CRUD 完整支持；视图只读 |
| 查询页：编辑、执行、格式化、解释、结果、保存查询 | 显示（解释结果依驱动实际情况） | SQL 能力 |
| 终端页 | 显示 | 支持 show/use/help/clear + SQL |
| 主页：信息、打开查询、打开终端、运行 SQL 文件 | 显示；数据工作流入口不出现（适配器为 null） | 与 JDBC 兼容模式一致 |
| 表设计器 / 视图设计器 / 函数设计器页签 | 不存在/隐藏 | 不完整支持 |
| 数据导入/导出/dump/运行 SQL 文件/传输菜单 | 隐藏（`ShellDataAdapters.of(client)==null`） | 未提供数据适配器 |

> 实现方式：Access 复用 `ShellJdbcTab`/`ShellJdbcTreeView` 栈；在 `ShellJdbcRootTreeItem.createGroupNodes()` 中对 `ShellAccessClient` 仅创建表/视图/查询/终端分组；`ShellJdbcTableTreeItem`/`ShellJdbcViewTreeItem` 现有菜单本就是最小集合（无设计/删除等），无需额外增加；`ShellDataAdapters` 不为 ACCESS 注册适配器（数据工作流菜单不出现），对应 `prototypeOf(ACCESS)=ShellPrototype.ACCESS` 用于连接过滤。

## 6. 驱动注册

`src/main/resources/driver/drivers.json` 新增：

```json
{
  "id": "ucanaccess",
  "name": "Microsoft Access (UCanAccess)",
  "type": "ACCESS",
  "protocols": ["jdbc"],
  "aliases": ["access", "ucanaccess", "mdb", "accdb", "msaccess"],
  "maven": "io.github.spannm:ucanaccess:5.1.3@uber",
  "latestVersion": "5.1.3",
  "minVersion": "5.1.0",
  "jarFile": "ucanaccess-5.1.3-uber.jar",
  "driverClass": "net.ucanaccess.jdbc.UcanaccessDriver",
  "urlPatterns": ["jdbc:ucanaccess://{path}"],
  "defaultPort": null,
  "license": "Apache-2.0",
  "autoDownload": true,
  "dependencyMode": "declared",
  "artifacts": []
}
```

- 使用 `@uber` classifier 的单 jar（内嵌 Jackcess/HSQLDB），`dependencyMode=declared` 且 `artifacts=[]`，下载安装只需一个文件，避免依赖解析失败。
- 不加 `compat` 标签：Access 为专属驱动，不出现在通用 JDBC 模板列表。
- `ShellJdbcDriverContext.SUPPORTED_TYPES` 增加 `"ACCESS"`；`ShellDriverInstallGroup.TYPE_LABELS` 增加 `ACCESS → Microsoft Access`。
- 测试环境驱动目录：`~/.easyshell_dev/drivers/ucanaccess-remote-5.1.3/`（`ucanaccess-5.1.3-uber.jar` + `meta.json`），测试 `ShellDBProviderConfig.select(connect, "ucanaccess", "5.1.3", "remote")`。

## 7. 数据结构与模块

| 模块 | 职责 |
| --- | --- |
| `cn.oyzh.fx.db`（fx-db） | `DBDialect.ACCESS`；`DBBaseSqlParser`→`SqlDatabase.ACCESS`；`DBUtil.wrap` 反引号、`isSqlDialect`、`unwrapData`；`DBColumnUtil` 日期/时间/布尔类型分支；`DBDataUtil.escapeQuotes` |
| `cn.oyzh.common.db`（base-common） | `SqlDatabase.ACCESS`、`SqlLexicalProfile.ACCESS`（方括号/反引号标识符）、`AccessSqlDialect`、`SqlDialects.parse("ACCESS"/"UCANACCESS"/"MSACCESS")` |
| `cn.oyzh.easyshell.access` | `ShellAccessClient`、`ShellAccessConnManager`、`ShellAccessConnConfig`、`ShellAccessHelper` |
| `cn.oyzh.easyshell.fx.access` | `AccessDatabaseFileField`（文件选择，过滤 `*.accdb;*.mdb`） |
| `cn.oyzh.easyshell.controller.connect.access` | `ShellAddAccessConnectController`、`ShellUpdateAccessConnectController` |
| `resources/fxml/connect/access` | `shellAddAccessConnect.fxml`、`shellUpdateAccessConnect.fxml` |
| `resources/fxml/connect/shellAddConnectGuid.fxml` | Access 连接卡片 |
| `cn.oyzh.easyshell.util` | `ShellViewFactory`（`addAccessConnect`/`updateAccessConnect`）、`ShellClientUtil`、`ShellI18nHelper`（5 个 `shellAccessXxx` 方法）、`ShellJdbcColumnUtil`（`initAccess`/按方言 `register`） |
| `cn.oyzh.easyshell.jdbc` | `ShellJdbcClient`：新增 `shouldReturnGeneratedKeys(DBRecordInsertParam<?>)` 钩子；`connManager`、`newConnManager/connConfig/scopeCatalog/scopeSchema/tableQualified` 调整为 `protected` 供 Access 子类覆写 |
| `cn.oyzh.easyshell.trees.jdbc.root` | `ShellJdbcRootTreeItem.createGroupNodes()` 对 `ShellAccessClient` 仅创建表/视图/查询/终端 4 组 |
| `cn.oyzh.easyshell.trees.connect` | `ShellConnectTreeItem.isAccessType()`、编辑连接分派、节点附加色 `#A4373A` |

## 8. 接口设计（`ShellAccessClient`）

- `getDialect()` → `DBDialect.ACCESS`
- `getConnManager()` → `ShellAccessConnManager`（首次按 `ShellAccessHelper.connConfig(connect)` 初始化）
- `supportCatalogs()` / `supportSchemas()` → `false`
- `identifierQuote()` → `` ` ``
- `currentCatalog()` / `currentSchema()` → `null`
- `connection(database, schema)` → 始终返回 `this.connection()`（忽略作用域，单文件）；`scopeCatalog/scopeSchema` 返回 `null`，`tableQualified` 仅引用表名，`applyScope` 清空作用域
- `connection()`（继承）→ 经 `ShellAccessConnManager.isValid` 元数据探针发现连接失效后由 `DBConnManager` 重建
- `executeSql(db, schema, sql)`：只读连接先解析多语句并用 `SqlAnalyzer.isQuery(item, SqlDatabase.ACCESS)` 逐句拦截非查询语句（返回失败结果含 `read-only`）；可写时委托父类事务内执行；DDL 用 `Statement`；失败返回 `DBQueryResults` 错误
- `executeSqlList`：只读时逐句校验并抛 `ShellException`；可写委托父类
- `explainSql`：统一生成 `EXPLAIN PLAN FOR <sql>`（已带 `EXPLAIN PLAN` 前缀则原样执行），结果 `content` 回填原语句；只读连接下允许
- `insertRecord`：先 `checkWritable`；覆写 `shouldReturnGeneratedKeys(param)` 为 `pk.shouldReturnData() || pk.data()==null`，由驱动 `getGeneratedKeys` 回填自增主键（`updateRecord`/`deleteRecord`/`insertBatch` 同样只读拦截）
- `selectDatabases/databaseNames/selectSchemas/selectTriggers/selectFunctions/selectFunction/selectProcedures/selectProcedure/selectTypes/selectSequences` → 空列表/空值
- `isSupportFeature` → `false`
- `createTable/alertTable/renameTable/dropTable/clearTable/truncateTable/showCreateIndex`：只读拦截 + Access DDL（见 4.5）；`dropIndex/dropIndexIfExists/cloneTable` 及视图/触发器/类型/序列/函数/过程/事件相关入口抛 `ShellException("Access does not support: <op>")`
- `ShellAccessConnManager.initConnection`：校验路径/普通文件/父目录，按需建库（`connectionUrl(config, created)` 补 `newDatabaseVersion`）并打开连接；`isValid` 元数据探针（见 4.4）

## 9. 异常处理

- 文件不存在且未允许创建：`ShellException("Access database file not found: <path>")`
- 路径不是普通文件/扩展名非法：`ShellException` 明确提示（`Access database path is not a file: <path>` 等）
- 表参数为空：`ShellException("Access table alert parameter is empty")` / `"Access table rename parameter is empty"` 等
- 加列 `NOT NULL` 无默认且表非空：`ShellException("Access requires a DEFAULT value when adding NOT NULL column <name> to a non-empty table")`
- 只读写入：错误结果/异常包含 `Access connection is read-only`
- 驱动不支持的操作：`ShellException("Access does not support: <operation>")`
- 连接/驱动异常：保留 UCanAccess 原始消息（含 `UCAExc` 错误码），不吞异常
- 非查询语句执行失败：结果逐条记录失败状态；`DBQueryResults.isSuccess()` 之外逐 `DBQueryResult.isSuccess()` 检查

## 10. 测试矩阵计划

真库集成测试（JUnit 临时目录，UCanAccess 真实驱动，不依赖外部服务）：

1. **连接与文件矩阵**：新建 `.accdb`（V2010）/`.mdb`（V2003）、打开已有、缺失不创建报错、父目录自动创建、只读标志、路径扩展名校验、重复 start/close、连接失效后的自动恢复。
2. **元数据矩阵**：selectProduct/selectVersion、selectTables(full)、selectTable、selectColumns（类型/长度/小数位/非空/自增/位置）、selectPrimaryKeys（单列/复合）、selectIndexes（主键 + 普通 + 唯一）、selectForeignKeys（导入/导出、更新/删除规则）、showCreateTable、注释恒空、selectFunctions/Procedures/Triggers/Types 为空、数据库/模式列表为空。
3. **DDL 矩阵**：CREATE TABLE（含 PK/UNIQUE/CHECK/DEFAULT/NOT NULL/FK）、ALTER ADD COLUMN、ALTER RENAME、CREATE INDEX/UNIQUE INDEX、DROP TABLE、clearTable（DELETE）、只读与不支持操作（ALTER COLUMN/DROP COLUMN/DROP INDEX → 明确错误）。
4. **记录矩阵**：insertRecord（含生成主键回填）、selectRecord（主键/条件过滤）、selectRecords（分页/过滤/空表）、selectRecordCount、updateRecord、deleteRecord、批量、LONGTEXT(>8K 含 emoji)/BINARY(>8K)/DECIMAL/DATE/BOOLEAN 往返。
5. **SQL 执行矩阵**：多语句 SELECT/INSERT/UPDATE/DELETE/DDL、失败语句错误信息、参数化、事务提交/回滚（DML 回滚生效、DDL 隐式提交）、只读拦截、executeSingleSql、insertBatch。
6. **错误与恢复矩阵**：违反 CHECK/UNIQUE/FK 约束后的错误消息、后续合法操作自动恢复（或连接重建后成功）。
7. **界面/架构矩阵**（静态 + 轻量 JavaFX）：类型分派（`ShellClientUtil.newClient`、`ShellTabPane`、查询/记录/终端目标）、连接表单字段与 FXML 加载、树分组（Access 仅表/视图/查询/终端）、菜单项（表/视图无设计/删除/克隆等）、视图只读标志、数据适配器为 null、驱动清单（id/type/urlPatterns/driverClass/classifier/依赖声明、`SUPPORTED_TYPES`、`TYPE_LABELS`）、i18n 键 8 语言存在、base 方言解析、`DBUtil.wrap` 反引号、`DBColumnUtil` 类型判断、列能力初始化注册。
8. **反向验证**：临时破坏只读拦截、树分组隐藏、生成键钩子、`SUPPORTED_TYPES`、连接有效性探针 5 处关键断言，必须精确失败，恢复后全绿。

### 10.1 已实现测试与结果（2026-12-18）

- `src/test/java/cn/oyzh/easyshell/access/AccessClientIntegrationTest.java`（21 用例）：真库连接/创建、元数据与类型、建表/改表/删表/清表、记录 CRUD 与生成键/大字段往返、SQL 多语句/事务/解释、只读、连接失效恢复、不支持操作、外键、批量与作用域忽略、约束错误后可用、URL/配置、幂等 start/close。
- `src/test/java/cn/oyzh/easyshell/access/ShellAccessArchitectureTest.java`（11 用例）：类型分派与适配器、连接管理器/配置、方言与工具、驱动清单与注册表、8 语言 i18n、控制器/FXML/引导卡片/源码分派、图标与附加色、FXML 真实加载、树分组与隐藏菜单/视图只读/查询与终端目标、记录对象分派、列能力初始化注册。
- 合并运行结果：`Tests run: 32, Failures: 0`（直接 `JUnitCore` 入口输出 `OK (32 tests)`），日志 `target/access-all.log`。
- 反向验证 5 项全部精确失败并已恢复全绿，逐项明细与实测发现见 `docs/access/implementation-and-test-report.md`。

## 11. 实施顺序

1. 文档：本文件 + `pre-development-review.md`。
2. base-common：`SqlDatabase.ACCESS` / `SqlLexicalProfile.ACCESS` / `AccessSqlDialect` / `SqlDialects`；`mvn -o -pl base-common -am -DskipTests install`。
3. fx-db：`DBDialect.ACCESS` 与全部 switch/分支；`mvn -o -pl fx-db -am -DskipTests install`（必要时 `fx-base` 根 `mvn -o -pl fx-db -am ...`）。
4. 驱动清单：`drivers.json`、`SUPPORTED_TYPES`、`TYPE_LABELS`、本地驱动夹具安装。
5. EasyShell 接入点：`ShellPrototype.ACCESS`、`ShellConnect.isAccessType`、`ShellClientUtil`、`ShellTabPane`、`ShellConnectStore`、`ShellConnectTreeItem`/`Value`、`ShellConnectTextField`、`ShellOsTypeComboBox`、`ShellAddConnectGuidController`+FXML、`ShellViewFactory`、`EasyShellApp` 列能力注册、`ShellQueryTargets`/`ShellRecordTargets`/`ShellTerminalTargets`/`ShellDataAdapters`、i18n 8 语言。
6. `cn.oyzh.easyshell.access` 客户端 4 类 + `fx/access` 文件控件 + 连接控制器/FXML。
7. 树根分组隐藏（`ShellJdbcRootTreeItem` 对 `ShellAccessClient` 仅创建支持分组）。
8. 测试：单元/清单测试、真库客户端契约矩阵、架构与 UI 显隐测试；反向验证；`git diff --check`。
9. 报告：`docs/access/implementation-and-test-report.md`（已完成）、记忆文件更新。
