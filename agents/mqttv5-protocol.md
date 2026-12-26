# MQTT v5 协议接入文档

> 协议名称与包名统一为 `mqttv5`；对外展示名 MQTT v5；协议类型值 `Mqttv5`（`ShellPrototype.MQTTV5`）。

## 1. 目标与范围

在 EasyShell 中以原生 MQTT 5.0 协议接入消息代理（Broker），不经过 WebSocket/HTTP 网关：

- 连接管理：新增/修改/测试连接，支持用户名密码、TLS、跳板机、代理、只读模式；
- MQTT v5 连接参数：Client ID（留空自动生成）、Clean Start、Session Expiry Interval、Keep Alive、自动重连、遗嘱消息（Will：主题/报文/QoS/Retain/Will Delay）；
- 订阅管理：新增/编辑/取消订阅/重新订阅，支持主题过滤器、QoS 0/1/2、No Local、Retain As Published、Retain Handling 0/1/2、Subscription Identifier、共享订阅 `$share/{group}/{filter}`；列表展示主题过滤器、QoS、状态、No Local、Retain As Published、Retain Handling、订阅标识符与“操作”列（查看：跳转消息页并回填该主题过滤器过滤消息；发布：合法发布主题时固定主题，含通配符时预填可编辑）；
- 发布：主题（不含通配符）、QoS、Retain、Payload Format Indicator、Content Type、Response Topic、Correlation Data、Message Expiry Interval、User Properties、负载格式（Plain/JSON/Hex/Base64）与字节数统计；
- 消息流：实时展示报文（时间、方向、类型、主题、QoS、Retain、负载预览、大小）；客户端埋点采集 PUBLISH 与 CONNECT/CONNACK、SUBSCRIBE/SUBACK、UNSUBSCRIBE/UNSUBACK、PUBACK、PUBREC/PUBREL/PUBCOMP、DISCONNECT、AUTH 等控制报文（控制报文只进入全局消息流，不参与主题/订阅统计；心跳 PINGREQ/PINGRESP 由 Paho 内部维持，暂不采集）；支持关键字/主题过滤器（含通配符与共享订阅）及类型/QoS/方向/保留过滤（类型下拉固定为 MQTT v5 的15种控制报文类型 CONNECT~AUTH）、发布消息（自由输入主题）、刷新、清空；选中消息后在下方负载区展示时间、v5 属性与格式化负载；
- 主题列表：与订阅管理一致的平铺列表，展示主题、订阅状态开关（逐行切换订阅/取消订阅）、保留状态、消息计数、最后消息时间与负载预览；行内“操作”列提供查看（跳转消息页并按该主题过滤）与发布（固定当前主题不可修改），工具栏提供搜索过滤与刷新；
- 会话/连接详情：展示 CONNACK 协商结果（Session Present、Assigned Client Identifier、Server Keep Alive、Receive Maximum、Maximum QoS、Retain Available、Maximum Packet Size、Topic Alias Maximum、Wildcard/Subscription Identifier/Shared Subscription Available、Response Information、Server Reference 等）；
- Broker 概览：订阅 `$SYS/#` 解析通用统计（客户端数、订阅数、保留消息数、收发消息数、字节数、Uptime、版本），未知 `$SYS` 键作为扩展项展示（兼容 Mosquitto/EMQX/HiveMQ）；
- 图标：`MqttSVGGlyph`（fx-plus，`fx-svg/protol/MQTT.svg`）。

不在本期范围：MQTT 3.1/3.1.1、WebSocket 传输、MQTT over QUIC、ACL 管理、集群管理 API（各 Broker 私有 REST API）。

## 2. 客户端库选型

选用 **Eclipse Paho MQTT v5 Client 1.2.5**（`org.eclipse.paho:org.eclipse.paho.mqttv5.client:1.2.5`）：

| 候选 | 优点 | 不足 | 结论 |
|---|---|---|---|
| Eclipse Paho MQTTv5 1.2.5 | 单 jar 自包含（client+common，零运行时依赖，280KB）；完整 MQTT 5 属性/订阅选项/共享订阅；MIT/EPL 许可 | 同步 API 需用 `MqttAsyncClient`+token 等待 | **采用** |
| HiveMQ MQTT Client | 响应式 API 丰富 | 依赖 Netty 4.1，与项目 Netty 4.2 冲突风险，体积大 | 不采用 |

- 作为**外置驱动**声明在 `src/main/resources/driver/drivers.json`（`id=mqttv5`，`dependencyMode=libraries`，仅一个库坐标，无传递依赖），连接前由 `ShellProtocolDriverGuard.verifyBeforeConnect(ShellPrototype.MQTTV5, ...)` 门控；
- 运行期客户端统一使用 `MqttAsyncClient` + `MemoryPersistence`，所有操作带超时等待 token，便于统一处理执行超时与错误信息；
- 入口锚点类：`org.eclipse.paho.mqttv5.client.MqttAsyncClient`。

## 3. 分层设计

