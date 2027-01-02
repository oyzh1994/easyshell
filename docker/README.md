# Docker
###### docker启动 windows
docker-compose -f .\文件名 up -d
###### docker启动 macos
docker compose -f 文件名 up -d
###### docker启动 linux
docker compose -f .\文件名 up -d
或
docker-compose -f .\文件名 up -d
###### docker构建镜像
docker build -t rlogin-server -f rlogin.dockerfile .
###### 数据库示例
- MySQL：`mysql/mysql.txt`（初始化脚本：`mysql/init.sql`）
- MariaDB：`mariadb/mariadb.txt`（初始化脚本：`mariadb/init.sql`）
- PostgreSQL：`postgresql/docker.txt`（测试对象初始化脚本：`postgresql/init.sql`）
- H2：`h2/README.md`（TCP Server、Web Console、测试对象初始化脚本：`h2/init.sql`）
- Oracle：`oracle/README.md`（Oracle 11g/23c、Service Name/SID/TNS、测试对象初始化脚本）
- SQL Server：`sqlserver/README.md`（SQL Server 2022、持久卷、Compose 与测试对象初始化脚本）
- DB2：`db2/README.md`（Db2 Community、测试对象与复杂类型初始化脚本）
- 达梦：`dameng/docker.txt`（初始化脚本：`dameng/init.sql`）
- 人大金仓 KingbaseES：`kingbase/docker.txt`（Compose：`kingbase/docker-compose.yml`，初始化脚本：`kingbase/init.sql`）
- openGauss：`opengauss/docker.txt`（Compose：`opengauss/docker-compose.yml`，初始化脚本：`opengauss/init.sql`）
- OceanBase CE：`oceanbase/docker.txt`（Compose：`oceanbase/docker-compose.yml`，初始化脚本：`oceanbase/init.sql`）
- PolarDB-X：`polardbx/docker.txt`（PolarDB-X 2.4 开源版，MySQL 协议，Compose：`polardbx/docker-compose.yml`，入口脚本：`polardbx/start.sh`，初始化脚本：`polardbx/init.sql`）
- TiDB：`tidb/docker.txt`（Compose：`tidb/docker-compose.yml`，MySQL 协议，初始化脚本：`tidb/init.sql`）
- Dolt：`dolt/docker.txt`（Compose：`dolt/docker-compose.yml`，MySQL 协议，初始化脚本：`dolt/init.sql`，主机端口 `13309`）
- ClickHouse：`clickhouse/docker.txt`（Compose：`clickhouse/docker-compose.yml`，HTTP/JDBC 端口 18123，初始化脚本：`clickhouse/init.sql`）
- InterSystems IRIS：`iris/README.md`（Compose：`iris/docker-compose.yml`，JDBC 端口 `11972`、Web 控制台 `15273`，初始密码 `password` 文件，初始化脚本：`iris/init.sql`）
- CrateDB：`cratedb/docker.txt`（Compose：`cratedb/docker-compose.yml`，PostgreSQL 线协议端口 `15436`，HTTP 端口 `14200`，初始化脚本：`cratedb/init.sql`）
- CockroachDB：`cockroachdb/docker.txt`（Compose：`cockroachdb/docker-compose.yml`，PostgreSQL 线协议端口 `26257`，DB Console 端口 `18080`，初始化脚本：`cockroachdb/init.sql`）
- QuestDB：`questdb/docker.txt`（Compose：`questdb/docker-compose.yml`，PostgreSQL 线协议端口 18812，初始化脚本：`questdb/init.sql`）
- InfluxDB：`influxdb/docker.txt`（Compose：`influxdb/docker-compose.yml`，服务端口映射 `18086->8086`，镜像 `influxdb:1.8`，初始化脚本：`influxdb/init.sql` + 行协议 `init.points`，EasyShell 通过 InfluxDB JDBC 驱动接入）
- Trino：`trino/docker.txt`（Compose：`trino/docker-compose.yml`，JDBC/HTTP 端口 18080，内置 memory/tpch catalog，初始化脚本：`trino/init.sql`）
- Apache Hive：`hive/docker.txt`（Compose：`hive/docker-compose.yml`，HiveServer2/JDBC 端口 10000，Web UI 10002，镜像 `apache/hive:4.0.1`，账号 `hive` 空密码，库 `default`，初始化脚本：`hive/init.sql`）
- TDengine：`tdengine/docker.txt`（Compose：`tdengine/docker-compose.yml`，镜像 `3.3.6.0`，WebSocket 端口 16041，初始化脚本：`tdengine/init.sql`）
- Apache Derby：`derby/docker.txt`（纯 Java 嵌入式，无容器，内存库 `jdbc:derby:memory:compat_it;create=true`，初始化脚本：`derby/init.sql`）
- Microsoft Access：`access/access.txt`（UCanAccess 纯 Java 驱动、单文件库、无容器，初始化脚本：`access/init.sql`）
- SQLite：`sqlite/sqlite.txt`（初始化脚本：`sqlite/init.sql`）
- DuckDB：`duckdb/duckdb.txt`（纯嵌入式单文件库、无容器，2.0.1 初始化脚本：`duckdb/init-2.0.1.sql`，最新脚本：`duckdb/init.sql`）
- MongoDB：`mongo/docker.txt`（复杂 BSON 初始化脚本：`mongo/complex-init.js`）
- Valkey：`valkey/README.md`（单节点、ACL、主从/哨兵、集群、TLS）
- Tendis：`tendis/README.md`（TendisPlus 单机，Compose：`tendis/docker-compose.yml`，端口 `16381`，密码 `123456`，样例数据：`tendis/sample-data.txt` + `tendis/seed.py`）
- Garnet：`garnet/README.md`（Microsoft Garnet 单机 2.2.15 / Redis 7.4.3 兼容，Compose：`garnet/docker-compose.yml`，端口 `16383`，密码 `123456`，16 DB，启用 Lua 与指标采样，样例数据：`garnet/sample-data.txt` + `garnet/seed.py`）
- KVRocks：`kvrocks/README.md`（Apache KVRocks 单机，Compose：`kvrocks/docker-compose.yml`，端口 `16382`，密码 `123456`，16 个 Redis 兼容库，样例数据：`kvrocks/sample-data.txt` + `kvrocks/seed.py`）
- Dragonfly：`dragonfly/README.md`（单节点、认证 default/123456、ACL，Compose：`dragonfly/docker-compose.yml`；无认证 16379 与认证 16381，需 `--proactor_threads=2`）
- IPMI：`ipmi/README.md`（OpenIPMI ipmi_sim 模拟 BMC，Compose：`ipmi/docker-compose.yml`，UDP 623；支持 RMCP+ 会话、传感器/SEL/FRU/机箱状态、电源控制与识别灯、SOL 串口控制台）
- etcd（v3 / v2）：`etcd/README.md`（etcd v3.5.17，Compose：`etcd/docker-compose.yml`；v3 无认证 2379 与认证 2381 root/123456，v2 无认证 23790 与认证 23792 root/123456）
- MQTT（v3.1 / 3.1.1 / 5.0）：`mqtt/README.md`（Eclipse Mosquitto 2，Compose：`mqtt/docker-compose.yml`；1883 匿名、1884 账号密码 easyshell/123456、8883 TLS 自签证书，v3 与 v5 共用同一组端口，开启 `$SYS` 指标）

