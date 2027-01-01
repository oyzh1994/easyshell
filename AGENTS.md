# easyshell 项目 Agent 开发规范

> 适用于在 easyshell / base / fx-base 仓库中工作的所有 Agent（Claude Code、Codex、Cursor、WorkBuddy 等）。规则与审查习惯以本文为准。
> 细节见历史开发日志 `.workbuddy/memory/YYYY-MM-DD.md`、`skills/database-integration-testing/SKILL.md`、`docs/access/`、`agents/jdbc-generic-protocol*.md`；IPMI 全部细节见 `2026-12-17/18` 日志与 `docker/ipmi/`。

## 用户制定规矩（审查项目时最高优先级）
> 1-6、11-14 为 2026-12-22 用户当面明确留下；7-10 为从历史日志中检索补录的同类强调；15 为 2026-12-23 用户明确留下；16、17 为 2027-01-01 用户明确留下；18 为 2027-01-02 用户明确留下。后续代码审查/评审/修改时优先以这几条为准，高于其他习惯或历史写法。
1. JavaFX 组件优先以 `fx-plus` 项目的 `FX` 开头组件为准（如 `FXHBox`、`FXTextField` 等），而非原生 JavaFX 控件。
2. 不使用 `var` 关键字声明变量，一律写显式类型（维护困难）。
3. 不使用全限定符引入类和方法，一律用 `import`（维护困难）。
4. 如非特别有必要，尽量不要使用反射。
5. 通用工具方法优先使用 `base-common` 的现成方法，尽量不要自己创建（除非方法不通用）；若 `base-common` 没有但该方法确实通用，则补齐到 `base-common`。
6. 日志类统一使用 `base-common` 的 `JulLog`，不引入第三方日志类；如无必要，不要用系统控制台打印日志（`System.out` / `System.err`）。
7. 旧代码不删除：过时/停用的整文件（全文注释的 Java、FXML、CSS）统一按原相对路径归档到仓库 `legacy/` 目录（如 `legacy/src/main/java/...`、`legacy/src/main/resources/...`、`legacy/src/test/...`），不再单设停用目录，不得滞留在 `src/` 的编译或资源路径中；活动文件内的局部旧实现仍用 `//` 整段注释、FXML 用 `<!-- -->` 注释并写取代说明。
8. 项目整体国际化：代码、清单说明、异常信息不写硬编码中文，异常信息统一英文；文案走 `I18nHelper` / `ShellI18nHelper` 并同步 8 个语言包，单字进 `base_i18n_*`、组合词进 `base_compound_*`。
9. 通用能力下沉到 `base` 系列模块（如 `base-common`/`base-mongodb`/`base-zookeeper`），不在 easyshell 做特例化实现；公共 API/页面/基类优先统一，禁止子类重复声明父类已有同作用的重载（客户端公开方法对齐 `DBClient`），不过度逐节点特例参数。
10. 文件选择器统一走 `FXChooserHelper`，不直接调用原生选择器或重复实例化 `FXFilePicker`（与第 1 条配套）。
11. 重写/实现的方法（`@Override`）不写 Javadoc/方法注释，注释统一写在接口或父方法上（避免多处重复维护）。
12. 提交管控：用户未明确要求时不得擅自 `commit` / `push`；即使用户明确说「提交」，也必须先完成审查（diff、语义、`git diff --check`、编译/定向测试），确认无误后再提交，且默认仅本地提交、不 push。
13. 方法之间以及类成员之间必须保留且只保留单个空行，不多也不少：不得连续出现两个及以上空行，也不得省略空行；类成员含字段、构造方法、方法、初始化块和嵌套类型（涉及修改的代码按此格式把关）。
14. 代码文件头注释的 `@since` 日期统一为该文件首次提交的日期（可用 `git log --diff-filter=A --format=%as -- <file>` 查），`@author` 统一为 `oyzh`；外部引入的库除外，内部库均以 `cn.oyzh` 开头。
15. `ShellConnect` 除非用户明确说明，不得额外增加字段，协议特有配置统一使用 `extras` 扩展字段（`putExtra`/`getExtra`），并由协议选项类封装存取（如 `ShellWslOptions`、`ShellIpmiOptions`）。
16. `PasswordTextField` 获取内容必须调用 `getPassword()`，禁止使用 `getText()` 及其它基于显示文本的读取方法（如 `getTextTrim()`）；`getText()` 返回的是掩码显示文本，不是真实密码。
17. 在 Java 代码中（不含 FXML）操作 FX 组件属性时，优先使用 UI 线程安全的同参方法，不要直接调用原生 `setXxx`：如 `setText` 用 `text(String)`、`setSelected` 用 `selected(boolean)`、`setValue` 用 `value(T)`、`setProgress` 用 `progress(double)`、`setDisable` 用 `disable(boolean)`、`setVisible` 用 `visible(boolean)`、`setManaged` 用 `managed(boolean)`、`setPromptText` 用 `promptText(String)`、`setEditable` 用 `editable(boolean)`、`setBackground` 用 `background(Background)`、`setTextFill` 用 `textFill(Paint)`、`setGraphic` 用 `graphic(Node)`、`setTipText` 用 `tipText(String)`、`setTipKeyCombination` 用 `tipKeyCombination(...)`、`setCursor` 用 `cursor(Cursor)`、`setSpacing` 用 `spacing(double)`、`setPadding` 用 `padding(Insets)`、`setClosable` 用 `closable(boolean)`、`setAccelerator` 用 `accelerator(...)`、`setConverter` 用 `converter(...)`、`setCellValueFactory` 用 `cellValueFactory(...)`、`setCellFactory` 用 `cellFactory(...)` 等；若 `fx-plus` 组件缺少对应同参安全方法，先补齐到对应组件或适配器（通常通过 `FXUtil.runWait` 封装），再在业务代码调用。组件实现内部的 `super.setXxx`、确无封装能力或非 FX 组件属性除外。
18. 禁止变基（`git rebase`）：本地分支与远程分叉时，直接使用 `git merge` 合并远端分支，手动解决冲突（如有）后提交并推送，不得改写已有提交历史。

