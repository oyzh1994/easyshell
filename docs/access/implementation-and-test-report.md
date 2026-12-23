# Microsoft Access 接入实施与测试报告

- 实施日期：2026-12-18
- 分支：easyshell `Access`（base `base-common` 与 fx-base `fx-db` 为同机联动修改）
- 驱动：`io.github.spannm:ucanaccess:5.4.0@uber`（`ucanaccess-5.4.0-uber.jar`，内置 Jackcess 5.2.0 与 HSQLDB 2.7.4）
- 需求与设计：`docs/access/requirements-and-design.md`、`docs/access/pre-development-review.md`
- 结论：Access 接入、UI 显隐与测试矩阵全部完成；**32 个自动化用例全部通过**（`Tests run: 32, Failures: 0`），5 项反向验证均精确失败并已恢复全绿。**2026-12-19 架构纠正**：Access 已从通用 JDBC 兼容模式拆出，改为与 H2/SQLite 平级的独立原生协议（详见文末「架构纠正」章节）。

## 1. 交付清单

### 1.1 base-common（`C:/Users/Administrator/IdeaProjects/base`）

| 文件 | 改动 |
| --- | --- |
| `base-common/src/main/java/cn/oyzh/common/db/SqlDatabase.java` | 新增枚举 `ACCESS` |
| `base-common/src/main/java/cn/oyzh/common/db/SqlLexicalProfile.java` | 新增 `ACCESS` 词汇配置，`isBracketIdentifier()` 含 `ACCESS`（支持 `[标识符]` 与 `` `标识符` ``） |
| `base-common/src/main/java/cn/oyzh/common/db/AccessSqlDialect.java` | 新增 Access SQL 方言实现（引号/标识符/解析配置，继承 `DBSqlGenerator` 体系约定） |
| `base-common/src/main/java/cn/oyzh/common/db/SqlDialects.java` | 注册 `AccessSqlDialect`；`parse` 识别 `ACCESS`/`MSACCESS`/`MICROSOFTACCESS`/`UCANACCESS` |

已执行 `mvn -o -pl base-common -am -DskipTests install` 安装到本地仓库。

### 1.2 fx-db（`C:/Users/Administrator/IdeaProjects/fx-base`）

| 文件 | 改动 |
| --- | --- |
| `fx-db/.../DBDialect.java` | 新增 `ACCESS(true, false, DBConnectionScope.SINGLE, DBScopeLevel.DATABASE, false)`（单文件、无 schema、作用域 DATABASE、`connectSingle`） |
| `fx-db/.../sql/DBBaseSqlParser.java` | `ACCESS -> SqlDatabase.ACCESS` |
| `fx-db/.../util/DBUtil.java` | `wrap` 对 ACCESS 用反引号并转义内部反引号；`isSqlDialect`/`unwrapData` 纳入 ACCESS |
| `fx-db/.../util/DBColumnUtil.java` | 日期类型分支：`DATETIME`/`TIMESTAMP` 为真、`DATE` 为假等（与 Access 映射一致） |
| `fx-db/.../util/DBDataUtil.java` | `escapeQuotes` 纳入 ACCESS |

已执行 `mvn -o -pl fx-db -am -DskipTests install`（fx-base 根）；`mvn -o -q -DskipTests compile` 通过。

### 1.3 驱动清单与注册（easyshell）

| 文件 | 改动 |
| --- | --- |
| `src/main/resources/driver/drivers.json` | 新增 `ucanaccess` 条目：`type=ACCESS`、`protocols=["jdbc"]`、`aliases=["access","ucanaccess","mdb","accdb","msaccess"]`、`maven=io.github.spannm:ucanaccess:5.4.0@uber`、`latestVersion=5.4.0`、`minVersion=5.1.0`、`jarFile=ucanaccess-5.4.0-uber.jar`、`driverClass=net.ucanaccess.jdbc.UcanaccessDriver`、`urlPatterns=["jdbc:ucanaccess://{path}"]`、`license=Apache-2.0`、`autoDownload=true`、`dependencyMode=declared`、`artifacts=[]`，无 `tags`（不进通用 JDBC 模板列表） |
| `cn.oyzh.easyshell.driver.ShellJdbcDriverContext` | `SUPPORTED_TYPES` 新增 `"ACCESS"`（位于 `JDBC` 之前） |
| `cn.oyzh.easyshell.fx.driver.ShellDriverInstallGroup` | `TYPE_LABELS` 新增 `ACCESS → Microsoft Access` |

本地测试夹具：`C:/Users/Administrator/.easyshell_dev/drivers/ucanaccess-remote-5.4.0/`（`ucanaccess-5.4.0-uber.jar` + `meta.json`）。

### 1.4 EasyShell 接入点

| 文件 | 改动 |
| --- | --- |
| `internal/ShellPrototype.java` | 新增 `ACCESS = "Access"` |
| `domain/ShellConnect.java` | 新增 `isAccessType()` |
| `util/ShellClientUtil.java` | `newClient` 分派 `isAccessType() -> new ShellAccessClient(connect)` |
| `tabs/ShellTabPane.java` | `connectionOpened` 分派 `connect.isAccessType() -> ShellAccessTab.of(connect)`（原生 Access 页） |
| `store/ShellConnectStore.java` | 新增 `loadAccessType()` |
| `trees/connect/ShellConnectTreeItem.java` | 新增 `isAccessType()`；编辑连接分派 `updateAccessConnect` |
| `trees/connect/ShellConnectTreeItemValue.java` | Access 附加色 `#A4373A` |
| `fx/connect/ShellConnectTextField.java` | 过滤分支 `loadAccessType()` |
| `fx/ShellOsTypeComboBox.java` | 新增 Access 选项与 `AccessSVGGlyph` 图标（连接树节点、连接标签页、类型下拉复用） |
| `fx/driver/ShellDriverInfoTableColumn.java` | 驱动身份列 `ACCESS -> AccessSVGGlyph` |
| `controller/connect/ShellAddConnectGuidController.java` + `resources/fxml/connect/shellAddConnectGuid.fxml` | 新增 Access 引导卡片（`userData="access"`，图标 `AccessSVGGlyph`），`toAdd` 分派 `ShellViewFactory.addAccessConnect` |
| `util/ShellViewFactory.java` | 新增 `addAccessConnect` / `updateAccessConnect` |
| `EasyShellApp.java` | `DBColumnFieldManager.registerInitializer(DBDialect.ACCESS, ShellAccessColumnUtil::init)` |
| `util/access/ShellAccessColumnUtil.java` | `init()` 注册 ACCESS 列类型能力（标准类型含 `DATETIME` 别名等）；`ShellJdbcColumnUtil` 清理 Access 污染仅注册 JDBC |
| `db/record/ShellRecordTargets.java` | `createRecord`/`createKey`/`createFilter` 支持 ACCESS（`AccessRecord`/`AccessRecordFilter`/`AccessRecordPrimaryKey`）；JDBC 仅保留 `JdbcRecord*` |
| `db/query/ShellQueryTargets.java` | 查询目标方言取 `client().getDialect()`（原硬编码 `DBDialect.JDBC`）；`scope(DBQueryResult)` 支持 ACCESS |
| `db/terminal/ShellTerminalTargets.java` | `JDBC -> ShellJdbcTerminalPane`；`ACCESS -> ShellAccessTerminalPane` |
| `db/data/adapter/ShellDataAdapters.java` | 原为 `of(ACCESS) == null`；现已注册 `AccessDataAdapter`（见文末「数据工作流接入」）；`prototypeOf(ACCESS) = ShellPrototype.ACCESS` |
| `jdbc/ShellJdbcClient.java` | 新增可覆写钩子 `shouldReturnGeneratedKeys(DBRecordInsertParam<?>)`（默认 `param != null && pk != null && pk.shouldReturnData()`），`insertRecord` 改用该钩子决定是否回填 `getGeneratedKeys`；`connManager`、`newConnManager/connConfig/scopeCatalog/scopeSchema/tableQualified` 调整为 `protected` 供子类覆写 |
| `trees/jdbc/root/ShellJdbcRootTreeItem.java` | 数据库根节点对 `ShellAccessClient` 使用 `AccessSVGGlyph`，其余沿用 `DatabaseSVGGlyph`；`createGroupNodes()` 对 `ShellAccessClient` 仅创建表/视图/查询/终端 4 个分组，隐藏索引/触发器/函数/过程分组 |
| `tabs/jdbc/home/ShellJdbcHomeTab.java` + `tabs/jdbc/ShellJdbcTabPane.java` | Access 连接的数据库主页标签页图标使用 `AccessSVGGlyph`（`setClient` 同步替换，通用 JDBC 仍用 `DatabaseSVGGlyph`） |
| `fx-base`：`fx-plus/src/main/resources/fx-svg/database/access.svg` | 重写为 `SVGLoader` 可解析的单色纯 `<path>`（圆角方块 + 反向绕向的负形镂空 “A”，1024×1024，无 `fill` 由主题前景色着色）。项目 `SVGLoader` 只读取 `<path d>` 的 `fill/stroke/opacity/stroke-width`，不支持渐变、`<defs>`、`<rect>`、`style`，原彩色渐变写法会被合并成黑色色块 |

