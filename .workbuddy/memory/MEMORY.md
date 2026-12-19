# easyshell 项目长期记忆

> 细节见 `skills/database-integration-testing/SKILL.md`、矩阵 `references/object-lifecycle-integration-matrix.md`、`docs/access/`；当天见 `.workbuddy/memory/YYYY-MM-DD.md`。

## 硬性规则
- 禁全量 `mvn test`；只跑定向 `mvn -o -Dtest=A,B test`。未经明确指令禁 commit/push；授权仅限一次提交且提交前汇报范围。
- 不删旧代码：整段 `//` 注释并写取代说明；架构断言前 stripComments。
- 改 base 模块 → base 仓 `mvn -o -pl <mod> -am -DskipTests install`；改 fx-base → `mvn -o -pl fx-plus -am -DskipTests install`。
- IDEA JPS 与 Maven 争 `target/classes`；源码改完串行 compile；反向验证须精确 expected/actual 失败后恢复全绿。

## 架构与 UI
- 9 个 JDBC 方言在 `cn.oyzh.easyshell.<feature>/<layer>`；DBClient 按方法名+形参精确覆写；关库/模式走 `ShellDBScopeTabUtil.scopeTabs()`。
- 公共设计页 `ShellDBTableDesignTab`/视图/函数过程/序列页；重命名用 `reloadRenamed(newName)`+`newData=false`+`initInfo()`。
- 右键菜单每右键新建 `FXContextMenu`，隐藏后只 `setContextMenu(null)`（禁 `clearContextMenu()`）；项 `setDestroyItemsOnHide(false)`；回归用 FX Robot 真实鼠标事件。
- 同类多用例各建 Stage 时后续 `Platform.runLater` 可能不执行 → 合并单 FX runnable；`showMask` callback 后台线程用 `FXUtil.runWait`。
- 可搜索下拉统一 `SelectTextFiled<T>`；数据工作流库/模式下拉 `ShellDataDBComboBox` 单候选（SQLite/Access）自动选中首项。

## 方言坑
- H2 单库多模式、SQLite 删列重建、PG 事务 aborted、SQLServer 按库连接+SCHEMA、DB2 REORG/例程、达梦先建后删/`BM$_`/`SREF_CON_TRIG`、Oracle 例程状态、Trino autocommit、ClickHouse setAutoCommit 假绿、OceanBase socketTimeout、TDengine WebSocket、Derby AutoloadedDriver——详见矩阵/日志。
- 判定用 `isXxxChanged()`；空注释归一 null；`executeSql()` 保存恢复 autoCommit；query-timeout 按元数据产品名。
- i18n：easyshell ascii+`\uXXXX`+LF+`%s`，base-i18n latin-1+CRLF+`{0}`，8 语言同步。
- SVGLoader 只解析 `<path d>` 的 fill/stroke/opacity，图标须纯 path。

## 数据 / QA
- 查询 doRun/explain 用 `hasQueryResult(isSuccess&&!columnList().isEmpty())`；补全索引 CAS `tryBeginLoad/endLoad`。
- 矩阵无静默跳过；非 SQL 数据流转 `NoSqlDataFlowMatrixTest`；跳板/子用户矩阵；`DBQueryResults.isSuccess()` 不含单语句失败须逐 result。
- Access（UCanAccess 5.4.0）：独立原生协议 `ShellAccessClient`，单文件无 schema、只读客户端强制；视图/表说明经 `ShellAccessJetHelper` 反射 Jackcess 写 `MSysObjects/MSysQueries`；CHECK 恒不支持；整表重建临时名+摘除依赖视图；约束/索引名上限 64；`executeSql/executeSqlList` 分流 CREATE/DROP VIEW；`invalidateRegistry` 按 canonical path 清 `DBReferenceSingleton.dbRegistry`。详见 `docs/access/`。
