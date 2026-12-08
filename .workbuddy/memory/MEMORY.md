# easyshell 项目长期记忆

## 协作约定（必须遵守）
- **禁止全量 `mvn test`**（会卡死）；只跑定向 `mvn -o -Dtest=A,B,C test`（逗号分隔）。
- **未明确要求不得 git commit/push/tag**；多仓库改动先汇报、等确认分别提交；工作日志随本次代码改动一起进对应仓库提交。
- 重构不删旧代码：整段 `//` 注释保留并注明「已由谁取代、待清理」；架构守卫先 stripComments（块注释/`^\s*//`/行尾 `//`），参考 `ShellTreeArchitectureTest`。
- 改 base 模块后必须在 base 仓库 `mvn -o -pl <module> -am -DskipTests install`，否则 easyshell 用的还是旧类。

## 数据库速查
- 9 个方言客户端继承 fx-db `DBClient`；契约按「方法名+形参类型」精确覆写，不支持须显式抛 `ShellException`；`dropViewIfExists`/`dropEventIfExists` 先 select 再删。驱动目录 `~/.easyshell_dev/drivers`（测试）与 `~/.easyshell/drivers`（生产），子目录含 jar + `meta.json`；依赖 `ShellJdbcDriverContext` 静态初始化的测试**每个类**都要 `Class.forName`。审计脚本 `tools/dbclient-param-audit.py --silent-entries`。
- 数据工作流测试走 UI 入口 `ShellDataAdapters.of(client)` → `apply*Handler` → `doAction()`；传输 map 按页面 `collectObjects()` 给全七类族并断言反向护栏。转储：PG/SQLServer 的 `showCreateTable` 已拼 `CREATE INDEX`，不要再补；达梦/Oracle/DB2 必须补索引/CHECK。
- SQL Server 无会话级默认模式（`setSchema` 空实现），模式限定只能在语句层 `ShellDdlHelper.qualifySchema`；`DBDialect.SQLSERVER.connectionScope=DATABASE`、`scopeLevel=SCHEMA`。`use` 只写一个维度：`DBTerminalUtil#resolveScope` 按真实对象判定，切库后用 `DBClient#defaultSchema(db)` 恢复；终端 scope 取节点自身 `schema()` 优先、`dbName()` 兜底；造树节点加 `unfilteredChildren()`。`DBConnManager#scopeKey` 分隔符始终保留。
- 字段类型名保留数据库原始写法，`DBColumn#setType` 不做大小写归一：PG `integer`/`character varying`/`"char"`（oid 18，大写化后 `type "CHAR" does not exist`），SQL Server/MySQL 小写。类型比较靠 `DBColumnFieldManager#matchesType`；`DBFiledTypeComboBox#select` 会 `toUpperCase()` 后匹配；`ShellPostgresqlHelper#normalizeColumnType` 只做别名映射（`int4`→`INTEGER`）。
- 生成列（虚拟列）三层对齐：①元数据读取写 `generatedExpression`（`DBColumn#isInvalid()` 否则保存被拦）；②设计页「字段类型+表达式+存储方式」控件，与默认值/自增/时间戳互斥隐藏；③DDL 输出 `GENERATED ALWAYS AS (...) STORED|VIRTUAL`，不能当 `DEFAULT`。PG 读 `attgenerated`（`s`/`v`）+ `pg_get_expr`；`SET EXPRESSION AS` 仅改已是生成列（17+），普通列↔生成列/STORED↔VIRTUAL 只能 DROP+ADD（补 `COMMENT ON COLUMN`）。
- 已知环境遗留：`fx-plus:1.3.8` 缺 `cn.oyzh.common.xml.XMLReader`，11 个架构/FXML 测试失败，与业务无关。
- **不跑全量测试**：全量 `mvn test` 会卡住。只跑定向回归 `mvn -o -Dtest=A,B,C test`（逗号分隔）。
- **提交需显式授权**：用户没在当前消息说「提交/commit/推送」就不得 `git commit/push/tag`，只做只读自查与汇报；
  多仓库改动先说明各仓库改动点，确认后分别提交。工作日志随对应仓库改动一起提交。
