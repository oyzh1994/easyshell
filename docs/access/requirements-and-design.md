# Microsoft Access 数据库管理功能需求与设计

## 1. 文档目的

本文档记录 Microsoft Access（`.accdb` / `.mdb`）经 UCanAccess JDBC 驱动接入 EasyShell 的能力调研结论、功能范围、架构设计、UI 显隐规则、异常策略、测试矩阵与验收标准。

Access 是**文件型桌面数据库**，与 SQLite 同属单文件单连接模型，但其 SQL 方言、对象模型和驱动能力与 SQLite/MySQL 差异很大。设计以 `docs/sqlite/requirements-and-design.md` 与通用 JDBC 兼容模式（`../../agents/jdbc-driver-extension-backlog.md`、`cn.oyzh.easyshell.jdbc`）为参照，**只展示完整支持的能力，不完整支持的设计器/管理入口一律隐藏**。

> 阅读提示：§2/§4.5 记录的是 UCanAccess JDBC 公开 API 的初步实测结论，§5 表格部分行为说明也源自该阶段；Access 自 §12 起改为独立原生协议，§13 起表/视图/索引设计器与数据工作流已对齐 H2/SQLite，冲突之处以 §13 为准（例如「视图只读」「无设计器」等早期结论已不成立）。遗留改进项与收尾清单见 `docs/access/cleanup-checklist.md`。

## 2. 能力调研（UCanAccess 5.4.0 实测）

调研驱动：`io.github.spannm:ucanaccess:5.4.0`（`ucanaccess-5.4.0-uber.jar`，内置 shaded Jackcess 5.2.0 与 HSQLDB 2.7.4，纯 Java）。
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
| 锁/错误后状态 | 某些不可恢复错误（如外键关系悬空、同表多个 AutoNumber 等驱动内部异常）发生后 UCanAccess 会关闭底层连接；此时包装连接仍可能报告 `isClosed()=false`、`isValid()=true`，但后续元数据/查询报 `UCAExc:::5.4.0 connection exception: closed`。因此 `ShellAccessConnManager.isValid` 除 `isClosed/isValid` 外还执行一次轻量元数据探针（`getMetaData().getTables(null, null, "__easyshell_access_probe__", ["TABLE"])`）捕获异常返回 false，由 `DBConnManager` 重建连接 |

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
| `CREATE TABLE ... (col TYPE ... , [CONSTRAINT name] PRIMARY KEY/UNIQUE/FOREIGN KEY/CHECK ...)` | 支持（CHECK 除外） | `COUNTER PRIMARY KEY`、复合主键（表级 `PRIMARY KEY (a, b)`）、`DEFAULT`、`NOT NULL`、单列 `UNIQUE`、`FOREIGN KEY (col) REFERENCES t(col)` 生效并在写入时强制校验；**CHECK 约束仅存在于当前 JVM 的内存 HSQLDB 镜像，不会写回 `.accdb`/`.mdb` 文件，关闭重开后丢失，因此 Access 不支持 CHECK（设计页隐藏检查页签，`createTable/alertTable` 明确拒绝）** |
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
| 约束错误信息 | `UcanaccessSQLException: UCAExc:::5.4.0 integrity constraint violation: ...`，被包装为 `ShellException` 保留原消息 |

### 2.6 视图 / 保存查询（UCanAccess JDBC 能力，实现现状见 §13.2）

- Access 的“查询”对象中 `SELECT` / `UNION` / `CROSSTAB` 类型会被 UCanAccess 加载为 HSQLDB 视图，可通过 `SELECT * FROM [查询名]` 读取；动作查询（追加/更新/删除/生成表）加载为过程，不可作为视图查询。
- UCanAccess 与 Jackcess 均**不提供创建/修改/删除保存查询的公开 API**（`CREATE VIEW` 报不支持，Jackcess 只有 `getQueries()` 读取）。
- 仅就 UCanAccess JDBC API 而言视图只能浏览：列表（`DatabaseMetaData.getTables` 的 `VIEW` 类型）、字段、定义（`VIEW_DEFINITION`，失败则留空）与只读数据页。EasyShell 现状已改为经 Jackcess 直接读写 Jet 系统表 `MSysObjects/MSysQueries` 实现视图创建/设计/删除/重命名/克隆（见 §13.2），简单单表查询视图可更新、复杂查询只读。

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
| 表 DDL（CREATE/DROP/RENAME/ADD COLUMN/CREATE INDEX） | 完整（设计器对齐，见 §13.3） | 支持复合主键、外键与索引后建；不支持 CHECK（不落库，设计页页签隐藏）；改/删列、主键/外键/唯一约束与索引变更经整表重建实现，重建前校验外键目标唯一性 |
| 视图 / 保存查询 | 设计/CRUD 可用，见 §13.2 | 经 Jackcess 写 `MSysObjects/MSysQueries`；简单单表查询可更新，复杂查询只读 |
| 索引 | 完整（独立索引设计器，见 §13.3） | 支持建/改/删与克隆；唯一索引以表级 UNIQUE 约束建表以支持外键引用 |
| 触发器 / 函数 / 过程 / 序列 / 事件 / 类型 / 注释 | 不支持（表说明除外） | 一律返回空、隐藏相关 UI；表说明（Jet 表属性 `Description`）已支持，见 §13.4 |
| 导入/导出/dump/运行 SQL 文件/传输 | 提供 | `AccessDataAdapter` + 专用处理器（见 §13.6）；查询结果导出经 `ShellQueryTargets` 的 `.export(...)` 绑定 |
| 表设计器 / 视图设计器 / 函数设计器 | 表/视图设计器与索引设计器提供，函数设计器隐藏 | 见 §13.4；Access 无函数/过程对象 |
| 终端 | 提供 | 原生 `ShellAccessTerminalPane`：`show tables` / `show databases` / `use` / `help` / `clear` + SQL，单文件库 |

## 3. 目标与非目标

### 3.1 目标

