# 文件监听/自动刷新与文案国际化评估

> 评估日期：2026-12-27
> 范围：`easyshell` 活动源码与资源；依赖方 `base`、`fx-base` 仅确认是否已有可复用监听能力。
> 结论：当前项目没有文件监听或自动刷新实现，这是能力缺口而非已知缺陷；剩余文案国际化范围已收敛到少量状态输出和连接校验提示。

## 一、文件监听/自动刷新

### 1. 现状

- 在 `easyshell`、`base`、`fx-base` 活动代码中检索 `WatchService`、`WatchKey`、`FileAlteration*`、`FileWatcher`、`PathWatcher`，均无实现。
- 文件列表通过 `ShellFileTableView` 加载和刷新：
  - 手动刷新：`loadFile()` / 刷新菜单（`refreshFile` 菜单项绑定 `loadFile`）以及刷新快捷键触发重载远端目录。
  - 缓存刷新：`refreshFile()` 在已有 `files` 缓存时只做过滤与表格刷新，不重新请求远端。
  - 操作后刷新：上传、删除、重命名等操作回调中调用 `refreshFile()`；SFTP 打包上传完成后调用 `reloadFile()`。
- 文件查看/编辑窗口：
  - `ShellFileViewController` / `ShellFileEditController` 在 `init()` 时下载远端文件到临时文件 `destPath`，加载到编辑器或媒体控件。
  - 保存时直接把本地内容写回临时文件，再无条件调用 `client.put(destPath, remotePath)`（Mongo 走 `reuploadBucketRecord`），随后只更新内存中 `ShellFile` 的大小和修改时间。
  - 打开文件时未记录远端版本基线（文件大小、修改时间、ETag 或 revision）；保存前不检查远端是否已被其它客户端/进程修改；远端被修改或删除时没有冲突提示、合并或重新加载入口。
  - 关闭窗口只检查未保存的本地修改（标题 ` *`），不检查远端变化。
  - 临时文件由 `ShellFileUtil.getTempFile()` 生成并在窗口隐藏时删除，不暴露给外部编辑器，不需要监听本地临时文件。
- 协议能力边界：
  - Java `WatchService` 只能监听本机文件系统，无法直接监听远程 SFTP/FTP/SMB/WebDAV/S3/Mongo 文件变化。
  - SFTP/FTP/SMB 可通过周期性 `listFiles`/stat 轮询近似刷新；S3/WebDAV 无通用文件系统事件，轮询成本更高；Mongo GridFS 更接近记录列表，需要按 bucket 刷新。

### 2. 缺口与风险

| 场景 | 当前表现 | 风险/缺口 | 建议优先级 |
| --- | --- | --- | --- |
| 文件编辑期间远端被其它客户端修改后保存 | 直接覆盖远端文件 | 静默丢失他人修改，属于数据安全风险 | 高：保存前做冲突检测，提示覆盖/取消/重新加载 |
| 文件编辑期间远端被删除后保存 | 直接 `put`，可能重新创建或报服务端错误 | 行为不可预期，缺少明确提示 | 高：与冲突检测一并处理 |
| 远端目录被其它客户端增删改 | 列表保持旧缓存，直到手动刷新 | 目录显示过期；无自动刷新开关 | 中：Tab 重新激活/窗口聚焦时按需刷新，可选低频轮询 |
| 本窗口内上传/删除/重命名 | 已有操作回调刷新列表 | 基本满足；跨窗口仍不同步 | 低：无需单独改造 |
| 文件查看窗口媒体/图片/文本被外部修改 | 不感知 | 预览过期，但无覆盖风险 | 低：可随编辑冲突检测一起刷新 |
| 本地临时文件被外部修改 | 不感知 | 临时文件为内部私有路径，概率极低 | 低：不处理 |

### 3. 实施建议

1. **优先做保存冲突保护（高优先级）**
   - 打开文件时记录版本基线（优先使用协议可提供的 ETag/版本号；至少记录 `fileSize` + `modifyTime`）。
   - 保存前重新查询远端元数据；若大小/修改时间/ETag 任一变化或文件已不存在，弹出覆盖/取消/重新加载选项，禁止静默覆盖。
   - 不要求给所有协议新增独立 `watch` 接口；仅扩展 `ShellFileClient` 的元数据查询能力即可。