- **重构不删旧代码，整段注释保留**（`//` + 一行「已由谁取代、待清理」）。架构守卫里「源码不得含某声明」
  的断言必须先剥离注释（参考 `ShellTreeArchitectureTest#stripComments`）。
- 改了 `base-common`/`base-i18n`/`fx-db` 必须 `mvn -o -pl <模块> install -DskipTests`，否则 easyshell 用的是
  本地仓库旧类（表现为「代码改了但行为没变」）。
- **已知环境遗留失败（不要误判为业务回归）**：①`fx-plus:1.3.8` 依赖的 `cn.oyzh.common.xml.XMLReader` 在
  `base-common:1.0.5` 缺失 → 11 个 FXML/架构测试失败；②`I18nResourceIntegrityTest` 的
  `zhTwDoesNotContainKnownLegacyTerminology`（`shell.driver.protocol.startupTip` 含「查看」）；
  ③`MongoComplexDataIntegrationTest` 有 7 个 record/export 用例在无 JavaFX 环境下恒失败（换驱动/换服务端版本结果一致）。

## 驱动目录与清单

## i18n
- 业务模块不得硬编码文案；单字 → `base_i18n_*.properties`，组合词/短语 → `base_compound_*.properties`，经 `I18nHelper` 暴露。`compoundKey()` = `base.compound.` + 各 key 去 `base.` 前缀用 `.` 连接，`canNot` 是驼峰。带参用 `{0}` + `I18nHelper.withArgs`（内部 `String.replace`，不用 `StringUtil.replace`）。
- 资源 latin-1 + `\uXXXX` + CRLF，8 语言（zh_CN/zh_TW/en/ja_JP/ko_KR/de/fr_FR/it_IT）键集合与占位符必须一致；改完 base-i18n 要 `mvn -o -pl base-i18n install -DskipTests`。easyshell 侧带参用 `%1$s` + `ShellI18nHelper.text`，资源 `src/main/resources/i18n_*.properties`（`I18nResourceIntegrityTest` 校验）。
- 表设计页校验提示必须带具体对象名：九种方言共用 `ShellDBInvalidUtil`（`invalidColumn/Index/ForeignKey/Trigger/Check`），文案在 `ShellI18nHelper.invalidColumn(String)` 等 5 个带参方法 + `unnamedRow(int)`，不要退回无参 `I18nHelper.invalidXxx()`（守卫 `TableDesignInvalidMessageArchitectureTest`）。
- `FileChooserUtil` 的 `userDirectory("Desktop", "桌面")` 是 Windows 本地化真实目录名兜底，不是 UI 文案，不国际化。
## i18n（base/base-i18n）
- 业务模块不得硬编码文案；单字 → `base_i18n_*.properties`，组合词/短语 → `base_compound_*.properties`，经 `I18nHelper` 暴露。`compoundKey()` 拼接时去掉 `base.` 前缀，`canNot` 是驼峰。带参用 `{0}` + `I18nHelper.withArgs`。资源 latin-1 + `\uXXXX` + CRLF，8 语言键集合一致。`FileChooserUtil` 的 `Desktop`/`桌面` 是真实目录名兜底，不国际化。
- **生成列（虚拟列）必须三层一起对齐，缺一层就会出现「保存被拦 / DDL 写坏」**：①元数据读取要把表达式写进 `generatedExpression`（`DBColumn#isInvalid()` 要求生成列必须有表达式，否则表设计页保存被拦，提示为「列「X」配置不完整」）；②设计页额外面板要有「字段类型(普通列/生成列)+表达式+存储方式」控件，并把默认值/自增/时间戳按互斥隐藏；③建表/改表生成器要输出 `GENERATED ALWAYS AS (...) STORED|VIRTUAL` 且**不能**把表达式当 `DEFAULT`。PostgreSQL 的读取口：`pg_attribute.attgenerated`（`s`=STORED、`v`=VIRTUAL，18 起才有 v）+ `pg_attrdef` 表达式（`pg_get_expr`）；`INFORMATION_SCHEMA.COLUMNS.GENERATION_EXPRESSION` 用于查询结果补元数据。PG 的 ALTER 限制：`SET EXPRESSION AS (...)` 只能改**已是生成列**的表达式（17 起，可保留索引与注释），普通列↔生成列互转和 STORED↔VIRTUAL 只能 `DROP COLUMN ..., ADD COLUMN ...`（重建后要补 `COMMENT ON COLUMN`）。
- **字段类型名保留数据库原始写法，`DBColumn#setType` 不做大小写归一**（fx-db，2026-12-08 撤销了原先的 `toUpperCase`）：PG 的 `FORMAT_TYPE` 输出小写（`integer`、`character varying`、带引号的 `"char"`），SQL Server/MySQL 也是小写（`bigint`、`tinyint`）。大写化会把引用标识符改坏——`"char"` 变 `"CHAR"`，而 PG 里 `SELECT 'a'::"CHAR"` 直接报 `type "CHAR" does not exist`（`"char"` 才是真实类型：`pg_type.oid=18`、typlen=1、typcategory=Z 内部单字节类型，系统目录自用）。类型比较统一靠 `DBColumnFieldManager#matchesType`（`equalsAnyIgnoreCase`，name/alias），`DBFiledTypeComboBox#select` 会 `toUpperCase()` 后匹配候选项，因此小写值不影响下拉选中。`ShellPostgresqlHelper#normalizeColumnType` 只保留别名映射（`int4`→`INTEGER` 等），未收录类型按原样返回。回归：`PostgresqlColumnTypeParseTest`、`PostgresqlInternalCharTypeIntegrationTest`；改过断言的：`Db2DdlSyntaxTest`、`SqlServerIntegrationTest`、`MysqlComplexDataIntegrationTest`、`MariadbComplexDataIntegrationTest`。
- 驱动目录：dev `~/.easyshell_dev/drivers`、prod `~/.easyshell/drivers`；版本子目录如
  `h2-2.5-or-later-remote-2.5.252`，目录里只有 `meta.json`，jar 在共享池 `lib/<group>/<artifact>/<version>/`。