### 1.5 Access 客户端（`src/main/java/cn/oyzh/easyshell/access/`）

| 文件 | 行数 | 职责 |
| --- | ---: | --- |
| `ShellAccessClient.java` | 3110 | `implements ShellBaseClient, DBClient`（不继承 `ShellJdbcClient`）；独立实现元数据/表/视图/列/索引/外键/记录 CRUD/SQL 执行与事务/只读拦截/有限 DDL |
| `ShellAccessConnManager.java` | 101 | 单文件连接初始化（存在校验/父目录创建/按需建库/`newDatabaseVersion`）、`isValid` 元数据探针识别 UCanAccess 已关闭的底层连接 |
| `ShellAccessConnConfig.java` | 85 | `filePath`/`createIfMissing`/`readOnly` 配置 |
| `ShellAccessHelper.java` | 293 | URL 构建（正斜杠路径、`;key=value` 追加）、环境解析与过滤、`createIfMissing` 读取、按扩展名补 `newDatabaseVersion`、`connectionUrl(config, created)` |

关键实现点：

- **作用域**：`supportCatalogs()/supportSchemas()=false`、`currentCatalog()/currentSchema()=null`、`connection(db,schema)` 恒取单连接、`scopeCatalog/scopeSchema=null`、`tableQualified` 仅引用表名、`applyScope` 清空作用域；忽略 `database/schema` 入参。
- **只读**：`ShellConnect.isReadonly()` 经配置进入客户端；`checkWritable()` 拦截 DDL/记录写/批量插入（`ShellException("Access connection is read-only")`）；`executeSql`/`executeSqlList` 用 `DBSqlParser + SqlAnalyzer.isQuery(item, SqlDatabase.ACCESS)` 逐句拦截非查询语句；`explainSql` 只读下仍允许。
- **连接失效恢复**：`ShellAccessConnManager.isValid` 依次检查 `isClosed()`、`isValid(timeout)`，再用 `getMetaData().getTables(null, null, "__easyshell_access_probe__", ["TABLE"])` 触发元数据访问，捕获任意异常返回 `false`，由 `DBConnManager` 重建。
- **生成主键**：UCanAccess 5.4.0 列元数据 `IS_AUTOINCREMENT` 恒 `NO`，`DBColumn.isAutoIncrement()` 为 `false`，父类 `pk.shouldReturnData()` 不成立；Access 客户端覆写 `shouldReturnGeneratedKeys(param)` 为 `pk.shouldReturnData() || pk.data()==null`，仍由驱动 `getGeneratedKeys()` 取回 COUNTER 自增值并 `setReturnData` 写入主键。
- **DDL 映射**（`ddlType`）：`COUNTER/AUTOINCREMENT → COUNTER`；`LONG/INTEGER/BIGINT/INT → LONG`；`SMALLINT/BYTE → SMALLINT`；`DOUBLE/FLOAT/REAL/SINGLE → DOUBLE`；`DECIMAL/NUMERIC(p,s)`（精度上限 28）；`TEXT/VARCHAR(n)`（1..255，否则 `MEMO`）；`MEMO/CLOB/LONGVARCHAR → MEMO`；`DATETIME/TIMESTAMP → DATETIME`；`DATE/TIME`；`BOOLEAN/YESNO/BIT → YESNO`；`BINARY/VARBINARY/BLOB+OLE`；未知类型回退 `TEXT(255)`。
- **建表**：`createTable` 支持列定义、`DEFAULT`、`NOT NULL`、单列/复合主键（`PRIMARY KEY (a, b)`）、`UNIQUE`、外键（`CONSTRAINT ... FOREIGN KEY (...) REFERENCES ... [(...)]` + `ON DELETE/UPDATE CASCADE|SET NULL|SET DEFAULT`）与索引（`CREATE [UNIQUE] INDEX ... ON ...`，主键/唯一索引后建）。**不支持 `CHECK`**：UCanAccess 仅在内存 HSQLDB 镜像中保存 CHECK，不会写回 Access 文件，关闭重开后丢失；设计页隐藏检查页签，`createTable/alertTable` 对非删除 CHECK 抛 `Access does not support: CHECK`，`selectChecks` 恒返回空。外键有效性使用专用 `isValidForeignKey`（不复用要求 `referencedDatabase` 非空的 `DBForeignKeyBase.isInvalid()`，避免 Access 单文件外键被静默丢弃）。
- **改表**：`alertTable` 支持新增列（`ALTER TABLE ... ADD COLUMN ...`，拒绝主键/自增列；表非空且 `NOT NULL` 无默认值时报 `"Access requires a DEFAULT value when adding NOT NULL column ... to a non-empty table"`）与重命名（`ALTER TABLE ... RENAME TO ...`）；列删除（非本次新建）/列修改/索引/CHECK/外键/触发器变更走整表重建（CHECK 明确拒绝）。空表允许新增 `NOT NULL` 无默认列。
- **其他 DDL/DML**：`clearTable/truncateTable → DELETE FROM`、`dropTable → DROP TABLE`、`dropIndex/dropIndexIfExists → unsupported`、`cloneTable → unsupported`、`showCreateIndex → 元数据定义`。视图/触发器/类型/序列/函数/过程/事件的全部创建、修改、删除、执行 SQL 入口均明确抛不支持异常；列表查询恒返回空列表。
- **EXPLAIN**：统一生成 `EXPLAIN PLAN FOR <sql>`（已带 `EXPLAIN PLAN` 前缀则原样执行），结果 `content` 回填原语句。

### 1.6 连接表单控件与 FXML

| 文件 | 说明 |
| --- | --- |
| `fx/access/AccessDatabaseFileField.java` | 继承 `ChooseTextField`；`initNode` 设为可编辑并绑定选择动作；`selectDatabaseFile()` 用 `FXChooserHelper.choose(..., new FileExtensionFilter("Access","*.accdb","*.mdb"), ...)` |
| `controller/connect/access/ShellAddAccessConnectController.java` | 新增连接：校验路径/扩展名、`testConnect`、构建 `ShellConnect`（默认 `createIfMissing=true`）、`insert`、驱动面板写入；`@StageAttribute(value = ..., modality = ...)` |
| `controller/connect/access/ShellUpdateAccessConnectController.java` | 编辑连接：回填、校验、`testConnect`、`replace` |
| `resources/fxml/connect/access/shellAddAccessConnect.fxml` / `shellUpdateAccessConnect.fxml` | 文件路径、名称、超时（默认 5）、只读、不存在时创建、环境参数（占位 `password=xxx`）、备注、驱动面板；无主机/端口/用户/密码/数据库/SSL/代理字段；操作按钮 `#testConnect`、`#add`/`#update` |

