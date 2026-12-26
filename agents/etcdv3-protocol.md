# etcdv3 协议接入

> 创建日期：2026-12-24
> 分支：`EtcdV3`
> 范围：在 EasyShell 中新增 etcdv3（etcd v3）协议的一等支持：连接管理、键前缀浏览与增删改、键详情（含 TTL 租约）、集群/服务端概览、查询与终端。
> 状态：已落地（连接表单、jetcd 外置驱动客户端、键树、键详情、主页、服务端页、查询、终端、8 语言包、单测与本地 etcdv3 联调）。
>
> 演进说明：首版基于 JDK `HttpClient` 直连 grpc-gateway（HTTP/JSON，零外置驱动），已按外置协议驱动规范改为官方 Java 客户端
> `jetcd`（gRPC，`io.etcd:jetcd-core`，Maven 中央仓库最新稳定版 `0.8.8`）。旧 HTTP/JSON 客户端与 `ShellEtcdOptions`
> 已整文件归档到 `../legacy/src/main/java/cn/oyzh/easyshell/etcd`（及 `legacy/src/test/java/.../ShellEtcdClientRobustnessTest.java`），
> 仅作备查，不再参与编译。

## 1. 协议调研

### 1.1 客户端通道选型

etcd v3 以 gRPC 为原生协议，同时在内置的 grpc-gateway 中暴露 HTTP/JSON 接口（`/v3/*`）：

| 通道 | 依赖 | 结论 |
| --- | --- | --- |
| gRPC（官方 Java 客户端 `jetcd`） | jetcd-core 及其传递的 grpc-java、vertx、protobuf、netty、guava 等 | **采用**：与 ZK/Redis/Mongo 一致走外置协议驱动，由 `drivers.json` 声明、`ShellProtocolDriverGuard` 门控，安装后按需追加到应用类加载器 |
| HTTP/JSON（grpc-gateway） | JDK `HttpClient` + 项目已内置的 fastjson2 | 首版方案；缺少 gRPC 原生能力且与项目外置协议体系统一，已归档 |

etcdv3 在 `../src/main/resources/driver/drivers.json` 的 `protocols` 段声明为外置协议驱动：

- `id/protocols`：`etcdv3`；`version`：`0.8.8`；`maven`：`io.etcd:jetcd-core:{version}`；`dependencyMode`：`pom`；
- `driverClass`：`io.etcd.jetcd.Client`（锚点类，发行包里只有装好驱动才能加载到）；
- `libraries`：显式列全 34 个运行期制品（jetcd 4、grpc 8、vertx 2、netty 15、protobuf/guava/failsafe/perfmark/proto-google-common-protos），
  共享的 slf4j-api 由应用内置，不随 etcdv3 驱动安装；
- `../pom.xml` 中以 `compile` 声明 `io.etcd:jetcd-core:${etcdv3.version}`（开发态构建类路径可用），
  同时把 jetcd/grpc/vertx/perfmark/proto-google-common-protos/failsafe 以及 4.2 拆分出的 netty 制品写进
  `spring-boot-maven-plugin` 的 `<excludes>`，发行包不携带；
- 连接前门控：`ShellEventUtil.connectionOpened → ShellProtocolDriverGuard.verifyBeforeConnect(connect.getType(), ...)`
  以及 etcdv3 新增/编辑表单的「测试连接」都走同一门控；`EtcdV3` 经 `protocolOf` 归一到 `etcdv3` 与清单 id 一致；
  严格模式（`-Deasyshell.driver.strict=true`）下未安装驱动直接拦截并打开安装页。

**netty 版本统一**：jetcd 0.8.8 的 grpc-netty 1.84.0 依赖 netty 4.2.x（`netty-codec-base`/`netty-codec-http2` 4.2.16），
而项目原先由 jfxvnc/fx-vnc 带到 netty 4.1.142。直接混用运行 jetcd 会报
`ClassNotFoundException: io.netty.util.LeakPresenceDetector`。因此 pom 新增 `<netty.version>4.2.16.Final</netty.version>`
并通过 `<dependencyManagement>` import `io.netty:netty-bom`，全工程（jfxvnc + jetcd）统一 netty 4.2.16.Final；
`drivers.json` 中 `jfxvnc` 与 `etcdv3` 的 netty 类库同步为 4.2.16.Final（jfxvnc 的 `netty-codec` 替换为 `netty-codec-base` + `netty-codec-compression`）。
实测真实 VNC 容器 `VncProtocolLiveTest` 在该版本下握手/渲染通过。

### 1.2 协议能力与 RPC 对应

gRPC 场景下由 jetcd 负责编码（key/value 为 `ByteSequence` 原始字节，不再有 base64 文本往返）：

