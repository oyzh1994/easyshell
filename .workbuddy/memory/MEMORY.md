# easyshell 项目长期记忆

## 协作约定（必须遵守）
- **禁止全量 `mvn test`**（会卡死）；只跑定向 `mvn -o -Dtest=A,B,C test`。
- **未明确要求不得 commit/push/tag**；多仓库改动先汇报，确认后分别提交；工作日志随仓库提交。
- 重构不删旧代码：整段 `//` 注释 + 一行「已由谁取代、待清理」；全注释的**同名类**必须移出 `src/main/java`（放 `src/main/java-disabled/`），否则 javac 报「文件不包含类」并遮蔽 jar 里的官方类。架构守卫断言源码不含某声明前先 stripComments（参考 `ShellTreeArchitectureTest`）。
- 改 `base-common`/`base-i18n`/`base-zookeeper`/`fx-db` 后必须 `mvn -o -pl <模块> -am -DskipTests install`，否则用的是本地仓库旧类（「代码改了但行为没变」）。

## 驱动管理
### 目录与清单
- dev `~/.easyshell_dev/drivers` / prod `~/.easyshell/drivers`；版本子目录如 `h2-2.5-or-later-remote-2.5.252` 只有 `meta.json`，jar 在共享池 `lib/<group>/<artifact>/<version>/`。
- `drivers.json` 的 `protocols`：`maven` 带 `{version}` 占位（JDBC 不带），pom 模式先替换；子模块 POM 缺 `<version>` 时 `project.version` 回落 POM 自身版本。`libraries` 中与驱动同版本的写 `{version}`，与版本线无关的（如 `org.brotli:dec`）写死。
- `targets`（版本 → 服务端范围）：`serverMin` 含、`serverMaxExclusive` 不含，都空 = 不限（`DriverTarget#range` 拼 `2.6+` / `<3.5` / `5.7 ~ <9.0`）；驱动页与版本列表都取值，安装写进 `meta.json`。
- **一条声明多版本是常态**：`version` 是推荐版本，`versions` 是备选，`declaredVersions()` 里都合法（base `DriverPackages#check`：installed 命中即 MATCH，`policy=exact` 不再等于「只认推荐版本」）。类库可按版本覆盖（`DriverPackage#versionLibraries` + `librariesFor(version)`，安装器按版本取；zk 3.10 有独立 jute、3.4 内联）。
- **不要为多版本拆声明**：类加载器只接得下同一批全限定名。zk 曾拆 `zookeeper`/`zookeeper34`，用户要求并回一条。拆分选择逻辑仍在（默认记录 → MATCH → 已装 → 首条），但没有协议用它。

### 列表页显示口径（2026-12-08 定）
- 主列表 **8 列**：协议标签 / 已装版本 / 要求版本 / **默认版本** / **驱动名称** / 来源 / 状态 / 操作；驱动类只参与搜索、不占列；**没有「支持服务端」列**（范围只在版本列表页逐版本给出）。三个版本概念必须拆开：`getInstalledText()` = 全部已装版本号逗号拼接（zk 装 3.4+3.10 就显示 `3.10.0, 3.4.14`）；`getRequiredText()` = `drivers.json` 的 `version` 单值（zk 3.10.0、mongodb 4.7.2、rlogin/telnet 3.13.0、webdav 5.13）；`getDefaultVersionText()` = 协议取 `representativeVersion`（生效版本）、JDBC 取 `ShellJdbcDriverDefaults.preferredVersion`，都没有显示 `--`。备选版本仍参与搜索（`getDeclaredVersions()`）。
- 版本列表页**只列已安装版本**（两类驱动一致），操作列 300/min290；主列表操作列两个按钮（安装/升级 + 列表）170/min160。
- 列宽合计要在 `[内容区 - 80, 内容区]` 之间，内容区 = `realWidth - 左右内边距 44 - 边框与竖向滚动条 18`（当前 92+150+100+100+258+62+82+170=1014，realWidth 1140）：太大出横向滚动条，太小右侧留大片空白（用户会报「操作列太宽」）。`ShellDriverFxmlTest` 有上下界断言。