### 1.7 i18n（8 语言）

`i18n_en/zh_CN/zh_TW/de/fr_FR/it_IT/ja_JP/ko_KR.properties` 均新增 10 个 `shell.access.*` 键：`file`、`fileTip`、`openFileTitle`、`selectFile`、`fileNotExist`、`pathNotFile`、`invalidExtension`、`createIfMissing`、`connectTimeout`、`readOnly`（非 ASCII 以 `\uXXXX` 转义、LF）。`ShellI18nHelper` 新增 5 个访问方法：`shellAccessOpenFileTitle/SelectFile/FileNotExist/PathNotFile/InvalidExtension`。

### 1.8 测试代码

| 文件 | 行数 | 用例数 |
| --- | ---: | ---: |
| `src/test/java/cn/oyzh/easyshell/access/AccessClientIntegrationTest.java` | 920 | 21 |
| `src/test/java/cn/oyzh/easyshell/access/ShellAccessArchitectureTest.java` | 617 | 11 |

## 2. 测试矩阵与结果

### 2.1 运行方式与结果

由于既有 `ShellJdbcDriverCoreTest` 引用了不存在的 `JdbcDriverClassLoaderPool/ManagedDriverClassLoader`，`mvn -o -DskipTests test-compile` 全量编译测试源码会失败（既有问题，非本次引入）。本次采用定向编译与 JUnitCore 运行：

```bash
# 1) 主代码编译
mvn -o -q -DskipTests compile
# 2) 生成测试 classpath（正斜杠文本）
mvn -o -q dependency:build-classpath -Dmdep.outputFile=target/test-cp.txt -DincludeScope=test
sed 's/\\/\//g' target/test-cp.txt | tr -d '\r\n' > target/cp-fwd.txt
# 3) 定向编译两个测试类
javac -encoding UTF-8 -cp "target/classes;target/test-classes;$(cat target/test-cp.txt)" \
  -d target/test-classes \
  src/test/java/cn/oyzh/easyshell/access/AccessClientIntegrationTest.java \
  src/test/java/cn/oyzh/easyshell/access/ShellAccessArchitectureTest.java
# 4) 通过参数文件运行（含 -Dfile.encoding=UTF-8，classpath 顺序见 2.2）
java @target/access-all-args.txt > target/access-all.log 2>&1
```

结果（`RunAll` 包装调用 `JUnitCore.runClasses` 后 `System.exit` 避免 JavaFX 线程挂起）：

```
Tests run: 32, Failures: 0
```

（直接以 `JUnitCore` 为入口时日志末尾会输出 `OK (32 tests)`，但 JVM 不自动退出，需在外部观察日志后结束进程；最近一次运行已由包装入口确认退出码 0。）

### 2.2 关键环境注意点

- **classpath 顺序**：必须为 `target/test-classes;target/classes;<fx-plus jar>;...复用 target/cp-fwd.txt`。`fx-plus`（本地源码构建的自定义 `javafx.fxml.FXMLLoader`，支持 `TipAdapter` 的 `tipText` 属性与默认方法 setter 回退）必须排在官方 `javafx-fxml-27.0.1.jar` 之前，否则 FXML 加载报 `Property "tipText" does not exist`。取法：`FXPLUS=$(tr ';' '\n' < target/test-cp.txt | grep 'fx-plus-' | head -1 | sed 's/\\/\//g')`。
- **base-i18n 快照缺键**：本地已安装的 `base-i18n-1.0.5.jar` 快照缺少 `base.protocolType`、`shell.driver` 等较新键（`base-i18n` 是独立包，本次未修改）。FXML 真实加载测试用匿名 `ResourceBundle` 包装 `I18nResourceBundle.INSTANCE`：`handleGetObject` 捕获 `MissingResourceException` 回退返回 key，并覆写 `containsKey` 恒返回 `true`（因自定义 `FXMLLoader` 先检查 `containsKey`，原生实现会对不存在的键抛 `MissingResourceException`）。真实应用资源包含这些键时不受影响。
- **JavaFX 线程**：两个测试类在 `@BeforeClass` 调用 `JavaFxToolkitSupport.ensureStarted()`；架构测试的 FX 对象构建/断言通过 `Platform.runLater + CountDownLatch(30s)` 在 FX 线程执行。
- **进程退出**：`JUnitCore` 启动 JavaFX 后 JVM 不会自动退出，命令行运行需要重定向日志后由外部查看/结束；单方法探针工具 `RunMethod` 已加 `System.exit(...)`。

### 2.3 真库集成测试（`AccessClientIntegrationTest`，21 个）

真实创建 `.accdb`（V2010）/`.mdb`（V2003）文件，经 UCanAccess 驱动访问临时目录数据库。

| # | 用例 | 覆盖点 | 结果 |
| ---: | --- | --- | --- |
| 1 | `connectAndCreateAccdb` | 新建 `.accdb`、连接产品/版本、文件落盘 | PASS |
| 2 | `connectAndCreateMdb` | 新建 `.mdb`（V2003） | PASS |
| 3 | `connectExistingAndReopen` | 关闭后重新打开已有文件 | PASS |
| 4 | `missingFileWithoutCreateFails` | 缺失文件且不创建时报可读错误 | PASS |
| 5 | `invalidPathAndExtension` | 目录路径/非法扩展名拒绝 | PASS |
| 6 | `metadataTypesAndConstraints` | `COUNTER/TEXT/DECIMAL/YESNO/DATETIME/MEMO` 列、主键、唯一/普通索引、外键（CASCADE/NO ACTION）、`showCreateTable`、空对象列表、`isSupportFeature=false` | PASS |
| 7 | `createTableViaClientApi` | 参数化建表：类型映射、`DEFAULT`、`NOT NULL`、主键、注释忽略 | PASS |
| 8 | `createTableCompositePrimaryKeyAndCheck` | 复合主键 `PRIMARY KEY (a,b)`；CHECK 明确拒绝（不落库） | PASS |
| 9 | `alertTableAddColumnRenameAndUnsupported` | 加列（`DEFAULT` 生效）、重命名、非空表 `NOT NULL` 无默认报错、DROP/ALTER COLUMN 等明确不支持 | PASS |
| 10 | `dropAndClearTable` | `clearTable`/`truncateTable`（`DELETE FROM`）、`DROP TABLE` | PASS |
| 11 | `recordsCrudRoundTrip` | `insertRecord` 生成键回填、`selectRecord`、分页/过滤/计数、`updateRecord`/`deleteRecord`、大文本（>8K 含 emoji）/二进制/DECIMAL/DATE/BOOLEAN 往返、批量 | PASS |
| 12 | `executeSqlErrorsTransactionsAndExplain` | 多语句、失败语句逐条结果、DML 事务提交/回滚、DDL 隐式提交、`executeSingleSql`、`EXPLAIN PLAN FOR` | PASS |
| 13 | `readOnlyBlocksWritesButAllowsQueries` | 只读连接拦截 DDL/DML/记录写，允许 SELECT | PASS |
| 14 | `connectionReconnectAndUnsupportedOperations` | 驱动内部错误导致底层连接关闭后自动重建恢复；`dropIndex/cloneTable/view/trigger/type/sequence/function/procedure/event` 等明确不支持 | PASS |
| 15 | `createTableWithForeignKeysAndUnsupportedTrigger` | 客户端 `createTable` 生成外键并生效（插入不存在父键失败）、触发器不支持 | PASS |
| 16 | `alertTableEmptyTableAllowsNotNullWithoutDefault` | 空表允许新增 `NOT NULL` 无默认列 | PASS |
| 17 | `insertBatchAndScopeIgnoring` | 批量插入、`dbName/schema` 作用域被忽略、`tableSize` 返回表数量（1） | PASS |
| 18 | `constraintErrorsKeepConnectionUsable` | UNIQUE/CHECK/NOT NULL/缺表查询后连接仍可用且错误保留 `UCAExc` | PASS |
| 19 | `urlAndConfigAssembly` | `ShellAccessHelper` URL 拼接、环境解析/过滤、`newDatabaseVersion`、密码透传 | PASS |
| 20 | `explainAllowedAndExecuteSqlListOnReadOnly` | 只读下 EXPLAIN 允许、`executeSqlList` 写入被拦截 | PASS |
| 21 | `startCloseAndReopenIdempotent` | 重复 `start`/`close`、重新打开幂等 | PASS |