| 能力 | jetcd 调用 |
| --- | --- |
| 键查询 / 写入 / 删除 | `KVClient get/put/delete`（`GetOption` 支持 range、keysOnly、countOnly、limit；`PutOption.withLeaseId`；`DeleteOption.withRange`） |
| 租约 | `LeaseClient grant/revoke/timeToLive/keepAliveOnce`（`LeaseOption.withAttachedKeys()` 取关联键，返回原始键文本） |
| 集群成员 | `ClusterClient.listMember` |
| 端点状态 | `MaintenanceClient.statusMember(endpoint)`（version / dbSize / dbSizeInUse / leader / raftIndex / raftTerm / raftAppliedIndex / isLearner / header） |
| 告警 | `MaintenanceClient.listAlarms` |
| 凭据校验 / 认证状态 | 凭据校验走 `AuthClient.userList`（jetcd 自动认证）；认证开关判断走 HTTP 网关 `POST /v3/auth/status`（500ms 限时），失败时回退 `userList` 推断 |
| 用户 / 角色 / 权限 | `AuthClient userAdd/userDelete/userChangePassword/userGrantRole/userRevokeRole/userList/userGet`、`roleAdd/roleDelete/roleGrantPermission/roleRevokePermission/roleList/roleGet`、`authEnable/authDisable`（内置 `root` 角色由客户端本地构造） |
| 版本 | 优先 HTTP `GET /version`（`etcdserver` + `etcdcluster`），失败回退 gRPC `statusMember().getVersion()`（此时 clusterVersion 为空） |

范围/分页语义与首版保持一致，仍由 `ShellEtcdV3Util` 计算：

- 前缀结束值：`range_end = prefix 末尾字节 + 1`（遇 0xFF 截断；全 0xFF 时取 `\0`）；全量扫描是 `key = \0`、`range_end = \0`。
- 列表只取键：`withKeysOnly(true)` 不返回值；计数用 `withCountOnly(true)`；分页 `withLimit(1000)` + 下一页起始键 = 上一页最后一个键 + `\0`。
- 64 位无符号字段（clusterId / memberId / leader / leaseId / 告警 memberId）在 jetcd 中是 Java `long`，统一用
  `Long.toUnsignedString(...)` 转成字符串，避免负数展示。

jetcd 0.8.8 能力边界（相对首版 HTTP 网关的差异）：

- 无 `LeaseLeases` RPC：客户端不提供「租约列表」方法（界面未使用；需要时可按已知租约 ID 调 `timeToLive`）；
- 无 `AuthStatus` RPC：认证是否开启由 HTTP 网关 `POST {endpoint}/v3/auth/status` 判断——认证关闭时匿名返回
  `{"header":...}`（无 `enabled` 字段）即 `false`；认证开启时匿名返回 `user name is empty` 即 `true`；请求失败时才回退
  `userList()` 推断（旧推断在「已建 root 用户但未开启认证」时会误报 `true`，已由 HTTP 方案修正）；
- 内置 `root` 角色不存于服务端（`roleList()` 不含、`roleGet("root")` 报 `role name not found`），隐式拥有 `[\0, \0)` 全部键读写权限；
  客户端 `role("root")` 本地构造、`roles()` 置顶加入 `root` 并跳过服务端同名项；`root` 角色禁止删除/授权/撤销，但可授予给用户；
- 无 grpc-gateway 前缀概念：`etcdApiPrefix` 扩展项（`ShellEtcdOptions`）随旧客户端一并归档废弃；
- 不再需要手工处理 401/token 过期重试：jetcd 内部按连接凭据自动认证与刷新。

### 1.3 传输与连接

- TLS：沿用 `ShellConnect.sslMode`，开启时端点用 `https://` 并通过 `ClientBuilder.sslContext(...)` 信任全部证书
  （`InsecureTrustManagerFactory.INSTANCE`，不做主机名校验，与其它协议一致）。
- 代理：jetcd 没有代理配置入口，复用 `ShellDBProxyTunnel` 在本机起回环隧道端口（支持 HTTP/SOCKS）再交给 jetcd；
  跳板机先于代理建立（先 `SSHJumpForwarder` 转发，再在本地地址上叠代理隧道，与首版顺序一致）。
- 跳板机：复用 ZK 的做法，`SSHJumpForwarder` 把远端 `host:port` 转发到 `127.0.0.1:<localPort>`。
- 认证：配置了用户名时 `start()` 会先用 `userList()` 校验凭据——返回用户列表、或返回 `permission denied`
  （普通限权用户）都视为凭据有效；错误密码会抛出含 `authentication failed` 的 `ShellException`；
  开启认证但未配置用户时，`statusMember` 可匿名成功但 KV 请求会返回 `user name is empty`。
- 超时：连接阶段 `connectTimeout` 取连接超时（最小 1s），每个请求通过 `CompletableFuture.get(executeTimeOut)` 有界等待，
  超时取消 future 并抛 `etcdv3 request timed out: <action>`；不可达/UNAVAILABLE 统一包装为
  `Unable to connect to etcdv3 endpoint: <endpoint> (<原因>)`。
- 只读模式：`ShellConnect.readonly` 在客户端层拦截写操作（put / delete / deletePrefix / 租约授予、续期与撤销），
  统一抛 `ShellReadonlyOperationException`。

