# easyshell 项目长期记忆

## 协作（硬性）
- 禁全量 mvn test；只跑定向 mvn -o -Dtest=A,B,C test。未经明确指令禁止 commit/push。
- 不删旧代码：整段 // 注释+取代说明；架构断言前 stripComments。全注释源码移 java-disabled/，旧页原目录全文注释。
- 改 base-common/base-i18n/base-zookeeper/fx-db 后 mvn -o -pl <模块> -am -DskipTests install；改 fx-base 后 mvn -o -pl fx-plus -am -DskipTests install。
- -Dtest= 仍编译全部测试源码；陈旧测试用 -Dmaven.test.skip=true + javac/JUnitCore 单跑。真实库按 seed provider id 取驱动，缺失放 jar+meta.json 到 ~/.easyshell_dev/drivers/<id>-remote-<version>/；独立 live 测试调 qa.JavaFxToolkitSupport.ensureStarted()。

## 架构/UI
- 9 JDBC 方言 + http/ssh/valkey/redis/zk 迁 cn.oyzh.easyshell.<feature>/<layer>、resources/<feature>/{tabs,fxml,popups}；未迁 mongo/ftp/sftp/rdp/vnc/s3/webdav、通用 db/connect/fx。
- DBClient 按方法名+形参精确覆写；SQLServer 无会话级 schema；关库/模式走 ShellDBScopeTabUtil.scopeTabs()；DDL 成功后刷新 queryArea/target。
- 设计页统一：ShellDBTableDesignTab、9 方言 ShellDBViewDesignTab、7 方言函数/过程页；旧页原路径全文注释。代理/跳板共用 ShellProxyProviderPane/ShellJumpProviderPane（FXML 属性需 getter；特例 protocolIndex=0/HTTP/RDP）。树节点 extra()="(n)" 无前导空格+DARKGREY，NAME_EXTRA_GAP=2。

## 方言关键坑
- 表变更判定用 isCommentChanged()/isTableSpaceChanged()（MySQL/MariaDB 加 isEngine/Charset/Collation/RowFormat/AutoIncrementChanged()），别用 hasXxx()；空注释归一 null；DBFiledTypeComboBox 忽略大小写。
- 外键 dbName：纯库级填库名、库+模式填 schema 且 selectColumns/selectTablesSimple 的 dbName 留空。
- PG IDENTITY 走 DROP IDENTITY、money setString、序列 SELECT LAST_VALUE FROM "schema"."seq" 无 ORDER、输出参数去 RETURN 0；达梦 CURRENT_TIMESTAMP 回读无括号。
- DB2：DROP COLUMN/类型/长度/精度/生成变更置 REORG PENDING，requiresReorg 含 isDeleted()，REORG 在列变更后索引前；CALL SYSPROC.ADMIN_CMD 用 execute()。
- SQLite 删列重建过滤 isDeleted()；CHECK/FK 走 table.constraints，索引/触发器走 definition；DBIndexSelectParam 第三参是索引名。H2 生成列 ALTER 不重建，SQLite 重建支持；H2/SQLite CREATE TABLE 过滤 isDeleted() 列。
- PG/Oracle/SQLServer/达梦不展示索引类型。SQLServer DROP VIEW 对象名不能带库名前缀。
- 记录过滤器 value()：valueBox==null 必须返回 setValue()，不能返回 condition.getValue()（会生成 NAME = '='）；9 方言已统一修复。
- executeSql() 保存原 autoCommit、执行期自动提交、finally 恢复（DB2/MySQL/MariaDB/Oracle/达梦已补齐）；DB2 不提交会 -4471 挂住连接。Oracle insertRecord() 显式 identity 只在空值/默认值时跳过。方言差异统一收在 DialectProfile/RecordDriver 能力方法，别散落 driver.id()。DB2 主键/唯一键必须显式 NOT NULL。

## 驱动
- dev ~/.easyshell_dev/drivers、prod ~/.easyshell/drivers；drivers.json targets 用 serverMin/serverMaxExclusive；协议库 pom compile+spring excludes+libraries 同步（不 provided），JDBC provided；默认只对已装，协议要重启，旧 ZK→zookeeper。