- `drivers.json` 的 `protocols` 段：`maven` 带 `{version}` 占位（JDBC 不带），`pom` 模式解析前先替换；子模块
  POM 缺 `<version>` 时 `project.version` 回落为 POM 自身坐标版本，否则 `${project.version}` 管的依赖解析失败。
- 清单 `libraries` 里与驱动同版本的制品写 `{version}`，版本线与驱动无关的（如 `org.brotli:dec`）写死。
- **多条不兼容版本线必须声明 `targets`（版本→服务端范围）**：`serverMin` 含、`serverMaxExclusive` 不含、
  都空=不限制（`DriverTarget#range` 拼 `2.6+`）。语义对齐 JDBC 驱动级的 `serverVersionMin/MaxExclusive`，
  驱动页与版本列表的「支持服务端」列对两者都取值；安装时写进 `meta.json`。**范围就是全部说明，
  `targets.notes` 不再写**：drivers.json 是静态资源，塞进去的文案跟不上界面语言（项目整体国际化），
  新条目只用范围表达，`notes` 字段仅兼容历史清单。
- **多版本并存 ≠ 同时生效**：协议 jar 启动时接进应用类路径，一个进程只接一套。生效版本由
  `ShellProtocolDriverRegistry#representativeVersion` 判：**用户「设为默认」的版本优先**（记录在驱动根
  `protocol-defaults.json`，`ShellProtocolDriverDefaults` 读写；删版本目录时清记录，记录指向未装版本则回落），
  否则 `chooseInstalled`（policy=none 取最高）。切换只写记录、**必须重启**才换 jar，弹窗提示不强制重启；
  安装页装协议驱动同样写默认（否则「装完重启又变回旧版本」）。版本列表列清单声明的**全部**版本
  （默认/已安装/未安装三态），标题叫「驱动版本」。驱动页「已安装版本」列协议显示生效版本
  （`activeVersion` 由 controller 传入，`ShellDriverItem` 不自己扫目录，保持可测）。
  per-connection 切版本做不到：JDBC 靠 `Class.forName(name,true,loader)` 每「驱动@版本」一个隔离加载器，
  协议类库被业务代码编译期 import，子加载器只会得到两份同名类。
