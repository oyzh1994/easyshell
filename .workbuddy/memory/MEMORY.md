# easyshell 项目长期记忆

## 协作约定（必须遵守）
- **禁止全量 `mvn test`**（会卡死）；只跑定向 `mvn -o -Dtest=A,B,C test`（逗号分隔）。
- **未明确要求不得 git commit/push/tag**；多仓库改动先汇报、等确认分别提交；工作日志随本次代码改动一起进对应仓库提交。
- 重构不删旧代码：整段 `//` 注释保留并注明「已由谁取代、待清理」；架构守卫先 stripComments（块注释/`^\s*//`/行尾 `//`），参考 `ShellTreeArchitectureTest`。
- 改 base 模块后必须在 base 仓库 `mvn -o -pl <module> -am -DskipTests install`，否则 easyshell 用的还是旧类。

## 数据库速查
- 9 个方言客户端继承 fx-db `DBClient`；契约按「方法名+形参类型」精确覆写，不支持须显式抛 `ShellException`；`dropViewIfExists`/`dropEventIfExists` 先 select 再删。
- 驱动目录 `~/.easyshell_dev/drivers`（测试）与 `~/.easyshell/drivers`（生产），子目录含 jar + `meta.json`；依赖 `ShellJdbcDriverContext` 静态初始化的测试**每个类**都要 `Class.forName`。审计脚本 `tools/dbclient-param-audit.py --silent-entries`。
- 数据工作流测试走 UI 入口 `ShellDataAdapters.of(client)` → `apply*Handler` → `doAction()`；传输 map 按页面 `collectObjects()` 给全七类族并断言反向护栏。转储：PG/SQLServer 的 `showCreateTable` 已拼 `CREATE INDEX`，不要再补；达梦/Oracle/DB2 必须补索引/CHECK。
- SQL Server 无会话级默认模式（`setSchema` 空实现），模式限定只能在语句层 `ShellDdlHelper.qualifySchema`；`DBDialect.SQLSERVER.connectionScope=DATABASE`、`scopeLevel=SCHEMA`，`database` 入参是真库名。
- `use` 只写一个维度：`DBTerminalUtil#resolveScope` 按真实对象判定，切库后用 `DBClient#defaultSchema(db)` 恢复；终端 scope 取节点自身 `schema()` 优先、`dbName()` 兜底；造树节点加 `unfilteredChildren()`。`DBConnManager#scopeKey` 分隔符始终保留。
- 已知环境遗留：`fx-plus:1.3.8` 缺 `cn.oyzh.common.xml.XMLReader`，11 个架构/FXML 测试失败，与业务无关。

## i18n（base/base-i18n）
- 业务模块不得硬编码文案；单字 → `base_i18n_*.properties`，组合词/短语 → `base_compound_*.properties`，经 `I18nHelper` 暴露。`compoundKey()` 拼接时去掉 `base.` 前缀，`canNot` 是驼峰。带参用 `{0}` + `I18nHelper.withArgs`。资源 latin-1 + `\uXXXX` + CRLF，8 语言键集合一致。`FileChooserUtil` 的 `Desktop`/`桌面` 是真实目录名兜底，不国际化。
- **生成列（虚拟列）必须三层一起对齐，缺一层就会出现「保存被拦 / DDL 写坏」**：①元数据读取要把表达式写进 `generatedExpression`（`DBColumn#isInvalid()` 要求生成列必须有表达式，否则表设计页保存被拦，提示为「列「X」配置不完整」）；②设计页额外面板要有「字段类型(普通列/生成列)+表达式+存储方式」控件，并把默认值/自增/时间戳按互斥隐藏；③建表/改表生成器要输出 `GENERATED ALWAYS AS (...) STORED|VIRTUAL` 且**不能**把表达式当 `DEFAULT`。PostgreSQL 的读取口：`pg_attribute.attgenerated`（`s`=STORED、`v`=VIRTUAL，18 起才有 v）+ `pg_attrdef` 表达式（`pg_get_expr`）；`INFORMATION_SCHEMA.COLUMNS.GENERATION_EXPRESSION` 用于查询结果补元数据。PG 的 ALTER 限制：`SET EXPRESSION AS (...)` 只能改**已是生成列**的表达式（17 起，可保留索引与注释），普通列↔生成列互转和 STORED↔VIRTUAL 只能 `DROP COLUMN ..., ADD COLUMN ...`（重建后要补 `COMMENT ON COLUMN`）。
- **字段类型名保留数据库原始写法，`DBColumn#setType` 不做大小写归一**（fx-db，2026-12-08 撤销了原先的 `toUpperCase`）：PG 的 `FORMAT_TYPE` 输出小写（`integer`、`character varying`、带引号的 `"char"`），SQL Server/MySQL 也是小写（`bigint`、`tinyint`）。大写化会把引用标识符改坏——`"char"` 变 `"CHAR"`，而 PG 里 `SELECT 'a'::"CHAR"` 直接报 `type "CHAR" does not exist`（`"char"` 才是真实类型：`pg_type.oid=18`、typlen=1、typcategory=Z 内部单字节类型，系统目录自用）。类型比较统一靠 `DBColumnFieldManager#matchesType`（`equalsAnyIgnoreCase`，name/alias），`DBFiledTypeComboBox#select` 会 `toUpperCase()` 后匹配候选项，因此小写值不影响下拉选中。`ShellPostgresqlHelper#normalizeColumnType` 只保留别名映射（`int4`→`INTEGER` 等），未收录类型按原样返回。回归：`PostgresqlColumnTypeParseTest`、`PostgresqlInternalCharTypeIntegrationTest`；改过断言的：`Db2DdlSyntaxTest`、`SqlServerIntegrationTest`、`MysqlComplexDataIntegrationTest`、`MariadbComplexDataIntegrationTest`。