### 2.4 架构/UI 显隐/清单测试（`ShellAccessArchitectureTest`，11 个）

| # | 用例 | 覆盖点 | 结果 |
| ---: | --- | --- | --- |
| 1 | `testClientTypeRoutingAndDataAdapters` | `isAccessType`/非 `isJdbcType`、`ShellClientUtil.newClient` 返回 `ShellAccessClient`、`ShellDataAdapters.of(ACCESS)==null`、`prototypeOf(ACCESS)` | PASS |
| 2 | `testClientUsesDedicatedConnectionManagerAndConfig` | `getConnManager() instanceof ShellAccessConnManager`、`getConfig() instanceof ShellAccessConnConfig`、不继承 `ShellJdbcClient/ShellJdbcConnManager/ShellJdbcConnConfig` | PASS |
| 3 | `testBaseDialectAndUtilities` | `SqlDialects.parse` 多别名（含大小写/空格）、`AccessSqlDialect`、方括号标识符词汇、`SqlAnalyzer.isQuery`（SELECT 真，CREATE TABLE/INSERT 假）、`DBDialect.ACCESS` 属性、反引号 `wrap`、日期类型、引号转义 | PASS |
| 4 | `testDriverManifestEntryAndRegistry` | `drivers.json` `ucanaccess` 全字段、`SUPPORTED_TYPES` 含 ACCESS 且在 JDBC 前、注册表加载、`Microsoft Access` 标签、不出现在 `templates()`、`matchDrivers("jdbc:ucanaccess:///tmp/a.accdb")` 命中 | PASS |
| 5 | `testI18nKeysAcrossAllLocales` | 8 语言资源均含全部 `shell.access.*` 键；`zh_CN` 文案内容检查 | PASS |
| 6 | `testConnectionControllersAndFxmlResources` | 控制器注解/父类、文件控件包名、FXML 文本 `fx:id`/占位键/按钮/无密码与主机字段、XML 可解析、引导卡片、源码分派点、`ShellI18nHelper` 访问方法非空 | PASS |
| 7 | `testAccessGlyphAndConnectTreeColor` | `/fx-svg/database/access.svg` 为纯 `<path>` 且不含 `gradient`/`<defs`/`<rect`/`style=`（避免 `SVGLoader` 忽略样式致色块）；`ShellOsTypeComboBox.getGlyph("access") instanceof AccessSVGGlyph`、连接树节点附加色 `#A4373A`、文件控件 `initNode` 后可编辑 | PASS |
| 8 | `testFxmlResourcesLoadWithControllers` | 新增/编辑 FXML 真实加载，根节点与控制器非空（匿名 `ResourceBundle` 兼容本地旧版 base-i18n） | PASS |
| 9 | `testAccessTreeGroupsAndHiddenMenus` | 真实 Access 库 `ShellAccessTreeView` 仅 4 个分组（`ShellDBTablesTreeItem`/`ShellDBViewsTreeItem`/`ShellDBQueriesTreeItem`/`ShellAccessTerminalTreeItem`，无索引/触发器/函数/过程）；根节点图标为 `AccessSVGGlyph`；`ShellAccessTableTreeItem` 菜单 4 项（无设计/删除/清空/重命名/克隆等）且源码无对应词；`ShellAccessViewTreeItem` 菜单 4 项且 `recordReadonly()` 为 true；查询目标方言 ACCESS 且作用域取 `dbName`（连接名）；终端目标生成 `ShellAccessTerminalPane` 且 `getClient()==client` | PASS |
| 10 | `testRecordTargetsUseJdbcObjects` | Access 记录对象为 `AccessRecord`、主键 `AccessRecordPrimaryKey`、过滤器 `AccessRecordFilter`；MongoDB 返回 null（防误分派） | PASS |
| 11 | `testColumnInitializerRegistered` | `EasyShellApp` 注册 `ShellAccessColumnUtil::init` 的 `ACCESS` 能力，`init()` 可重复调用 | PASS |

### 2.5 矩阵覆盖对照

- 连接与文件矩阵：用例 1–5、14、21。
- 元数据矩阵：用例 6、15、17、18。
- DDL 矩阵：用例 7–10、15、16，以及 14 中不支持操作。
- 记录矩阵：用例 11、17、18。
- SQL 执行矩阵：用例 12、13、20。
- 错误与恢复矩阵：用例 14、18。
- 界面/架构/清单矩阵：架构用例 1–11。
- 反向验证：见第 4 节 5 项。

## 3. 真库实测发现与设计文档修正

实施中通过真库探针与测试发现以下与初版设计文档不一致处，已同步修正 `requirements-and-design.md`：

