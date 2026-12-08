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
- **字段类型名保留数据库原始写法，`DBColumn#setType` 不做大小写归一**（fx-db，2026-12-08 撤销了原先的 `toUpperCase`）：PG 的 `FORMAT_TYPE` 输出小写（`integer`、`character varying`、带引号的 `"char"`），SQL Server/MySQL 也是小写（`bigint`、`tinyint`）。大写化会把引用标识符改坏——`"char"` 变 `"CHAR"`，而 PG 里 `SELECT 'a'::"CHAR"` 直接报 `type "CHAR" does not exist`（`"char"` 才是真实类型：`pg_type.oid=18`、typlen=1、typcategory=Z 内部单字节类型，系统目录自用）。类型比较统一靠 `DBColumnFieldManager#matchesType`（`equalsAnyIgnoreCase`，name/alias），`DBFiledTypeComboBox#select` 会 `toUpperCase()` 后匹配候选项，因此小写值不影响下拉选中。`ShellPostgresqlHelper#normalizeColumnType` 只保留别名映射（`int4`→`INTEGER` 等），未收录类型按原样返回。回归：`PostgresqlColumnTypeParseTest`、`PostgresqlInternalCharTypeIntegrationTest`；改过断言的：`Db2DdlSyntaxTest`、`SqlServerIntegrationTest`、`MysqlComplexDataIntegrationTest`、`MariadbComplexDataIntegrationTest`。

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