- 协议类库在 pom 里保持 `compile`，并在 `spring-boot-maven-plugin` 的 `excludes` 里逐个列出；新增时**三处一起改**
  （pom 依赖、excludes、`drivers.json` 的 `libraries`）。**不要写 provided**：它不进开发态运行类路径，而 JDK 9+
  的 `AppClassLoader` 不可追加 → IDE 直跑 `NoClassDefFoundError`。守卫 `ProtocolLibraryClasspathTest`。
  JDBC 驱动仍 provided（靠 `Class.forName(name,true,loader)`）。
- **协议库靠「接进应用类路径」生效**：业务代码编译期就 import 了 jedis/minio/smbj，子加载器只会得到两份类副本。
  落点 `base-pkg` 的 `LauncherClassLoader`（`URLClassLoader` 子类，随启动器注入）；easyshell 侧
  `ShellDriverClassLoaders` 挑版本目录、`DriverLibrary#installedJars` 读 `meta.json` 的 `files`。
  dev 态（`target/classes` 在 `java.class.path`）类库本来就在构建类路径，`appendInstalled()` 返回 0；
  要验证「库真的来自驱动目录」用 `ShellDriverClassLoaders#selfCheck(pkg)`（parent=platform 的临时 loader）。
- 连接前校验 `ShellProtocolDriverGuard#verifyBeforeConnect`：`MISSING` 带类路径逃生通道（`classpathAvailable`
  试加载 `driverClass`），`-Deasyshell.driver.strict=true` 关掉兜底。
- 剪纯协议传递依赖前确认发行包无其他使用者：gson/kotlin-stdlib/jackson/error_prone/httpclient 必留；可剪
  commons-pool2、redis-authx-core、org.json、okio-jvm、snappy-java、asn-one、mbassador、jaxb 整链（txw2 在
  `org.glassfish.jaxb`）、checker-qual。剪完把坐标补进 `libraries`。

## Redis（Jedis 8）

- 只用未废弃 API：`ConnectionPool`+`Connection`+`ConnectionFactory`、`CommandObjects`/`CommandArguments`+
  `BuilderFactory`、`RedisClusterClient`；命令一律 `Connection#executeCommand(CommandObject<T>)`。实现在
  `ShellRedisClientV2`（旧三个类已注释归档），库维度由 `ShellRedisConnectionManager`+`ShellRedisConn.db` 记录。
- 坑：①`ShellRedisHelper.newConfig()` 必须显式 `protocol(RedisProtocol.RESP2)`，否则 RESP3 把 Map/Double/Boolean
  类型化，终端与键值页展示全变；②`src/main/java/redis/clients/jedis/Protocol.java` 是同包名覆盖 jar 的项目定制
  （埋点 `ShellRedisEventUtil.redisClientAction`），**升 Jedis 必须拿同版本源码重建**；③`CommandObjects` 缺
  ROLE/CLIENT/SLOWLOG/COMMAND/PUBSUB/MOVE，手搓 `CommandArguments`；④集群 `KEYS/DBSIZE/FLUSHDB` 靠
  `getClusterNodes()` 聚合；⑤3 参 `expire` 与 `scan(cursor,params)` 不判 null 选项。

## MongoDB（三条版本线，2026-12-08 定）

