# Microsoft Access 功能开发前文档审核

- 审核日期：2026-12-18
- 审核对象：`docs/access/requirements-and-design.md`
- 参照实现：`docs/sqlite/requirements-and-design.md`、`cn.oyzh.easyshell.jdbc` 通用 JDBC 兼容栈、`skills/database-integration-testing/references/provider-integration-checklist.md`
- 审核结论：修改后批准进入开发

## 1. 完整性检查

- 已基于 UCanAccess 5.4.0 真库探针逐项记录连接、URL 参数、类型系统、DDL/DML、事务、元数据 API、错误后连接状态、只读、视图只读、标识符与 SQL 方言差异。
- 已明确能力边界：表/视图/字段/主键/索引/外键/记录 CRUD/有限 DDL 支持；视图只读；触发器/函数/过程/序列/事件/类型/注释不支持；表/视图设计器与数据工作流不提供。
- 已列出 UI 显隐清单与驱动注册清单，并给出真库矩阵测试计划与反向验证要求。

## 2. 架构一致性

- 复用 `ShellConnect`、`ShellBaseClient`、`DBClient`、`DBConnManager`、`DBQueryResult`、`RichTab`、`RichTreeView`、`TerminalPane`、FXML/i18n 机制。
- `ShellAccessClient` 继承 `ShellJdbcClient`，复用 JDBC 兼容模式全部元数据/执行/记录实现；Access 差异以覆写收敛在 `cn.oyzh.easyshell.access` 包内，不散落共享层。
- 方言差异落在基础层：`base-common` 的 `SqlDatabase/SqlLexicalProfile/AccessSqlDialect`，`fx-db` 的 `DBDialect.ACCESS` 与工具分支；EasyShell 业务决定（只读、重连、隐藏分组、DDL 映射）留在 EasyShell。
- 连接表单按 SQLite 文件型模式拆为独立新增/修改控制器，直接继承 `StageController`，保存分别 `insert`/`replace`。

## 3. 注册点核对清单

