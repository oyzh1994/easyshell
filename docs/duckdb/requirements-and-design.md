# DuckDB 专有协议接入：调研、设计与实现说明

## 1. 目标与边界

- 目标：把 DuckDB 作为与 SQLite、Access、H2 同级的一等数据库协议接入 EasyShell，使用
  `ShellPrototype.DUCKDB` / `DBDialect.DUCKDB` 自有客户端、树节点、标签页、连接页与数据工作流，
  **不复用通用 JDBC 兼容协议的渲染与执行路径**。
- 驱动：`org.duckdb:duckdb_jdbc:2.0.1.0`（`org.duckdb.DuckDBDriver`），复用原驱动条目
  `id=duckdb-jdbc`、`type=DUCKDB` 并将标签由 `compat` 改为 `standard`（同一数据库不存在原生的
  标准驱动与兼容驱动两种模式，驱动 ID 保持不变以兼容已有连接）。
- 非目标：DuckDB 无触发器、无存储过程，因此不提供触发器/过程树与设计页；DuckDB 视图为只读
  关系（`information_schema.views.is_updatable=false`），视图记录页保持只读；函数（宏）暂不纳入
  设计页，仅由 SQL 编辑器/终端执行。

## 2. DuckDB 特性调研（基于 duckdb_jdbc 2.0.1.0 实测）

| 能力 | 结论 | 接入策略 |
| --- | --- | --- |
| 连接 URL | `jdbc:duckdb:<文件绝对路径>`；`jdbc:duckdb:` 为内存库 | `ShellDuckdbHelper` 统一拼装；支持 `:memory:` / `memory`（不落盘） |
| 只读 | 连接属性 `duckdb.read_only=true` 生效，写入被服务端拒绝 | 连接管理器按只读属性打开；只读时客户端二次校验 |
| 文件创建 | 文件不存在时驱动会自动创建 | `createIfMissing` 语义由管理器控制：默认 true，只读或 false 时缺失即报错；自动建父目录 |
| 目录/模式 | 单文件单 catalog（文件名，内存库为 `memory`），默认模式 `main`，可多 schema | 采用 H2 同款「根节点 → 模式节点 → 对象分组」层级，树与数据作用域都按 schema |
| 元数据 | `duckdb_tables()/views()/columns()/indexes()/constraints()/sequences()/schemas()` 提供 SQL、注释、约束等完整信息 | 全部直接查询系统函数，不依赖 JDBC `DatabaseMetaData` 的缺失字段（如索引列） |
| SQL 方言 | PostgreSQL 风格：双引号标识符，`--`/`/* */` 注释，`LIMIT/OFFSET` | base-common 新增 `SqlDatabase.DUCKDB` + `SqlLexicalProfile.DUCKDB` 方言 |
| 表 DDL | 支持 CREATE/ALTER ADD/DROP/RENAME COLUMN、SET/DROP NOT NULL、SET/DROP DEFAULT、TYPE、RENAME TABLE | 普通修改走 ALTER；PK/UNIQUE/CHECK/FK 变化、改 PK 列类型走重建表（建新表 → 迁数据 → 删旧表 → 改名），并重建依赖视图 |
| 序列 | `CREATE/DROP/nextval/currval`；**不支持** `ALTER SEQUENCE` 任何选项、`RENAME`、`RESTART` | 修改/重启/重命名统一用 DROP + CREATE 模拟（文档与预览 SQL 明确提示）；序列名解析见 `duckdb_sequences()` |
| 自增 | 无 `IDENTITY`/`SERIAL`/`AUTOINCREMENT`；惯用 `DEFAULT nextval('seq')` | 设计页自增列：保存时自动创建伴随序列（`<表>_<列>_seq`），列默认值写 `nextval('<schema>.<序列>')`；建模为 `autoIncrement=true` + 默认值表达式 |
| 注释 | `COMMENT ON TABLE/COLUMN ... IS '...'`，`duckdb_tables().comment` / `duckdb_columns().comment` 可回读 | 表/字段注释真实落库，设计页展示注释 |
| 视图 | `CREATE [OR REPLACE] VIEW`、`duckdb_views().sql` 可回读 | 设计页支持新建/修改（OR REPLACE 保留依赖）/删除，视图数据只读 |
| 索引 | `CREATE [UNIQUE] INDEX`、`duckdb_indexes().sql` / `expressions` 可回读；`DROP INDEX` 支持 | 索引设计页复用公共页面；仅普通/唯一两类，无 WHERE/类型/方法 |
| 外键 | 支持 REFERENCES，`duckdb_constraints()` 返回约束名、列、引用表/列 | 外键从约束函数读取；DROP TABLE 有依赖时报错，客户端按依赖视图回收/提示 |
| 执行结果 | `EXPLAIN (FORMAT JSON)` 可输出 JSON 计划 | 查询页解释计划以文本展示 |
| 事务 | 完整 ACID，支持 DDL 事务 | 多语句执行在事务中运行，异常回滚 |
| 驱动行为注意 | 语句执行失败后该 `Statement` 会被关闭，不可复用 | 客户端统一「一条 SQL 一个新 Statement」，避免二次执行 `Statement was closed` |