| 发现 | 初版设计描述 | 实测/实现 | 影响 |
| --- | --- | --- | --- |
| 自增属性元数据 | `COUNTER` 列 `IS_AUTOINCREMENT=YES` | UCanAccess 5.4.0 `getColumns` 的 `IS_AUTOINCREMENT` **恒为 `NO`**，`DBColumn.isAutoIncrement()` 为 `false`；`ORIGINAL_TYPE` 可给出 Access 原始类型 | 需在父类 `ShellJdbcClient` 新增 `shouldReturnGeneratedKeys(param)` 钩子，Access 客户端按「主键无数据即需回填」覆写；`getGeneratedKeys()` 实测连续插入依次返回 1、2 |
| 默认值回显 | `COLUMN_DEF` 恒 null | 数值默认值（如 `LONG DEFAULT 0`）可回显 `0`；其他类型默认值表现以驱动为准 | 文档改为「数值等默认值可回显，不可假设恒 null」；建表/加列测试按实际值断言 |
| 连接有效性 | `isValid` 正常 | 多自动编号列建表等驱动内部错误后，`isClosed()==false`、`isValid()==true`，但后续元数据/查询抛 `UCAExc:::5.4.0 connection exception: closed`；仅执行一次 `getMetaData().getTables(...)` 轻量探针才能识别 | `ShellAccessConnManager.isValid` 增加元数据探针并捕获异常返回 false |
| 外键有效性 | 复用 `DBForeignKeyBase.isInvalid()` | 该默认实现要求 `referencedDatabase` 非空，Access 单文件无引用库概念，导致客户端建表时外键被静默丢弃 | `ShellAccessClient` 增加专用 `isValidForeignKey`（校验名称、列、引用表、引用列，不要求 referencedDatabase）；`getImportedKeys` 实测返回 FK 名/列/引用表/列/规则（CASCADE=0、NO ACTION=3） |
| EXPLAIN 语法 | `EXPLAIN <sql>` | 需 `EXPLAIN PLAN FOR <sql>` | `explainSql` 统一补全 `EXPLAIN PLAN FOR`，结果 `content` 保留原语句 |
| `tableSize` 语义 | 测试原按行数/记录数预期 | `DBClient.tableSize(db,schema)` 默认返回 `selectTables(db,schema).size()`（**表数量**，SQLite 同样覆写为表计数） | 测试断言由 2 改为 1 并注明语义 |
| 加列 NOT NULL | 初版仅记录「非空表须 DEFAULT」 | 空表允许无默认；非空表无默认抛 `Access requires a DEFAULT value when adding NOT NULL column ... to a non-empty table` | `alertTable` 先查 `selectRecordCount`，按行数判定；补专门用例 |
| 复合主键 / CHECK | 初版单列主键；后续误将 CHECK 作为持久化能力 | 支持表级 `PRIMARY KEY (a, b)`；实测 CHECK 仅存于内存 HSQLDB 镜像，跨进程重开丢失 | `createTable` 支持复合主键并明确拒绝 CHECK；`isSupportFeature(CHECK)=false` 隐藏检查页签；`selectChecks` 恒空 |
| 重命名语法 | 初版未明确 | 实测 `ALTER TABLE \`old\` RENAME TO \`new\`` 可用 | `renameTable` 采用该语法 |
| 类型名映射 | 初版只列 Access 类型 | DDL 可用类型为 `COUNTER/LONG/SMALLINT/DOUBLE/DECIMAL/TEXT/MEMO/DATETIME/YESNO/BINARY/OLE` 等；`OLEOBJECT/LONGCHAR/LONGBINARY/IDENTITY(1,1)` 报类型不存在/语法错 | `ddlType` 按可用类型映射并做长度/精度约束（DECIMAL 精度上限 28、TEXT 长度 1..255 否则 MEMO） |
| `ASS` 与方言解析 | `parse` 识别常量拼写 | 原实现误写 `MICROSOFTSACCESS` | 修正为 `MICROSOFTACCESS` 并重新安装 base-common；架构测试覆盖 `" microsoft access "` |
| 图标渲染兼容 | 原 `access.svg` 为彩色渐变 + `<defs>`/`<rect>`/`style` 写法 | 项目 `SVGLoader` 仅读取 `<path>` 的 `d` 与 `fill/stroke/opacity/stroke-width` 属性，忽略渐变、`<defs>`、`<rect>`、`style`，导致合并成单一黑色色块 | 重写为 1024 网格单色纯 `<path>`（圆角方块 + 反向绕向负形镂空 “A”），经 `AccessSVGGlyph` 在 22/32/128px 快照验证清晰；架构用例 7 增加纯路径断言 |

## 4. 反向验证记录

对 5 处关键断言临时注入缺陷，确认测试**精确失败**（非误绿），恢复后重新编译并全绿（`OK (32 tests)`）：

| # | 注入缺陷 | 预期失败用例与实际结果 | 恢复 |
| ---: | --- | --- | --- |
| 1 | 注释 `ShellAccessClient.checkWritable()` 函数体 | `readOnlyBlocksWritesButAllowsQueries`、`explainAllowedAndExecuteSqlListOnReadOnly` 失败（`Tests run: 32, Failures: 2`，`expected java.lang.Exception to be thrown`） | 已恢复 |
| 2 | `ShellJdbcRootTreeItem.createGroupNodes()` 条件改为恒 true（全部分组） | `testAccessTreeGroupsAndHiddenMenus` 失败：`expected:<4> but was:<8>` | 已恢复 |
| 3 | `ShellAccessClient.shouldReturnGeneratedKeys` 恒返回 false | `recordsCrudRoundTrip` 失败：`generated key missing` | 已恢复 |
| 4 | `ShellJdbcDriverContext.SUPPORTED_TYPES` 移除 `"ACCESS"` | `testDriverManifestEntryAndRegistry` 失败（断言 line 228） | 已恢复 |
| 5 | `ShellAccessConnManager.isValid` 去掉元数据探针 | `connectionReconnectAndUnsupportedOperations` 失败：`UCAExc:::5.4.0 connection exception: closed [SQL: SELECT COUNT(*) FROM recov_t]` | 已恢复 |

恢复后均已重新执行 `mvn -o -q -DskipTests compile` 与完整 32 用例运行，`target/access-all.log` 为 `Tests run: 32, Failures: 0`（直接 `JUnitCore` 入口为 `OK (32 tests)`）。三个仓库 `git diff --check` 退出码均为 0（仅 LF/CRLF 工作区提示）。

## 5. 已知限制与后续建议

> 本节记录收尾阶段（2026-12-20 基线 `7cfcdd2f3`）的真实限制；剩余待完善项按优先级登记在 `docs/access/cleanup-checklist.md`。

1. **父类元数据对象方言**：`ShellJdbcClient.selectTables/selectColumns/selectIndexes/selectForeignKeys` 等构造的元数据对象仍可能带 `DBDialect.JDBC`（父类通用实现）；Access 路径的 DDL/SQL 生成由 `ShellAccessClient` 自身方言与引号处理，但若后续界面直接用对象自身方言格式化元数据 SQL，需要统一回填 `DBDialect.ACCESS`。
2. **复制连接**：连接树复制沿用通用连接复制逻辑，未针对 Access 单独定制提示/校验；复制出的连接类型仍为 Access，可正常打开与编辑。
3. **视图能力边界**：视图（Jet 保存查询）已通过 Jackcess 写回 `MSysObjects/MSysQueries` 支持设计/删除/重命名/克隆；简单单表查询视图原生可更新并可编辑记录，聚合/连接/计算列/子查询/DISTINCT/TOP 等复杂查询保持只读；UNION/CROSSTAB/参数查询仅支持浏览数据与定义，不做可更新解析。
4. **不支持对象与特性**：CHECK 约束恒不支持（UCanAccess 只存内存镜像不写回文件，`isSupportFeature(CHECK)=false`、设计页隐藏检查页签、`createTable/alertTable` 明确拒绝）；触发器/函数/过程/序列/事件/独立类型不存在（查询返回空、写入抛不支持异常）；受密码保护的 `.mdb/.accdb` 暂不支持；其余遗留改进项见 `docs/access/cleanup-checklist.md`。
5. **驱动环境**：本地驱动夹具必须位于 `~/.easyshell_dev/drivers/ucanaccess-remote-5.4.0/`（uber jar + `meta.json`）；缺失时测试应显式失败而非静默跳过。
6. **既有失败（非本次引入）**：`mvn -o test-compile` 全量编译失败于 `ShellJdbcDriverCoreTest` 引用不存在的 `JdbcDriverClassLoaderPool/ManagedDriverClassLoader`；本地已安装 `base-i18n-1.0.5.jar` 快照缺部分较新键，均已通过定向编译与测试包装规避，待对应上游模块修复/重新发布后可按常规 `mvn test` 运行。
7. **未做（范围外）**：Access 97 及更早格式、链接表、宏/模块/报表/窗体、加密安全边界、并发写隔离（Jackcess 直写、多连接互不感知隔离）；`ALTER TABLE ... ALTER COLUMN id COUNTER(n,n)` 等自增重置语法未在 UI 暴露。

## 6. 复现步骤（定向）

1. 确认 `base-common` 与 `fx-db` 已 `install`（见 1.1/1.2）。
2. 在 easyshell 根目录执行 `mvn -o -q -DskipTests compile`。
3. 按 2.1 生成 `target/test-cp.txt` / `target/cp-fwd.txt`，获取 `FXPLUS`。
4. 定向 `javac` 编译两个测试类；写 `target/access-all-args.txt`：