| 注册点 | 现状（JDBC/SQLite） | Access 动作 |
| --- | --- | --- |
| `SqlDatabase` | 10 个枚举 | 新增 `ACCESS` |
| `SqlLexicalProfile` | 9 个枚举，`SQLITE` 支持方括号标识符 | 新增 `ACCESS`：加入 `isBracketIdentifier()` |
| `SqlDialects` | `DIALECTS` map + `parse` | 注册 `AccessSqlDialect`；`parse` 识别 `ACCESS`/`UCANACCESS`/`MSACCESS` |
| `DBDialect` | `SQLITE`/`JDBC` 等 | 新增 `ACCESS(true,false,SINGLE,DATABASE,false)` |
| `DBBaseSqlParser` 构造 switch | 映射 `SqlDatabase` | `case ACCESS -> SqlDatabase.ACCESS` |
| `DBDruidSqlParser` 构造 switch | `DBType` 映射，`default -> null` | 无需显式 case（走 default）；编译检查 |
| `DBUtil.wrap/isSqlDialect/unwrapData` | MySQL 反引号、标准双引号、SQLServer 方括号 | `ACCESS` 使用反引号（UCanAccess 标识符引号实测为 `` ` ``），加入 `isSqlDialect`/`unwrapData` |
| `DBDataUtil.escapeQuotes` | 列出支持方言 | 加入 `ACCESS` |
| `DBColumnUtil` 的 4 个 switch + 日期/时间/布尔/可空判断 | 按方言分支 | 为 `ACCESS` 补齐（日期 `DATETIME/DATE/TIME`、布尔 `BOOLEAN`、可空默认 true、自增 `COUNTER` 由元数据 `IS_AUTOINCREMENT` 判定） |
| `drivers.json` | 24 条驱动 | 新增 `ucanaccess`（`@uber`、`declared`、`artifacts=[]`） |
| `ShellJdbcDriverContext.SUPPORTED_TYPES` | 21 项 | 加 `"ACCESS"` |
| `ShellDriverInstallGroup.TYPE_LABELS` | 20 项 | 加 `ACCESS → Microsoft Access` |
| `ShellPrototype` | 各协议常量 | 加 `ACCESS = "Access"`（与 `SQLITE="Sqlite"` 风格一致；`equalsAnyIgnoreCase` 比较） |
| `ShellConnect.isAccessType()` | 各 `isXxxType` | 新增 |
| `ShellClientUtil.newClient` | 分支 new 客户端 | 加 `isAccessType() -> new ShellAccessClient(connect)` |
| `ShellTabPane.connectionOpened` | SQLite/JDBC 分支 | 加 `isAccessType() -> ShellJdbcTab.of(connect)` |
| `ShellOsTypeComboBox` | addItem/selectType/图标 | 加 Access 项与 `AccessSVGGlyph` 图标（引导卡片、驱动身份列、Access 数据库根节点与主页标签页同步使用） |
| `ShellConnectTextField` | filterMode 分支 | 加 Access 过滤分支 |
| `ShellConnectStore` | loadSqliteType/loadJdbcType | 加 `loadAccessType` |
| `ShellConnectTreeItem`/`ShellConnectTreeItemValue` | 多处类型分派 | 加 `isAccessType`、打开/编辑/复制/附加色分支 |
| `ShellAddConnectGuidController` + FXML | SQLite/JDBC 卡片 | 加 Access 卡片与 `addAccessConnect` |
| `ShellViewFactory` | add/update 各类型 | 加 `addAccessConnect`/`updateAccessConnect` |
| `EasyShellApp` | `DBColumnFieldManager.registerInitializer` | 注册 `ShellJdbcColumnUtil::initAccess`（复用 `ShellJdbcColumnUtil` 能力并补 Access 类型能力） |
| `ShellQueryTargets` | `ShellJdbcScopeTreeItem` 分支固定 `DBDialect.JDBC` | 按 `client.getDialect()` 取方言；`scope(DBQueryResult)` 加 ACCESS |
| `ShellRecordTargets` | switch 创建记录/过滤器 | 加 `case ACCESS -> JdbcRecord / JdbcRecordFilter` |
| `ShellTerminalTargets` | `DBDialect.JDBC -> ShellJdbcTerminalPane` | 条件加 `ACCESS` |
| `ShellDataAdapters` | `of(DBDialect)` 的 `JDBC -> null` | `ACCESS -> null`；`prototypeOf` 加 `ACCESS -> ShellPrototype.ACCESS` |
| `ShellJdbcRootTreeItem.createGroupNodes` | 固定 8 个分组 | `client instanceof ShellAccessClient` 时只建表/视图/查询/终端分组 |
| `ShellJdbcHelper.displayDatabase` | i18n 默认库名 | 复用（Access 无逻辑库名） |
| i18n | 8 个 properties | 新增连接表单/Access 相关键（用 `base.*` 已有键为主，仅补必要新键并同步 8 语言） |

## 4. 发现的问题与修正

| 问题 | 风险 | 修正 |
| --- | --- | --- |
| UCanAccess 不识别 `readOnly=true`，只读连接仍可写入 | 用户误以为只读安全 | 客户端层强制拦截所有写 SQL/DDL/记录写操作，只读矩阵覆盖 |
| 双引号标识符在 UCanAccess 报语法错误，而 `DBUtil.wrap` 默认给标准双引号 | SQL 生成失败 | `DBUtil.wrap` 对 ACCESS 使用反引号；`SqlLexicalProfile.ACCESS` 支持方括号/反引号词法；客户端 `identifierQuote` 固定反引号 |
| `getFunctions/getProcedures` 返回 HSQLDB 内建函数（251/10） | 界面出现伪造对象、用户误操作 | 客户端覆写返回空；树隐藏函数/过程分组 |
| 某些错误会关闭 UCanAccess 底层连接 | 后续所有操作报 `connection exception: closed` | 访问入口检测底层连接关闭并重建；矩阵覆盖约束失败后恢复 |
| DDL 通过 `PreparedStatement` 执行会告警/失败 | 建表/建索引失败 | 客户端 `executeSql` 走父类 `Statement` 路径；DDL 映射统一生成标准文本 |
| DDL 隐式提交、ALTER COLUMN/DROP COLUMN/DROP INDEX 不支持 | 表设计器无法完整实现 | 不提供表/索引设计器 UI；客户端 `alertTable` 仅支持加列/重命名，其余抛明确不支持异常 |
| 视图/保存查询无创建 API | 视图无法设计 | 视图只读浏览；设计/删除/重命名/克隆菜单不出现 |
| 保存查询由 UCanAccess 加载为 HSQLDB 视图，动作查询加载为过程 | 对象类型与用户认知不一致 | 以 JDBC 元数据 `VIEW` 类型为准；只展示 SELECT/UNION/CROSSTAB 查询；其余忽略 |
| `getCatalogs/getSchemas` 抛异常 | 基类探测可能抛错或层级错乱 | 覆写 `supportCatalogs()/supportSchemas()` 固定 false；`currentCatalog/currentSchema` 返回 null，避免非法三段名 |
| 元数据默认值/注释：`COLUMN_DEF` 数值默认值可回显（非恒 null）、`REMARKS` 恒空、`IS_AUTOINCREMENT` 恒 `NO` | 信息展示与自增识别偏差 | 设计文档与测试按驱动真实能力断言，不伪造默认值/注释；自增改由 `shouldReturnGeneratedKeys` 钩子按主键无数据回填 |
| 默认值与非空列：`ALTER TABLE ADD COLUMN` 非空必须有默认值 | 加列失败 | `alertTable` 在表非空且新列 NOT NULL 无默认值时抛可读错误（与驱动语义一致） |
| 空串在 Access 文本列可能读回 NULL | 断言不稳定 | 矩阵按驱动实际语义断言，并记录在文档 |
| 新建库缺少 `newDatabaseVersion` 导致打不开 | 新建连接失败 | 缺失且开启创建时 `.accdb` 默认 `V2010`、`.mdb` 默认 `V2003`；环境显式值优先 |
| uber jar 依赖 POM 解析可能引入额外制品 | 离线/镜像下载失败 | 驱动清单用 `@uber` classifier + `declared` + `artifacts=[]`，只下载单 jar |
| 测试依赖本地驱动目录 | 环境差异 | 测试按 seed provider id 放 `~/.easyshell_dev/drivers/ucanaccess-remote-5.4.0/`；缺失时测试明确失败而非静默跳过 |
| `ShellQueryTargets` 的 JDBC 作用域分支硬编码 `DBDialect.JDBC` | Access 查询页方言错误（语法解析/格式化） | 改为取客户端方言（Access 为 `DBDialect.ACCESS`） |
| Access 无库/模式层级，`tableQualified` 使用 currentCatalog 会生成非法三段名 | 记录/DDL SQL 失败 | 客户端 `currentCatalog/currentSchema` 返回 null；`connection(db,schema)` 忽略作用域 |

## 5. 测试可执行性

- 测试不依赖外部服务：JUnit 临时目录创建 `.accdb`/`.mdb`，通过本地驱动目录加载 UCanAccess uber jar。
- 客户端契约/DDL/记录/SQL/错误恢复/只读/并发全部可自动化断言，失败时精确报期望/实际。
- UI 架构测试：轻量 FXML 资源存在性、类型分派（无需启动完整 Stage）；JavaFX 树分组/菜单显隐测试用 `JavaFxToolkitSupport.ensureStarted()` 并在 FX 线程构建对象后断言。
- 驱动清单测试扩展 `JdbcCompatManifestTest` 或新增 `AccessManifestTest`：校验 `drivers.json` 条目、URL 模板、匹配规则、`SUPPORTED_TYPES`、`TYPE_LABELS`、`connConfig` 推断。
- 反向验证：至少对只读拦截、树分组隐藏、驱动模板 URL、方言解析 4 处关键断言做“临时改错→精确失败→恢复全绿”。

## 6. 实施顺序

1. base-common → 安装；2. fx-db → 安装；3. 驱动清单与本地夹具；4. EasyShell 接入点与 i18n；5. Access 客户端/连接/表单/控件；6. 树分组隐藏与 UI 分派；7. 测试与反向验证；8. 报告与记忆。

## 7. 最终批准

上述问题已写入设计约束，范围、架构、隐藏清单、风险与测试均可执行。批准按 `requirements-and-design.md` 进入开发。

## 8. 实施后修正记录（2026-12-18）

真库实施与测试阶段发现以下偏差，已在 `requirements-and-design.md` 与 `implementation-and-test-report.md` 中修正/记录：

- 列能力初始化注册入口实际为 `ShellJdbcColumnUtil::initAccess`（`ShellJdbcColumnUtil` 按方言 `register`），非 `ShellAccessColumnUtil::init`。
- UCanAccess 5.4.0 列元数据 `IS_AUTOINCREMENT` 恒 `NO`，不能按元数据判定自增；改为 `ShellAccessClient` 覆写 `shouldReturnGeneratedKeys`（主键无数据即回填生成键），`getGeneratedKeys` 实测可用。
- `COLUMN_DEF` 并非恒 null：数值默认值（如 `LONG DEFAULT 0`）可回显 `0`。
- `isValid` 对底层已关闭会话可能误报 true，`ShellAccessConnManager.isValid` 增加元数据访问探针。
- 外键有效性不能复用要求 `referencedDatabase` 非空的 `DBForeignKeyBase.isInvalid()`，`ShellAccessClient` 使用专用 `isValidForeignKey`。
- `EXPLAIN` 统一使用 `EXPLAIN PLAN FOR <sql>`。
- 客户端无独立 `createIndex` API：索引随 `createTable` 参数后建，`showCreateIndex` 读取定义，`dropIndex` 不支持。
- 新增 `ShellAccessArchitectureTest`（11 用例）承担架构/UI 显隐/清单断言；与 `AccessClientIntegrationTest`（21 用例）合计 32 用例通过，反向验证 5 项。


---

## 修订记录（2026-12-19）：独立原生协议

本评审记录中的「`ShellAccessClient extends ShellJdbcClient`、复用 `ShellJdbcTab/trees`、注册 `ShellJdbcColumnUtil::initAccess`、`ShellRecordTargets` 复用 `JdbcRecord*`、`ShellJdbcRootTreeItem` 隐藏分组」等方案已被纠正并替换：

- Access 为与 H2/SQLite 平级的独立协议：`ShellAccessClient implements ShellBaseClient, DBClient`，`ShellAccessConnManager extends DBConnManager`，`ShellAccessConnConfig extends DBConnConfig`，对象/查询/工具均在 `access/*`、`util/access/*` 独立实现。
- UI 使用独立 `tabs/access`、`trees/access`、`terminal/access`、`query/access`；JDBC 兼容留出点改为分派到原生 Access 分支。
- `ShellJdbc*` 中所有 Access 污染已清理。

以上文正文为准记录历史调研结论，架构以 `docs/access/requirements-and-design.md` 第 12 节与 `docs/access/implementation-and-test-report.md` 文末章节为准。

---

## 修订记录（2026-12-19）：功能对齐（表/视图/索引设计器）

评审中「视图只读、无设计器、索引只读、数据工作流不提供、dropIndex 不支持」等结论对 **UCanAccess JDBC API** 成立，但用户要求与 H2/SQLite 功能对齐后，已通过 **Jackcess 反射直接读写 Jet 文件** 与**整表重建策略**突破，正文相应结论以 `requirements-and-design.md` 第 13 节为准：

- 视图：通过 `ShellAccessJetHelper` 写 MSysObjects/MSysQueries 实现 create/alter/rename/clone/drop，写入前后关连接并清 `DBReferenceSingleton.dbRegistry`，视图实测可执行；`selectViews` 合并 Jet 查询对象名。
- DDL：`alertTable` 按重建判定完成删列/改列/主键/索引/约束变更；`dropIndex`/`cloneTable` 走临时表重建；**CHECK 不支持**（UCanAccess 仅存内存 HSQLDB 镜像，不写回 Access 文件，`selectChecks` 恒空，`isSupportFeature(CHECK)=false`，设计页检查页签隐藏，`createTable/alertTable` 明确拒绝）。
- UI：root 实现 `ShellIndexTarget`（5 分组），表/视图节点复用父类完整菜单，`ShellAccessTabPane` 接通表/视图/索引设计页与事件，新增数据工作流 `ShellAccessViewFactory`，表设计页移除 triggerTab。
- 测试：34 用例全绿（`OK (34 tests)`），新增视图 CRUD、克隆表、dropIndex、CHECK 元数据用例；关键 bug 均经真实失败→修复→全绿验证。
