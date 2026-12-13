# easyshell 项目长期记忆

> 详细场景表、基线与夹具坑见技能文档 `skills/database-integration-testing/SKILL.md`
> 及 `references/object-lifecycle-integration-matrix.md`（§12–§30），本文件只留硬性规则与高频坑。

## 协作（硬性）
- 禁全量 mvn test；只跑定向 `mvn -o -Dtest=A,B,C test`。未经明确指令禁止 commit/push；授权只对应一次提交，提交前先汇报范围。
- 不删旧代码：整段 // 注释+取代说明；架构断言前 stripComments。全注释源码移 java-disabled/，旧页原目录全文注释。
- 改 base-common/base-i18n/base-zookeeper/fx-db 后 `mvn -o -pl <模块> -am -DskipTests install`；改 fx-base 后 `mvn -o -pl fx-plus -am -DskipTests install`。
- `-Dtest=` 仍编译全部测试源码；陈旧测试用 `-Dmaven.test.skip=true` + javac/JUnitCore 单跑。真库按 seed provider id 取驱动，缺失放 jar+meta.json 到 `~/.easyshell_dev/drivers/<id>-remote-<version>/`；独立 live 测试调 `qa.JavaFxToolkitSupport.ensureStarted()`。

## 架构/UI
- 9 JDBC 方言 + http/ssh/valkey/redis/zk 迁 `cn.oyzh.easyshell.<feature>/<layer>`、resources/<feature>/{tabs,fxml,popups}；未迁 mongo/ftp/sftp/rdp/vnc/s3/webdav、通用 db/connect/fx。
- DBClient 按方法名+形参精确覆写；SQLServer 无会话级 schema；关库/模式走 `ShellDBScopeTabUtil.scopeTabs()`；DDL 成功后刷新 queryArea/target。
- 设计页统一：ShellDBTableDesignTab、9 方言 ShellDBViewDesignTab、7 方言函数/过程页；旧页原路径全文注释。代理/跳板共用 ShellProxyProviderPane/ShellJumpProviderPane（FXML 属性需 getter；特例 protocolIndex=0/HTTP/RDP）。树节点 extra()="(n)" 无前导空格+DARKGREY，NAME_EXTRA_GAP=2。
- 信息页 loadXxxInfo 冒烟坑：禁嵌套 runOnFx(用 loadInfoDirect)、树层级 scope→group→object 且 tree.setClient、方言覆写优先反向验证要破坏方言实现、主键索引/无例程显式SKIP。UI 绑定用 `FXMLLoaderExt.loadFromUrl` + 反射 invoke。无头 dialog 强依赖 FXML+MessageBox 弹窗，改测背后纯业务工具/DTO。