## 硬性规则
- **发布前必跑性能评估**：每个版本发布前都要跑基准测试（启动 PWS/类数量/内存），内存回归是硬性门禁。1.2.7 曾因"驱动类被提前加载"多加载 1600 个类、多占 16MB，已修（延迟初始化驱动）；1.2.8 又暴露自动升级检查多加载 ~17MB（见 2026-12-23 日志）。排查内存必须先做开关对照实验，禁止静态推测归因。macOS 基线见 `agents/performance-baseline-macos.md`（脚本 `tools/perf-baseline-macos.sh`，基于 libproc + 外部 jcmd，2026-12-23 新包+调参后稳定 Footprint 233.22MB / 峰值 301.55MB / 6563 类 / Metaspace 32.69MB，阈值 >250MB 需排查）。
- 禁全量 `mvn test`，只跑定向 `mvn -o -Dtest=A,B test`；commit/push 遵守第 12 条（未明确说明不提交，明确要求提交也须先审查再提交，默认不 push）。
- 不删旧代码：`legacy/` 是唯一旧版归档目录，所有代码、FXML 及其他过时文件（含停用 Java/FXML）都必须按原组织结构（原相对路径）放入 `legacy/`，例如 `legacy/src/main/java/...`、`legacy/src/main/resources/...`、`legacy/src/test/...`，不再单设停用目录；`legacy/` 不参与编译、打包与资源加载。活动文件内的旧实现整段 `//` 注释并写取代说明；架构断言前 stripComments，涉及归档文件的守卫测试须指向 `legacy/` 对应原路径。
- 改 base → base 仓 `mvn -o -pl <mod> -am -DskipTests install`；改 fx-base → `mvn -o -pl fx-plus -am -DskipTests install`。
- 注意 fx-plus 依赖链**不含 fx-db**：DBConnManager/DBClient 在 fx-db 模块，改了 fx-db 必须额外 `mvn -o -pl fx-db -am -DskipTests install`，否则 easyshell 编译报 recordScope/currentDatabase 等找不到符号。LLM 作用域相关改动涉及 fx-db。
- IDEA JPS 与 Maven 争 `target/classes`，源码改完串行 compile；反向验证须精确 expected/actual 失败后恢复全绿。
- **Git 合并统一交给 agent 执行**（用户明确要求，因 IDE/自动合并曾多次静默丢代码）：禁直接用 IDE 合并或 `git pull` 后草率解决；以一方为基底用 `git apply --3way`（或逐 hunk）移植另一方增量，逐块核对双方新增方法/字段/调用均在，编译 + 定向测试通过后再提交；注意 `git apply --3way` 会按 `core.autocrlf` 写成 CRLF，提交前转回 LF；不把并行未提交改动卷入合并提交；未经明确指令不 push。
- **禁止变基**：同步远端分叉一律使用 `git merge`（如 `git merge origin/master`），手动解决冲突后提交并推送，禁止 `git rebase` / `git pull --rebase`。