## 2. 功能范围

| 模块 | 能力 |
| --- | --- |
| 连接 | 新增 / 编辑 / 测试连接；主机 + 端口（默认 2379）、用户名密码（etcdv3 认证）、TLS、只读、超时、代理、跳板机；默认协议图标与连接树菜单 |
| 键树 | 左侧按 `/` 分层的前缀树，节点展示对齐 ZK：目录/键均支持完整路径或节点名称（跟随「节点显示」设置），目录右侧灰色 `(N)` 展示目录下键总数，键与目录路径重合时合并为同一节点（承载键且可展开子节点），带租约的键使用时钟图标标识临时属性，子节点按名称排序；根节点全量扫描（`keysOnly` + 分页）后一次挂载；过滤（CTRL/COMMAND+F）；刷新、新增键（完整表单，提交即写入并刷新定位）、删除、复制键名/路径、修改TTL（对齐redis：键节点及承载键的目录节点右键「修改TTL」） |
| 键详情 | 值查看 / 编辑（`ShellDataEditor`）、保存、删除、刷新；右侧 HEX 页签只读查看值原始字节（对齐 ZK/Redis，切换页签或数据变更时刷新）；元数据：创建版本、修改版本、版本号、租约 ID；底部展示 `TTL : <秒>`（-1 表示无租约，永不过期，对齐redis样式），点击可打开修改TTL弹窗；保存值沿用当前租约，TTL 通过修改TTL弹窗调整 |
| 数据历史 | 对齐 ZK 节点历史入口（键节点及承载键的目录节点右键「数据历史」）；基于 etcdv3 MVCC 版本历史实现，通过 watch 从历史 revision 回放读取该键全部可用变更（PUT/DELETE），列表展示类型/修改版本/版本号/大小，右侧只读预览历史值；支持刷新与「还原此版本」（写回历史值并保留当前键租约，DELETE 版本不可还原）；较早版本被压缩时自动从压缩点+1重试并在底部提示；同一键历史窗口单例 |
| 主页 | 服务端版本、集群版本、集群 ID、成员 ID、当前 revision、leader |
| 服务端监控 | 对齐 ZK 服务页：顶部 8 张指标卡（集群健康、数据库使用、Revision、Raft 同步、写入吞吐、WAL 落盘 P99、进程内存/CPU、服务端版本/认证）+ 每 3 秒自动刷新（可开关/手动刷新，展示最后更新耗时与端点）；子页签：实时监控（数据库大小、Revision、Raft 索引、写入吞吐 4 张折线图）、端点信息（基本信息/存储与版本/Raft 与集群/运行时指标四组详情）、集群成员表（ID、名称、Peer/Client URL、Leader、学习者）、告警表。运行时指标从 `/metrics` 读取（键数、提案速率、WAL fsync/后端提交 P99、内存与 CPU），不可用时优雅降级 |
| 用户管理（认证） | 对齐 ZK 认证入口「用户」树节点：根节点下「用户」分类节点，双击/右键打开单例「用户」页签。顶部刷新图标 + 认证状态开关（FXToggleSwitch，开关文案展示「认证状态：已开启/未开启」，切换前确认，取消或失败时回退开关状态）；用户页签：搜索、刷新、新增用户（用户名/密码/确认密码/勾选角色）、删除、复制用户名、管理角色（勾选差量授予/撤销）、修改密码；角色页签（上下分栏）：角色搜索、刷新、新增、删除（内置 `root` 角色禁用删除）、下方直接展示权限列表（类型/键/范围）并提供授予（权限类型 READWRITE/READ/WRITE、键、前缀开关、范围预览）与撤销（选中内置 `root` 角色时授予/撤销按钮与右键菜单项保留但禁用）；无需管理员凭据但认证已开启时提示去配置凭据；只读连接禁用全部写操作 |
| 树结构 | 对齐 ZK：根节点下为「键空间(N) / 查询(N) / 用户 / 终端 / 服务」分类节点；键空间与查询懒加载，键空间默认折叠（仍加载键总数）；服务入口从底部工具栏移入树内 |
| 查询 | 持久化查询（`ShellQueryStore`，按连接 iid 隔离），支持多行 etcdctl 风格脚本（`#` 注释、逐行错误定位），保存/运行快捷键与未保存关闭确认；结果页对齐 ZK，按命令匹配对应信息页：`get <key>` → 数据页（可编辑保存并沿用租约）+ 状态页（创建/修改版本、版本号、租约、剩余TTL）、`get <prefix> --prefix` / `ls` / `get --keys-only` → 键列表页、`status` → 端点信息页、`version` → 版本页、`member` → 集群成员页、`alarm` → 告警页、`lease grant` / `lease timetolive` → 租约页；多行脚本按行依次追加结果页 |
| 终端 | 固定连接 etcdv3 终端，支持命令历史、Tab 补全（命令/选项/键前缀）、帮助，执行 `get/put/del/ls/status/member/version/lease/alarm/help/clear` |
| 租约 | 客户端具备 grant / revoke / timeToLive / keepAlive（单次续期）；新增键时可指定 TTL；已有键通过右键「修改TTL」或键详情底部 `TTL` 展示打开修改TTL弹窗（对齐redis：-1 永不过期/移除租约，0 立即过期/删除键，>0 授予新租约）；不提供租约列表 |