```
cn.oyzh.easyshell.mqttv5
├── ShellMqttV5Client          客户端（连接/订阅/发布/消息回调/会话信息/$SYS/监听器）
├── ShellMqttV5Options         连接 extras 选项（clientId/cleanStart/sessionExpiry/keepAlive/autoReconnect/will）
└── ShellMqttV5Util            主题校验、层级拆分、共享订阅解析、负载格式化、属性与原因码文案工具

cn.oyzh.easyshell.dto.mqttv5
├── ShellMqttV5Message         消息 DTO（类型/方向/主题/负载/qos/retain/dup/packetId/时间/v5 属性）
├── ShellMqttV5UserProperty    用户属性键值
├── ShellMqttV5PublishRequest  发布请求
├── ShellMqttV5Subscription    订阅 DTO（主题过滤器/选项/统计/状态）
├── ShellMqttV5SessionInfo     CONNACK 会话与能力信息
├── ShellMqttV5BrokerInfo      $SYS 统计信息
└── ShellMqttV5ClientListener  客户端事件监听接口（消息/订阅/会话/状态）

cn.oyzh.easyshell.trees.mqttv5
├── ShellMqttV5TreeView / TreeItem / TreeItemFilter
├── root/ShellMqttV5RootTreeItem(Value)
├── subscriptions/...          订阅分类与订阅节点
├── topics/...                 主题分类叶子节点（计数，打开主题列表页）
└── broker/...                 Broker 信息节点

cn.oyzh.easyshell.tabs.mqttv5
├── ShellMqttV5Tab / TabController / TabPane（主标签页，左树右 RichTabPane）
├── home/                      连接与消息概览（指标卡片）
├── messages/                  消息流（过滤工具栏 + 消息表格 + 选中消息负载区）
├── topics/                    主题列表（订阅状态、操作栏：查看/发布）
├── publish/                   消息发布（v5 属性、用户属性表、负载格式与预览）
├── subscription/              订阅管理（表格 + 新增/编辑/取消/重新订阅）
└── broker/                    Broker 概览（$SYS 指标 + CONNACK 会话能力）

cn.oyzh.easyshell.controller.connect.mqttv5
├── ShellAddMqttV5ConnectController / shellAddMqttV5Connect.fxml
└── ShellUpdateMqttV5ConnectController / shellUpdateMqttV5Connect.fxml
cn.oyzh.easyshell.controller.mqttv5
├── ShellMqttV5SubscriptionAddController / shellMqttV5SubscriptionAdd.fxml
└── ShellMqttV5SubscriptionUpdateController / shellMqttV5SubscriptionUpdate.fxml
cn.oyzh.easyshell.fx.mqttv5
├── ShellMqttV5MessageListView / ShellMqttV5MessageListCell（消息卡片）
└── ShellMqttV5UserPropertyTableView（用户属性编辑表）
cn.oyzh.easyshell.util.mqttv5.ShellMqttV5ViewFactory
```

### 3.1 接入点清单（与 etcd 对齐）

| 位置 | 变更 |
|---|---|
| `internal/ShellPrototype` | 新增 `MQTTV5 = "Mqttv5"` |
| `domain/ShellConnect` | 新增 `isMqttV5Type()` |
| `util/ShellClientUtil` | `newClient` 分支创建 `ShellMqttV5Client` |
| `tabs/ShellTabPane` | 打开 `ShellMqttV5Tab` |
| `util/ShellViewFactory` | `addMqttV5Connect` / `updateMqttV5Connect` |
| `fx/ShellOsTypeComboBox` | 新增选项、`selectType`、`getGlyph` 返回 `MqttSVGGlyph` |
| `controller/connect/ShellAddConnectGuidController` + fxml | 新增连接向导卡片 |
| `trees/connect/ShellConnectTreeItem` / `ShellConnectTreeItemValue` | 类型判断、编辑分支、颜色 `#7C3AED` |
| `util/ShellI18nHelper` | 新增 `mqttv5*` 文案方法 |
| `resources/i18n_*.properties` ×8 | 新增 `shell.mqttv5.*` 键，8 语言同步 |
| `resources/driver/drivers.json` | 新增 `mqttv5` 驱动声明 |
| `pom.xml` | `mqttv5.version=1.2.5`、编译依赖、外层打包 excludes |
| fx-base `fx-plus` | `MqttSVGGlyph` + `MQTT.svg` |

### 3.2 协议约定

