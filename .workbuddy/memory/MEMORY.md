# easyshell 项目长期记忆

## 协作约定
- 禁全量 `mvn test`；只跑定向 `mvn -o -Dtest=A,B,C test`。未明确要求不 commit/push/tag；多仓库改动先汇报。
- 重构不删旧代码：整段 `//` 注释+取代说明；架构断言前先 stripComments。全注释源码默认移 `src/main/java-disabled/`，用户要求保留原路径的（视图/函数/过程/表集中化旧页）留原目录全文注释。
- 改 `base-common`/`base-i18n`/`base-zookeeper`/`fx-db` 后 `mvn -o -pl <模块> -am -DskipTests install`；改 fx-base 公共 UI 库后 `mvn -o -pl fx-plus -am -DskipTests install`。
- 测试坑：`-Dtest=` 仍编译全部测试源码；陈旧测试报错时用 `-Dmaven.test.skip=true` 编主代码后 javac+JUnitCore 单独跑（Git Bash `/tmp` 需 `cygpath -w`）。fx-base staged 的 `DBColumnKindComboBox` 误 import `cn.oyzh.easyshell.util.ShellI18nHelper` 致 fx-db 无法独立编译，.m2 的 fx-db jar 需用临时副本补该类。

## 驱动管理
- dev `~/.easyshell_dev/drivers`、prod `~/.easyshell/drivers`；版本目录只 meta.json，jar 在 `lib/<group>/<artifact>/<version>/`。
- `drivers.json`：maven/pom 带 `{version}`；同版本库写 `{version}`，无关库写死；`targets` 用 `serverMin` 含/`serverMaxExclusive` 不含；多版本用 `version`+`versions` 别拆。
- 主列表 8 列（名称/协议/已装/要求/默认/来源/状态/操作），按数据库类型一行（`ShellDriverItem#ofJdbcGroup` 合并 mysql/h2/mariadb/dm）；版本页逐线区分。列宽合计 ∈ [内容区-80, 内容区]，内容区=realWidth-62，当前合计 1014。
- 协议库靠接应用类路径（pom compile + spring-boot excludes + drivers.json libraries 三处同步），不要 provided；官方 zk 由 base-zookeeper 传递；JDBC 仍 provided。自动选择：默认→清单已装→已装最高；协议看 `representativeVersion`，JDBC 看 `ShellJdbcDriverDefaults`；多版本只有一套 `activeVersion`。
- 连接表单驱动 tab：JDBC=自动+已装，协议=只有自动；安装判断 `ShellProtocolDriverRegistry#installed`。安装页 `ShellDriverInstallGroup` 驱动下拉按类型合并，「服务器版本」按 `targets` 过滤，无范围显示「通用」；JDBC 范围回落 serverVersionMin/Max→minVersion/maxVersionExclusive→名称 `5.x`→通用；闭区间仅安装页显示 `2-2.5`。达梦清单只留 jre11（`dm-8-jre11`）。
- 「设为默认」只对已装版本；`driver-defaults.json`（旧 `protocol-defaults.json` 兜底）；JDBC 不重启，协议要重启。`ShellProtocolDriverGuard#verifyBeforeConnect`；旧连接 `ZK` 归一 `zookeeper`。

## MongoDB / ZooKeeper / Redis
- Mongo 三线：4.7.2（2.6+/wire2，默认，唯一支持 3.0~3.4）、4.11.5（3.6+/wire6，TLS+代理最低）、5.16.0（4.2+/wire8，删 streamFactoryFactory）；`policy=none`+targets。代理适配 base-mongodb `cn.oyzh.mongodb.proxy` 反射分派 Native/Legacy，4.7.2 不支持 TLS+代理；`ShellMongoDriverCompat` 反射读 VERSION，wire<6→4.7.2 否则 4.11.5；老镜像 `--platform linux/amd64` 且不支持 `--bind_ip_all`。
- ZK 原生 API 无 curator；3.9+ 连 3.4 需 ZkCompat；base-zookeeper 只留补丁类、官方 3.10 外置；drivers.json 3.10.0（3.5+）/3.4.14（<3.5 不写下限），老目录 loose 匹配+`LEGACY_IDS` 兜底。3.4.14 jar+补丁真机未验证。
- Redis（Jedis 8）：只用非废弃 API，实现 `ShellRedisClientV2`；`newConfig()` 显式 RESP2；`src/main/java/redis/clients/jedis/Protocol.java` 同包名定制升级需重建；CommandObjects 缺命令手搓 CommandArguments；集群 KEYS/DBSIZE/FLUSHDB 聚合。

## 树节点数量与 UI 公共库
- 数量统一主页 `ShellConnectGroupTreeItemValue` 口径：富文本+`extra()` 返回 `"(n)"`（无前导空格）+`extraColor()=Color.DARKGREY`。ZK 只 `getNumChildren()`；Redis/Valkey 键 `dbSize()`/`keyChildrenSize()` 追加过滤。适用主页连接分组、ZK/Redis/Valkey 节点+键+查询分组、Mongo 六类、db/value 十类、HTTP 集合/环境分组与集合请求数。
- fx-base `RichTreeItemBox` 常量 `NAME_EXTRA_GAP=2` 统一名称与 extra 间距（原 7px，用户要求改小且全局通用，不逐节点特例，开关 `compactExtra()` 已撤销）。非数量 extra 不改：`(ENUM/DOMAIN)`、`[激活]`、详情与未保存 `*`、Redis 类型色标。