- 新建/编辑/测试/打开/关闭 Access 连接，支持 `.accdb`/`.mdb` 文件选择、按需创建（按扩展名选择 `V2010`/`V2003`）、只读打开（客户端强制）。
- 通过 `ShellAccessClient` 提供 `DBClient` 契约：表/视图/字段/主键/索引/外键元数据、SQL 执行、记录 CRUD、有限 DDL。
- 建立与 H2/SQLite 平级的独立原生协议 UI 栈（`tabs/access`、`trees/access`、`terminal/access`、`query/access`、`access/object`、`access/query`、`util/access`），不继承/不复用 `ShellJdbc*` 类；按 Access 能力**隐藏**不支持的组件（触发器/函数/过程分组、视图编辑菜单等；数据工作流已于 §13.6 接入）。
- 驱动注册到 `drivers.json`、驱动类型清单与安装界面。
- 完整矩阵测试：客户端契约真库集成测试、DDL/元数据/记录/错误恢复/只读/并发/文件创建矩阵、架构与 UI 显隐断言、驱动清单测试。

### 3.2 明确不在本期范围

- ~~表设计器、视图设计器、函数设计器、索引/触发器设计器~~（表/视图/索引设计器已于 §13.3/§13.4 实现；函数与触发器设计器不提供，Access 无对应对象）。
- ~~数据导入/导出/dump/运行 SQL 文件/连接间传输~~（已于 §13.6 实现数据工作流适配器与处理器，不在非目标范围）。
- ~~动作查询创建与执行管理（Access 保存查询的增删改）~~（保存查询中的 SELECT/UNION/CROSSTAB 视图已由 §13.2 支持增删改；动作查询（追加/更新/删除/生成表）仍不支持）。
- Access 密码/加密管理（UCanAccess 对加密库的校验不严，不能作为安全边界；受密码保护的 `.mdb/.accdb` 暂不支持自动解密，与施工报告 §5 第 7 条一致）。
- 链接表（Linked Table）、宏、模块、报表、窗体。
- Access 97 及更早格式（UCanAccess 仅支持 Access 2000+；Access 97 只读且支持有限）。
- 并发写隔离（Jackcess 直写、多连接互不感知隔离，与施工报告 §5 第 7 条一致）。

## 4. 总体架构

```
UI 层（原生 Access 栈，与 H2/SQLite 平级，不依赖 ShellJdbc*）
  连接表单: ShellAddAccessConnectController / ShellUpdateAccessConnectController / FXML
  标签页:   tabs/access: ShellAccessTab / ShellAccessTabController / ShellAccessTabPane / ShellAccessHomeTab(+Controller)
  树:       trees/access: ShellAccessTreeView / ShellAccessTreeItem / ShellAccessRootTreeItem
            ShellAccessTableTreeItem / ShellAccessViewTreeItem / ShellAccessTerminalTreeItem
  终端:     terminal/access: ShellAccessTerminalPane / ShellAccessTerminalManager
  查询:     query/access: ShellAccessQueryEditor / Prompt* / Token* / ShellAccessQueryUtil
  LLM:      access/ShellAccessLLMTools + resources/llm/access_tool.txt
  公共页:   ShellDBRecordTab / ShellDBQueryMainTab（经 ShellRecordTargets / ShellQueryTargets / ShellTerminalTargets 分派到 Access 原生实现）
        │
客户端层（cn.oyzh.easyshell.access，独立原生协议）
  ShellAccessClient implements ShellBaseClient, DBClient（不继承 ShellJdbcClient）
    ├─ getDialect() = DBDialect.ACCESS
    ├─ getConnManager() = ShellAccessConnManager
    ├─ supportCatalogs()/supportSchemas() = false
    ├─ 自实现元数据/表/视图/列/索引/外键/记录 CRUD/SQL 执行/事务/只读校验
    ├─ selectFunctions/selectProcedures/selectTriggers/selectTypes/selectSequences → 空
    ├─ 连接失效重连（经 DBConnManager#connection 统一取连接）
    └─ 有限 DDL（createTable 含索引后建/alertTable/dropTable/renameTable/clearTable）
  ShellAccessConnManager extends DBConnManager（不继承 ShellJdbcConnManager）
  ShellAccessConnConfig extends DBConnConfig（自持 url/filePath/createIfMissing/readOnly）
  ShellAccessHelper（连接配置构建、URL/路径校验、环境解析）
  access/object: AccessRecord / AccessRecordProperty / AccessRecordPrimaryKey / AccessRecordFilter
  query/access:  ShellAccessQueryResult / ShellAccessExecuteResult
  util/access:   ShellAccessColumnUtil / ShellAccessConditionUtil / ShellAccessDataUtil /
                 ShellAccessNodeUtil / ShellAccessRecordUtil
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
   - `filePath = host`；`url = jdbc:ucanaccess://<path with '/' >`；`createIfMissing/readOnly` 由 `ShellAccessConnConfig` 自持（不继承 `ShellJdbcConnConfig`）
   - 环境 `key=value` 行解析为附加 URL 参数（如 `password=xxx`、`jackcessOpener=...`、`newDatabaseVersion=V2010`）。
5. `ShellAccessConnManager.initConnection`：若文件不存在且允许创建 → 校验父目录并打开带 `;newDatabaseVersion=...` 的 URL 完成创建；存在则校验为普通文件后打开；不存在且不允许创建 → 抛可读异常。
6. `ShellAccessClient.start` → 客户端自有流程（连接有效性、标识符引号预热、状态转为 CONNECTED、注册 `ShellClientChecker`）；`ShellAccessClient` 直接实现 `ShellBaseClient, DBClient`，不继承 `ShellJdbcClient`。
7. 标签页分派 `ShellTabPane.connectionOpened` → `ShellAccessTab.of(connect)`（标题后缀 `(ACCESS)`），使用 `ShellAccessTreeView`/`ShellAccessRootTreeItem`/`ShellAccessTabPane`/`ShellAccessHomeTab`，树根不显示库/模式层级，直接挂表/视图/查询/终端分组。

### 4.3 只读策略

- 驱动不支持只读 URL 属性，因此只读在客户端层强制：
  - `executeSql` / `executeSingleSql` / `explainSql`：SQL 拆分后逐条判断，若为只读连接且语句非查询（`SqlAnalyzer` 的查询识别按 `SqlDatabase.ACCESS`，另含 `SELECT/SHOW/EXPLAIN` 等）→ 不执行，返回失败结果（消息含 `read-only`）。
  - `createTable/alertTable/dropTable/renameTable/clearTable/truncateTable/insertRecord/updateRecord/deleteRecord/insertBatch` 直接抛 `ShellException("Access connection is read-only")`。
  - 只读标志来自 `ShellAccessConnConfig` / `ShellConnect.isReadonly()`，界面只读展示由 Access 主页 `ShellAccessHomeTabController` 的 `readOnly` 字段展示。

