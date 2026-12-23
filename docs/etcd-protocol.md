# etcd 协议接入

> 创建日期：2026-12-24
> 分支：`Etcd`
> 范围：在 EasyShell 中新增 etcd（v3）协议的一等支持：连接管理、键前缀浏览与增删改、键详情（含 TTL 租约）、集群/服务端概览。
> 状态：已落地（连接表单、jetcd 外置驱动客户端、键树、键详情、主页、服务端页、8 语言包、单测与本地 etcd 联调）。
>
> 演进说明：首版基于 JDK `HttpClient` 直连 grpc-gateway（HTTP/JSON，零外置驱动），已按外置协议驱动规范改为官方 Java 客户端
> `jetcd`（gRPC，`io.etcd:jetcd-core`，Maven 中央仓库最新稳定版 `0.8.8`）。旧 HTTP/JSON 客户端与 `ShellEtcdOptions`
> 已整文件归档到 `src/main/java-disabled/cn/oyzh/easyshell/etcd/`（及 `src/test/java-disabled/.../ShellEtcdClientRobustnessTest.java`），
> 仅作备查，不再参与编译。

## 1. 协议调研

### 1.1 客户端通道选型

etcd v3 以 gRPC 为原生协议，同时在内置的 grpc-gateway 中暴露 HTTP/JSON 接口（`/v3/*`）：

| 通道 | 依赖 | 结论 |
| --- | --- | --- |
| gRPC（官方 Java 客户端 `jetcd`） | jetcd-core 及其传递的 grpc-java、vertx、protobuf、netty、guava 等 | **采用**：与 ZK/Redis/Mongo 一致走外置协议驱动，由 `drivers.json` 声明、`ShellProtocolDriverGuard` 门控，安装后按需追加到应用类加载器 |
| HTTP/JSON（grpc-gateway） | JDK `HttpClient` + 项目已内置的 fastjson2 | 首版方案；缺少 gRPC 原生能力且与项目外置协议体系统一，已归档 |

etcd 在 `src/main/resources/driver/drivers.json` 的 `protocols` 段声明为外置协议驱动：

- `id/protocols`：`etcd`；`version`：`0.8.8`；`maven`：`io.etcd:jetcd-core:{version}`；`dependencyMode`：`pom`；
- `driverClass`：`io.etcd.jetcd.Client`（锚点类，发行包里只有装好驱动才能加载到）；
- `libraries`：显式列全 34 个运行期制品（jetcd 4、grpc 8、vertx 2、netty 15、protobuf/guava/failsafe/perfmark/proto-google-common-protos），
  共享的 slf4j-api 由应用内置，不随 etcd 驱动安装；
- `pom.xml` 中以 `compile` 声明 `io.etcd:jetcd-core:${etcd.version}`（开发态构建类路径可用），
  同时把 jetcd/grpc/vertx/perfmark/proto-google-common-protos/failsafe 以及 4.2 拆分出的 netty 制品写进
  `spring-boot-maven-plugin` 的 `<excludes>`，发行包不携带；
- 连接前门控：`ShellEventUtil.connectionOpened → ShellProtocolDriverGuard.verifyBeforeConnect(connect.getType(), ...)`
  以及 etcd 新增/编辑表单的「测试连接」都走同一门控；`Etcd` 经 `protocolOf` 归一到 `etcd` 与清单 id 一致；
  严格模式（`-Deasyshell.driver.strict=true`）下未安装驱动直接拦截并打开安装页。

**netty 版本统一**：jetcd 0.8.8 的 grpc-netty 1.84.0 依赖 netty 4.2.x（`netty-codec-base`/`netty-codec-http2` 4.2.16），
而项目原先由 jfxvnc/fx-vnc 带到 netty 4.1.142。直接混用运行 jetcd 会报
`ClassNotFoundException: io.netty.util.LeakPresenceDetector`。因此 pom 新增 `<netty.version>4.2.16.Final</netty.version>`
并通过 `<dependencyManagement>` import `io.netty:netty-bom`，全工程（jfxvnc + jetcd）统一 netty 4.2.16.Final；
`drivers.json` 中 `jfxvnc` 与 `etcd` 的 netty 类库同步为 4.2.16.Final（jfxvnc 的 `netty-codec` 替换为 `netty-codec-base` + `netty-codec-compression`）。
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
| 凭据校验 / 认证状态 | `AuthClient.userList`（jetcd 自动认证；0.8.8 未生成 `AuthStatus` RPC，用用户列表成功/失败推断认证开关） |
| 版本 | 优先 HTTP `GET /version`（`etcdserver` + `etcdcluster`），失败回退 gRPC `statusMember().getVersion()`（此时 clusterVersion 为空） |