暂不包含（后续迭代）：watch 实时刷新、压缩与告警处理、defragment/snapshot、导入导出/传输、LLM 工具、租约列表。

## 3. 分层设计

```
cn.oyzh.easyshell.etcdv3
  ShellEtcdV3Client           jetcd gRPC 客户端（ShellBaseClient）：连接/跳板/代理隧道、凭据校验、KV、租约、成员、状态、告警、HTTP `/version` 与 `/metrics`（2s 限时）
  ShellEtcdV3Util             字节/文本工具（前缀结束值、分页下一键、编解码、resolveKey、formatSize、display二进制展示）

cn.oyzh.easyshell.dto.etcdv3
  ShellEtcdV3KV              from(jetcd KeyValue)：key(Bytes) / value(Bytes) / createRevision / modRevision / version / lease
  ShellEtcdV3Header          from(Response.Header)：clusterId / memberId / revision / raftTerm
  ShellEtcdV3Version         from(StatusResponse) + parse(JSONObject)：serverVersion / clusterVersion
  ShellEtcdV3Status          from(StatusResponse)：header + version / dbSize / dbSizeInUse / leader / raftIndex / raftTerm / raftAppliedIndex / isLearner
  ShellEtcdV3Member          from(jetcd Member)：id / name / peerURLs / clientURLs / isLearner
  ShellEtcdV3MemberItem      成员表格行（id / name / peerUrls / clientUrls / leader / learner）
  ShellEtcdV3Lease           fromGrant / fromTimeToLive / fromKeepAlive：id / ttl / grantedTtl / keys
  ShellEtcdV3Alarm           from(AlarmMember)：memberId / alarm
  ShellEtcdV3Metrics         from(Prometheus文本)：hasLeader / leaderChanges / dbSize / keysTotal / 提案计数 / 进程内存与CPU / WAL fsync与后端提交 P99
  ShellEtcdV3ServerSnapshot  服务端监控采样快照（版本/状态/成员/告警/认证/指标/接口延迟/速率）
  ShellEtcdV3HistoryData     键历史版本（revision / createRevision / version / lease / deleted / data / dataLength）
  ShellEtcdV3HistoryResult   键历史查询结果（histories 按revision倒序 + compacted / compactedRevision）
  ShellEtcdV3User            from(name, AuthUserGetResponse)：name / roles / getRolesText / hasRole
  ShellEtcdV3Role            内置 ROOT="root"；from(name, AuthRoleGetResponse) / root() 本地构造 / isRoot：name / builtin / permissions / getPermissionCount / getBuiltinText
  ShellEtcdV3Permission      from(Permission) / all() / types() / normalizeType：permType / key / rangeEnd；isAllRange / isSingleKey / isPrefix / getKeyText / getRangeText / summary

cn.oyzh.easyshell.trees.etcdv3
  ShellEtcdV3TreeView        键树（RichTreeView），root() 即根节点
  ShellEtcdV3TreeItem        RichTreeItem 基类（统一 getTreeView）
  ShellEtcdV3TreeItemFilter  键树过滤器
  root/ShellEtcdV3RootTreeItem(+Value)      根节点（全量扫描键空间后按 "/" 分组挂载）+ 右键菜单
  folder/ShellEtcdV3FolderTreeItem(+Value)  目录（前缀，含尾 "/"；路径与某键重合时同时承载该键，右键新增键/打开键/复制键名或路径/修改TTL/删除键或前缀）
  key/ShellEtcdV3KeyTreeItem(+Value)        键（叶子），单击/双击打开键详情，右键打开/复制键名/删除/修改TTL/刷新
  auth/ShellEtcdV3AuthTreeItem(+Value)      用户（认证）入口节点，双击/右键打开「用户」页签

cn.oyzh.easyshell.tabs.etcdv3
  ShellEtcdV3Tab(+Controller) / ShellEtcdV3TabPane / shellEtcdV3Tab.fxml   主标签页（左树右页）
  home/ShellEtcdV3HomeTab(+Controller)     主页信息
  node/ShellEtcdV3KeyTab(+Controller)      键详情（右侧页签：数据页 = 编辑器 + 底部可点击TTL展示 + 元数据；HEX 页 = 值原始字节只读十六进制视图，对齐 ZK/Redis）
  query/ShellEtcdV3QueryTab(+Controller)   查询（多行脚本 + 按命令匹配结果页：数据/状态/键列表/端点信息/版本/集群成员/告警/租约）
  server/ShellEtcdV3ServerTab(+Controller) 服务端监控（指标卡 + 实时监控/端点信息/集群成员/告警子页 + 3s 自动刷新）
  auth/ShellEtcdV3AuthTab(+Controller)     用户管理（认证状态开关 + 用户/角色两个子页签，角色页下方权限列表）

cn.oyzh.easyshell.fx.etcdv3
  ShellEtcdV3HistoryDataTableView  键历史版本表（右键：刷新历史 / 还原此版本）
  ShellEtcdV3UserTableView         用户表（右键：新增用户/管理角色/修改密码/删除/复制/刷新；只读禁用）
  ShellEtcdV3RoleTableView         角色表（右键：新增/删除/刷新；内置root禁用删除）
  ShellEtcdV3PermissionTableView   角色权限表（右键：授予权限/撤销权限）
  ShellEtcdV3RoleListView          角色复选列表（ListView + 复选框，用于角色授权/新增用户弹窗，适配大量角色）

cn.oyzh.easyshell.controller.etcdv3.history
  ShellEtcdV3HistoryDataController + fxml/etcdv3/history/shellEtcdV3HistoryData.fxml
  键历史版本窗口（左侧历史版本列表 + 右侧只读值预览 + 底部历史条数/压缩提示）

cn.oyzh.easyshell.controller.connect.etcdv3
  ShellAddEtcdV3ConnectController / ShellUpdateEtcdV3ConnectController + fxml/connect/etcdv3/*.fxml

cn.oyzh.easyshell.controller.etcdv3.auth
  ShellEtcdV3UserAddController + fxml/etcdv3/auth/shellEtcdV3UserAdd.fxml              新增用户（用户名唯一校验、密码确认、角色复选列表勾选）
  ShellEtcdV3UserPasswordController + fxml/etcdv3/auth/shellEtcdV3UserPassword.fxml    修改用户密码（两次确认）
  ShellEtcdV3UserRoleController + fxml/etcdv3/auth/shellEtcdV3UserRole.fxml            管理用户角色（角色复选列表勾选，差量授予/撤销）
  ShellEtcdV3RoleAddController + fxml/etcdv3/auth/shellEtcdV3RoleAdd.fxml              新增角色（角色名唯一校验，可选初始权限：键类型=所有 Key/前缀/精确 Key、权限类型=读取和写入/只读/只写）
  ShellEtcdV3PermissionAddController + fxml/etcdv3/auth/shellEtcdV3PermissionAdd.fxml  授予权限（本地化权限类型/键类型下拉：所有 Key/前缀/精确 Key、键、范围预览）

cn.oyzh.easyshell.controller.etcdv3.node
  ShellEtcdV3AddKeyController + fxml/etcdv3/node/shellEtcdV3AddKey.fxml
  新增键表单（对齐 ZK 节点添加：父目录、键路径、TTL、值编辑器、粘贴/清空/JSON、完整键名预览；提交即写入）
  ShellEtcdV3KeyTTLController + fxml/etcdv3/node/shellEtcdV3KeyTTL.fxml
  修改TTL弹窗（对齐 redis 的 TTL 设置：TTL 输入、追加1分钟/1小时/1天、快速到期1分钟/1小时/1天、恢复/清除TTL、到期预览）

cn.oyzh.easyshell.util.etcdv3
  ShellEtcdV3ViewFactory       etcdv3弹窗工厂（addKey / ttlKey / historyData / addUser / changeUserPassword / manageUserRoles / addRole / grantPermission）

cn.oyzh.fx.plus.gui.svg.glyph.protol.EtcdSVGGlyph（fx-svg/protol/etcdv3.svg，来自 fx-plus）
```

