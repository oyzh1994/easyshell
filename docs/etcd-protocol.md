# etcd 协议接入

> 创建日期：2026-12-24
> 分支：`Etcd`
> 范围：在 EasyShell 中新增 etcd（v3）协议的一等支持：连接管理、键前缀浏览与增删改、键详情（含 TTL 租约）、集群/服务端概览。
> 状态：已落地（连接表单、客户端、键树、键详情、主页、服务端页、8 语言包、单测与本地 etcd 联调）。

## 1. 协议调研

### 1.1 客户端通道选型

etcd v3 以 gRPC 为原生协议，同时在内置的 grpc-gateway 中暴露 HTTP/JSON 接口（`/v3/*`）：

| 通道 | 依赖 | 结论 |
| --- | --- | --- |
| gRPC（`jetcd` / 官方 client） | grpc-java、protobuf、netty 等一大套外置驱动 | 需要走驱动外置 + 安装链路，启动与包体成本高 |
| HTTP/JSON（grpc-gateway） | JDK `HttpClient` + 项目已内置的 fastjson2 | **采用**：零外置驱动，实现与协议语义一一对应 |

因此 etcd 不需要在 `drivers.json` 声明协议驱动，也不受外置驱动版本守卫约束。

### 1.2 接口约定（v3.4+）

- 网关前缀：v3.4 起为 `/v3/*`（3.2 及以前 `v3alpha`，3.3 为 `v3beta`）；前缀可通过连接扩展项 `etcdApiPrefix` 覆盖。
- 编码：`key` / `value` 为 byte[]，JSON 中为 base64；`revision`、`lease`、`TTL`、`limit`、`dbSize` 等 64 位整数在响应里是字符串，请求里字符串与数字均可。
- 认证：`POST /v3/auth/authenticate {"name","password"}` 返回 `token`，后续请求带 `Authorization: <token>`。
- 错误：HTTP 4xx/5xx + JSON；3.5 及以前常见 `{error, code, message}`，3.6 起为 `google.rpc.Status {code, message, details}`；统一按 `message` → `error` → HTTP 状态码的顺序提取。
- 前缀范围：`range_end = prefix 末尾字节 + 1`（遇 0xFF 截断；全 0xFF 时取 `\0`）；全量扫描是 `key = \0`、`range_end = \0`。
- 列表只取键：`keys_only: true` 不返回值；计数用 `count_only: true`；分页用 `limit` + 下一页起始键 = 上一页最后一个键 + `\0`。
- 常用端点：

| 能力 | 端点 |
| --- | --- |
| 键查询 / 写入 / 删除 | `POST /v3/kv/range`、`/v3/kv/put`、`/v3/kv/deleterange` |
| 租约 | `POST /v3/lease/grant`、`/v3/lease/revoke`、`/v3/lease/timetolive`、`/v3/lease/leases`、`/v3/lease/keepalive`（流式，取首帧） |
| 集群成员 | `POST /v3/cluster/member/list` |
| 端点状态 | `POST /v3/maintenance/status`（version / dbSize / dbSizeInUse / leader / raftIndex / raftTerm / raftAppliedIndex / isLearner） |
| 告警 | `POST /v3/maintenance/alarm {"action":"GET"}` |
| 认证状态 / 认证 | `POST /v3/auth/status`、`/v3/auth/authenticate` |
| 版本 | `GET /version`（`etcdserver`、`etcdcluster`） |

### 1.3 传输与连接

- TLS：沿用 `ShellConnect.sslMode`，开启后使用 `https` 并信任全部证书（与 HTTP 工作区一致）。
- 代理：沿用 `enableProxy` + `ShellProxyConfig`，HTTP 代理经 JDK `HttpClient.proxy(...)`；SOCKS 不支持（JDK HttpClient 限制）。
- 跳板机：复用 ZK 的做法，`SSHJumpForwarder` 把远端 `host:port` 转发到 `127.0.0.1:<localPort>`，客户端基址改为本地地址。
- 只读模式：`ShellConnect.readonly` 拦截写操作（put / delete / 租约授予与撤销）。

## 2. 功能范围（首版）

