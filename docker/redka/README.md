# Redka Docker 测试环境

镜像：`nalgeon/redka:latest`（实测版本 `1.0.1`，基于 SQLite 的 Redis 兼容服务）
容器内端口：`6379`；宿主机端口：`16393`；无认证；单 keyspace（`SELECT` 可返回 OK，但所有库共用同一数据空间）

> Redka 复用 Jedis 驱动，协议层在公共 `ShellJedisRespClient` 上做薄适配：
> `INFO/ROLE/COMMAND` 统一返回 `OK`，客户端合成标准 INFO 与命令元数据，协议版本按 `7.2.0` 兼容基线处理；
> `COPY/MOVE/DUMP/RESTORE/OBJECT/MEMORY USAGE/PTTL/ZMSCORE` 与 Lua/JSON/GEO/HLL/Bitmap/Stream/PUBSUB 等命令不支持或由客户端模拟；
> `PTTL` 由 `TTL * 1000` 模拟；列表 `LPUSH/RPUSH` 多值拆分为单值逐条推送；`ZRANGE` 负结束索引归一化为大正数；
> Redka 的 `SCAN` 游标返回 RESP 整数，协议客户端按原始对象解析游标与键列表；`DATABASES` 固定为 1。

## 启动

```bash
docker compose -f docker/redka/docker-compose.yml up -d
```

## 连通性检查

```bash
docker exec easyshell-redka sh -c 'printf "PING\r\nSET qa 1\r\nGET qa\r\n" | nc 127.0.0.1 6379'
```

## 连接信息（EasyShell 新建 Redka 连接）

| 配置项 | 值 |
| --- | --- |
| 协议 | Redka |
| 主机 | `127.0.0.1:16393` |
| 用户 | 留空 |
| 密码 | 留空 |

## 测试

```bash
mvn -o test -Dtest=ShellRedkaProtocolTest,ShellRedkaFxmlTest -DfailIfNoTests=false
```

## 停止

```bash
docker compose -f docker/redka/docker-compose.yml down
```