2. **目录刷新做成按需策略（中优先级）**
   - 默认保持手动/操作后刷新，不默认开启后台轮询，避免 FTP/SFTP/WebDAV 频繁请求。
   - 可在 `ShellFileClient` 增加可选能力位或设置项：Tab 激活/窗口聚焦时刷新，低频定时刷新（如 30s/60s），并限制仅在当前可见目录执行。
   - 不把 Java `WatchService` 当作远程文件监听方案；若未来支持本地文件协议，仅本地场景使用 `WatchService`。
3. **复用现有入口**
   - 刷新统一复用 `ShellFileTableView.loadFile()/reloadFile()` 及各协议既有 `listFiles` 实现，不新增并行刷新逻辑。
   - 文件表覆盖 SFTP、FTP、S3、SMB、WebDAV、Mongo 等实现；改动基础表格时需回归 `FileUiBusinessMatrixTest` 以及各协议矩阵测试。

## 二、剩余文案国际化

### 1. 已经覆盖的范围

- `src/main/resources` 下 8 套语言包（`zh_CN`、`zh_TW`、`en`、`ja_JP`、`de`、`ko_KR`、`fr_FR`、`it_IT`）键集合一致、无空值，占位符一致；中文简体共 2018 个键。
- `I18nResourceIntegrityTest` 12 项通过，覆盖：
  - 8 语言键一致且无空值；
  - 占位符一致；
  - 繁体中文禁词检查；
  - `ShellI18nHelper` 中显式 key 在各语言存在；
  - 不允许动态拼接/组合 i18n helper 调用；
  - 运行时仅保留受支持的 8 个语言包。
- FXML 的 `text/title/promptText/tooltip/headerText/placeholder` 属性无中文硬编码；静态英文值主要是协议名、技术格式示例、URL 或常量符号（如 `IPMI`、`S3`、`HEX`、`SSL`、`SET`、`field:1, other:-1`）。
- Java 中检索到的 49 处中文字符串字面量均属于数据/匹配/提示词内容，不是界面文案：
  - `LLMToolRuntimePolicy`：本机/本地机器的中文别名；
  - `ShellUtil`、`ShellServerExec`：匹配中文系统报错输出；
  - `ShellSSHAuthInteractive`、`ShellTtyAuthUtil`：识别中文认证提示或输入提示的正则；
  - `LLMUtil`：语言名称展示数据；
  - `LLMSessionContext`：会话上下文词面；
  - `ShellRecordUtil`：识别中文“外键/引用约束”错误信息；
  - `ShellJdbcValueUtil`：`是/否` 布尔文本映射。

### 2. 剩余界面文案缺口

以下为直接写死在 Java 中的用户可见英文状态/提示，未被 i18n 覆盖（优先级低，但属于剩余范围）：

| 文件 | 位置 | 文案 | 说明 |
| --- | --- | --- | --- |
| `controller/connect/jdbc/ShellAddJdbcConnectController.java` | `buildConnect()` | `JDBC URL invalid: ...` | 连接校验提示 |
| `controller/connect/jdbc/ShellUpdateJdbcConnectController.java` | `buildConnect()` | `JDBC URL invalid: ...` | 连接校验提示 |
| `controller/key/ShellCopyIdKeyController.java` | 复制连接密钥流程 | `client connecting`、`client not connected`、`client connect fail`、`client connected successfully`、`keys copied successfully, size: ...`、`keys copied failed` | 工具页状态输出 |
| `controller/tool/ShellToolCacheTabController.java` | 计算/清理缓存 | `calc cache start.`、`find file: ... total size: ...`、`calc cache finish.`、`clear cache start.`、`delete file: ...`、`total size: ...`、`clear cache finish.` | 工具页状态输出 |
| `tabs/redis/subscribe/ShellRedisSubscribeTabController.java` | 订阅/退订回调 | `subscribe pattern:... subscribed channels:...`、`unsubscribe pattern:... subscribed channels:...` | 终端式状态输出 |
| `tabs/valkey/subscribe/ShellValkeySubscribeTabController.java` | 订阅/退订回调 | 同上 | 终端式状态输出 |

另外 `mongo/index/MongoIndexControl.java` 的 `field:1, other:-1` 为索引格式示例，属于技术格式提示，可保留为常量或按需国际化，建议不优先处理。

### 3. 范围建议

- 上述约 19 条状态/校验文案可在后续小批次中统一迁入 `ShellI18nHelper` / `I18nHelper` 并同步 8 个语言包。
- 新增文案继续遵守 `AGENTS.md`：单字进 `base_i18n_*`、组合词进 `base_compound_*`，不得运行时拼接 i18n 文案，异常/日志保持英文。
- 数据匹配、正则、协议名、格式示例继续列为审查例外，不纳入硬编码文案整改。