## 特性包优先结构
- 9 JDBC 方言 + http/ssh/valkey/redis/zk 迁到 `cn.oyzh.easyshell.<feature>/<layer>` 与 `resources/<feature>/{tabs,fxml,popups}`；`FXConst.*_PATH+"<feature>/..."` 改绝对路径。ssh1/ssh2、redis/zk 旧 `terminal/*` 留作纪念，v2 迁 `redis/terminal`、`zk/terminal`；包名替换带 `(?![A-Za-z0-9_$])` 边界。测试源码目录不动只改 import/路径字面量。未迁移：mongo、ftp/sftp/rdp/vnc/s3/webdav、通用 `db`/`connect`/`fx`。

## 连接表单共享面板
- 代理/跳板页签已按 `ShellDriverProviderPane` 模式共用：`ShellProxyProviderPane`（`fx/proxy`）、`ShellJumpProviderPane`（`fx/jump`），46 个连接 FXML 只内嵌 `fx:id="proxyPane"/"jumpPane"`；控制器只留业务字段，调用 `validate()/configure()/getConfig()/isEnabledProxy()` 与 `getItems()/setItems()`。
- 代理面板按 `groupId="proxy"` 自管启停（子节点挂载后再 disable），保留 `proxyTab` 供校验失败切页；FXML 属性必须有 getter，否则 JavaFX 报 PropertyNotFoundException。特例：`protocolIndex="0"`（18 表单）、HTTP `setProtocolItems("HTTP")`、RDP `credentialsOnlyForPasswordAuth="true"`；更新页复用原代理配置保留 iid/id，跳板删除仍同步删存储。

## 数据库方言
- 9 客户端继承 fx-db `DBClient`，按方法名+形参精确覆写；SQLServer 无会话级 schema、connectionScope=DATABASE；字段类型名保留原始写法；数据工作流测试走 UI 入口；审计 `tools/dbclient-param-audit.py`。查询/终端/记录 tab 不继承方言 BaseTab，关闭库/模式走 `ShellDBScopeTabUtil.scopeTabs()`（H2 `closeSchemaTabs`）。
- 查询补全索引只在设计页对象变更事件刷新；SQL 执行 DDL 须在 `doRun` 成功后显式 `queryArea.activateIndex()`+`target.refreshIndex()`（`ShellDdlHelper.isDdl` 识别）。
- 视图设计页 9 方言统一 `tabs/db/view/ShellDBViewDesignTab`，契约 `db/view/ShellViewTarget<C>`（CRUD 用 `design*` 前缀；SQLite 根节点单独实现）。公共注释 Tab 恒留；高级 Tab 由 `viewAdvancedFxml()` 决定，null 从 `RichTabPane` 移除，FXML+控制器放各自 `tabs/<db>/view/`，仅 MySQL/MariaDB/PG/Oracle 有。H2 补全特化下沉 `ShellH2SchemaTreeItem#bindViewCompletion()`。旧页原路径全文注释保留（FXML `<!--...-->`）。
- 表设计页 9 方言统一 `tabs/db/table/ShellDBTableDesignTab`，契约 `ShellTableTarget` + `ShellDBTableDesignData`/`ShellDBModelUtil`/`ShellDBTableDesignTabUtil`；各库 `Shell<Db>TableOptionsController` 按 FXML 动态加载，旧页原路径全文注释保留。**表级变更判定**：`buildTable()` 先复制 `originalData()`+`currentData()` 再写界面值；ALTER 生成器用 `isCommentChanged()`/`isTableSpaceChanged()`（MySQL/MariaDB 还有 `isEngine/Charset/Collation/RowFormat/AutoIncrementChanged()`），不能用 `hasXxx()`；选项面板 `apply()` 只在值不同时 setter；空注释归一 null。测试 `TableAlterOptionChangeSqlTest`。
- 函数/过程设计页 7 方言（MySQL/MariaDB/PG/Oracle/SQLServer/DB2/达梦）统一 `tabs/db/routine/ShellDBFunctionDesignTab`/`ShellDBProcedureDesignTab`，契约 `db/routine/ShellFunctionTarget`/`ShellProcedureTarget`/`ShellRoutineTarget`；注释 Tab 恒留，高级面板按 `functionAdvancedFxml()`/`procedureAdvancedFxml()` 动态加载。参数表显示 mode，函数下拉只 IN；charset/collation 仅 MySQL/MariaDB。保存写回参数列表、DB2 specificName、PG/SQLServer originalParams/originalReturnParam；PG 输出参数经 `ShellPostgresqlHelper.normalizeFunctionBody` 去 `RETURN 0;`。characteristic token 用带下划线写法。旧页原路径全文注释保留。
- 外键「引用库/模式」：纯库级方言当 dbName，库+模式方言是 schema，`selectColumns`/`selectTablesSimple` 的 dbName 必须留空否则 PG 报 `FATAL: database "<schema>" does not exist`（`ShellDBForeignKeyControlHelper`）。
- `DBFiledTypeComboBox` 修类型误标变更：converter 大写展示，`select()` 命中项替换成调用方原文，`selectedItemChanged` 忽略仅大小写差异；别在调用处 `setIgnoreChanged`。继承 fx-plus `SelectTextFiled<String>`。
- MySQL/MariaDB 过程/函数「特征」只映射 `ROUTINES.SQL_DATA_ACCESS`+`IS_DETERMINISTIC`（`DETERMINISTIC <access>`），统一 `ShellRoutineCharacteristicUtil`。参数模式 `ShellDBParamModeUtil`：MySQL/MariaDB 过程 IN/OUT/INOUT、函数仅 IN；PG 过程 IN/OUT/INOUT；SQLServer IN/OUT；达梦/DB2/Oracle IN/OUT。
- PG：IDENTITY 列无 `pg_attrdef`，`DROP DEFAULT` 报 `is an identity column`，原列 IDENTITY 只走 `DROP IDENTITY`；`money` 列 `setParameter` 用 `setString`（`BigDecimal.toPlainString()`）；记录读写统一 `connection(database, param.getSchema())`；序列当前值直接 `SELECT LAST_VALUE FROM "schema"."sequence"`；序列不支持 ORDER，设计页复选框隐藏+Controller 禁用。
- 表设计索引校验：PG/Oracle/SQLServer/达梦设计页不展示「索引类型」，模型 `isInvalid()` 只校验名称与字段。
- 达梦时间戳默认值：DATA_DEFAULT 回读**无括号** `CURRENT_TIMESTAMP`；`DamengColumn.getDefaultValueFix()` 两种写法都认并归一为不括引号（否则变成 `'CURRENT_TIMESTAMP'` 导致 ALTER MODIFY 报错）；`DamengRecord.getRecordData()` 两种都跳过。测试 `DamengTimestampDefaultTest`。

