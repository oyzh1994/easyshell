# MQTT 本地测试 Broker（Mosquitto 2，支持 MQTT 3.1 / 3.1.1 / 5.0）

用于 EasyShell 原生 MQTT 协议（类型值 `Mqtt`，子版本通过连接 extras 的 `mqttProtocolVersion` 区分 `5.0`、`3.1.1`、`3.1`）的真实联调与 QA 矩阵测试。

Mosquitto 2.x 在同一监听端口同时兼容 MQTT 3.1、3.1.1 与 5.0，因此 MQTT v3 与 MQTT v5 共用同一个容器、镜像与同一组端口，不需要单独的 v3 镜像或配置。

## 启动与停止

```powershell
# 构建镜像并启动（配置、账号、自签证书打入镜像，不依赖本地目录绑定挂载）
docker compose -f docker/mqtt/docker-compose.yml up -d --build

# 查看状态与日志
docker ps --filter name=easyshell-mqtt
docker logs easyshell-mqtt

# 停止
docker compose -f docker/mqtt/docker-compose.yml down
```

## 端口与凭据

| 端口 | 加密 | 认证 | 说明 |
| --- | --- | --- | --- |
| 1883 | 否 | 匿名 | MQTT 3.1 / 3.1.1 / 5.0 常规连接（主测试矩阵） |
| 1884 | 否 | 用户名/密码 | 账号 `easyshell` / 密码 `123456`（`config/passwd`） |
| 8883 | TLS | 匿名 | 自签测试证书（`certs/`），客户端需选择 TLS 并允许信任自签证书 |

- 协议版本：上述三个端口均同时接受 MQTT 3.1（MQIsdp）、3.1.1 与 5.0；在 EasyShell 新增/编辑 MQTT 连接时选择对应子版本即可直接使用，无需切换容器；
- 配置：`config/mosquitto.conf`（`per_listener_settings true`、`sys_interval 2` 开启 `$SYS/#` 指标、`allow_zero_length_clientid` 默认 `true` 兼容 MQTT 3.1.1 空客户端 ID）；
- 证书：`certs/ca.crt`、`certs/server.crt`、`certs/server.key`，CN=localhost，SAN 含 `DNS:localhost,IP:127.0.0.1`；
- 账号文件：`config/passwd`，由 `mosquitto_passwd -b -c passwd easyshell 123456` 生成；
- 镜像：`Dockerfile` 基于 `eclipse-mosquitto:2`，把配置/凭据/证书复制到镜像并修正权限，`docker-compose.yml` 仅挂载命名数据卷 `easyshell-mqtt-data`。

## 重新生成账号与证书

```powershell
# 重新生成密码文件（本地无 mosquitto_passwd 时借用容器）
docker run --rm eclipse-mosquitto:2 sh -c "mosquitto_passwd -b -c /tmp/passwd easyshell 123456 >/dev/null 2>&1 && cat /tmp/passwd" > docker/mqtt/config/passwd

# 重新生成自签测试证书（仓库根目录执行，需 openssl）
openssl req -x509 -newkey rsa:2048 -nodes -keyout docker/mqtt/certs/ca.key -out docker/mqtt/certs/ca.crt -days 3650 -subj "/CN=EasyShell MQTT Test CA"
openssl req -newkey rsa:2048 -nodes -keyout docker/mqtt/certs/server.key -out docker/mqtt/certs/server.csr -subj "/CN=localhost"
openssl x509 -req -in docker/mqtt/certs/server.csr -CA docker/mqtt/certs/ca.crt -CAkey docker/mqtt/certs/ca.key -CAcreateserial -out docker/mqtt/certs/server.crt -days 3650 -extfile docker/mqtt/certs/server.ext
```

`server.ext` 内容为：

```text
subjectAltName=DNS:localhost,IP:127.0.0.1
extendedKeyUsage=serverAuth
```

## 自动化测试

```powershell
# MQTT v3：协议子版本、选项、驱动声明、FXML
mvn -o "-Dtest=ShellMqttProtocolVersionTest,ShellMqttV3OptionsTest,MqttV3ExternalDriverDeclarationTest,ShellMqttFxmlTest" test
# MQTT v3：真实 Broker 协议矩阵
mvn -o "-Dtest=Mqttv3ProtocolMatrixTest" test

# MQTT v5：选项、工具、驱动声明、FXML
mvn -o "-Dtest=ShellMqttV5OptionsTest,ShellMqttV5UtilTest,MqttV5ExternalDriverDeclarationTest,ShellMqttFxmlTest" test
# MQTT v5：真实 Broker 客户端集成与协议矩阵
mvn -o "-Dtest=ShellMqttV5ClientIntegrationTest,Mqttv5ProtocolMatrixTest" test
```

可用系统属性覆盖测试端点（v3 与 v5 各自独立，默认均指向本目录 Broker）：

- MQTT v3：`-Dmqttv3.host=127.0.0.1:1883`、`-Dmqttv3.auth.host=127.0.0.1:1884`、`-Dmqttv3.tls.host=127.0.0.1:8883`；
- MQTT v5：`-Dmqttv5.host=127.0.0.1:1883`、`-Dmqttv5.auth.host=127.0.0.1:1884`、`-Dmqttv5.tls.host=127.0.0.1:8883`。

端点不可达时集成/矩阵测试按 `Assume` / `ScenarioAssert.skip` 跳过，并记录在矩阵中。

## 矩阵覆盖范围

- MQTT v3（`Mqttv3ProtocolMatrixTest`）：3.1 协议版本连接、连接元数据、发布/订阅/QoS 0/1/2、通配符 `+`/`#`、保留消息生命周期、Clean Session=false 会话恢复与离线订阅、遗嘱消息、只读拦截、账号认证、TLS、`$SYS/#` 监控、主题历史、负载格式、控制报文埋点、错误参数校验；
- MQTT v5（`Mqttv5ProtocolMatrixTest`、`ShellMqttV5ClientIntegrationTest`）：MQTT 5.0 连接与 `$SYS/#` 监控、订阅选项、共享订阅、发布属性（Payload Format / Content Type / Response Topic / Correlation Data / Message Expiry / User Properties）、Retain、会话过期、控制报文埋点、只读拦截、TLS 与认证等。

## 注意事项

- 本目录配置、账号与证书仅用于本地测试，请勿用于生产环境；
- 当前 `config/mosquitto.conf` 为 `persistence false`：保留消息、会话与离线消息仅保存在 Broker 进程内存中，容器重启后清空；`docker-compose.yml` 虽挂载命名卷 `easyshell-mqtt-data`，但未开启持久化。若需跨重启保留，将 `persistence` 改为 `true` 后重新构建启动；需要干净环境时执行 `docker compose -f docker/mqtt/docker-compose.yml down -v` 后重新 `up -d --build`；
- Mosquitto 2 的 `$SYS` 指标刷新间隔为 2 秒（`sys_interval 2`），Broker 监控页首次打开后需稍候才能看到完整指标。