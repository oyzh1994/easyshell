# etcd 协议接入（统一 v3 / v2）

> 创建日期：2026-12-24；统一协议重构：2026-12-28
> 分支：`Etcd-V2`
> 范围：EasyShell 中以统一 `Etcd` 协议接入 etcd v3 与 etcd v2：连接管理、键前缀浏览与增删改、键详情（含 TTL 租约）、集群/服务端概览、查询与终端。
> 状态：已落地（v3 保持既有实现与回归基线；v2 新增 `base-etcd` HTTP 客户端并复用公共页面、控制器与 DTO）。

## 1. 统一协议与子版本

连接类型统一为 `ShellPrototype.ETCD = "Etcd"`，不再区分 `EtcdV3` 连接类型；新增/编辑连接页提供「协议版本」下拉（`etcd v3` / `etcd v2`），默认 `etcd v3`，通过 `ShellConnect` 的 extras 属性 `etcdProtocolVersion`（值 `"3"` / `"2"`）持久化。旧数据兼容不考虑（协议尚未发布）。

| 子版本 | 客户端 | 驱动门控 | 说明 |
| --- | --- | --- | --- |
| etcd v3 | `cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client`（jetcd gRPC） | 使用 `etcdv3` 外置驱动，`ShellProtocolDriverRegistry.protocolOf("etcd")` 归一到 `etcdv3` | 保留外置驱动声明、网关版本探测与 `/metrics`、MVCC 历史、用户/角色/权限 |
| etcd v2 | `cn.oyzh.easyshell.etcdv2.ShellEtcdV2Client`（`base-etcd` 的 JDK `HttpClient`） | 跳过外置驱动门控（JDK 内置实现，无需安装驱动） | etcd v2 HTTP API（`/v2/*`），树形键空间，复用统一页面与公共 DTO |

公共抽象放在 `cn.oyzh.easyshell.etcd`，v3/v2 专属适配分别放在 `etcdv3` / `etcdv2`，公共页面/树/查询/终端/认证/服务端监控使用 `ShellEtcdClient` 接口，不再直接依赖 jetcd。

## 2. 分层设计

```
cn.oyzh.easyshell.etcd
  ShellEtcdClient             统一客户端接口（连接、KV、租约、成员、状态、告警、认证/用户/角色/权限、keys/entries/count）
  ShellEtcdProtocolVersion    子版本枚举（V3="3"/etcdv3、V2="2"/etcdv2）+ extras 读写
  ShellEtcdUtil               字节/文本工具（前缀结束值、分页下一键、编解码、resolveKey、formatSize、display）

cn.oyzh.easyshell.etcdv3
  ShellEtcdV3Client           jetcd gRPC 客户端（连接/跳板/代理隧道、凭据校验、KV、租约、成员、状态、告警、HTTP /version 与 /metrics、MVCC 历史）
  ShellEtcdV3Mapper           jetcd 响应到公共 DTO 的转换

cn.oyzh.easyshell.etcdv2
  ShellEtcdV2Client           基于 cn.oyzh.etcd.v2.EtcdV2Client 的统一客户端适配（v2 元数据映射、树形键扫描、合成租约、认证/权限模式转换）

cn.oyzh.easyshell.dto.etcd
  ShellEtcdKV / Header / Version / Status / Member / MemberItem / Lease / Alarm / Metrics / ServerSnapshot / HistoryData / HistoryResult / User / Role / Permission

cn.oyzh.easyshell.{trees,fx,controller,tabs,query,terminal}.etcd 等
  统一页面、树、查询、终端、认证与服务端监控（由 ShellClientUtil 按子版本创建客户端）
```

`base` 仓库新增模块 `base-etcd`（包 `cn.oyzh.etcd.v2`），核心 `EtcdV2Client` 使用 JDK `HttpClient`：

- Basic Auth、路径分段 URL 编码、响应头捕获 `X-Etcd-Index` / `X-Raft-Index` / `X-Raft-Term`、错误 JSON 解析为 `EtcdV2Exception(errorCode/cause/index/statusCode)`；
- 覆盖 `/version`、`/v2/stats/self`、`/v2/metrics`、`/v2/members`、`/v2/keys/*`（get/put/set/delete/refreshTTL）、`/v2/auth/*`（enable/disable/users/roles/permissions）。

## 3. v2 语义差异与约定

