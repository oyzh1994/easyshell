# easyshell 项目长期记忆

> 详细场景表/基线/夹具坑/反向验证见 skills/database-integration-testing/SKILL.md 与 references/*.md（object-lifecycle 矩阵已 2600+ 行），当天细节见 .workbuddy/memory/YYYY-MM-DD.md。本文件只留硬性规则与最高频坑。

## 协作（硬性）
- 禁全量 mvn test；只跑定向 `mvn -o -Dtest=A,B,C test`。未经明确指令禁止 commit/push，授权只对应一次提交，提交前汇报范围。
- 不删旧代码：整段 // 注释+取代说明；架构断言前 stripComments。全注释源码移 java-disabled/，旧页原目录全文注释。
- 改 base-common/base-i18n/base-zookeeper/fx-db 后 `mvn -o -pl <模块> -am -DskipTests install`；改 fx-base 后 `mvn -o -pl fx-plus -am -DskipTests install`。
- `-Dtest=` 仍编译全部测试源码；陈旧测试用 `-Dmaven.test.skip=true` + javac/JUnitCore 单跑。真库按 seed provider id 取驱动，缺失放 jar+meta.json 到 `~/.easyshell_dev/drivers/<id>-remote-<version>/`；独立 live 测试调 `qa.JavaFxToolkitSupport.ensureStarted()`。
- 环境坑：IDEA 与 Maven 争用 target/classes 致 class 缺失/损坏（Tests run:0/NoClassDefFoundError/testCompile「程序包不存在」）；可靠办法=源码改完循环 `mvn -o -q -Dmaven.compiler.useIncrementalCompilation=false -Dmaven.test.skip=true compile` 到 exit=0 且 class>2800，再 javac 单测类 + JUnitCore 直跑。勿强杀 IDEA。
- 反向验证硬要求：篡改关键断言/修复必须精确 expected/actual 失败，恢复后全绿。

## 架构/UI
- 9 JDBC 方言迁 cn.oyzh.easyshell.<feature>/<layer>；DBClient 按方法名+形参精确覆写；SQLServer 无会话级 schema；关库/模式走 ShellDBScopeTabUtil.scopeTabs()；DDL 成功后刷新 queryArea/target。
- 设计页 ShellDBTableDesignTab / 9 方言视图页 / 7 方言函数过程页。无头 dialog 强依赖 FXML+MessageBox，改测背后纯业务工具/DTO。信息页 loadXxxInfo 用 loadInfoDirect 禁嵌套 runOnFx，树层级 scope→group→object 且 tree.setClient；方言覆写反向验证要破坏方言实现，无例程/主键索引显式 SKIP。
- `StageManager.showMask` 的 callback 由 EmbeddedMask 在后台线程跑；设计页在回调里读写控件必须 `FXUtil.runWait(...)` 切回 FX 线程（函数设计页 init/save 已改），否则失败后 initInfo 抛 Not on FX application thread 掩盖真实错误。
- 重命名 tree/tab 一致性：各 tab 加 reloadRenamed(newName)→controller 先 setName(newName)（表=tableName/originalName、H2 例程/序列=originalName、事件=event）+newData=false 再同步 initInfo()，禁 closeTab。八类对象×9 方言 on*Renamed 已接入；H2 用 reloadXxxDesignTab(s)。
- 可搜索+可选择输入框统一用 `cn.oyzh.fx.gui.text.field.SelectTextFiled<T>`（皮肤 SelectTextFiledSkin，文本实时过滤+候选下拉）：覆写 onTextChanged（containsIgnoreCase），选中回调 `selectedItemChanged(Consumer<T>)`，后台回调初始化候选须 FXUtil.runWait。

## 方言关键坑（详细场景/夹具/反向验证见 references 矩阵）
- 对象/分组树菜单统一基类：表与视图导出入口都在「分隔符后、克隆前」（分组在刷新后）；只加菜单不够——导出页 `exportObjects` 多数方言只列表，视图必须走 `exportViewObjects`（默认复用 `objects(VIEW)`）+ `viewObjects` prop 才选得到视图。H2/SQLite 曾用 appendMenuItems 补菜单，基类统一后需注释旧行避免重复。

### SQLServer connectByDatabase 作用域（最高发，矩阵 §6.1/§8.1/§17.5-17.7/§48/§50）
- `connectByDatabase()=true` 仅 SQLServer/MySQL/MariaDB；只有 SQLServer 是「按库连接（connection()=master）+ scopeLevel=SCHEMA」错位，`connection(database,null)` 才是目标库。总纲：凡按对象 dbName 建连接读/改对象（showCreateXxx/rebuild/drop/定义读取/克隆/rename/回读/identity 检测），selectXxx 与 helper 必须对称回填或传入 `setDbName(param.getDbName())`+schema，否则 conn(null) 落 master → definition not found / 找不到对象 / 克隆无反应 / 重命名 ambiguous / IDENTITY_INSERT 误判。**契约测试若 setDatabase(目标库) 会掩盖 bug，回归必须用不指定 database 的连接。** 已中招并修：moduleDefinition、renameObject、selectIndexes、selectTriggers、renameType、listRoutineParamByOid、selectTable/View/Sequence/Function/Procedure/Column/Check、insertBatch 的 identity helper。
- 外键「被引用模式」getter 回退链仅 显式→schema，禁止回退 dbName（dbName 是库名）；显式值由 `explicitReferencedSchema()` 暴露；initDesignForeignKey 仅对新增外键补写当前表 schema。设计页外键四控件（模式下拉/引用表下拉/被引用字段下拉/回读）凡 connectByDatabase + 凡取元数据（selectSchemas/TablesSimple/Columns）库名一律取 `foreignKey.getDbName()`，模式只进语句参数。selectForeignKeys 回读也 setDbName(database)。
- 例程签名变化 alert 生成 DROP;CREATE OR ALTER 同批报「'CREATE FUNCTION' must be first statement」→ 中间补 GO。
- 一张表只允许一个聚集索引、主键默认 CLUSTERED：建表/改表有 CLUSTERED 索引时主键须显式 NONCLUSTERED，showCreateTable 按 SYS.INDEXES.TYPE_DESC 回写；改表主键被 FK 引用（含自引用）须先删全部 FK→重建主键→建聚集索引→恢复 FK。索引方式只普通+CLUSTER（methodItems() 钩子）。
- 落盘：INSERT 显式 ID 须 SET IDENTITY_INSERT [schema].[table] ON；自引用 FK 子先父后报 FOREIGN KEY SAME TABLE → 传输/运行文件落盘前 NOCHECK、全部落盘后 WITH CHECK CHECK 恢复（数据完整才通过）。SELECT * 无 ORDER BY 会子先父后。中文列用 NVARCHAR、双连接 READ_UNCOMMITTED、truncate 先查 isAutoIncrement 再 RESEED、DROP VIEW 不带库名。

### 达梦（DDL 隐式提交不可回滚，约束变更必须「先建后删」，矩阵 §17/§37）
- 检查约束临时名 ADD→DROP→RENAME；触发器 CREATE OR REPLACE；索引 CREATE OR REPLACE INDEX（失败保留旧）；外键临时名 ADD 校验→不同列 DROP 旧→RENAME（同列 ADD 自动移除旧）。CURRENT_TIMESTAMP 回读无括号；NOMINVALUE 三步改序列。
- 位图内部表 `BM$_<数字>`+触发器 `BM$_TRG_<数字>`：GET_DDL 能导出但用户 CREATE 报「无效表名」→ selectTables/selectTriggers `NOT LIKE 'BM$%'` 源头过滤；普通表也是 IOT_TYPE='IOT'，不能按 IOT 过滤。旧文件 BM$_ 多行块跳过。
- 自引用 FK `SREF_CON_TRIG..._AS` 子先父后报 -2672：运行SQL文件/传输均首 INSERT 时 DISABLE、整批/整文件结束 finally ENABLE（不能按单批）；SET CONSTRAINTS DEFERRED 不支持。夹具复现子先父后须 `PK NOT CLUSTER PRIMARY KEY`+`CREATE CLUSTER INDEX ON NAME`。
- 转储SQL：系统索引名 INDEX+数字不可当普通索引写出（isSystemGeneratedIndexName + 连同约束索引跳过）；dumpSequence 须 normalizeSequenceCreateDdl。转储外键表排序传 (null,schema)，传反致子表先建报「被引用表不存在」。

### 其他方言
- H2：外键 referencedDatabase 实为「引用模式」，getter 回退 显式→schema→dbName→默认 schema；SHOW CREATE 恢复 constraints 做 DROP/ADD；删列重建过滤 isDeleted()。
- DB2：DROP COLUMN/类型/长度/精度/生成变更置 REORG PENDING，REORG 在列变更后索引前；ADMIN_CMD 用 execute()；主键/唯一键须 NOT NULL；catalog 回退 null 且关闭前提交（-4471 挂连接）；RESTRICT≠NO ACTION；视图可更新性看 SYSCAT.VIEWS.READONLY；触发器 -206 a2 非 bug；LUW 11.5.8 例程不支持 AUTHID/SQL SECURITY；标量函数返回值在 ROUTINEPARMS 是 ORDINAL=0/ROWTYPE='C'。
- SQLite：CHECK/FK 走 table.constraints、索引/触发器走 definition；DDL 参与事务且自动提交连接不能 commit。PG：失败语句致事务 aborted 故唯一表名不预 DROP；money setString；序列 SELECT LAST_VALUE 无 ORDER。
- Oracle：例程签名 BIGINT→NUMBER、JSON→CLOB（不是表列 NUMBER(19)，否则 PLS-00103），BIGINT 返回值须 ALL_OBJECTS.STATUS=VALID 验收（否则 INVALID）；编译异常附 ALL_ERRORS；函数 create 用 CREATE OR REPLACE FUNCTION；selectFunctionsSimple(full=false) 不用 null 覆盖 params/returnParam/definition。
- 记录过滤器 value() 的 valueBox==null 必须返回 setValue()。executeSql() 保存 autoCommit、执行期自动提交、finally 恢复。方言差异收在 DialectProfile/RecordDriver 能力方法，别散落 driver.id()。query-timeout 探针用元数据 getDatabaseProductName 别用 SELECT 1。

## 数据/SQL
- ShellDataFileUtil 去 BOM 保留 SQL 字面量 CR；ShellDataJsonTypeFileReader 保留 BigDecimal；传输 handleFailure(ex,isContinueWithErrors())，PG 失败分页 break；Oracle/达梦 DDL 错误需在 result 层识别补偿。
- DDL 24 个生成器过滤 deleted 参数；H2/PG 序列改范围补 START WITH；ShellSequenceUtil.validateSequence 拒步长0/min>max；SQLite 视图改 BEGIN/COMMIT 失败回滚。
- 查询/刷新：doRun/explain 用 hasQueryResult(isSuccess&&!columnList().isEmpty()) 开结果 tab；7 分层方言 refreshIndex 末尾补 invalidateOtherScopes；库/模式能力差异由 ScopeCapability 建模、不支持显式 SKIP。

## 驱动
- dev ~/.easyshell_dev/drivers、prod ~/.easyshell/drivers；drivers.json targets serverMin/serverMaxExclusive；协议库 compile+spring excludes，JDBC provided；默认只对已装，协议要重启，旧 ZK→zookeeper。mosh 锚点用 com.google.protobuf.ByteString，bcprov 留包内。
- 跨方言 DDL 隐式提交约束丢失（真库 §37）：达梦/Oracle 索引+外键先删后建失败即丢；MySQL/MariaDB 外键丢但索引单条 ALTER 原子安全；PG/SQLServer/DB2 事务性安全。Oracle 同列禁两索引(ORA-01408)/两外键(ORA-02275)。

## QA harness
- qa/DbDriver+Scenario+CoverageMatrix+ScenarioAssert，PASS/FAIL/SKIP 无静默跳过；连接从导出 json 注入 env（PG_*/MYSQL_*/MARIADB_*/DAMENG_*/SQLSERVER_*/DB2_*），密码不回显；达梦 schema 用 prop("dameng.schema","DAMENG_SCHEMA",USER)。
- 反向验证硬要求：篡改关键断言/修复必须精确 expected/actual 失败，恢复后全绿。并行 mvn compile/clean 会删 target/classes 致 NoClassDefFoundError，构建稳定后联合运行全绿。
- 非SQL数据流转矩阵 `qa/nosql/full/NoSqlDataFlowMatrixTest`（21场景）：redis16379/valkey16380/zk2181/mongo27017。Valkey export 补 escaped() XML 转义；过滤 XML 非法控制字符勿按单 char 排除 0xD800-0xDFFF（否则 emoji 代理对丢失）。ZK 文本编解码、非UTF8二进制仅 transport 保真（文本往返 SKIP）。qa-valkey 9.1.3 无 RedisJSON。
- 查询输入卡顿根因：补全索引加载异步但判重用 isLoaded()，加载窗口期恒 false，编辑器每次按键都再启动 loadScope 线程堆积打爆连接池。修复用 `ShellQueryIndex(.Scope)` 的 CAS `tryBeginLoad/endLoad`（库列表 `tryBeginDatabasesLoad/endDatabasesLoad`），9 方言 useScope/H2-SQLite activateIndex 占用+finally 释放；`refreshIndex` 强制刷新不走 CAS。既有 activate-idempotent 只测加载完成后，覆盖不到窗口期。端到端 `qa/query/QueryTypingLoadOnceLiveTest` 用 loadCount 断言连续 N 次激活只加载一次。详见参考矩阵 §21。
- 基线遗留：`QueryIndexScopeTest.queryPageActivatesIndexScope:144` 断言找 `editor.setScopeName(this.indexScope)`，但 HEAD 源码已是 `editor.bindCompletion(this)`，改动前即失败，勿误判为本次回归。

## 其他
- Linux 中文输入 toolkit 前 ImeEnv.install()；打包只留 EasyShell_v*.tar.gz。i18n：easyshell ascii+\uXXXX+LF+%s，base-i18n latin-1+CRLF+{0}，8 语言。Docker 基线 docker/postgresql/init.sql 旧卷不自动重跑。
- 遗留：base-common:1.0.5 缺 XMLReader 致 11 FXML 测试失败。MongoColumn.copy() 丢 name/type 致数据页空白已于 2026-12-13 修复。