## 协议驱动外置
- 非 JDBC 协议库（mongodb/redis/valkey/smb/s3/http/webdav/serial/telnet/rsh/rlogin/ftp/zk）在 easyshell pom 保持 **compile** + spring-boot `<excludes>` + `drivers.json` 的 `libraries` 三处同步；不要改 provided（dev 类路径不可追加，IDE 直跑 `NoClassDefFoundError`）。JDBC 驱动仍 provided。守卫 `ProtocolLibraryClasspathTest`（清单主制品 ⇒ pom 非 provided；主制品与全部 `libraries` ⇒ excludes 命中）。
- 剪传递依赖前查发行包是否另有使用者：gson（tm4java）、kotlin-stdlib（fx-tty/pty4j）、jackson（langchain4j/curator）、error_prone_annotations、httpclient/httpcore/commons-logging（Gist）保留；可剪 commons-pool2、redis-authx-core、org.json、okio-jvm、simple-xml-safe、snappy-java、asn-one、mbassador、jaxb 整链（txw2 的 groupId 是 `org.glassfish.jaxb`）、checker-qual。剪掉须补进 `drivers.json` 的 `libraries`。`{version}` 跟驱动版本，版本线无关的（如 `org.brotli:dec:0.1.2`）写死。
- 运行期靠 `LauncherClassLoader.append` 把 jar 接到**应用类加载器**（不能子加载器，否则强转 ClassCastException）；`ShellDriverClassLoaders` 按清单版本选代表目录，`DriverLibrary#installedJars` 读 `meta.json files`。dev 态零配置可用、装完驱动不用重启；`selfCheck(pkg)` 验证 jar 真来自驱动目录；`-Deasyshell.driver.strict=true` 关 `classpathAvailable` 逃生通道。缺驱动**不弹窗**，直接跳安装列表。
- 同协议多条目三守卫：`ShellProtocolDriverRegistry.readExternalVersion` 的 loose 匹配加 `hasSingleDeclaration` 防串版本；`activeDriver(protocol)` 按「MATCH→已装→首条默认」选条目，`checkByProtocol` 与 guard 的 append/classpathAvailable 都走它；`declaredVersionMatchesLinkedLibrary` 只校验 active 条目。
- Redis：Jedis 8 只用未废弃 API（`ConnectionPool`/`Connection`/`ConnectionFactory`、`CommandObjects`/`CommandArguments`/`BuilderFactory`、`RedisClusterClient`、`executeCommand`）；`newConfig()` 必须显式 `protocol(RESP2)`（默认 RESP3 会类型化）；`src/main/java/redis/clients/jedis/Protocol.java` 是同包名定制，**升 Jedis 必须重建**；缺的命令手搓 `CommandArguments`；集群 KEYS/DBSIZE/FLUSHDB 靠 `getClusterNodes()` 聚合；3 参 `expire`/`scan(cursor,params)` 遇 null 要分流。实现在 `ShellRedisClientV2`。
- mongodb：sync/core/bson 外置（5 个 jar 显式声明），`base-mongodb` 补丁类随包；s3 的 guava 33.7.2-jre 外置（minio 运行期用），pom 保留 compile + excludes 排除。
- 非 JDBC 协议库在 easyshell pom 保持 **compile** + spring-boot `<excludes>` + `drivers.json` 的 `libraries`，三处同步；不要改 provided（dev 类路径不可追加，IDE 直跑会 NoClassDefFoundError）。守卫 `ProtocolLibraryClasspathTest`。JDBC 驱动仍 provided。
- 剪传递依赖前查发行包是否另有使用者（gson/kotlin-stdlib/jackson/httpclient 等保留）；剪掉须补进 `drivers.json`，否则装驱动后缺类。
- 运行期靠 `LauncherClassLoader.append` 把驱动 jar 接到**应用类加载器**（不能子加载器，否则强转 ClassCastException）；`ShellDriverClassLoaders` 按清单版本选代表目录，`DriverLibrary#installedJars` 读 `meta.json files`。dev 态类路径已有，零配置可用；`selfCheck(pkg)` 验证 jar 真来自驱动目录。
- guard 的 `classpathAvailable` 是 dev 逃生通道，`-Deasyshell.driver.strict=true` 可关；缺驱动**不弹窗**，直接跳安装列表。
- mongodb：sync/core/bson 外置，base-mongodb 补丁类随包。外置边界：有 Maven 制品的已外挂，内置实现暂随包。
- **服务端下限被抬过两次、代理能力在第三个门槛**，没有通吃的版本：
  **4.7.2** 下限 2.6（wire 2，`MIN_DRIVER_WIRE_VERSION=2`；4.8.0 起抬到 3.6，所以 3.0/3.2/3.4 只有它能连），
  清单默认 + **编译目标**，无官方代理；**4.11.5** 下限 3.6（wire 6），4.11.0 起有官方 `ProxySettings`，
  是「TLS + 代理」的最低门槛；**5.16.0** 下限 4.2（wire 8），8.x/9.0 特性完整，**删掉了 `streamFactoryFactory`**。
  判据是 `javap -constants com.mongodb.connection.ServerDescription` 的 `MIN_DRIVER_SERVER_VERSION`/`MIN_DRIVER_WIRE_VERSION`。