###### 测试对象覆盖
各SQL初始化脚本均包含 `COMPLEX_TYPES` 复杂类型测试表（覆盖数值/字符/二进制/日期时间/JSON/XML 等字段，
以及虚拟列/生成列），并附带特殊字符、空串与 NULL 样例数据；同时提供表/函数/视图/触发器/过程/索引/序列/类型等示例对象。
方言不支持的对象按能力省略（如 SQLite 无过程/序列/事件/独立类型，MySQL/MariaDB 无原生序列/独立类型，
Oracle/SQL Server/达梦/DB2 无 MySQL 风格事件，Apache Hive 无外键/CHECK 强制约束、命名索引、触发器、函数/过程、序列/事件/独立类型，
其 `init.sql` 保留审计样例表 `trigger_target` 并额外覆盖 ORC/PARQUET/TEXTFILE 表、静态分区表与视图）。Microsoft Access 为单文件库，无 catalog/schema，其视图为保存的 SELECT 查询
（经 EasyShell 视图设计页写入 MSysQueries，UCanAccess 不支持 SQL `CREATE VIEW`），触发器/函数/过程/序列/事件/独立类型均省略；
`init.sql` 面向新建空库执行，重复初始化需删除 `.accdb` 文件或先删表（UCanAccess 的 `DROP TABLE IF EXISTS` 对已存在表清理不彻底）。
已有容器的数据卷不会自动重跑初始化脚本，需按各库说明手动执行以补齐新增对象。
KingbaseES / openGauss / OceanBase / TiDB / Dolt / ClickHouse / CrateDB / CockroachDB / QuestDB / InfluxDB / Trino / TDengine / Hive 的 compose 不挂载本地文件，`init.sql` 在容器就绪后经标准输入或 CLI 导入（见各自 `docker.txt`）。PolarDB-X 的 compose 通过 `polardbx/Dockerfile` 将 `start.sh`、`init.sql` 打入镜像，首次启动自动完成 GMS/CN 初始化并导入 `init.sql`（见 `polardbx/docker.txt`）。Apache Derby、SQLite、DuckDB 为嵌入式引擎，无容器。

所有初始化脚本均可重复执行（幂等）：MySQL/MariaDB、H2、SQLite、DuckDB、SQL Server、DB2、Oracle、Hive 采用先删除再重建的方式；
PostgreSQL、达梦采用 `IF NOT EXISTS` / `OR REPLACE` 与按业务键跳过重复数据的方式，避免清掉已有数据。
Microsoft Access 例外：`init.sql` 面向新建空库一次性初始化，重复执行需删除 `.accdb` 文件重建或先删表（见 `access/access.txt`）。