### 4.4 连接失效与重连

- UCanAccess 在部分不可恢复错误后会关闭内部 HSQLDB 会话（后续报 `connection exception: closed`），但包装连接仍可能报告 `isClosed()=false`、`isValid()=true`。因此 `ShellAccessConnManager.isValid(Connection)` 依次检查 `isClosed()`、`isValid(timeout)`，并执行一次轻量元数据探针 `getMetaData().getTables(null, null, "__easyshell_access_probe__", ["TABLE"])`，捕获任意异常返回 `false`。
- 连接重建由基类 `DBConnManager.connection()` 在 `isValid` 返回 false 时自动触发一次；不建议在每条 SQL 失败后盲目重连（会掩盖真实错误），SQL 本身失败返回常规错误结果，下一次访问入口检测到连接失效后自动恢复。

### 4.5 有限 DDL（客户端 API）

基于 UCanAccess 实测支持集合实现（全部入口先 `checkWritable()`）：
- `createTable(DBTableCreateParam)`：由表设计参数生成 `CREATE TABLE`（列、类型、非空、默认值、单列/复合主键；Access 不支持表/列注释，忽略）。支持 `UNIQUE`、外键（`CONSTRAINT ... FOREIGN KEY (...) REFERENCES ... [(...)]` + `ON DELETE/UPDATE CASCADE|SET NULL|SET DEFAULT`）与索引后建（`CREATE [UNIQUE] INDEX ... ON ...`，主键/唯一索引后建）；**不支持 `CHECK`**（UCanAccess 仅保存在内存 HSQLDB 镜像，不会写回 Access 文件，关闭重开后丢失，存在非删除检查约束时抛 `Access does not support: CHECK`）。外键有效性使用专用 `isValidForeignKey`（校验名称、列、引用表、引用列），不复用要求 `referencedDatabase` 非空的 `DBForeignKeyBase.isInvalid()`，避免单文件外键被静默丢弃。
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
- `selectFunctions` / `selectProcedures` / `selectTriggers` / `selectTypes` / `selectSequences` / `selectChecks` 一律返回空列表（拒绝暴露 HSQLDB 内建例程与类型；CHECK 无法持久化，不提供）。
- `isSupportFeature(DBFeature)` 恒 false（CHECK/EVENT 均不支持；CHECK 页签随 `supportCheck()` 隐藏）。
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
| 表右键：设计、清空、截断、删除、重命名、克隆、导出、dump、导入、传输 | 显示 | 见 §13.4/§13.6，已对齐 H2/SQLite |
| 视图右键：打开数据、视图信息、复制 | 显示 | 支持浏览与定义查看 |
| 视图右键：设计、删除、重命名、克隆、导出等 | 显示（记录页按可更新性决定是否只读） | 见 §13.4，视图支持设计/CRUD/导出 |
| 记录页：分页、过滤、新增、修改、删除、提交/丢弃 | 显示（只读连接时由只读状态禁止编辑） | 表记录 CRUD 完整支持；简单单表查询视图可编辑，复杂查询视图只读 |
| 查询页：编辑、执行、格式化、解释、结果、保存查询 | 显示（解释结果依驱动实际情况） | SQL 能力 |
| 终端页 | 显示 | 支持 show/use/help/clear + SQL |
| 主页：信息（产品/版本/文件路径/只读）、打开查询、打开终端 | 显示；数据工作流入口显示（适配器已注册） | 与 SQLite 主页一致 |
| 表设计器 / 视图设计器 / 函数设计器页签 | 表/视图设计器显示，函数设计器隐藏 | 见 §13 |
| 数据导入/导出/dump/运行 SQL 文件/传输菜单 | 显示（`ShellDataAdapters.of(client)` 返回 `AccessDataAdapter`） | 见 §13.6 |

> 实现方式：Access 使用独立原生栈 `tabs/access`、`trees/access`、`terminal/access`、`query/access`；`ShellAccessRootTreeItem.createFlatChildNodes()` 创建表/视图/索引/查询/终端 5 个分组；`ShellAccessTableTreeItem`/`ShellAccessViewTreeItem` 使用父类完整菜单（视图记录页按 `ShellAccessViewUtil.updatableTable` 判定是否只读）；`ShellDataAdapters` 为 ACCESS 注册 `AccessDataAdapter`，`ShellDataCapabilitiesRegistry` 注册 `TABLE_OBJECTS` + SQL 导出/导入格式，`prototypeOf(ACCESS)=ShellPrototype.ACCESS` 用于连接过滤。

## 6. 驱动注册

`src/main/resources/driver/drivers.json` 新增：

