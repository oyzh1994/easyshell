# Garnet Docker 测试环境

镜像：`ghcr.io/microsoft/garnet:latest`（Microsoft Garnet 2.2.15，Redis 兼容协议版本 7.4.3）
容器内端口：`6379`；宿主机端口：`16383`；密码：`123456`；默认 16 个数据库。

> Garnet 复用 Redis 协议（RESP2/RESP3），没有独立 SDK，EasyShell 使用独立 Garnet 协议栈接入并复用 Jedis 客户端能力：
> 支持字符串、Hash、List、Set、ZSet、Geo、HyperLogLog、SCAN、TTL、Rename、事务、Pub/Sub、Slowlog、
> `MEMORY USAGE`、`OBJECT ENCODING/IDLETIME/REFCOUNT`、`INFO`、`COMMAND`、`CONFIG GET`；
> 不支持 Stream、JSON 模块、`COPY`、`MOVE`、`SORT`、`RANDOMKEY`、`OBJECT FREQ`、`COMMAND LIST`、
> `BGREWRITEAOF`、`WAIT` 等命令，EasyShell 已按版本门控禁用对应入口。
> `INFO server` 同时返回 `garnet_version` 与 `redis_version`，EasyShell 展示 Garnet 版本、以 `redis_version` 做命令兼容门控。
> Garnet 默认关闭指标监控任务（`INFO stats/clients` 多为 0）；Compose 启动参数已开启 `--metrics-sampling-freq 1`，
> 并开启 `--lua` 以覆盖 `EVAL/SCRIPT` 场景。

## 启动

```bash
docker compose -f docker/garnet/docker-compose.yml up -d
```

等价示例：

```bash
docker compose -f docker/garnet/example/garnet-example-compose.yml up -d
```

容器内以以下参数启动 `GarnetServer`：
`--bind 0.0.0.0 --port 6379 --auth Password --password 123456 --max-databases 16 --memory 256m --checkpointdir /data --lua --metrics-sampling-freq 1`，
并设置 `ulimit memlock=-1`。镜像支持 `linux/amd64` 与 `linux/arm64`（Apple Silicon 可本机原生运行）。

## 连通性检查

```bash
python3 docker/garnet/seed.py --host 127.0.0.1 --port 16383 --password 123456
```

也可直接进入容器验证（镜像内可能不带 `redis-cli`/`nc`）：

```bash
docker exec easyshell-garnet sh -c 'ls /app/GarnetServer /GarnetServer 2>/dev/null || true'
```

## 初始化样例数据（幂等，可重复执行）

`sample-data.txt` 定义 `easyshell:sample:*` 样例键（db0 的 string/hash/list/set/zset 与 db1 的隔离键，均带 3600 秒 TTL）；
`seed.py` 仅使用 Python 标准库，通过 RESP2 发送 `AUTH` + 命令并逐项校验真实记录，重复运行会先删除样例键再重建：

```bash
python3 docker/garnet/seed.py
# 或指定端点
python3 docker/garnet/seed.py --host 127.0.0.1 --port 16383 --password 123456
```

脚本会打印 `garnet_version`/`redis_version`、执行条数与每一项校验的 `PASS/FAIL`，任何一步失败以非 0 退出。

## 连接信息（EasyShell 新建 Garnet 连接）

| 配置项 | 值 |
| --- | --- |
| 协议 | Garnet |
| 主机 | `127.0.0.1:16383` |
| 用户 | 留空（Garnet 使用 `AUTH password` 模式） |
| 密码 | `123456` |

## 真实服务与矩阵回归

先确认容器可访问，再执行：

```bash
mvn -o test -Dtest=GarnetProtocolMatrixTest -DfailIfNoTests=false
mvn -o test -Dtest=GarnetFullMatrixTest -Deasyshell.conn=/tmp/qa-garnet-conn.json -DfailIfNoTests=false
mvn -o test -Dtest=GarnetUiBusinessMatrixTest -DfailIfNoTests=false
mvn -o test -Dtest=ShellGarnetFxmlTest -DfailIfNoTests=false
mvn -o test -Dtest=NoSqlClassicCaseMatrixTest#garnet*,NoSqlDataFlowMatrixTest#garnet*,NoSqlTerminalSmokeTest,NoSqlUiBusinessMatrixTest -Deasyshell.conn=/tmp/qa-garnet-conn.json -DfailIfNoTests=false
```

NoSql 全量矩阵的 `garnet()` 默认读取 `127.0.0.1:16383`、用户为空、密码 `123456`，可用
`-Dgarnet.host` / `-Dgarnet.user` / `-Dgarnet.password` 覆盖；端点不可达时对应场景显式 SKIP。

## 停止

```bash
docker compose -f docker/garnet/docker-compose.yml down
```

如需清空 Garnet 数据，可删除容器 `easyshell-garnet` 与卷 `garnet_garnet-data` 后重新 `up -d`。
