# easyshell 项目长期记忆

## 协作约定（必须遵守）

- **不要跑全量测试**：easyshell 全量 `mvn test` 会卡住（2026-12-08 实测 18 分钟无输出被终止）。改动后只跑**定向回归**：用 `mvn -o -Dtest=A,B,C test`（逗号分隔，不能用 `+`）点名受影响的测试类，或按包/关键字圈一小撮；需要跑某个用例时再单独点它。
- **提交必须显式授权**：除非用户在当前消息中明确要求「提交 / commit / 推送」，否则**不得自行执行 `git commit`、`git push`、`git tag` 等写操作**。改动完成后只做汇报与自查（`git status` / `git diff` 只读），把提交决定权留给用户。涉及 fx-base 等关联仓库同理。
- 涉及多仓库改动时，先说明每个仓库的改动点，等用户确认后再分别提交。
- **工作日志（`.workbuddy/memory/*.md`）随对应仓库本次代码改动一起提交**，不要长期留一个孤立的记忆文件改动让用户单独提交；日志按天追加、提交前先写完。当前 easyshell 的日志纳入 easyshell 仓库提交。
- **重构时不删旧代码，改为整段注释保留**（项目既有约定，`trees/` 下已有 138+ 个全注释文件）：替换实现时把原文以 `//` 前缀保留在原位，并加一行说明「已由谁取代、待清理」，等测试稳定后再统一清理。整段注释的空 Java 文件可以正常编译（空编译单元）。
- 副作用：任何「源码不得包含某声明」的架构守卫必须先剥离注释（块注释 + `^\s*//` 行注释 + 行尾 `//`），否则注释掉的旧代码会被误判成重复声明。参考 `ShellTreeArchitectureTest#stripComments`。

## 技术背景速查

