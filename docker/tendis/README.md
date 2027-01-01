# Tendis Docker 测试环境

镜像：`tencentdbforkv/tendisplus:latest`（TendisPlus 单机版，RocksDB 存储引擎）
容器内端口：`51002`；宿主机端口：`16381`；密码：`123456`

> Tendis 客户端复用 Redis 协议（RESP2），不需要独立的协议 SDK，但服务端基于 Redis 2.8 协议：
> `INFO` 版本串形如 `redis_version:2.8.0-rocksdb-v8.5.3`，不支持 `HELLO`、`ROLE`、`MEMORY`、
> `MOVE`、`COPY`、GEO、Stream、JSON 等命令。EasyShell 的 Tendis 协议按此差异做能力门控与容错。

## 启动

```bash
cd docker/tendis
docker compose up -d
```

等价命令：

```bash
docker compose -f docker/tendis/docker-compose.yml up -d
docker compose -f docker/tendis/example/tendis-example-compose.yml up -d
```

镜像启动脚本 `/data1/tendis/scripts/start.sh` 读取两个环境变量：`CLUSTER=no`（单机模式）与
`REDIS_PASSWORD`（写入 `requirepass`/`masterauth`）。容器内监控端口固定为 `51002`，通过端口映射暴露到宿主机 `16381`。

> **架构说明**：镜像为 `linux/amd64`。在 Apple Silicon（arm64）Mac 上 Docker Desktop 即使开启 Rosetta，
> Tendis 二进制缺少对应指令集兼容会以 `Exit 132 (SIGILL)` 退出；请在有 x86_64 支持的 Docker 主机上运行
> （Windows/Linux 或远程 Docker），Apple Silicon 本机可通过 TCP 转发访问远端容器。

## 连通性检查

```bash
docker exec easyshell-tendis sh -c 'echo -e "AUTH 123456\r\nPING\r\nINFO server\r\n" | nc 127.0.0.1 51002'
```

或使用宿主机 Python（不依赖 redis-cli）：

```bash
python3 docker/tendis/seed.py --host 127.0.0.1 --port 16381 --password 123456
```

## 初始化样例数据（幂等，可重复执行）

`sample-data.txt` 定义 `easyshell:sample:*` 样例键（db0 的 string/hash/list/set/zset 与 db1 的隔离键，均带 3600 秒 TTL）；
`seed.py` 仅使用 Python 标准库，通过 RESP2 发送 `AUTH` + 命令并逐项校验真实记录，重复运行会先删除样例键再重建：

```bash
python3 docker/tendis/seed.py
# 或指定端点
python3 docker/tendis/seed.py --host 127.0.0.1 --port 16381 --password 123456
```

脚本会打印 `redis_version`、执行条数与每一项校验的 `PASS/FAIL`，任何一步失败以非 0 退出。

## 连接信息（EasyShell 新建 Tendis 连接）

| 配置项 | 值 |
| --- | --- |
| 协议 | Tendis |
| 主机 | `127.0.0.1:16381` |
| 用户 | 留空（Tendis 使用 `AUTH password`，不支持 ACL 用户） |
| 密码 | `123456` |

## 真实服务与矩阵回归

先确认容器可访问（或已建立 TCP 转发），再执行：

```bash
mvn -o test -Dtest=TendisProtocolMatrixTest -DfailIfNoTests=false
mvn -o test -Dtest=TendisFullMatrixTest -Deasyshell.conn=/tmp/qa-tendis-conn.json -DfailIfNoTests=false
mvn -o test -Dtest=TendisUiBusinessMatrixTest -DfailIfNoTests=false
mvn -o test -Dtest=ShellTendisFxmlTest -DfailIfNoTests=false
mvn -o test -Dtest=NoSqlClassicCaseMatrixTest#tendis*,NoSqlDataFlowMatrixTest#tendis*,NoSqlTerminalSmokeTest,NoSqlUiBusinessMatrixTest -Deasyshell.conn=/tmp/qa-tendis-conn.json -DfailIfNoTests=false
```

NoSql 全量矩阵的 `tendis()` 默认读取 `127.0.0.1:16381`、用户为空、密码 `123456`，可用
`-Dtendis.host` / `-Dtendis.user` / `-Dtendis.password` 覆盖；端点不可达时对应场景显式 SKIP。

## 停止

```bash
cd docker/tendis
docker compose down
```

如需清空 RocksDB 数据，可删除容器 `easyshell-tendis` 后重新 `up -d`。