- mosh 已外置但只外置依赖：`base-mosh`/`ShellMosh*` 代码随包，`drivers.json` id=mosh 绑定 protobuf-java 4.35.1，锚点必须是 `com.google.protobuf.ByteString`（写 `org.mosh4j.*` 会让守卫误判类库可用、不引导安装）；bcprov 因 SSH/RDP/POI/启动常量仍留包内。
## QA harness与阶段基线
- qa/DbDriver+Scenario+CoverageMatrix+ScenarioAssert，PASS/FAIL/SKIP 无静默跳过；H2Driver/SqliteDriver；ScenarioAssert.checkThrows 供直接 JDBC 协议场景抛受检异常。
连接从导出 json 注入 env（PG_*/MYSQL_*/MARIADB_*/DAMENG_*/SQLSERVER_*/DB2_*），密码不回显；达梦 schema 用 prop("dameng.schema","DAMENG_SCHEMA",USER) 别硬编码 DEMO。
- 各阶段定向基线均 0 FAIL：表设计 438/0/19；记录页 9 方言共 405 PASS/0 FAIL/22 SKIP（本地 H2/SQLite 121/0/3）；组件生命周期联合 164/0/0；函数参数 PG12/MySQL等10/DB2 11/Oracle 8；定义安全 88/0/0；序列 45/0/0（本地13/0/13）；数据转储本地12/0/0、七方言各11/0/0；导入导出本地各22 PASS、七方言各22 PASS；数据传输本地各13/0/0、七方言各13/0/0；查询执行本地各13/0/0+UI tab4/0/0、七方言5方言各13/0/0+DB2/达梦各12/0/1(explain SKIP)；补全索引本地/七方言各10/0/4、跨作用域七方言各7/0/0；库/模式生命周期本地 H2 10/0/9+SQLite 0/0/19(只读)、真库 PG 19/0/0、SQLServer 16/0/3、其余五方言各7-8 PASS/0 FAIL；对象信息加载冒烟本地 10/0/6、真库7方言 0 FAIL(表/视图全PASS、函数/过程有例程则PASS、主键索引多方言SKIP、事件 MySQL/MariaDB PASS)。九方言数据工作流联合 90/0/9（DB2 联合态 provider 问题，单跑 9/0/0）；本轮补信息页 UI 绑定 6/0/0、库/触发器/序列/类型信息真库 7/0/0、表清空截断本地14/0/0+七真库8/0/0、对象事件链2/0/0、连接生命周期与驱动配置3/0/0；JDBC 协议矩阵九方言共81 PASS/0 FAIL/0 SKIP（本地18+七方言各9）。协议深挖 JdbcProtocolDeepTest 九方言5场景：本地10/0/2、七真库各5 PASS，8 tests/0 FAIL。终端冒烟 TerminalSmokeLocalTest+LiveTest 从真实树作用域构造面板走真实 handler+eval：本地各5 PASS、七真库各5 PASS，9 tests/0 FAIL。新增套件联合 59 tests/0 FAIL。

