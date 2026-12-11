# easyshell 项目长期记忆

## 协作
- 禁全量 mvn test；只跑定向 mvn -o -Dtest=A,B,C test。未明确要求禁止 commit/push/tag。
- 不删旧代码：整段 // 注释+取代说明；架构断言前 stripComments。全注释源码移 src/main/java-disabled/，指定旧页留原目录全文注释。
- 改 base-common/base-i18n/base-zookeeper/fx-db 后 mvn -o -pl <模块> -am -DskipTests install；改 fx-base 后 mvn -o -pl fx-plus -am -DskipTests install。
- -Dtest= 仍编译全部测试源码；陈旧测试报错用 -Dmaven.test.skip=true + javac/JUnitCore 单跑。真实库客户端按 seed provider id 取驱动，缺失时放 jar+meta.json 到 ~/.easyshell_dev/drivers/<id>-remote-<version>/；独立 live 测试调用 qa.JavaFxToolkitSupport.ensureStarted()。

## 架构/UI
- 9 JDBC 方言 + http/ssh/valkey/redis/zk 迁 cn.oyzh.easyshell.<feature>/<layer>、resources/<feature>/{tabs,fxml,popups}，FXConst 路径改绝对；未迁 mongo/ftp/sftp/rdp/vnc/s3/webdav、通用 db/connect/fx。
- DBClient 按方法名+形参精确覆写；SQLServer 无会话级 schema、connectionScope=DATABASE；关库/模式走 ShellDBScopeTabUtil.scopeTabs()；DDL 成功后 queryArea.activateIndex()+target.refreshIndex()。
- 设计页统一：表 ShellDBTableDesignTab、视图 9 方言 ShellDBViewDesignTab（design* CRUD，高级 Tab viewAdvancedFxml()），函数/过程 7 方言 ShellDBFunctionDesignTab/ShellDBProcedureDesignTab（*AdvancedFxml()，参数 mode）；旧页原路径全文注释。代理/跳板共用 ShellProxyProviderPane/ShellJumpProviderPane（FXML 属性必须有 getter；特例 protocolIndex=0/HTTP/RDP）。树节点 extra()="(n)" 无前导空格+DARKGREY，NAME_EXTRA_GAP=2。

## 方言
- 表变更判定用 isCommentChanged()/isTableSpaceChanged()（MySQL/MariaDB 加 isEngine/Charset/Collation/RowFormat/AutoIncrementChanged()），别用 hasXxx()；空注释归一 null；DBFiledTypeComboBox 忽略大小写变更。
- 外键 dbName：纯库级填库名、库+模式填 schema 且 selectColumns/selectTablesSimple 的 dbName 留空（PG FATAL database ... does not exist）。
- PG IDENTITY 走 DROP IDENTITY、money setString、序列 SELECT LAST_VALUE FROM "schema"."seq" 无 ORDER、输出参数去 RETURN 0；达梦 CURRENT_TIMESTAMP 回读无括号。
- DB2：DROP COLUMN/类型/长度/精度/生成变更置 REORG PENDING，requiresReorg 含 isDeleted()，REORG 在列变更后索引前；CALL SYSPROC.ADMIN_CMD 用 execute()。
- SQLite 删列重建先过滤 isDeleted()；CHECK/FK 走 table.constraints，索引/触发器走 definition；DBIndexSelectParam 第三参是索引名，按表用 setTableName()。H2 生成列 ALTER 不重建，SQLite 重建支持。H2 选项面板表级约束 ALTER：client 从 SHOW CREATE 取同名约束写 originalData("constraints")，生成器 DROP/ADD CONSTRAINT；H2/SQLite CREATE TABLE 必须过滤 isDeleted() 列（UI deleteItems）。
- PG/Oracle/SQLServer/达梦表设计不展示索引类型，isInvalid() 只校验名与字段。

## 驱动
- dev ~/.easyshell_dev/drivers、prod ~/.easyshell/drivers；drivers.json targets 用 serverMin/serverMaxExclusive；协议库 pom compile+spring excludes+libraries 同步（不 provided），JDBC provided；设为默认只对已装，协议要重启，旧 ZK→zookeeper。
## QA harness
- qa/DbDriver+Scenario+CoverageMatrix+ScenarioAssert，PASS/FAIL/SKIP，无静默跳过；H2Driver/SqliteDriver；运行 mvn -o -Dtest=TableDesignMatrixTest test，详见技能文档 §15。
- 17 场景：列生命周期/类型(9)/修改/索引/触发器/外键(CASCADE)/检查/表注释/生成列/列级约束/组合改表/默认值表达式/字段全属性/字段顺序/表选项/UI多页签组合/无效行校验。基线 268 PASS/0 FAIL/19 SKIP。真实库从 EasyShell-连接-2026-12-05.json 筛 127.0.0.1/local/docker，env 跑定向集成；PostgresqlUiCombinationLiveTest 覆盖删 IDENTITY+加 FK+改 CHECK+改长度一次保存。

## 其他
- Linux 中文输入 toolkit 前 ImeEnv.install()，空字符串按缺失、overwrite=1，IBUS_ADDRESS 按 bus 文件真实地址；别改 JFX/GDK_BACKEND。打包只留 EasyShell_v*.tar.gz。
- i18n：easyshell ascii+\uXXXX+LF+%s+ShellI18nHelper.text；base-i18n latin-1+CRLF+{0}+I18nHelper.withArgs，8 语言。Docker 基线 docker/postgresql/init.sql，旧卷不自动重跑。
- 遗留：base-common:1.0.5 缺 XMLReader 致 11 个 FXML 测试失败；MongoComplexDataIntegrationTest 7 个无 JavaFX 失败。