- 清单 `policy: none` + `targets`（4.7.2→2.6+、4.11.5→3.6+、5.16.0→4.2+）；展示在安装页版本下拉
  `4.7.2  ·  MongoDB 2.6+`、驱动页与版本列表的「支持服务端」列；换驱动提示也带范围
  （`ShellMongoDriverCompat#withServerRange` → `4.7.2 (MongoDB 2.6+)`）。实测（`MongoDriverCompatLiveTest` 10 用例 +
  `MongoLegacyServerLiveTest` 4 用例，Docker 真机）：4.7.2 对 3.0/3.2/3.4/3.6/4.4/8.2 **全通过**；
  4.11.5 对 3.6/4.2/4.4/8.2 全通过；5.16.0 对 4.2/4.4/8.2 全通过、对 3.6 抛 wire 6 < 8。
- **代理适配在 base-mongodb（`cn.oyzh.mongodb.proxy`），不在 easyshell**：
  - 门面 `MongoProxySupport`：`hasNativeProxy()` / `applyNative(socketSettingsBuilder, cfg)` /
    `applyLegacy(builder, cfg, host, port, timeout)`。判据是 `Class.forName("com.mongodb.connection.ProxySettings")`
    是否存在，比版本号稳。
  - 4.11+：`MongoNativeProxy` 全反射调 `applyToProxySettings(Block<ProxySettings.Builder>)`（`Proxy.newProxyInstance` 造回调）。
  - <4.11：`MongoLegacyProxy` 反射挂 `streamFactoryFactory` + `SocketStreamFactory` + `MongoProxySocketFactory`
    （socket 由 base-common `ProxyUtil#createSocket` 建，`PreConnectedSocket` 把 `connect` 做成空操作，否则二次
    connect 抛 `Already connected`）。**整段必须反射**：5.16 没这些类型，写死会让 5.16 目标编不过。
  - `MongoProxyConfig` 是模块自带的中立模型；easyshell 的 `ShellMongoProxySupport` 只做映射与文案。
  - `ProxyUtil#createSocket` 的握手异常消息一律英文（base-common 没有 i18n 资源，消息会直接冒到界面），
    中文只留注释；守卫 `ProxyUtilHandshakeMessageTest`（断言消息全 ASCII + 认得失败类型）。
  - **代价**：4.7.2 不支持「TLS + 代理」（驱动 SSL 分支用 `SslSettings` 的 SocketFactory 顶掉自定义工厂），
    命中抛 `MongoProxyTlsUnsupportedException`，easyshell 翻成键 `shell.mongo.proxy.tlsUnsupported`。
- **旧同名类已移出编译路径**（`base-mongodb/src/legacy/main/java`，`git mv` 保历史 + README）：它们会压住
  驱动目录里的新驱动（装 5.x 直接 `NoSuchMethodError: ConnectionString.getMaxAdaptiveRetries`）。模块 jar 现在
  只有 `cn/oyzh/mongodb/proxy`，`mongodb-driver-sync` 依赖改 **provided**（不把某条驱动线强推给使用方），
  自研 StreamFactory 不覆盖驱动类，三条线可同进程切换。验证：`URLClassLoader(parent=platform)` 只挂
  base-mongodb + base-common + 单套驱动，断言 4.7.2 → `hasNativeProxy()==false`、4.11.5/5.16 → true。
  代价：上游 `SocksSocket` 的 IPv6 ATYP bug（`case IP_V6` 写成 `DOMAIN_NAME`）4.11.5/5.16 仍在。
