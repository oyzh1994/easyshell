# Pika Docker 测试环境

镜像：`pikadb/pika:latest`（实测服务版本 `4.0.2`，PikiwiDB 演进的 RESP 兼容持久化 KV 引擎，协议名称 Pika）
容器内端口：`9221`；宿主机端口：`16391`；密码：`123456`；数据库数：8

> Pika 复用 Jedis 驱动，协议层在公共 `ShellJedisRespClient` 上做薄适配：
> `INFO` 不返回 `redis_version`，以 `pika_version` 展示实际版本（4.0.2），并以 `7.0.0` 作为命令能力兼容基线；
> `COMMAND/ROLE/OBJECT/COPY/MOVE/RENAME/DUMP/RESTORE/MEMORY USAGE/ZMSCORE` 与 Lua/JSON 命令不支持，已由协议能力表统一拒绝；
> `HSET` 多字段需拆分为逐字段执行，`ZMSCORE` 由客户端逐成员 `ZSCORE` 聚合；
> `DBSIZE` 在 Pika 4 上恒为 0，数据库键数统计改用 `SCAN` 计数。

## 启动

```bash
docker compose -f docker/pika/docker-compose.yml up -d
```

## 连通性检查

```bash
docker exec easyshell-pika sh -c 'printf "AUTH 123456\r\nPING\r\nINFO server\r\n" | nc 127.0.0.1 9221'
```

## 连接信息（EasyShell 新建 Pika 连接）

| 配置项 | 值 |
| --- | --- |
| 协议 | Pika |
| 主机 | `127.0.0.1:16391` |
| 用户 | 留空 |
| 密码 | `123456` |

## 测试

```bash
mvn -o test -Dtest=ShellPikaProtocolTest,ShellPikaFxmlTest -DfailIfNoTests=false
```

## 停止

```bash
docker compose -f docker/pika/docker-compose.yml down
```