## easyshell 界面文案约定

- **表设计页校验提示必须带具体对象名称**：九种方言的表设计页共用 `ShellDBInvalidUtil`（`invalidColumn/Index/ForeignKey/Trigger/Check`，参数为对象 + 设计页列表），由它拼名称、名称缺失时退回行号；文案在 `ShellI18nHelper.invalidColumn(String)` 等 5 个带参方法 + `unnamedRow(int)`。不要退回无参数的 `I18nHelper.invalidXxx()`（守卫测试 `TableDesignInvalidMessageArchitectureTest` 会失败）。
- easyshell 侧带参文案用 `%1$s` + `ShellI18nHelper.text(key, args)`（`String.format`），资源在 `src/main/resources/i18n_*.properties`：**latin-1 + `\uXXXX`、8 种语言键集合必须一致、占位符必须一致**（`I18nResourceIntegrityTest` 会校验）。措辞要覆盖方言差异，例如索引不能写「类型」（DB2 只要求名称+字段，H2/SQLite 要求名称+创建定义）。

## 协议驱动外置
- 非 JDBC 协议库在 easyshell pom 保持 **compile** + spring-boot `<excludes>` + `drivers.json` 的 `libraries`，三处同步；不要改 provided（dev 类路径不可追加，IDE 直跑会 NoClassDefFoundError）。守卫 `ProtocolLibraryClasspathTest`。JDBC 驱动仍 provided。
- 剪传递依赖前查发行包是否另有使用者（gson/kotlin-stdlib/jackson/httpclient 等保留）；剪掉须补进 `drivers.json`，否则装驱动后缺类。
- 运行期靠 `LauncherClassLoader.append` 把驱动 jar 接到**应用类加载器**（不能子加载器，否则强转 ClassCastException）；`ShellDriverClassLoaders` 按清单版本选代表目录，`DriverLibrary#installedJars` 读 `meta.json files`。dev 态类路径已有，零配置可用；`selfCheck(pkg)` 验证 jar 真来自驱动目录。
- guard 的 `classpathAvailable` 是 dev 逃生通道，`-Deasyshell.driver.strict=true` 可关；缺驱动**不弹窗**，直接跳安装列表。
- mongodb：sync/core/bson 外置，base-mongodb 补丁类随包。外置边界：有 Maven 制品的已外挂，内置实现暂随包。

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
## zookeeper
- curator 已移除，改用原生 `ZooKeeper` API。3.9 客户端连 3.4 服务端时 `create(CONTAINER)`/`getConfig`/`addWatch`/`getAllChildrenNumber` 需前置拦截（`ZkCompat` 探测版本，`ZkCompatSupport` 提供 quota/parseDynamicConfig 4 参/shutdownSasl 补丁）。
- **当前架构（2026-12-08 真外置改造后）**：base-zookeeper 依赖官方 zk 3.10.0，从 897KB/328 类缩到 **70KB/46 类**；保留私有补丁（`ZkCompatSupport`、`ShellZKClientCnxnSocketNIO`）+ 3.4 官方包缺失的少量类（CLI/ZKClientConfig/X509Exception/ClientInfo + jute Csv/Xml/Utils），两版驱动都能跑。**官方 zk/jute 类真正由驱动外置**（发行包 0 个），不再是名义外置。
- **全注释源码必须移出 `src/main/java`**（放 `src/main/java-disabled/`），否则 javac 把空文件当作对应类源文件、报「文件不包含类」并遮蔽 jar 中的官方类。
- **3.9→3.10 API 漂移（保留类必须补）**：jute `Csv/XmlOutputArchive` 要 `long getDataSize()`；`ZKClientConfig` 要 `getLong(String,long)`/`isShuffleDnsResponseEnabled()`/`Path` 构造 + 新增常量，否则官方 `ClientCnxn` 抛 `NoSuchMethodError`；`StatsTrack(null)` 要转 `(String)`；`ReconfigCommand` 的 `parseDynamicConfig`/`reconfig` 用反射适配两版。
- `drivers.json` zk **两条独立驱动线**（都绑 zookeeper 协议）：`zookeeper`（3.5+，3.10.0，libraries=zookeeper + zookeeper-jute + commons-cli）与 `zookeeper34`（3.4.x，3.4.14，libraries=zookeeper + commons-cli；3.4 jar 内联 jute）；默认线 3.10。`dependencyMode=pom`，官方 zookeeper/jute/commons-cli 全在 easyshell pom excludes，开发态保留 compile。改 base-zookeeper 后 `mvn -o -pl base-zookeeper -am -DskipTests install`；改 `DriverProtocol` 枚举后 install base-common。
- **同协议多条目三守卫**（zk 两线必记）：① `ShellProtocolDriverRegistry.readExternalVersion` 的 loose 匹配加 `hasSingleDeclaration`，否则 3.4 目录被 3.10 认领误判升级；② `activeDriver(protocol)` 按「MATCH→已装→首条默认」选条目，`checkByProtocol` 与 guard 的 append/classpathAvailable 都走它，只装 3.4 也能连；③ `declaredVersionMatchesLinkedLibrary` 测试只校验 activeDriver 那条（两线锚点类相同）。`DriverProtocol.ZOOKEEPER=false,EXACT`。