- 文件协议矩阵 qa/file：S3 五变体 60/0/0、WebDAV 三端点 27/0/0、SFTP 11/0/0、SMB 10/0/0；联合 7 tests/0 FAIL、矩阵 108 PASS/0 FAIL/0 SKIP。端点走 FileEndpoints + 导出 JSON，云凭据不落源码；COS 建桶追加 appId 用 bucket.getName()；无端口 https 按 443 探测；坚果云拒绝删目录（空目录也 403），子项清空后显式提示。新增经典案例：零字节、覆盖写、特殊字符名、空目录列举、S3 大小写敏感键、SMB 仅大小写改名（对标 litmus/s3-tests/smbtorture/rclone fstests）。
- 文件协议关键坑与产品修复：ShellWebdavClient.put() 缓冲 byte[] 且 put1/put2 每次新流（修 Digest/坚果云认证重试丢内容，put2 识别 "non-repeatable"）；ShellWebdavClient.getFullFilePath/getFullDirPath 用 URI 编码路径，修含空格文件名被 Sardine 拒（Illegal character in path）；ShellSMBFile.getFileSize 用 getEndOfFile() 非 getAllocationSize()；ShellSMBClient.rename 传同父目录完整 newPath 给 smbj（裸名会被解析到 share root）；SMB getStream 句柄进 delayFiles，清理前 closeDelayResources()；SFTP 无头 setHostKeyConfirmCallback(msg -> true)。反向验证 WebDAV 回读/特殊字符期望、SMB 大小/大小写改名条目数篡改均精确失败，恢复全绿。
- 真连接跑法见技能文档 §13；独立 JavaFX UI smoke 用 JavaFxToolkitSupport.ensureStarted() 共享 toolkit，反射驱动私有 doInit 须非 FX 线程，不无头驱动 save() 弹窗。
- 关键产品修复速记：DB2 REORG / ADMIN_CMD execute；H2 SHOW CREATE 恢复 constraints 做 DROP/ADD；SQLServer DROP VIEW 去库名；24 个 DDL 生成器过滤 deleted 参数；DB2 SPECIFIC 重载签名变化先 DROP；Oracle 编译异常附 ALL_ERRORS；H2/PG 序列改范围补 START WITH；ShellSequenceUtil.validateSequence 拒步长0/min>max；达梦 NOMINVALUE 三步改序列；ShellDataFileUtil 去 BOM 保留 SQL 字面量 CR；SQLServer LF 拆批+N'...'；ShellDataJsonTypeFileReader 保留 BigDecimal；传输处理器统一 handleFailure(ex, isContinueWithErrors())，PG 失败分页 break；Oracle/达梦 DDL 错误需在 result 层识别以补偿；SQLite 视图改 BEGIN/COMMIT 失败回滚；查询页 doRun/explain 用 hasQueryResult(isSuccess && !columnList().isEmpty()) 判定开结果 tab，非查询语句(DML/DDL)不开 tab——hasResult()实为 updateCount<=0&&count>0 对DML返回false，根因是无条件开tab不是hasResult；7 分层方言 refreshIndex 末尾补 invalidateOtherScopes，修跨库/模式 DDL 后其它作用域补全对象「不出现」（H2/SQLite 单作用域免）。库/模式能力差异（scopeLevel DATABASE vs SCHEMA，create/alter/rename/drop 真假有别）由 ScopeCapability 显式建模、不支持显式 SKIP；引擎限制非缺陷：PG 保留 pg_ 前缀、MySQL/MariaDB alterDatabase 改 charset 非改名、SQLServer 库改名不改物理 .mdf 致原名不可立即重建、Oracle createSchema 需口令且 database 当 schema 报 ORA-01435；「模式内能否建对象」探测须无副作用。信息页 loadXxxInfo 冒烟坑：禁嵌套 runOnFx(用 loadInfoDirect)、树层级须 scope→group→object 且 tree.setClient、方言覆写优先反向验证要破坏方言实现、主键索引/无例程显式SKIP。协议深挖坑：无时区 TIMESTAMP 不能跨 Calendar 断言相等（H2 重解释偏移、SQLite 忽略），同一 Calendar 写入读回才对；MySQL/MariaDB TIMESTAMP(3) 才有毫秒、PG 二进制用 BYTEA 非 BLOB、DB2 主键须 NOT NULL(-542)；query-timeout 连接存活探针用元数据 getDatabaseProductName 别用 SELECT 1(DB2/Oracle 缺 FROM)。终端冒烟坑：从 ShellTerminalTargets.of(树节点).newTerminalPane() 构造面板，走 TerminalManager.findHandler(name,input)+pane.eval()，全部 FX 线程；Oracle/达梦 show databases 为空改用 show schemas。详见技能文档 §12–§25。SQLServer truncateTable 先查 isAutoIncrement 再按 IDENT_SEED RESEED（原无条件 RESEED 0 且无 IDENTITY 表报错）；协议矩阵方言坑：SQLite DDL 参与事务且自动提交连接不能 commit、SQLServer 中文列用 NVARCHAR 且双连接用 READ_UNCOMMITTED 避免锁等待、DB2 元数据 catalog 回退 null 且关闭前提交、PG 失败语句致事务 aborted 故用唯一表名不做预 DROP、MySQL/MariaDB 导出库名空需回退契约库并 CREATE DATABASE。


## 其他
- Linux 中文输入 toolkit 前 ImeEnv.install()，空串按缺失、overwrite=1，IBUS_ADDRESS 按 bus 文件真实地址；别改 JFX/GDK_BACKEND。打包只留 EasyShell_v*.tar.gz。
- i18n：easyshell ascii+\uXXXX+LF+%s+ShellI18nHelper.text；base-i18n latin-1+CRLF+{0}+I18nHelper.withArgs，8 语言。Docker 基线 docker/postgresql/init.sql，旧卷不自动重跑。
- 遗留：base-common:1.0.5 缺 XMLReader 致 11 个 FXML 测试失败；MongoComplexDataIntegrationTest 7 个无 JavaFX 失败。
