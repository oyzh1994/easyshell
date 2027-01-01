# Dragonfly 协议接入

> 创建日期：2027-01-01
> 分支：`Dragonfly`
> 范围：EasyShell 以 `ShellPrototype.DRAGONFLY = "Dragonfly"` 接入 Dragonfly（Redis 协议兼容，jedis 8 V2 实现）：
> 连接管理、树与多库、键空间浏览/编辑、查询编辑器、终端、服务端监控、LLM 工具、8 语言 i18n、图标 `DragonflySVGGlyph` 与 Docker 环境。

## 1. 分层设计

```
cn.oyzh.easyshell.dragonfly
  ShellDragonflyClient        jedis 8 V2 客户端封装（单机/哨兵/emulated cluster、连接池、命令与键操作）
  ShellDragonflyConnectUtil   连接参数与连接校验
  ShellDragonflyConnManager   连接池/连接管理
  ShellDragonflyHelper        SSL/工具辅助
  ShellDragonflyKeyUtil       键扫描、键对象/类型/元数据、删除/重命名/复制等键工具
  ShellDragonflyLLMTools      LLM 工具（8 个 @Tool，见 resources/llm/dragonfly_tool.txt，含跨库命令执行）

cn.oyzh.easyshell.dto.dragonfly
  ShellDragonflyInfoProp / ShellDragonflyClientItem

cn.oyzh.easyshell.dragonfly.key            键/字段/成员模型
cn.oyzh.easyshell.domain.dragonfly         连接配置领域对象
cn.oyzh.easyshell.data.dragonfly            数据导入/导出/传输 handler
cn.oyzh.easyshell.query.dragonfly           查询编辑器、Token 分析与结果模型
cn.oyzh.easyshell.terminal.dragonfly        Dragonfly 命令补全/执行器/帮助（DragonflyCommandRegistry 等）
cn.oyzh.easyshell.trees.dragonfly           根/数据库/键列表/各类键节点/查询/订阅/服务器/终端树节点
cn.oyzh.easyshell.tabs.dragonfly            主标签页、首页、键标签页（string/hash/list/set/zset/stream/json/row 等）、查询、订阅、终端、服务端
cn.oyzh.easyshell.controller.dragonfly      连接页与各弹窗/操作控制器
cn.oyzh.easyshell.util.dragonfly            版本/命令工具、缓存、视图工厂
cn.oyzh.fx.plus.gui.svg.glyph.protol.DragonflySVGGlyph（fx-plus）+ resources/fx-svg/protol/dragonfly.svg
```

## 2. 协议与实现约定

- 基于 Redis 协议（jedis 8 V2，驱动声明复用 `redis.clients:jedis`，`driverClass=redis.clients.jedis.RedisClient`）；连接表单包含主机、端口、用户名/密码、数据库、SSL、代理与跳板等通用能力。
- 版本识别：`INFO server` 的 `redis_version`（7.4.0）用于能力检查兼容性；`dragonfly_version`（`df-v1.27.1`）用于界面/LLM 展示。`ShellDragonflyInfoProp.getRedisVersion()` / `getDragonflyVersion()` 分别读取，客户端 `getServerVersion()` 优先 Redis 兼容版本，`getDragonflyVersion()` 返回展示版本。
- 多库：`CONFIG GET databases` = 16，`SELECT` 0..15 隔离；树中展示 16 个 `db` 节点。
- 数据类型：string、hash、list、set、zset、stream，以及 bitmap（type=STRING）、hll、geo、JSON（模块可用，`TYPE` 返回 `ReJSON-RL`，客户端包装为 JSON 类型）。
- `COPY`：Dragonfly 无原生 `COPY`，客户端 `copy(dbIndex, srcKey, dstKey, db, replace)` 使用 `DUMP` + `PTTL` + `RESTORE` 模拟；保留 TTL，支持跨库与 `replace`，目标已存在且未指定 `replace` 时捕获 `BUSYKEY` 返回 `false`。
- `OBJECT` / `MEMORY USAGE`：Dragonfly 不支持，`memoryUsage/objectEncoding/objectIdletime/objectRefcount` 返回 `null`（不抛异常），键节点内存信息降级显示 `N/A`；`MEMORY STATS/HELP` 仍可用。
- 命令元数据：`COMMAND` 返回 271 条且只有 7 个字段（无嵌套 subcommands，多词子命令是扁平的 `ACL SETUSER` 等）。`ShellDragonflyClient.commandList()` 解析原始 `COMMAND` 列表；`commandInfo()` 无参时基于 `COMMAND` 原始结果构建全部 `CommandInfo`，有参时逐条执行 `COMMAND INFO <single>`（Dragonfly 不支持多参/无参）；`commandDocs()` 捕获异常返回空 Map（Dragonfly 返回 `+OK` 触发类型异常）；`commandGetKeys()` 返回空列表。`DragonflyCommandRegistry.from(...)` 将扁平多词条目重组为嵌套子命令树，补全/帮助/查找正常。
- 服务端管理：`INFO` 各分区、`CLIENT LIST`（字段较 Redis 缺失 `flags/cmd/user`，解析时按缺省值处理）、`CLIENT SETNAME/GETNAME`、`ACL LIST/WHOAMI/GETUSER/SETUSER`、`SLOWLOG GET`、`ROLE`、`PUBSUB CHANNELS` 可用；对应服务端页签含实时监控图表与统计/客户端/慢日志/订阅等子页签。
- 只读连接在客户端层拦截写操作并抛 `ShellReadonlyOperationException`；CLI/集群/哨兵语义沿用 Redis 基类约束。
- 集群限制：emulated cluster 下 `CLUSTER SLOTS` 返回容器内网 `172.17.0.x`，Windows 宿主机默认不可直连；本地只验证集群检测与元数据/容错，真实跨节点需在容器网络或可达网络环境验证。
- LLM：`ShellDragonflyTab` 实现 `LLMTabCapability`；提示词 `src/main/resources/llm/dragonfly_tool.txt` 覆盖全部 8 个工具（含 `dragonfly_execute_command_in_database`），说明不支持命令、DUMP+RESTORE 模拟复制及只读辅助工具定位；`ShellLLMTools` 协议描述、可用协议归一化与数据库版本（`dragonfly_version`）已接入，`ShellConnectStore.isLLMSupported` 包含 Dragonfly。