归档（不参与编译）：`../legacy/src/main/java/cn/oyzh/easyshell/etcd/ShellEtcdClient.java`（旧 HTTP/JSON 客户端）、
`ShellEtcdOptions.java`（旧 `etcdApiPrefix` 扩展项）。

## 4. 接入点清单

| 位置 | 改动 |
| --- | --- |
| `internal/ShellPrototype` | 新增 `ETCDV3 = "EtcdV3"` |
| `domain/ShellConnect` | 新增 `isEtcdV3Type()` |
| `util/ShellClientUtil#newClient` | `isEtcdV3Type()` → `new ShellEtcdV3Client(connect)` |
| `tabs/ShellTabPane#connectionOpened` | `isEtcdV3Type()` → `ShellEtcdV3Tab.of(connect)` |
| `util/ShellViewFactory` | `addEtcdV3Connect` / `updateEtcdV3Connect` |
| `fx/ShellOsTypeComboBox` | 类型项、`selectType`、`getGlyph` |
| `controller/connect/ShellAddConnectGuidController` + `fxml/connect/shellAddConnectGuid.fxml` | 新增连接引导卡片 |
| `trees/connect/ShellConnectTreeItem` | `isEtcdV3Type()`、编辑连接分支 |
| `trees/connect/ShellConnectTreeItemValue` | 协议配色 |
| `store/ShellConnectStore` | 无需改动：etcdv3 无关联配置表，`initExtra`/`delete` 保持原逻辑 |
| `util/ShellI18nHelper` | etcdv3 文案方法 |
| `resources/i18n_*.properties`（8 种语言） | `shell.etcdv3.*` 键 |
| `resources/driver/drivers.json` | protocols 段新增 `id=etcdv3` 声明（jetcd 0.8.8 + 34 个显式类库）；`jfxvnc` 的 netty 同步到 4.2.16.Final |
| `../pom.xml` | `etcdv3.version=0.8.8`、`netty.version=4.2.16.Final`、`netty-bom` dependencyManagement、`jetcd-core` compile 依赖、excludes 剪掉 jetcd/grpc/vertx 等与 netty 4.2 新制品 |
| `controller/connect/etcdv3/ShellAddEtcdV3ConnectController` / `ShellUpdateEtcdV3ConnectController` | 「测试连接」前调用 `ShellProtocolDriverGuard.verifyBeforeConnect(ShellPrototype.ETCDV3, ...)`；表单移除 apiPrefix 输入 |
| `fxml/connect/etcdv3/shellAddEtcdV3Connect.fxml` / `shellUpdateEtcdV3Connect.fxml` | 注释 apiPrefix 控件（gRPC 无网关前缀）；其余字段不变 |