- 数据库方言客户端共 9 个：MySQL、MariaDB、PostgreSQL、Oracle、SQL Server、DB2、H2、SQLite、达梦（Dameng），统一继承 fx-base `fx-db` 的 `DBClient`。
- 契约入口（`createFunction(DBFunctionCreateParam)` 等）必须按「方法名 + 形参类型」精确覆写；便捷重载不能替代契约实现，不支持时须显式抛 `ShellException`，禁止留空实现。
- 模板方法（`dropViewIfExists` / `dropEventIfExists`）必须先 `select` 真实对象再删除，禁止把基类对象透传给方言强转。
- 驱动目录：测试态 `~/.easyshell_dev/drivers`，生产态 `~/.easyshell/drivers`，子目录名形如 `h2-2.5-or-later-remote-2.5.252`，内含 jar 与 `meta.json`。
- 测试类若依赖 `ShellJdbcDriverContext` 的静态初始化，必须在**每个**测试类各自的 `static` 块中 `Class.forName`，否则「单独跑失败、全量跑通过」。
- 审计脚本：`tools/dbclient-param-audit.py`（`--silent-entries` 检查契约空实现被便捷重载掩盖）。
- **改了 base-common 必须 `mvn -o -pl base-common install -DskipTests`**（在 `base` 仓库根执行），否则 easyshell 编译/运行仍用本地仓库里的旧类，表现为「代码改了但行为没变」。
- 协议清单（`drivers.json` 的 `protocols` 段）`maven` 带 `{version}` 占位（JDBC 的 maven 不带版本）：`pom` 模式解析前必须先替换，且子模块 POM 缺 `<version>` 时 `project.version` 要回落到 POM 自身坐标版本，否则 `${project.version}` 管版本的依赖（jaxb 链）解析失败。
- 数据工作流（导入/导出/传输/转储/运行文件）的测试必须走 UI 入口：`ShellDataAdapters.of(client)` → `apply*Handler` → `doAction()`，并断言真实 catalog 与真实文件；直连处理器会漏掉适配器的参数回填问题。- 判断「转储是否需要补某对象族」前，先确认该方言的 `showCreateTable` 是否已包含它：PostgreSQL、SQL Server 末尾已拼 `CREATE INDEX`（补会写出重复语句）；达梦、Oracle、DB2 走数据字典重建 DDL，必须补索引/CHECK 步骤。
- 传输对象 map 必须按页面 `collectObjects()` 那样一次给全七类对象族（未勾选给空列表），并断言反向护栏（只勾 A 时 B 不能出现在目标）。
- 已知环境遗留：`fx-plus:1.3.8` 依赖的 `cn.oyzh.common.xml.XMLReader` 在 `base-common:1.0.5` 中缺失，导致 11 个架构/FXML 测试失败，与业务改动无关。
- **SQL Server 没有「会话级默认模式」，连接层切不了**：mssql-jdbc 的 `SQLServerConnection#setSchema` 是空实现（只 `addWarning`），`getSchema()` 走 `SELECT SCHEMA_NAME()` 恒返回登录默认模式 `dbo`；T-SQL 也无 `SET SCHEMA`（DB2 才有），`DEFAULT_SCHEMA` 是数据库主体属性而非会话状态。因此模式限定只能在语句层做（`ShellDdlHelper.qualifySchema`）。已落地：`DBDialect.SQLSERVER` 的 `connectionScope` 由 `DATABASE_SCHEMA` 降为 `DATABASE`（`scopeLevel` 仍 `SCHEMA`），`ShellSqlServerConnManager#connection(String)` 覆盖已整段注释（该单参语义是库名，不能当模式名），`DBClient#newConnection` 的 `DATABASE`/`DATABASE_SCHEMA` 分支改走 `newConnection`（原来返回缓存连接）。注意副作用：SQL Server 的 `database` 入参现在是真库名，把模式名塞进 `database` 位（旧代码靠 `scopeKey` 单边为空时同键碰撞才「碰巧能用」）会直接报 `Cannot open database`。
- **终端 `use` 必须只写一个维度**：`DBUseTerminalCommandHandler` 曾把同一名称同时写进 `setSchema` 与 `setDbName`，模式级方言（SQL Server/PG）随后会拿模式名当库名，`show tables` 直接报 `Cannot open database`（旧 `scopeKey` 同键碰撞掩盖了它，去歧义后暴露）。现由 `DBTerminalUtil#resolveScope` 按真实对象判定：命中库列表→库、命中模式列表→模式、两表皆空才退回方言 `scopeLevel()`；切库时用 `DBClient#defaultSchema(db)`（SQL Server 用连接的 `getSchema()`，即 `SELECT SCHEMA_NAME()`）恢复会话默认模式，切模式时不动库。
- **终端作用域必须取节点自身维度**：`ShellTerminalTargets#scope()` 不能直接取 `item.dbName()`——模式节点没有库维度，沿父链会拿到所属库名，把库名写进 `schema` 字段（提示符看起来「没有模式」，`qualifySchema` 也按库名补模式）。正确做法是 `item.schema()` 优先、否则 `item.dbName()`；库与模式分层的方言（SQL Server/PG）另由 `ShellTerminalTarget#database()` 提供库维度，SQL Server 终端 `init(client, database, schema)` 两者都记。造树节点做单测时子节点要加到 `unfilteredChildren()`（`getChildren()` 是 filtered 只读视图）。
- `DBConnManager#scopeKey` 已修：分隔符改为始终保留（`blankToDefault(db,"") + SEP + blankToDefault(schema,"")`）。旧实现单边为空时直接用该名称做键，导致 `(db, null)` 与 `(null, db)` 同键——把模式名误填进库名位置时会静默复用另一侧连接（SQL Server 降级为按库划分后这层巧合失效，才暴露出多处 `Param(schema, schema, obj)` 写法）。现在只剩 PostgreSQL 走 `scopeConnections`，键已无歧义。
- **生成列（虚拟列）必须三层一起对齐，缺一层就会出现「保存被拦 / DDL 写坏」**：①元数据读取要把表达式写进 `generatedExpression`（`DBColumn#isInvalid()` 要求生成列必须有表达式，否则表设计页保存被拦，提示为「列「X」配置不完整」）；②设计页额外面板要有「字段类型(普通列/生成列)+表达式+存储方式」控件，并把默认值/自增/时间戳按互斥隐藏；③建表/改表生成器要输出 `GENERATED ALWAYS AS (...) STORED|VIRTUAL` 且**不能**把表达式当 `DEFAULT`。PostgreSQL 的读取口：`pg_attribute.attgenerated`（`s`=STORED、`v`=VIRTUAL，18 起才有 v）+ `pg_attrdef` 表达式（`pg_get_expr`）；`INFORMATION_SCHEMA.COLUMNS.GENERATION_EXPRESSION` 用于查询结果补元数据。PG 的 ALTER 限制：`SET EXPRESSION AS (...)` 只能改**已是生成列**的表达式（17 起，可保留索引与注释），普通列↔生成列互转和 STORED↔VIRTUAL 只能 `DROP COLUMN ..., ADD COLUMN ...`（重建后要补 `COMMENT ON COLUMN`）。
- **PG 的 `"char"` 必须单独归一，不能靠 `setType` 的 uppercase**：`pg_type.typname=char`（typlen=1、typcategory=Z）是**内部单字节类型**，与 `bpchar`（`char(n)`）不是一回事。`FORMAT_TYPE` 对它输出带引号的 `"char"`，`DBColumn#setType` 会统一大写 → 界面出现 `"CHAR"`（既不在 PG 字段类型候选列表里，引号也不该展示）。表/视图列解析（`ShellPostgresqlClient#parseColumnType`）归一为 `CHARACTER` + `size=1`；查询结果列元数据（JDBC `getColumnTypeName` 返回不带引号的 `char`）在 `ShellPostgresqlHelper#normalizeColumnType` 里同样映射为 `CHARACTER`（`bpchar` 仍映射 `CHAR`）。回归：`PostgresqlColumnTypeParseTest`、`PostgresqlInternalCharTypeIntegrationTest`。