```
-Dfile.encoding=UTF-8
-cp "target/test-classes;target/classes;<FXPLUS>;<target/cp-fwd.txt 内容>"
org.junit.runner.JUnitCore
cn.oyzh.easyshell.access.AccessClientIntegrationTest
cn.oyzh.easyshell.access.ShellAccessArchitectureTest
```

5. 运行 `java @target/access-all-args.txt > target/access-all.log 2>&1`，检查日志末尾 `OK (32 tests)`（JVM 因 JavaFX 线程不自动退出，需外部结束进程）；或使用 `RunAll` 包装（`JUnitCore.runClasses(...)` + `System.exit`，classpath 需加 `target/probe`）得到 `Tests run: 32, Failures: 0` 与退出码 0。

（单方法调试可复用 `target/probe/RunMethod.java`，其已调用 `System.exit` 避免 JavaFX 线程挂起。）


---

## 架构纠正：Access 拆分为独立原生协议（2026-12-19）

> 原实现错误地把 Access 作为 `ShellJdbcClient`/`ShellJdbcTab*`/`ShellJdbcTree*` 的一个分支（与 `DBDialect.JDBC` 共用兼容栈）。按用户要求纠正为与 H2/SQLite 平级的原生协议；JDBC 兼容模式恢复为单纯的通用 JDBC 兼容协议。

### 变更清单

| 范围 | 变更 |
| --- | --- |
| 客户端 | `ShellAccessClient implements ShellBaseClient, DBClient`（不继承 `ShellJdbcClient`，删除 `newConnManager()/connConfig()` 钩子）；`ShellAccessConnConfig extends DBConnConfig` 自持 `url/filePath/createIfMissing/readOnly`；`ShellAccessConnManager extends DBConnManager` |
| 对象/结果 | 新增 `access/object/AccessRecord|AccessRecordProperty|AccessRecordPrimaryKey|AccessRecordFilter`、`access/query/AccessQueryResult|AccessExecuteResult` |
| 工具 | 新增 `util/access/ShellAccessColumnUtil|ShellAccessConditionUtil|ShellAccessDataUtil|ShellAccessNodeUtil|ShellAccessRecordUtil`；`ShellJdbcColumnUtil` 删除 `initAccess`、`EasyShellApp` 改注册 `ShellAccessColumnUtil::init` |
| UI | 新增 `tabs/access`（`ShellAccessTab`/`Controller`/`TabPane`/`home/ShellAccessHomeTab`+`Controller`）+ FXML；`trees/access`（`TreeView`/`TreeItem`/`root`/`table`/`view`/`terminal`）；`terminal/access`（`ShellAccessTerminalPane`/`Manager`）；`query/access`（`QueryEditor`/`Prompt*`/`Token*`/`QueryUtil`）；`access/ShellAccessLLMTools` + `resources/llm/access_tool.txt` |
| 分派 | `ShellTabPane -> ShellAccessTab.of`；`ShellQueryTargets` 新增 `ShellAccessRootTreeItem` 分支；`ShellRecordTargets` 拆分 `JDBC` 与 `ACCESS`（`AccessRecord*`）；`ShellTerminalTargets` 拆分并新增 `ShellAccessTerminalPane`；`ShellDBTerminalCompleteHandler` 新增 `case "access"` |
| JDBC 去污染 | `ShellJdbcClient` 移除 Access 分支；`ShellJdbcTabPane` 移除 `ShellAccessClient` 分支；`ShellJdbcHomeTab` 恢复 `DatabaseSVGGlyph`；`ShellJdbcRootTreeItem` 恢复固定 8 分组与 `ShellJdbcHelper.displayDatabase` |
| 测试 | `ShellAccessArchitectureTest` 断言原生类及不继承 `ShellJdbc*`；`AccessClientIntegrationTest` 改用 `AccessRecord/AccessRecordPrimaryKey/AccessExecuteResult`；重新运行 `Tests run: 32, Failures: 0` |
| 文档 | `requirements-and-design.md` 第 12 节记录纠正后架构 |

### 验证结果

- `mvn -o -q -DskipTests compile` 通过。
- 定向编译两个 Access 测试类通过；`RunAll` 输出 `Tests run: 32, Failures: 0`、退出码 0。

---

## 功能对齐：表/视图/索引设计器（2026-12-19）

> 用户指出原生接入后「表设计、新增视图等功能统统没有」。本轮按 H2/SQLite 标准把 Access 从「浏览 + 有限 DDL」对齐为完整设计器支持，覆盖上文「视图只读、无设计器、索引只读、数据工作流不提供」的旧结论（这些结论对 UCanAccess JDBC API 仍成立，已通过 Jackcess 直接读写 Jet 文件突破）。

### 变更清单

| 范围 | 变更 |
| --- | --- |
| 方言模型 | 新增 `access/object/AccessTable|AccessColumn|AccessIndex|AccessForeignKey|AccessCheck|AccessTrigger|AccessView`，实现 `ObjectCopier`/`ObjectComparator` |
| SQL 生成器 | 新增 `access/generator/AccessDdlUtil` + `table/AccessTableCreateSqlGenerator|AccessTableAlertSqlGenerator` + `view/AccessViewCreateSqlGenerator|AccessViewAlertSqlGenerator`；公共 `ShellTableTarget`/`ShellViewTarget` 加 `case ACCESS` |
| Jet 反射 | 新增 `access/jet/ShellAccessJetHelper`：驱动隔离 ClassLoader 反射 shaded Jackcess，MSysObjects/MSysQueries 直接读写视图，`parseSelectRows` 解析 SELECT，`invalidateRegistry` 清同 JVM 缓存，`methodForArg` 规避 `deleteRow` 重载桥接的反射类型不匹配 |
| 客户端 DDL | `ShellAccessClient`：`alertTable` 按 `rebuildRequired` 走 ALTER ADD COLUMN 或整表重建；仅索引/外键/唯一约束变更补齐列后重建；`RebuildConstraintNames` 换临时名避约束全局撞名；`dropIndex/dropIndexIfExists/cloneTable` 重建实现；`selectChecks` 恒空 + `isSupportFeature(CHECK)=false`（CHECK 不落库，明确拒绝并隐藏页签）；`runWithDetachedDependentViews` 在整表重建前经 Jackcess 快照摘除依赖查询并在完成后原样恢复（失败亦恢复并清理临时表），`releaseForJetWrite` 缓存驱动类加载器；`ShellDdlHelper.maxIdentifierLength(ACCESS)=60` |
| 视图 | `createView/alertView/renameView/cloneView/dropView` 走 Jet 写入；`selectViews` 合并 Jet 查询对象名；`selectView(full)` 用 Jet 原始定义；视图实测可执行 |
| 树与页签 | `ShellAccessRootTreeItem` 实现 `ShellIndexTarget`（5 分组）+ 数据操作菜单 + `ShellAccessViewFactory`；表/视图节点改父类完整菜单；`ShellAccessTabPane` 加表/视图/索引设计页打开与事件；`ShellTableTarget.supportTrigger()` 隐藏 triggerTab |
| 设计器 FXML | 新增 `tabs/access/table/shellAccessTableOptions.fxml|shellAccessTableColumnExtra.fxml` + 对应 Controller（表级「表说明」映射 Jet 表属性 `Description`，列级仅自增/默认值）；`ShellAccessJetHelper` 新增 `readTableDescriptions/writeTableDescription`，`selectTables/createTable/alertTable/dropIndex/cloneTable` 读写或保留说明 |

### 验证结果

