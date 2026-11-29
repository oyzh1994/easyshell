# H2 Server Docker 环境

使用本地 Alpine JRE 镜像构建 H2 TCP Server 和 Web Console，避免依赖第三方 H2 镜像。

## 1. 启动

在 `docker/h2` 目录执行：

```bash
docker compose up -d --build
```

首次启动会创建持久化数据库 `easyshell`，并执行 `init.sql` 初始化 `DEMO` 模式和示例表。

## 2. EasyShell 连接

选择“添加连接 -> 数据库 -> H2”，切换为 TCP 模式：

```text
主机：127.0.0.1
端口：19092
数据库：easyshell
用户：sa
密码：easyshell@2026
```

连接环境中的关键配置：

```properties
urlMode=tcp
```

生成 URL：

```text
jdbc:h2:tcp://127.0.0.1:19092/easyshell
```

## 3. Web Console

浏览器访问：

```text
http://127.0.0.1:18082
```

连接信息：

```text
JDBC URL：jdbc:h2:tcp://localhost:9092/easyshell
用户：sa
密码：easyshell@2026
```

容器内访问 H2 Server 使用 9092，宿主机使用映射端口 19092。

## 4. 示例对象

`DEMO` 模式包含：

- `TEST_USERS`
- `TEST_ORDERS`
- 用户外键和索引
- 3 个用户、3 个订单的幂等示例数据

连接后可在 H2 Schema 树中选择并查看 `DEMO`。

## 5. 常用命令

```bash
# 查看状态
docker compose ps

# 查看日志
docker compose logs -f h2

# 执行 SQL
docker exec easyshell-h2 sh -c \
  "java -cp /opt/h2/h2.jar org.h2.tools.Shell \
  -url jdbc:h2:tcp://localhost:9092/easyshell \
  -user sa -password 'easyshell@2026' \
  -sql 'SELECT * FROM DEMO.TEST_USERS'"

# 停止容器
docker compose down

# 停止并删除数据库数据
docker compose down -v
```