## 方言关键坑
- 表变更判定用 isCommentChanged()/isTableSpaceChanged()（MySQL/MariaDB 加 isEngine/Charset/Collation/RowFormat/AutoIncrementChanged()），别用 hasXxx()；空注释归一 null；DBFiledTypeComboBox 忽略大小写。
- 外键 dbName：纯库级填库名、库+模式填 schema 且 selectColumns/selectTablesSimple 的 dbName 留空。
- PG IDENTITY 走 DROP IDENTITY、money setString、序列 `SELECT LAST_VALUE FROM "schema"."seq"` 无 ORDER、输出参数去 RETURN 0；达梦 CURRENT_TIMESTAMP 回读无括号。
- DB2：DROP COLUMN/类型/长度/精度/生成变更置 REORG PENDING，requiresReorg 含 isDeleted()，REORG 在列变更后索引前；CALL SYSPROC.ADMIN_CMD 用 execute()；主键/唯一键须显式 NOT NULL；元数据 catalog 回退 null 且关闭前提交；DB2 不提交会 -4471 挂住连接。
- DB2 索引方式：CREATE INDEX 只支持普通+CLUSTER（BLOK 块索引由 ORGANIZE BY DIMENSIONS 自动生成，无 BITMAP/FUNCTION）。通用 DBIndexMethodComboBox 误把 DB2 与 Oracle 归组给 BTREE/BITMAP/FUNCTION，选后回显 BTREE（真 bug）→ ShellDBIndexBase 加可覆写 methodItems() 钩子、Db2Index 覆写为 ["","BTREE","CLUS"]；矩阵 Db2IndexMethodMatrixTest 5 PASS，反向验证退回 null 精确失败。本地 fx-db jar 落后源码时先 mvn -o -pl fx-db -am -DskipTests install。DB2 触发器 -206/SQLERRMC=a2 报障（日志 body insert into "t1"("a2")）：真库 catalog TEXT 与产品 API 回读均为 ("a")，全链路(selectTriggers/copyTrigger/buildTriggerDdl/triggerHandle/列改名)不改 trigger body 列引用，**非产品 bug**，a2 来自提交的 definition 内容；矩阵 Db2TriggerColumnRefMatrixTest 真库 4 PASS（含反向 a2 精确报 -206）。
- DB2 外键 RESTRICT≠NO ACTION（SYSCAT.REFERENCES.DELETERULE/UPDATERULE：R=RESTRICT、A=NO ACTION），DDL 生成不能把 RESTRICT 并入默认吞掉，否则建成 NO ACTION 且回显退化（真 bug）。建表/改表/重命名重建/SHOW CREATE 四路径都须显式输出 RESTRICT（deletePolicy/updatePolicy 只省 NO ACTION）；矩阵 Db2ForeignKeyDeletePolicyMatrixTest 真库 9 PASS，反向改回吞 RESTRICT 精确失败(expected R but was A)。
- SQLite 删列重建过滤 isDeleted()；CHECK/FK 走 table.constraints，索引/触发器走 definition；DBIndexSelectParam 第三参是索引名。H2 生成列 ALTER 不重建，SQLite 重建支持；H2/SQLite CREATE TABLE 过滤 isDeleted() 列。SQLite DDL 参与事务且自动提交连接不能 commit。
- PG/Oracle/SQLServer/达梦不展示索引类型。SQLServer DROP VIEW 对象名不能带库名前缀；中文列用 NVARCHAR 且双连接用 READ_UNCOMMITTED 避免锁等待；truncateTable 先查 isAutoIncrement 再按 IDENT_SEED RESEED（原无条件 RESEED 0 且无 IDENTITY 表报错）。
- 记录过滤器 value()：valueBox==null 必须返回 setValue()，不能返回 condition.getValue()（会生成 NAME = '='）；9 方言已统一修复。
- executeSql() 保存原 autoCommit、执行期自动提交、finally 恢复（DB2/MySQL/MariaDB/Oracle/达梦已补齐）。Oracle insertRecord() 显式 identity 只在空值/默认值时跳过。方言差异统一收在 DialectProfile/RecordDriver 能力方法，别散落 driver.id()。
- PG 失败语句致事务 aborted 故用唯一表名不做预 DROP；MySQL/MariaDB 导出库名空需回退契约库并 CREATE DATABASE；query-timeout 存活探针用元数据 getDatabaseProductName 别用 SELECT 1(DB2/Oracle 缺 FROM)。

## 产品修复速记（按主题，细节见技能文档）
- DDL/生成器：DB2 REORG/ADMIN_CMD execute/SPECIFIC 重载先 DROP；H2 SHOW CREATE 恢复 constraints 做 DROP/ADD；SQLServer DROP VIEW 去库名；24 个 DDL 生成器过滤 deleted 参数；Oracle 编译异常附 ALL_ERRORS；H2/PG 序列改范围补 START WITH；ShellSequenceUtil.validateSequence 拒步长0/min>max；达梦 NOMINVALUE 三步改序列；SQLite 视图改 BEGIN/COMMIT 失败回滚。
- 数据文件/SQL：ShellDataFileUtil 去 BOM 保留 SQL 字面量 CR；SQLServer LF 拆批+N'...'；ShellDataJsonTypeFileReader 保留 BigDecimal；传输处理器统一 handleFailure(ex, isContinueWithErrors())，PG 失败分页 break；Oracle/达梦 DDL 错误需在 result 层识别补偿。
- 查询/刷新：doRun/explain 用 hasQueryResult(isSuccess && !columnList().isEmpty()) 开结果 tab，非查询语句(DML/DDL)不开 tab；7 分层方言 refreshIndex 末尾补 invalidateOtherScopes 修跨库/模式 DDL 后其它作用域补全对象「不出现」（H2/SQLite 免）。
- 库/模式：能力差异(scopeLevel DATABASE vs SCHEMA、create/alter/rename/drop 真假)由 ScopeCapability 建模、不支持显式 SKIP；引擎限制非缺陷：PG 保留 pg_ 前缀、MySQL/MariaDB alterDatabase 改 charset 非改名、SQLServer 库改名不改物理 .mdf、Oracle createSchema 需口令且 database 当 schema 报 ORA-01435；「模式内能否建对象」探测须无副作用。
- 协议深挖：无时区 TIMESTAMP 不能跨 Calendar 断言相等(H2 重解释/SQLite 忽略)，同一 Calendar 写入读回才对；MySQL/MariaDB TIMESTAMP(3) 才有毫秒；PG 二进制用 BYTEA 非 BLOB；DB2 主键须 NOT NULL(-542)。
- 终端冒烟：从 ShellTerminalTargets.of(树节点).newTerminalPane() 构造面板，走 TerminalManager.findHandler(name,input)+pane.eval()，全部 FX 线程；Oracle/达梦 show databases 为空改用 show schemas；认证失败注入 setVerifyFailureCallback(c->null) 禁弹窗（默认 onVerifyFailure 走 FXUtil.runWait 弹模态阻塞无头）；setPtySize 防抖 sleep ~600ms；Windows 路径统一 /C:/...；无提示符 resolveWorkerDir 返回 null（非 bug）。
- 非 SQL：真服务端口 Mongo27017/ZK2181/Redis16379/Valkey16380，Redis/Valkey 用 ACL admin/123456(default 禁用)；ZK 单机 clusterNodes/getCurrentConfig 为空不断言、四字命令白名单 SKIP；Mongo connect 必须 setType(MONGO)+setMongoAuthDatabase+ShellMongoColumnUtil.init()，脚本用 db.getCollection('x') 不支持 getSiblingDB/getIndexes，索引用 listCollectionIndexes 回读；Mongo pane eval 是 JS 引擎，show dbs 走 findHandler+execute。夹具坑：zadd/geoadd/incrby 返回新增数、query GET 返回 byte[] 需 UTF-8 解码、Mongo listBucketNames 返回 "bucket.files"、dropDatabase 返回 boolean。
- ZK 三处修复：ShellZKQueryParam.getACL()/ShellZKDataUtil.addHistory()/ShellZKAddNodeController 用不可变 List.of 致 ZK3.10 validateACL 的 contains(null) NPE → 改可变 ArrayList；ShellZKClient.query() 补 isStat() 分支(checkExists)；ShellZKDataUtil.addHistory 父/叶子改 OPEN_ACL_UNSAFE(原 rd-only 致 NoAuth)，清理服务端残留 /_data_history。

