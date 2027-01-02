# KiviDB Docker 测试环境

镜像：`kividb/kividb:latest`（实测服务版本 `1.3.3`，兼容 Redis `8.10.0` / Valkey `9.0.1` RESP 协议）
容器内端口：`6380`；宿主机端口：`16390`；密码：`123456`；数据库数：16

> KiviDB 客户端复用 Jedis 驱动。`INFO server` 同时提供 `kividb_version`（展示用实际版本）与 `redis_version`（能力兼容版本）；
> `COMMAND/COMMAND INFO`、`ROLE`、`CONFIG GET databases`、`COPY`、`OBJECT`、`SCAN`、`PUB/SUB`、`HyperLogLog`、`GEO` 均可用；
> 默认镜像未编译 Lua，`EVAL/EVALSHA/SCRIPT/FUNCTION` 在协议命令表中标记为不支持。

## 启动

```bash
docker compose -f docker/kividb/docker-compose.yml up -d
```

## 连通性检查

```bash
docker exec easyshell-kividb sh -c 'printf "AUTH 123456\r\nPING\r\nINFO server\r\n" | nc 127.0.0.1 6380'
```

## 连接信息（EasyShell 新建 KiviDB 连接）

| 配置项 | 值 |
| --- | --- |
| 协议 | KiviDB |
| 主机 | `127.0.0.1:16390` |
| 用户 | 留空 |
| 密码 | `123456` |

## 测试

```bash
mvn -o test -Dtest=ShellKiviDBProtocolTest,ShellKiviDBFxmlTest -DfailIfNoTests=false
```

## 停止

```bash
docker compose -f docker/kividb/docker-compose.yml down
```