- `mvn -o -q -DskipTests compile` 通过。
- 定向 javac 编译两个 Access 测试类通过（全量 `test-compile` 因陈旧测试引用已移除的 fx-db 类失败，属已知问题，按项目约定用 `-Dmaven.test.skip=true` + 单类编译规避）。
- 定向运行 `AccessClientIntegrationTest ShellAccessArchitectureTest` → `Tests run: 45, Failures: 0`（集成 33 + 架构 12）、退出码 0。
- 过程中关键 bug 均经真实失败→修复→全绿验证：视图定义丢 FROM（MSysQueries TABLE 行 Expression）、CHECK 重建撞名、视图改名 `deleteRow` 反射类型不匹配、索引变更静默忽略。

---

## 数据工作流接入（2026-12-19）

> 用户反馈：查询结果页点击「导出」无反应。根因是 Access 未注册数据工作流适配器与能力（`ShellDataAdapters.of(ACCESS)==null`、`ShellDataCapabilitiesRegistry` 无 ACCESS），且 `ShellQueryTargets` 的 Access 查询目标缺少 `.export(...)` 绑定，导出页 `exportOp` 为 null 时静默无操作。本节覆盖前文「数据导入导出/dump/运行 SQL 文件/传输入口不提供」的旧结论。

### 变更清单

| 范围 | 变更 |
| --- | --- |
| 适配器/注册表 | 新增 `db/data/adapter/AccessDataAdapter`；`ShellDataAdapters` 注册 ACCESS（`of(client)` 识别 `ShellAccessClient`）；`ShellDataCapabilitiesRegistry` 注册 ACCESS（表+视图、SQL 导出/导入格式） |
| 查询导出 | `ShellQueryTargets` Access 分支补 `.export(...)`：`AccessDataExportTable`（`query_result`、预选、查询结果列与记录）→ `ShellAccessViewFactory.exportData(client, null, 1, exportTable)` |
| DTO/文件写出 | 新增 `data/access/dto/AccessDataExportColumn|AccessDataExportTable`、`data/access/file/AccessDataFileWriter`（SQL 反引号 INSERT/字面量，csv/txt/json/xml/html/xls/xlsx 复用通用写入器，日期与字节规范化）、`data/access/AccessDataSqlUtil` |
| 处理器 | 新增 `AccessDataExportHandler`（查询结果直接写出 / 表视图分页读取）、`ShellAccessDataImportHandler`（公共读取器 + 类型规范化 INSERT + `insertBatch`）、`ShellAccessDataDumpHandler`（外键依赖排序的表结构/记录/索引/视图）、`ShellAccessDataRunSqlFileHandler`（`DBSqlParser` ACCESS 拆分 + INSERT 批量）、`ShellAccessDataTransportHandler`（Access 文件间表/索引/视图/记录传输） |
| 测试 | 新增 `AccessDataWorkflowIntegrationTest`（5 用例）；`ShellAccessArchitectureTest` 适配器断言改为已注册并反射校验查询目标 `exportOp` 非空；`ShellDataExportWrapSelectedTest` 加 `accessWrapKeepsSelected` |

### 验证结果

- `mvn -o -q -DskipTests compile`、`mvn -o -q -DskipTests test-compile` 通过。
- 定向运行 `AccessClientIntegrationTest`（33）+ `ShellAccessArchitectureTest`（12）+ `AccessDataWorkflowIntegrationTest`（5）+ `ShellDataExportWrapSelectedTest`（5）→ `Tests run: 55, Failures: 0`。
- 反向验证：临时移除 Access 查询目标 `.export(...)` 绑定 → `testAccessTreeGroupsAndHiddenMenus` 精确失败 `AssertionError: Access 查询目标必须绑定导出操作`；恢复后全绿。
- 踩坑：查询导出测试需在 `wrapExportTable` 之后设置公共导出对象的 `filePath`（模拟用户在导出页选文件）；否则 `setExtension` 监听器会把路径重置为桌面默认路径（曾误写 Desktop/query_result.csv，已清理）。

---

## 运行 Access SQL 文件异常修复（2026-12-20）

> 用户运行 `test.mdb_full.sql` 报错：超长历史外键约束名（`index name is longer than max length of 64`）、`CREATE VIEW` 走 UCanAccess JDBC 报 `Feature not supported`、带单引号列名 `` `'ACTIVE'` `` 触发 `unexpected token: [`。

### 根因与修复

| 问题 | 根因 | 修复 |
| --- | --- | --- |
| 外键约束名超 64 字符 | 历史整表重建残留 `__easyshell_new_<hex>` 临时标记，转储/旧 SQL 文件原样输出，UCanAccess 建表时校验索引名上限 64 | `AccessDdlUtil.normalizeConstraintName` 剥离历史临时标记并截断（超长时加稳定 hash 后缀）；`foreignKeyDefinition`/`uniqueConstraintDefinition` 与转储输出统一规整；`AccessSqlUtil.normalizeStatement` 在运行 SQL 时对 >64 的约束/索引名兜底规整 |
| `CREATE VIEW` 失败 | UCanAccess JDBC 不支持视图 DDL（Access 视图是 Jet 保存查询） | `ShellAccessClient.executeSql` 识别 `CREATE [OR REPLACE] VIEW` / `DROP VIEW [IF EXISTS]`，释放 JDBC 连接后走 `createView`/`dropView`（Jackcess 写 MSysQueries），其余语句递归走原路径；`executeSqlList` 含视图语句时逐条分流 |
| 带单引号列名解析失败 | HSQLDB 在反引号标识符内把 `'` 当字符串边界 | `AccessSqlUtil.normalizeStatement` 扫描 SQL（跳过字符串字面量）将反引号标识符内单引号安全化（`'ACTIVE'` → `ACTIVE`），转储输出同步规整，批量 INSERT 经 `executeSqlList` 同样规整 |
| 5.4.0 视图写后不可见（macOS） | `DBReferenceSingleton` 注册表键改为 `File.getCanonicalPath()`，与 `toAbsolutePath().normalize()` 在 `/var -> /private/var` 不一致，缓存清理未命中 | `ShellAccessJetHelper.invalidateRegistry` 双方均按规范路径比较 |

### 验证结果

- `mvn -o -q -Dtest=AccessClientIntegrationTest,AccessDataWorkflowIntegrationTest,ShellAccessArchitectureTest,ShellDataExportWrapSelectedTest test` → `34 + 7 + 12 + 5 = 58` 用例全绿。
- 新增回归：`AccessClientIntegrationTest#executeSqlSupportsCreateAndDropView`、`AccessDataWorkflowIntegrationTest#runLegacyDumpFileWithLongConstraintQuotedColumnAndView`、`#dumpNormalizesLegacyNamesAndRestoresViews`。
- 精确反向验证：关闭 `normalizeConstraintName` → 回归精确报 `index name is longer than max length of 64: OBJECT_TEST_DEPT_LOOKUP__EASYSHELL_NEW_...`；关闭视图分流 → 精确报 `SQLFeatureNotSupportedException: Feature not supported [SQL: CREATE VIEW ...]`；关闭标识符规整 → 历史文件用例失败；恢复后全绿。
- 对用户原始 `/Users/oyzh/Desktop/test.mdb_full.sql` 在新建 `.mdb`/`.accdb` 上实测：无异常消息，7 表（含 2 个 `__easyshell_new_*` 表）+ 2 视图（`v1`、`v1_clone_f97ce`）恢复，`object_test` 4 行、`complex_types` 3 行、`v1` 3 行可查；`` `'ACTIVE'` `` 列按安全标识符 `ACTIVE` 恢复。

### 记录页偶发连接为空修复（2026-12-20）

> 用户打开真实 `test.mdb` 的 `object_test` 记录页偶发报 `NullPointerException: Cannot invoke "java.sql.Connection.getMetaData()" because "connection" is null`（栈：`ShellDBRecordTabController.doReload` → `ShellAccessClient.selectColumns`）。

