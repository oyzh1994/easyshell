# Apache Derby 数据库管理功能需求与设计

## 1. 文档目的

本文档定义 EasyShell Apache Derby 数据库管理功能的范围、架构、接口、异常策略、测试与验收标准。
Derby 按**专用协议**接入（独立包 `cn.oyzh.easyshell.derby`），不归入通用 JDBC 兼容模式；
实现参考 H2/SQLite/Oracle 的现有结构，并针对 Derby 10.17 语法与系统目录差异单独处理。

## 2. 目标用户

- 需要在本机创建、打开和维护 Derby 嵌入式文件数据库或内存库的开发与测试人员。
- 需要连接远程 Derby Network Server（`jdbc:derby://`）浏览和管理数据库的用户。
- 需要通过统一 JavaFX 客户端管理 Derby 与其他数据库连接的桌面用户。

## 3. 功能范围

### 3.1 本期范围

- Derby 连接的新建、编辑、测试、打开和关闭。
- 三种连接模式：
  - 文件模式（`jdbc:derby:<目录>`）：本地 Derby 数据库目录，支持只读打开与目录不存在时创建（`;create=true`）。
  - 内存模式（`jdbc:derby:memory:<库名>`）：JVM 内内存库，支持 `;create=true`。
  - 网络模式（`jdbc:derby://host:port/<库名>`）：Derby Network Server，支持主机/端口/库名/用户/密码与 SSL 参数。
- 连接配置持久化、连接树、页签、FXML 页面与 8 套语言资源。
- 数据库信息、模式（Schema）、表、视图、索引、触发器、函数、过程、序列的浏览与元数据读取。
- SQL 编辑、格式化、多语句执行、查询结果展示、更新数量与耗时展示；支持显式事务与 JDBC Savepoint 适配。
- 表设计器：字段、类型、长度/精度、主键、非空、唯一、默认值、CHECK、自增（IDENTITY）、生成列，以及表级约束与字段扩展属性。
- 视图、索引、触发器、序列、函数、过程的创建、修改、重命名、克隆、删除与 SQL 预览。
- 表数据分页、结构化过滤、新增、删除、应用、丢弃、导入、导出；视图数据只读分页、过滤与导出。
- 数据工具：SQL/JSON/XML/CSV/HTML/XLS/XLSX/TXT 导出、导入、dump、SQL 文件执行与 Derby 间表/视图传输。
- SQL 终端：`show tables;`、`show schemas;`、`show databases;`、`use <schema>;`、`help`、`clear` 及直接 SQL 执行。
- LLM 标签能力与 Derby 专用工具描述。
- 驱动清单（`drivers.json`）、独立类加载器驱动隔离、图标 `DerbySVGGlyph`。

### 3.2 明确不在本期范围

- 多数据库（catalog）概念：Derby 一个连接对应一个数据库，模式通过 Schema 分组浏览。
- 用户/权限管理、备份恢复、复制、事件调度器（Derby 无对应对象）。
- `SYSCS_UTIL` 系统过程可视化（可在 SQL 查询页直接调用）。
- Derby 文档中不存在的对象能力：自定义类型（TYPE）、事件（EVENT）、物化视图、注释（COMMENT ON）。
- Derby 不支持的部分 DDL 语法不做“伪造支持”：如 `ALTER SEQUENCE`、`ALTER TABLE ... RENAME COLUMN`、`ALTER SCHEMA ... RENAME`，按下述替代路径实现或明确拒绝。

## 4. Derby 10.17 能力与语法边界

- 标识符使用双引号引号化并保留调用方大小写；未加引号时 Derby 折叠为大写。
- 默认模式为 `APP`；系统模式包括 `SYS`、`SYSCAT`、`SYSFUN`、`SYSIBM`、`SYSPROC`、`SYSSTAT`、`NULLID`、`SQLJ`、`SYSCS_DIAG`、`SYSCS_UTIL`，树中不展示系统模式。
- 分页使用 `FETCH FIRST n ROWS ONLY` / `OFFSET ? ROWS FETCH NEXT ? ROWS ONLY`。
- 不支持 `DROP ... IF EXISTS`、`COMMENT ON`、`CREATE OR REPLACE VIEW`、`ALTER SEQUENCE`、`ALTER TABLE ... RENAME TO`、`ALTER COLUMN c RENAME TO`、`ALTER SCHEMA ... RENAME TO`、SQL 层 `SAVEPOINT`、`EXPLAIN PLAN FOR`。
- 表重命名使用 `RENAME TABLE schema.old TO new`；列重命名使用 `RENAME COLUMN schema.table.col TO new`；模式重命名明确拒绝。
- 视图不能 `RENAME TABLE`（`42Y62`）：`renameView` 按新名称重建视图后删除旧视图，失败时恢复。
- 序列修改（`ALERT SEQUENCE`）按 `DROP SEQUENCE ... RESTRICT` + `CREATE SEQUENCE` 重建；删除序列/模式带 `RESTRICT`。
- 函数/过程（Alias）修改按 DROP + CREATE 重建；函数参数不写 `IN`，过程参数支持 `IN/OUT/INOUT`；`DROP FUNCTION/PROCEDURE` 不带 `RESTRICT`。
- 例程必须绑定服务端 classpath 上的 Java 方法（`LANGUAGE JAVA PARAMETER STYLE JAVA EXTERNAL NAME 'pkg.Class.method'`）。
- 触发器为单条 SQL 动作语句；BEFORE 触发器必须写 `NO CASCADE BEFORE`，且动作只能是存储过程调用（或 Derby 支持的语句），不支持直接 DML。
- 索引：Derby 会静默合并“同表、同列、同唯一性”的索引（`SYS.SYSCONGLOMERATES` 只保留其中一个），因此克隆同列索引无意义：`cloneIndex` 明确拒绝并提示；索引改名通过 `DROP INDEX` + `CREATE INDEX` 重建（先删后建，失败恢复）。

