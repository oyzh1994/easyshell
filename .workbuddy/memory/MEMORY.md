# easyshell 项目长期记忆

## 协作约定
- 禁全量 `mvn test`（会卡死）；只跑定向 `mvn -o -Dtest=A,B,C test`。
- 未明确要求不 commit/push/tag；多仓库改动先汇报。工作日志随仓库提交。
- 重构不删旧代码：整段 `//` 注释 + 取代说明；架构断言源码声明前先 stripComments。全注释源码默认移出 `src/main/java` 到 `src/main/java-disabled/`（避免同名类遮蔽 jar），但用户明确要求保留原路径时留在原目录全文注释；视图集中化旧 Tab/Controller 即属此例外。
- 改 `base-common`/`base-i18n`/`base-zookeeper`/`fx-db` 后必须 `mvn -o -pl <模块> -am -DskipTests install`。

## 驱动管理
- dev `~/.easyshell_dev/drivers`、prod `~/.easyshell/drivers`；版本目录只有 `meta.json`，jar 在 `lib/<group>/<artifact>/<version>/`。
- `drivers.json`：maven/pom 协议带 `{version}`；同版本库写 `{version}`，无关库写死；`targets` 为 `serverMin` 含 / `serverMaxExclusive` 不含；一条声明多版本（`version`+`versions`），不要拆声明。
- 主列表 8 列：名称/协议/已装/要求/默认/来源/状态/操作，无「支持服务端」列；版本页只列已装版本、范围逐版本展示。列宽合计 ∈ [内容区-80, 内容区]，内容区 = realWidth-62；当前 prefWidth 186/92/222/100/100/62/82/170 = 1014（名称窄、已装宽，已装列要放得下逗号拼接的多版本）。**主列表按数据库类型一行**（`ShellDriverItem#ofJdbcGroup`）：mysql/h2/mariadb/dm 的分裂线合并，名称取类型标签，已装取并集、要求/默认取清单默认线、任一装对即 INSTALLED；版本页遍历 `getJdbcLines()` 仍逐线区分，安装页按服务器版本区分。单条声明保留清单原名（IBM Db2 (JCC)）。
- 协议库靠接应用类路径生效（pom compile + spring-boot excludes + drivers.json libraries 三处同步），不要 provided；官方 zk 由 base-zookeeper 传递，easyshell pom 不重复声明。JDBC 仍 provided。
- 自动选择：默认 → 清单已装声明 → 已装最高；协议看 `representativeVersion`，JDBC 看 `ShellJdbcDriverDefaults`；多版本并存只有一套生效（`activeVersion`）。
- 连接表单驱动 tab：JDBC=自动+已装，协议=只有自动；未安装判断用 `ShellProtocolDriverRegistry#installed`；管理按钮走 `ShellViewFactory.driver(keyword)`。
- 安装页按 `ShellDriverInstallGroup` 展示：驱动下拉按数据库类型/协议**合并**（mysql 5.x+6+ 只占一项），新增「服务器版本」下拉按版本线/清单 `targets` 范围过滤可选版本，无范围显示「通用」（`shell.driver.universal`）。JDBC 范围回落顺序：serverVersionMin/Max → minVersion/maxVersionExclusive → 名称里的 `5.x` → 通用。驱动标识预选仍走 `initialChoice`，定位分组后再定位范围项。闭区间**只在安装页**由 `displayRange` 显示成 `2-2.5`（清单与 `DriverTarget.range` 仍写 `2 ~ <2.5`，上界不含语义不变）。达梦清单只留 jre11 一条（name=`DM`，id=`dm-8-jre11`），不再用 jdkTarget 拆选项。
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

## 特性包优先结构（module 分支）
- 9 个 JDBC 方言 + http/ssh/valkey/redis/zk 已全部迁到 `cn.oyzh.easyshell.<feature>/<layer>` 与 `resources/<feature>/{tabs,fxml,popups}`；领域/根包保留在 `<feature>` 下。`FXConst.*_PATH + "<feature>/..."` 一律改成绝对路径 `"/<feature>/<layer>/..."`。
- ssh1/ssh2 原样留作纪念（只迁主 ssh 包）；redis/zk 的旧 `terminal/redis`、`terminal/zk` 原样留作纪念，v2 终端 `terminal/redis2`、`terminal/zk2` 迁为 `redis/terminal`、`zk/terminal`。包名替换必须带 `(?![A-Za-z0-9_$])` 边界，防止误伤 `ssh1/ssh2`、`redis2`、`zk2`。
- 测试源码目录不动、package 声明保留，只改 import/路径字面量；同包直接引用新类的测试（如 ZKDynamicCommandHandlerTest）单独迁目录。未迁移：mongo 及 ftp/sftp/rdp/vnc/s3/webdav 等协议特性、通用 `db`/`connect`/`fx` 层。