## 驱动
- dev ~/.easyshell_dev/drivers、prod ~/.easyshell/drivers；drivers.json targets 用 serverMin/serverMaxExclusive；协议库 pom compile+spring excludes+libraries 同步（不 provided），JDBC provided；默认只对已装，协议要重启，旧 ZK→zookeeper。
- mosh 已外置但只外置依赖：`base-mosh`/`ShellMosh*` 代码随包，`drivers.json` id=mosh 绑定 protobuf-java 4.35.1，锚点必须是 `com.google.protobuf.ByteString`（写 `org.mosh4j.*` 会让守卫误判类库可用）；bcprov 因 SSH/RDP/POI/启动常量仍留包内。

## QA harness
- qa/DbDriver+Scenario+CoverageMatrix+ScenarioAssert，PASS/FAIL/SKIP 无静默跳过；H2Driver/SqliteDriver；ScenarioAssert.checkThrows 供直接 JDBC 协议场景抛受检异常。连接从导出 json 注入 env（PG_*/MYSQL_*/MARIADB_*/DAMENG_*/SQLSERVER_*/DB2_*），密码不回显；达梦 schema 用 prop("dameng.schema","DAMENG_SCHEMA",USER) 别硬编码 DEMO。
- 各阶段定向基线均 0 FAIL，完整数字基线见技能文档与每日日志：表设计/记录页/组件生命周期/函数过程/定义安全/序列/转储/导入导出/传输/查询/补全索引/库模式生命周期/信息冒烟/JDBC 协议矩阵与深挖/终端冒烟/非 SQL 与文件协议矩阵。
- 反向验证是硬要求：篡改关键断言必须以精确 expected/actual 失败，恢复后全绿，证明非空转。并行 mvn compile/clean 会删 target/classes 致 NoClassDefFoundError，与测试无关，构建稳定后联合运行全绿。

## 其他
- Linux 中文输入 toolkit 前 ImeEnv.install()，空串按缺失、overwrite=1，IBUS_ADDRESS 按 bus 文件真实地址；别改 JFX/GDK_BACKEND。打包只留 EasyShell_v*.tar.gz。
- i18n：easyshell ascii+\uXXXX+LF+%s+ShellI18nHelper.text；base-i18n latin-1+CRLF+{0}+I18nHelper.withArgs，8 语言。Docker 基线 docker/postgresql/init.sql，旧卷不自动重跑。
- 遗留：base-common:1.0.5 缺 XMLReader 致 11 个 FXML 测试失败；MongoComplexDataIntegrationTest 7 个无 JavaFX 失败。
