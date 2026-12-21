# easyshell 项目长期记忆

> 细节见每日日志 `.workbuddy/memory/YYYY-MM-DD.md`、`skills/database-integration-testing/SKILL.md`、`docs/access/`、`docs/jdbc-generic-protocol*.md`；IPMI 全部细节见 `2026-12-17/18` 日志与 `docker/ipmi/`。

## 硬性规则
- 禁全量 `mvn test`，只跑定向 `mvn -o -Dtest=A,B test`；未经明确指令禁 commit/push。
- 不删旧代码：整段 `//` 注释并写取代说明；架构断言前 stripComments。
- 改 base → base 仓 `mvn -o -pl <mod> -am -DskipTests install`；改 fx-base → `mvn -o -pl fx-plus -am -DskipTests install`。
- 注意 fx-plus 依赖链**不含 fx-db**：DBConnManager/DBClient 在 fx-db 模块，改了 fx-db 必须额外 `mvn -o -pl fx-db -am -DskipTests install`，否则 easyshell 编译报 recordScope/currentDatabase 等找不到符号。LLM 作用域相关改动涉及 fx-db。
- IDEA JPS 与 Maven 争 `target/classes`，源码改完串行 compile；反向验证须精确 expected/actual 失败后恢复全绿。

## 架构与 UI
- 9 个 JDBC 方言在 `cn.oyzh.easyshell.<feature>/<layer>`；DBClient 按方法名+形参精确覆写；关库/模式走 `ShellDBScopeTabUtil.scopeTabs()`。
- 公共设计页 `ShellDBTableDesignTab`/视图/函数过程/序列页；重命名 `reloadRenamed(newName)`+`newData=false`+`initInfo()`。
- 右键菜单每右键新建 `FXContextMenu`，隐藏后只 `setContextMenu(null)`（禁 `clearContextMenu()`）；项 `setDestroyItemsOnHide(false)`；回归用 FX Robot 真实鼠标事件。
- 同类多用例各建 Stage 时后续 `Platform.runLater` 可能不执行 → 合并单 FX runnable；`showMask` callback 后台线程用 `FXUtil.runWait`。
- 可搜索下拉统一 `SelectTextFiled<T>`；FXML 用 `HBox.hgrow`/`VBox.margin` 必须显式 import `javafx.scene.layout.HBox/VBox`。
- 工具窗口协议驱动页（telnet/zk/IPMI）统一走 `ShellToolController.initDriverToolTabs()` / `ShellProtocolModules.newToolTab(protocol)`；禁共享 FXML 写 `fx:include`；驱动可用性用 `classpathAvailable || driverJarsLoadable`。
- i18n：easyshell ascii+`\uXXXX`+LF+`%s`，base-i18n latin-1+CRLF+`{0}`，8 语言同步；新增 FXML 文案须同步 8 个资源包。
- SVGLoader 只解析 `<path d>` fill/stroke/opacity，图标须纯 path。

## LLM
- 供应商新增/编辑（`ShellLLMAdd/UpdateProviderController`）：`LLMModelTextField.getModelsForSave()` 把手动输入模型合并进 `models`，`getEffectiveDefaultModel()` 存为 `defaultModel`；`setModels(models, selected)` 保留列表外默认模型回显，`setModels(models)` 仅当当前文本仍在新列表中才保留选中。
- 数据库 LLM 工具当前作用域：`fx-base` `DBConnManager` 记录最近一次作用域（`recordScope/currentDatabase/currentSchema/currentScope`，记录优先→连接实际→配置库，不主动建连），`DBClient.currentDatabase/currentSchema/currentScope` 按方言层级过滤，`connection(database,schema)` 自动记录；`AbstractJdbcLLMTools` 省略 scope 回退当前作用域、`systemMessage` 注入 `Current connection scope:`，11 个方言工具均有 `<prefix>_get_current_scope`。新增测试 `CurrentScopeExposureTest`。

## 外置运行库驱动（POI / pty4j / zxing）
- 清单伪协议 id=poi/pty4j/zxing（`drivers.json` protocols 段）；发行包 pom spring-boot excludes 剪 jar，构建类路径保留（compile 直接声明或经 fx-tty/fx-db 传递）。
- 门控统一走 `ShellProtocolDriverGuard.verifyBeforeExcel()/verifyBeforeTerminal()/verifyBeforeQRCode()`：只认驱动目录真装过，未装/锚点类加载不到就打开安装页并拦下本次操作。
- **pty4j 与 POI 关键差异**：PtyProcess 在 widget 方法签名/FXML 元素里，反射（`getDeclaredMethods`）就 `NoClassDefFoundError`，门控必须在构造 widget/加载 FXML 之前；入口=ShellTabPane.localTerminal + connectionOpened(local) + ShellSplitTermController.init(local)。zxing 是惰性引用，5 个二维码入口在 parsePopup 前拦即可。
- 共享库 kotlin/jna/jna-platform/slf4j-api/annotations/commons-compress/codec 被多组件复用，必须内置，不随 pty4j/POI/LLM 外置。
- **基线已知失败**：`ShellProtocolDriverTest#listShowsProtocolTagOnlyAndMarksMissingDrivers`（期望 `[s3]` 实际 `[s3, 标准]`）在 HEAD 就失败，非新改动引入。

## 数据库方言与驱动坑
- 方言坑（H2 多模式、SQLite 删列重建、PG 事务 aborted、SQLServer 按库连接、DB2 REORG、达梦、Oracle 例程、OceanBase、TDengine、Derby 等）详见每日日志与集成矩阵。
- 通用 JDBC：原生协议 `ShellJdbcClient`/`ShellJdbcConnManager`；openGauss/Kingbase 只做 `isClosed()` 校验；ClickHouse 捕获 `setAutoCommit` 异常；Trino 跳过事务（`isAutocommitOnlyProduct`）；驱动/导出导入/LLM 工具见 `docs/jdbc-generic-protocol.md`。
- Access：`ShellAccessClient` 原生只读，`docs/access/`。

## 数据与 QA harness
- `qa/` 矩阵 PASS/FAIL/SKIP 无静默跳过；`DBQueryResults.isSuccess()` 不含单语句失败须逐 result 检查；跳板/代理与子用户矩阵见 skill §57/§58。
- 查询：`hasQueryResult(isSuccess&&!columnList().isEmpty())` 开结果 tab；补全索引 CAS `tryBeginLoad/endLoad`。