- 兼容层 `ShellMongoDriverCompat`：`driverVersion()` 反射读 `com.mongodb.internal.build.MongoDriverVersion.VERSION`
  （不能用编译期常量，`static final String` 会被内联）；`suggestedVersion(wire)` 按服务端 wire 选线，
  wire < 6 → 4.7.2，否则 4.11.5（wire 从异常文本 `reports wire version (\d+)` 正则取）；接在
  `ShellMongoClient#start` 的 catch 里。文案键 `shell.mongo.driver.incompatible`（8 语言，不要写死「5.x 起不支持
  3.6」这类解释，会误导 4.11.5 连 3.0 的场景）。
- 守卫：`ShellMongoDriverCompatTest`（pom 属性 = 清单默认 = `LEGACY_VERSION`；wire 3~5 推 4.7.2；targets 三条齐全
  且下限随版本递增）、`ShellProtocolDriverRegistryTest#mongodbInstallsAllVersionLinesSideBySide`（三版本并存不串 meta）、
  `ShellDriverItemTest` / `ShellDriverInstallControllerTest`（范围列与版本项文案）。
- 真机三件套：`MongoLegacyServerLiveTest`（3.0~3.4，只断言 2.6 有的能力）、`MongoDriverCompatLiveTest`（3.6+ 全能力）、
  `MongoProxyLiveTest`（错凭据必须连不上，证明流量真走代理）。老服务端无认证用 `-Dmongo.authDatabase=` 置空；
  `mongo:3.0/3.2/3.4` 要 `--platform linux/amd64` 且**不支持 `--bind_ip_all`**（用 `--bind_ip 0.0.0.0`）。

## 数据库方言要点

- 契约入口必须按「方法名 + 形参类型」精确覆写，便捷重载不能顶替，不支持时显式抛 `ShellException`；
  模板方法（`dropViewIfExists`/`dropEventIfExists`）先 `select` 真实对象再删。
- **SQL Server 无会话级默认模式**：`SQLServerConnection#setSchema` 是空实现、`getSchema()` 恒返回 `dbo`，
  T-SQL 无 `SET SCHEMA`。故 `DBDialect.SQLSERVER` 的 `connectionScope = DATABASE`（`scopeLevel` 仍 SCHEMA），
  模式限定只在语句层（`ShellDdlHelper.qualifySchema`）；`database` 入参是真库名，塞模式名会 `Cannot open database`。
- **终端 `use` 只写一个维度**：`DBTerminalUtil#resolveScope` 按真实对象判定（命中库→库、模式→模式、两表皆空
  才退回 `scopeLevel()`）；切库用 `DBClient#defaultSchema(db)` 恢复默认模式。`ShellTerminalTargets#scope()`
  取节点自身维度（`item.schema()` 优先，否则 `item.dbName()`）。`DBConnManager#scopeKey` 分隔符始终保留，
  否则 `(db,null)` 与 `(null,db)` 撞键。
- **生成列三层必须一起对齐**：元数据读入 `generatedExpression`（否则表设计保存被拦）、设计页有
  「普通列/生成列+表达式+存储方式」控件并按互斥隐藏默认值/自增、DDL 输出 `GENERATED ALWAYS AS (...) STORED|VIRTUAL`
  且不能当 `DEFAULT`。PG 读 `pg_attribute.attgenerated` + `pg_attrdef`；`SET EXPRESSION AS` 只能改已是生成列的
  表达式（17+），普通↔生成/STORED↔VIRTUAL 只能 `DROP+ADD` 并补 `COMMENT ON COLUMN`。
- **字段类型名保留原始写法**：`DBColumn#setType` 不做大小写归一（PG `FORMAT_TYPE` 输出小写，`"char"` 是内部
  单字节类型，`oid=18`；大写化会让 `'a'::"CHAR"` 报 `type "CHAR" does not exist`）。比较靠
  `DBColumnFieldManager#matchesType`（`equalsAnyIgnoreCase`），下拉会 `toUpperCase()` 匹配，小写不影响选中。
