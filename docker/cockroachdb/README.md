# CockroachDB Docker 测试环境

用于 EasyShell CockroachDB 专用协议接入的开发与回归测试。

- `docker-compose.yml`：单节点 CockroachDB 容器（`cockroachdb/cockroach:latest-v25.4`），宿主机端口 `26257`（PostgreSQL 线协议/JDBC）、`18080`（DB Console HTTP）。
- `docker.txt`：拉取、启动、初始化、连接、验证与清理步骤说明。
- `init.sql`：可重复执行的测试对象初始化脚本（`demo` 模式下的枚举类型、序列、表、索引、视图、函数、存储过程、复杂类型与样例数据）。

快速开始：

```bash
docker compose -f docker-compose.yml up -d
docker exec -i easyshell-cockroachdb ./cockroach sql --insecure --database=defaultdb < init.sql
```