## 连接表单共享面板
- 代理/跳板页签已按 `ShellDriverProviderPane` 模式共用：`ShellProxyProviderPane`（`fx/proxy`）、`ShellJumpProviderPane`（`fx/jump`），46 个连接 FXML 只内嵌 `fx:id="proxyPane"/"jumpPane"`；控制器只留业务字段，调用 `validate()/configure()/getConfig()/isEnabledProxy()` 与 `getItems()/setItems()`。
- 代理面板按 `groupId="proxy"` 自管启停（子节点挂载后再 disable），保留 `proxyTab` 供校验失败切页；FXML 属性必须有 getter，否则 JavaFX 报 PropertyNotFoundException。特例：`protocolIndex="0"`（18 表单）、HTTP `setProtocolItems("HTTP")`、RDP `credentialsOnlyForPasswordAuth="true"`；更新页复用原代理配置保留 iid/id，跳板删除仍同步删存储。

## 数据库方言
- 9 客户端继承 fx-db `DBClient`，按方法名+形参精确覆写；SQL Server 无会话级 schema、connectionScope=DATABASE；终端 `use` 只写一个维度；生成列三层对齐（元数据/设计页/DDL）；字段类型名保留原始写法；数据工作流测试走 UI 入口；审计脚本 `tools/dbclient-param-audit.py`。
- 查询补全索引只在设计页对象变更事件里刷新；SQL 方式执行 DDL 必须在查询页 `doRun` 成功后显式 `queryArea.activateIndex()` + `target.refreshIndex()`（`ShellDdlHelper.isDdl` 识别），9 方言 target 均绑定各自 `QueryUtil.refreshIndex`。重新展开模式树不会刷新索引。
- 查询/终端/记录 tab 不继承方言 `ShellXxxBaseTab`，关闭库/模式时要走公共 `ShellDBScopeTabUtil.scopeTabs()` 清理（PG/SQLServer/DB2/Oracle/达梦/MySQL/MariaDB 的 Closed/Dropped 事件各一处）；H2 用 `closeSchemaTabs`，SQLite 单库不涉及。
- 视图设计页 9 个 JDBC 方言统一到 `tabs/db/view/ShellDBViewDesignTab`（+ Controller/FXML），Mongo 不算、不要改。方言契约是独立接口 `db/view/ShellViewTarget<C>`（继承 `DBDialectObject`，不继承 `ShellDBScopeTarget`，CRUD 用 `design*` 前缀避免默认方法冲突；SQLite 根节点单独实现）。公共注释 Tab 所有方言保留；高级 Tab 由 `viewAdvancedFxml()` 决定，返回 null 时从 `RichTabPane` 移除（FixedTab 无 visible/managed），高级 FXML 与其控制器都放各自 `tabs/<db>/view/`（控制器命名 `Shell<Db>ViewAdvancedController`，PG 叫 `ShellPostgresqlViewAdvancedController`），目前仅 MySQL/MariaDB/PG/Oracle 有；公共 `db/view` 只放 `ShellDBViewDesignTab`/Controller/`ShellDBViewAdvanced`/`ShellDBViewAdvancedBase`，不放方言控制器。H2/SQLite 与其余方言完全对齐纳入统一页；H2 补全特化下沉到 `ShellH2SchemaTreeItem` 覆写 `bindViewCompletion()`，公共 `ShellViewTarget` 不含方言类型判断、无 `supportsViewComment` 死方法。旧方言 ViewDesignTab/Controller 按用户要求保留在原 `tabs/<db>/view/` 路径并整段 `//` 注释，旧设计 FXML 也在原目录逐行 `<!--...-->` 注释；都不删除、不移到 `java-disabled`。新增/维护视图设计不要复活旧页面。
- 外键设计页的“引用库/模式”下拉：纯库级方言（MySQL/MariaDB/SQLite）该值当 dbName；库+模式方言（PG/SQL Server/DB2）该值是 schema，`selectColumns` / `selectTablesSimple` 的 dbName 必须留空走当前连接，否则 PG 会报 `FATAL: database "<schema>" does not exist`。统一在 `ShellDBForeignKeyControlHelper` 处理。
- 字段类型误标「已变更」要在选择器 `DBFiledTypeComboBox` 层修：选项大写展示靠 converter，`select()` 把命中项替换成调用方原文再选中，`selectedItemChanged` 忽略仅大小写差异；不要在调用处用 `setIgnoreChanged` 屏蔽回填（会漏掉依赖选中事件的界面刷新）。`DBFiledTypeComboBox` 现继承 fx-plus `SelectTextFiled<String>`（可输入+可选择），对外仍保留 ComboBox 风格 API 与 `selectedItemProperty()`；输入自定义类型直接成为当前值。
- MySQL/MariaDB 过程/函数“特征”只映射 `INFORMATION_SCHEMA.ROUTINES.SQL_DATA_ACCESS` + `IS_DETERMINISTIC`（组合成 `DETERMINISTIC <access>`）；`LANGUAGE SQL` 是默认语言、`SQL SECURITY` 有独立字段，均不进该下拉框，否则回显会变成 DB 默认 `CONTAINS SQL`。统一在 `ShellRoutineCharacteristicUtil`。
- 参数模式选项统一在 `ShellDBParamModeUtil`：MySQL/MariaDB **过程** IN/OUT/INOUT，**函数**仅 IN（参数对象 `functionParam` 标记，仿 SQL Server）；PostgreSQL 过程 IN/OUT/INOUT；SQL Server 过程 IN/OUT；达梦/DB2/Oracle IN/OUT 或 IN/OUT 写法为 `IN/OUT`。别再把 MYSQL/MARIADB 和 POSTGRESQL 合并成同一分支。
- PG 的 IDENTITY 列没有 `pg_attrdef` 默认值，`ALTER COLUMN ... DROP DEFAULT` 必报 `is an identity column`；`PostgresqlTableAlertSqlGenerator` 只在默认值真变化或自增机制切换时处理默认值，原列为 IDENTITY 时只走 `DROP IDENTITY`（SERIAL→SERIAL 宽度变化不清默认值）。
- PG `money` 列不能把 Double 直接绑定到 `?::money`（PG 没有 `float8 → money` cast）：`ShellPostgresqlClient.setParameter` 对 money 统一 `setString`，数值走 `BigDecimal.toPlainString()`，保留 `?::money` 占位符。
- PG 记录读写统一用 `connection(database, param.getSchema())`（六种记录操作），否则查询页编辑枚举/域等自定义类型时 `?::mood` 找不到类型；表记录页因连接带模式才正常。
- PG 序列“当前值”不能读 `PG_SEQUENCES.LAST_VALUE`：序列未执行 `NEXTVAL` 或刚 `ALTER SEQUENCE ... RESTART WITH` 后它为 NULL；`ShellPostgresqlClient` 直接 `SELECT LAST_VALUE FROM "schema"."sequence"`（不消耗序列），失败再回退原值。
- PG 序列不支持 `ORDER`；设计页 `shellPostgresqlSequenceDesignTab.fxml` 的“顺序”复选框隐藏，`ShellPostgresqlSequenceDesignTabController` 禁用，不要让用户勾选后保存再被回读重置。
- 表设计索引校验：PG/Oracle/SQLServer/达梦设计页不展示“索引类型”，对应索引模型覆写 `isInvalid()` 只校验名称与字段，避免新增索引误报“配置不完整”；DB2 原本已如此。
- 函数/过程设计页 7 方言（MySQL/MariaDB/PG/Oracle/SQLServer/DB2/达梦，H2/SQLite/Mongo 不动）统一到 `tabs/db/routine/ShellDBFunctionDesignTab` 与 `ShellDBProcedureDesignTab`（+ Controller/FXML），契约 `db/routine/ShellFunctionTarget`/`ShellProcedureTarget`/`ShellRoutineTarget`；公共注释 Tab 恒留，高级面板按 `functionAdvancedFxml()`/`procedureAdvancedFxml()` 动态加载且控制器/FXML 放各自 `tabs/<db>/{function,procedure}/`。参数表统一显示 mode，函数下拉只有 IN；charset/collation 仅 MySQL/MariaDB。保存必须写回参数列表、DB2 specificName、PG/SQLServer 的 originalParams/originalReturnParam；PG 输出参数要经 `ShellPostgresqlHelper.normalizeFunctionBody` 去掉默认模板里的 `RETURN 0;`。高级面板 characteristic token 用带下划线写法（`PARALLEL_ENABLE`/`RESULT_CACHE`），生成器按此识别。旧 7 方言设计页 Java/FXML 均原路径全文注释保留。