## 架构与 UI
- 9 个 JDBC 方言在 `cn.oyzh.easyshell.<feature>/<layer>`；DBClient 按方法名+形参精确覆写；关库/模式走 `ShellDBScopeTabUtil.scopeTabs()`。
- 公共设计页 `ShellDBTableDesignTab`/视图/函数过程/序列页；重命名 `reloadRenamed(newName)`+`newData=false`+`initInfo()`。
- 右键菜单每右键新建 `FXContextMenu`，隐藏后只 `setContextMenu(null)`（禁 `clearContextMenu()`）；项 `setDestroyItemsOnHide(false)`；回归用 FX Robot 真实鼠标事件。
- 同类多用例各建 Stage 时后续 `Platform.runLater` 可能不执行 → 合并单 FX runnable；`showMask` callback 后台线程用 `FXUtil.runWait`。
- 可搜索下拉统一 `SelectTextFiled<T>`；FXML 用 `HBox.hgrow`/`VBox.margin` 必须显式 import `javafx.scene.layout.HBox/VBox`。
- 工具窗口协议驱动页（telnet/zk/IPMI）统一走 `ShellToolController.initDriverToolTabs()` / `ShellProtocolModules.newToolTab(protocol)`；禁共享 FXML 写 `fx:include`；驱动可用性用 `classpathAvailable || driverJarsLoadable`。
- i18n：easyshell ascii+`\uXXXX`+LF+`%s`，base-i18n latin-1+CRLF+`{0}`，8 语言同步；新增 FXML 文案须同步 8 个资源包。
- SVGLoader 只解析 `<path d>` fill/stroke/opacity，图标须纯 path。

## About 页面依赖说明（about.fxml）
- 新增/接入协议或驱动（`src/main/resources/driver/drivers.json` 的 `drivers` 或 `protocols` 任一条目）时，必须同步补全 `src/main/resources/fxml/about.fxml` 依赖页（`FixedTab text="%base.dependency"`）：每个驱动/库一条 `InfoLabel`（名称）+ 紧随其后的 `FXHyperlink`（链接），结构照抄相邻条目（`VBox.margin` 分别为 `Insets left="30" top="10"` / `top="5"`），新条目追加到列表末尾，已存在的不重复添加。
- 链接优先级：GitHub / Gitee 仓库地址 > 项目官网 > Maven 仓库地址（mvnrepository）。
- 多个协议/驱动条目共用同一依赖库时只保留一条（MySQL/TiDB/Dolt/GreatSQL/PolarDB-X 共用 `Mysql Client`；QuestDB 复用 `PostgreSQL` 的 pgjdbc；MQTT v3/v5 共用 `Mqtt Client`；FTP/Rsh/Rlogin/Telnet 共用 commons-net）。
- 命名沿用既有风格：数据库为 `Xxx Client`（如 `Clickhouse Client`、`CrateDB Client`、`DuckDB Client`、`Firebird Client`、`IRIS Client`、`Kingbase Client`、`OpenGauss Client`、`Derby Client`、`HSQLDB Client`、`Trino Client`、`TDengine Client`），协议/工具类按用途命名（`Etcd Client`、`Mqtt Client`、`LLM Client`、`Excel(POI)`、`QR Code(ZXing)`）。
- 停用/替换的依赖沿用「旧代码不删除」：原位置用 `<!-- -->` 整段注释，不直接删行；误合并产生的重复条目应清理。

## LLM
- 供应商新增/编辑（`ShellLLMAdd/UpdateProviderController`）：`LLMModelTextField.getModelsForSave()` 把手动输入模型合并进 `models`，`getEffectiveDefaultModel()` 存为 `defaultModel`；`setModels(models, selected)` 保留列表外默认模型回显，`setModels(models)` 仅当当前文本仍在新列表中才保留选中。
- 数据库 LLM 工具当前作用域：`fx-base` `DBConnManager` 记录最近一次作用域（`recordScope/currentDatabase/currentSchema/currentScope`，记录优先→连接实际→配置库，不主动建连），`DBClient.currentDatabase/currentSchema/currentScope` 按方言层级过滤，`connection(database,schema)` 自动记录；`AbstractJdbcLLMTools` 省略 scope 回退当前作用域、`systemMessage` 注入 `Current connection scope:`，11 个方言工具均有 `<prefix>_get_current_scope`。新增测试 `CurrentScopeExposureTest`。

## 外置运行库驱动（POI / pty4j / zxing）
- 清单伪协议 id=poi/pty4j/zxing（`drivers.json` protocols 段）；发行包 pom spring-boot excludes 剪 jar，构建类路径保留（compile 直接声明或经 fx-tty/fx-db 传递）。
- 门控统一走 `ShellProtocolDriverGuard.verifyBeforeExcel()/verifyBeforeTerminal()/verifyBeforeQRCode()`：只认驱动目录真装过，未装/锚点类加载不到就打开安装页并拦下本次操作。
- **pty4j 与 POI 关键差异**：PtyProcess 在 widget 方法签名/FXML 元素里，反射（`getDeclaredMethods`）就 `NoClassDefFoundError`，门控必须在构造 widget/加载 FXML 之前；入口=ShellTabPane.localTerminal + connectionOpened(local) + ShellSplitTermController.init(local)。zxing 是惰性引用，5 个二维码入口在 parsePopup 前拦即可。
- 共享库 kotlin/jna/jna-platform/slf4j-api/annotations/commons-compress/codec 被多组件复用，必须内置，不随 pty4j/POI/LLM 外置。
- 历史基线失败 `ShellProtocolDriverTest#listShowsProtocolTagOnlyAndMarksMissingDrivers` 已在 2026-12-27 修复（全套 19/19 通过）；如再出现，先按当前代码复现并修复，不沿用“已知失败”跳过。

