# Apache KVRocks Docker 测试环境

镜像：`apache/kvrocks:latest`（Apache KVRocks 单机版，RocksDB 存储引擎）
容器内端口：`6666`；宿主机端口：`16382`；密码：`123456`；数据库数：16（`--redis-databases 16`）

> KVRocks 客户端复用 Redis 协议（RESP2），不需要独立的协议 SDK。EasyShell 的 KVRocks 协议按实测能力做差异适配：
> `INFO server` 同时提供 `kvrocks_version`（实际版本，实测 `2.17.0`）与 `redis_version`（兼容版本 `7.0.0`），
> 页面展示实际版本，命令能力门控使用兼容版本；`INFO memory` 无 `used_memory`，回退 `used_memory_rss`；
> 多库数量读取 `CONFIG GET redis-databases`；db0 的 `DBSIZE` 在多库模式下会混入其他库键，客户端改用 `SCAN` 统计当前库；
> `ACL`、`MODULE`、`COMMAND LIST`、`COMMAND DOCS`、`OBJECT ENCODING/IDLETIME/REFCOUNT` 不可用；
> `MOVE` 在 2.17.0 实测返回 1 但不迁移键，已按能力门控禁用；`COPY` 仅支持同库（带 `DB` 选项会报 syntax error），跨库复制按能力门控禁用。

## 启动

```bash
cd docker/kvrocks
docker compose up -d
```

等价命令：

```bash
docker compose -f docker/kvrocks/docker-compose.yml up -d
docker compose -f docker/kvrocks/example/kvrocks-example-compose.yml up -d
```

> **架构说明**：`apache/kvrocks:latest` 在 Apple Silicon（arm64）与 x86_64 均可运行；Apple Silicon 上如遇拉取或平台问题可使用
> `docker pull --platform linux/arm64 apache/kvrocks:latest` 后启动。

## 连通性检查

```bash
docker exec easyshell-kvrocks sh -c 'echo -e "AUTH 123456\r\nPING\r\nINFO server\r\n" | nc 127.0.0.1 6666'
```

或使用宿主机 Python（不依赖 redis-cli）：

```bash
python3 docker/kvrocks/seed.py --host 127.0.0.1 --port 16382 --password 123456
```

## 初始化样例数据（幂等，可重复执行）

`sample-data.txt` 定义 `easyshell:sample:*` 样例键（db0 的 string/COPY 副本/hash/list/set/zset 与 db1 的隔离键，均带 3600 秒 TTL）；
`seed.py` 仅使用 Python 标准库，通过 RESP2 发送 `AUTH` + 命令并逐项校验真实记录（含 `COPY` 同库副本、UTF-8 往返、TTL、多库隔离），重复运行会先删除样例键再重建：

```bash
python3 docker/kvrocks/seed.py
# 或指定端点
python3 docker/kvrocks/seed.py --host 127.0.0.1 --port 16382 --password 123456
```

脚本会打印 `kvrocks_version`、`redis_version`、执行条数与每一项校验的 `PASS/FAIL`，任何一步失败以非 0 退出。

## 连接信息（EasyShell 新建 KVRocks 连接）

| 配置项 | 值 |
| --- | --- |
| 协议 | KVRocks |
| 主机 | `127.0.0.1:16382` |
| 用户 | 留空（KVRocks 使用 `AUTH password`，不支持 ACL 用户） |
| 密码 | `123456` |

## 真实服务与矩阵回归

先确认容器可访问，再执行：

```bash
mvn -o test -Dtest=KVRocksProtocolMatrixTest -DfailIfNoTests=false
mvn -o test -Dtest=KVRocksUiBusinessMatrixTest -DfailIfNoTests=false
mvn -o test -Dtest=KVRocksFullMatrixTest -Deasyshell.conn=/tmp/qa-kvrocks-conn.json -DfailIfNoTests=false
mvn -o test -Dtest=ShellKVRocksFxmlTest -DfailIfNoTests=false
mvn -o test -Dtest=NoSqlClassicCaseMatrixTest#kvrocks*,NoSqlDataFlowMatrixTest#kvrocks*,NoSqlTerminalSmokeTest,NoSqlUiBusinessMatrixTest -Deasyshell.conn=/tmp/qa-nosql-conn.json -DfailIfNoTests=false
```

NoSql 全量矩阵的 `kvrocks()` 默认读取 `127.0.0.1:16382`、用户为空、密码 `123456`，可用
`-Dkvrocks.host` / `-Dkvrocks.user` / `-Dkvrocks.password` 覆盖；端点不可达时对应场景显式 SKIP。

## 停止

```bash
cd docker/kvrocks
docker compose down
```

如需清空 RocksDB 数据，可删除容器 `easyshell-kvrocks` 后重新 `up -d`。
