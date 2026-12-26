# MQTT v5 本地测试 Broker（Mosquitto 2）

用于 EasyShell 原生 MQTT v5 协议（类型值 `Mqttv5`）的真实联调与 QA 矩阵测试。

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
| 1883 | 否 | 匿名 | 常规 MQTT v5 连接 |
| 1884 | 否 | 用户名/密码 | 账号 `easyshell` / 密码 `123456`（`config/passwd`） |
| 8883 | TLS | 匿名 | 自签测试证书（`certs/`），客户端需选择 TLS 并允许信任自签证书 |

- 配置：`config/mosquitto.conf`（`per_listener_settings true`、`sys_interval 2` 开启 `$SYS/#` 指标、保留消息持久化）；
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
mvn -o "-Dtest=ShellMqttV5OptionsTest,ShellMqttV5UtilTest,MqttV5ExternalDriverDeclarationTest,ShellMqttV5FxmlTest" test
mvn -o "-Dtest=ShellMqttV5ClientIntegrationTest,Mqttv5ProtocolMatrixTest" test
```

可用系统属性覆盖测试端点：`-Dmqttv5.host=127.0.0.1:1883`、`-Dmqttv5.auth.host=127.0.0.1:1884`、`-Dmqttv5.tls.host=127.0.0.1:8883`。端点不可达时集成/矩阵测试按 `Assume` 跳过，并记录在矩阵中。

## 注意事项

- 本目录配置、账号与证书仅用于本地测试，请勿用于生产环境；
- 保留消息在 Broker 重启后仍会保留（`persistence true`，数据位于命名卷 `easyshell-mqtt-data`），需要干净环境时执行 `docker compose -f docker/mqtt/docker-compose.yml down -v` 后重新 `up -d --build`；
- Mosquitto 2 的 `$SYS` 指标刷新间隔为 2 秒，Broker 监控页首次打开后需稍候才能看到完整指标。