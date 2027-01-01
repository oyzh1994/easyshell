# Dragonfly 测试环境

用于 EasyShell Dragonfly 协议回归与真实联调，默认提供两个本地实例：

| 服务 | 端口 | 账号 | 说明 |
| --- | --- | --- | --- |
| dragonfly | 127.0.0.1:16379 | 无认证 | 标准无密码实例 |
| dragonfly-auth | 127.0.0.1:16381 | 用户名 `default`，密码 `123456` | 开启 `--requirepass` 的认证实例，协议矩阵默认端点 |

镜像：`dragonflydb/dragonfly:v1.27.1`（协议兼容 Redis 7.4，`INFO server` 同时返回 `redis_version` 与 `dragonfly_version`）。

## 启动

```bash
cd docker/dragonfly
docker compose up -d
```

也可以直接执行：

```bash
# 无认证
docker run -itd --name easyshell-dragonfly -p 16379:6379 \
  dragonflydb/dragonfly:v1.27.1 --proactor_threads=2 --logtostderr

# 认证
docker run -itd --name easyshell-dragonfly-auth -p 16381:6379 \
  dragonflydb/dragonfly:v1.27.1 --proactor_threads=2 --requirepass=123456 --logtostderr
```

> 必须显式指定 `--proactor_threads=2`（或与宿主机配额匹配的较小线程数）；默认线程数在部分 Docker 桌面/受限环境中会导致容器启动后立即退出。

## 连通性检查

```bash
docker exec easyshell-dragonfly redis-cli ping
# PONG

docker exec easyshell-dragonfly-auth redis-cli -a 123456 --no-auth-warning ping
# PONG

docker exec easyshell-dragonfly-auth redis-cli -a 123456 --no-auth-warning info server | head -20
```

## 认证与 ACL 说明

- 仅配置 `--requirepass` 时，Redis 6+ ACL 语义下 `default` 用户是唯一内置用户；EasyShell 连接认证实例请填写用户名 `default`、密码 `123456`。
- 直接执行 `AUTH admin 123456` 会返回 `WRONGPASS`；如需独立用户名，可先创建 ACL 用户：

```bash
docker exec easyshell-dragonfly-auth redis-cli -a 123456 --no-auth-warning \
  ACL SETUSER admin on '>123456' '~*' '+@all'
```

之后即可用 `admin / 123456` 连接。

## 协议能力与测试限制

- 支持 string/hash/list/set/zset/stream/hll/geo/bitmap 与 JSON 模块（`JSON.SET/GET`，`TYPE` 返回 `ReJSON-RL`）；支持 `SELECT 0..15` 多库隔离、`HELLO 3`、`MULTI/EXEC`、`DUMP/RESTORE`（二进制安全，可跨库并保留 TTL）。
- Dragonfly 不支持 `OBJECT *`、`MEMORY USAGE`、`COPY`、`WAIT`、`BGREWRITEAOF`、`FUNCTION LIST`、`SCRIPT LOAD` 等命令；EasyShell 对 `COPY` 使用 `DUMP + PTTL + RESTORE` 模拟并保留 TTL，对键对象/内存信息缺失降级为 `N/A`。
- `COMMAND` 返回 271 条扁平命令（多词子命令如 `ACL SETUSER` 以扁平名称返回，无嵌套 subcommands），EasyShell 终端命令注册表会将其重组为嵌套命令树；`COMMAND DOCS/GETKEYS/LIST` 不可用，已做容错。
- `CLUSTER` 为 emulated cluster 模式时 `CLUSTER SLOTS` 返回容器内网 `172.17.0.x` 地址，Windows 宿主机默认不可直连；本地回归仅验证集群检测、元数据解析与容错，不验证真实跨节点路由。
- 回归测试默认使用认证实例：`-Ddragonfly.host=127.0.0.1:16381 -Ddragonfly.user=default -Ddragonfly.password=123456`。

## 停止

```bash
docker compose down
```