范围/分页语义与首版保持一致，仍由 `ShellEtcdUtil` 计算：

- 前缀结束值：`range_end = prefix 末尾字节 + 1`（遇 0xFF 截断；全 0xFF 时取 `\0`）；全量扫描是 `key = \0`、`range_end = \0`。
- 列表只取键：`withKeysOnly(true)` 不返回值；计数用 `withCountOnly(true)`；分页 `withLimit(1000)` + 下一页起始键 = 上一页最后一个键 + `\0`。
- 64 位无符号字段（clusterId / memberId / leader / leaseId / 告警 memberId）在 jetcd 中是 Java `long`，统一用
  `Long.toUnsignedString(...)` 转成字符串，避免负数展示。

jetcd 0.8.8 能力边界（相对首版 HTTP 网关的差异）：

- 无 `LeaseLeases` RPC：客户端不提供「租约列表」方法（界面未使用；需要时可按已知租约 ID 调 `timeToLive`）；
- 无 `AuthStatus` RPC：认证是否开启由 `userList()` 推断（认证关闭时任何客户端都能列出用户，通常为空列表；
  认证开启后该接口需管理员权限，返回非空用户列表或被拒绝都说明认证已开启）；
- 无 grpc-gateway 前缀概念：`etcdApiPrefix` 扩展项（`ShellEtcdOptions`）已废弃；历史连接 `extras` 中残留的
  `etcdApiPrefix` 会被忽略，不影响连接；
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
  超时取消 future 并抛 `etcd request timed out: <action>`；不可达/UNAVAILABLE 统一包装为
  `Unable to connect to etcd endpoint: <endpoint> (<原因>)`。
- 只读模式：`ShellConnect.readonly` 在客户端层拦截写操作（put / delete / deletePrefix / 租约授予、续期与撤销），
  统一抛 `ShellReadonlyOperationException`。

## 2. 功能范围

| 模块 | 能力 |
| --- | --- |
| 连接 | 新增 / 编辑 / 测试连接；主机 + 端口（默认 2379）、用户名密码（etcd 认证）、TLS、只读、超时、代理、跳板机；默认协议图标与连接树菜单 |
| 键树 | 左侧按 `/` 分层的前缀树，根节点全量扫描（`keysOnly` + 分页）后一次挂载；过滤（CTRL/COMMAND+F）；刷新、新增键、删除、复制键名 |
| 键详情 | 值查看 / 编辑（`ShellDataEditor`）、保存、删除、刷新；元数据：创建版本、修改版本、版本号、租约 ID；写入时可指定 TTL（自动授予租约） |
| 主页 | 服务端版本、集群版本、集群 ID、成员 ID、当前 revision、leader |
| 服务端页 | 端点状态（版本、集群版本、集群/成员 ID、revision、raft 任期/索引/已应用索引、leader、学习者、DB 大小/已用大小、认证状态、告警数）+ 集群成员表（ID、名称、Peer URL、Client URL、是否 leader、是否学习者） |
| 租约 | 客户端具备 grant / revoke / timeToLive / keepAlive（单次续期）；界面在新增/编辑键时支持 TTL；不提供租约列表 |

暂不包含（后续迭代）：watch 实时刷新、认证用户/角色管理、压缩与告警处理、defragment/snapshot、终端命令、导入导出/传输、LLM 工具、租约列表。

## 3. 分层设计