## 3. 接线清单

- `ShellPrototype.DRAGONFLY`、`ShellConnect.isDragonflyType()`、`ShellConnectStore`（Dragonfly 类型/SSL/LLM/extra 存取）、`ShellClientUtil.newClient`
- 树/页签：`ShellDragonflyTreeView`、`ShellDragonflyTabPane`、`ShellDragonflyHomeTab`、`ShellDragonflyKeyTab`、`ShellDragonflyServerTab`、`ShellDragonflyTerminalTab`、`ShellDragonflyQueryTab`、`ShellDragonflySubscribeTab`
- 连接表单 `shellAddDragonflyConnect.fxml` / `shellUpdateDragonflyConnect.fxml` 与控制器；引导页 `fxml/connect/shellAddConnectGuid.fxml` 新增 `userData="dragonfly"` 卡片（OTHER 分组，Valkey 之后）；`ShellAddConnectGuidController`、`ShellOsTypeComboBox`（`getGlyph("dragonfly")` → `DragonflySVGGlyph`）、`ShellConnectTreeItem/Value`（颜色 `#0F766E`）、`ShellViewFactory.addDragonflyConnect/updateDragonflyConnect`
- 外部类型映射 `ShellExternalTypeMapper`（`dragonfly` → 6379 默认端口）、`ShellBackgroundManager`、`ShellTabPane`、`ShellConnectTextField`
- 驱动声明：`src/main/resources/driver/drivers.json` 在 `redis` 后新增 `dragonfly`（复用 jedis 8，`dependencyMode=pom`）；`src/main/resources/fxml/about.fxml` 依赖说明；`src/main/resources/internal_protocols.txt`
- 8 语言资源 `i18n_*.properties` 各新增 150 个 `shell.dragonfly.*` 键；`ShellI18nHelper` 新增 30 个 `dragonfly*` 与 10 个 `shellDragonflyTitle*` helper
- 图标：协议品牌图标统一使用 fx-plus `cn.oyzh.fx.plus.gui.svg.glyph.protol.DragonflySVGGlyph` + `fx-svg/protol/dragonfly.svg`（1024x1024 龙形纯 path）；键类型图标沿用当前分支 Redis/Valkey 约定放在 `fx/svg/glyph/dragonfly` + `font/dragonfly`

## 4. 真实环境与回归

- Docker：`docker/dragonfly/docker-compose.yml` 提供 `easyshell-dragonfly`（16379，无认证）与 `easyshell-dragonfly-auth`（16381，`default/123456`）；镜像 `dragonflydb/dragonfly:v1.27.1`，必须 `--proactor_threads=2`。说明见 `docker/dragonfly/README.md`。
- 测试端点：默认 `-Ddragonfly.host=127.0.0.1:16381 -Ddragonfly.user=default -Ddragonfly.password=123456`。
- 真实服务矩阵：
  - `qa/nosql/DragonflyProtocolMatrixTest`（14 场景：连接元数据/各数据类型/键生命周期/多库隔离/DUMP+RESTORE 复制/COMMAND 元数据/额外类型/缺失能力容错/管理命令/查询执行/Unicode 与二进制往返）
  - `qa/nosql/full/DragonflyFullMatrixTest`（23 场景：终端 eval/命令注册/页签名/多库、全数据类型含 JSON/bitmap/geo/stream、查询、业务、键对象 N/A 降级）
  - `qa/nosql/DragonflyUiBusinessMatrixTest`（8 场景：8 语言 150 键、48 个 FXML `%key`、连接接线、drivers/about/internal_protocols、LLM 提示词 8 工具、终端单命令帮助、键元数据 N/A、INFO/CLIENT LIST/SLOWLOG）
  - `ui/dragonfly/ShellDragonflyFxmlTest`（5 场景：48 个 Dragonfly FXML 加载、连接页校验、主页签版本/库数=16、服务页签 init/subControllers）
  - `ui/dragonfly/ShellDragonflyGuiIntegrationTest`（3 场景：真实 Stage 树加载 16 库、展开 db0/键列表扫描 8 种键类型与内存 N/A、主页签/键标签页/终端页签/服务页签）
- 回归入口见 `docs/regression-runbook.md`。