## Linux 中文输入（WorkBuddy 沙箱）
- JavaFX 24+ 走 GTK_IM_MODULE=ibus；容器/沙箱 PID 命名空间看不到宿主 `IBUS_DAEMON_PID` 时，ibus 客户端丢弃 `~/.config/ibus/bus/*-unix-<DISPLAY>` 里的地址，输入框只收拼音。不要靠改 JFX 版本或 `GDK_BACKEND=x11` 解决。
- 最终修复：`EasyShellBootstrap.main` 在 JavaFX toolkit 前调用 `cn.oyzh.common.system.ImeEnv.install()`（**已下沉到 base-common 作通用组件**，原 `ShellImeEnv`/`ShellImeNative` 移入 easyshell 的 `src/main/java-disabled` 留存；`ImeNative` 用 FFM 调 libc setenv；用 `OSUtil.isLinux()` 判断），IDEA/mvn/jar/jpackage appimage/deb/rpm/双击启动通用。**空字符串变量按缺失处理，`setenv` overwrite 必须为 1**；只 Linux + DISPLAY 生效。`IBUS_ADDRESS` 为空即一律用 bus 文件真实地址覆盖写入，**不要按「ibus-daemon PID 可见就跳过」**（当前 shell 会把 `IBUS_ADDRESS` 显式导成空串，libibus 见到环境变量哪怕是空串就不再读 bus 文件）。
- **双击启动关键差异**：GNOME 会话给双击程序注入 `XMODIFIERS=@im=none`、`GTK_IM_MODULE=xim`/`QT_IM_MODULE=xim`，这些都是「已设置但禁用输入法」，只判断非空会漏。修复用 `xmodifiersReady()`（含 `@im=none` 视为未配置）、`imReady()`（`xim`/`none` 视为未配置）纠正为 ibus。两处同步：base-common `ImeEnv`、base-pkg `ImeAgent`（agent 兜底默认关闭）。
- 内存实测：无修复约 31.7MB RSS；javaagent 约 43.7MB（+12MB）；应用启动期方案约 34.0MB（+2~3MB）。`base-pkg` 的 javaagent 保留但默认关闭（`-Deasyshell.ime.agent.enabled=true` 才启用）。
- 兜底工具：`tools/run-with-ime.sh`、`ime-environment.conf`（xim）、`setup-idea-ime-jdk.sh`、`patch-packaged-ime.sh`，仅供老包/特殊环境。`dev.README.md` 已同步。
- 打包：Packer 压缩后**会删除 `dest/out/` 目录**，只留 `EasyShell_v*.tar.gz`；重打包后用户运行目录需用新 tar.gz 重新解包覆盖。打包脚本 `RealPackVerify.java` 里 toml 路径硬编码。