## easyshell 界面文案约定

- **表设计页校验提示必须带具体对象名称**：九种方言的表设计页共用 `ShellDBInvalidUtil`（`invalidColumn/Index/ForeignKey/Trigger/Check`，参数为对象 + 设计页列表），由它拼名称、名称缺失时退回行号；文案在 `ShellI18nHelper.invalidColumn(String)` 等 5 个带参方法 + `unnamedRow(int)`。不要退回无参数的 `I18nHelper.invalidXxx()`（守卫测试 `TableDesignInvalidMessageArchitectureTest` 会失败）。
- easyshell 侧带参文案用 `%1$s` + `ShellI18nHelper.text(key, args)`（`String.format`），资源在 `src/main/resources/i18n_*.properties`：**latin-1 + `\uXXXX`、8 种语言键集合必须一致、占位符必须一致**（`I18nResourceIntegrityTest` 会校验）。措辞要覆盖方言差异，例如索引不能写「类型」（DB2 只要求名称+字段，H2/SQLite 要求名称+创建定义）。

## base-i18n 文案约定（跨仓库，base 仓库）

- 业务模块**不得硬编码中英文文案**，所有 i18n 资源在 `base` 仓库 `base-i18n` 模块声明：**单字 → `base_i18n_*.properties`，组合词/短语 → `base_compound_*.properties`**；通过 `I18nHelper` 的常量 + 方法暴露。
- 组合键由 `I18nResourceBundle.compoundKey()` 拼接：`"base.compound." + 各 key 去掉 "base." 前缀后用 '.' 连接`。注意 `canNot` 是**驼峰**（`base.compound.canNot.write`），不是 `can.not`。
- 带参文案用 `{0}`/`{1}` 占位，走 `I18nHelper.withArgs(key, args...)`（内部 `String.replace`，不要用 `StringUtil.replace`）。
- 资源文件为 **latin-1 + `\uXXXX` 转义、CRLF**，8 种语言（zh_CN / zh_TW / en / ja_JP / ko_KR / de / fr_FR / it_IT）**键集合必须完全一致**。
- 改完 base-i18n 必须 `mvn -o -pl base-i18n install -DskipTests` 装到本地仓库，fx-base 才能编译到新文案。
- `FileChooserUtil` 里 `userDirectory("Desktop", "桌面")` 的中文是 Windows 本地化**真实目录名兜底**，不是 UI 文案，不要国际化。

## 协议类库外置约定（easyshell pom）

- 非 JDBC 协议（redis/valkey/smb/s3/http/webdav/serial/telnet/rsh/rlogin/ftp）的客户端类库在 `pom.xml` 里一律 **`<scope>provided</scope>`**，并在 `spring-boot-maven-plugin` 的 `<excludes>` 里再显式列一遍；新增这类依赖时三处一起改：pom provided、包装 excludes、`drivers.json` 的 `protocols.<id>.libraries`。
- 清单 `libraries` 里主制品与驱动同版本时写 `{version}`；版本线与驱动无关的库（如 `org.brotli:dec:0.1.2`）写死版本。
- 连接前校验（`ShellProtocolDriverGuard#verifyBeforeConnect`）对 `MISSING` 的判定带**类路径逃生通道**：`classpathAvailable` 用清单 `driverClass` 试加载，成功就放行（开发态 IDE 把 provided 放进运行类路径 / 临时仍打包类库的构建），失败才弹窗并打开安装页。
- 发行包**还没有**把驱动目录里的 jar 送进类加载器的机制（装完同一进程仍加载不到），这条限制在 `docs/protocol-driver-abstraction.md` §6 有两条候选方案，别以为「装完就能连」。
- `mongodb-driver-sync` / `bson` / `nashorn-core` 仍随包（经 `base-mongodb` 传递，且 `ShellLLMTools` 引用 Mongo 类型），外置要连 `base-mongodb` 一起处理。