## Linux 中文输入
- `EasyShellBootstrap.main` 在 JavaFX toolkit 前调 base-common `ImeEnv.install()`。**空字符串按缺失处理，setenv overwrite 必须为 1**；只 Linux+DISPLAY 生效。`IBUS_ADDRESS` 为空用 bus 文件真实地址覆盖，别按「ibus PID 可见就跳过」。双击 GNOME 注入 `XMODIFIERS=@im=none`/`GTK_IM_MODULE=xim`，用 `xmodifiersReady()`/`imReady()` 纠正为 ibus；同步 base-pkg `ImeAgent`（默认关闭）。别靠改 JFX 版本或 `GDK_BACKEND=x11`。兜底工具 `tools/run-with-ime.sh` 等，`dev.README.md` 已同步。
- 打包 Packer 压缩后删 `dest/out/`，只留 `EasyShell_v*.tar.gz`；用户需用新包重解覆盖。

## i18n / Docker / SQL 拆分器
- easyshell `i18n_*.properties`：ASCII+`\uXXXX`+LF，`%s`+`ShellI18nHelper.text`；base-i18n：`base_i18n_*`/`base.compound.*`，`{0}`+`I18nHelper.withArgs`，latin-1+CRLF。compound 用 `I18nResourceBundle.i18nString(KEY1,KEY2)`，8 语言 de/en/fr_FR/it_IT/ja_JP/ko_KR/zh_CN/zh_TW。无 i18n 资源模块异常消息一律英文。
- Docker 基线 `docker/postgresql/init.sql`；默认表 `object_test`/`trigger_target`/`complex_types`；命名 `fn_add/fn_label`、`sp_noop/sp_reset_status`、`seq_object/seq_audit`、`v_object_test/v_trigger_target/v_complex_types`；事件仅 MySQL/MariaDB。独立类型：PG `mood`/`t_address`/`t_code`，达梦 `type_address`/`type_code_list`，Oracle `T_ADDRESS`/`T_CODE_LIST`，SQLServer `SSN`/`PHONE_LIST`，DB2 `T_CODE`/`T_AMOUNT`；MySQL/MariaDB/H2/SQLite 无 TYPE 树。旧容器卷不自动重跑 init.sql；手动重跑前 MySQL/SQLServer/Oracle/DB2/H2 会 DROP 同名业务表（先备份）。真机通过：MySQL/SQLServer/达梦/H2/SQLite。
- SQL 拆分器（base-common）：整段执行报 `near 'CREATE TRIGGER...'` 先用 `SqlUtil.split(sql, SqlDatabase.X)` 排查。`BlockTracker` 已修：①`createCandidate` 只在语句首词 CREATE/ALTER 置位（避免 GRANT 权限列表误判）；②单语句例程体分号处置 `routineEnded=true`，复合体不受影响。测试 `SqlSplitterTest`。改 base-common 必须 install。
- 已知遗留：fx-plus 依赖的 XMLReader 在 base-common:1.0.5 缺失致 11 个 FXML 测试失败；`MongoComplexDataIntegrationTest` 7 个无 JavaFX 失败。