### 类加载与生效版本
- 协议类库靠**接进应用类路径**生效：业务代码编译期 import 了 jedis/minio/smbj/zk，子加载器只会得到两份类副本（强转 ClassCastException）。落点 base-pkg `LauncherClassLoader`；easyshell `ShellDriverClassLoaders` 选目录、`DriverLibrary#installedJars` 读 `meta.json files`。dev 态类库在构建类路径上（`appendInstalled()` 返回 0），验证库真来自驱动目录用 `selfCheck(pkg)`。
- **自动选择回落顺序统一**：默认版本 → 清单声明版本（装了才算）→ 已装最高。协议在 `ShellProtocolDriverRegistry#representativeVersion`（`policy=none` 只表示「装哪个都不算错」，不表示随便挑，mongodb 三线都装时默认 4.7.2）；JDBC 在 `ShellJdbcDriverDefaults#resolve`，`ShellDBProviderConfig#apply` 与面板「自动」共用。显式选定的 JDBC 版本仍优先。
- **连接表单驱动 tab**：JDBC 与全部外部协议都有；JDBC 下拉 = 自动 + 该类型已安装版本，协议下拉**只有自动**（类库一个 JVM 一套，选版本无意义，换版本去驱动列表设默认 + 重启）。`ShellDriverProviderPane` 用 `protocol` 属性进协议模式；FXMLLoader 需要 `protocolProperty()` + getter + setter 三者齐全。
- 协议类库在 easyshell pom 保持 **compile** + spring-boot `<excludes>` + `drivers.json` 的 `libraries` 三处同步；**不要 provided**（JDK 9+ `AppClassLoader` 不可追加 → IDE 直跑 `NoClassDefFoundError`）。官方 zk 由 `base-zookeeper:compile` 传递进构建类路径，easyshell pom **不要重复声明**（硬编码版本会和 base 的 `${zookeeper.version}` 漂移）；`ProtocolLibraryClasspathTest` 已改为「类在构建类路径上可见」口径（未直接声明的用 `Class.forName(driverClass)` 判断），不再因只扫直接依赖而误报。JDBC 驱动仍 provided。
- 剪协议传递依赖：gson/kotlin-stdlib/jackson/error_prone/httpclient/httpcore/commons-logging 必留；可剪 commons-pool2、redis-authx-core、org.json、okio-jvm、snappy-java、asn-one、mbassador、jaxb 整链（txw2 的 groupId 是 `org.glassfish.jaxb`）、checker-qual；剪完补坐标进 `libraries`，否则装驱动后缺类。
- **多版本并存 ≠ 同时生效**：协议 jar 启动时接进类路径，一个进程只接一套。生效版本由 `ShellProtocolDriverRegistry#representativeVersion` 判（默认记录 → 清单推荐 → 已装最高），启动时 `ShellDriverClassLoaders#appendableDrivers` 只接当前线（`isActiveLine`）。判断「换没换」用 `activeVersion(protocol)`（跨线取在跑的版本），只看单条线会漏判。
- **「设为默认」两种驱动都有，只对已安装版本显示**（未装不显示按钮；已默认的同样文案 + 置灰）。记录在驱动根 `driver-defaults.json`（键 = 协议包 id 或 JDBC 驱动 id；旧名 `protocol-defaults.json` 兜底读），删版本目录清记录，指向未装版本则回落。
  - **JDBC 不重启**：`ShellDBProviderConfig#apply` 在连接是「自动选择」时按默认版本钉死 driverId+version（`ShellJdbcDriverDefaults`，记录指向未装版本不算数），没设过默认行为不变；`ShellDriverProviderPane#autoVersion` 同步显示。
  - **协议要重启**：jar 被定义后固定、`append` 只增不减，弹窗提示不强制。
- JDBC 靠 `Class.forName(name,true,loader)` 每「驱动@版本」一个隔离加载器，可同时用多版本；协议做不到 per-connection 切版本。
- 连接前校验 `ShellProtocolDriverGuard#verifyBeforeConnect`：`MISSING` 带 `classpathAvailable` 逃生通道，`-Deasyshell.driver.strict=true` 关兜底；缺驱动不弹窗，直接跳安装列表。