## 5. 核心业务流程

1. 用户从连接引导选择 Apache Derby。
2. 选择连接模式（文件/内存/远程）并填写对应字段与环境参数。
3. `ShellDerbyConnConfig` 承载连接参数，`ShellDerbyConnManager` 构造 JDBC URL 并校验目录/主机/库名。
4. `ShellDerbyDriver` 按模式反射加载嵌入式或网络 SPI 驱动，避免业务代码直接依赖 Derby 驱动类。
5. 连接成功后打开 Derby 连接标签，加载 Schema、表、视图、索引、触发器、函数、过程、序列等分组。
6. 双击表或视图打开分页数据页，按系统目录读取字段、主键、索引、约束与行数并展示。
7. 查询标签按 `SqlDatabase.DERBY` 拆分语句并执行；多语句在事务中执行，显式事务命令走 JDBC 事务边界，`SAVEPOINT/RELEASE/ROLLBACK TO` 通过 JDBC Savepoint API 适配。
8. 设计器保存前生成 Derby DDL 预览，保存后刷新树与已打开对象标签。
9. 导入/导出/dump/SQL 文件/传输由 `ShellDerbyData*Handler` 执行，复用现有分步向导与后台任务框架。

## 6. 模块划分与职责

| 模块 | 职责 |
| --- | --- |
| `base` / `fx-base` | `SqlDatabase.DERBY`、`SqlLexicalProfile.DERBY`、`DBDialect.DERBY`、`DerbySqlDialect`、方言注册、标识符/字面量转义、JDBC 驱动模式 |
| `cn.oyzh.easyshell.derby` | `ShellDerbyConnConfig`、`ShellDerbyConnManager`、`ShellDerbyClient`、`ShellDerbyDriver`、`ShellDerbyHelper`、`ShellDerbyLLMTools` |
| `cn.oyzh.easyshell.derby.object` | `DerbyDatabase`、`DerbySchema`、`DerbyTable`、`DerbyView`、`DerbyColumn`、`DerbyIndex`、`DerbyTrigger`、`DerbySequence`、`DerbyRoutine`、`DerbyRoutineParam`、`DerbyCheck`、`DerbyForeignKey`、记录模型与 DDL 解析器 |
| `cn.oyzh.easyshell.derby.generator` | 表/视图/索引/触发器/序列/例程/记录 SQL 生成 |
| `cn.oyzh.easyshell.controller.connect.derby` | Derby 新增/修改连接控制器 |
| `cn.oyzh.easyshell.fx.derby` | Derby 专用控件与文件路径选择 |
| `cn.oyzh.easyshell.util.derby` | 字段类型能力、数据/节点/查询/记录工具 |
| `cn.oyzh.easyshell.trees.derby` | Derby 树视图、根/模式/对象节点与过滤器 |
| `cn.oyzh.easyshell.tabs.derby` | 连接、对象、查询、终端及设计器标签页 |
| `cn.oyzh.easyshell.terminal.derby` | Derby SQL 终端与命令处理器 |
| `cn.oyzh.easyshell.data.derby` | Derby 导入、导出、dump、SQL 文件和传输处理器 |
| `cn.oyzh.easyshell.query.derby` | Derby 查询提示、语法分析与结果工具 |

## 7. 元数据与系统目录

- 模式：`SYS.SYSSCHEMAS`（排除系统模式）。
- 表/视图：`SYS.SYSTABLES`（`TABLETYPE='T'/'V'`，排除系统表 `SYSTEMTABLE=TRUE`）。
- 字段：`SYS.SYSCOLUMNS`、`SYS.SYSCOLUMNCHECKS`、身份列属性等。
- 约束：`SYS.SYSCONSTRAINTS`、`SYS.SYSFOREIGNKEYS`（`DELETERULE`：C=CASCADE、S=RESTRICT、U=SET NULL、R=NO ACTION）、`SYS.SYSREFERENCES`。
- 索引：`SYS.SYSCONGLOMERATES`、`SYS.SYSKEYS`、`SYS.SYSSTATISTICS`。
- 视图定义：`SYS.SYSVIEWS.VIEWDEFINITION`（完整 CREATE VIEW）。
- 触发器：`SYS.SYSTRIGGERS`（含 `TRIGGERDEFINITION`、`REFERENCINGOLD/NEW`、`WHENCLAUSETEXT` 等）。
- 例程：`SYS.SYSALIASES`（`ALIASTYPE='F'/'P'`，`JAVACLASSNAME`、`ALIASINFO`）；Derby 自动生成的 `SPECIFICNAME` 为内部标识，不写入模型展示。
- 序列：`SYS.SYSSEQUENCES`（当前值、最小值、最大值、增量、循环标记）。
- 外键默认动作回填为 `NO ACTION`，设计页策略下拉不会误显示为 `CASCADE`。

