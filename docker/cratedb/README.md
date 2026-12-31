# CrateDB Docker 测试环境

用于 EasyShell CrateDB 专用协议接入的开发与回归测试。

- `docker-compose.yml`：单节点 CrateDB 容器，宿主机端口 `15436`（PostgreSQL 协议/JDBC）、`14200`（HTTP）。
- `docker.txt`：拉取、启动、初始化、连接、验证与清理步骤说明。
- `init.sql`：可重复执行的测试对象初始化脚本（`demo` schema 下的表、视图、索引、检查约束、生成列与多类型样例数据）。

快速开始：

```bash
docker compose -f docker-compose.yml up -d
docker exec -i easyshell-cratedb crash --hosts localhost:4200 -U crate --format raw < init.sql
```
