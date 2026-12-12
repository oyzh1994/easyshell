# easyshell 项目长期记忆

## 协作
- 禁全量 mvn test；只跑定向 mvn -o -Dtest=A,B,C test。禁止擅自提交。
- 不删旧代码：整段 // 注释+取代说明；架构断言前 stripComments。全注释源码移 java-disabled/，旧页留原目录全文注释。
- 改 base-common/base-i18n/base-zookeeper/fx-db 后 mvn -o -pl <模块> -am -DskipTests install；改 fx-base 后 mvn -o -pl fx-plus -am -DskipTests install。
- -Dtest= 仍编译全部测试源码；陈旧测试报错用 -Dmaven.test.skip=true + javac/JUnitCore 单跑。真实库按 seed provider id 取驱动，缺失放 jar+meta.json 到 ~/.easyshell_dev/drivers/<id>-remote-<version>/；独立 live 测试调 qa.JavaFxToolkitSupport.ensureStarted()。

## 架构/UI
- 9 JDBC 方言 + http/ssh/valkey/redis/zk 迁 cn.oyzh.easyshell.<feature>/<layer>、resources/<feature>/{tabs,fxml,popups}；未迁 mongo/ftp/sftp/rdp/vnc/s3/webdav、通用 db/connect/fx。
- DBClient 按方法名+形参精确覆写；SQLServer 无会话级 schema；关库/模式走 ShellDBScopeTabUtil.scopeTabs()；DDL 成功后刷新 queryArea/target。
- 设计页统一：ShellDBTableDesignTab、9 方言 ShellDBViewDesignTab（design* CRUD）、7 方言函数/过程页；旧页原路径全文注释。代理/跳板共用 ShellProxyProviderPane/ShellJumpProviderPane（FXML 属性需 getter；特例 protocolIndex=0/HTTP/RDP）。树节点 extra()="(n)" 无前导空格+DARKGREY，NAME_EXTRA_GAP=2。

## 方言
- 表变更判定用 isCommentChanged()/isTableSpaceChanged()（MySQL/MariaDB 加 isEngine/Charset/Collation/RowFormat/AutoIncrementChanged()），别用 hasXxx()；空注释归一 null；DBFiledTypeComboBox 忽略大小写变更。
- 外键 dbName：纯库级填库名、库+模式填 schema 且 selectColumns/selectTablesSimple 的 dbName 留空（PG FATAL database ... does not exist）。
- PG IDENTITY 走 DROP IDENTITY、money setString、序列 SELECT LAST_VALUE FROM "schema"."seq" 无 ORDER、输出参数去 RETURN 0；达梦 CURRENT_TIMESTAMP 回读无括号。
- DB2：DROP COLUMN/类型/长度/精度/生成变更置 REORG PENDING，requiresReorg 含 isDeleted()，REORG 在列变更后索引前；CALL SYSPROC.ADMIN_CMD 用 execute()。
- SQLite 删列重建过滤 isDeleted()；CHECK/FK 走 table.constraints，索引/触发器走 definition；DBIndexSelectParam 第三参是索引名。H2 生成列 ALTER 不重建，SQLite 重建支持。H2 选项面板表级约束 ALTER：client 从 SHOW CREATE 取同名约束写 originalData("constraints")，生成器 DROP/ADD CONSTRAINT；H2/SQLite CREATE TABLE 过滤 isDeleted() 列。
- PG/Oracle/SQLServer/达梦不展示索引类型。SQLServer `DROP VIEW` 对象名不能带库名前缀，`ShellSqlServerClient.dropView()` 只输出 `schema.view`/`view`，库仍由连接定位。
- 记录过滤器 `value()`：`valueBox == null` 时必须返回 `setValue()` 的值，不能返回 `condition.getValue()`（那是 `=`/`>=` 运算符文本，会生成 `NAME = '='`）；H2/SQLite 原本正确，PG/MySQL/MariaDB/SQLServer/Oracle/DB2/达梦已统一修复，`RecordFilterValueTest` 覆盖 9 方言。