## i18n 与文案
- easyshell `i18n_*.properties`：ASCII + `\uXXXX` + LF，8 语言键/占位一致，`%s` + `ShellI18nHelper.text`；base-i18n：单字 `base_i18n_*`、组合 `base.compound.*`，`{0}` + `I18nHelper.withArgs`，latin-1 + CRLF。表设计校验提示带对象名；无 i18n 资源模块异常消息一律英文。

## Docker 数据库初始化脚本
- 参考基线 `docker/postgresql/init.sql`；三张默认表 `object_test`（2 自引用外键/2 检查/2 显式索引/2 触发器）、`trigger_target`（审计目标）、`complex_types`（复杂类型+样例数据）。对象统一命名 `fn_add/fn_label`、`sp_noop/sp_reset_status`、`seq_object/seq_audit`、`v_object_test/v_trigger_target/v_complex_types`；事件仅 MySQL/MariaDB（2 个）。
- 独立类型对象按方言能力补齐：PG `mood`+`t_address`(复合)+`t_code`(DOMAIN)；达梦 `type_address`(对象类型→ALL_OBJECTS 显示 CLASS)+`type_code_list`(集合→TYPE)，用 `CREATE OR REPLACE TYPE` 幂等；Oracle 11g/23c `T_ADDRESS`+`T_CODE_LIST`（需 `GRANT CREATE TYPE`，重跑 drop 类型要吞 ORA-04043/-942）；SQL Server `SSN`(别名)+`PHONE_LIST`(表类型)；DB2 `T_CODE`/`T_AMOUNT` DISTINCT TYPE。MySQL/MariaDB/H2/SQLite 没有可在 EasyShell 展示的独立 TYPE 树，只在脚本头注明，不伪造。
- 已有容器的数据卷不会自动重跑 `init.sql`；用户看到「MySQL 没函数/达梦没类型」往往是旧容器状态，不是脚本缺对象。手动重跑前注意 MySQL/SQLServer/Oracle/DB2/H2 脚本会 DROP 同名业务表（有数据先备份），达梦/PG 脚本是 IF NOT EXISTS/OR REPLACE 可安全重跑。
- 验证方式：MySQL 真机（改造库名后跑 init.sql，确认 2 函数/2 过程/2 事件）、SQL Server 真机（改造库名后跑 init.sql，确认两个类型+触发器，跑两遍幂等）、达梦 25237 真机（整脚本执行，类型显示为 CLASS/TYPE）、H2 jar RunScript、Python sqlite3；Oracle/DB2 容器未启动，只做语法审查。

## 已知环境遗留失败
- `fx-plus:1.3.8` 依赖的 `XMLReader` 在 `base-common:1.0.5` 缺失 → 11 个 FXML/架构测试失败；`I18nResourceIntegrityTest#zhTwDoesNotContainKnownLegacyTerminology`；`MongoComplexDataIntegrationTest` 7 个无 JavaFX 失败。
