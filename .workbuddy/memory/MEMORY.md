# easyshell 项目长期记忆

## 协作约定（必须遵守）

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