## MongoDB（三条版本线）
- 门槛不同、没有通吃版本：**4.7.2** 下限 2.6（wire 2；4.8.0 起抬到 3.6，3.0/3.2/3.4 只有它能连），清单默认 + 编译目标，无官方代理；**4.11.5** 下限 3.6（wire 6），4.11.0 起有 `ProxySettings`，是「TLS + 代理」最低门槛；**5.16.0** 下限 4.2（wire 8），8.x/9.0 特性完整、**删了 `streamFactoryFactory`**。判据：`javap -constants com.mongodb.connection.ServerDescription` 的 `MIN_DRIVER_SERVER_VERSION`/`MIN_DRIVER_WIRE_VERSION`。真机：4.7.2 对 3.0/3.2/3.4/3.6/4.4/8.2 全通过；4.11.5 对 3.6/4.2/4.4/8.2 全通过；5.16.0 对 4.2/4.4/8.2 全通过、对 3.6 抛 wire 6 < 8。
- 清单 `policy=none` + `targets`（4.7.2→2.6+、4.11.5→3.6+、5.16.0→4.2+）；展示在安装页下拉、驱动页/版本列表「支持服务端」列；换驱动提示带范围（`ShellMongoDriverCompat#withServerRange`）。
- 代理适配在 **base-mongodb `cn.oyzh.mongodb.proxy`**，不在 easyshell：门面 `MongoProxySupport` 按 `com.mongodb.connection.ProxySettings` 类是否存在分派；4.11+ `MongoNativeProxy` 全反射调 `applyToProxySettings`；<4.11 `MongoLegacyProxy` 反射挂 `streamFactoryFactory` + `SocketStreamFactory` + `MongoProxySocketFactory`（socket 由 base-common `ProxyUtil#createSocket` 建，`PreConnectedSocket` 把 `connect` 做成空操作，否则二次 connect 抛 `Already connected`）。**整段必须反射**，否则 5.16 编不过。代价：4.7.2 不支持「TLS + 代理」（`MongoProxyTlsUnsupportedException` → `shell.mongo.proxy.tlsUnsupported`）。上游 `SocksSocket` 的 IPv6 ATYP bug 4.11.5/5.16 仍在。
- 旧同名类已移出编译路径（`base-mongodb/src/legacy/main/java`，`git mv` + README）：它们会压住驱动目录里的新驱动（装 5.x 报 `NoSuchMethodError: ConnectionString.getMaxAdaptiveRetries`）。模块 jar 只有 `cn/oyzh/mongodb/proxy`，`mongodb-driver-sync` 改 **provided**。
- `ShellMongoDriverCompat`：`driverVersion()` 反射读 `com.mongodb.internal.build.MongoDriverVersion.VERSION`（`static final String` 会被内联）；`suggestedVersion(wire)` 从异常文本 `reports wire version (\d+)` 取，wire < 6 → 4.7.2，否则 4.11.5；接在 `ShellMongoClient#start` 的 catch。文案键 `shell.mongo.driver.incompatible`（不要写死「5.x 起不支持 3.6」，会误导 4.11.5 连 3.0）。
- 真机三件套：`MongoLegacyServerLiveTest`（3.0~3.4，只断言 2.6 有的能力）、`MongoDriverCompatLiveTest`、`MongoProxyLiveTest`（错凭据必须连不上）。老服务端无认证用 `-Dmongo.authDatabase=` 置空；`mongo:3.0/3.2/3.4` 要 `--platform linux/amd64` 且**不支持 `--bind_ip_all`**。