- 只读模式：拒绝发布、清除保留消息等改变 Broker 状态的操作（`ShellReadonlyOperationException`），允许连接、订阅/取消订阅、只读查看与本地清理；
- 连接状态：`NOT_INITIALIZED → CONNECTING → CONNECTED / FAILED → CLOSED`，网络断开回调置 `INTERRUPTED`（自动重连成功后恢复 `CONNECTED` 并重新订阅）；
- 订阅恢复：自动重连（`cleanStart=false` 且会话存在）或手动重连后重新下发当前激活订阅；重连后 Broker 保留了会话则保留原订阅记录统计；
- 消息历史：客户端仅保留有界内存（每个主题最多 200 条，全局消息流最多 2000 条，可配置常量），超出丢弃最旧消息，避免长时间订阅 `#` 导致内存膨胀；
- 控制报文采集：客户端埋点按操作与 QoS 时序补充控制报文记录（CONNECT/CONNACK 连接与重连、SUBSCRIBE/SUBACK、UNSUBSCRIBE/UNSUBACK、PUBACK、QoS2 的 PUBREC/PUBREL/PUBCOMP、DISCONNECT、AUTH），记录仅进入 `globalMessages` 并通知监听器，不写入 `topicMessages`/主题统计/订阅统计；Paho 内部维持的心跳 PINGREQ/PINGRESP 与重传报文不采集；
- 线程模型：Paho 回调线程内只做 DTO 转换并分发监听器；UI 订阅者在 `FXUtil.runLater` 中更新界面，网络操作使用后台线程 + `StageManager.showMask`；
- 连接参数 extras 键（`ShellMqttV5Options`）：`mqttv5ClientId`、`mqttv5CleanStart`、`mqttv5SessionExpiry`、`mqttv5KeepAlive`、`mqttv5AutoReconnect`、`mqttv5WillEnabled`、`mqttv5WillTopic`、`mqttv5WillPayload`、`mqttv5WillQos`、`mqttv5WillRetain`、`mqttv5WillDelay`，不新增连接表字段。

### 3.3 UI 设计参考（开源项目）

- **MQTTX**：消息流卡片、主题/QoS/Retain 彩色标记、发布面板置顶组合、订阅列表管理、JSON 美化与原始负载切换；
- **MQTT Explorer**：左侧主题层级树 + 每主题最后值与保留标记、主题计数、发布表单；
- 配色沿用 EasyShell 主题变量（`-color-bg-subtle`、`-color-accent-emphasis` 等），QoS 徽标：QoS 0 `#64748B`、QoS 1 `#2563EB`、QoS 2 `#7C3AED`；方向徽标：接收 `#16A34A`、发布 `#D97706`；Retain 徽标 `#DB2777`。

## 4. Docker 测试环境

目录 `docker/mqtt/`：

- `docker-compose.yml`：单容器 `easyshell-mqtt`（`eclipse-mosquitto:2`），三监听：
  - `1883` 匿名（主矩阵）；
  - `1884` 账密认证（`easyshell` / `123456`）；
  - `8883` TLS（自签测试证书，`docker/mqtt/certs/`）；
- `config/mosquitto.conf`：`per_listener_settings true`，开启 `$SYS` 默认统计；
- `config/passwd`：mosquitto_passwd 生成的测试凭据；
- `certs/`：仅用于本地测试的自签 CA 与 localhost 服务器证书；
- README 说明启停、端口与凭据。

## 5. 测试矩阵

### 5.1 单元测试

- `ShellMqttV5OptionsTest`：extras 读写、默认值与边界夹取；
- `ShellMqttV5UtilTest`：主题/过滤器校验、层级拆分、共享订阅解析、负载格式检测与 Hex/Base64 转换、原因码文案、QoS/Retain 标签；
- DTO 测试：消息属性与属性摘要、订阅选项映射、发布请求校验。

### 5.2 集成测试（真实 Docker Broker）

- 连接：匿名 1883、账密 1884 成功/失败、TLS 8883、错误端口失败、只读模式；
- 订阅：QoS 0/1/2 权限返回、通配符 `+`/`#`、No Local、Retain As Published、Retain Handling 0/1/2、Subscription Identifier、共享订阅 `$share/group/filter`、非法过滤器拒绝；
- 发布：QoS 0/1/2、Retain 写入/清除、Payload Format/Content Type/Response Topic/Correlation Data/Message Expiry/User Properties 完整回传、空负载、二进制负载、大负载（64KB）；
- 会话：cleanStart=false + sessionExpiry 保留订阅/离线消息、cleanStart=true 清理；
- 控制报文：连接记录 CONNECT/CONNACK，订阅/取消订阅记录 SUBSCRIBE/SUBACK、UNSUBSCRIBE/UNSUBACK，QoS1/2 往返记录 PUBACK、PUBREC/PUBREL/PUBCOMP，断开记录 DISCONNECT，且不污染主题统计；
- 系统：`$SYS/#` 解析 BrokerInfo、CONNACK SessionInfo、重连恢复、只读拦截、断开清理。

### 5.3 UI 与声明测试

- `ShellMqttV5FxmlTest`：主标签页、主页、消息流、主题、发布、订阅、Broker、连接表单、订阅表单 FXML 可加载；
- `MqttV5ExternalDriverDeclarationTest`：驱动声明 id/协议/版本/坐标/锚点类；
- 树/列表逻辑测试：主题树构建、消息过滤。

### 5.4 QA 协议矩阵

`src/test/java/cn/oyzh/easyshell/qa/nosql/Mqttv5ProtocolMatrixTest.java`：按 PASS/FAIL/SKIP 输出覆盖矩阵（无静默跳过），覆盖上述场景并写入 `qa` 覆盖率输出。