## 5. 关键实现约定

- 键以 UTF-8 解码展示；值保留原始字节（`byte[]`），编辑时按 UTF-8 写回。
- 树加载：根节点创建「键空间 / 查询 / 终端 / 服务」分类后，键空间分类调用 `keys("")` 全量扫描（`\0` 全范围、`keysOnly`），后台线程按 "/" 分段构造目录/键节点后一次性挂到 FX 线程。节点展示参考 ZK：目录显示路径时去掉多余的尾部 `/`（节点名称模式下仅显示最后一段），均使用富文本模式并在右侧以灰色 `(N)` 显示目录下键总数；键名与目录路径重合（含以 `/` 结尾的键）时合并为同一节点，由目录节点承载该键（不再出现同名重复节点），单击/双击可打开键详情，右键同时提供键与目录操作；带租约的键使用时钟图标区分于普通键；子节点按显示名称排序。保存键后 `reloadAll()` 仅刷新键空间分类，`selectKey()` 自动展开键路径上的全部父目录并滚动定位（兼容承载键的目录节点），避免新增键隐藏在折叠目录中。
- 新增键的 TTL：TTL > 0 时先 `grantLease` 再 `put` 携带 lease；TTL 为 0 表示不附加租约。
- 修改TTL（对齐 redis 的 TTL 设置交互）：右键键节点（或承载键的目录节点）「修改TTL」、键详情底部可点击的 `TTL : <秒>` 展示（-1 表示无租约/永不过期）均可打开修改TTL弹窗；`TTL <= -1` 表示永久，读取原值后不带租约 `put` 以移除租约；`TTL == 0` 表示立即过期，确认后删除该键（关闭已打开的键页签并刷新键树）；`TTL > 0` 先 `grantLease` 再携带新租约重新写入原值。旧租约不主动 revoke，避免共享租约误删其他键，留自然过期。
- 键详情保存值：沿用当前租约（`put` 携带现有 leaseId），不再从输入框解析 TTL，避免保存内容时丢失 TTL；只读连接禁止修改TTL。TTL 变更后仅刷新键页签的 TTL 展示与元数据（不覆盖未保存的编辑），并同步键树节点的租约图标。
- 键历史版本（对齐 ZK 节点历史交互，底层用 etcdv3 自身版本历史而非本地快照）：`ShellEtcdV3Client.keyHistory(key)` 先取当前 revision 作为快照上限，再用 jetcd watch 以 `startRevision=1`（触发 `CompactedException` 时取 `compactedRevision+1` 重试）回放该键的 PUT/DELETE 事件（`withCreateNotify` 先收到创建响应，再等待历史事件分片，空闲 150ms 结束），只保留 `modRevision <= endRevision` 的事件并按 revision 倒序返回；`isCompacted` 仅当最早可用版本的 `createRevision <= compactedRevision` 时为真，避免压缩后新键也误提示。还原历史版本时沿用当前键租约写回值，并刷新树节点与已打开的键页签数据（`ShellEtcdV3TreeView.refreshKeyData`）；当前键已删除时还原会重建键并 `reloadAllAsync(key)` 定位。
- 新增键：工具栏 `+`、根/键空间节点右键、目录右键均打开展示「新增键」表单（父目录只读展示、键路径输入、TTL、值编辑器含粘贴/清空/JSON、完整键名预览）；键名相对父目录解析（`ShellEtcdV3Util.resolveKey`），已存在则拒绝覆盖，提交即 `put` 写入并在成功后刷新键树、展开父目录并选中新键；只读连接在入口和提交处双重拦截。
- 查询结果页（对齐 ZK「命令 → 信息页」）：`EtcdV3CommandExecutor#executeResult` 保留原文本输出并返回 `EtcdV3CommandResult`（单键/键列表/端点状态/版本/成员/租约/告警及单键租约剩余TTL），`ShellEtcdV3QueryResult` 逐行收集成功命令结果（后续行出错时保留已成功命令的结果）；`ShellEtcdV3QueryTabController` 在消息页之后按结果类型依次追加结果页并选中首个结果页。单键 `get` 的状态页额外查询关联租约剩余TTL；`get` 数据页保存沿用当前租约，只读连接禁用编辑与保存。
- 只读连接：键标签页禁用编辑器、TTL 输入框与保存/删除按钮；所有写操作在客户端层统一抛出 `ShellReadonlyOperationException`。
- 不新增 `ShellConnect` 字段：协议配置走现有连接字段（主机/端口/用户/密码/TLS/只读/超时/代理/跳板机）。
- 线程模型：所有 gRPC 请求都在后台线程执行（初始化、刷新、增删键使用 `StageManager.showMask`，首页标签使用 `BackgroundService`），界面更新统一经 `FXUtil.runWait`/`FXUtil.runLater` 回到 FX 线程；`loadItems`/`reloadAll` 为同步方法，内部对 `disable`/`enable` 与子节点挂载自动切回 FX 线程。
- 连接生命周期：`start()` 先建客户端并用 `statusMember` 探测连通性（顺带取服务端版本），配置了用户再 `userList()` 校验凭据，成功后状态置 `CONNECTED` 并登记到 `ShellClientChecker`；失败时关闭内部资源并置 `FAILED`；`close()` 幂等，关闭后业务方法抛 `etcdv3 client is not connected`，允许再次 `start()`。
- 请求超时：统一经 `await(future, action[, timeout])` 有界等待（默认取 `executeTimeOut`，最小 1s），超时取消 future 并抛 `etcdv3 request timed out: <action>`；`InterruptedException` 保留中断标记。
- 异常消息：优先取异常链里的 `EtcdV3Exception` 文本；连接拒绝/UNAVAILABLE/解析失败包装为 `Unable to connect to etcdv3 endpoint: ...`；认证失败保留 etcdv3 原文（`authentication failed`）。
- 租约 ID：`put(key, value, leaseId)` / `revokeLease` / `timeToLive` / `keepAlive` 以字符串承载无符号 64 位 ID，内部用 `Long.parseUnsignedLong` 解析，非法值在本地抛 `Invalid lease ID: ...`，不发起远程请求；`put` 的空值按空字节写入。
- 用户管理（认证）：用户/角色/权限保存在 etcdv3 服务端，通过 jetcd `Auth` API 直接读写；内置 `root` 角色由 `ShellEtcdV3Role.root()` 本地构造（权限 `[\0, \0)` 全部键读写），`roles()` 置顶加入并跳过服务端同名项，界面禁止删除 root 角色，选中 root 角色时权限授予/撤销按钮及右键菜单项禁用（仅展示全部键读写权限；授予用户时可选 root）；认证开关状态走 HTTP `POST /v3/auth/status`（500ms 限时，失败回退 `userList()`）；开启/关闭认证前确认；无需凭据但认证已开启时用户页签给出配置提示；所有认证写操作经 `checkWritable()` 拦截只读连接，界面按只读禁用按钮；弹窗均经 `ShellEtcdV3ViewFactory` + `StageManager.parseStage` 打开并以 `changed` 属性回传结果，成功后刷新页签数据。
- 版本探测：`version()` 先走 HTTP `GET {endpoint}/version` 取 `etcdserver` + `etcdcluster`（TLS 时信任全部证书、关闭主机名校验，失败返回 null），失败回退 gRPC `statusMember().getVersion()`（此时 `clusterVersion` 为空，不报错）。

