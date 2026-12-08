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

## i18n
- 业务模块不得硬编码文案；单字 → `base_i18n_*.properties`，组合词/短语 → `base_compound_*.properties`，经 `I18nHelper` 暴露。`compoundKey()` = `base.compound.` + 各 key 去 `base.` 前缀用 `.` 连接，`canNot` 是驼峰。带参用 `{0}` + `I18nHelper.withArgs`（内部 `String.replace`，不用 `StringUtil.replace`）。
- 资源 latin-1 + `\uXXXX` + CRLF，8 语言（zh_CN/zh_TW/en/ja_JP/ko_KR/de/fr_FR/it_IT）键集合与占位符必须一致；改完 base-i18n 要 `mvn -o -pl base-i18n install -DskipTests`。easyshell 侧带参用 `%1$s` + `ShellI18nHelper.text`，资源 `src/main/resources/i18n_*.properties`（`I18nResourceIntegrityTest` 校验）。
- 表设计页校验提示必须带具体对象名：九种方言共用 `ShellDBInvalidUtil`（`invalidColumn/Index/ForeignKey/Trigger/Check`），文案在 `ShellI18nHelper.invalidColumn(String)` 等 5 个带参方法 + `unnamedRow(int)`，不要退回无参 `I18nHelper.invalidXxx()`（守卫 `TableDesignInvalidMessageArchitectureTest`）。
- `FileChooserUtil` 的 `userDirectory("Desktop", "桌面")` 是 Windows 本地化真实目录名兜底，不是 UI 文案，不国际化。

## 协议驱动外置
- 非 JDBC 协议库（mongodb/redis/valkey/smb/s3/http/webdav/serial/telnet/rsh/rlogin/ftp/zk）在 easyshell pom 保持 **compile** + spring-boot `<excludes>` + `drivers.json` 的 `libraries` 三处同步；不要改 provided（dev 类路径不可追加，IDE 直跑 `NoClassDefFoundError`）。JDBC 驱动仍 provided。守卫 `ProtocolLibraryClasspathTest`（清单主制品 ⇒ pom 非 provided；主制品与全部 `libraries` ⇒ excludes 命中）。
- 剪传递依赖前查发行包是否另有使用者：gson（tm4java）、kotlin-stdlib（fx-tty/pty4j）、jackson（langchain4j/curator）、error_prone_annotations、httpclient/httpcore/commons-logging（Gist）保留；可剪 commons-pool2、redis-authx-core、org.json、okio-jvm、simple-xml-safe、snappy-java、asn-one、mbassador、jaxb 整链（txw2 的 groupId 是 `org.glassfish.jaxb`）、checker-qual。剪掉须补进 `drivers.json` 的 `libraries`。`{version}` 跟驱动版本，版本线无关的（如 `org.brotli:dec:0.1.2`）写死。
- 运行期靠 `LauncherClassLoader.append` 把 jar 接到**应用类加载器**（不能子加载器，否则强转 ClassCastException）；`ShellDriverClassLoaders` 按清单版本选代表目录，`DriverLibrary#installedJars` 读 `meta.json files`。dev 态零配置可用、装完驱动不用重启；`selfCheck(pkg)` 验证 jar 真来自驱动目录；`-Deasyshell.driver.strict=true` 关 `classpathAvailable` 逃生通道。缺驱动**不弹窗**，直接跳安装列表。
- 同协议多条目三守卫：`ShellProtocolDriverRegistry.readExternalVersion` 的 loose 匹配加 `hasSingleDeclaration` 防串版本；`activeDriver(protocol)` 按「MATCH→已装→首条默认」选条目，`checkByProtocol` 与 guard 的 append/classpathAvailable 都走它；`declaredVersionMatchesLinkedLibrary` 只校验 active 条目。
- Redis：Jedis 8 只用未废弃 API（`ConnectionPool`/`Connection`/`ConnectionFactory`、`CommandObjects`/`CommandArguments`/`BuilderFactory`、`RedisClusterClient`、`executeCommand`）；`newConfig()` 必须显式 `protocol(RESP2)`（默认 RESP3 会类型化）；`src/main/java/redis/clients/jedis/Protocol.java` 是同包名定制，**升 Jedis 必须重建**；缺的命令手搓 `CommandArguments`；集群 KEYS/DBSIZE/FLUSHDB 靠 `getClusterNodes()` 聚合；3 参 `expire`/`scan(cursor,params)` 遇 null 要分流。实现在 `ShellRedisClientV2`。
- mongodb：sync/core/bson 外置（5 个 jar 显式声明），`base-mongodb` 补丁类随包；s3 的 guava 33.7.2-jre 外置（minio 运行期用），pom 保留 compile + excludes 排除。

## zookeeper
- curator 已移除，改用原生 `ZooKeeper` API；3.9 客户端连 3.4 服务端时 `create(CONTAINER)`/`getConfig`/`addWatch`/`getAllChildrenNumber` 需前置拦截（`ZkCompat` 探测版本，`ZkCompatSupport` 提供 quota/parseDynamicConfig 4 参/shutdownSasl 补丁）。
- **当前架构**：base-zookeeper 依赖官方 zk 3.10.0，从 897KB/328 类缩到 70KB/46 类；保留私有补丁（`ZkCompatSupport`、`ShellZKClientCnxnSocketNIO`）+ 3.4 缺失类（CLI/ZKClientConfig/X509Exception/ClientInfo + jute Csv/Xml/Utils），两版驱动都能跑。官方 zk/jute 类真正由驱动外置（发行包 0 个）。
- **全注释源码必须移出 `src/main/java`**（放 `src/main/java-disabled/`），否则 javac 把空文件当作对应类源文件、报「文件不包含类」并遮蔽 jar 中的官方类。
- **3.9→3.10 API 漂移（保留类必须补）**：jute `Csv/XmlOutputArchive` 要 `long getDataSize()`；`ZKClientConfig` 要 `getLong(String,long)`/`isShuffleDnsResponseEnabled()`/`Path` 构造 + 新常量，否则官方 `ClientCnxn` 抛 `NoSuchMethodError`；`StatsTrack(null)` 要转 `(String)`；`ReconfigCommand` 反射适配两版。
- `drivers.json` zk **两条独立驱动线**（都绑 zookeeper 协议）：`zookeeper`（3.5+，3.10.0，libraries=zookeeper + zookeeper-jute + commons-cli）与 `zookeeper34`（3.4.x，3.4.14，libraries=zookeeper + commons-cli；3.4 jar 内联 jute）；默认线 3.10。`dependencyMode=pom`，官方 zookeeper/jute/commons-cli/guava 全在 easyshell pom excludes，开发态 compile。改 base-zookeeper 后 `mvn -o -pl base-zookeeper -am -DskipTests install`；改 `DriverProtocol` 枚举后 install base-common。两版驱动互斥无法共存，按用户决定保持现状。