- 数据工作流测试必须走 UI 入口：`ShellDataAdapters.of(client)` → `apply*Handler` → `doAction()`，断言真实
  catalog 与真实文件；传输对象 map 按 `collectObjects()` 一次给全七类对象族（未勾选给空列表）并断言反向护栏；
  转储前确认 `showCreateTable` 是否已含索引（PG/SQL Server 已拼 `CREATE INDEX`，达梦/Oracle/DB2 要补）。

## 界面文案

- 表设计页校验提示必须带对象名称：九方言共用 `ShellDBInvalidUtil`，文案在 `ShellI18nHelper.invalidColumn(String)`
  等 5 个带参方法 + `unnamedRow(int)`；不要退回无参 `I18nHelper.invalidXxx()`（守卫 `TableDesignInvalidMessageArchitectureTest`）。
- easyshell 带参文案用 `%1$s`/`%s` + `ShellI18nHelper.text(key, args)`（`String.format(Locale.ROOT, ...)`），
  资源 `src/main/resources/i18n_*.properties`：**ASCII + `\uXXXX`、LF、8 语言键集合与占位符必须一致**。
- base 仓库的 `base-i18n`：单字 → `base_i18n_*.properties`，组合词 → `base_compound_*.properties`，
  组合键 = `base.compound.` + 各 key 去 `base.` 前缀后 `.` 连接（`canNot` 是驼峰）；带参用 `{0}` +
  `I18nHelper.withArgs`；资源 latin-1 + `\uXXXX` + CRLF。`FileChooserUtil` 里「桌面」是真实目录名兜底，不国际化。
## zookeeper
- curator 已移除，改用原生 `ZooKeeper` API；3.9 客户端连 3.4 服务端时 `create(CONTAINER)`/`getConfig`/`addWatch`/`getAllChildrenNumber` 需前置拦截（`ZkCompat` 探测版本，`ZkCompatSupport` 提供 quota/parseDynamicConfig 4 参/shutdownSasl 补丁）。
- **当前架构**：base-zookeeper 依赖官方 zk 3.10.0，从 897KB/328 类缩到 70KB/46 类；保留私有补丁（`ZkCompatSupport`、`ShellZKClientCnxnSocketNIO`）+ 3.4 缺失类（CLI/ZKClientConfig/X509Exception/ClientInfo + jute Csv/Xml/Utils），两版驱动都能跑。官方 zk/jute 类真正由驱动外置（发行包 0 个）。
- **全注释源码必须移出 `src/main/java`**（放 `src/main/java-disabled/`），否则 javac 把空文件当作对应类源文件、报「文件不包含类」并遮蔽 jar 中的官方类。
- **3.9→3.10 API 漂移（保留类必须补）**：jute `Csv/XmlOutputArchive` 要 `long getDataSize()`；`ZKClientConfig` 要 `getLong(String,long)`/`isShuffleDnsResponseEnabled()`/`Path` 构造 + 新常量，否则官方 `ClientCnxn` 抛 `NoSuchMethodError`；`StatsTrack(null)` 要转 `(String)`；`ReconfigCommand` 反射适配两版。
- `drivers.json` zk **两条独立驱动线**（都绑 zookeeper 协议）：`zookeeper`（3.5+，3.10.0，libraries=zookeeper + zookeeper-jute + commons-cli）与 `zookeeper34`（3.4.x，3.4.14，libraries=zookeeper + commons-cli；3.4 jar 内联 jute）；默认线 3.10。`dependencyMode=pom`，官方 zookeeper/jute/commons-cli/guava 全在 easyshell pom excludes，开发态 compile。改 base-zookeeper 后 `mvn -o -pl base-zookeeper -am -DskipTests install`；改 `DriverProtocol` 枚举后 install base-common。两版驱动互斥无法共存，按用户决定保持现状。