## 6. 测试

### 6.1 Docker 测试环境

`../docker/etcd/docker-compose.yml` 基于 `bitnamilegacy/etcd:3.5.17` 启动两个实例：

| 容器 | 地址 | 认证 |
| --- | --- | --- |
| `easyshell-etcdv3` | `127.0.0.1:2379` | 无认证 |
| `easyshell-etcdv3-auth` | `127.0.0.1:2381` | `root` / `123456` |

```bash
cd docker/etcd && docker compose up -d
```

### 6.2 测试清单

| 测试类 | 说明 |
| --- | --- |
| `etcdv3/ShellEtcdV3UtilTest` | 前缀结束值、分页下一键、base64 编解码、大小格式化 |
| `etcdv3/ShellEtcdV3DtoTest` | jetcd gRPC 响应转换：`from(...)` 构造 KV/Header/Status/Member/Lease/Alarm/Version，覆盖无符号 64 位 ID、二进制值、原始键文本、空响应安全；`ShellEtcdV3Version.parse` 的 HTTP `/version` 路径 |
| `etcdv3/ShellEtcdV3ClientRobustnessTest` | jetcd 传输健壮性：不可达端点有界失败、启动失败后调用提示未连接、伪 TCP 对端不回 HTTP/2 握手时按执行超时结束、非法租约 ID 本地拒绝、空值写入、关闭幂等与重启（重启/租约用例需 2379 可达，否则跳过） |
| `etcdv3/ShellEtcdV3ClientIntegrationTest` | 客户端真服务集成：CRUD、前缀边界、跨页分页（1003 键）、并发读写、历史 apiPrefix 忽略、租约、只读、认证（含错误密码）、关闭/重启、不可达端点 |
| `etcdv3/ShellEtcdV3TreeIntegrationTest` | 键树按 `/` 分组、排序、查找与重新加载；目录/键节点展示对齐 ZK（路径/名称、键数量、同名键目录合并、租约键图标）；根节点分类含「用户」入口节点 |
| `etcdv3/ShellEtcdV3AuthDtoTest` | 认证 DTO 单测：角色权限解析（前缀/单键/全部键/自定义范围、权限类型规范化与 summary）、内置 root 角色构造、用户角色解析与展示、二进制键展示转义 |
| `etcdv3/ShellEtcdV3AuthIntegrationTest` | 认证用户管理真服务集成：认证状态与内置 root 角色（2381）、角色/权限/用户/改密/撤销角色/删除全流程（2381，含新密码可用与旧密码失效校验）、无认证端点（2379）认证开关往返（仅建 root 用户仍报告关闭 → 开启 → root 连接关闭 → 删除 root 用户恢复原状，结束后清理） |
| `driver/EtcdV3ExternalDriverDeclarationTest` | etcdv3 外置驱动声明：清单 id/版本/坐标/入口类、libraries 显式完整（jetcd/grpc/vertx/netty 4.2.16/guava/protobuf 等）且无占位符、锚点在构建类路径、`EtcdV3` 连接类型归一命中声明、空驱动目录+严格模式不放行 |
| `driver/VNCExternalDriverDeclarationTest` | jfxvnc 清单断言同步到 netty 4.2.16.Final 与 4.2 拆分后的 codec-base/codec-compression |
| `qa/nosql/EtcdV3ProtocolMatrixTest` | QA 协议矩阵：conn-metadata、kv-crud、prefix-scan、prefix-boundary、delete-prefix、pagination、lease-lifecycle、lease-expire、readonly-guard、auth-flow（端点不可达显式 SKIP） |
| `qa/nosql/full/NoSqlClassicCaseMatrixTest` | 非 SQL 经典案例矩阵的 etcdv3 分组：空值 vs 缺失、二进制安全、revision/version 语义（需 `-Deasyshell.conn=<导出连接文件>`，端点不可达显式 SKIP） |
| `etcdv3/EtcdV3CommandIntegrationTest` | 命令执行器真服务集成：分词、put/get（含引号/前缀/keys-only/limit）、del/前缀删除、TTL 租约、status/version/member/alarm/help、查询脚本输出与逐行错误定位、命令结构化结果（单键/键列表/状态/版本/成员/告警/租约及查询脚本逐行结果） |
| `etcdv3/EtcdV3TerminalIntegrationTest` | 终端真服务集成：初始化、`put/get/ls/help` 执行、未知命令错误、帮助处理器注册 |
| `etcdv3/ShellEtcdV3MetricsTest` | Prometheus 指标解析（leader/DB/键数/提案/进程内存CPU/直方图 P99、无 +Inf 回退、非法输入）、监控快照派生字段（leader 匹配、apply lag、键数回退） |
| `etcdv3/EtcdV3ServerMonitorIntegrationTest` | 服务端监控真服务集成：真实 `/metrics` 采集与快照、关闭后不读指标、加载服务端 FXML 消费真实快照渲染指标卡/图表/详情/成员/告警 |
| `etcdv3/EtcdV3HistoryIntegrationTest` | 键历史真服务集成：MVCC 回放读出 PUT/DELETE 全量版本（倒序、版本号/创建版本正确）、删除后重建历史、二进制值原样读取、不存在键空结果、压缩后仅返回压缩点之后版本并标记截断 |
| `ui/etcdv3/ShellEtcdV3FxmlTest` | 连接表单与主/首页/键（数据/HEX页签）/修改TTL表单/历史版本窗口/服务端（含实时监控/端点信息/集群成员/告警子页）/查询（含数据/状态/键列表/信息/集群成员/告警/租约结果页）/终端/用户管理标签页及5个认证弹窗 FXML 加载及字段注入 |

```bash
mvn -o test -Dtest='ShellEtcdV3*Test,EtcdV3ProtocolMatrixTest,EtcdV3ExternalDriverDeclarationTest,VNCExternalDriverDeclarationTest,ProtocolLibraryClasspathTest,DriverManifestLeanTest'
```

- 协议矩阵端点可用 `-Detcd.host`（默认 `127.0.0.1:2379`）与 `-Detcd.auth.host`（默认 `127.0.0.1:2381`）覆盖。
- 驱动门控实测：`mvn -o package -DskipTests` 产出的 `BOOT-INF/lib` 不含 jetcd/grpc/vertx/netty（netty 4.2 新制品全部命中 excludes），
  开发态（构建类路径自带类库）连接与全部集成测试可用，发行包需先安装 `id=etcdv3` 驱动。