## ZooKeeper
- curator 已移除，改用原生 `ZooKeeper` API。3.9+ 客户端连 3.4 服务端时 `create(CONTAINER)`/`getConfig`/`addWatch`/`getAllChildrenNumber` 需前置拦截（`ZkCompat` 探测版本；`ZkCompatSupport` 提供 quota / `parseDynamicConfig` 4 参 / `shutdownSasl` 补丁）。
- 2026-12-08 真外置：base-zookeeper 依赖官方 3.10.0，从 897KB/328 类缩到 70KB/46 类，只剩私有补丁（`ZkCompatSupport`、`ShellZKClientCnxnSocketNIO`）+ 3.4 缺的少量类（CLI / ZKClientConfig / X509Exception / ClientInfo + jute Csv/Xml/Utils）；发行包内官方 zk/jute 为 0 个。全注释的 `ShellZKClientCnxnSocketNIO` 已 `git mv` 到 `src/main/java-disabled/`。
- **3.9→3.10 API 漂移（保留类必须补）**：jute `Csv/XmlOutputArchive` 要 `long getDataSize()`；`ZKClientConfig` 要 `getLong(String,long)`/`isShuffleDnsResponseEnabled()`/`Path` 构造 + 新常量（否则 `ClientCnxn` 抛 `NoSuchMethodError`）；`StatsTrack(null)` 转 `(String)`；`ReconfigCommand` 的 `parseDynamicConfig`/`reconfig` 用反射适配两版。
- `drivers.json` **一条线两个版本**（`dependencyMode=pom`，官方 zk/jute/commons-cli 在 pom excludes、开发态 compile）：`zookeeper` 3.10.0（`3.5+`，libraries=zookeeper+jute+commons-cli）/ 3.4.14（`<3.5`，`versionLibraries` 去掉 jute）。**3.4 不写下限**：3.4 客户端能连 3.3/3.2，写 `3.4 ~ <3.5` 会窄报。`DriverProtocol.ZOOKEEPER=false,EXACT`。
- **合并后的两处兼容**：①老 `zookeeper34-remote-3.4.14` 目录靠「单协议 + 该协议只有一条声明」的 loose 匹配认领（`installedVersions` 不再「有精确命中就丢 loose」，两种都收、按版本去重）；②老默认记录记在 `zookeeper34` 键上，`ShellDriverDefaults#LEGACY_IDS` 兜底读、写新记录时清旧键。
- **未验证**：3.4.14 客户端 jar + base-zookeeper 补丁层的真机（docker zk 3.4.14）连接——现有 `ZkOfficialDriverCompatTest` 跑的是构建类路径上的 3.10 + 补丁层；3.4 客户端要到发行包才真正生效。

## Redis（Jedis 8）
- 只用未废弃 API：`ConnectionPool`+`Connection`+`ConnectionFactory`、`CommandObjects`/`CommandArguments`+`BuilderFactory`、`RedisClusterClient`；命令一律 `Connection#executeCommand(CommandObject<T>)`。实现在 `ShellRedisClientV2`（旧三个类已注释归档），库维度由 `ShellRedisConnectionManager`+`ShellRedisConn.db` 记录。
- 坑：①`ShellRedisHelper.newConfig()` 必须显式 `protocol(RedisProtocol.RESP2)`，否则 RESP3 把 Map/Double/Boolean 类型化，终端与键值页展示全变；②`src/main/java/redis/clients/jedis/Protocol.java` 是同包名覆盖 jar 的项目定制（埋点 `ShellRedisEventUtil.redisClientAction`），**升 Jedis 必须拿同版本源码重建**；③`CommandObjects` 缺 ROLE/CLIENT/SLOWLOG/COMMAND/PUBSUB/MOVE，手搓 `CommandArguments`；④集群 `KEYS/DBSIZE/FLUSHDB` 靠 `getClusterNodes()` 聚合；⑤3 参 `expire` 与 `scan(cursor,params)` 不判 null 选项。