- 非 JDBC 协议（mongodb/redis/valkey/smb/s3/http/webdav/serial/telnet/rsh/rlogin/ftp）的客户端类库在 `pom.xml` 里**保持 `compile`（缺省）作用域**，并在 `spring-boot-maven-plugin` 的 `<excludes>` 里逐个列出来；新增这类依赖时三处一起改：pom 依赖（不要写 provided）、包装 excludes、`drivers.json` 的 `protocols.<id>.libraries`。**不要改回 provided**：provided 不进开发态运行类路径，而 JDK 9+ 的 `AppClassLoader` 不可追加（JDK 21+ 动态 agent 默认禁），IDE 直跑会直接 `NoClassDefFoundError`，等于开发环境没法验证。发行包不带它们靠 excludes（含纯协议传递依赖），最终 `BOOT-INF/lib` 108 个。守卫：`ProtocolLibraryClasspathTest`（清单主制品 ⇒ pom 非 provided；主制品与全部 `libraries` ⇒ excludes 命中）。JDBC 驱动仍保持 provided（靠 `Class.forName(name,true,loader)` 指定加载器，不占应用类路径）。
- 排除纯协议传递依赖前先看「发行包里有没有别的使用者」：gson（tm4java）、kotlin-stdlib（fx-tty/pty4j）、jackson（langchain4j/curator）、error_prone_annotations、httpclient/httpcore/commons-logging（Gist 同步）必须保留；可剪掉的包括 commons-pool2、redis-authx-core、org.json、okio-jvm、simple-xml-safe、snappy-java、asn-one、mbassador、jaxb 整链（注意 txw2 的 groupId 是 `org.glassfish.jaxb`，不是 `com.sun.xml.txw2`）、checker-qual。判断方法：把发行包所有 jar 的 class 字节拼起来搜包路径，只有协议自身引用才可剪。剪完必须把对应坐标补进 `drivers.json` 的 `libraries`（declared 模式）或确认 pom 模式能解析出来，否则装完驱动缺类。
- 清单 `libraries` 里主制品与驱动同版本时写 `{version}`；版本线与驱动无关的库（如 `org.brotli:dec:0.1.2`）写死版本。
- 连接前校验（`ShellProtocolDriverGuard#verifyBeforeConnect`）对 `MISSING` 的判定带**类路径逃生通道**：`classpathAvailable` 用清单 `driverClass` 试加载，成功就放行（开发态类库本来就在构建类路径上 / 临时仍打包类库的构建），失败才打开安装页（不弹窗）；加 `-Deasyshell.driver.strict=true` 关掉兜底（`devFallback`），可在开发环境按发行包判定走一遍「缺驱动 → 引导安装 → 装完生效」。
- **协议类库在运行期靠「接进应用类路径」生效**，不能另起子加载器：业务代码（`ShellRedisClientV2` 等）编译期就 import 了 jedis/minio/smbj，解析依赖的是「定义业务类的加载器」，子加载器只会得到同一个类的两份副本，UI 一强转就 ClassCastException。落点：`base-pkg` 的 `LauncherClassLoader`（`URLClassLoader` 子类，只多 `append`/`appendAll`）由压缩启动器使用并随启动器注入（`CompactJarBuilder(V2)#addRuntimeClasses` 要一起加，只按类名精确匹配、不会自动带上同包其他类）；easyshell 侧 `ShellDriverClassLoaders` 按「清单声明版本优先、否则最高」挑代表版本目录，`DriverLibrary#installedJars` 读 `meta.json` 的 `files` 引用清单（老格式目录回落成目录里的 jar）。启动时、装完驱动、导入、连接前补接入都会调。
- **dev 态验证两条腿**：`java.class.path` 含 `target/classes` → `SystemUtil.isProd()==false` → 走 `~/.easyshell_dev/drivers`；应用加载器是 AppClassLoader 不可追加，但协议库在 `compile` 作用域、构建类路径本来就有，所以**IDE 直跑零配置可用、装完驱动也不用重启**（`appendInstalled()` 在 dev 返回 0，`appenderAvailable()`=false，只写 debug 日志）。要在 dev 验证「库真的来自驱动目录」，用 `ShellDriverClassLoaders#selfCheck(pkg)`——只把驱动目录 jar 接进 parent=platform 的临时 `URLClassLoader`，能加载入口类即自洽（启动 `selfCheckInstalled()` 自动跑一遍并写日志）。子进程启动路径（AOT/CDS，`-cp classpath.jar`）没有追加入口，当前 `-Xshare:off` 未启用，将来启用要补。
- **Redis 客户端用 Jedis 8 未废弃 API**：`JedisPool/JedisCluster/JedisPooled/UnifiedJedis/Jedis` 在 8.x 全部 `@Deprecated`，只用 `ConnectionPool`+`Connection`+`ConnectionFactory`（连接池层）、`CommandObjects`/`CommandArguments`+`BuilderFactory`（命令层）、`RedisClusterClient`（集群），类型化命令一律 `Connection#executeCommand(CommandObject<T>)`。实现在 `ShellRedisClientV2`（`ShellRedisClient` 等三个旧类已整段注释归档），连接库维度由 `ShellRedisConnectionManager`+`ShellRedisConn.db` 记录（8.x 的 `Connection` 不暴露当前库），会话在 `ShellRedisCommandSession`。**两个必踩的坑**：①`ShellRedisHelper.newConfig()` 必须显式 `protocol(RedisProtocol.RESP2)`，8.x 默认协商 RESP3 会把 Map/Double/Boolean 类型化，终端与键值页展示全变（`command docs get` 会输出 `[[B@...=[[B@...`）；②`src/main/java/redis/clients/jedis/Protocol.java` 是同包名覆盖 jar 的项目定制（埋点 `ShellRedisEventUtil.redisClientAction`），**每次升 Jedis 必须拿同版本源码重建**，否则缺方法直接 `NoSuchMethodError`。另 `CommandObjects` 缺 ROLE/CLIENT/SLOWLOG/COMMAND/PUBSUB CHANNELS/MOVE，手搓 `CommandArguments` + `BuilderFactory`；集群 `KEYS/DBSIZE/FLUSHDB` 靠 `getClusterNodes()` 聚合节点池；`Jedis 8` 的 3 参 `expire` 与 `scan(cursor,params)` 不对 null 选项做判断，必须自己分流到少参重载。
- **mongodb** 已纳入驱动体系：`drivers.json` 显式声明 sync/core/bson/record-codec/snappy（5 个 jar），pom 直接声明 sync/core/bson 为 compile（源码 65 个文件 import Mongo/BSON），excludes 排除四个 Mongo 制品；`base-mongodb-1.0.5.jar`（补丁类，覆盖 core 同名内部类）仍随包，运行期从驱动目录追加 core 后解析。连接前 guard 在 `ShellEventUtil` 的 connect 事件里先跑，Mongo 页面类不会先于驱动加载。`nashorn-core` 仍随包。