## 3. 分层设计

与 SQLite/Access 保持同构的专有协议分层，差异收敛在 DuckDB 包内：

1. **方言层（base-common / fx-db）**
   - `SqlDatabase.DUCKDB`、`SqlLexicalProfile.DUCKDB`、`DuckDbSqlDialect`；
   - `DBDialect.DUCKDB(false, true, SINGLE, SCHEMA, false)`（单库多模式、单一连接，与 H2 同构）；
   - fx-db `DBUtil/DBDataUtil/DBColumnUtil/DBBaseSqlParser` 补 DuckDB 分支。
2. **协议客户端层（`cn.oyzh.easyshell.duckdb`）**
   - `ShellDuckdbConnConfig` / `ShellDuckdbConnManager` / `ShellDuckdbHelper`：文件路径、内存库、只读、自动创建、`ShellDBProviderConfig` 驱动解析；
   - `ShellDuckdbClient`：实现 `ShellBaseClient & DBClient`，元数据、DDL、记录 CRUD、SQL 执行、索引/外键/检查/序列、注释，全部走 DuckDB 系统函数与方言 SQL；
   - 对象模型：`DuckdbTable/Column/Index/View/Check/ForeignKey/Sequence/Database/Schema/Record/RecordFilter/RecordPrimaryKey/RecordProperty`；
   - 生成器：`DuckdbDdlUtil`、表创建/修改与视图创建/修改/序列生成器；
   - 查询结果：`ShellDuckdbExecuteResult` / `ShellDuckdbQueryResult`；LLM 工具 `ShellDuckdbLLMTools`。
3. **协议 UI 层**
   - 树：`ShellDuckdbTreeView` → `ShellDuckdbRootTreeItem`（模式列表）→ `ShellDuckdbSchemaTreeItem`（复用公共 `ShellDBSchemaTreeItem`，挂表/视图/索引/序列/查询/终端分组）；
   - 页签：`ShellDuckdbTabPane` 复用公共 `ShellDBTableDesignTab`、`ShellDBViewDesignTab`、`ShellDBIndexDesignTab`、`ShellDBSequenceDesignTab`、`ShellDBRecordTab`、`ShellDBQueryMainTab`、`ShellDBTerminalTab`；
   - 查询：`query/duckdb` 编辑器、补全、提示、结果；终端：`terminal/duckdb`；
   - 连接页：`controller/connect/duckdb`（新增/修改）+ FXML + 文件选择控件 `fx/duckdb/DuckdbDatabaseFileField`；接入连接向导卡片、类型下拉、连接树、连接测试、图标。
4. **数据工作流**
   - `DuckdbDataAdapter` + `DuckdbData{Dump,Export,Import,RunSqlFile,Transport}Handler` + `DuckdbDataFileWriter`；
   - 能力注册：导出/导入格式与关系型一致，传输对象为 表/视图/序列（DuckDB 无触发器/过程/事件）；
   - 作用域为 schema 名（与 H2 一致），默认作用域优先 `main`，为空回退首个有对象的用户模式。
5. **集中分派接入**
   - `ShellPrototype`、`ShellConnect`、`ShellOsTypeComboBox`、`ShellConnectTextField`、`ShellConnectTreeItem`、`ShellClientUtil`、`ShellTabPane`、`ShellViewFactory`、`ShellAddConnectGuidController`；
   - `ShellTableTarget/ShellViewTarget/ShellQueryTargets/ShellRecordTargets/ShellTerminalTargets/ShellDBTerminalCompleteHandler/ShellDataAdapters/ShellDataCapabilitiesRegistry`、`ShellDBDatabaseInfoUtil`、`ShellDBNodeUtil`、`ShellDdlHelper`、i18n。