## 数据库方言要点
- 9 个方言客户端继承 fx-db `DBClient`；契约按「方法名 + 形参类型」精确覆写（便捷重载不能顶替），不支持时显式抛 `ShellException`；`dropViewIfExists`/`dropEventIfExists` 先 select 真实对象再删。
- **SQL Server 无会话级默认模式**：`setSchema` 空实现、`getSchema()` 恒 `dbo`，无 `SET SCHEMA`；`DBDialect.SQLSERVER.connectionScope=DATABASE`（`scopeLevel` 仍 SCHEMA），模式限定只在语句层（`ShellDdlHelper.qualifySchema`）；`database` 入参是真库名，塞模式名会 `Cannot open database`。
- **终端 `use` 只写一个维度**：`DBTerminalUtil#resolveScope` 按真实对象判定（命中库→库、模式→模式、都空才退回 `scopeLevel()`）；切库用 `DBClient#defaultSchema(db)` 恢复；`ShellTerminalTargets#scope()` 取节点自身维度（`schema()` 优先、`dbName()` 兜底）；`DBConnManager#scopeKey` 分隔符始终保留，否则 `(db,null)` 与 `(null,db)` 撞键。造树节点用 `unfilteredChildren()`。
- **生成列三层必须一起对齐**：①元数据读入 `generatedExpression`（否则设计页保存被拦「列「X」配置不完整」）；②设计页有「普通列/生成列 + 表达式 + 存储方式」控件并按互斥隐藏默认值/自增/时间戳；③DDL 输出 `GENERATED ALWAYS AS (...) STORED|VIRTUAL`，不能当 `DEFAULT`。PG 读 `pg_attribute.attgenerated`（`s`/`v`）+ `pg_attrdef`（`pg_get_expr`）；`SET EXPRESSION AS` 只能改已是生成列的（17+），普通↔生成、STORED↔VIRTUAL 只能 `DROP+ADD` 并补 `COMMENT ON COLUMN`。
- **字段类型名保留数据库原始写法**：`DBColumn#setType` 不做大小写归一（PG `FORMAT_TYPE` 输出小写，`"char"` 是内部单字节类型 `oid=18`，大写化会让 `'a'::"CHAR"` 报 `type "CHAR" does not exist`）；比较靠 `DBColumnFieldManager#matchesType`（`equalsAnyIgnoreCase`），下拉 `toUpperCase()` 匹配不影响选中。`ShellPostgresqlHelper#normalizeColumnType` 只保留别名映射（`int4`→`INTEGER`）。
- 数据工作流测试走 UI 入口 `ShellDataAdapters.of(client)` → `apply*Handler` → `doAction()`，断言真实 catalog 与文件；传输 map 按 `collectObjects()` 给全七类族（未勾选给空列表）并断言反向护栏；转储前确认 `showCreateTable` 是否已含索引（PG/SQL Server 已拼 `CREATE INDEX`，达梦/Oracle/DB2 要补索引/CHECK）。
- 依赖 `ShellJdbcDriverContext` 静态初始化的测试**每个类**都要 `Class.forName`；审计脚本 `tools/dbclient-param-audit.py --silent-entries`。

## i18n 与文案
- easyshell：`src/main/resources/i18n_*.properties`，**ASCII + `\uXXXX` + LF，8 语言键与占位符一致**；带参用 `%s` + `ShellI18nHelper.text(key, args)`（`String.format(Locale.ROOT, …)`）；业务代码不硬编码文案。`drivers.json` 是静态资源，**不写说明文案**（跟不上界面语言），范围只用 `targets` 表达，`notes` 仅兼容历史清单。
- base `base-i18n`：单字 → `base_i18n_*`，组合词 → `base_compound_*`，键 = `base.compound.` + 各 key 去 `base.` 前缀（`canNot` 驼峰）；`{0}` + `I18nHelper.withArgs`；latin-1 + `\uXXXX` + CRLF。`FileChooserUtil` 的「桌面」是真实目录名，不国际化。
- 表设计页校验提示要带对象名：`ShellDBInvalidUtil` + `ShellI18nHelper.invalidColumn(String)` 等 5 个带参方法 + `unnamedRow(int)`，不要退回无参 `I18nHelper.invalidXxx()`（守卫 `TableDesignInvalidMessageArchitectureTest`）。
- 没有 i18n 资源的模块（base-common 等）异常消息一律英文，中文只留注释；守卫 `ProxyUtilHandshakeMessageTest`。

## 已知环境遗留失败（非业务回归）
- `fx-plus:1.3.8` 依赖的 `cn.oyzh.common.xml.XMLReader` 在 `base-common:1.0.5` 缺失 → 11 个 FXML/架构测试失败。
- `I18nResourceIntegrityTest#zhTwDoesNotContainKnownLegacyTerminology`（`shell.driver.protocol.startupTip` 含「查看」）。
- `MongoComplexDataIntegrationTest` 有 7 个 record/export 在无 JavaFX 环境恒失败。