## 8. 连接配置与 JDBC URL

- `ShellConnect.type/typeOs = ShellPrototype.DERBY`，图标 `DerbySVGGlyph`。
- 文件模式：`host` 为数据库目录绝对路径；`environment`：`urlMode=file`、`createIfMissing=true|false`。
  - Derby 的 `;create=true` 要求目标目录尚不存在：目录已存在时先按 `service.properties` 判断是否为 Derby 数据库。
  - 已存在的 Derby 数据库目录直接打开（不追加 `create=true`）。
  - 目录已存在且为空目录、勾选“不存在时创建”且非只读时，连接前移除空目录，交给 Derby 重建；创建成功后目录恢复为数据库目录。
  - 目录已存在但非空且不是 Derby 数据库，或未勾选创建时，新增/修改连接页直接提示，连接管理器也给出明确错误，避免暴露 `XBM0J` 底层异常。
- 内存模式：`host` 为库名；`environment`：`urlMode=mem`、`createIfMissing=true|false`。
- 网络模式：`host`/`port`/`database` 为主机/端口/库名；`environment`：`urlMode=tcp`、`createIfMissing=true|false`；支持 `host:port` 合并写法与 SSL。
- 用户名默认 `APP`，密码按连接保存。
- URL 规则：
  - `jdbc:derby:<dir>[;create=true]`
  - `jdbc:derby:memory:<name>[;create=true]`
  - `jdbc:derby://<host>[:<port>]/<database>[;ssl=basic][;create=true]`

## 9. DDL 生成与兼容处理

- 建表：`CREATE TABLE schema.name (...)`，支持 IDENTITY（`GENERATED BY DEFAULT AS IDENTITY (START WITH n INCREMENT BY n)`）、生成列（`GENERATED ALWAYS AS (...)`）、`UNIQUE`、`DEFAULT`、`CHECK`、复合主键。
- 改表：使用 `ALTER TABLE` 序列（ADD COLUMN、RENAME COLUMN、ALTER COLUMN SET DATA TYPE / SET NOT NULL / DROP NOT NULL / SET DEFAULT / DROP DEFAULT、DROP COLUMN、ADD CHECK、ADD CONSTRAINT、DROP CONSTRAINT、RENAME TABLE），索引与触发器先删后改字段、改名后重建。
- 视图改表：按新名称重建视图并删除旧视图（Derby 不支持视图 `RENAME TABLE`）。
- 索引：改表时索引 DDL 归一化（去掉残留表名/大小写/未限定模式），统一限定最终表名与模式，CREATE 排在 RENAME TABLE 之后。
- 索引改名：先删旧索引再建新索引，失败恢复旧定义（规避同列索引被静默合并）。
- 触发器：`CREATE TRIGGER ... [NO CASCADE] BEFORE|AFTER ... ON ... [REFERENCING ...] FOR EACH ROW [WHEN (...)] <body>`，保留 WHEN 子句与 REFERENCING。
- 只读连接/文件缺失/目录非目录/SQL 错误统一转为 `ShellException` 并给出可理解提示。

## 10. 测试与验收

- 核心客户端：嵌入式冒烟、特性测试（模式/表/视图/索引/触发器/序列/函数/过程生命周期与语法拒绝）、契约测试、网络 live 用例（Derby Network Server）。
- 功能矩阵：表、视图、索引、触发器、序列、例程、记录、表设计、表清空/截断、查询执行与提示、信息页。
- UI 冒烟：表设计器、记录编辑、查询新建、查询提示模式、终端命令与真实客户端交互、连接页 FXML。
- 生成器/解析器测试：`DerbyGeneratorSqlTest`（标识符/字面量/建表/视图/序列/例程/触发器/列定义解析）。
- 回归脚本：`DerbyTableAlertIndexDdlTest`、`DerbyTriggerReadbackTest`、`DerbyForeignKeyPolicyEchoTest`、`ShellDerbyUtilTest`。
- 验收标准：
  1. 可新建/编辑/测试连接（文件、内存、远程）。
  2. 可读取并展示数据库、模式、表、视图、字段、索引、触发器、序列、函数、过程信息。
  3. 查询与终端可执行 SQL 和 Derby 基础命令，显式事务与保存点行为正确。
  4. 设计器可保存表/视图/索引/触发器/序列/例程并正确刷新树与标签。
  5. 数据导入、导出、dump、SQL 文件与传输可用。
  6. 所有新增 Derby 定向测试通过，既有方言无回归。