- 键空间：etcd v2 为树形模型，不能同时存在 `/a` 与 `/a/b`（服务端返回 errorCode 102）；`keys(prefix)` / `deletePrefix(prefix)` 通过全树递归扫描并按字符串前缀过滤，复杂度 O(N)。
- 键名归一化：v2 服务端返回的键天然带前导 `/`，适配层对外统一去掉前导 `/` 以对齐 v3 键显示（避免树中多出 `/` 根目录）；输入键带不带 `/` 均可，前缀过滤与本地租约映射同步使用归一化键。
- 租约：v2 无原生 lease；客户端本地生成数值 `leaseId` 并以 TTL 写入节点。`grantLease(ttl)` 记录待绑定 TTL，`put` 将租约绑定到键；`timeToLive` 读取节点当前 `ttl`/`grantedTtl`（或待绑定 TTL）；`keepAlive` 通过 `refreshTTL` 续期；`revokeLease` 删除绑定键并清理映射。`timeToLive` 对未知/过期数字租约返回 `ttl=-1`（对齐 v3）。
- 历史版本：v2 客户端 `supportsHistory()` 返回 `false`，`keyHistory` 返回空结果，树节点与查询入口隐藏/禁用历史入口。
- 告警：v2 返回空列表；`status()` 由 `/v2/stats/self` + `/version` 拼装，集群ID（`X-Etcd-Cluster-Id`）与当前索引（`X-Etcd-Index`）通过一次轻量根键请求的响应头补齐（`dbSize` 暂固定 0）。
- 认证：`userNames`/`roleNames`/`user`/`role`/`users`/`roles` 映射 v2 用户与角色；内置 `root`/`guest` 角色在本地补充；`root` 用户错误密码在启动时通过 `userNames()` 校验并报 `authentication failed`；受限普通用户在 v2 中错误密码与无权限均返回 401 `Insufficient credentials`，连接阶段无法区分时放行，由后续业务请求鉴权。
- 权限模式：界面 `/*` 或 `*` 映射 v2 全部键 `{0}/{0}`；以 `*` 结尾映射前缀；否则单键。同模式同时出现在 read/write 时合并为 READWRITE；撤销时按实际模式匹配发送。
- 只读连接：仍在客户端层拦截写操作，统一抛 `ShellReadonlyOperationException`。

## 4. 接入点清单

| 位置 | 改动 |
| --- | --- |
| `internal/ShellPrototype` | `ETCD = "Etcd"` 统一协议类型 |
| `domain/ShellConnect` | `isEtcdType()` 判断统一协议 |
| `etcd/ShellEtcdProtocolVersion` | extras 的 `etcdProtocolVersion` 区分 v3/v2，默认 v3 |
| `util/ShellClientUtil#newClient` | `isEtcdType()` 按 `get(connect).isV2()` 创建 `ShellEtcdV2Client` / `ShellEtcdV3Client` |
| `event/ShellEventUtil#connectionOpened` | v2 跳过外置驱动门控；v3 使用 `etcdv3` 协议门控 |
| `driver/ShellProtocolDriverRegistry#protocolOf` | `"etcd"` 归一为 `"etcdv3"`，兼容既有 `drivers.json` 驱动 id |
| `controller/connect/etcd/ShellAddEtcdConnectController` / `ShellUpdateEtcdConnectController` + FXML | 基础页新增协议版本下拉，测试连接与保存写入 extras；仅 v3 校验驱动 |
| `tabs/ShellTabPane#connectionOpened` | `isEtcdType()` → `ShellEtcdTab.of(connect)` |
| `resources/i18n_*.properties`（8 种语言） | 统一 `shell.etcd.*` 文案，新增 `shell.etcd.protocolVersion` |
| `resources/driver/drivers.json` | 保留 `etcdv3` 外置驱动声明，未新增 v2 驱动（JDK 内置） |
| `../pom.xml` | `base-etcd` 依赖；保留 `etcdv3` jetcd 外置驱动声明与 netty 4.2.16 统一 |

## 5. 关键实现约定

- 公共 DTO 移除 jetcd 类型依赖，提供纯数据 `of(...)` 工厂；jetcd 响应转换集中在 `ShellEtcdV3Mapper`。
- 树加载：根节点创建「键空间 / 查询 / 用户 / 终端 / 服务」分类；键空间调用 `keys("")` 全量扫描后在后台按 `/` 分段构造目录/键节点并一次性挂到 FX 线程；目录与同名键合并为承载键的目录节点；带租约的键使用时钟图标。
- 键详情保存沿用当前租约；TTL 修改对齐 Redis 交互：`<= -1` 永久（写入不带租约），`0` 立即删除，`> 0` 授予新租约；只读连接禁用写操作。
- 查询/终端/认证/服务端监控通过 `ShellEtcdClient` 统一调用：v3 支持 MVCC 历史，v2 历史入口由 `supportsHistory()` 保护；查询结果页按命令匹配数据/状态/键列表/端点信息/版本/集群成员/告警/租约页。
- 线程模型：所有远程请求在后台线程执行，界面更新统一经 `FXUtil.runWait`/`FXUtil.runLater` 回到 FX 线程；`start()` 探测成功后置 `CONNECTED` 并登记 `ShellClientChecker`，`close()` 幂等。
- 请求超时：v3 经 `await(future, action[, timeout])` 有界等待；v2 由 `EtcdV2Client` 的 `connectTimeout`/`requestTimeout` 控制；不可达统一包装为 `Unable to connect to etcd v2/v3 endpoint: ...`。

