# Apache Phoenix Docker 测试环境

用于 EasyShell Phoenix 专用协议接入的开发与真实数据库回归测试。

完整连接信息、启动验证与清理说明见 `docker.txt`。

- `Dockerfile`：基于 Eclipse Temurin 11，安装 HBase 2.6.0 单机模式、Phoenix 5.3.1 服务端与嵌入式客户端、Phoenix Query Server 6.0.0。
- `docker-compose.yml`：单容器运行 HBase + ZooKeeper + Phoenix Query Server，宿主机端口 `18765` 映射容器内 Avatica/Thin 端口 `8765`。
- `entrypoint.sh`：先启动 HBase 单机模式并等待 ZooKeeper / HMaster 就绪，再启动 Phoenix Query Server（PROTOBUF 序列化）；首次启动自动导入 `init.sql`。
- `init.sql`：初始化 `DEMO` schema、样例表、索引、视图、序列和样例数据。
- `hbase-site.xml`：启用 namespace 映射与系统表映射、关闭 WAL 索引异常中断，并固定 HMaster/HRegionServer Web 端口。

快速开始：

```bash
docker compose -f docker/phoenix/docker-compose.yml up -d --build
docker ps --filter name=easyshell-phoenix
```

连接参数：

- Thin URL：`jdbc:phoenix:thin:url=http://127.0.0.1:18765;serialization=PROTOBUF`
- 驱动类：`org.apache.phoenix.queryserver.client.Driver`
- 默认模式：`DEFAULT`；初始化后内置 `DEMO` schema（表 `OBJECT_TEST`、`COMPLEX_TYPES`，视图、索引及序列），用户也可自行 `CREATE SCHEMA`
- 驱动清单条目：`drivers.json` 中 `phoenix-jdbc`，Maven 坐标 `org.apache.phoenix:phoenix-queryserver-client:6.0.0`