## 4. 关键设计决策

- **模式层级而非扁平根**：DuckDB 的表/视图/索引/序列都属于 schema，使用 `main` 与用户 schema，
  采用 H2 的「根 → 模式 → 分组」树；作用域统一为 schema 名，客户端对 `dbName` 兜底当前 catalog。
- **重建表策略**：DuckDB 的 ALTER TABLE 不支持增删约束，客户端对约束/主键级联变化采用
  「临时新表 + INSERT SELECT + DROP 旧表 + RENAME」并重放索引、注释；依赖视图先记录 SQL，
  删表前删除、改名后按原 SQL 重建。
- **只读保护**：`readOnly` 既落到连接属性 `duckdb.read_only=true`，客户端写操作前再校验 `isReadonly()`，
  避免只读连接上的误操作。
- **连接不跨文件**：单文件单连接，关闭连接即释放文件锁；内存库不生成文件，数据库信息展示 `memory`。
- **语句隔离**：每次执行使用独立 `Statement`，规避 DuckDB 失败关闭 Statement 的驱动特性。
- **视图只读**：`DuckdbView.isUpdatable()` 固定 false，记录页只读；避免对不可更新视图注入 DML。

## 5. 验证方案

- 离线编译：`mvn -o -DskipTests compile`；fx-base/base-common 本地安装后联合编译。
- 单元 + 实库测试：使用本地驱动目录中的 `duckdb_jdbc-2.0.1.0.jar`，覆盖：
  - 文件库/内存库创建、只读拒绝写入、缺失文件策略；
  - schema/表/视图/索引/序列/注释/外键/检查元数据读取；
  - 建表、ALTER、约束重建、重命名、克隆、清空/删除、视图 CRUD、序列 CRUD；
  - 记录分页/过滤/增删改/主键回读、SQL 多语句执行与事务回滚、EXPLAIN；
  - 数据能力注册与适配器作用域、连接页/树/页签关键分支的编译期校验；
  - `JdbcCompatManifestTest` 等既有 JDBC 兼容测试回归。

## 6. 实测约束与落地补充（duckdb_jdbc 2.0.1.0）

- **索引名不可限定 schema**：`CREATE INDEX "main"."idx" ON ...` 报语法错误，索引 DDL 只修饰表名；`DROP INDEX schema.idx` 可用。
- **`duckdb_indexes().expressions` 是 VARCHAR**：内容形如 `['"name"']`，不是 JDBC Array，客户端按单引号感知切分解析表达式。
- **模式重命名不支持**：`ALTER SCHEMA ... RENAME TO` 返回 `Not implemented`，`ALTER TABLE ... SET SCHEMA` 也非法；`alterSchema` 明确报错，提示新建模式后迁移对象。
- **外键阻止删表的报错文案**：实际为 `Catalog Error: Could not drop the table because this table is main key table of the table ...`，客户端同时识别 `foreign key constraint` 与 `main key table` 并转为友好错误。
- **序列重建与自增同步**：同名序列修改需要「临时序列 → 改表默认值 → 删除旧序列 → 重建正式序列 → 改回默认值 → 删临时序列」，依赖关系在重建前一次性查出，避免中途元数据不可见；克隆/重建表后用 `setval` 把自增序列推进到源表最大值，防止主键冲突。
- **数据工作流按 schema 作用域执行**：导出/导入/转储/传输/执行 SQL 文件处理器均把调用方传入的作用域解析为 schema，元数据查询、清表、批量插入、视图与索引操作全程带上 schema；传输在源/目标客户端当前 schema 之间进行，内存库不再按文件路径比较。
- **转储/传输保留自增与约束**：表结构 SQL 同步输出自增序列创建语句、检查约束与外键，并在拷贝记录后用 `setval` 将目标序列推进到当前最大值，避免恢复后新增记录撞主键。
- **单 catalog 多 schema 的 dump 输出**：转储文件输出当前 schema 下的建表、索引与数据语句（对象名不带 schema）；恢复到目标 schema 时在对应作用域执行。