```json
{
  "id": "ucanaccess",
  "name": "Microsoft Access (UCanAccess)",
  "type": "ACCESS",
  "protocols": ["jdbc"],
  "aliases": ["access", "ucanaccess", "mdb", "accdb", "msaccess"],
  "maven": "io.github.spannm:ucanaccess:5.4.0@uber",
  "latestVersion": "5.4.0",
  "minVersion": "5.1.0",
  "jarFile": "ucanaccess-5.4.0-uber.jar",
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
- 测试环境驱动目录：`~/.easyshell_dev/drivers/ucanaccess-remote-5.4.0/`（`ucanaccess-5.4.0-uber.jar` + `meta.json`），测试 `ShellDBProviderConfig.select(connect, "ucanaccess", "5.4.0", "remote")`。

## 7. 数据结构与模块

| 模块 | 职责 |
| --- | --- |
| `cn.oyzh.fx.db`（fx-db） | `DBDialect.ACCESS`；`DBBaseSqlParser`→`SqlDatabase.ACCESS`；`DBUtil.wrap` 反引号、`isSqlDialect`、`unwrapData`；`DBColumnUtil` 日期/时间/布尔类型分支；`DBDataUtil.escapeQuotes` |
| `cn.oyzh.common.db`（base-common） | `SqlDatabase.ACCESS`、`SqlLexicalProfile.ACCESS`（方括号/反引号标识符）、`AccessSqlDialect`、`SqlDialects.parse("ACCESS"/"UCANACCESS"/"MSACCESS")` |
| `cn.oyzh.easyshell.access` | `ShellAccessClient`、`ShellAccessConnManager`、`ShellAccessConnConfig`、`ShellAccessHelper`、`ShellAccessLLMTools`；`object/`（`AccessRecord`/`AccessRecordProperty`/`AccessRecordPrimaryKey`/`AccessRecordFilter`） |
| `cn.oyzh.easyshell.query.access` | `ShellAccessQueryResult`、`ShellAccessExecuteResult` |
| `cn.oyzh.easyshell.util.access` | `ShellAccessColumnUtil`（`init()` 注册 ACCESS 列类型能力）、`ShellAccessConditionUtil`、`ShellAccessDataUtil`、`ShellAccessNodeUtil`、`ShellAccessRecordUtil` |
| `cn.oyzh.easyshell.tabs.access` / `trees.access` / `terminal.access` / `query.access` | 原生 Access 标签页/主页/树/终端/查询编辑器与补全 |
| `cn.oyzh.easyshell.fx.access` | `AccessDatabaseFileField`（文件选择，过滤 `*.accdb;*.mdb`） |
| `cn.oyzh.easyshell.controller.connect.access` | `ShellAddAccessConnectController`、`ShellUpdateAccessConnectController` |
| `resources/fxml/connect/access` | `shellAddAccessConnect.fxml`、`shellUpdateAccessConnect.fxml` |
| `resources/fxml/connect/shellAddConnectGuid.fxml` | Access 连接卡片 |
| `cn.oyzh.easyshell.util` | `ShellViewFactory`（`addAccessConnect`/`updateAccessConnect`）、`ShellClientUtil`（`isAccessType -> new ShellAccessClient`）、`ShellI18nHelper`（5 个 `shellAccessXxx` 方法） |
| `cn.oyzh.easyshell.trees.connect` | `ShellConnectTreeItem.isAccessType()`、编辑连接分派、节点附加色 `#A4373A` |

## 8. 接口设计（`ShellAccessClient`）

