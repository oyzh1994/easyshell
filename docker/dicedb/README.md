# DiceDB Docker 测试环境

镜像：`dicedb/dicedb:latest`（实测服务版本 `1.0.0`，`redis_version:7.2.4` / `valkey_version:8.0.6`）
容器内端口：`6379`；宿主机端口：`16392`；无认证；数据库数：16

> DiceDB 1.0 提供 Valkey/Redis 兼容命令集（字符串/哈希/列表/集合/有序集合/Stream/Geo/HLL/Bitmap 与 Lua、COPY/RENAME/OBJECT/MEMORY USAGE 等），
> 协议层复用 Jedis 驱动和公共 `ShellJedisRespClient`，仅保留轻量入口；
> 默认镜像配置会在加载 RocksDB spill module 时触发 SIGILL，Compose 通过挂载最小 `dicedb.conf` 并直接以 `dicedb-server` 启动绕过；
> JSON 与 Bloom 过滤器命令不支持，已由协议能力表统一拒绝。

## 启动

```bash
docker compose -f docker/dicedb/docker-compose.yml up -d
```

## 连通性检查

```bash
docker exec easyshell-dicedb sh -c 'printf "PING\r\nINFO server\r\n" | nc 127.0.0.1 6379'
```

## 连接信息（EasyShell 新建 DiceDB 连接）

| 配置项 | 值 |
| --- | --- |
| 协议 | DiceDB |
| 主机 | `127.0.0.1:16392` |
| 用户 | 留空 |
| 密码 | 留空 |

## 测试

```bash
mvn -o test -Dtest=ShellDiceDBProtocolTest,ShellDiceDBFxmlTest -DfailIfNoTests=false
```

## 停止

```bash
docker compose -f docker/dicedb/docker-compose.yml down
```
