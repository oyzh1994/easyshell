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

## 协议驱动外置
- 非 JDBC 协议库在 easyshell pom 保持 **compile** + spring-boot `<excludes>` + `drivers.json` 的 `libraries`，三处同步；不要改 provided（dev 类路径不可追加，IDE 直跑会 NoClassDefFoundError）。守卫 `ProtocolLibraryClasspathTest`。JDBC 驱动仍 provided。
- 剪传递依赖前查发行包是否另有使用者（gson/kotlin-stdlib/jackson/httpclient 等保留）；剪掉须补进 `drivers.json`，否则装驱动后缺类。
- 运行期靠 `LauncherClassLoader.append` 把驱动 jar 接到**应用类加载器**（不能子加载器，否则强转 ClassCastException）；`ShellDriverClassLoaders` 按清单版本选代表目录，`DriverLibrary#installedJars` 读 `meta.json files`。dev 态类路径已有，零配置可用；`selfCheck(pkg)` 验证 jar 真来自驱动目录。
- guard 的 `classpathAvailable` 是 dev 逃生通道，`-Deasyshell.driver.strict=true` 可关；缺驱动**不弹窗**，直接跳安装列表。
- mongodb：sync/core/bson 外置，base-mongodb 补丁类随包。外置边界：有 Maven 制品的已外挂，内置实现暂随包。

## zookeeper
- curator 已移除，改用原生 `ZooKeeper` API。3.9 客户端连 3.4 服务端时 `create(CONTAINER)`/`getConfig`/`addWatch`/`getAllChildrenNumber` 需前置拦截（`ZkCompat` 探测版本，`ZkCompatSupport` 提供 quota/parseDynamicConfig 4 参/shutdownSasl 补丁）。
- **当前架构（2026-12-08 真外置改造后）**：base-zookeeper 依赖官方 zk 3.10.0，从 897KB/328 类缩到 **70KB/46 类**；保留私有补丁（`ZkCompatSupport`、`ShellZKClientCnxnSocketNIO`）+ 3.4 官方包缺失的少量类（CLI/ZKClientConfig/X509Exception/ClientInfo + jute Csv/Xml/Utils），两版驱动都能跑。**官方 zk/jute 类真正由驱动外置**（发行包 0 个），不再是名义外置。
- **全注释源码必须移出 `src/main/java`**（放 `src/main/java-disabled/`），否则 javac 把空文件当作对应类源文件、报「文件不包含类」并遮蔽 jar 中的官方类。
- **3.9→3.10 API 漂移（保留类必须补）**：jute `Csv/XmlOutputArchive` 要 `long getDataSize()`；`ZKClientConfig` 要 `getLong(String,long)`/`isShuffleDnsResponseEnabled()`/`Path` 构造 + 新增常量，否则官方 `ClientCnxn` 抛 `NoSuchMethodError`；`StatsTrack(null)` 要转 `(String)`；`ReconfigCommand` 的 `parseDynamicConfig`/`reconfig` 用反射适配两版。
- `drivers.json` zk **两条独立驱动线**（都绑 zookeeper 协议）：`zookeeper`（3.5+，3.10.0，libraries=zookeeper + zookeeper-jute + commons-cli）与 `zookeeper34`（3.4.x，3.4.14，libraries=zookeeper + commons-cli；3.4 jar 内联 jute）；默认线 3.10。`dependencyMode=pom`，官方 zookeeper/jute/commons-cli 全在 easyshell pom excludes，开发态保留 compile。改 base-zookeeper 后 `mvn -o -pl base-zookeeper -am -DskipTests install`；改 `DriverProtocol` 枚举后 install base-common。
- **同协议多条目三守卫**（zk 两线必记）：① `ShellProtocolDriverRegistry.readExternalVersion` 的 loose 匹配加 `hasSingleDeclaration`，否则 3.4 目录被 3.10 认领误判升级；② `activeDriver(protocol)` 按「MATCH→已装→首条默认」选条目，`checkByProtocol` 与 guard 的 append/classpathAvailable 都走它，只装 3.4 也能连；③ `declaredVersionMatchesLinkedLibrary` 测试只校验 activeDriver 那条（两线锚点类相同）。`DriverProtocol.ZOOKEEPER=false,EXACT`。