| 模块 | 能力 |
| --- | --- |
| 连接 | 新增 / 编辑 / 测试连接；主机 + 端口（默认 2379）、用户名密码（etcd 认证）、TLS、只读、超时、代理、跳板机；默认协议图标与连接树菜单 |
| 键树 | 左侧按 `/` 分层的前缀树，根节点全量扫描（`keys_only` + 分页）后一次挂载；过滤（CTRL/COMMAND+F）；刷新、新增键、删除、复制键名 |
| 键详情 | 值查看 / 编辑（`ShellDataEditor`）、保存、删除、刷新；元数据：创建版本、修改版本、版本号、租约 ID；写入时可指定 TTL（自动授予租约） |
| 主页 | 服务端版本、集群版本、集群 ID、成员 ID、当前 revision、leader |
| 服务端页 | 端点状态（版本、集群版本、集群/成员 ID、revision、raft 任期/索引/已应用索引、leader、学习者、DB 大小/已用大小、认证状态、告警数）+ 集群成员表（ID、名称、Peer URL、Client URL、是否 leader、是否学习者） |
| 租约 | 客户端具备 grant / revoke / timetolive / leases / keepalive；界面在新增/编辑键时支持 TTL |

暂不包含（后续迭代）：watch 实时刷新、认证用户/角色管理、压缩与告警处理、defragment/snapshot、终端命令、导入导出/传输、LLM 工具。

## 3. 分层设计

```
cn.oyzh.easyshell.etcd
  ShellEtcdClient           v3 HTTP 客户端（ShellBaseClient）：连接、认证、KV、租约、成员、状态
  ShellEtcdOptions          extras 扩展项封装：etcdApiPrefix（默认 /v3）
  ShellEtcdUtil             字节/文本工具（前缀结束值、分页下一键、编解码、formatSize）

cn.oyzh.easyshell.dto.etcd
  ShellEtcdKV              key(Bytes) / value(Bytes) / createRevision / modRevision / version / lease
  ShellEtcdHeader          clusterId / memberId / revision / raftTerm
  ShellEtcdVersion         serverVersion / clusterVersion
  ShellEtcdStatus          header + version / dbSize / dbSizeInUse / leader / raftIndex / raftTerm / raftAppliedIndex / isLearner
  ShellEtcdMember          id / name / peerURLs / clientURLs / isLearner
  ShellEtcdMemberItem      成员表格行（id / name / peerUrls / clientUrls / leader / learner）
  ShellEtcdLease           id / ttl / grantedTtl / keys
  ShellEtcdAlarm           memberId / alarm

cn.oyzh.easyshell.trees.etcd
  ShellEtcdTreeView        键树（RichTreeView），root() 即根节点
  ShellEtcdTreeItem        RichTreeItem 基类（统一 getTreeView）
  ShellEtcdTreeItemFilter  键树过滤器
  root/ShellEtcdRootTreeItem(+Value)      根节点（全量扫描键空间后按 "/" 分组挂载）+ 右键菜单
  folder/ShellEtcdFolderTreeItem(+Value)  目录（前缀，含尾 "/"），右键新增键/复制前缀/删除前缀
  key/ShellEtcdKeyTreeItem(+Value)        键（叶子），双击打开键详情，右键打开/复制键名/删除/刷新

cn.oyzh.easyshell.tabs.etcd
  ShellEtcdTab(+Controller) / ShellEtcdTabPane / shellEtcdTab.fxml   主标签页（左树右页）
  home/ShellEtcdHomeTab(+Controller)     主页信息
  node/ShellEtcdKeyTab(+Controller)      键详情（单页：编辑器 + TTL + 元数据）
  server/ShellEtcdServerTab(+Controller) 服务端信息与成员表格

cn.oyzh.easyshell.controller.connect.etcd
  ShellAddEtcdConnectController / ShellUpdateEtcdConnectController + fxml/connect/etcd/*.fxml

cn.oyzh.fx.plus.gui.svg.glyph.protol.EtcdSVGGlyph（fx-svg/protol/etcd.svg，来自 fx-plus）
```

## 4. 接入点清单

| 位置 | 改动 |
| --- | --- |
| `internal/ShellPrototype` | 新增 `ETCD = "Etcd"` |
| `domain/ShellConnect` | 新增 `isEtcdType()` |
| `util/ShellClientUtil#newClient` | `isEtcdType()` → `new ShellEtcdClient(connect)` |
| `tabs/ShellTabPane#connectionOpened` | `isEtcdType()` → `ShellEtcdTab.of(connect)` |
| `util/ShellViewFactory` | `addEtcdConnect` / `updateEtcdConnect` |
| `fx/ShellOsTypeComboBox` | 类型项、`selectType`、`getGlyph` |
| `controller/connect/ShellAddConnectGuidController` + `fxml/connect/shellAddConnectGuid.fxml` | 新增连接引导卡片 |
| `trees/connect/ShellConnectTreeItem` | `isEtcdType()`、编辑连接分支 |
| `trees/connect/ShellConnectTreeItemValue` | 协议配色 |
| `store/ShellConnectStore` | 无需改动：etcd 无关联配置表，`initExtra`/`delete` 保持原逻辑 |
| `util/ShellI18nHelper` | etcd 文案方法 |
| `resources/i18n_*.properties`（8 种语言） | `shell.etcd.*` 键 |

