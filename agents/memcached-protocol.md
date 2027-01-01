# Memcached 协议接入

> 创建日期：2027-01-01
> 分支：`Memcached`
> 范围：EasyShell 以 `ShellPrototype.MEMCACHED = "Memcached"` 接入 memcached 原生 ASCII 文本协议：连接管理、键空间浏览与增删改（含 TTL）、服务端统计、查询编辑器、终端、LLM 工具与 i18n。

## 1. 分层设计

```
cn.oyzh.easyshell.memcached
  ShellMemcachedClient        原生 Socket ASCII 客户端（get/gets/set/add/replace/append/prepend/cas/delete/incr/decr/touch/stats/version/flush_all/verbosity/keys/meta）
  ShellMemcachedUtil          键校验、metadump/cachedump 行解析、大小/时长/TTL 格式化
  ShellMemcachedLLMTools      LLM 工具（连接信息、版本、统计、键枚举/读取/写入/删除、命令执行）

cn.oyzh.easyshell.dto.memcached
  ShellMemcachedValue / ShellMemcachedKeyItem / ShellMemcachedInfo

cn.oyzh.easyshell.terminal.memcached
  MemcachedCommandTokenizer / Registry / Executor / Result / Help / Complete / Pane

cn.oyzh.easyshell.query.memcached
  ShellMemcachedQueryEditor / TokenAnalyzer / PromptPopup / Result

cn.oyzh.easyshell.{trees,tabs,controller,util}.memcached
  主标签页树（键空间/查询/服务端/终端）、首页、键标签页（数据/十六进制）、查询结果页签（MSG/DATA/STAT/KEYS）、服务端页（实时监控图表 + 5 张统计表）、新增键与 TTL 弹窗
```

## 2. 协议与实现约定

- 无认证，连接仅需 host:port（默认 11211）；支持只读、执行/连接超时、代理与跳板，复用既有连接表单通用区块。
- 键名校验：非空、UTF-8 ≤ 250 字节、不含空白/控制字符；客户端本地校验并抛 `ShellException`。
- 键枚举：优先 `lru_crawler metadump all`（处理首行 `OK`，后续 `key=... exp=... la=... cas=... fetch=... cls=... size=... flags=...`，最后 `END`），百分号解码键名；旧服务端返回 `ERROR` 时回退 `stats cachedump <slab> <limit>`（`ITEM key [N b; exp s] cas`）。
- 键详情：优先 meta 命令 `mg key s t f c l h`（`HD s.. t.. f.. c.. l.. h..` / `EN`），不支持时回退 `gets` + `touch` 读取/更新 TTL。
- TTL 弹窗：永不过期 `touch 0`；删除走 `delete`（确认后返回 0）；正数走 `touch`；编辑保存保留 flags 与剩余 TTL（TTL 为 0/永不过期时 exptime=0）。
- 查询与终端命令：`get/gets`、`set/add/replace`、`append/prepend`、`cas`、`delete`（别名 `del/rm`）、`incr/decr`、`touch`、`stats`、`version`、`flush_all`（别名 `flushall`）、`keys`（别名 `ls/keylist`）、`verbosity`、`help`、`clear`。
- 只读连接在客户端层拦截写操作并抛 `ShellReadonlyOperationException`。
- 图标：fx-plus `MemcachedSVGGlyph`（`Memcached.svg`），单色/多彩遵循全局图标主题。
- LLM：`ShellMemcachedTab` 实现 `LLMTabCapability`，提示词位于 `resources/llm/memcached_tool.txt`；`ShellConnectStore.isLLMSupported` 已纳入 memcached。

## 3. 接线清单

- `ShellPrototype.MEMCACHED`、`ShellConnect.isMemcachedType()`、`ShellOsTypeComboBox`、`ShellClientUtil.newClient`
- 连接表单 `ShellAddMemcachedConnectController` / `ShellUpdateMemcachedConnectController` 与 FXML；引导卡片 `shellAddConnectGuid.fxml`（`userData="memcached"`）
- `ShellViewFactory.addMemcachedConnect/updateMemcachedConnect`、`ShellConnectTreeItem`、`ShellTabPane`、`ShellExternalTypeMapper`（DBX `memcached` → Memcached/11211）、`ShellConnectTreeItemValue.extraColor`
- 8 语言 `i18n_*.properties` 各 69 个 `shell.memcached.*` 键，`ShellI18nHelper` 末尾对应 helper 方法

## 4. 测试与回归

- 单元测试：`ShellMemcachedUtilTest`、`MemcachedTerminalAndQueryTest`、`ShellMemcachedLLMToolsTest`
- FXML/图标加载：`ui/memcached/ShellMemcachedFxmlTest`（连接表单、主/首页/键/查询/服务端/终端页、新增键/TTL 弹窗；`MemcachedSVGGlyph` 单色快照非实心块）
- 真服务端协议矩阵：`qa/nosql/MemcachedProtocolMatrixTest`（15 场景，`-Dmemcached.host` 可覆盖）
- UI 业务矩阵：`qa/nosql/MemcachedUiBusinessMatrixTest`（8 语言 i18n、FXML `%key`、接线、LLM 提示词/工具、终端帮助、键编辑保留 flags/TTL、服务端统计）
- 容器：`docker/memcached/docker-compose.yml` 提供 `easyshell-memcached`（11211）与 `easyshell-memcached-meta`（11212，验证 meta 支持分支）