## 审查例外与质量门禁（2026-12-27 补充）
- **审查例外**：以下内容不按手写代码规范整改，但不得被当作活动代码中的坏示例引用：
  - `legacy/` 归档代码与原路径归档资源不参与编译、加载和审查；
  - 生成代码 `fx-tty/.../ghostty/bindings/*`（jextract 生成）；
  - vendored 源码 `base-zookeeper` 中的 `org.apache.zookeeper` / `org.apache.jute` 及外部引入库代码；
  - 数据匹配、正则、LLM 语言名/提示词、系统输出识别词、异常错误码识别词、布尔文本映射、协议名/技术格式占位等数据字面量（详见 `docs/file-watch-i18n-assessment.md`）。
- **活动代码质量扫描**：
  - 禁止 `var`、全限定符（同名冲突等合法例外除外）、`printStackTrace()`、`System.out`/`System.err` 日志、硬编码界面文案；
  - Java 代码操作 FX 组件属性须优先使用 `fx-plus` 提供的 UI 线程安全同参方法（`text`/`selected`/`value`/`progress`/`disable(boolean)`/`visible(boolean)`/`managed(boolean)`/`tipText`/`cursor`/`spacing`/`padding`/`graphic` 等），禁止在业务代码直接调用 `setXxx` 承担跨线程 UI 更新；缺少封装时先在 `fx-plus` 补齐（FXML 不适用）；
  - 顶层类 Javadoc 必须含 `@author oyzh` 与首次提交日期 `@since`；`@Override` 方法不写 Javadoc；
  - 方法之间以及类成员之间必须保留且只保留单个空行，不多也不少；文件以 LF 保存；日志统一 `JulLog`，日志/异常文案用英文；旧局部实现整段 `//` 注释并写明取代说明；
  - 改动涉及 i18n 时同步 8 个语言包并运行 `I18nResourceIntegrityTest`；不得在代码中拼接 i18n 文案。
- **提交前质量门禁**（定向执行，禁止全量 `mvn test`）：
  1. `git diff --check` 为 0 错误；检查是否误带入 `target/`、临时日志或 IDE 文件；
  2. `mvn -o -q -DskipTests test-compile` 通过（改 `base`/`fx-base` 时按上文先安装对应模块）；
  3. 至少运行受影响模块的定向测试；涉及协议/真实环境时按 `docs/regression-runbook.md` 执行对应矩阵；
  4. 真库/协议矩阵中 `SKIP` 视为未验证，必须在结果记录中说明原因或补齐环境；不得把连接拒绝/容器未启动当成 PASS；
  5. 代码审查完成后更新 `docs/review-and-todo-checklist.md` 勾选状态；新增审查例外同步写入本节。
- **文档入口**：
  - 审查整改与 TODO 状态：`docs/review-and-todo-checklist.md`
  - 回归命令与结果记录：`docs/regression-runbook.md`
  - 文件监听/自动刷新与 i18n 评估：`docs/file-watch-i18n-assessment.md`

## 数据库方言与驱动坑
- 方言坑（H2 多模式、SQLite 删列重建、PG 事务 aborted、SQLServer 按库连接、DB2 REORG、达梦、Oracle 例程、OceanBase、TDengine、Derby 等）详见每日日志与集成矩阵。
- 通用 JDBC：原生协议 `ShellJdbcClient`/`ShellJdbcConnManager`；openGauss/Kingbase 只做 `isClosed()` 校验；ClickHouse 捕获 `setAutoCommit` 异常；Trino 跳过事务（`isAutocommitOnlyProduct`）；驱动/导出导入/LLM 工具见 `agents/jdbc-generic-protocol.md`。
- Access：`ShellAccessClient` 原生只读，`docs/access/`。

## 数据与 QA harness
- `qa/` 矩阵 PASS/FAIL/SKIP 无静默跳过；`DBQueryResults.isSuccess()` 不含单语句失败须逐 result 检查；跳板/代理与子用户矩阵见 skill §57/§58。
- 查询：`hasQueryResult(isSuccess&&!columnList().isEmpty())` 开结果 tab；补全索引 CAS `tryBeginLoad/endLoad`。
