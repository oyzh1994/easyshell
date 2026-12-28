# EasyShell MQTT（v3.1 / 3.1.1 / v5.0）本地测试 Broker 镜像
# 将配置、账号与自签测试证书直接打入镜像，避免 Windows Docker Desktop 绑定挂载目录不可用的问题
FROM eclipse-mosquitto:2

COPY config/mosquitto.conf /mosquitto/config/mosquitto.conf
COPY config/passwd /mosquitto/config/passwd
COPY certs/ca.crt certs/server.crt certs/server.key /mosquitto/config/certs/

RUN chown -R mosquitto:mosquitto /mosquitto/config/certs /mosquitto/config/passwd \
    && chmod 600 /mosquitto/config/passwd /mosquitto/config/certs/server.key \
    && chmod 644 /mosquitto/config/certs/ca.crt /mosquitto/config/certs/server.crt