- 根因：`ShellAccessClient.getConnManager()` 非同步且先 `this.connManager = new ShellAccessConnManager()` 再 `setConfig(...)`。设计页/视图写/整表重建调用 `releaseForJetWrite()` 或并发加载记录页时，另一线程可在配置写入前看到非空但 `config == null` 的管理器；`DBConnManager.connection()` 在 `config == null` 时返回 `null`，`selectColumns` 随即 NPE。
- 修复：`connManager` 改 `volatile`；`getConnManager()` 改 `synchronized`，通过受保护工厂 `createConnManager()` 构造并先完成 `setConfig` 再赋值发布；`releaseForJetWrite()` 改 `synchronized`；`connection(database, schema)` 对空连接抛出明确 `ShellException("Access connection is unavailable")` 而非让 NPE 穿透。
- 真实文件核对：用 Jackcess 与 UCanAccess 元数据读取 `/Users/oyzh/Desktop/测试/access/test.mdb` 的 `object_test`，物理列名均为 `ACTIVE`；历史 dump 的 `` `'ACTIVE'` `` 是导出层多包单引号，`normalizeStatement` 规整回 `ACTIVE` 与真实结构一致。
- 回归：`AccessClientIntegrationTest#concurrentGetConnManagerWaitsForConfiguration`（在 `setConfig` 中阻塞首线程，验证并发线程拿到的一定是已配置管理器）；反向验证（临时去掉同步并恢复先发布后配置）精确失败 `AssertionError: getConnManager 返回了尚未完成配置的管理器`，恢复后定向 4 个测试类 `35+7+12+5=59` 全绿。

### 转储 SQL 文件重复运行修复（2026-12-20）

> 用户运行 `test.mdb_full.sql` 报大量 `object name already exists`、`unique constraint or index violation`、`duplicate index name` 与 `Restore Access auto commit failed: UndeclaredThrowableException`。复现确认：同一 SQL 文件在全新库上零异常，报错均来自在**已有同名对象的库**上运行；Access 转储此前未像 MySQL/PostgreSQL 等输出 DROP 语句。

- `ShellAccessDataDumpHandler`：完整库转储开头输出 `DROP VIEW IF EXISTS`（全部视图）与按外键依赖逆序的 `DROP TABLE IF EXISTS`（先删子表）；单表转储在建表前输出 `DROP TABLE IF EXISTS`，使转储脚本可重复恢复。
- `DROP TABLE IF EXISTS` 适配：
  - UCanAccess 的 `DROP TABLE IF EXISTS` 只移除 HSQLDB 镜像、不更新 Jet 底层表清单，同连接随后重建同名表会报 `object name already exists`；`AccessSqlUtil.parseDropTable` 解析后，表不存在时空操作成功，存在时改写为普通 `DROP TABLE`（`ShellAccessClient.executeSql`）。
  - UCanAccess 删除带外键表后不清理 Jet `MSysRelationships` 行（历史重建遗留的关系名与约束名不一致时尤甚），随后删除被引用表会报 `Reference to missing table ... (Index=.rB)`；新增 `ShellAccessJetHelper.detachTableRelationships`，在 `DROP TABLE IF EXISTS` 前释放连接并按 `szObject` 删除待删表自身的关系行（仅作用于显式 `DROP TABLE IF EXISTS`，不影响整表重建内部普通 `DROP TABLE` 的 UCanAccess 状态）。
- `restoreAutoCommit`：会话因前序 SQL 失败关闭后经代理抛出的 `UndeclaredThrowableException` 降为 debug 日志，不再输出 `Restore Access auto commit failed` 警告；原始 SQL 错误保持不变。
- 验证：新增 `AccessDataWorkflowIntegrationTest#dumpSqlFileCanBeRerunOnExistingDatabase`（含外键/视图的库转储，先恢复并篡改数据，再重复恢复覆盖为源库数据且零异常）、`AccessClientIntegrationTest#detachTableRelationshipsRemovesChildForeignKeyRelation`。反向验证：临时关闭 `DROP TABLE IF EXISTS` 改写 → 二次恢复精确失败 `object name already exists: RR_PARENT`；临时跳过关系行匹配 → 精确失败 `应移除 rd_child 的外键关系行 expected:<1> but was:<0>`。定向 4 个测试类 `36+8+12+5=61` 全绿。
- 对真实 `/Users/oyzh/Desktop/测试/access/test.mdb` 的副本生成新转储并实测：运行到全新库与运行到原库副本均仅 `Run SQL File Starting` / `Run SQL File Finished`，零异常；恢复后计数 `dept_lookup=2`、`object_test=4`、`complex_types=3`、`v1=3`、`v1_clone_f97ce=3`。桌面旧 `test.mdb_full.sql`（01:21 生成）尚无 DROP 语句，需重新转储或改在空库运行。

## 收尾健壮性修复（2026-12-20）

> 对应 `docs/access/cleanup-checklist.md` B1–B5、C2。

- **删表关系清理（B1）**：`executeSql` 的 `DROP TABLE IF EXISTS` 清理重构为 `ShellAccessClient#detachTableRelationshipsBeforeDrop`；因实测普通 `DROP TABLE` 已由 UCanAccess 清理关系行、且提前清理在删表失败时会破坏元数据，`dropTable` 保持直接执行仅补注释。新增 `AccessClientIntegrationTest#dropTableClearsJetRelationshipsBeforeDroppingParent`。
- **单表转储依赖视图（B2）**：`ShellAccessClient#dependentViewNames` 供单表转储与整表重建共用；`AccessDataDumpHandler.dumpTable` 先逆序 `DROP VIEW IF EXISTS` 依赖视图（含间接），恢复后正序重建。新增 `AccessDataWorkflowIntegrationTest#singleTableDumpDropsAndRestoresDependentViews`，反向验证精确失败。
- **损坏/复杂视图导航（B3）**：`ShellAccessTabPane.openViewRecord` 列元数据读取异常时降级 `openViewDesign`。新增 `ui/access/ShellAccessBrokenViewNavigationTest`，反向验证 `expected:<broken_view> but was:<null>`。
- **传输视图 `createDefinition` 回退（B4）**：`AccessDataTransportHandler.transportView` 复用 `AccessSqlUtil.parseCreateView` 提取 SELECT 主体。新增 `AccessDataWorkflowIntegrationTest#transportViewAcceptsCreateDefinitionOnlyFallback`，反向验证精确失败。
- **密码保护文件（B5）**：确认范围外，不改连接表单；§3.2 与 §5 已明确列出。
- **文档口径（C2）**：`requirements-and-design.md` §3.2 与 §5 第 7 条对齐（已实现的设计器/视图 CRUD 划出非目标），§13.2 补「复杂视图解析边界」。
- **主页信息补充（C1）**：`shellAccessHomeTab.fxml` 新增文件格式/文件大小/修改时间（`ShellAccessHelper.fileFormat`、`NumberUtil.formatSize`、`DateHelper.formatDateTime`），8 语言资源包新增 `shell.access.fileFormat/fileSize/modifiedTime`。新增 `ui/access/ShellAccessHomeTabInfoTest` 与 `ShellAccessArchitectureTest#testHomeTabInfoFields`；反向验证置空格式精确失败 `expected:<[ACE (.accdb)]> but was:<[]>`。
- **验证**：定向 7 类 `37+10+13+5+6+1+1=73` 全绿（`AccessClientIntegrationTest`、`AccessDataWorkflowIntegrationTest`、`ShellAccessArchitectureTest`、`ShellDataExportWrapSelectedTest`、`DataAdapterDefaultScopeTest`、`ShellAccessBrokenViewNavigationTest`、`ShellAccessHomeTabInfoTest`）。