## 5. 关键实现约定

- 键以 UTF-8 解码展示；值保留原始字节（`byte[]`），编辑时按 UTF-8 写回。
- 树加载：根节点一次性调用 `keys("")` 全量扫描键空间（`\0` 全范围、`keys_only`），后台线程按 "/" 分段构造目录/键节点后一次性挂到 FX 线程；目录与键都参与排序，目录可与键同名。
- 新增/编辑键的 TTL：TTL > 0 时先 `/v3/lease/grant` 再 `/v3/kv/put` 携带 lease；TTL 为 0 表示不附加租约（保存后原租约不再绑定）。旧租约不主动 revoke，避免共享租约误删其他键，留自然过期。
- 只读连接：键标签页禁用编辑器、TTL 输入框与保存/删除按钮；所有写操作在客户端层统一抛出 `ShellReadonlyOperationException`。
- 不新增 `ShellConnect` 字段：协议特有配置一律走 `extras`（`ShellEtcdOptions`）。
- 线程模型：所有 HTTP 请求都在后台线程执行（初始化、刷新、增删键使用 `StageManager.showMask`，首页标签使用 `BackgroundService`），界面更新统一经 `FXUtil.runWait`/`FXUtil.runLater` 回到 FX 线程；`loadItems`/`reloadAll` 为同步方法，内部对 `disable`/`enable` 与子节点挂载自动切回 FX 线程。
- keepalive 流式响应：`HttpRequest.timeout` 可能覆盖到响应体读取并直接关闭流，首帧 JSON 读取额外使用略短于请求超时的有界等待（`executeTimeOut` 的 3/4，最小 500ms），超时后关闭流并抛出 `ShellException`，首帧解析会跳过字符串内部的 `{}`。

## 6. 测试

### 6.1 Docker 测试环境

`docker/etcd/docker-compose.yml` 基于 `bitnamilegacy/etcd:3.5.17` 启动两个实例：

| 容器 | 地址 | 认证 |
| --- | --- | --- |
| `easyshell-etcd` | `127.0.0.1:2379` | 无认证 |
| `easyshell-etcd-auth` | `127.0.0.1:2381` | `root` / `123456` |

```bash
cd docker/etcd && docker compose up -d
```

### 6.2 测试清单

| 测试类 | 说明 |
| --- | --- |
| `etcd/ShellEtcdUtilTest` | 前缀结束值、分页下一键、base64 编解码、大小格式化 |
| `etcd/ShellEtcdDtoTest` | 数据模型解析：无符号 64 位 ID 字符串、base64 字节、租约嵌套结果、空 json 安全 |
| `etcd/ShellEtcdClientRobustnessTest` | 伪服务端覆盖：401 重新认证并重试（仅重试一次、无用户不重试）、keepalive 流式首帧超时有界等待、字符串内花括号、自定义网关前缀、关闭幂等与重启 |
| `etcd/ShellEtcdClientIntegrationTest` | 客户端真服务集成：CRUD、前缀边界、跨页分页（1003 键）、并发读写、自定义网关前缀、租约、只读、认证、关闭/重启、不可达端点 |
| `etcd/ShellEtcdTreeIntegrationTest` | 键树按 `/` 分组、排序、查找与重新加载 |
| `qa/nosql/EtcdProtocolMatrixTest` | QA 协议矩阵：conn-metadata、kv-crud、prefix-scan、prefix-boundary、delete-prefix、pagination、lease-lifecycle、lease-expire、readonly-guard、auth-flow（端点不可达显式 SKIP） |
| `qa/nosql/full/NoSqlClassicCaseMatrixTest` | 非 SQL 经典案例矩阵的 etcd 分组：空值 vs 缺失、二进制安全、revision/version 语义（需 `-Deasyshell.conn=<导出连接文件>`，端点不可达显式 SKIP） |
| `ui/etcd/ShellEtcdFxmlTest` | 连接表单与主/首页/键/服务端标签页 FXML 加载及字段注入 |

```bash
mvn -o test -Dtest='ShellEtcd*Test,EtcdProtocolMatrixTest'
```

- 协议矩阵端点可用 `-Detcd.host`（默认 `127.0.0.1:2379`）与 `-Detcd.auth.host`（默认 `127.0.0.1:2381`）覆盖。