- `getDialect()` → `DBDialect.ACCESS`
- `getConnManager()` → `ShellAccessConnManager`（首次按 `ShellAccessHelper.connConfig(connect)` 初始化）
- `supportCatalogs()` / `supportSchemas()` → `false`
- `identifierQuote()` → `` ` ``
- `currentCatalog()` / `currentSchema()` → `null`
- `connection(database, schema)` → 始终返回 `this.connection()`（忽略作用域，单文件）；`scopeCatalog/scopeSchema` 返回 `null`，`tableQualified` 仅引用表名，`applyScope` 清空作用域
- `connection()`（自实现/基类默认委托）→ 经 `ShellAccessConnManager.isValid` 元数据探针发现连接失效后由 `DBConnManager` 重建
- `executeSql(db, schema, sql)`：只读连接先解析多语句并用 `SqlAnalyzer.isQuery(item, SqlDatabase.ACCESS)` 逐句拦截非查询语句（返回失败结果含 `read-only`）；可写时自行管理事务（`beginTransaction/commit/rollback` 恢复 autoCommit）并逐条执行；DDL 用 `Statement`；失败返回 `DBQueryResults` 错误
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
3. **DDL 矩阵**：CREATE TABLE（含 PK/UNIQUE/DEFAULT/NOT NULL/FK；CHECK 明确拒绝）、ALTER ADD COLUMN、ALTER RENAME、CREATE INDEX/UNIQUE INDEX、DROP TABLE、clearTable（DELETE）、只读与不支持操作（ALTER COLUMN/DROP COLUMN/DROP INDEX → 明确错误）。
4. **记录矩阵**：insertRecord（含生成主键回填）、selectRecord（主键/条件过滤）、selectRecords（分页/过滤/空表）、selectRecordCount、updateRecord、deleteRecord、批量、LONGTEXT(>8K 含 emoji)/BINARY(>8K)/DECIMAL/DATE/BOOLEAN 往返。
5. **SQL 执行矩阵**：多语句 SELECT/INSERT/UPDATE/DELETE/DDL、失败语句错误信息、参数化、事务提交/回滚（DML 回滚生效、DDL 隐式提交）、只读拦截、executeSingleSql、insertBatch。
6. **错误与恢复矩阵**：违反 UNIQUE/FK 约束后的错误消息、后续合法操作自动恢复（或连接重建后成功）；CHECK 变更明确报不支持。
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


## 12. 架构纠正：Access 作为独立原生协议（2026-12-19）

> 背景：初版接入把 Access 做成「通用 JDBC 兼容模式（`DBDialect.JDBC` / `ShellJdbcClient`）的一部分」，与用户「JDBC 是单纯的 JDBC 兼容协议，Access 要做成与 H2/SQLite 平级的原生协议」的要求不符。本节记录纠正后的架构，以此为准，覆盖上文涉及 `ShellJdbc*` 复用/继承的旧描述。

### 12.1 独立客户端与配置

- `ShellAccessClient implements ShellBaseClient, DBClient`：不继承 `ShellJdbcClient`，不再依赖其 `newConnManager()/connConfig()` 钩子；元数据/表/视图/列/索引/外键/记录 CRUD/SQL 执行/事务/只读校验/有限 DDL 均为自身实现。
- `ShellAccessConnConfig extends DBConnConfig`：自持 `url/filePath/createIfMissing/readOnly`。
- `ShellAccessConnManager extends DBConnManager`：文件路径校验、父目录创建、按需建库、`isValid` 元数据探针。
- 独立对象与查询结果：`access/object/AccessRecord|AccessRecordProperty|AccessRecordPrimaryKey|AccessRecordFilter`、`query/access/ShellAccessQueryResult|ShellAccessExecuteResult`。
- 独立工具：`util/access/ShellAccessColumnUtil|ShellAccessConditionUtil|ShellAccessDataUtil|ShellAccessNodeUtil|ShellAccessRecordUtil`；`EasyShellApp` 注册 `DBColumnFieldManager.registerInitializer(DBDialect.ACCESS, ShellAccessColumnUtil::init)`。

### 12.2 独立 UI 栈

- 标签页：`ShellAccessTab` / `ShellAccessTabController` / `ShellAccessTabPane` / `ShellAccessHomeTab`(+`Controller`) + `resources/tabs/access/shellAccessTab.fxml`、`resources/tabs/access/home/shellAccessHomeTab.fxml`（主页展示产品、版本、文件路径、只读，复用已有 i18n 键）。
- 树：`ShellAccessTreeView`、`ShellAccessTreeItem`、`ShellAccessRootTreeItem`（实现 `ShellDBScopeItem, ShellViewTarget<ShellAccessClient>`，FLAT 四分组，菜单仅刷新与复制）、`ShellAccessTableTreeItem`、`ShellAccessViewTreeItem`（只读）、`ShellAccessTerminalTreeItem`。
- 终端：`ShellAccessTerminalPane`（`TERMINAL_NAME="access"`）、`ShellAccessTerminalManager`。
- 查询：`ShellAccessQueryEditor`、`ShellAccessQueryPromptItem`、`ShellAccessQueryPromptListView`、`ShellAccessQueryPromptPopup`、`ShellAccessQueryToken`、`ShellAccessQueryTokenAnalyzer`、`ShellAccessQueryUtil`。
- LLM：`ShellAccessLLMTools`（`access_*` 工具）+ `resources/llm/access_tool.txt`。

### 12.3 通用分派点

- `ShellTabPane.connectionOpened`：`connect.isAccessType() -> ShellAccessTab.of(connect)`。
- `ShellClientUtil.newClient`：`isAccessType() -> new ShellAccessClient(connect)`。
- `ShellQueryTargets.of`：新增 `ShellAccessRootTreeItem` 分支（`DBDialect.ACCESS`、`ShellAccessQueryEditor`、`scope=item.dbName()=连接名`、查询保存 `(dbName, null)`、`ShellAccessQueryUtil` 索引、`AccessRecord` 链）。
- `ShellRecordTargets`：`createRecord(ACCESS) -> AccessRecord`、`createFilter(ACCESS) -> AccessRecordFilter`、`createKey(AccessRecord) -> AccessRecordPrimaryKey`；`JDBC` 仅保留 `JdbcRecord*`。
- `ShellTerminalTargets`：`JDBC -> ShellJdbcTerminalPane`；新增 `ACCESS -> ShellAccessTerminalPane`。
- `ShellDBTerminalCompleteHandler`：新增 `case "access"` 激活/候选（`ShellAccessQueryUtil`）。

### 12.4 JDBC 兼容模式去污染

- `tabs/jdbc`、`trees/jdbc`、`ShellJdbcClient`、`ShellJdbcColumnUtil`、`EasyShellApp` 中的 `ShellAccessClient/AccessSVGGlyph/initAccess` 分支与三元条件全部移除；`ShellJdbcTabPane`/`ShellJdbcHomeTab`/`ShellJdbcRootTreeItem` 恢复为纯净的通用 JDBC 兼容实现。
- 测试同步：`ShellAccessArchitectureTest` 改为断言原生类与「不继承 `ShellJdbc*`」；`AccessClientIntegrationTest` 改用 `AccessRecord/AccessRecordPrimaryKey/ShellAccessExecuteResult`；`Tests run: 32, Failures: 0`。

## 13. 功能对齐：原生级表/视图/索引设计器（2026-12-19）

> 背景：12 节的原生协议接入只保留了浏览与有限 DDL，用户指出「表设计、新增视图等功能统统没有」。本节记录按 H2/SQLite 标准对齐后的实现，覆盖上文 2.6/2.8/5 节中「视图只读、无设计器、索引只读、数据工作流不提供」的旧结论——这些结论对 **UCanAccess JDBC API** 仍成立，但通过 **Jackcess 直接读写 Jet 文件** 已突破。

### 13.1 方言模型与 SQL 生成器

- 新增 `access/object/`：`AccessTable/AccessColumn/AccessIndex/AccessForeignKey/AccessCheck/AccessTrigger/AccessView`，均实现 `ObjectCopier`/`ObjectComparator`，供表设计页 `ShellDBModelUtil.copyList` 反射复制与控件属性绑定。
- 新增 `access/generator/`：`AccessDdlUtil`（反引号标识符、Jet 类型映射 `COUNTER/LONG/TEXT/MEMO/DATETIME/...`、默认值字面量、约束/索引定义、重建判定）、`AccessTableCreateSqlGenerator`、`AccessTableAlertSqlGenerator`、`AccessViewCreateSqlGenerator`、`AccessViewAlertSqlGenerator`；公共 `ShellTableTarget`/`ShellViewTarget` 的 `case ACCESS` 分派到这些生成器。
- `ShellDBTreeItem` 的 `newTable/newColumn/newIndex/newForeignKey/newTrigger/newCheck` 与 `tableOptionsFxml/tableColumnExtraFxml` 增加 `case ACCESS`，加载 `tabs/access/table/shellAccessTableOptions.fxml`（表说明）与 `shellAccessTableColumnExtra.fxml`（仅自增/默认值，CHECK 走表级约束页签）。

### 13.2 视图 CRUD：Jackcess 反射 + 同 JVM 缓存刷新

- `access/jet/ShellAccessJetHelper`：通过 `driverClassLoader(Connection)` 从 `JdbcDriverConnectionProxy` 的 InvocationHandler 取真实 `UcanaccessConnection` 的隔离 ClassLoader，反射调用 shaded Jackcess（`shaded.io.github.spannm.jackcess.DatabaseBuilder`）。
- 创建/修改/重命名/删除视图按 MSysObjects（Type=5 查询行）+ MSysQueries（Attribute 0/3/5/6/7/8/9/10/11/-1）结构直接落盘，`parseSelectRows` 解析 SELECT 的 DISTINCT/TOP/FROM/JOIN/列别名/WHERE/GROUP BY/HAVING/ORDER BY；`Query.toSQLString()` 回读原始定义。
- 写入前 `releaseForJetWrite()` 关闭当前 UCanAccess 连接（否则驱动关闭时用内存镜像覆盖外部写入），写入后 `invalidateRegistry()` 清除 `DBReferenceSingleton.dbRegistry` 中该文件路径的缓存项，新连接才能看到视图元数据变更。
- `selectViews` 除 JDBC `getTables(VIEW)` 外合并 Jet 查询对象名，保证视图在树中可见；`selectView(full)` 优先用 Jet 原始定义填充 `definition/createDefinition`。
- 实测：创建的视图可被 UCanAccess `SELECT * FROM [视图名]` 真实查询；改名/克隆/删除后重启连接均可见。
- 已知限制（复杂视图解析边界）：`parseSelectRows` 面向单表/简单连接查询，UNION/CROSSTAB/参数查询不做结构化解析（仅按原始定义浏览数据）；嵌套子查询与多 JOIN 场景仅取首个 `joinIndex` 作为关联元数据；`ShellAccessViewUtil.updatableTable` 仅对简单单表查询判定可更新，其余视图记录页按只读处理（见施工报告 §5 第 3 条）。

### 13.3 表结构变更：整表重建

- UCanAccess 不支持 `ALTER COLUMN/DROP COLUMN/DROP CONSTRAINT/DROP INDEX`，`ShellAccessClient.alertTable` 通过 `AccessDdlUtil.rebuildRequired` 判定：纯新增普通列走 `ALTER TABLE ADD COLUMN`（非空表加 NOT NULL 无默认值抛明确异常），其余（删列/改列/主键自增/索引/约束/重命名）走临时表重建：`CREATE TABLE tmp` → `INSERT INTO tmp SELECT ... FROM old` → `DROP TABLE old` → `ALTER TABLE tmp RENAME TO target` → 重建索引。
- 仅索引/外键/唯一约束变更（无列参数）时补齐现有列后同样走重建，使变更真正落库；`CHECK` 不参与（UCanAccess 仅内存镜像，不落库，`selectChecks` 恒空、`isSupportFeature(CHECK)=false`，设计页隐藏检查页签，`createTable/alertTable` 明确拒绝非删除 CHECK）。
- UCanAccess 外键/UNIQUE 约束名全局唯一且 `DROP TABLE` 不释放旧名，重建时 `copyForeignKeysForRebuild` 与唯一索引复制共用 `RebuildConstraintNames` 分配临时名避免撞名（`copyChecksForRebuild` 保留但输入恒空）。
- `dropIndex/dropIndexIfExists` 通过重建表删除指定索引；`cloneTable` 建目标表 + `INSERT ... SELECT` 复制数据 + 索引/约束改名复制；`selectChecks` 恒返回空列表（原读写内存 HSQLDB `INFORMATION_SCHEMA.CHECK_CONSTRAINTS` 的实现已整段注释保留）。
- 整表重建依赖视图处理：表被托管查询（视图）引用时 HSQLDB `DROP TABLE` 报 `dependent objects exist`（索引改名「先建后删」的删除旧索引走重建，失败会遗留新索引并导致重试报 `object name already exists`）。`ShellAccessClient.runWithDetachedDependentViews` 在重建前通过 `ShellAccessJetHelper.readViews/dependentViewNames`（按名称引用传递闭包）找出依赖视图，`detachQueries` 关闭连接后经 Jackcess 摘除其 MSysObjects/MSysQueries 原始行并快照，重建完成后 `attachQueries` 原样恢复（不重新解析 SQL，定义不丢）；重建失败也恢复视图并尽力 `DROP` 临时表避免孤儿表。仅同表名重建自动摘除视图，改名重建保持原有行为。`releaseForJetWrite` 缓存驱动隔离类加载器，保证连续 Jackcess 写入（视图摘除/恢复、连续 createView/写说明）可用。另：Jet 写入清缓存重连后 `getIndexInfo` 返回的索引名可能为 `表名_ + Jet索引名`，相关断言需容忍该前缀；`ShellDdlHelper.maxIdentifierLength(ACCESS)=60` 防止超长克隆名。

### 13.4 UI 与页签对齐

- `ShellAccessRootTreeItem` 实现 `ShellIndexTarget`，FLAT 分组由 4 组扩为 5 组（表/视图/索引/查询/终端），补数据导入/导出/转储/运行 SQL/传输菜单（`ShellAccessViewFactory`）；触发器/函数/过程分组仍隐藏。
- `ShellAccessTableTreeItem`/`ShellAccessViewTreeItem` 删除受限菜单覆写，改用父类完整菜单（打开/设计/重命名/清空/截断/删除/转储/导出/克隆/信息），表/视图节点均支持设计页。
- `ShellAccessTabPane` 增加 `openTableDesign/openViewDesign`、`onTableDesign/onViewDesign/onIndexDesign` 事件、`getTableDesignTab/getViewDesignTab`，删除/重命名事件同步关闭或原地刷新设计页。
- `ShellTableTarget.supportTrigger()` 对 ACCESS 返回 false，表设计页 `initColumnVisibility` 移除 triggerTab；`supportTableComment()/showColumnComment()/showForeignKeyDatabase()` 对 ACCESS 关闭。
- 表设计页「选项」页签改为「表说明」（`FXTextArea`，i18n `shell.access.tableDescription`），对应 `AccessTable.description` 与 Jet 表属性 `Description`（MEMO 类型，UCanAccess 不读不写、不影响写行）；`ShellAccessJetHelper.readTableDescriptions` 只读打开文件批量读取，`writeTableDescription` 需先 `releaseForJetWrite` 并在 `finally invalidateRegistry`；`selectTables(full/指定表)/createTable/alertTable/dropIndex/cloneTable` 均读写或保留该说明，清空时移除属性。`ValidationRule/ValidationText` 属 DDL 属性，会让 UCanAccess 写行报 `FIXME`，不开放。

### 13.5 测试矩阵（45 用例全绿）

- `ShellAccessArchitectureTest`（12）：断言根实现 `ShellIndexTarget/ShellTableTarget`、5 分组、表/视图完整菜单、设计 FXML 存在、TabPane 设计页方法、8 语言 i18n 键（含 `shell.access.tableDescription`）。
- `AccessClientIntegrationTest`（33）：在原 21 用例基础上新增视图 CRUD（含缓存刷新与真实可执行）、克隆表（含数据/索引）、dropIndex、CHECK 不支持（`isSupportFeature=false`、`selectChecks` 为空、`createTable/alertTable` 拒绝）、表说明（`tableDescriptionPersistsAcrossJetPropertyAndRebuild`，覆盖读写、加列/重建/删索引/克隆保留、清空后仍可写行）、依赖视图的表重建（`tableRebuildWithDependentViewsPreservesViews`，覆盖索引改名、`alertTable` 重建、`dropIndex` 均保留两级依赖视图定义与数据且重开持久化）等；原「ALTER/DROP 不支持」「视图只读」断言改为新行为。
- 定向运行：`JavaFX` 启动后跑 `cn.oyzh.easyshell.access.AccessClientIntegrationTest cn.oyzh.easyshell.access.ShellAccessArchitectureTest` → `Tests run: 45, Failures: 0`。

### 13.6 数据工作流接入（2026-12-19）

> 背景：用户反馈 Access 查询结果页点击「导出」无反应。根因是 `ShellDataAdapters.of(ACCESS)==null`（数据适配器未注册、能力未注册），且 `ShellQueryTargets` 的 Access 查询目标未绑定 `.export(...)`，`exportOp` 为 null 时 `exportData` 静默无操作。

- 适配器注册：`db/data/adapter/AccessDataAdapter` 实现 `ShellDataAdapter`；`ShellDataAdapters` 的 `of(client)`/`of(DBDialect.ACCESS)` 返回该适配器；`ShellDataCapabilitiesRegistry` 为 `ACCESS` 注册 `TABLE_OBJECTS`（表 + 视图）、SQL 导出/导入格式（`sql,json,xml,csv,html,xls,xlsx,txt` / `json,xml,csv,txt,excel`）、默认格式 `sql`。作用域固定为连接作用域 `ShellAccessClient.scopeName()`（`scopes` 返回单元素列表、`defaultScope` 返回同值），所有元数据查询忽略 scope（Access 无库/模式）。
- 元数据差异：`objects` 表走 `selectTables(tableParam(..., false))`、视图走 `viewParam`；`exportObjects` 合并表与简单视图；`columns` 先走 `selectColumns`，视图字段为空时回退 `viewColumns`（查询结果集元数据）；`createObjectComboBox` 填表名列表。
- 查询结果导出：`ShellQueryTargets` Access 分支补 `.export(...)`，构造 `AccessDataExportTable`（name=`query_result`、selected=true、columns=`result.columnList()`、records 由 `DBQueryResult.getRecords()` 逐列映射），调用 `ShellAccessViewFactory.exportData(client, null, 1, exportTable)`。包装经 `wrapExportTable` 保留选中状态与记录，`convertTables` 先设扩展名再回填页面选定路径。
- 导出：`AccessDataFileWriter`（sql 用 Access 反引号 INSERT 与字面量；csv/txt/json/xml/html/xls/xlsx 复用通用写入器，字节转十六进制、日期按格式输出）+ `AccessDataExportHandler`（查询结果直接写出；表/视图按 `DBRecordSelectParam` 分页读取 `AccessRecord`）；`ShellAccessDataSqlUtil` 提供字面量/类型规范化/插入 SQL。
- 导入：`ShellAccessDataImportHandler` 复用公共 `DBDataCsvTypeFileReader`/`ShellDataJsonTypeFileReader`/`DBDataXmlTypeFileReader`/`DBDataExcelTypeFileReader`/`DBDataTxtTypeFileReader`，按目标表字段类型规范化后生成 Access INSERT 并 `insertBatch`。
- 转储 / 运行 SQL 文件 / 传输：`ShellAccessDataDumpHandler` 按外键依赖排序输出表结构（`AccessTableCreateSqlGenerator`：主键/外键/唯一约束）、记录（分页）、普通索引与视图；`ShellAccessDataRunSqlFileHandler` 用 `DBSqlParser.parseSql(content, DBDialect.ACCESS)` 拆分并按顺序执行，INSERT 批量提交；`ShellAccessDataTransportHandler` 支持两个 Access 文件之间的表结构/数据/索引/视图传输（源目标同文件报错）。
- 回归测试：新增 `AccessDataWorkflowIntegrationTest`（5 用例：适配器与元数据、查询结果 CSV/SQL/JSON 导出、表分页导出与 CSV 导入、表转储→运行 SQL 文件恢复、表/索引/视图传输）与 `ShellDataExportWrapSelectedTest.accessWrapKeepsSelected`；`ShellAccessArchitectureTest` 更新为断言适配器/能力已注册，并反射断言 Access 查询目标 `exportOp` 非空（反向验证：移除 `.export(...)` 后精确失败 `Access 查询目标必须绑定导出操作`）。共 55 项测试全绿（Access 集成 33 + 架构 12 + 数据工作流 5 + 导出包装 5）。

- 运行 SQL 文件兼容性修复（2026-12-20）：历史 dump 含超长约束名（`<base>__easyshell_new_<hex>`，>64 字符触发 UCanAccess `index name is longer than max length of 64`）、反引号内带单引号标识符（如 `` `'ACTIVE'` `` → HSQLDB 报 `unexpected token: [`）与 `CREATE VIEW`/`DROP VIEW`（UCanAccess JDBC 不支持）。
  - `AccessSqlUtil.normalizeStatement` 按语句类型规整反引号标识符：`sanitizeIdentifier` 去除首尾成对单引号并将内部 `'` 替换为 `_`；`CREATE TABLE` 的 `CONSTRAINT` 名与 `CREATE INDEX` 索引名仅当长度 >64 时用 `AccessDdlUtil.normalizeConstraintName`/`normalizeIndexName`（剥离 `__easyshell_new_<hex>` 历史标记并截断加短哈希，≤64 保持原样）。
  - `ShellAccessClient.executeSql` 统一规整拆分出的语句；含视图语句时走 `executeSqlWithViews` 逐条分派（`CREATE VIEW` 支持 `OR REPLACE` 时先删旧视图，`DROP VIEW [IF EXISTS]` 存在性判断），其余语句复用原执行路径；`executeSqlList` 同样规整（覆盖批量 INSERT 中的带引号标识符）。
  - `ShellAccessClient.executeSqlWithViews` 同时修复了「含视图语句」非只读 SQL 无法执行的问题，并修复 `ShellAccessJetHelper.invalidateRegistry` 以 canonical path 清除 `DBReferenceSingleton.dbRegistry` 缓存（UCanAccess 5.4.0 以 `File.getCanonicalPath()` 为键，macOS `/var` 符号链接导致未命中）。
  - `ShellAccessDataDumpHandler` 输出表结构、索引、视图与 INSERT 前均过 `normalizeStatement`，新转储不再产生超长约束名或含单引号标识符。
  - 回归：`AccessDataWorkflowIntegrationTest` 新增 `runLegacyDumpFileWithLongConstraintQuotedColumnAndView`、`dumpNormalizesLegacyNamesAndRestoresViews`；`AccessClientIntegrationTest` 新增 `executeSqlSupportsCreateAndDropView`。反向验证（临时关闭各规整/分流点）均精确失败于对应原始异常，恢复后 Access 定向 4 个测试类 58 项全绿。
  - 偶发连接为空（2026-12-20）：`getConnManager()` 非同步且先发布后 `setConfig`，并发时可见 `config==null` 的管理器，`DBConnManager.connection()` 返回 null 致 `selectColumns` NPE。`connManager` 改 volatile、`getConnManager/releaseForJetWrite` 同步、先配置后发布（受保护工厂 `createConnManager()`），`connection(database,schema)` 空连接抛明确异常；新增 `concurrentGetConnManagerWaitsForConfiguration` 回归（反向验证精确失败），定向 4 类 59 项全绿。
  - 转储可重复运行（2026-12-20）：`ShellAccessDataDumpHandler` 完整库转储先输出 `DROP VIEW IF EXISTS`（全部视图）与按外键逆序 `DROP TABLE IF EXISTS`，单表转储建表前同样输出 `DROP TABLE IF EXISTS`。`ShellAccessClient.executeSql` 将存在的 `DROP TABLE IF EXISTS` 改写为普通 `DROP TABLE`（UCanAccess 的 IF EXISTS 只删 HSQLDB 镜像不留 Jet 表清单，同连接重建同名表报已存在），表不存在时空操作；执行前经 `ShellAccessJetHelper.detachTableRelationships` 删除待删表自身在 `MSysRelationships` 的关系行（避免 UCanAccess 删表遗留悬空关系致被引用表 `Reference to missing table`），仅对 `DROP TABLE IF EXISTS` 生效、不影响整表重建的普通 `DROP TABLE`。`restoreAutoCommit` 对代理包装的 `UndeclaredThrowableException` 仅记 debug。新增 `dumpSqlFileCanBeRerunOnExistingDatabase`、`detachTableRelationshipsRemovesChildForeignKeyRelation` 回归；定向 4 类 61 项全绿。

### 13.7 收尾健壮性修复（2026-12-20，对应 `cleanup-checklist.md` B1–B4）

- **B1 删表与 Jet 关系**：`ShellAccessClient.executeSql` 原有 `DROP TABLE IF EXISTS` 清理抽为私有 `detachTableRelationshipsBeforeDrop(Collection<String>)`；复测确认 UCanAccess 5.4.0 普通 `DROP TABLE`（Persist2Jet.dropTable）已同步清理 `MSysRelationships` 中 `szObject/szReferencedObject` 行，且「先清理再删表」在删表失败（依赖视图/约束）时会提前破坏关系元数据，因此 `dropTable` 保持直接执行并补充注释，仅显式 `DROP TABLE IF EXISTS` 路径保留删除前清理。真库用例 `AccessClientIntegrationTest#dropTableClearsJetRelationshipsBeforeDroppingParent` 覆盖 `dropTable`/`dropTableIfExists` 两组外键表删子再删父、重开无残留表与 `detachTableRelationships` 空结果。
- **B2 单表转储依赖视图**：`ShellAccessClient` 新增公开 `dependentViewNames(tableName)`（`ShellAccessJetHelper.readViews + dependentViewNames` 名称引用传递闭包，顺序为直接依赖在前、上层在后），`runWithDetachedDependentViews` 复用；`AccessDataDumpHandler.dumpTable(tableName, true)` 在 `DROP TABLE IF EXISTS` 前按逆序输出依赖视图的 `DROP VIEW IF EXISTS`，表结构/数据/索引恢复后按正序 `dumpView` 重建这些视图，保证脚本在已有同名对象的库上可重复执行且不误删无关视图。用例 `AccessDataWorkflowIntegrationTest#singleTableDumpDropsAndRestoresDependentViews`（两级间接依赖 + 无关视图隔离 + 目标库预建后恢复）。
- **B3 损坏/复杂视图导航**：`ShellAccessTabPane.openViewRecord` 捕获 `item.columns()` 异常时不再静默 `return`，改为 `openViewDesign(viewName[, root])` 降级打开视图设计页（对齐 SQLite 约定）。UI 真库用例 `ui/access/ShellAccessBrokenViewNavigationTest` 覆盖 `broken_view`（引用不存在表）打开后进入设计页且不创建记录页。
- **B4 传输视图兼容**：`AccessDataTransportHandler.transportView` 与转储一致，在 `definition` 为空且 `createDefinition` 非空时经 `AccessSqlUtil.parseCreateView` 提取 SELECT 主体（或以 `SELECT ` 开头的原文），构造仅含名称/定义的 `AccessView` 创建到目标。用例 `AccessDataWorkflowIntegrationTest#transportViewAcceptsCreateDefinitionOnlyFallback`。
- **C1 主页信息补充**：`shellAccessHomeTab.fxml` 在文件路径后新增文件格式（`ShellAccessHelper.fileFormat`：`.accdb`→`ACE (.accdb)`、`.mdb`→`Jet (.mdb)`）、文件大小（`NumberUtil.formatSize`）、修改时间（`DateHelper.formatDateTime`）3 项，文件缺失时留空；新增 `shell.access.fileFormat/fileSize/modifiedTime` 并同步 8 语言资源包。用例 `ui/access/ShellAccessHomeTabInfoTest` 与 `ShellAccessArchitectureTest#testHomeTabInfoFields`。
- 验证：B2/B3/B4/C1 均做精确反向验证（依赖列表置空 → `单表转储应输出间接依赖视图删除...`；关闭降级 → `expected:<broken_view> but was:<null>`；注释回退 → `仅 createDefinition 的视图应可传输`；置空 fileFormat → `expected:<[ACE (.accdb)]> but was:<[]>`），恢复后定向 7 类 73 项全绿（`37+10+13+5+6+1+1`）。