## 6. 测试

### 6.1 Docker 测试环境

v3 沿用 `../docker/etcd/docker-compose.yml`（`easyshell-etcd` `127.0.0.1:2379`、`easyshell-etcd-auth` `127.0.0.1:2381` root/123456）。

v2 使用同一 etcd 3.5.17 镜像并开启 `--enable-v2=true` 启动两个实例：

| 容器 | 地址 | 认证 |
| --- | --- | --- |
| `easyshell-etcd-v2` | `127.0.0.1:23790` | 无认证 |
| `easyshell-etcd-v2-auth` | `127.0.0.1:23792` | `root` / `123456`（compose 启动后自动初始化 v2 `root` 用户并开启 v2 认证） |

集成测试可用 `-Detcd.v2.host` / `-Detcd.v2.auth.host`（以及 v3 的 `-Detcd.host` / `-Detcd.auth.host`）覆盖端点，端点不可达时显式跳过。

### 6.2 测试清单

| 测试类 | 说明 |
| --- | --- |
| `base-etcd`: `cn.oyzh.etcd.v2.EtcdV2ClientTest` | 基于 JDK `HttpServer` 的 v2 客户端单测：请求编码、响应解析、TTL 清空、认证/角色/权限请求体、错误码映射 |
| `etcd/ShellEtcdUtilTest` | 前缀结束值、分页下一键、base64 编解码、大小格式化 |
| `etcd/ShellEtcdMetricsTest` | Prometheus 指标解析与监控快照派生字段 |
| `etcdv3/ShellEtcdV3DtoTest`、`ShellEtcdV3AuthDtoTest` | 公共 DTO 构造与认证 DTO 单测 |
| `etcdv3/ShellEtcdV3ClientRobustnessTest` | jetcd 传输健壮性：不可达端点有界失败、伪 TCP 不握手超时、非法租约 ID、关闭幂等与重启 |
| `etcdv3/ShellEtcdV3ClientIntegrationTest` | v3 客户端真服务集成：CRUD、前缀边界、分页、并发、租约、只读、认证、关闭/重启 |
| `etcdv3/ShellEtcdV3TreeIntegrationTest`、`ShellEtcdV3AuthIntegrationTest`、`EtcdV3CommandIntegrationTest`、`EtcdV3HistoryIntegrationTest`、`EtcdV3ServerMonitorIntegrationTest`、`EtcdV3TerminalIntegrationTest` | v3 树、认证、命令、历史、服务端监控、终端真服务集成 |
| `etcdv2/ShellEtcdV2ClientIntegrationTest` | v2 真服务集成：连接元数据、KV CRUD/前缀/删除、合成租约生命周期与 TTL 过期、只读、认证与角色权限/用户 CRUD、连接失败与子版本 extras 默认值、命令与查询脚本 |
| `qa/nosql/EtcdV3ProtocolMatrixTest` | v3 协议矩阵 12 项（含认证、分页、租约、只读、前缀边界） |
| `driver/EtcdV3ExternalDriverDeclarationTest`、`driver/VNCExternalDriverDeclarationTest` | 外置驱动声明断言（etcd 连接类型归一命中 `etcdv3`） |
| `ui/etcd/ShellEtcdFxmlTest` | 连接表单与主/首页/键/修改TTL/历史/服务端/查询/终端/用户管理及认证弹窗 FXML 加载与字段注入 |

```bash
mvn -o test -Dtest='ShellEtcd*Test,EtcdV3*Test,EtcdV3ProtocolMatrixTest,EtcdV3ExternalDriverDeclarationTest,VNCExternalDriverDeclarationTest'
```

### 6.3 本轮验证记录（2026-12-28）

- `base`：`mvn -o -q -pl base-etcd -am -DskipTests install`；`mvn -o -q -pl base-etcd '-Dtest=EtcdV2ClientTest' test` 通过。
- `easyshell`：`mvn -o -q -DskipTests test-compile` 通过；`ShellEtcdFxmlTest,ShellEtcdV3DtoTest,ShellEtcdV3AuthDtoTest,ShellEtcdMetricsTest,ShellEtcdUtilTest,EtcdV3ExternalDriverDeclarationTest,ShellEtcdV3ClientRobustnessTest,ShellAddConnectGuidFxmlTest,I18nResourceIntegrityTest` 通过。
- `easyshell`：`ShellEtcdV2ClientIntegrationTest` 7/7 通过（无跳过）。
- `easyshell`：`EtcdV3ProtocolMatrixTest` 12/12 通过（0 失败、0 跳过）。
- 说明：本轮在重命名后已重跑 `EtcdV3CommandIntegrationTest`、`EtcdV3ServerMonitorIntegrationTest` 修复遗留断言/FXML 路径并通过；其余 v3 集成用例在本轮重构清理前已通过。