## 驱动
- dev ~/.easyshell_dev/drivers、prod ~/.easyshell/drivers；drivers.json targets 用 serverMin/serverMaxExclusive；协议库 pom compile+spring excludes+libraries 同步（不 provided），JDBC provided；默认只对已装，协议要重启，旧 ZK→zookeeper。
## QA harness
- qa/DbDriver+Scenario+CoverageMatrix+ScenarioAssert，PASS/FAIL/SKIP，无静默跳过；H2Driver/SqliteDriver；运行 mvn -o -Dtest=TableDesignMatrixTest test，详见技能文档 §15。
- 27 场景（原 21 + round-trip-alter/sql-risk-lint/failed-alter-atomicity/schema-diff-exact/shadow-replay/large-data-rebuild）：SchemaSnapshot 结构快照、SchemaDiff 精确差异、DataFingerprint 数据指纹、SqlRiskScanner 规则码 lint；基线 410 PASS/0 FAIL/19 SKIP。
- PG 真库 lint lane：`PostgresqlSqlRiskLintLiveTest` 用 easyshell-pg:15432 验证 PG101/CONCURRENTLY/表设计预览/invalid index 清理，3/3 通过；普通 CREATE INDEX 预览仍命中 PG101，未自动改产品生成器。docker h2/sqlite 深度 init.sql 由 InitFixtureScenario 执行；PG/MySQL 完整 init.sql 由 Postgresql/MysqlInitScriptDeepLiveTest 初始化隔离库后改表；真实库连接从连接导出 json 筛本地/docker 经 env 传入。复合主键用表级约束，新增列 setCreated(true)。见技能文档 §15。
- JavaFX 设计器 UI smoke：`H2TableDesignUiSmokeTest`（2 用例）真实 H2 临时库 + ShellH2SchemaTreeItem，反射驱动私有 doInit（须非 FX 线程，内部 FXUtil.runWait）/alertParam/initPreview，覆盖 UI 表格改列→参数→预览→client.alertTable 落库→重开回读。save() 弹窗不无头驱动。toolkit 用 JavaFxToolkitSupport.ensureStarted() 共享。2/2 且连跑稳定。见技能文档 §12/§16。
- 真机真连接跑法：`/Users/oyzh/Desktop/EasyShell-连接-2026-12-05.json`（connects 按 name 索引，字段 host="ip:port"/user/password/database）→写临时 python 读它注入 env：PG_*、MYSQL_*、MARIADB_*、DAMENG_*、SQLSERVER_*、DB2_*（*_HOST/PORT/USER/PASSWORD，部分带 DATABASE），再 `mvn -o -Dtest=A,B test`。密码不回显。2026-12-12 重跑 4 批共 123 例全绿。达梦外键测试别硬编码 SCHEMA=DEMO（重开容器无此 schema），用 `prop("dameng.schema","DAMENG_SCHEMA",USER)` 取连接用户自身 schema。
- 记录页矩阵：`RecordMatrixTest` 16 场景 × H2/SQLite = **121 PASS / 0 FAIL / 3 SKIP**（SKIP：SQLite 只读视图写入、H2 纯 SQL 触发器、非 SQLite VIRTUAL 生成列 lane）；新增字段元数据/默认值/生成列/约束/触发器场景。`H2RecordUiSmokeTest` 4/4，真 FXML + target + add/apply/delete/filter/page，不调用 `init()`（遮罩异步会跨连接关闭产生噪声），直接 setField(target)+`doReload()`。PG 真库 lane `PostgresqlRecordLiveTest` 隔离 schema `easyshell_pg_record_live`，14 场景 + 视图分页/过滤 = **56 PASS / 0 FAIL / 1 SKIP**。联合定向 `mvn -o -Dtest=RecordFilterValueTest,RecordMatrixTest,RecordColumnMetadataTest,H2RecordUiSmokeTest,H2TableDesignUiSmokeTest,TableDesignMatrixTest test` 10/10 全绿（另含 121/410 矩阵）。详见技能文档 `record-page-integration-matrix.md`。
- 记录页测试要点：`putValue()` 不标 changed，更新必须 `getProperty(col).setChanged(true)`；无主键走 `updateByOriginal/delete(original)`；`DBUtil.buildCondition` 的 `joinSymbol` 属于前一条条件；SQLite DECIMAL/BOOLEAN 回读为 `99.75`/`1`，PG BOOLEAN 为 `t`，断言按数值/布尔语义比较。SQLite 简写 `col AS (expr) VIRTUAL` 必须识别为生成列并标记 virtual；`table_xinfo.cid+1` 写入 position。PG identity/serial 仅在空值或仍等于序列默认值时跳过 INSERT 列，显式值必须落库。
- 字段元数据回归：`RecordColumnMetadataTest` 无库覆盖 9 方言字段对象 PK/自增/生成/虚拟标记与字段信息标签；`RecordFilterValueTest` 覆盖 9 方言过滤器 `value()`。
- 记录页全方言真库基线：PG 56/0/1、MySQL 58/0/3、MariaDB 58/0/3、SQLServer 58/0/4、DB2 58/0/4、达梦 58/0/4、Oracle 59/0/3（合计 405 PASS/0 FAIL/22 SKIP）。方言差异统一收在 `DialectProfile`/`RecordDriver` 能力方法，别散落 `driver.id()`。DB2 主键/唯一键必须显式 NOT NULL（-542/42831）；测试夹具用 `primaryKeyColumnDdl()`。
- SQL 执行入口事务：`executeSql()` 应保存原 autoCommit、执行期自动提交、finally 恢复；DB2/MySQL/MariaDB/Oracle/达梦已补齐（PG/SQLServer 原有）。DB2 不提交会让 JCC 关闭连接报 -4471 并遗留活动事务，连续 DDL 互相挂住。Oracle `insertRecord()` 不得无条件过滤默认值序列列；显式 identity 只在空值或仍等于默认值时跳过。
- 组件生命周期矩阵：`qa/component/` 从真实 FX 树/设计页/查询主标签页出发，覆盖表/视图/索引/触发器/序列/函数过程/事件/查询的新增、改内容、克隆、重命名、删除；最终联合定向 **164 tests/0 failures/0 errors**（含表设计 438/0/19 与记录矩阵）。真库 lane：序列 PG/SQLServer/DB2/Oracle/达梦各 6/0/0；视图与表带数据克隆七方言各 6 或 7/0/0；索引 PG/SQLServer/MySQL/MariaDB 各 6/0/0、DB2/Oracle/达梦各 5/0/1（同列重复索引拒绝克隆，显式 SKIP）；触发器七方言各 6/0/0；函数过程七方言各 10/0/0（MySQL/MariaDB/DB2 在 `RoutineLiveMatrixTest`，PG/SQLServer/Oracle/达梦在 `RoutineAdditionalLiveMatrixTest`）；查询组件 PG/MySQL 各 6/0/0（`QueryLiveMatrixTest`）。DB2 无参数函数过程必须生成 `()`；MariaDB 事件设计页 FXML 需显式 import `ShellDBEditor`；PG `nextval` regclass 字面量要带双引号且 CREATE INDEX 名不能带模式前缀；DB2/Oracle/达梦改索引名须先删后建（`ShellDdlHelper.rebuildIndexDropFirst()`）；Oracle/达梦触发器定义回读会丢 PL/SQL `END;`，clone/rename/executeTriggerSql 必须 `ShellTriggerHelper.ensureTerminator()`。真库测试构造要点：Oracle/达梦用户 schema 不重建，对象名必须带随机后缀；过程调用 PG/Oracle/达梦用 `CALL`、SQLServer 用 `EXEC`；审计值读取用 `AS "V"` 别名；查询组件真库需先给 client 的 `ShellConnect.id` 设本轮 iid（save() 会写入 query.iid）。详见技能文档 `object-lifecycle-integration-matrix.md` §13；已作为阶段基线提交，组件生命周期缺口已全部补齐并提交。
- 结构变更数据保全：`SchemaChangeParityScenario` 用 Alembic「旧形状进、新形状出」思路，断言 NULL/单词/边界/超长行逐行保全、命名+匿名 CHECK 清单与行为、依赖视图改表后可用、重复 DDL 显式拒绝；PG live `SchemaChangeParityLiveTest` 9/0/0。SQLite 改表传空 checks/fks 等于删掉全部约束，必须按 UI load→save 全量回传；SQLite 依赖视图存在时重建会报 `no such table`，需先摘视图再改后恢复。PG `executeSql` 拒绝可能只体现在 result 层，断言要看 isSuccess/msg/records。表设计矩阵现 438/0/19。
- 函数/过程参数深入矩阵：`qa/routine/RoutineParamLocalTest` + `RoutineParamLiveMatrixTest` 覆盖参数增/删/改名/类型/长度、返回值类型/长度/名称、定义变更、过程生命周期、PG OUT、DB2 SPECIFIC 重载；SQLite 全 SKIP、H2 仅 ALIAS。真库基线 PG 12/0/1、MySQL/MariaDB/SQLServer/达梦各 10/0/3、DB2 11/0/2、Oracle 8/0/5。产品修复：24 个 DDL 生成器过滤 deleted 参数；PG 返回签名纳入 size/digits；DB2 签名变化先按 SPECIFIC/原类型签名 DROP 再同事务 CREATE，SQLCODE=-458 幂等；Oracle 编译异常附 `ALL_ERRORS`。Oracle PL/SQL 形参/返回类型不能带长度约束，长度场景显式 SKIP；DB2 重载回读需 `setFull(true)`。详见技能文档 §14。
- 定义修改安全矩阵：视图/触发器/索引真库各补非法定义保旧 + 有效重试，新增 `TypeDefinitionSafetyLiveTest`；本地 H2/SQLite 同步补场景。产品修复：H2 `alertView` 失败后显式恢复旧视图（DROP VIEW 隐式提交），SQLite `alertView` 改 `BEGIN/COMMIT` 并在失败时回滚/补建，Oracle `executeTypeSql` 识别 result 级 DDL 错误再抛以帮助 `rebuildType` 补偿。非法触发器必须挂不存在基础表（body 中缺表/函数会被延后解析）；SQLite 视图非法定义用语法错（允许引用不存在表）；达梦对象类型长度不校验，目录断言保留、值行为 SKIP。详见技能文档 §15；联合定向 88/0/0。
- 序列参数深入矩阵：`SequenceParamLocalTest` + `SequenceParamLiveMatrixTest` 覆盖设计页全部可编辑项（min/max/current/increment/cache/cycle/order，无数据类型字段），目录回读 + 真实 NEXTVAL 双验证，非法参数前置拒绝。本地 13 PASS/0 FAIL/13 SKIP；真库 PG 8/0/1、SQLServer 8/0/1、DB2 9/0/0、Oracle 9/0/0、达梦 9/0/2；联合定向 45/0/0。产品修复：H2/PG 改范围补 START WITH；DB2/达梦 `createSequence/alertSequence` 前置 `ShellSequenceUtil.validateSequence` 拒绝步长 0 / min>max；达梦同时改当前值与范围用 NOMINVALUE NOMAXVALUE → CURRENT VALUE → 最终范围三步，客户端执行 SQL 列表，ALTER 不支持 RESTART WITH；达梦 CYCLE 缓存块回绕与 LAST_NUMBER 末端导致精确边界断言显式 SKIP。详见技能文档 §16。

## 其他
- Linux 中文输入 toolkit 前 ImeEnv.install()，空串按缺失、overwrite=1，IBUS_ADDRESS 按 bus 文件真实地址；别改 JFX/GDK_BACKEND。打包只留 EasyShell_v*.tar.gz。
- i18n：easyshell ascii+\uXXXX+LF+%s+ShellI18nHelper.text；base-i18n latin-1+CRLF+{0}+I18nHelper.withArgs，8 语言。Docker 基线 docker/postgresql/init.sql，旧卷不自动重跑。
- 遗留：base-common:1.0.5 缺 XMLReader 致 11 个 FXML 测试失败；MongoComplexDataIntegrationTest 7 个无 JavaFX 失败。
