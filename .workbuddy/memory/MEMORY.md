# easyshell 项目长期记忆

> 详细场景表/基线/夹具坑见 skills/database-integration-testing/SKILL.md 与 references/*.md，本文件只留硬性规则与高频坑。

## 协作（硬性）
- 禁全量 mvn test；只跑定向 `mvn -o -Dtest=A,B,C test`。未经明确指令禁止 commit/push，授权只对应一次提交，提交前汇报范围。
- 不删旧代码：整段 // 注释+取代说明；架构断言前 stripComments。全注释源码移 java-disabled/，旧页原目录全文注释。
- 改 base-common/base-i18n/base-zookeeper/fx-db 后 `mvn -o -pl <模块> -am -DskipTests install`；改 fx-base 后 `mvn -o -pl fx-plus -am -DskipTests install`。
- `-Dtest=` 仍编译全部测试源码；陈旧测试用 `-Dmaven.test.skip=true` + javac/JUnitCore 单跑。真库按 seed provider id 取驱动，缺失放 jar+meta.json 到 `~/.easyshell_dev/drivers/<id>-remote-<version>/`；独立 live 测试调 `qa.JavaFxToolkitSupport.ensureStarted()`。

## 架构/UI
- 9 JDBC 方言迁 cn.oyzh.easyshell.<feature>/<layer>；DBClient 按方法名+形参精确覆写；SQLServer 无会话级 schema；关库/模式走 ShellDBScopeTabUtil.scopeTabs()；DDL 成功后刷新 queryArea/target。
- 设计页 ShellDBTableDesignTab / 9 方言视图页 / 7 方言函数过程页。无头 dialog 强依赖 FXML+MessageBox，改测背后纯业务工具/DTO。信息页 loadXxxInfo 用 loadInfoDirect 禁嵌套 runOnFx，树层级 scope→group→object 且 tree.setClient，方言覆写反向验证要破坏方言实现，无例程/主键索引显式 SKIP。
- `StageManager.showMask` 的 callback 由 EmbeddedMask 在后台线程跑；设计页在回调里读写控件必须 `FXUtil.runWait(...)` 切回 FX 线程（函数设计页 init/save 已改），否则失败后 initInfo 抛 Not on FX application thread 掩盖真实错误。
- 对象/分组树菜单统一基类：表与视图导出入口都在「分隔符后、克隆前」（分组在刷新后）；只加菜单不够——导出页 `exportObjects` 多数方言只列表，视图必须走 `exportViewObjects`（默认复用 `objects(VIEW)`）+ `viewObjects` prop 才选得到视图。H2/SQLite 曾用 appendMenuItems 补菜单，基类统一后需注释旧行避免重复。

## 方言关键坑
- 表变更判定用 isXxxChanged() 非 hasXxx()；空注释归一 null；DBFiledTypeComboBox 忽略大小写。外键 dbName：纯库级填库名、库+模式填 schema 且 selectColumns/selectTablesSimple 的 dbName 留空。
- H2 外键的 referencedDatabase 实为“引用模式”（设计页隐藏该列），getter 必须回退 显式→schema→dbName→连接默认 schema；引用表下拉和 DDL 都依赖它。SHOW CREATE 解析保留 REFERENCES 的 schema 段，未写模式的旧 DDL 回退当前表模式。
- DB2：DROP COLUMN/类型/长度/精度/生成变更置 REORG PENDING，REORG 在列变更后索引前；ADMIN_CMD 用 execute()；主键/唯一键须 NOT NULL；catalog 回退 null 且关闭前提交，不提交 -4471 挂连接。索引方式只普通+CLUSTER（methodItems() 钩子覆写）。RESTRICT≠NO ACTION（catalog R/A），DDL 不能吞 RESTRICT。视图可更新性以 SYSCAT.VIEWS.READONLY 为准。触发器 -206 a2 非 bug。LUW 11.5.8 例程不支持 AUTHID/SQL SECURITY（-104），函数/过程高级面板安全性控件已停用，SYSCAT.ROUTINES 无 SECURITY_TYPE 列，别用 DDL 文本回退解析。标量函数返回值在 SYSCAT.ROUTINEPARMS 是 ORDINAL=0/ROWTYPE='C'，listRoutineParam 不能只取 ORDINAL>0；映射 position=0+OUT 供 Db2Function#setParams 回填，表函数 ROWTYPE='R' 行与过程 ORDINAL=0 行排除。
- 转储→运行SQL外键坑：`selectForeignKeyTables(database, schema)` 方法体用第2参 schema，模式级方言必须传 `(null, schema)`；达梦/Oracle 的 `sortTablesInHandler` 曾传反成 `(schema,null)` 致依赖图空、子表排在父表前、运行文件报「被引用表不存在」。达梦外键列自动建 `INDEX\d+` 系统索引（≠约束 INDEX_NAME），dumpIndex 需按「名字 INDEX\d+ 且列集合==外键列」跳过，否则运行文件 `CREATE OR REPLACE INDEX` 报「无效的索引名」。运行文件异常只进 messageHandler 不抛出，矩阵须收集消息断言零异常。单表带FK转储不含父表→纯空库无法还原属固有限制(显式SKIP)，须目标库预建父表+父行。
- 达梦：DDL 隐式提交不可回滚（rollback 无效）——约束变更必须「先建后删」否则中途失败丢旧对象。检查约束临时名 ADD→DROP→RENAME、触发器 CREATE OR REPLACE 已防护；索引曾先 DROP→CREATE 丢旧→改 CREATE OR REPLACE INDEX（失败保留旧、成功原子替换，改名先 REPLACE 后 DROP 旧）；外键曾先 DROP→ADD 丢旧→改临时名 ADD 校验→不同列 DROP 旧→RENAME（同列 ADD 会自动移除旧故跳过 DROP；同名 ADD 必冲突）。真库语义：CREATE OR REPLACE INDEX 失败保留旧/改列生效；临时名 ADD FK 同列自动移除旧、不同列共存；RENAME CONSTRAINT 可用。矩阵 DamengConstraintLossMatrixTest 真库 13 PASS（DDL6+失败4含检查/触发器对照+正常3），反向回退先删后建 6 处精确失败。CURRENT_TIMESTAMP 回读无括号；NOMINVALUE 三步改序列。
- 达梦转储/传输/运行SQL：位图索引内部表 `BM$_<数字>`（+触发器 `BM$_TRG_<数字>`）在 ALL_TABLES 里 GET_DDL 能导出但用户 CREATE 报「无效的表名」——selectTables/selectTriggers 必须 `NOT LIKE 'BM$%'` 从源头过滤；**普通表也是 IOT_TYPE='IOT'，不能按 IOT 过滤**，只能按 BM$ 名字前缀。自引用外键的 `SREF_CON_TRIG..._AS`（语句级内部触发器）在 SELECT 无 ORDER BY 子行先落盘时报 -2672：传输在运行数据前、运行SQL文件在首次 INSERT 该表时 DISABLE 自引用约束，全部数据落盘后统一 ENABLE；**不能按单批次禁用/启用**（子行父行可能不同批），finally 必恢复。旧转储文件里的 BM$_ 语句（含多行 CREATE 块）运行时按 `containsBitmapInternalObject` 跳过。工具方法集中 ShellDamengUtil。矩阵：matrix §17.3/§17.4，DamengBitmapInternalTableTest+DamengRunSqlSelfRefTest。
- SQLite 删列重建过滤 isDeleted()；CHECK/FK 走 table.constraints，索引/触发器走 definition；DDL 参与事务且自动提交连接不能 commit。PG 失败语句致事务 aborted 故唯一表名不预 DROP；money setString，序列 SELECT LAST_VALUE 无 ORDER。SQLServer DROP VIEW 不带库名、中文列 NVARCHAR、双连接 READ_UNCOMMITTED、truncate 先查 isAutoIncrement 再 RESEED。
- 记录过滤器 value() 的 valueBox==null 必须返回 setValue()（否则 NAME='='）。executeSql() 保存 autoCommit、执行期自动提交、finally 恢复。方言差异收在 DialectProfile/RecordDriver 能力方法，别散落 driver.id()。query-timeout 探针用元数据 getDatabaseProductName 别用 SELECT 1。

## 产品修复速记
- DDL：H2 SHOW CREATE 恢复 constraints 做 DROP/ADD；SQLServer DROP VIEW 去库名；24 个 DDL 生成器过滤 deleted 参数；Oracle 编译异常附 ALL_ERRORS；H2/PG 序列改范围补 START WITH；ShellSequenceUtil.validateSequence 拒步长0/min>max；SQLite 视图改 BEGIN/COMMIT 失败回滚。Oracle/达梦函数 create 生成器必须 `CREATE OR REPLACE FUNCTION`（裸 CREATE 同名报 ORA-00955/对象已存在），与 alter 路径一致；矩阵 `function-create-existing-name-replaces` 覆盖四方言。
- Oracle 例程签名类型走 `OracleRoutineParam.routineType`：BIGINT→NUMBER（**不是**表列的 NUMBER(19)，PL/SQL 不接受受约束类型，否则 PLS-00103）、JSON→CLOB；BIGINT 返回值 DDL 能执行但对象 INVALID（PLS-00201），必须用 ALL_OBJECTS.STATUS 验收。详见参考矩阵 §47。
- 数据/SQL：ShellDataFileUtil 去 BOM 保留 SQL 字面量 CR；SQLServer LF 拆批+N'...'；ShellDataJsonTypeFileReader 保留 BigDecimal；传输 handleFailure(ex,isContinueWithErrors())，PG 失败分页 break；Oracle/达梦 DDL 错误需在 result 层识别补偿。
- 达梦自引用外键传输「违反引用约束 SREF_CON_TRIG..._AS」：达梦自引用 FK 用语句级内部触发器，`SELECT *` 无 ORDER BY 按索引返回（CLUSTER INDEX on NAME 时子行在前），传输分页读→addBatch 子先父后必失败（源数据其实是完整的，别再误判为孤立数据！）。修复：`ShellDamengUtil.selectSelfReferenceConstraintNames`（selectForeignKeys 找 referencedTable==本表）+ `constraintDdl`；`ShellDamengDataTransportHandler.transportTable` 数据段 try/finally：DISABLE 自引用约束→插入→finally ENABLE（完整数据校验过）。SET CONSTRAINTS DEFERRED 达梦不支持。测试夹具复现子先父后须 `CONSTRAINT PK NOT CLUSTER PRIMARY KEY`+`CREATE CLUSTER INDEX ON NAME`（否则按 PK 返回父先子后不触发）。运行 SQL 文件场景已于 2026-12-14 修复：首次 INSERT 时 DISABLE、整文件回放结束统一 ENABLE，不再依赖 dump 父先行。
- 达梦转储 SQL 运行：系统自动索引名 `INDEX`+数字（PK/U/FK 约束建、GENERATED='Y'，随建表生成/目标库改名/禁按旧名 DROP 或 REPLACE）不能当普通索引写出——`ShellDamengUtil.isSystemGeneratedIndexName` 识别，`dumpIndex` 连同约束索引一起跳过（`selectConstraintIndexNames` 仅过滤 P/U 且 FK 约束 INDEX_NAME 与 ALL_INDEXES 实际名对不上，不可靠）；`dumpSequence` 必须像 transportSequence 一样调 `normalizeSequenceCreateDdl`（值推进后 GET_DDL 出 START WITH<MINVALUE 冲突，回放 -3605）。外键排序 bug 见前：sortTablesInHandler 传 (null,schema)。「违反引用约束 SREF_CON_TRIG」的“源数据孤立引用”旧定性已更正为工具 bug（自引用外键子行先落盘），见 2026-12-14 日志与 §17.2。反向验证+9工作流回归见 §17.1 矩阵。
- 查询/刷新：doRun/explain 用 hasQueryResult(isSuccess&&!columnList().isEmpty()) 开结果 tab；7 分层方言 refreshIndex 末尾补 invalidateOtherScopes 修跨库/模式补全对象不出现（H2/SQLite 免）。库/模式能力差异由 ScopeCapability 建模、不支持显式 SKIP。
- Oracle 函数列表刷新返回值丢失：selectFunctionsSimple(full=false) 的 source 不能以 null 覆盖树上已有 params/returnParam/definition；OracleFunction.copy 以 params!=null 判 full，simple 只刷轻量字段；克隆函数回读也走 functionParam(full=true)。
- 重命名 tree/tab 一致性：设计页与 tree 共享 DB 对象，rename 事件同步派发时对象尚未改名。各 tab 加 reloadRenamed(newName)→controller 先 setName(newName)（表=tableName/originalName、H2例程/序列=originalName、事件=event）+newData=false 再同步 initInfo()，禁止 closeTab（关闭会让 TabPane 落到相邻旧 tab）。八类对象×9 方言 on*Renamed 已接入；H2 用 reloadXxxDesignTab(s) 辅助。详见 2026-12-13 日志。

## 驱动
- 跨方言 DDL 隐式提交约束丢失排查（真库）：达梦/Oracle 索引+外键先删后建失败即丢；MySQL/MariaDB 外键丢但索引单条 ALTER 原子安全；PG/SQLServer/DB2 DDL 事务性安全。Oracle 同列禁两索引(ORA-01408)/两外键(ORA-02275)，达梦 REPLACE/临时名方案不可套用。详见参考矩阵 §37。
- dev ~/.easyshell_dev/drivers、prod ~/.easyshell/drivers；drivers.json targets serverMin/serverMaxExclusive；协议库 compile+spring excludes，JDBC provided；默认只对已装，协议要重启，旧 ZK→zookeeper。mosh 锚点用 com.google.protobuf.ByteString，bcprov 留包内。

## QA harness
- qa/DbDriver+Scenario+CoverageMatrix+ScenarioAssert，PASS/FAIL/SKIP 无静默跳过；连接从导出 json 注入 env（PG_*/MYSQL_*/MARIADB_*/DAMENG_*/SQLSERVER_*/DB2_*），密码不回显；达梦 schema 用 prop("dameng.schema","DAMENG_SCHEMA",USER)。
- 反向验证硬要求：篡改关键断言必须精确 expected/actual 失败，恢复后全绿。并行 mvn compile/clean 会删 target/classes 致 NoClassDefFoundError，构建稳定后联合运行全绿。
- 非SQL数据流转矩阵 `qa/nosql/full/NoSqlDataFlowMatrixTest`（21场景）走 NoSqlFullSupport 模板，真服务端口 redis16379/valkey16380/zk2181/mongo27017。Valkey export 曾漏 XML 转义（含 &<> 值致导入 StAX ParseError），已补 escaped()（XmlUtil.escape）；过滤 XML 非法控制字符时勿按单 char 排除 0xD800-0xDFFF，否则 emoji 代理对丢失。ZK 导入导出按 charset 文本编解码，非UTF8二进制仅 transport 可保真（文本往返显式 SKIP）。qa-valkey 9.1.3 无 RedisJSON(JSON.SET 不可用)。详见参考矩阵 §40。
- 查询输入卡顿根因：补全索引加载异步但判重用 isLoaded()，加载窗口期恒 false，编辑器每次按键都再启动 loadScope 线程堆积打爆连接池。修复用 `ShellQueryIndex(.Scope)` 的 CAS `tryBeginLoad/endLoad`（库列表 `tryBeginDatabasesLoad/endDatabasesLoad`），9 方言 useScope/H2-SQLite activateIndex 占用+finally 释放；`refreshIndex` 强制刷新不走 CAS。既有 activate-idempotent 只测加载完成后，覆盖不到窗口期。端到端 `qa/query/QueryTypingLoadOnceLiveTest` 用 loadCount 断言连续 N 次激活只加载一次。详见参考矩阵 §21。
- 基线遗留：`QueryIndexScopeTest.queryPageActivatesIndexScope:144` 断言找 `editor.setScopeName(this.indexScope)`，但 HEAD 源码已是 `editor.bindCompletion(this)`，改动前即失败，勿误判为本次回归。

## 其他
- Linux 中文输入 toolkit 前 ImeEnv.install()；打包只留 EasyShell_v*.tar.gz。i18n：easyshell ascii+\uXXXX+LF+%s，base-i18n latin-1+CRLF+{0}，8 语言。Docker 基线 docker/postgresql/init.sql 旧卷不自动重跑。
- 遗留：base-common:1.0.5 缺 XMLReader 致 11 FXML 测试失败。注：原记“MongoComplexDataIntegrationTest 7 个无 JavaFX 失败”中两例其实是真 bug（`MongoColumn.copy()` 丢 name/type 致数据页整表空白，2026-12-13 已修复，见当日日志），全类现 25/0/0。
