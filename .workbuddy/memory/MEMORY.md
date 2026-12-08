# easyshell 项目长期记忆

## 协作约定
- 禁全量 `mvn test`（会卡死）；只跑定向 `mvn -o -Dtest=A,B,C test`。
- 未明确要求不 commit/push/tag；多仓库改动先汇报。工作日志随仓库提交。
- 重构不删旧代码：整段 `//` 注释 + 取代说明；全注释的同名类移出 `src/main/java` 到 `src/main/java-disabled/`；架构断言源码声明前先 stripComments。
- 改 `base-common`/`base-i18n`/`base-zookeeper`/`fx-db` 后必须 `mvn -o -pl <模块> -am -DskipTests install`。

## 驱动管理
- dev `~/.easyshell_dev/drivers`、prod `~/.easyshell/drivers`；版本目录只有 `meta.json`，jar 在 `lib/<group>/<artifact>/<version>/`。
- `drivers.json`：maven/pom 协议带 `{version}`；同版本库写 `{version}`，无关库写死；`targets` 为 `serverMin` 含 / `serverMaxExclusive` 不含；一条声明多版本（`version`+`versions`），不要拆声明。
- 主列表 8 列：名称/协议/已装/要求/默认/来源/状态/操作，无「支持服务端」列；版本页只列已装版本、范围逐版本展示。列宽合计 ∈ [内容区-80, 内容区]，内容区 = realWidth-62。
- 协议库靠接应用类路径生效（pom compile + spring-boot excludes + drivers.json libraries 三处同步），不要 provided；官方 zk 由 base-zookeeper 传递，easyshell pom 不重复声明。JDBC 仍 provided。
- 自动选择：默认 → 清单已装声明 → 已装最高；协议看 `representativeVersion`，JDBC 看 `ShellJdbcDriverDefaults`；多版本并存只有一套生效（`activeVersion`）。
- 连接表单驱动 tab：JDBC=自动+已装，协议=只有自动；未安装判断用 `ShellProtocolDriverRegistry#installed`；管理按钮走 `ShellViewFactory.driver(keyword)`。
- 「设为默认」只对已装版本显示；`driver-defaults.json`（旧 `protocol-defaults.json` 兜底）；JDBC 不重启，协议要重启。
- `ShellProtocolDriverGuard#verifyBeforeConnect` 校验；旧连接 type `ZK` 归一到 `zookeeper`。

## MongoDB 三线
- 4.7.2（2.6+/wire2，默认，唯一支持 3.0~3.4）、4.11.5（3.6+/wire6，TLS+代理最低）、5.16.0（4.2+/wire8，删了 streamFactoryFactory）；`policy=none` + targets。
- 代理适配在 base-mongodb `cn.oyzh.mongodb.proxy`，全反射分派 Native/Legacy；4.7.2 不支持 TLS+代理。旧同名类移 `base-mongodb/src/legacy/main/java`，driver-sync 改 provided。
- `ShellMongoDriverCompat` 反射读 VERSION，wire<6→4.7.2 否则 4.11.5；三件套 live 测试；老 mongo 镜像要 `--platform linux/amd64` 且不支持 `--bind_ip_all`。

## ZooKeeper
- 原生 API 无 curator；3.9+ 连 3.4 需 ZkCompat 前置拦截；base-zookeeper 只留补丁类，官方 3.10 外置；3.9→3.10 漂移：jute `getDataSize()`、`ZKClientConfig` 新方法、`StatsTrack` cast、Reconfig 反射。
- drivers.json 一条线 3.10.0（3.5+）/ 3.4.14（<3.5，不写下限）；老 `zookeeper34` 目录 loose 匹配 + `LEGACY_IDS` 默认记录兜底。
- 树节点数量展示**统一为主页 `ShellConnectGroupTreeItemValue` 口径**：富文本模式 + `extra()` 返回 `"(n)"`（无前导空格）+ `extraColor()` 返回 `Color.DARKGREY`；可见效果是数量深灰，不是绿色也不是名称的一部分。ZK 节点只取 `getNumChildren()`（不显示 `0/N`）；Redis/Valkey 键取 `dbSize()`/`keyChildrenSize()` 并追加过滤条件。适用主页连接分组、ZK/Redis/Valkey 节点+键+查询分组、Mongo 六类、db/value 十类、HTTP 集合/环境分组与集合请求数。
- 公共库（fx-base）：`RichTreeItemBox` 用常量 `NAME_EXTRA_GAP = 2` 统一名称与 extra 的间距（原硬编码 7px，用户要求改小且全局通用，不要逐节点参数）；曾加过 `compactExtra()` 开关后按用户要求撤销。**间距不逐节点特例化**，连接类型标签/标签圆点/key 类型色标等非数量 extra 也走这个统一间距。改公共库后必须 `mvn -o -pl fx-plus -am -DskipTests install` 才能让 easyshell 用到新 jar。
- 非数量 extra 不改：`ShellDBTypeTreeItemValue` 的 `(ENUM/DOMAIN)`、`ShellHttpEnvironmentTreeItemValue` 的 `[激活]`、连接/查询/片段的详情与未保存 `*`、`ShellRedisKeyTreeItemValue` 的类型色标。
- 未验证：3.4.14 客户端 jar + 补丁层真机连接。

## Redis（Jedis 8）
- 只用非废弃 API，实现在 `ShellRedisClientV2`；`newConfig()` 必须显式 RESP2；`src/main/java/redis/clients/jedis/Protocol.java` 是同包名定制，升级需重建；CommandObjects 缺命令手搓 CommandArguments；集群 KEYS/DBSIZE/FLUSHDB 聚合；expire/scan 不判 null 选项。

## 数据库方言
- 9 客户端继承 fx-db `DBClient`，按方法名+形参精确覆写；SQL Server 无会话级 schema、connectionScope=DATABASE；终端 `use` 只写一个维度；生成列三层对齐（元数据/设计页/DDL）；字段类型名保留原始写法；数据工作流测试走 UI 入口；审计脚本 `tools/dbclient-param-audit.py`。

## i18n 与文案
- easyshell `i18n_*.properties`：ASCII + `\uXXXX` + LF，8 语言键/占位一致，`%s` + `ShellI18nHelper.text`；base-i18n：单字 `base_i18n_*`、组合 `base.compound.*`，`{0}` + `I18nHelper.withArgs`，latin-1 + CRLF。表设计校验提示带对象名；无 i18n 资源模块异常消息一律英文。

## 已知环境遗留失败
- `fx-plus:1.3.8` 依赖的 `XMLReader` 在 `base-common:1.0.5` 缺失 → 11 个 FXML/架构测试失败；`I18nResourceIntegrityTest#zhTwDoesNotContainKnownLegacyTerminology`；`MongoComplexDataIntegrationTest` 7 个无 JavaFX 失败。