```
cn.oyzh.easyshell.etcd
  ShellEtcdClient           jetcd gRPC 客户端（ShellBaseClient）：连接/跳板/代理隧道、凭据校验、KV、租约、成员、状态、告警
  ShellEtcdUtil             字节/文本工具（前缀结束值、分页下一键、编解码、formatSize）

cn.oyzh.easyshell.dto.etcd
  ShellEtcdKV              from(jetcd KeyValue)：key(Bytes) / value(Bytes) / createRevision / modRevision / version / lease
  ShellEtcdHeader          from(Response.Header)：clusterId / memberId / revision / raftTerm
  ShellEtcdVersion         from(StatusResponse) + parse(JSONObject)：serverVersion / clusterVersion
  ShellEtcdStatus          from(StatusResponse)：header + version / dbSize / dbSizeInUse / leader / raftIndex / raftTerm / raftAppliedIndex / isLearner
  ShellEtcdMember          from(jetcd Member)：id / name / peerURLs / clientURLs / isLearner
  ShellEtcdMemberItem      成员表格行（id / name / peerUrls / clientUrls / leader / learner）
  ShellEtcdLease           fromGrant / fromTimeToLive / fromKeepAlive：id / ttl / grantedTtl / keys
  ShellEtcdAlarm           from(AlarmMember)：memberId / alarm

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

归档（不参与编译）：`src/main/java-disabled/cn/oyzh/easyshell/etcd/ShellEtcdClient.java`（旧 HTTP/JSON 客户端）、
`ShellEtcdOptions.java`（旧 `etcdApiPrefix` 扩展项）。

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
| `resources/driver/drivers.json` | protocols 段新增 `id=etcd` 声明（jetcd 0.8.8 + 34 个显式类库）；`jfxvnc` 的 netty 同步到 4.2.16.Final |
| `pom.xml` | `etcd.version=0.8.8`、`netty.version=4.2.16.Final`、`netty-bom` dependencyManagement、`jetcd-core` compile 依赖、excludes 剪掉 jetcd/grpc/vertx 等与 netty 4.2 新制品 |
| `controller/connect/etcd/ShellAddEtcdConnectController` / `ShellUpdateEtcdConnectController` | 「测试连接」前调用 `ShellProtocolDriverGuard.verifyBeforeConnect(ShellPrototype.ETCD, ...)`；表单移除 apiPrefix 输入 |
| `fxml/connect/etcd/shellAddEtcdConnect.fxml` / `shellUpdateEtcdConnect.fxml` | 注释 apiPrefix 控件（gRPC 无网关前缀）；其余字段不变 |

## 5. 关键实现约定

- 键以 UTF-8 解码展示；值保留原始字节（`byte[]`），编辑时按 UTF-8 写回。
- 树加载：根节点一次性调用 `keys("")` 全量扫描键空间（`\0` 全范围、`keysOnly`），后台线程按 "/" 分段构造目录/键节点后一次性挂到 FX 线程；目录与键都参与排序，目录可与键同名。
- 新增/编辑键的 TTL：TTL > 0 时先 `grantLease` 再 `put` 携带 lease；TTL 为 0 表示不附加租约（保存后原租约不再绑定）。旧租约不主动 revoke，避免共享租约误删其他键，留自然过期。
- 只读连接：键标签页禁用编辑器、TTL 输入框与保存/删除按钮；所有写操作在客户端层统一抛出 `ShellReadonlyOperationException`。
- 不新增 `ShellConnect` 字段：协议配置走现有连接字段（主机/端口/用户/密码/TLS/只读/超时/代理/跳板机）；旧 extras 中的 `etcdApiPrefix` 自动忽略。
- 线程模型：所有 gRPC 请求都在后台线程执行（初始化、刷新、增删键使用 `StageManager.showMask`，首页标签使用 `BackgroundService`），界面更新统一经 `FXUtil.runWait`/`FXUtil.runLater` 回到 FX 线程；`loadItems`/`reloadAll` 为同步方法，内部对 `disable`/`enable` 与子节点挂载自动切回 FX 线程。
- 连接生命周期：`start()` 先建客户端并用 `statusMember` 探测连通性（顺带取服务端版本），配置了用户再 `userList()` 校验凭据，成功后状态置 `CONNECTED` 并登记到 `ShellClientChecker`；失败时关闭内部资源并置 `FAILED`；`close()` 幂等，关闭后业务方法抛 `etcd client is not connected`，允许再次 `start()`。
- 请求超时：统一经 `await(future, action[, timeout])` 有界等待（默认取 `executeTimeOut`，最小 1s），超时取消 future 并抛 `etcd request timed out: <action>`；`InterruptedException` 保留中断标记。
- 异常消息：优先取异常链里的 `EtcdException` 文本；连接拒绝/UNAVAILABLE/解析失败包装为 `Unable to connect to etcd endpoint: ...`；认证失败保留 etcd 原文（`authentication failed`）。
- 租约 ID：`put(key, value, leaseId)` / `revokeLease` / `timeToLive` / `keepAlive` 以字符串承载无符号 64 位 ID，内部用 `Long.parseUnsignedLong` 解析，非法值在本地抛 `Invalid lease ID: ...`，不发起远程请求；`put` 的空值按空字节写入。
- 版本探测：`version()` 先走 HTTP `GET {endpoint}/version` 取 `etcdserver` + `etcdcluster`（TLS 时信任全部证书、关闭主机名校验，失败返回 null），失败回退 gRPC `statusMember().getVersion()`（此时 `clusterVersion` 为空，不报错）。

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
| `etcd/ShellEtcdDtoTest` | jetcd gRPC 响应转换：`from(...)` 构造 KV/Header/Status/Member/Lease/Alarm/Version，覆盖无符号 64 位 ID、二进制值、原始键文本、空响应安全；`ShellEtcdVersion.parse` 的 HTTP `/version` 路径 |
| `etcd/ShellEtcdClientRobustnessTest` | jetcd 传输健壮性：不可达端点有界失败、启动失败后调用提示未连接、伪 TCP 对端不回 HTTP/2 握手时按执行超时结束、非法租约 ID 本地拒绝、空值写入、关闭幂等与重启（重启/租约用例需 2379 可达，否则跳过） |
| `etcd/ShellEtcdClientIntegrationTest` | 客户端真服务集成：CRUD、前缀边界、跨页分页（1003 键）、并发读写、历史 apiPrefix 忽略、租约、只读、认证（含错误密码）、关闭/重启、不可达端点 |
| `etcd/ShellEtcdTreeIntegrationTest` | 键树按 `/` 分组、排序、查找与重新加载 |
| `driver/EtcdExternalDriverDeclarationTest` | etcd 外置驱动声明：清单 id/版本/坐标/入口类、libraries 显式完整（jetcd/grpc/vertx/netty 4.2.16/guava/protobuf 等）且无占位符、锚点在构建类路径、`Etcd` 连接类型归一命中声明、空驱动目录+严格模式不放行 |
| `driver/VNCExternalDriverDeclarationTest` | jfxvnc 清单断言同步到 netty 4.2.16.Final 与 4.2 拆分后的 codec-base/codec-compression |
| `qa/nosql/EtcdProtocolMatrixTest` | QA 协议矩阵：conn-metadata、kv-crud、prefix-scan、prefix-boundary、delete-prefix、pagination、lease-lifecycle、lease-expire、readonly-guard、auth-flow（端点不可达显式 SKIP） |
| `qa/nosql/full/NoSqlClassicCaseMatrixTest` | 非 SQL 经典案例矩阵的 etcd 分组：空值 vs 缺失、二进制安全、revision/version 语义（需 `-Deasyshell.conn=<导出连接文件>`，端点不可达显式 SKIP） |
| `ui/etcd/ShellEtcdFxmlTest` | 连接表单与主/首页/键/服务端标签页 FXML 加载及字段注入 |

```bash
mvn -o test -Dtest='ShellEtcd*Test,EtcdProtocolMatrixTest,EtcdExternalDriverDeclarationTest,VNCExternalDriverDeclarationTest,ProtocolLibraryClasspathTest,DriverManifestLeanTest'
```

- 协议矩阵端点可用 `-Detcd.host`（默认 `127.0.0.1:2379`）与 `-Detcd.auth.host`（默认 `127.0.0.1:2381`）覆盖。
- 驱动门控实测：`mvn -o package -DskipTests` 产出的 `BOOT-INF/lib` 不含 jetcd/grpc/vertx/netty（netty 4.2 新制品全部命中 excludes），
  开发态（构建类路径自带类库）连接与全部集成测试可用，发行包需先安装 `id=etcd` 驱动。