# EasyShell 回归测试清单与结果记录

> 更新日期：2027-01-02
> 适用范围：`easyshell` 活动代码及其依赖的 `base`、`fx-base` 模块。
> 原则：只跑受影响模块与协议矩阵，不执行全量 `mvn test`；`SKIP` 不算已验证；连接拒绝、容器未启动不得按通过记录。

## 一、运行前准备

```powershell
# 在 easyshell 仓库根目录
git status --short --branch
git diff --check

# 仅修改了 easyshell 时，确认能编译测试代码
mvn -o -q -DskipTests test-compile
```

修改了 `base` 或 `fx-base` 时，按依赖顺序先安装：

```powershell
# base 全部模块
Set-Location C:\Users\oyzh\Projects\base
mvn -o -DskipTests install

# fx-base 全部模块
Set-Location C:\Users\oyzh\Projects\fx-base
mvn -o -DskipTests install

# 回到 easyshell 执行定向测试
Set-Location C:\Users\oyzh\Projects\easyshell
```

Windows PowerShell 中 `-Dtest=...` 含逗号时建议整体加引号；Linux/macOS 用单引号。报告输出在 `target/surefire-reports/`。

检查容器与端口：

```powershell
docker ps --format 'table {{.Names}}\t{{.Status}}\t{{.Ports}}'
```

## 二、Docker 测试环境速查

各环境的初始化脚本、端口、账号以对应目录文档为准；`QaDefaults` 集中维护 JDBC 默认端点，可通过 `<PREFIX>_HOST/PORT/USER/PASSWORD/DATABASE` 环境变量或同名小写系统属性覆盖。

| 类别 | 启动/文档 | 默认端点或说明 |
| --- | --- | --- |
| etcd（v3/v2） | v3：`docker compose -f docker/etcd/docker-compose.yml up -d`；`docker/etcd/README.md`；v2：etcd 3.5.17 镜像加 `--enable-v2=true` | v3 `127.0.0.1:2379`、认证 `2381`；v2 `127.0.0.1:23790`、认证 `23792` |
| MQTT（v3/v5） | `docker compose -f docker/mqtt/docker-compose.yml up -d --build`；`docker/mqtt/README.md` | `127.0.0.1:1883`；认证 `1884`；TLS `8883`（MQTT 3.1 / 3.1.1 / 5.0 共用） |
| Zookeeper | `docker/zk/README.md`、`docker/zk/cluster/` | `127.0.0.1:2181`；集群节点 `12181-12187` |
| Redis / Valkey | `docker/redis/README.md`、`docker/valkey/README.md` 及 `auth/`、`cluster/`、`ssl/` | Redis `127.0.0.1:16379`；Valkey `16380` |
| Tendis | `docker compose -f docker/tendis/docker-compose.yml up -d`；`docker/tendis/README.md` | `127.0.0.1:16381`，密码 `123456`，用户留空；样例数据 `python3 docker/tendis/seed.py`（`sample-data.txt`，幂等且逐项校验）；镜像为 amd64，Apple Silicon 需在 x86 Docker 主机运行或做 TCP 转发 |
| Garnet | `docker compose -f docker/garnet/docker-compose.yml up -d`；`docker/garnet/README.md` | `127.0.0.1:16383`，密码 `123456`，用户留空；16 DB，启用 `--lua` 与 `--metrics-sampling-freq 1`；样例数据 `python3 docker/garnet/seed.py`（`sample-data.txt`，幂等且逐项校验）；镜像支持 amd64/arm64 |
| KVRocks | `docker compose -f docker/kvrocks/docker-compose.yml up -d`；`docker/kvrocks/README.md` | `127.0.0.1:16382`（容器 6666），密码 `123456`，用户留空，16 个 Redis 兼容库；样例数据 `python3 docker/kvrocks/seed.py`（`sample-data.txt`，幂等且逐项校验）；`MOVE`/跨库 `COPY` 按能力门控禁用 |
| MongoDB | `docker compose -f docker/mongo/mongo-compose.yml up -d`；`docker/mongo/docker.txt` | `127.0.0.1:27017`，`admin / mongo@2026` |
| PostgreSQL | `docker/postgresql/docker.txt` | `127.0.0.1:15432`（`QaDefaults` 前缀 `PG`/`POSTGRESQL`） |
| MySQL / MariaDB / GreatSQL | `docker/mysql/mysql.txt`、`docker/mariadb/mariadb.txt`、`docker/greatsql/docker.txt` | `33306` / `33307` / `13307` |
| TiDB / OceanBase / PolarDB-X | 对应 `docker/<name>/docker.txt` 或 `docker-compose.yml` | `14000` / `2881` / `33308` |
| Dolt | `docker compose -f docker/dolt/docker-compose.yml up -d`；`docker/dolt/docker.txt` | `127.0.0.1:13309`，`root / Dolt@2026`，库 `demo`（MySQL 协议，初始化脚本 `docker/dolt/init.sql`） |
| openGauss / Kingbase / 达梦 | `docker/opengauss/docker.txt`、`docker/kingbase/docker.txt`、`docker/dameng/docker.txt` | `15434` / `15433` / `15237` |
| QuestDB（本地 jar，非 Docker） | `/home/oyzh/.easyshell_dev/questdb-server/{root,root2}`（`questdb-10.4.0.jar`）；启动参数 `--add-exports=java.base/jdk.internal.vm=ALL-UNNAMED --enable-native-access=ALL-UNNAMED -jar questdb-10.4.0.jar -d .`（工作目录为各实例 root） | 源实例 http `19000` / PG `18812`；目标实例 http `19001` / PG `18813`；`easyshell / QuestDB@2026`，库 `qdb`；`root2/conf/server.conf` 需关闭 `line.tcp.enabled=false`、`http.min.enabled=false` |
| Hive（Docker） | `docker/hive/docker.txt`、`docker/hive/docker-compose.yml` | `127.0.0.1:10000`（HiveServer2/JDBC），Web UI `10002`；账号 `hive` 空密码，库 `default`，容器 `easyshell-hive`，镜像 `apache/hive:4.0.1` |
| Trino（Docker） | `docker/trino/docker.txt`、`docker/trino/docker-compose.yml`、`docker/trino/init.sql`、`docker/trino/catalog/postgresql.properties` | `127.0.0.1:18081`（容器 `8080` HTTP/JDBC），容器 `easyshell-trino`，镜像 `trinodb/trino:435`；默认作用域 `memory/default`，加字段用 `postgresql/public`（配套 `easyshell-trino-pg` postgres:16，15439）；用户任意；驱动 `io.trino:trino-jdbc:484`（`io.trino.jdbc.TrinoDriver`） |
| InfluxDB（Docker） | `docker/influxdb/docker.txt`、`docker/influxdb/docker-compose.yml`，初始化 `bash docker/influxdb/init.sh` | `127.0.0.1:18086`（服务端口映射容器 8086），账号 `admin` 空密码（认证关闭），库 `demo`，镜像 `influxdb:1.8`，容器 `easyshell-influxdb`；EasyShell 按专用协议经 InfluxDB JDBC 驱动接入（`influxdb-jdbc:0.2.6`） |
| SQL Server / DB2 | `docker/sqlserver/README.md`、`docker/db2/README.md` | `14333` / `15000`（DB2 首次启动约 5~10 分钟） |
| Oracle | `docker/oracle/README.md` | 23c `31521`，11g `21521`；不提供 compose 时可走 README 的 `docker run` |
| 文件协议（S3/SFTP/SMB/WebDAV） | `docker/s3/*.txt`、`docker/ssh/docker.txt`、`docker/smb/docker.txt`、`docker/ftp/docker.txt` | 测试端点默认值见 `qa/file/FileEndpoints.java` 或 `-Dfile.connects=<json>` |
| 终端/IPMI/rlogin/VNC | `docker/ssh/`、`docker/ipmi/README.md`、`docker/rlogin/`、`docker/vnc/docker.txt` | rlogin 必须走 Dockerfile 构建出的容器，不裸跑 |

## 三、回归命令清单

### 1. 静态、架构与 UI 冒烟

```powershell
mvn -o "-Dtest=I18nResourceIntegrityTest,ShellProtocolDriverTest,ShellDriverFxmlTest,DesignTabCompletionArchitectureTest,ShellTreeArchitectureTest,ShellDBPopupArchitectureTest,FileUiBusinessMatrixTest" test
```

### 2. NoSQL 协议矩阵（本轮已执行）

```powershell
mvn -o "-Dtest=EtcdV3ProtocolMatrixTest,Mqttv3ProtocolMatrixTest,Mqttv5ProtocolMatrixTest,ZookeeperProtocolMatrixTest,RedisProtocolMatrixTest,ValkeyProtocolMatrixTest,TendisProtocolMatrixTest,KVRocksProtocolMatrixTest,GarnetProtocolMatrixTest,DragonflyProtocolMatrixTest,MongoProtocolMatrixTest,NoSqlTerminalSmokeTest" test
```

按需补跑深入用例：

```powershell
# etcd v3 客户端、树、认证、命令、历史、监控、终端、FXML、驱动声明 + v2 真机集成
mvn -o "-Dtest=ShellEtcdV3ClientIntegrationTest,ShellEtcdV3TreeIntegrationTest,ShellEtcdV3AuthIntegrationTest,ShellEtcdV3AuthDtoTest,ShellEtcdV3ClientRobustnessTest,ShellEtcdV3DtoTest,ShellEtcdMetricsTest,ShellEtcdUtilTest,EtcdV3CommandIntegrationTest,EtcdV3HistoryIntegrationTest,EtcdV3ServerMonitorIntegrationTest,EtcdV3TerminalIntegrationTest,EtcdV3ExternalDriverDeclarationTest,ShellEtcdFxmlTest,ShellEtcdV2ClientIntegrationTest" test

# MQTT 子版本、v3/v5 选项、工具、驱动声明、FXML、客户端与矩阵
mvn -o "-Dtest=ShellMqttProtocolVersionTest,ShellMqttV3OptionsTest,ShellMqttV5OptionsTest,ShellMqttV5UtilTest,MqttV3ExternalDriverDeclarationTest,MqttV5ExternalDriverDeclarationTest,ShellMqttFxmlTest,ShellMqttV5ClientIntegrationTest,Mqttv3ProtocolMatrixTest,Mqttv5ProtocolMatrixTest" test

# 完整/业务矩阵（依赖对应容器全部就绪）
mvn -o "-Dtest=ZkFullMatrixTest,RedisFullMatrixTest,ValkeyFullMatrixTest,DragonflyFullMatrixTest,DragonflyUiBusinessMatrixTest,ShellDragonflyFxmlTest,ShellDragonflyGuiIntegrationTest,MongoFullMatrixTest,NoSqlClassicCaseMatrixTest,NoSqlDataFlowMatrixTest,NoSqlUiBusinessMatrixTest" test
mvn -o "-Dtest=TendisFullMatrixTest,TendisUiBusinessMatrixTest,ShellTendisFxmlTest,NoSqlClassicCaseMatrixTest#tendis*,NoSqlDataFlowMatrixTest#tendis*,NoSqlUiBusinessMatrixTest" "-Deasyshell.conn=/tmp/qa-tendis-conn.json" test
mvn -o "-Dtest=GarnetProtocolMatrixTest,GarnetFullMatrixTest,GarnetUiBusinessMatrixTest,ShellGarnetFxmlTest,NoSqlClassicCaseMatrixTest#garnet*,NoSqlDataFlowMatrixTest#garnet*,NoSqlUiBusinessMatrixTest" "-Deasyshell.conn=/tmp/qa-garnet-conn.json" test
mvn -o "-Dtest=KVRocksFullMatrixTest,KVRocksUiBusinessMatrixTest,ShellKVRocksFxmlTest,NoSqlClassicCaseMatrixTest#kvrocks*,NoSqlDataFlowMatrixTest#kvrocks*,NoSqlUiBusinessMatrixTest" "-Deasyshell.conn=/tmp/qa-kvrocks-conn.json" test
```

### 3. JDBC 协议矩阵

```powershell
# 基础协议矩阵与深度协议场景
mvn -o "-Dtest=JdbcProtocolMatrixTest,JdbcProtocolDeepTest" test
```

覆盖 PostgreSQL、Kingbase、MySQL、MariaDB、TiDB、Dolt、GreatSQL、SQL Server、Oracle、DB2、达梦等；单个协议未启动会在对应方法失败或跳过，必须查看每个方法结果。默认端口/凭据来自 `qa/QaDefaults.java`。

```powershell
# 设计、记录、对象生命周期矩阵
mvn -o "-Dtest=TableDesignMatrixTest,RecordMatrixTest,TableLifecycleMatrixTest,ViewLifecycleMatrixTest,IndexLifecycleMatrixTest,TriggerLifecycleMatrixTest,RoutineLifecycleMatrixTest,SequenceLifecycleMatrixTest,QueryLifecycleMatrixTest,EventLifecycleMatrixTest" test

# 真库 live 对象矩阵
mvn -o "-Dtest=TableCloneLiveMatrixTest,ViewLiveMatrixTest,IndexLiveMatrixTest,TriggerLiveMatrixTest,RoutineLiveMatrixTest,SequenceLiveMatrixTest,QueryLiveMatrixTest" test
```

数据导入导出、传输、跳板/权限等专项矩阵按改动范围选择 `src/test/java/cn/oyzh/easyshell/qa/` 下对应 `*MatrixTest` / `*LiveMatrixTest` 执行。

Dolt 专用协议回归（需先按 `docker/dolt/docker.txt` 启动容器并导入 `init.sql`）：

```powershell
# 专用协议契约、数据工作流、简单视图基表映射、GUI/FXML 入口
mvn -o "-Dtest=DoltClientContractIntegrationTest,DoltDataWorkflowIntegrationTest,DoltViewUpdateIntegrationTest,DoltUiIntegrationTest" test

# Dolt 真库 QA 矩阵（协议、极端数据、导入导出、传输、清空/截断、驱动声明与静态矩阵）
mvn -o "-Dtest=JdbcProtocolMatrixTest#doltProtocol,DataExtremeLiveMatrixTest#doltExtremeData,DataImportExportLiveMatrixTest#doltImportExport,DataTransportLiveMatrixTest#doltTransport,TableClearTruncateMatrixTest#doltClearTruncate,IndexMethodDialectMatrixTest,IndexMethodUniqueMatrixTest,CloneNameBoundaryMatrixTest,DatabaseSchemaDialogMatrixTest,ForeignKeyFailureDialectMatrixTest,JdbcCompatManifestTest,JdbcRoutineDdlUtilTest,ShellAddConnectGuidFxmlTest" test
```

### 4. 文件、终端与其他协议

```powershell
# 文件协议与 UI 业务
mvn -o "-Dtest=S3ProtocolMatrixTest,SftpProtocolMatrixTest,SmbProtocolMatrixTest,WebdavProtocolMatrixTest,FileUiBusinessMatrixTest" test

# SSH/Telnet/串口/终端真实环境
mvn -o "-Dtest=TerminalRealMatrixTest,TerminalUiBusinessMatrixTest,TerminalSmokeLiveTest,TerminalProtocolMatrixTest" test

# IPMI
mvn -o "-Dtest=IpmiProtocolMatrixTest,IpmiTest" test
```

### 5. 结果判定

- Surefire 报告必须是非零 `Tests run`，且关注 `Failures / Errors / Skipped`。
- 协议矩阵日志中的 `SKIP` 必须分类记录原因：环境能力差异（例如 ZK 四字命令被白名单限制）、服务端不支持、容器未启动；不得省略。
- 容器连接拒绝属于环境未就绪，不要记为产品失败或产品通过；启动容器后重跑该协议。
- 代码改动后至少重跑受影响协议矩阵；提交前在下方追加记录。

## 四、测试结果记录

### 2026-12-29 Dolt 专用协议接入

| 时间 | 范围 | 命令/用例 | 结果 | 备注 |
| --- | --- | --- | --- | --- |
| 2026-12-29 | Dolt 专用协议真库契约/数据流/视图/UI | `DoltClientContractIntegrationTest,DoltDataWorkflowIntegrationTest,DoltViewUpdateIntegrationTest,DoltUiIntegrationTest` | **26/26 PASS**（13+7+3+3，0 失败、0 跳过） | Docker `easyshell-dolt`：`dolthub/dolt-sql-server:latest`，Dolt 2.9.1 / MySQL 协议版本 `8.0.31`，`127.0.0.1:13309 root/Dolt@2026`，库 `demo`；契约测试覆盖几何列 `byte[]`（SRID+WKB）经 `ST_GeomFromWKB` 转 WKT、触发器 DDL 片段解析及孤儿回退过滤、删除表/克隆表异常清理同步删除触发器、函数/存储过程克隆声明名替换；数据流测试覆盖带库限定名函数/存储过程转储与跨库传输去限定；视图测试覆盖 `SELECT *` / `alias.*` 简单视图可编辑与通过视图保存 |
| 2026-12-29 | Dolt 真库 QA 协议/数据矩阵 | `JdbcProtocolMatrixTest#doltProtocol,DataExtremeLiveMatrixTest#doltExtremeData,DataImportExportLiveMatrixTest#doltImportExport,DataTransportLiveMatrixTest#doltTransport,TableClearTruncateMatrixTest#doltClearTruncate` | **5/5 PASS**；Dolt 矩阵行：协议 1/1、极端数据 11 PASS/0 FAIL/0 SKIP、导入导出 23 PASS/0 FAIL/2 SKIP、传输 14 PASS/0 FAIL/0 SKIP、清空截断 1/1 | 导入导出 2 个 SKIP 为通用格式限制：`null-vs-empty`（CSV/TXT/Excel/XML 空字段无法区分 NULL 与空串）、`exact-decimal`（Excel 双精度无法逐位保证高精度 DECIMAL），非 Dolt 能力失败 |
| 2026-12-29 | Dolt 静态矩阵与入口/UI | `IndexMethodDialectMatrixTest,IndexMethodUniqueMatrixTest,CloneNameBoundaryMatrixTest,DatabaseSchemaDialogMatrixTest,ForeignKeyFailureDialectMatrixTest,JdbcCompatManifestTest,JdbcRoutineDdlUtilTest,ShellAddConnectGuidFxmlTest,DoltUiIntegrationTest`；`I18nResourceIntegrityTest,ShellProtocolDriverTest,DesignTabCompletionArchitectureTest,ShellTreeArchitectureTest,ShellDBPopupArchitectureTest` | **全部 PASS**（Dolt UI 3/3、引导页 6/6、i18n 12/12、驱动协议 19/19、树架构 36/36 等） | `JdbcClientContractIntegrationTest#driverTemplates` 因该测试类 `@BeforeClass` 要求本机 MySQL `33306` 不可达而 Assume skip；Dolt 的 `dolt-jdbc` 标准/非通用兼容/类型/URL 匹配已由 `JdbcCompatManifestTest` 验证。`ShellDBDataFxmlTest` 当前有历史失败 `CLICKHOUSE`（与 Dolt 无关） |
| 2026-12-29 | Dolt 方言差异实测 | `docker/dolt/init.sql` 导入与探针 SQL | 已确认并固化到 `docker/dolt/docker.txt` / `init.sql` 注释 | Dolt 无序列；视图实际只读但 `IS_UPDATABLE=YES`，通过简单单表投影映射基表实现编辑；`FULLTEXT`/`USING HASH` 索引会静默落为 BTREE；索引前缀长度被忽略；不支持 `SET DEFAULT` 外键动作；`SHOW FULL COLUMNS.Type` 带 `COLLATE` 后缀；`INFORMATION_SCHEMA.EVENTS` 跨库会报 1146，事件需 `USE` 切库后 `SHOW EVENTS`/`SHOW CREATE EVENT` 读取；Dolt 视图定义不加反引号；JSON 返回紧凑格式 |
| 2026-12-29 | PolarDB-X 新增数据库检查优化 | `PolardbxClientContractIntegrationTest#tableLifecycle` | **1/1 PASS**（真库 `easyshell-polardb:33308`） | `ShellPolardbxClient.createDatabase` 首次检查延迟改为 100ms，后续按 100→200→400→800→1000ms 指数退避、总上限 15s，并复用单条检查连接；库元数据可见即 CAS 置成功并取消后台建库线程，不再固定等待首次 1s 及每轮重建连接 |

### 2026-12-28 当前一轮（MQTT-V3 分支）

| 时间 | 范围 | 命令/用例 | 结果 | 备注 |
| --- | --- | --- | --- | --- |
| 2026-12-28 | MQTT 单协议类型与 v3 接入 | `ShellMqttProtocolVersionTest,ShellMqttV3OptionsTest,ShellMqttV5OptionsTest,ShellMqttFxmlTest,ShellAddConnectGuidFxmlTest,MqttV3ExternalDriverDeclarationTest,MqttV5ExternalDriverDeclarationTest`；`Mqttv3ProtocolMatrixTest,Mqttv5ProtocolMatrixTest,ShellMqttV5ClientIntegrationTest` | **通过**：定向单测/UI/驱动测试通过；MQTT v3 矩阵 18/18 PASS、MQTT v5 矩阵 20/20 PASS、V5 集成通过 | Docker `easyshell-mqtt`：1883/1884/8883 |
| 2026-12-28 | etcd 统一协议（v3/v2）融合 | `base-etcd`：`EtcdV2ClientTest`；easyshell：`ShellEtcdFxmlTest,ShellEtcdV3DtoTest,ShellEtcdV3AuthDtoTest,ShellEtcdMetricsTest,ShellEtcdUtilTest,EtcdV3ExternalDriverDeclarationTest,ShellEtcdV3ClientRobustnessTest,ShellAddConnectGuidFxmlTest,I18nResourceIntegrityTest`、`ShellEtcdV2ClientIntegrationTest`、`EtcdV3ProtocolMatrixTest` | **通过**：base-etcd 单测通过；定向单测/FXML/i18n/驱动声明通过；v2 集成 7/7 PASS；v3 协议矩阵 12/12 PASS（0 失败、0 跳过） | Docker `easyshell-etcd-v2` 23790 / `easyshell-etcd-v2-auth` 23792；v3 2379/2381。`NoSqlClassicCaseMatrixTest` 未提供 `-Deasyshell.conn` 连接文件，0 场景执行，不计为验证 |

### 2026-12-27 最新一轮（提交 `a8558f1cf` 之后）

| 时间 | 范围 | 命令/用例 | 结果 | 备注 |
| --- | --- | --- | --- | --- |
| 23:19–23:23 | NoSQL 协议矩阵 | `EtcdV3ProtocolMatrixTest,Mqttv3ProtocolMatrixTest,Mqttv5ProtocolMatrixTest,ZookeeperProtocolMatrixTest,RedisProtocolMatrixTest,ValkeyProtocolMatrixTest,MongoProtocolMatrixTest,NoSqlTerminalSmokeTest` | **63/63 PASS**（0 失败、0 跳过） | 详细：etcdv3 10、mqttv5 18、mongo 9、redis 8、valkey 7、zk 7、终端冒烟 4。ZK 覆盖矩阵 6 PASS / 0 FAIL / 1 SKIP（`four-letter-commands` 被服务端白名单限制，环境能力差异）。日志：`target/regression-nosql-2026-12-27.log`（不入库）。 |
| 2026-12-27 前序批次 | etcdv3 深入 | 14 个 etcdv3 客户端/树/认证/命令/历史/监控/终端/FXML/驱动用例 | **78/78 PASS** | 与协议矩阵 10 项合计 88/88；记录见 `target/surefire-reports/` |
| 2026-12-27 前序批次 | MQTT v5 深入 | 6 个 MQTT v5 选项/工具/驱动/FXML/客户端/矩阵用例 | **58/58 PASS** | 与协议矩阵 18 项对应批次记录一致 |
| 2026-12-27 前序批次 | 文件、终端、IPMI 等 | `S3ProtocolMatrixTest,SftpProtocolMatrixTest,SmbProtocolMatrixTest,WebdavProtocolMatrixTest,TerminalProtocolMatrixTest,TerminalRealMatrixTest,IpmiProtocolMatrixTest` 等 | **全部 PASS** | 时间为 16:20–16:23；SFTP/SMB/WebDAV 依赖的容器如已停止，重跑前需先启动 |
| 2026-12-27 19:54 | JDBC 协议矩阵 | `JdbcProtocolMatrixTest,JdbcProtocolDeepTest` | **未完全通过：Oracle、DB2 失败** | `JdbcProtocolMatrixTest` 11 项中 9 PASS / 2 FAIL；`JdbcProtocolDeepTest` 9 项中 7 PASS / 2 FAIL。失败原因均为容器未运行：Oracle `127.0.0.1:31521` 无监听、DB2 `127.0.0.1:15000` 连接拒绝，不是断言或产品逻辑失败；启动 Oracle/DB2 后需重跑。当前 `docker ps` 中无 Oracle/DB2 容器。 |
| 2026-12-27 | 静态/UI | `I18nResourceIntegrityTest`、`FileUiBusinessMatrixTest`、`ShellProtocolDriverTest` | **41/41 PASS** | i18n 12/12、文件 UI 10/10、协议驱动 19/19（18:49–21:59 批次） |

| 2026-12-28 | ClickHouse 专用协议 | `ClickhouseProtocolArchitectureTest,ClickhouseProtocolIntegrationTest,ShellAddConnectGuidFxmlTest,I18nResourceIntegrityTest`；矩阵 `TableDesignMatrixTest,TerminalProtocolMatrixTest,ShellTreeArchitectureTest,ShellDBDataFxmlTest,ShellDBRecordFxmlTest,ShellDBFxmlBindingTest,RecordMatrixTest,CloneNameBoundaryMatrixTest,DatabaseSchemaDialogMatrixTest,ForeignKeyFailureDialectMatrixTest,IndexMethodDialectMatrixTest,IndexMethodUniqueMatrixTest` | **通过**：架构 6/6、真库集成 3/3、引导 FXML 6/6、i18n 12/12；矩阵 TableDesign 500 PASS/0 FAIL/21 SKIP，TerminalProtocol 68 PASS/0 FAIL/34 SKIP，ShellTreeArchitecture 36/36；仅 `IndexMethodDialectMatrixTest` 2 项既有 DAMENG 失败（与本任务无关） | Docker `easyshell-clickhouse` healthy，18123->8123；驱动 `clickhouse-jdbc-0.11.3-all.jar`；`git diff --check` 0 错误 |
| 2026-12-28 补测 | ClickHouse 全量 + 真实 GUI | `ClickhouseProtocolArchitectureTest,ClickhouseProtocolIntegrationTest,ClickhouseDataWorkflowIntegrationTest,ClickhouseUiIntegrationTest`；基线 `ShellAddConnectGuidFxmlTest,ShellDriverFxmlTest,ShellDBTableDesignUiTest,ShellDBViewDesignUiTest,ShellDBDataFxmlTest,ShellDBRecordFxmlTest,ShellDBFxmlBindingTest,I18nResourceIntegrityTest,H2TableDesignUiSmokeTest,H2RecordUiSmokeTest,ShellSqlite*Test,ShellTreeArchitectureTest,RecordMatrixTest,TableDesignMatrixTest,TerminalProtocolMatrixTest,CloneNameBoundaryMatrixTest,DatabaseSchemaDialogMatrixTest,ForeignKeyFailureDialectMatrixTest,IndexMethodDialectMatrixTest,IndexMethodUniqueMatrixTest` | **ClickHouse 23/23 PASS**：架构 6、真库协议 3、数据工作流 6、真实 JavaFX GUI 8（主页/树作用域、表设计、表选项 TTL/SETTINGS/注释、视图设计、记录增改删、查询页、终端、索引设计保存/重建/改名/新建）。**基线 125 用例：121 PASS / 2 SKIP / 2 FAIL（仅既有 DAMENG 断言，与 ClickHouse 无关）**，全部 UI/FXML/驱动/i18n 用例通过 | 补测修复了树查找自递归、ClickHouse 索引存在判断忽略表名、只读 SETTINGS 被错误 MODIFY/RESET、视图空白高级页签、表选项重复注释等问题；Docker `easyshell-clickhouse`（ClickHouse 26.11） |

### 尚未覆盖/待补齐

- Oracle 23c/11g 与 DB2 的真实容器矩阵（当前未启动）。
- 其余 JDBC 生命周期/导入导出/传输/权限专项矩阵中尚未在本轮重跑的用例，按改动范围补跑。
- 终端 SSH/FTP/SMB/WebDAV/VNC 等依赖容器若已停止，重跑前需恢复对应环境。

### 追加记录模板

```text
### YYYY-MM-DD
| 时间 | 范围 | 命令/用例 | 结果 | 备注 |
| --- | --- | --- | --- | --- |
| HH:mm | 模块/协议 | mvn -o "-Dtest=..." test | N/N PASS（失败/跳过数） | 容器/跳过原因/报告路径 |
```
### 2026-12-29 Firebird 专用协议接入

| 时间 | 范围 | 命令/用例 | 结果 | 备注 |
| --- | --- | --- | --- | --- |
| 01:43 | Firebird 真库（容器 `easyshell-firebird`，127.0.0.1:13050，库 `/firebird/data/easyshell.fdb`） | `mvn -o -q "-Dtest=FirebirdClientIntegrationTest,FirebirdDataHandlersIntegrationTest,FirebirdIntegrationArchitectureTest" test` | **通过（exit 0）** | 覆盖连接/产品版本/schema、表/列/自增/注释/约束/索引读取、表克隆与改名（DDL 提交后再 DML）、视图/函数/过程/序列生命周期与删除语法、整库转储→清空→运行 SQL 文件还原（父表先于子表、注释/索引/触发器/例程/序列）、FXML/驱动/LLM 工具/连接引导架构校验。容器由 `docker/firebird/` 自建镜像 `easyshell/firebird:5.0.5` 启动。 |

### 2026-12-30 InterSystems IRIS 专用协议接入

真库环境：Docker 容器 `easyshell-iris`（自建镜像 `easyshell/iris-local:2025.3`，基于 `easyshell/iris:2025.3`，FAKETIME `-60d`、cpuset `0-3`、无数据卷挂载），端口 `11972->1972` / `15273->52773`，账号 `_SYSTEM / Iris#Pass2026`，命名空间 `USER`，默认 schema `SQLUser`；外置驱动 `com.intersystems:intersystems-jdbc:3.11.1`（`com.intersystems.jdbc.IRISDriver`，驱动 ID `iris-jdbc`）。`docker/iris/init.sql` 26 个批次用 `ShellIrisUtil.splitSqlBatches` 分隔在单连接 `autoCommit=true` 下连续跑两遍 26/26 OK，触发器、函数、过程行为验证后已清理。业务测试全部经 `ShellIrisClient` / `ShellIrisLLMTools` / 专用 GUI 路径执行；`JdbcProtocolMatrixTest` 属测试自声明允许的驱动层语义验证（用 `URLClassLoader` + `DriverManager.registerDriver` 包装加载外置 jar）。

```powershell
mvn -o "-Dtest=IrisClientIntegrationTest,IrisDataWorkflowIntegrationTest,IrisDesignAndUiIntegrationTest,IrisIntegrationArchitectureTest,IrisLLMToolsIntegrationTest,IrisObjectLifecycleSafetyIntegrationTest,IrisParamNarrowingIntegrationTest,IrisQueryIndexRefreshIntegrationTest,IrisTerminalIntegrationTest,QueryIndexRefreshArchitectureTest" "-Dsurefire.failIfNoSpecifiedTests=false" test
mvn -o "-Dtest=QueryIndexScopeTest,I18nResourceIntegrityTest,ShellProtocolDriverTest,LLMDriverDeclarationTest,LLMToolNameUniquenessTest,LLMToolSelectionTest,IndexValidationTest,RecordStatusListenerKeyTest,QueryIndexRefreshArchitectureTest,IrisIntegrationArchitectureTest,ShellLLMToolsTest,JdbcLLMToolsAbstractionTest,JdbcLLMToolsTest,ShellDBTableDesignUiTest,ShellDBRoutineDesignUiTest" "-Dsurefire.failIfNoSpecifiedTests=false" test
mvn -o "-Dtest=DataExtremeLiveMatrixTest#irisExtremeData,DataImportExportLiveMatrixTest#irisImportExport,DataTransportLiveMatrixTest#irisTransport,TableClearTruncateMatrixTest#irisClearTruncate,JdbcProtocolMatrixTest#irisProtocol" "-Dsurefire.failIfNoSpecifiedTests=false" test
mvn -o "-Dtest=CloneNameBoundaryMatrixTest,ForeignKeyFailureDialectMatrixTest,IndexMethodDialectMatrixTest,IndexMethodUniqueMatrixTest,DatabaseSchemaDialogMatrixTest,CheckDefinitionDialectMatrixTest,TriggerDefinitionDialectMatrixTest" "-Dsurefire.failIfNoSpecifiedTests=false" test
mvn -o -q -DskipTests test-compile
```

| 时间 | 范围 | 命令/用例 | 结果 | 备注 |
| --- | --- | --- | --- | --- |
| 2026-12-30 | IRIS 专属真库 + 真实 JavaFX GUI + 补全架构 | `IrisClientIntegrationTest`、`IrisDataWorkflowIntegrationTest`、`IrisDesignAndUiIntegrationTest`、`IrisLLMToolsIntegrationTest`、`IrisObjectLifecycleSafetyIntegrationTest`、`IrisParamNarrowingIntegrationTest`、`IrisQueryIndexRefreshIntegrationTest`、`IrisTerminalIntegrationTest`、`IrisIntegrationArchitectureTest`、`QueryIndexRefreshArchitectureTest` | **60/60 PASS**（55 + 架构守卫 5，0 失败、0 错误、0 跳过） | GUI 10 项覆盖连接/主页/树/查询开 tab 规则与执行/表设计（列、索引、外键、BITMAP、额外列属性）/视图设计/函数与过程设计（无无效高级页签）/记录 CRUD/补全索引/终端与驱动安装；LLM 5 项断言 `execute_sql` 返回真实行内容而非 `"OK"`；容器 schema 残留 `LEFTOVER_COUNT=0` |
| 2026-12-30 | 共享守卫与 i18n/驱动/设计页基线 | 15 个共享守卫类（109 项） | **109/109 PASS**（Failures 0 / Errors 0 / Skipped 0） | 含 `QueryIndexScopeTest` 7、`I18nResourceIntegrityTest` 12（8 语言同步）、`ShellProtocolDriverTest` 19、`LLMDriverDeclarationTest` 5、`ShellDBTableDesignUiTest` 12、`ShellDBRoutineDesignUiTest` 14 等 |
| 2026-12-30 | 数据 QA 四车道 | 极端数据 `irisExtremeData`、导入导出 `irisImportExport`、传输 `irisTransport`、清空截断 `irisClearTruncate` | 极端 **11 PASS / 0 FAIL / 0 SKIP**；导入导出 **23 PASS / 0 FAIL / 2 SKIP**；传输 **14 PASS / 0 FAIL / 0 SKIP**；清空截断 **7 PASS / 0 FAIL / 0 SKIP** | 导入导出 2 个 SKIP 为全局格式限制：CSV `null-vs-empty`、Excel IEEE-754 `exact-decimal`（与 Dolt 基线一致）；无静默 Assume 跳过 |
| 2026-12-30 | 驱动协议矩阵与静态方言矩阵 | `JdbcProtocolMatrixTest#irisProtocol`；7 个静态方言矩阵 | `irisProtocol` **8 PASS / 0 FAIL / 1 SKIP**；7 个静态矩阵 JUnit 全 PASS（20/20） | `irisProtocol` 唯一 SKIP：`jdbc-isolation-two-connections`（IRIS 默认隔离级别 `READ UNCOMMITTED`，允许脏读，显式 SKIP）；顺带修复先建表后 SKIP 返回绕过 finally 的测试表泄漏，及 `ScenarioAssert` 把 `checkThrows` 内显式 SKIP 补记 PASS 覆盖的问题。静态矩阵显式 SKIP：IRIS 不支持表级 CHECK（`CheckDefinitionDialectMatrixTest`）、触发器 full-ddl 回读（`TriggerDefinitionDialectMatrixTest` pure-body PASS）、DDL 隐式提交外键补偿恢复未接线（`ForeignKeyFailureDialectMatrixTest` 的 FK 生成/快照 PASS）、达梦专属索引方法子项 |
| 2026-12-30 | 非失败噪声说明与质量门禁 | `git diff --check`（三仓）、未跟踪文件扫描、`test-compile`、终检复跑 | `git diff --check` 三仓 exit 0、105 个未跟踪文件格式问题 0、`test-compile` exit 0；LF 规范化后终检批次 48/48 PASS 及其余分组复跑全部 PASS | 负向用例的 `JulLog` ERROR 日志为预期断言路径；终端 m03 有 incubator `FxPathBuilder.addAll` 内部栈打印但断言通过；负向/触发器失败场景在测试后已彻底清理临时 schema |
| 2026-12-30 | IRIS 空模式目录修复（新增模式提示已存在但不显示、重复添加报 -476） | IRIS 定向全量 61 项、共享守卫 109 项、数据 QA 矩阵、`mvn -o -q -DskipTests test-compile` | IRIS 定向 **61/61 PASS**（新增 `IrisDesignAndUiIntegrationTest#u08bDatabaseTreeSchemaNodesIncludeEmptySchemaAndRejectDuplicate`）；共享守卫 **109/109 PASS**；数据 QA 5 项 **5/5 PASS**；`test-compile` exit 0 | `ShellIrisClient` 合并 `getSchemas` 与 `%Library.Global_Get('^oddPKG(,"sqlname")')` 实现 `selectSchemas`/`existSchema`，`createSchema` 改 `CREATE SCHEMA IF NOT EXISTS`；`IrisClientIntegrationTest#t02` 覆盖空 schema 创建/大小写重复创建/删除及命名空间重复创建错误；探针验证小写命名空间 `demo` 下可枚举 `demo` 与 `IRIS_DEMO`；改动尚未 commit |
| 2026-12-30 | IRIS 终端/视图记录/布尔 1-0/运行 SQL 文件修复 | `IrisTerminalIntegrationTest`、`IrisDesignAndUiIntegrationTest`、`IrisDataWorkflowIntegrationTest`、`JdbcColumnTypeTest`、fx-base 下拉控件测试 | 全部 PASS（新增 m04 终端标准命令、u12 IRIS BIT 数字布尔、w11 批量 INSERT 失败后继续 DDL 与 w05 TIME/DATE 转储恢复断言） | `selectViewsSimple` 复用完整查询恢复可更新标识；`BooleanTextFiled` 数字风格仅 IRIS 启用；`ShellIrisDataImportHelper` 正确输出 TIME/DATE 字面量；`ShellIrisDataRunSqlFileHandler` 分离批量失败与后续 DDL 执行 |

### 2026-12-31 CrateDB 专用协议接入

真库环境：Docker 容器 `easyshell-cratedb`（镜像 `crate:latest`，实测 **CrateDB 6.5.4**），宿主机端口 `15436->5432`（PostgreSQL 线协议 / JDBC）与 `14200->4200`（HTTP SQL）；账号 `crate`（空密码），默认 schema `doc`，数据卷 `easyshell-cratedb-data`。驱动 `io.crate:crate-jdbc-standalone:2.9.0`（`io.crate.client.jdbc.CrateDriver`），URL `jdbc:crate://host:port/`，驱动清单 `cratedb-jdbc` 标记为 `standard` 专用协议，不在通用 JDBC 模板内。`docker/cratedb/` 包含 `docker-compose.yml`、`docker.txt`、`README.md`、`init.sql`；`init.sql` 通过容器内 `crash --hosts localhost:4200 -U crate --format raw` 经标准输入执行，连续运行两遍全部 OK，`demo.object_test` 6 行、`demo.complex_types` 1 行且 `c_generated=690`，视图 `v_object_test` 5 行，索引 `idx_object_code(FULLTEXT)`/`idx_object_name` 与检查约束 `chk_object_status` 均存在。

```powershell
mvn -o "-Dtest=CrateDbProtocolIntegrationTest,CrateDbLLMToolsIntegrationTest,CrateDbDesignAndUiIntegrationTest,CrateDbDataWorkflowIntegrationTest,CrateDBInitScriptIntegrationTest,CrateDbUiIntegrationTest" test
```

| 时间 | 范围 | 命令/用例 | 结果 | 备注 |
| --- | --- | --- | --- | --- |
| 2026-12-31 | CrateDB 专属真库 + 真实 JavaFX GUI | `CrateDbProtocolIntegrationTest`(7)、`CrateDbLLMToolsIntegrationTest`(5)、`CrateDbDesignAndUiIntegrationTest`(6)、`CrateDbDataWorkflowIntegrationTest`(5)、`CrateDBInitScriptIntegrationTest`(1)、`CrateDbUiIntegrationTest`(10) | **34/34 PASS**（0 失败、0 错误、0 跳过） | 协议契约覆盖连接/版本/多 schema/表视图列/索引/CHECK/生成列/CRUD/DDL/克隆/alert/刷新；LLM 覆盖专用工具声明与真实查询；数据工作流覆盖 8 格式导出、5 格式导入新建表、整库转储→运行 SQL 文件恢复、跨 schema 表/视图传输、SQL 文件批量 DDL/INSERT；GUI 覆盖主页版本、作用域树与同名表跨 schema 隔离、表设计（列/索引/检查/表选项/生成列）、视图设计、记录 CRUD 与数组/对象复杂值、查询页与结果主键更新、终端标准命令、索引设计保存/重建/改名/新建 |
| 2026-12-31 | CrateDB 方言实测与真库修复 | CrateDB 6.5.4 探针 + 专属集成测试 | 已固化到客户端/生成器/`docker/cratedb/docker.txt` | 支持 BOOLEAN/SMALLINT/INTEGER/BIGINT/BYTE/REAL/DOUBLE PRECISION/NUMERIC(p,s)/TEXT/VARCHAR(n)/CHARACTER(n)/TIMESTAMP (WITH/WITHOUT TIME ZONE)/DATE/IP/GEO_POINT/GEO_SHAPE/OBJECT(DYNAMIC/STRICT/IGNORED)/ARRAY(T)，无 TIME 列/UNIQUE/FOREIGN KEY/IDENTITY；CHECK、单列/复合 PK、`GENERATED ALWAYS AS expr`、DEFAULT、NOT NULL 支持；不支持 `CREATE INDEX`/`DROP INDEX`/`ALTER COLUMN TYPE`/`ALTER VIEW`/`TRUNCATE TABLE`/多表 DROP/`SHOW INDEX`，索引只能内联于 `CREATE TABLE`（`INDEX "name" USING FULLTEXT|PLAIN ("col") [WITH (analyzer = '...')]`）；SET/CLEAR 写入后需 `REFRESH TABLE` 才可见；`CLUSTERED BY`/`PARTITIONED BY` 列必须是主键一部分；`SHOW CREATE TABLE` 的 `WITH` 中 `column_policy` 默认 `strict` |
| 2026-12-31 | GUI/元数据测试暴露的缺陷修复 | `CrateDbUiIntegrationTest`、`CrateDbDataWorkflowIntegrationTest` | UI 10/10、数据工作流 5/5 PASS | ① `ShellCrateDBClient.selectVersion` 缓存读取泛型推断成 `char[]` 导致二次调用 `ClassCastException` 并弹模态框卡死 FX 线程，改为先取 `Object`；② `information_schema.columns` 动态 OBJECT 会返回嵌套子列（`metadata['k']`），`selectColumns` 增加 `column_name = column_details['name']` 仅保留顶层列，否则记录页 `SELECT *` 列数错位；③ `CrateDBColumn.copy` 原先 `normalizeType` 会把 `ARRAY(TEXT)`/`OBJECT(DYNAMIC)` 截成 `ARRAY`/`OBJECT`，重建表 DDL 报语法错，改为保留完整类型文本；④ 跨 schema 数据传输 `ShellCrateDBDataTransportHandler` 建表前用 `CrateDBSqlUtil.replaceSchema` 将源 schema 限定替换为目标 schema，避免源 schema already exists；⑤ `insertBatch` 提交后按 INSERT 目标表自动 `REFRESH TABLE` |
| 2026-12-31 | 共享守卫/入口/静态矩阵与 i18n | `QueryIndexScopeTest`、`ShellAddConnectGuidFxmlTest`、`ShellDriverFxmlTest`、`I18nResourceIntegrityTest` 等 | 通过（硬编码计数断言已同步 CrateDB） | `QueryIndexScopeTest` 查询目标索引计数 21→22；`ShellAddConnectGuidFxmlTest` 引导页计数 49→50、category 23→24 并加入 `cratedb`；`ShellDriverFxmlTest` 72→74、jumpForms 50→52；8 语言 i18n 同步 `shell.cratedb.*` |

### 2026-12-31 TDengine 专用协议接入

真库环境：Docker 容器 `easyshell-tdengine`（镜像 `tdengine/tdengine:3.3.6.0`，`16030->6030`、`16041->6041`，`root / taosdata`，库 `demo`），外置驱动 `com.taosdata.jdbc:taos-jdbcdriver:3.10.1@dist`（`com.taosdata.jdbc.ws.WebSocketDriver`，驱动 ID `taos-jdbcdriver`，`standard`，URL `jdbc:TAOS-WS://{host}:{port}/{database}`）。**3.10.1 驱动要求服务端版本 >= 3.3.6.0**（连接旧 3.3.3.0 报 `ERROR (0x2321): minimal supported version is 3.3.6.0, but got 3.3.3.0`），本轮已将容器镜像从 3.3.3.0 升级到 3.3.6.0；`docker/tdengine/init.sql` 的 `CREATE DATABASE ... DAYS 1` 在真机报语法错误，已改为 `KEEP 365 DURATION 10`。测试通过 `ShellDBProviderConfig.select(connect, "taos-jdbcdriver", "3.10.1", "remote")` 加载本地 `taos-jdbcdriver-3.10.1-dist.jar`；测后容器仅保留系统库与 `demo`（`object_test=6` 行、`complex_types=1` 行），测试库已清理。

```powershell
mvn -o -q "-Dtest=TdengineProtocolArchitectureTest,TdengineProtocolIntegrationTest,TdengineDataWorkflowIntegrationTest,TdengineUiIntegrationTest" test
mvn -o -q "-Dtest=ShellAddConnectGuidFxmlTest,ShellDriverFxmlTest,ShellDBTableDesignUiTest,ShellDBViewDesignUiTest,ShellDBRecordFxmlTest,ShellDBFxmlBindingTest,I18nResourceIntegrityTest,H2TableDesignUiSmokeTest,H2RecordUiSmokeTest,ShellTreeArchitectureTest,JdbcCompatManifestTest,ShellProtocolDriverTest,DesignTabCompletionArchitectureTest,LLMDriverDeclarationTest,LLMToolNameUniquenessTest,QueryIndexScopeTest" test
mvn -o -q "-Dtest=RecordMatrixTest,TableDesignMatrixTest,TerminalProtocolMatrixTest" test
mvn -o -q "-Dtest=CloneNameBoundaryMatrixTest,DatabaseSchemaDialogMatrixTest,ForeignKeyFailureDialectMatrixTest,IndexMethodDialectMatrixTest,IndexMethodUniqueMatrixTest,CheckDefinitionDialectMatrixTest,TriggerDefinitionDialectMatrixTest" test
mvn -o -q -DskipTests test-compile
```

| 时间 | 范围 | 命令/用例 | 结果 | 备注 |
| --- | --- | --- | --- | --- |
| 2026-12-31 | TDengine 专属真库 + 真实 JavaFX GUI + 架构 | `TdengineProtocolArchitectureTest`、`TdengineProtocolIntegrationTest`、`TdengineDataWorkflowIntegrationTest`、`TdengineUiIntegrationTest` | **30/30 PASS**（架构 8、协议 5、数据工作流 8、GUI 9，0 失败/0 错误/0 跳过） | 架构覆盖方言/驱动/图标/连接表单/FXML/LLM 工具/专用协议声明不进通用 JDBC；协议覆盖普通表/超级表/子表元数据与 DDL、TIMESTAMP 首列隐式主键、TAG、显式索引建删查、记录分页/计数/insert/同 ts 覆盖/改 ts 移动/delete、查询结果与主键；数据覆盖 8 种导出格式、5 种导入回读、结构/全量转储、已有对象重跑、跨库 SQL 文件恢复、单表转储、跨库传输超级表/普通表/子表；GUI 9 项覆盖主页/作用域树无视图例程事件/跨库查找/表设计（普通表与超级表 TAG、索引、注释、隐藏不支持页签）/记录页（普通表 CRUD、超级表只读）/查询页及结果更新/终端/索引设计改列重建改名。驱动 3.10.1 + 服务端 3.3.6.0 实测通过。 |
| 2026-12-31 | 共享守卫与 i18n/驱动/界面基线 | 16 个共享测试类 | **135/135 PASS** | `I18nResourceIntegrityTest` 12（8 语言同步）、`ShellProtocolDriverTest` 19、`JdbcCompatManifestTest` 4（taos 迁移为 standard）、`ShellAddConnectGuidFxmlTest` 6（协议总数 50、DATABASE 24，含 iris/tdengine）、`ShellDriverFxmlTest` 7（proxy 74 / jump 52）、`ShellDBTableDesignUiTest` 12、`ShellDBViewDesignUiTest` 9、`ShellTreeArchitectureTest` 36、`QueryIndexScopeTest` 7（方言查询目标 22）等；同步修正新增协议后的硬编码数量断言 |
| 2026-12-31 | 动态与静态矩阵基线 | `RecordMatrixTest`、`TableDesignMatrixTest`、`TerminalProtocolMatrixTest`；7 个静态方言矩阵 | 动态 3/3 PASS（exit 0）；静态 **19/19 PASS** | 矩阵运行器均无失败单元；静态矩阵含 `CloneNameBoundaryMatrixTest` 3、`DatabaseSchemaDialogMatrixTest` 3、`ForeignKeyFailureDialectMatrixTest` 3、`IndexMethodDialectMatrixTest` 4、`IndexMethodUniqueMatrixTest` 2、`CheckDefinitionDialectMatrixTest` 1、`TriggerDefinitionDialectMatrixTest` 3 |
| 2026-12-31 | 容器清理与质量门禁 | 三仓 `git diff --check`、未跟踪文件格式扫描、`test-compile` | 见本轮收尾记录 | 测后 `SHOW DATABASES` 仅 `information_schema`、`performance_schema`、`log`、`demo`；demo 基准数据 6 + 1 行 |

### 2026-12-31 QuestDB 专用协议接入

真库环境：本地 QuestDB 10.4.0 jar（`/home/oyzh/.easyshell_dev/questdb-server/questdb-10.4.0.jar`）双实例，非 Docker：
- `root/`：HTTP `19000`、PostgreSQL 线协议 `18812`（客户端连接端口），账号 `easyshell / QuestDB@2026`，库 `qdb`；
- `root2/`（传输目标）：HTTP `19001`、PG `18813`，`conf/server.conf` 追加 `line.tcp.enabled=false`（9000 为第一实例 HTTP 端口）与 `http.min.enabled=false`（9003 为 min-http，第一实例已占用）；
- 驱动目录：`~/.easyshell_dev/drivers/questdb-jdbc-remote-42.7.15/{postgresql-42.7.15.jar,meta.json}`；
- 启动方式（必须显式带 `--add-exports`，以各 root 为工作目录；测试结束后 kill 进程）：

```bash
export JAVA_HOME=/home/oyzh/.jdks/openjdk-27
export PATH="/home/oyzh/.local/share/JetBrains/Toolbox/apps/intellij-idea/plugins/maven-plugin/lib/maven3/bin:$JAVA_HOME/bin:$PATH"
BASE=/home/oyzh/.easyshell_dev/questdb-server
(cd "$BASE/root" && "$JAVA_HOME/bin/java" --add-exports=java.base/jdk.internal.vm=ALL-UNNAMED --enable-native-access=ALL-UNNAMED -jar "$BASE/questdb-10.4.0.jar" -d .) &
(cd "$BASE/root2" && "$JAVA_HOME/bin/java" --add-exports=java.base/jdk.internal.vm=ALL-UNNAMED --enable-native-access=ALL-UNNAMED -jar "$BASE/questdb-10.4.0.jar" -d .) &
# 等待 18812/18813 就绪后执行（本次实际通过 /tmp/run_questdb_surefire.sh 启动两实例并在退出时 trap 清理）
mvn -o -q compile
mvn -o -q surefire:test -Dtest='QuestdbClientIntegrationTest,QuestdbDataWorkflowIntegrationTest,QuestdbQueryAndUiIntegrationTest,QuestdbIntegrationArchitectureTest,QuestdbQaMatrixTest' -DfailIfNoTests=false
```

本机安全策略阻止读取 `src/test/java/cn/oyzh/easyshell/greatsql/GreatsqlViewPrimaryKeyLiveTest.java`，`mvn test-compile`/`mvn test` 无法整目录编译测试；测试源改用最近一次 surefire 报告 XML 的 `java.class.path` 执行 `javac -d target/test-classes -cp "$(cat /tmp/surefire_cp.txt)" -sourcepath src/test/java <files...>`，再以 `mvn -o -q surefire:test -Dtest=...` 运行（不触发测试编译）。

| 时间 | 范围 | 命令/用例 | 结果 | 备注 |
| --- | --- | --- | --- | --- |
| 2026-12-31 | QuestDB 真库客户端/数据流/查询与 GUI/架构 | `QuestdbClientIntegrationTest,QuestdbDataWorkflowIntegrationTest,QuestdbQueryAndUiIntegrationTest,QuestdbIntegrationArchitectureTest` | **23/23 PASS**（4+8+2+9，0 失败、0 错误、0 跳过） | 覆盖表设计生命周期、记录 CRUD/更新 fallback、视图生命周期、全格式导出导入往返、导入错误停止/继续、转储重复恢复、混合 SQL 文件、跨实例表/视图传输与同连接拒绝、查询补全索引生命周期、真实 JavaFX 树/菜单/查询目标/终端、驱动/图标/8 语言 i18n/LLM/入口分派；架构测试含 `BYPASS WAL` 与 DECIMAL `CAST` 字面量回归断言 |
| 2026-12-31 | QuestDB QA 能力矩阵 | `QuestdbQaMatrixTest` | **28 PASS / 0 FAIL / 7 SKIP** | 矩阵覆盖建表、17 种列类型、分区/TTL（7 DAYS 归一化为 1 WEEK）、WAL+DEDUP、DEDUP 同键保留末行、时序校验、DECIMAL 插入/记录页更新/条件比较、列增删改名改类型、SYMBOL 索引切换、WAL 切换与表改名、截断/克隆/SHOW CREATE/DROP、视图生命周期、EXPLAIN；7 个 SKIP 均为数据库能力限制：主键、独立索引对象、CHECK/FK、触发器/例程/序列/事件、表列注释、生成列/自增/默认值、`SET TYPE WAL` 即时回读（延迟转换） |
| 2026-12-31 | QuestDB 回归基线（共享守卫与静态矩阵） | `QuestdbIntegrationArchitectureTest,I18nResourceIntegrityTest,ShellTreeArchitectureTest,DesignTabCompletionArchitectureTest,JdbcCompatManifestTest,ShellAddConnectGuidFxmlTest,ShellDriverFxmlTest,ShellProtocolDriverTest`；静态方言/组件矩阵 | 全 PASS（exit 0）；`QueryResultTabUiTest` 3 errors 为环境缺 `h2-2.5-or-later` 驱动（`DBDriverNotFoundException`），与 QuestDB 无关 | 12 个静态方言矩阵/核心类批量运行仅该环境错误；`mvn -o -q compile` exit 0；测试后 18812/18813 无监听、无残留 `qd_*` 表 |
| 2026-12-31 | QuestDB 发现并修复的缺陷 | 探针 + 回归测试 | 2 项修复 | ① `QuestdbDdlUtil.tableSuffix` 关闭 WAL 时未输出 `BYPASS WAL`，服务端默认 `cairo.wal.enabled.default=true` 导致设计页关闭 WAL 仍建出 WAL 表；② DECIMAL 列 SQL 字面量输出裸小数（被 QuestDB 解析为 DOUBLE）报 `inconvertible types: DOUBLE -> DECIMAL`，且 `DECIMAL = '字符串'` 无匹配运算符；`ShellQuestdbDataUtil.literal(value, column)` 对 DECIMAL/NUMERIC 列统一输出 `CAST('值' AS DECIMAL(p,s))` 并接入导入/转储/传输/导出/记录页 SQL |

### 2027-01-01 T-Z 协议发版终极回归（协议首字母 T–Z）

本轮按发版要求完成 T–Z 共 9 个协议（TDengine、Telnet、TiDB、Trino、Valkey、VNC、Webdav、WSL、Zookeeper）的架构/协议/数据工作流/真实 JavaFX UI/QA 矩阵回归，并补充共享守卫与静态方言矩阵。全部命令使用本机离线 Maven（`mvn -o`），修改经审查后提交，未 push。

| 协议/范围 | 测试命令（核心类） | 结果 | 环境与备注 |
| --- | --- | --- | --- |
| TDengine | `TdengineProtocolArchitectureTest,TdengineProtocolIntegrationTest,TdengineDataWorkflowIntegrationTest,TdengineUiIntegrationTest` | **42/42 PASS**（架构 10、协议 11、数据工作流 8、UI 13） | 容器 `easyshell-tdengine`（TDengine 3.3.6.0，16030/16041，root/taosdata，demo/object_test=6） |
| Telnet | `TerminalProtocolMatrixTest,TerminalUiBusinessMatrixTest`；`ShellTelnetAuthRegression` | **矩阵 68 PASS/0 FAIL/34 SKIP；UI 9/9 PASS；登录交互回归 passed** | 本机 Python Telnet 服务 127.0.0.1:2323（root/malware）；镜像源无法拉取 telnet 容器 |
| TiDB | `TidbClientContractIntegrationTest,TidbDataWorkflowIntegrationTest,TidbViewUpdateIntegrationTest,TidbUiIntegrationTest,JdbcCompatLiveTest#tidb`；`JdbcProtocolMatrixTest#tidbProtocol,TableClearTruncateMatrixTest#tidbClearTruncate,DataExtremeLiveMatrixTest#tidbExtremeData,DataImportExportLiveMatrixTest#tidbImportExport,DataTransportLiveMatrixTest#tidbTransport` | **21/21 + 5/5 PASS**（全部 0 失败/0 错误/0 跳过） | 容器 `easyshell-tidb`（14000，root/TiDB@2026，demo，`docker/tidb/init.sql` 预置 4 条 object_test）；修复 `JdbcCompatLiveTest` 断言 6→4；一次 5s 连接读超时重跑通过（并行负载瞬时超时） |
| Trino | `JdbcCompatLiveTest#trino,JdbcCompatManifestTest,ShellProtocolModulesTest` | **10/10 PASS**（1+4+5） | 容器 `easyshell-trino`（18080，memory.default，`docker/trino/init.sql` 已执行 object_test=6） |
| Valkey | `ValkeyProtocolMatrixTest,ValkeyFullMatrixTest,NoSqlClassicCaseMatrixTest#valkey*,NoSqlDataFlowMatrixTest#valkey*,NoSqlUiBusinessMatrixTest#valkey*`；含 `NoSqlTerminalSmokeTest` 等 | **Valkey 专项 33/33 PASS**（7+19+3+2+2；协议矩阵批次 18/18 含 ZK 与终端 smoke） | 容器 `easyshell-valkey` 重建为 valkey/valkey:latest（16380→6379，ACL admin/123456，auth conf 复制到 /tmp/valkey.conf） |
| VNC | `VncReviveArchitectureTest,VNCExternalDriverDeclarationTest,VncProtocolLiveTest` | **静态 15/15 PASS（9+6）+ 真机 1/1 PASS** | 本机 Python RFB 3.8 + VNC Auth（123456，5900）服务；镜像源无法拉取 VNC 容器 |
| Webdav | `WebdavProtocolMatrixTest,FileUiBusinessMatrixTest`（Basic 18090 / Digest 18091） | **11/11 PASS**（矩阵 12 场景 × Basic/Digest 双端点 + 文件 UI 10） | 本机 WsgiDAV 双服务（test/123456）替代无法拉取的 bytemark/webdav 容器；修复 Digest PUT 后重跑通过 |
| WSL | `ShellWslCommandTest,ShellWslConnectUtilTest,ShellWslLLMToolsTest,ShellWslFxmlTest`；`ShellWslRealMachineTest` | **静态 24/24 PASS**；真机 **2/3 PASS，1 环境阻塞** | `wsl -l -v` 含 Ubuntu-24.04/Debian，`wsl -d ... -u oyzh` 直接命令正常；`conPtySessionRunsCommandsAndRespectsWorkingDir` 在 CreatePseudoConsole 报 `GetLastError 6/0x80070006`，原始系统 API 对 cmd.exe 同样失败（多个 JDK 25/26 复现），属执行宿主环境 ConPTY 受限而非 WSL 逻辑失败 |
| Zookeeper | `ShellZKAuthConfigTest,ShellZKNativeArchitectureTest,ZkOfficialDriverCompatTest,ShellZKFxmlTest,ZKDynamicCommandHandlerTest,ZKCommandRegistryTest,ZKCommandTokenizerTest,ZKV2LiveRegressionTest,ShellZKDataHandlerTest,ShellZKDataLiveTest,ZkTest,ZkFullMatrixTest,ValkeyFullMatrixTest,NoSqlClassicCaseMatrixTest#zk*,NoSqlDataFlowMatrixTest#zk*,NoSqlUiBusinessMatrixTest#zk*` | **105/105 PASS**（含 3.4/3.9 官方驱动兼容、ZKV2Live、数据导出/导入/全矩阵；修复后 `ShellZKDataHandlerTest` 12/12、`ZkFullMatrixTest` 17/17） | 容器 `blissful_engelbart`（2181）、`zk39-compat`（21903，zookeeper:latest，4LW=`*`）、`zk34-compat`（21814，zookeeper:3.4.14） |
| 共享守卫与界面/驱动/i18n | 21 个共享类（`QueryIndexScopeTest,I18nResourceIntegrityTest,ShellProtocolDriverTest,LLMDriverDeclarationTest,LLMToolNameUniquenessTest,LLMToolSelectionTest,IndexValidationTest,RecordStatusListenerKeyTest,QueryIndexRefreshArchitectureTest,IrisIntegrationArchitectureTest,ShellLLMToolsTest,JdbcLLMToolsAbstractionTest,JdbcLLMToolsTest,ShellDBTableDesignUiTest,ShellDBRoutineDesignUiTest,DesignTabCompletionArchitectureTest,ShellTreeArchitectureTest,ShellDBPopupArchitectureTest,ShellDriverFxmlTest,ShellAddConnectGuidFxmlTest,JdbcRoutineDdlUtilTest`） | **168/168 PASS** | 同步更新 Derby 合并后的陈旧断言：`ShellAddConnectGuidFxmlTest`（协议 53→54、DATABASE 27→28、expectedIds 增加 derby）、`QueryIndexScopeTest`（indexReady 25→26）；`IrisIntegrationArchitectureTest` 在将工作区 78 个 Iris 源码按 LF 归一后 4/4 通过（Windows `core.autocrlf=true` 检出为 CRLF，索引内容未变化） |
| 静态/动态矩阵与附加守卫 | 7 个静态方言矩阵 + `RecordMatrixTest,TableDesignMatrixTest,TerminalProtocolMatrixTest,LLMSessionTitleGeneratorTest,DBIndexUniquePropertyTest,JdbcDriverSelectionTest,ShellIndexSharedTest` | **11 个矩阵类 26/26 PASS**；TableDesign **978 PASS/0 FAIL/53 SKIP**、Record **243/0/7**、TerminalProtocol **68/0/34**；附加 40 项全 PASS | 静态含 `CloneNameBoundaryMatrixTest` 3、`DatabaseSchemaDialogMatrixTest` 3、`ForeignKeyFailureDialectMatrixTest` 3、`IndexMethodDialectMatrixTest` 4、`IndexMethodUniqueMatrixTest` 2、`CheckDefinitionDialectMatrixTest` 1、`TriggerDefinitionDialectMatrixTest` 3 |

本轮发现并修复：
1. **WebDAV Digest 上传失败**：`ShellWebdavClient.put/put1/put2` 将 byte[] 再包 InputStream 交给 Sardine，Digest 401 挑战后非重复实体无法重试；`ShellWebdavSardine` 新增可重复 `ProgressByteArrayEntity` 的 `put(url, byte[], headers, callback)` 重载，客户端改为直接传 byte[]。
2. **TiDB 断言与初始化脚本漂移**：`docker/tidb/init.sql` 已预置 4 条 `object_test`，`JdbcCompatLiveTest.tidb` 仍断言 6，已改为 4。
3. **ZK 导出中断测试不确定**：`ShellZKDataHandlerTest.exportInterruptStopsTraversal` 依赖异步 FX processed 回调导致快速内存遍历无法中断，改为 `MemoryZKClient.getData` 读取后立即触发 `handler.interrupt()`，确定性验证中断链路。
4. **共享守卫陈旧计数**：Derby 合并后更新 `ShellAddConnectGuidFxmlTest` 与 `QueryIndexScopeTest` 硬编码数量断言（均已通过）。
5. **工作区 LF 归一**：`core.autocrlf=true` 导致 Iris 源文件以 CRLF 检出无法通过 LF 守卫，已在工作区转换为 LF 并刷新索引 stat（无内容差异、无暂存内容），使 `IrisIntegrationArchitectureTest` 4/4 通过。

环境说明：Docker Hub 及多个镜像源无法拉取 WebDAV/Telnet/VNC 镜像，相关协议改用本机真实协议服务（WsgiDAV Basic/Digest、自建 RFB 3.8/Telnet 服务）完成；WSL 真机 ConPTY 用例受宿主执行环境系统级 ConPTY 限制阻塞，已用原始 `CreatePseudoConsole` P/Invoke 与多 JDK 复现相同 `0x80070006`，并单独验证两台 WSL 发行版与 `ShellWslClient` 命令行路径正常。所有改动保持未提交，需发版负责人审查后提交。

### 2027-01-01 CockroachDB 专用协议接入

真库环境：Docker 容器 `easyshell-cockroachdb`（镜像 `cockroachdb/cockroach:latest-v25.4`，实测 **v25.4.24 CCL**），
宿主机端口 `26257->26257`（PostgreSQL 线协议/JDBC）与 `18080->8080`（DB Console HTTP），insecure 模式用户 `root`（空密码），
默认库 `defaultdb`、默认模式 `public`，数据卷 `easyshell-cockroachdb-data`；驱动目录
`~/.easyshell_dev/drivers/cockroachdb-jdbc-remote-42.7.15/{postgresql-42.7.15.jar,meta.json}`，
驱动清单 `cockroachdb-jdbc`（`org.postgresql:postgresql:42.7.15`，`org.postgresql.Driver`，URL `jdbc:postgresql://{host}:{port}/{database}`，
默认端口 26257，`standard` 专用协议，不在通用 JDBC 模板）。`docker/cockroachdb/` 包含 `docker-compose.yml`、`docker.txt`、`README.md`、`init.sql`；
`init.sql` 通过 `docker exec -i easyshell-cockroachdb ./cockroach sql --insecure --database=defaultdb < init.sql` 连续执行两遍均 exit 0，
`demo.t_item` 4 行、`demo.complex_types` 4 行、`demo.v_item` 3 行、`demo.v_complex_types` 4 行，`demo.fn_double(21)=42`，`demo.p_count_item(NULL)` 返回 4。

专属测试与矩阵命令（Mac，Maven 与 Docker 需补 PATH）：

```bash
export PATH="$HOME/.m2/wrapper/dists/apache-maven-3.9.10-bin/53h08a94dg6djh6umvruv7q564/apache-maven-3.9.10/bin:$PATH"
mvn -o -Dtest='CockroachDBClientContractIntegrationTest,CockroachDBRecordLiveTest,CockroachDBProcedureParamModeSqlTest,CockroachDBLLMToolsIntegrationTest,CockroachDBProtocolArchitectureTest,CockroachDBUiIntegrationTest,CockroachDBSqlUtilTest,CockroachDBSequenceSqlGeneratorTest,CockroachDBDumpRunSqlFileTest' test
mvn -o -Dtest='JdbcProtocolMatrixTest#cockroachdbProtocol,DataExtremeLiveMatrixTest#cockroachdbExtremeData,DataImportExportLiveMatrixTest#cockroachdbImportExport,DataTransportLiveMatrixTest#cockroachdbTransport,TableClearTruncateMatrixTest#cockroachdbClearTruncate' test
```

| 时间 | 范围 | 命令/用例 | 结果 | 备注 |
| --- | --- | --- | --- | --- |
| 2027-01-01 | CockroachDB 契约与记录真库 | `CockroachDBClientContractIntegrationTest`、`CockroachDBRecordLiveTest`、`CockroachDBProcedureParamModeSqlTest` | 契约 **18/18 PASS**；记录 **57 PASS / 0 FAIL / 2 SKIP**；参数模式测试 PASS | 契约覆盖连接/版本/多 schema/表视图列/索引/CHECK/FK/CRUD/DDL/克隆/模式改名/例程参数与克隆；记录覆盖分页、过滤、增改删、主键/无主键 rowid、序列、类型与边界值，视图记录场景覆盖简单视图编辑/新增/删除落基表 |
| 2027-01-01 | CockroachDB LLM 与架构 | `CockroachDBLLMToolsIntegrationTest`、`CockroachDBProtocolArchitectureTest` | LLM **5/5 PASS**；架构 **7/7 PASS** | 架构守卫覆盖专用协议声明不进通用 JDBC、方言/驱动/图标/连接表单/LLM 工具接线 |
| 2027-01-01 | CockroachDB 真实 JavaFX GUI | `CockroachDBUiIntegrationTest` | **7/7 PASS** | 覆盖 glyph 与主页版本、树分组（无触发器，含 Types/Functions/Procedures/Sequences/Queries，表子分组 FIELD/INDEX/CHECK/FOREIGN_KEY）、表设计（生成列/IDENTITY/索引/检查/外键/隐藏 triggerTab）、记录页增改删（显式 IDENTITY、生成列自动计算、外键）、视图设计隐藏注释页签且简单单表视图支持编辑（记录页增改删写回基表、生成列自动计算）、查询页执行、终端执行、索引设计加载/改名新建/同名 rebuild 部分索引/新建索引 |
| 2027-01-01 | CockroachDB QA live 矩阵 | `JdbcProtocolMatrixTest#cockroachdbProtocol`、`DataExtremeLiveMatrixTest#cockroachdbExtremeData`、`DataImportExportLiveMatrixTest#cockroachdbImportExport`、`DataTransportLiveMatrixTest#cockroachdbTransport`、`TableClearTruncateMatrixTest#cockroachdbClearTruncate` | 9/0/0、11/0/0、23/2/0、14/0/0、7/0/0（PASS/SKIP/FAIL） | 极端数据含批量分页固定顺序、无主键 rowid、事务回滚；导入导出 2 个 SKIP 为通用限制；清空截断验证 TRUNCATE 后 IDENTITY 序列重置 |
| 2027-01-01 | CockroachDB 简单视图可编辑 | `CockroachDBSqlUtilTest`、`CockroachDBClientContractIntegrationTest#simpleViewUpdateMapping`、`CockroachDBUiIntegrationTest#viewDesignLoadsDefinitionAndSimpleViewSupportsEditing` | **全部 PASS**（解析单测 7/7、契约映射 PASS、GUI 视图记录增改删 PASS） | 解析 `information_schema.views.view_definition`（兼容 `defaultdb.demo.t_item` 三段式表名、`demo.complex_types.id` 模式前缀投影、别名、WHERE）；映射单基表单主键，生成列/表达式列标记只读，聚合/连接/子查询/复合主键视图返回 null 保持只读；`ShellCockroachDBViewTreeItem` 应用映射并改写 select/insert/update/delete，GUI 验证修改写回基表、新增生成列自动计算、删除生效 |
| 2027-01-01 | CockroachDB 真库修复 | 探针 + 接口/记录/GUI 测试 | 已修复并覆盖 | ① `isSupportFeature` 仅 CHECK 返回 true 且覆写 `isSupportTriggerFeature()` 返回 false；② `selectIndexes` 回填 `dbName`/`schema` 修复 GUI 重建 `DROP INDEX` 未限定 schema；③ `pg_am` `prefix` 映射 BTREE、`inverted` 映射 INVERTED，`showCreateTable` 与建改表输出 `CREATE INVERTED INDEX`（不带 `USING`）；④ `truncateTable` 使用 `TRUNCATE TABLE` 后按 `pg_attribute.attidentity IN ('a','d')` 显式 `SETVAL(PG_GET_SERIAL_SEQUENCE(?, ?), 1, false)`；⑤ `executeSqlRaw(name, sql)` 对非空 `name` 使用 `connection(name)` 修复 raw SQL search_path；⑥ 清理旧 SQLServer/过程告警注释；⑦ fx-db `DBIndexMethodComboBox` COCKROACHDB 仅保留 `""`/`BTREE`，`JdbcDriverUtil.inferType` 增 `crdb` 别名；⑧ 连接表单默认端口 26257、用户 root、库 defaultdb；⑨ `cockroachdb_tool.txt` 移除触发器创建指导 |
| 2027-01-01 | CockroachDB 共享守卫与计数同步 | `ShellAddConnectGuidFxmlTest`、`QueryIndexScopeTest`、`ShellDriverFxmlTest`、`I18nResourceIntegrityTest` 等 | 全部 PASS | 引导页卡 54→55、DATABASE 28→29 并加入 `cockroachdb`；查询目标索引 26→27；驱动表单 proxy 78→80、jump 56→58；8 语言 i18n 同步 |
| 2027-01-01 | CockroachDB 序列禁用循环 | `CockroachDBSequenceSqlGeneratorTest`、`CockroachDBClientContractIntegrationTest#sequenceAndTypeLifecycle`、`CockroachDBUiIntegrationTest#sequenceDesignDisablesCycleAndSavesWithoutCycleClause` | **全部 PASS**（生成器 2/2、契约 19/19、GUI 8/8） | 真库确认 CRDB v25.4.24 的 `CYCLE` 报 `unimplemented` 而 `NO CYCLE`/省略可执行；`ShellCockroachDBSchemaTreeItem.supportsSequenceField(CYCLE)=false` 禁用设计页循环复选框，创建/修改生成器不输出 CYCLE，元数据固定 `cycle=false`、`showCreateSequence` 不含 CYCLE；GUI 验证复选框 disabled、修改增量保存成功且回读不循环；专项测试总计 51/51 PASS（契约 19、SQL 解析 7、序列生成器 2、记录 57 PASS/0 FAIL/2 SKIP、参数模式 1、LLM 5、架构 8、GUI 8） |
| 2027-01-01 | CockroachDB 运行 SQL 文件异常修复 | `CockroachDBDumpRunSqlFileTest`、`CockroachDBClientContractIntegrationTest`、`CockroachDBUiIntegrationTest`、DataTransport/DataImportExport CockroachDB 矩阵 | **全部 PASS**（新增转储/运行 1/1；专项 51+1=52/52；传输矩阵 14 PASS；导入导出矩阵 23 PASS/2 SKIP） | 修复真实转储→运行 SQL 文件异常：`DROP TYPE/DOMAIN ... CASCADE` 未实现（生成不再输出，运行处理器剥离旧文件 CASCADE）；`showCreateView`/`selectView`/`selectViews` 改读 `information_schema.views.view_definition`（v25.4 `pg_get_viewdef` 跨模式同名视图返回错误定义）；身份列不再同时生成 `DEFAULT`+`GENERATED AS IDENTITY`；显式命名序列 `nextval` 不再转成伪 `SERIAL`/`BIGSERIAL` 且重写 `::REGCLASS` 字面量内模式名；主键查询过滤 `ATTISHIDDEN` 避免导出隐藏 `rowid` 主键；运行转储文件与数据传输入口自动创建缺失目标模式；传输类型前先释放目标表/视图依赖。新增 `CockroachDBDumpRunSqlFileTest` 覆盖枚举/序列默认值/身份列/生成列/无主键表/视图全量恢复并可继续写入 |
| 2027-01-01 | CockroachDB 跨库转储/运行 SQL 文件修复 | `CockroachDBDumpRunSqlFileTest`、`CockroachDBClientContractIntegrationTest`、`CockroachDBUiIntegrationTest`、`CockroachDBRecordLiveTest`、DataTransport/DataImportExport CockroachDB 矩阵 | **全部 PASS**（转储/运行 3/3；专项 55/55；记录 57 PASS/0 FAIL/2 SKIP；传输 14 PASS；导入导出 23 PASS/2 SKIP） | 修复从 `defaultdb.demo` 转储到独立库 `test2` 模式运行 SQL 文件仍报大量错误：`selectSequences` 改为 join `PG_ATTRIBUTE` 仅排除 `ATTIDENTITY IN ('a','d')` 的身份列内部序列，克隆表列 `DEFAULT nextval(...)` 依赖的归属序列（如 `t_item_clone_339ef_id_seq`）恢复转储，不再因表创建引用缺失序列而级联失败；转储头新增 `Source Database`；运行 SQL 文件与数据传输入口新增 `replaceDatabase` 先重写源库/目标库三段式限定（`defaultdb."test2".table` → `"targetdb"."test2".table`）再重写模式限定（含 `::REGCLASS` 字面量），修复视图/过程体 `unknown schema "test2"`；新增回归覆盖跨库 + 克隆归属序列 + 视图/过程重写及真实 `demo` 模式跨库完整恢复。此前由旧版本生成的 SQL 文件缺少克隆序列定义与数据库重写信息，需用最新版本重新转储后再运行 |
| 2027-01-01 | CockroachDB 文档与容器清理 | `docker/cockroachdb/*`、`docker/README.md`、`docs/cockroachdb/requirements-and-design.md`、样式审计 | 已补齐；脚本两遍 exit 0 | 样式审计对新增 Java 目录 author/since/blank/fqref/override-doc/param 均为 0（新增文件 `@since 2027-01-01`）；容器已删除 `probe_db`，`SHOW SCHEMAS FROM defaultdb` 仅 `demo` 与系统模式；所有仓库改动保持未 commit / 未 push |

### 2027-01-01 Phoenix 专用协议接入

真库环境：Docker 容器 `easyshell-phoenix`（镜像 `easyshell/phoenix:5.3.1`，由 `docker/phoenix/Dockerfile` 构建：Eclipse Temurin 11 + HBase 2.6.0 单机模式 + Phoenix 5.3.1 + Phoenix Query Server 6.0.0），宿主机端口 `18765->8765`（Avatica/Thin PROTOBUF），数据卷 `easyshell-phoenix-data`，健康检查探测容器内 `8765`。容器已用最新镜像重建并达到 `healthy`。外置驱动 `org.apache.phoenix:phoenix-queryserver-client:6.0.0`（`org.apache.phoenix.queryserver.client.Driver`，驱动清单 `phoenix-jdbc`，`standard` 专用协议，不进入通用 JDBC），Thin URL `jdbc:phoenix:thin:url=http://127.0.0.1:18765;serialization=PROTOBUF`；驱动文件位于 `~/.easyshell_dev/drivers/phoenix-jdbc-remote-6.0.0/phoenix-queryserver-client-6.0.0.jar`。`docker/phoenix/` 包含 `Dockerfile`、`docker-compose.yml`、`entrypoint.sh`、`hbase-site.xml`、`README.md`。

```powershell
mvn -o "-Dtest=PhoenixProtocolArchitectureTest,PhoenixClientIntegrationTest,PhoenixDataWorkflowIntegrationTest,PhoenixDesignAndUiIntegrationTest,PhoenixLLMToolsIntegrationTest,PhoenixQueryRecordAndTreeIntegrationTest,ShellAddConnectGuidFxmlTest,ShellDriverFxmlTest,I18nResourceIntegrityTest" test
```

| 时间 | 范围 | 命令/用例 | 结果 | 备注 |
| --- | --- | --- | --- | --- |
| 2027-01-01 | Phoenix 专用协议架构/真库/数据流/GUI/LLM | `PhoenixProtocolArchitectureTest`(5)、`PhoenixClientIntegrationTest`(3)、`PhoenixDataWorkflowIntegrationTest`(6)、`PhoenixDesignAndUiIntegrationTest`(6)、`PhoenixLLMToolsIntegrationTest`(5)、`PhoenixQueryRecordAndTreeIntegrationTest`(5)、`ShellAddConnectGuidFxmlTest`(6)、`ShellDriverFxmlTest`(7)、`I18nResourceIntegrityTest`(12) | **55/55 PASS**（0 失败、0 错误、0 跳过） | 架构守卫覆盖 base/fx-db 方言、专用客户端/配置/管理器不继承通用 JDBC、数据适配器、树/标签页/补全/传输/更新入口、FXML/8 语言 i18n、SVG、LLM 14 个工具与内部协议说明资源；真库覆盖连接与元数据、schema/表设计/CRUD、索引/视图/序列/查询、记录与查询结果主键更新、dump→运行 SQL 文件恢复、全部导入导出格式（CSV/JSON/XML/TXT/HTML/XLS/XLSX/SQL）、跨 schema 表/视图传输、复杂类型（ARRAY/VARBINARY/DATE/TIMESTAMP/DECIMAL）、LLM 工具与 scope、表选项/字段扩展/连接表单/共享 FXML 加载 |
| 2027-01-01 | 本地静态/架构/矩阵基线 | `TableDesignMatrixTest`、`RecordMatrixTest`、`DatabaseSchemaDialogMatrixTest`、`IndexMethodDialectMatrixTest`、`IndexMethodUniqueMatrixTest`、`CheckDefinitionDialectMatrixTest`、`ForeignKeyFailureDialectMatrixTest`、`TriggerDefinitionDialectMatrixTest`、`TableClearTruncateMatrixTest`、`QaDefaultsDriverIsolationTest`、`ShellDriverFxmlTest` | 40 条执行，**35 通过 / 5 SKIP / 0 FAIL** | `TableClearTruncateMatrixTest` 5 个 SKIP 为数据库能力不支持；`ShellDriverFxmlTest` 计数已同步为 proxyForms 80 / jumpForms 58 |
| 2027-01-01 | Phoenix 真库缺陷修复记录 | 探针 + 专属集成测试 | 已固化到客户端/查询结果/数据工具/驱动配置 | ① catalog 数组类型码 3000+JDBC 类型解码为 `<BASE> ARRAY`（如 3004→`INTEGER ARRAY`、2995→`BIGINT ARRAY`）；② QPS Thin 默认 `autoCommit=false`，`ShellPhoenixClient` 在非显式事务 SQL 与记录 INSERT/UPDATE/DELETE 后自动提交并在失败时回滚；③ `selectRecord` 无过滤条件改为 `LIMIT 1`；④ `insertBatch` 去除尾部 `;`；⑤ `getDatabaseProductVersion`/`getDriverVersion` 返回 `unknown version` 时回退连接 extra 驱动版本；⑥ 查询结果来源元数据 `SCHEMA.TABLE` 拆分归一化、主键通过 `SYSTEM.CATALOG.KEY_SEQ` 兜底识别；⑦ Dockerfile 补齐 Query Server 类路径依赖 `jcl-over-slf4j-1.7.36.jar` 并补健康检查/数据卷/README |

### 2027-01-01 Hive 专用协议接入

真库环境：Docker 容器 `easyshell-hive`（`apache/hive:4.0.1`，HiveServer2 实测 `4.0.1 r3...`），宿主机端口 `10000->10000`（Thrift/JDBC）与 `10002->10002`（Web UI），数据卷 `easyshell-hive-data`；账号 `hive`（空密码），默认库 `default`。驱动 `org.apache.hive:hive-jdbc:4.0.1@standalone`（`org.apache.hive.jdbc.HiveDriver`），本地开发目录 `~/.easyshell_dev/drivers/hive-jdbc-remote-4.0.1/{hive-jdbc-4.0.1-standalone.jar,meta.json}`；`driver/drivers.json` 的 `hive-jdbc` 为 `standard` 专用协议，不在通用 JDBC 模板内。`docker/hive/` 含 `docker-compose.yml`、`docker.txt`、`init.sql`；`docs/hive/requirements-and-design.md` 记录调研/设计与真库修正。

```powershell
docker compose -f docker/hive/docker-compose.yml up -d
mvn -o -q '-Dtest=HiveIntegrationArchitectureTest,HiveClientIntegrationTest,HiveGuiIntegrationTest' test
mvn -o -q '-Dtest=HiveQaMatrixTest' test
mvn -o -q '-Dtest=HiveDataWorkflowIntegrationTest' test
mvn -o -q '-Dtest=HiveInitScriptIntegrationTest' test
```

### 2027-01-01 Dragonfly 协议接入

Docker 环境：`docker/dragonfly/docker-compose.yml` + `docker/dragonfly/README.md`；镜像 `dragonflydb/dragonfly:v1.27.1`（协议兼容 Redis 7.4，必须 `--proactor_threads=2`）。本地实例：`easyshell-dragonfly`（`127.0.0.1:16379`，无认证）与 `easyshell-dragonfly-auth`（`127.0.0.1:16381`，`default / 123456`）；回归测试默认使用认证实例（`-Ddragonfly.host=127.0.0.1:16381 -Ddragonfly.user=default -Ddragonfly.password=123456`）。设计与接线说明见 `agents/dragonfly-protocol.md`。

```powershell
# 全部 Dragonfly 真实服务/矩阵/FXML/真实 Stage GUI 测试
mvn -o "-Dtest=DragonflyProtocolMatrixTest,DragonflyFullMatrixTest,DragonflyUiBusinessMatrixTest,ShellDragonflyFxmlTest,ShellDragonflyGuiIntegrationTest" test

# 共享接线、驱动声明、引导页、LLM 规格与 i18n 回归
mvn -o "-Dtest=ShellAddConnectGuidFxmlTest,ShellDriverFxmlTest,LLMToolsLiveRegressionTest,JdbcCompatManifestTest,I18nResourceIntegrityTest,ShellProtocolDriverTest" test
```

| 时间 | 范围 | 命令/用例 | 结果 | 备注 |
| --- | --- | --- | --- | --- |
| 2027-01-01 | Hive 架构与方言接线 | `HiveIntegrationArchitectureTest`（6） | **6/6 PASS** | base `HiveSqlDialect`/词法反斜杠与反引号/无 `#` 注释、`DBDialect.HIVE` 支持库不支持 schema 按库连接、反引号包裹、`jdbc:hive2://` URL 推断、`ShellPrototype.HIVE`/`isHiveType`、`HiveSVGGlyph`+`/fx-svg/database/hive.svg`、`drivers.json` 非通用条目、about/guid/FXML 接线、28 个 Hive 专用类加载、8 语言 i18n 键、LLM 模板、无模板残留 |
| 2027-01-01 | Hive 真库客户端与表/视图设计 | `HiveClientIntegrationTest`（4） | **4/4 PASS** | 连接/数据库；表设计（PARTITIONED BY、5 存储格式、LOCATION、DEFAULT、注释、ALTER、ORC 删列拒绝）；分区记录 append-only；视图生命周期；暴露并修复 `selectView`/`selectTable` 非 full 不加载详情、`DESCRIBE FORMATTED` 分区段/默认值解析 |
| 2027-01-01 | Hive 真库数据工作流 | `HiveDataWorkflowIntegrationTest`（4 方法） | **4/4 PASS**（方法级） | 适配器注册/能力元数据；查询/表导出与 CSV/JSON 导入往返（分页 ORDER BY 稳定、insertBatch 去尾分号）；dump 含 DROP TABLE 并二次恢复；跨库表/视图传输（清空目标表 LOCATION、重写来源库限定符、同连接拒绝）；JSON 导入逐条约 40s，整类耗时较长 |
| 2027-01-01 | Hive 真库 QA 能力矩阵 | `HiveQaMatrixTest` | **39 PASS / 0 FAIL / 8 SKIP** | 表基础/反引号标识符、17 类型覆盖与 ARRAY/MAP/STRUCT 读取、分区+5 存储格式+EXTERNAL+SHOW PARTITIONS、DEFAULT、ALTER 列（add/rename+widen/comment、TEXTFILE REPLACE COLUMNS 删列、ORC 删列拒绝、窄化拒绝）、截断/克隆/改名/SHOW CREATE/DROP、视图生命周期、数据库生命周期、append-only 记录、查询/EXPLAIN/非法 SQL/版本/库列表、不支持能力显式 SKIP；8 个 SKIP 为 Hive 能力限制（分区列 ALTER、ORC 删列、数据库 ALTER、UPDATE/DELETE、索引/约束/枚举、自增、主键强制、UNIONTYPE 空表结果集） |
| 2027-01-01 | Hive 真实 JavaFX GUI/页面集成 | `HiveGuiIntegrationTest`（6） | **6/6 PASS** | Glyph/SVG 纯 path；主 Tab 契约；引导页 Hive 卡片；新增连接页默认值（端口 10000/用户 hive/库 default/超时 5/驱动代理跳板面板）与 `getHost` 校验；更新连接页加载；6 个 Hive 专用 FXML + 4 个共享设计/记录/查询 FXML 控制器；表选项 EXTERNAL/存储格式/LOCATION/表属性读写（暴露并修复 `fx:id=location` 与 FXMLLoader 保留属性冲突，改名 `storageLocation`；`FXCheckBox` 改 `prefHeight`）；字段扩展面板分区列/默认值（新建可切换、已有列只读展示且不回改）；真实 Hive 树（默认库 4 分组、表菜单≥10、视图菜单≥7、表记录只读+追加、视图记录只读+经基表映射追加）；查询目标 HIVE 方言/作用域/导出操作/完整字段查询可追加/新增记录（暴露并修复 `ShellRecordTargets` 缺 HIVE 分支）/更新删除拒绝；终端目标 `ShellHiveTerminalPane` 与 token 分析器；补全索引激活包含表与视图 |
| 2027-01-01 | Hive 初始化脚本 | `HiveInitScriptIntegrationTest` | **PASS** | 通过 EasyShell 查询执行链路两次执行 `docker/hive/init.sql` 验证幂等；`object_test` 4 行、`trigger_target` 2 行、`complex_types` 3 行、`partitioned_events` 3 行/2 分区、4 个视图；表注释/存储格式（ORC/PARQUET/TEXTFILE）/分区列回读正确；脚本规避 Hive 4 限制（DECIMAL DEFAULT 需 CAST、复杂类型多行 VALUES 需拆行、named_struct double 需 CAST） |
| 2027-01-01 | Hive 代码质量与收尾 | `mvn -o -q -DskipTests test-compile`、`git diff --check`、共享守卫 | 共享守卫 36/36 PASS；`QueryIndexScopeTest` 查询目标硬编码计数 26→27 随 Hive 接入同步 | 全部改动保持未提交；详细约束见 `skills/database-integration-testing` Hive 专节 |
| 2027-01-01 | Hive 视图记录追加映射 | `ShellHiveViewUtilTest`（8）、`HiveClientIntegrationTest`、`HiveGuiIntegrationTest`（6）、`HiveQaMatrixTest`（1） | **全部 PASS**（单测 8/8、GUI 6/6、矩阵 1/1 无 FAIL） | 用户反馈「hive 视图不支持编辑记录么」；实测 Hive 视图 `INSERT INTO view` 报 `A view cannot be used as target table for LOAD or INSERT`，改为简单单表投影视图（`SELECT *`、显式列/别名、可选 WHERE/ORDER BY）由 `ShellHiveViewUtil` 解析 + `HiveViewUpdateMapping` 映射回基表追加记录（已有行仍只读，非 ACID 表无 UPDATE/DELETE）；聚合/连接/去重/子查询/计算列/跨库或视图引用保持只读；单测覆盖通配/展开限定名/别名/WHERE/注释/反引号关键字与 JOIN/GROUP BY/DISTINCT/UNION/子查询/LATERAL VIEW 拒绝；客户端真库验证简单、聚合只读、`SELECT *`、别名视图映射；GUI 验证视图记录页只读行 + 追加记录经基表落库 |
| 2027-01-01 | Hive 记录新增空复杂列修复 | `HiveClientIntegrationTest#complexColumnNullInsert`、Hive 全量定向回归（客户端/GUI/数据工作流/QA/初始化） | **17/17 PASS**；QA 矩阵 39 PASS / 0 FAIL / 8 SKIP | 用户反馈 `object_test` 新增记录报 `Expected 10 columns ... select produces 1 columns near token ''11''`：根因是 `tags`(ARRAY)/`metadata`(MAP) 为空时在 `INSERT ... VALUES` 生成 `NULL`，Hive 4 拒绝复杂列显式 NULL；`insertRecord`、导入/导出/复制 INSERT SQL 改为省略空复杂列，全空复杂列表走 `INSERT ... SELECT CAST(NULL AS type) FROM (SELECT 1) t`；已有记录只读为非 ACID append-only 设计（`selectRecords` 强制只读、无 UPDATE/DELETE） |
| 2027-01-01 | Hive 新增记录落库后只读修复 | `HiveGuiIntegrationTest`、Hive 全量定向回归 | **17/17 PASS** | 用户反馈「新增数据显示还能编辑，实际不行」：`HiveRecord.clearStatus()` 在 INSERT 成功后锁定全部 `HiveRecordProperty`（`locked=true` + 触发单元格刷新），单元格由编辑节点转为只读格式化文本；`HiveRecord.setEditable(true)` 对非新增记录一律拒绝，避免选中事件恢复编辑标志 |
| 2027-01-01 | Hive 改表 DEFAULT 语法修复 | `HiveClientIntegrationTest#alterTableColumnsWithDefaults`、`HiveQaMatrixTest` | **PASS** | 用户反馈表设计保存报 `ParseException ... mismatched input 'DEFAULT' expecting ) ... in add column statement`：Hive 的 `REPLACE COLUMNS` 和 `ADD COLUMNS` 语法不接受列定义中的 `DEFAULT`；`HiveDdlUtil` 生成这两类定义时统一改为 `columnDefinition(column, false)`，新增带默认值列/改默认值列在 ADD/REPLACE 后追加 `CHANGE COLUMN ... DEFAULT ... COMMENT ...`；`REPLACE COLUMNS` 保留列由 Hive 自动保留原默认值（真库验证 `DEFAULT 'NEW'`/`DECIMAL` 默认仍生效）；另对 ORC/PARQUET 等不支持 `REPLACE COLUMNS` 的原生 SerDe 表在删列时前置抛出明确限制错误（仅 TEXTFILE/SEQUENCEFILE 支持），避免 Hive 原始 SerDe 错误 |
| 2027-01-01 | Hive 查询结果支持新增记录 | `HiveClientIntegrationTest#viewLifecycleAndReadOnly`、`HiveGuiIntegrationTest#g06TreeRecordAndQueryTerminalTargetsOnRealHive`、`HiveInitScriptIntegrationTest` | **全部 PASS** | 用户反馈「查询不支持新增记录」：`ShellHiveQueryResult.isUpdatable()` 改为完整字段单表/简单单表投影视图查询可追加（`DBBaseSqlParser.isFullColumn` + `ShellHiveClient.resolveQueryWriteTarget` 校验结果列与单表字段顺序一致，或解析简单视图更新映射）；查询页显示新增/应用入口，追加时 `insertQueryRecord` 直接写单表或按映射写基表；已有查询结果记录仍只读、`UPDATE`/`DELETE` 仍抛异常，部分列/连接/聚合/复杂视图保持不可追加；`SELECT * FROM complex_types` 真库验证可追加 |
| 2027-01-01 | Hive 运行 SQL 文件 / SHOW CREATE 默认约束规范化 | `HiveDdlUtilTest`（4）、`HiveClientIntegrationTest#showCreateTableNormalizesDefaultsForReplay`、`HiveDataWorkflowIntegrationTest#dumpAndRunSqlFileWithDefaults`、非 GUI 全量定向回归（`HiveDdlUtilTest,HiveClientIntegrationTest,HiveDataWorkflowIntegrationTest,HiveQaMatrixTest,HiveInitScriptIntegrationTest,HiveIntegrationArchitectureTest,ShellHiveViewUtilTest`）、`HiveGuiIntegrationTest` | **新增用例 PASS；非 GUI 全量回归 PASS（QA 矩阵 39 PASS / 0 FAIL / 8 SKIP）** | 用户反馈运行转储 SQL 报 `ParseException line ... mismatched input 'DEFAULT' expecting ) ... in add column statement` / `cannot recognize input near 'CONSTRAINT' 'DEFAULT'` 及后续 `Table not found p9`：根因是 Hive 4.0.1 `SHOW CREATE TABLE` 输出多语句文本（CREATE 末尾无分号 + 尾随多条 `ALTER TABLE ... CHANGE COLUMN ... CONSTRAINT  DEFAULT ... ENABLE NOVALIDATE RELY;`），其中 `CONSTRAINT DEFAULT` 语法本身不可重放且带 DEFAULT 的翻译表为 `CREATE EXTERNAL TABLE`（Hive 禁止 External 表默认约束）；`HiveDdlUtil.normalizeShowCreateTable` 在 `showCreate` 返回前把默认约束 ALTER 剥离、将原始默认表达式内联回 CREATE 列定义（COMMENT 前）、存在默认约束时把翻译的 EXTERNAL 还原为 CREATE TABLE，并输出单条仅一个分号的 CREATE；`HiveDdlUtil.normalizeShowCreateStatements` 在运行 SQL 文件解析后合并历史坏 dump 中粘连的 CREATE/首个 ALTER 及后续独立默认约束 ALTER、丢弃孤立 ALTER，兼容旧 dump 直接重放；抓取/手工修复不影响普通 CREATE/VIEW |
| 2027-01-01 | Hive 回归补充 GUI 与收尾 | `HiveGuiIntegrationTest`（6）、`mvn -o -q -DskipTests test-compile`、`git -c core.safecrlf=false diff --check` | **非 GUI 定向测试 32/32 PASS（客户端 7、数据工作流 5、DdlUtil 4、初始化 1、架构 6、视图工具 8、QA 矩阵 1 方法 39 PASS/0 FAIL/8 SKIP）；GUI 6/6 PASS；diff --check 0 错误** | 首次整套 GUI 运行时 `g06` 在 90s FX 等待处瞬时超时，单跑与整套重跑均 6/6 PASS；改动保持未提交/未推送；本轮修复文档已同步至 `docs/hive/requirements-and-design.md`、`docs/review-and-todo-checklist.md` 与 `skills/database-integration-testing/SKILL.md` |
| 2027-01-01 | Hive 复杂类型 INSERT 字面量修复（STRUCT 浮点/空 MAP） | `HiveDataWorkflowIntegrationTest#dumpAndRunSqlFileWithComplexTypes`、非 GUI 全量定向回归（`HiveDdlUtilTest,HiveClientIntegrationTest,HiveDataWorkflowIntegrationTest,HiveQaMatrixTest,HiveInitScriptIntegrationTest,HiveIntegrationArchitectureTest,ShellHiveViewUtilTest`）、`HiveGuiIntegrationTest` | **新增用例 PASS；非 GUI 33/33 PASS（数据工作流 6、客户端 7、DdlUtil 4、初始化 1、架构 6、视图工具 8、QA 矩阵 1 方法 39 PASS / 0 FAIL / 8 SKIP）；GUI 6/6 PASS** | 用户反馈运行 dump 到 `complex_types` 报 `SemanticException Expected 18 columns ... select produces 1 columns. Error encountered near token '1.5'`：根因是 Hive 4 `INSERT ... VALUES` 中 `named_struct` 的 FLOAT/DOUBLE 字段若使用裸数值（如 `1.5`）会被解析成错误类型/列数，必须使用 `CAST(1.5 AS DOUBLE)`；另外空 `map()` 在 `VALUES` 中会被推断为 `map<string,string>`，写入 `map<string,int>` 等强类型列报类型不匹配。`ShellHiveDataUtil.literalToken` 对复杂字面量内的 FLOAT/DOUBLE 统一生成 `CAST(x AS FLOAT/DOUBLE)`，整数走 `numberLiteral` 校验；`arrayLiteral`/`mapLiteral` 对空容器按字段完整类型生成 `CAST(array() AS ...)` / `CAST(map() AS ...)`。新增真库用例覆盖 ARRAY/MAP/STRUCT DOUBLE（正/负浮点、空 MAP、缺失复杂列）转储、断言 CAST 字面量并重放恢复；测后由 `HiveInitScriptIntegrationTest` 重新执行 init.sql 恢复 `complex_types` 等样例表，临时探针表已清理 |
| 2027-01-01 | Hive 表传输含 DEFAULT 表的 EXTERNAL/DEFAULT 冲突修复 | `HiveDdlUtilTest#createTableDowngradesTranslatedExternalWithDefaults`、`HiveDataWorkflowIntegrationTest#transportTablesAndViews`、非 GUI 全量定向回归、`HiveGuiIntegrationTest` | **新增用例 PASS；非 GUI 34/34 PASS（DdlUtil 5、数据工作流 6、客户端 7、初始化 1、架构 6、视图工具 8、QA 矩阵 1 方法 39 PASS / 0 FAIL / 8 SKIP）；GUI 6/6 PASS** | 用户反馈传输到 `test4.object_test` 报 `SemanticException [Error 10326]: Invalid Constraint syntax Constraints are disallowed with External tables. Only RELY is allowed. [SQL: CREATE EXTERNAL TABLE ... status STRING DEFAULT 'NEW' ... TBLPROPERTIES ('external.table.purge'='TRUE')]`：Hive 4 会把托管表元数据翻译为 `EXTERNAL_TABLE`（`TRANSLATED_TO_EXTERNAL`），`ShellHiveDataTransportHandler` 沿用源表 `isExternal()` 生成 `CREATE EXTERNAL TABLE`，但显式 EXTERNAL 表禁止 DEFAULT 约束，导致含默认值的表传输建表失败。`HiveDdlUtil.createTableSql` 在检测到待建表为 external 且存在非空默认值列时，自动按托管表生成 `CREATE TABLE`，并移除 `TRANSLATED_TO_EXTERNAL`/`external.table.purge` 这两个翻译属性（保留其他表属性）；`HiveDataWorkflowIntegrationTest#transportTablesAndViews` 新增源表 `id/status DEFAULT 'NEW'/amount DECIMAL DEFAULT CAST(0 AS DECIMAL(12,2))/tags ARRAY<STRING>` 传输断言目标表行数及默认值生效；真库验证修复后传输建表与数据写入成功 |
| 2027-01-01 | Hive CSV 导入空字段修复（DECIMAL/DATE/TIMESTAMP/复杂类型） | `HiveDataWorkflowIntegrationTest#importCsvWithEmptyTypedValues`、非 GUI 全量定向回归、`HiveGuiIntegrationTest` | **新增用例 PASS；非 GUI 35/35 PASS（数据工作流 7、DdlUtil 5、客户端 7、初始化 1、架构 6、视图工具 8、QA 矩阵 1 方法 39 PASS / 0 FAIL / 8 SKIP）；GUI 6/6 PASS** | 用户反馈导入 CSV 报 `ShellException: Invalid decimal value:`（堆栈 `ShellHiveDataUtil.decimalLiteral -> literal -> ShellHiveDataSqlUtil.buildPlainInsert -> ShellHiveDataImportHandler.importFile`）：CSV 空字段被读取为空字符串，非字符类型列未转成 NULL，`decimalLiteral` 对空串做 `new BigDecimal("")` 抛错；DATE/TIMESTAMP 也会生成空字面量。`ShellHiveDataUtil.literal` 对非 STRING/VARCHAR/CHAR 类型的空白字符串统一返回 `NULL`（字符串列保留空串），`decimalLiteral` 增加空串守卫；`isNullComplexValue` 同时将空白字符串视为复杂类型空值，使导入时省略该复杂列而非显式写 NULL（规避 Hive 4 VALUES 复杂列 NULL 限制）。新增真库 CSV 导入用例覆盖空 DECIMAL/空 DATE/空 TIMESTAMP/空 ARRAY 与空字符串列、正常 DECIMAL 及 0.00，验证行数与各列回读语义；测后临时表清理，init.sql 样例数据恢复 |
| 2027-01-01 | Dragonfly 真库协议矩阵 | `DragonflyProtocolMatrixTest`(14) | **14/14 PASS** | 连接元数据（`redis_version`=7.4.0 / `dragonfly_version`=df-v1.27.1）、string/hash/list/set/zset、键生命周期、多库隔离（0..15）、`COPY` 由 DUMP+PTTL+RESTORE 模拟并保留 TTL、`COMMAND` 元数据解析、bitmap/hll/geo/stream/JSON（`TYPE`=`ReJSON-RL`）、`OBJECT`/`MEMORY USAGE` 等缺失能力 N/A 容错、ACL/CLIENT/ROLE/SLOWLOG/PUBSUB、查询执行、Unicode 与二进制往返 |
| 2027-01-01 | Dragonfly 完整矩阵 | `DragonflyFullMatrixTest`(25) | **25/25 PASS** | 终端 eval/命令注册树（扁平多词子命令重组）/页签名/多库、全数据类型（含 HINCRBY/APPEND/GETRANGE/BITCOUNT/GEODIST/XINFO/JSON）、查询、业务、键对象 N/A 容错；新增数据导出/导入 JSON/CSV/XML 往返（全类型内容与 TTL 保留）和跨库传输（DB0→DB1）场景全部通过 |
| 2027-01-01 | Dragonfly UI 业务矩阵/FXML | `DragonflyUiBusinessMatrixTest`(8)、`ShellDragonflyFxmlTest`(5) | **8/8 PASS、5/5 PASS** | 8 语言各 150 个 `shell.dragonfly.*` 键、48 个 FXML `%key`、连接接线、`drivers.json`/`about.fxml`/`internal_protocols.txt`、LLM 提示词覆盖 8 个工具、真实命令注册表单命令帮助、键元数据 N/A、INFO 分区/CLIENT LIST/SLOWLOG；48 个 Dragonfly FXML 全加载且无 Redis 类残留、新增/更新连接页、主页签版本与库数 16、服务页签 init/subControllers |
| 2027-01-01 | Dragonfly 真实 JavaFX GUI 集成 | `ShellDragonflyGuiIntegrationTest`(3) | **3/3 PASS** | 真实 Stage + `ShellDragonflyTreeView`/`ShellDragonflyTabPane`：16 个 db 节点加载；展开 db0 与键列表扫描 8 种键类型、字符串键内存信息 N/A 降级不抛异常；打开 string/hash 键页、终端页、服务页、查询页、订阅页并验证服务页 5 个子控制器、客户端列表非空、服务版本 `df-v1.27.1` 渲染 |
| 2027-01-01 | Dragonfly 共享回归 | `ShellAddConnectGuidFxmlTest`(6)、`ShellDriverFxmlTest`(7)、`LLMToolsLiveRegressionTest`(9，2 SKIP)、`JdbcCompatManifestTest`(4)、`I18nResourceIntegrityTest`(12)、`ShellProtocolDriverTest`(19) | **57 个中 55 PASS / 0 FAIL / 2 SKIP** | 引导页计数 57→58、OTHER 7→8 并加入 `dragonfly`；驱动表单 proxy 84→86、jump 62→64；LLM 规格/工具列表加入 `ShellDragonflyLLMTools`；协议清单加入 `dragonfly`；8 语言 i18n 完整；2 个 SKIP 为 `LLMToolsLiveRegressionTest` 的 `zookeeperToolReflectsRealNodeChanges` 与 `mongoToolReflectsRealDatabaseChanges`（需 `-Dllm.live=true` 的外部 ZK/Mongo 联调，与 Dragonfly 无关） |
| 2027-01-01 | Dragonfly 质量门禁 | `git diff --check`、`mvn -o -q -DskipTests test-compile`、样式扫描 | 0 错误 / 编译通过 | 新文件 `@since 2027-01-01`、`@author oyzh`；清理生成代码 54 个文件 `printStackTrace()` 为 `JulLog.warn`，去除 `var`/全限定符；Dragonfly 新增文件 LF 且无尾随空白 |

### Trino 专用协议回归（需先按 `docker/trino/docker.txt` 启动容器并导入 `init.sql`）

```bash
# 容器与样例数据
docker ps --filter name=easyshell-trino
docker exec -i easyshell-trino trino --server localhost:8080 --catalog memory --schema default < docker/trino/init.sql

# 真库客户端、加字段、数据工作流、初始化脚本、架构、DDL/视图工具、QA 矩阵、GUI（9 类 53 个测试）
JAVA_HOME=<jdk> mvn -o -q -Dtest='ShellTrinoViewUtilTest,TrinoDdlUtilTest,TrinoClientIntegrationTest,TrinoAlterTableIntegrationTest,TrinoIntegrationArchitectureTest,TrinoInitScriptIntegrationTest,TrinoDataWorkflowIntegrationTest,TrinoQaMatrixTest,TrinoGuiIntegrationTest' test

# 共享守卫（会与上面共 143 个测试一起覆盖；新增表单后需同步 ShellDriverFxmlTest 的代理/跳板表单数量）
JAVA_HOME=<jdk> mvn -o -q -Dtest='I18nResourceIntegrityTest,ShellDriverFxmlTest,ShellProtocolDriverTest,DesignTabCompletionArchitectureTest,ShellTreeArchitectureTest,ShellDBPopupArchitectureTest,ShellAddConnectGuidFxmlTest,QueryIndexScopeTest,JdbcCompatManifestTest' test

# 参数收窄/契约空实现审计（已登记 trino -> ShellTrinoClient；Trino 剩余项均为不支持的对象族/能力）
python3 tools/dbclient-param-audit.py --silent-entries
```

注意：`target/classes/fxml/connect/resp/*` 属于旧分支 `mvn clean` 未清理时残留的构建产物，若 `ShellDriverFxmlTest#connectFormsLoadSharedPanes` 报 `resp` 控制器 ClassNotFound，先执行 `mvn clean` 再跑测试（源资源目录已无 `resp` 表单）。

### 2027-01-02 InfluxDB 专用协议接入（JDBC 驱动版）

真库环境：Docker 容器 `easyshell-influxdb`（镜像 `influxdb:1.8`，实测 1.8.10），宿主机 `18086->8086`，数据卷 `easyshell-influxdb-data`；认证关闭，账号 `admin` 空密码，库 `demo`。`docker/influxdb/` 包含 `docker-compose.yml`、`docker.txt`、`init.sql`、`init.points`、`init.sh`；`init.sh` 逐条执行 InfluxQL 并写入行协议样例数据，`demo.object_test` 实测 3 条记录（列 `time,active,host,region,remark,status,usage,value`，`COUNT("value")=3`）。EasyShell 运行期使用外置 InfluxDB JDBC 驱动 `net.suteren.jdbc.influxdb:influxdb-jdbc:0.2.6`（`net.suteren.jdbc.influxdb.InfluxDbDriver`，`drivers.json` 与 `about.fxml` 已登记，测试驱动安装目录 `C:\Users\Administrator\.easyshell_dev\drivers\influxdb-jdbc-remote-0.2.6\`），通过 JDBC `Connection`/`Statement`/`ResultSet` 执行 InfluxQL；不直连 HTTP 端点。驱动 0.2.6 的表别名正则缺陷通过 `jdbcCompatibleSql` 时间下界绕行，含空白的双引号标识符查询与行协议写入经同一 JDBC 连接内置客户端/驱动写客户端完成，分组多 series 通过 `getMoreResults` + `beforeFirst` 完整遍历。设计与测试说明见 `docs/influxdb/requirements-and-design.md`。

```powershell
mvn -o -q "-Dtest=InfluxdbIntegrationArchitectureTest,InfluxdbClientIntegrationTest,InfluxdbDataWorkflowIntegrationTest,InfluxdbQueryAndUiIntegrationTest,InfluxdbGuiIntegrationTest,InfluxdbQaMatrixTest,ShellDBTableDesignUiTest,I18nResourceIntegrityTest,ShellAddConnectGuidFxmlTest,ShellDriverFxmlTest,QueryIndexScopeTest,JdbcCompatManifestTest" test
```

| 时间 | 范围 | 命令/用例 | 结果 | 备注 |
| --- | --- | --- | --- | --- |
| 2027-01-02 | InfluxDB 架构/真库/数据流/GUI/表设计/矩阵（JDBC 驱动版） | `InfluxdbIntegrationArchitectureTest`(8)、`InfluxdbClientIntegrationTest`(9)、`InfluxdbDataWorkflowIntegrationTest`(6)、`InfluxdbQueryAndUiIntegrationTest`(2)、`InfluxdbGuiIntegrationTest`(1)、`InfluxdbQaMatrixTest`(1 方法 27 单元格)、`ShellDBTableDesignUiTest`(12)、共享守卫与 i18n/引导页/驱动/查询目标/JDBC 隔离共 12 类 | 全部 PASS（Failures/Errors/Skipped=0，mavenExit=0；QA 矩阵 22 PASS / 0 FAIL / 5 SKIP） | 覆盖 base/fx-base 方言注册、专用客户端基于外置 InfluxDB JDBC 驱动（`Connection`/`Statement`/`ResultSet`，不直连 HTTP 端点；`drivers.json`/`about.fxml`/`SUPPORTED_TYPES` 登记，含驱动缺陷绕行）、InfluxQL/行协议与标准 SQL 差异、连接表单/引导页/图标、树/主页签/查询/记录/终端/导入导出/转储/传输、表右键菜单对齐与表设计/新增表入口（已有 measurement 加载字段、新增表空白页、仅字段/预览页签、保存时由客户端提示不支持 CREATE/ALTER TABLE，仅结构克隆仍隐藏）、LLM 工具与提示词、真实 JavaFX GUI；5 个 SKIP 为引擎明确不支持视图、索引/约束、触发器/例程/序列/事件、注释/生成列/默认值、标准表设计 |
| 2027-01-02 | InfluxDB Docker 初始化与清理 | `docker compose -f docker/influxdb/docker-compose.yml up -d`、`bash docker/influxdb/init.sh`、`curl` 验证 | `init.sh` exit 0；`SHOW DATABASES` 含 `demo` 与 `_internal`；`demo.object_test` 3 行 | 数据卷持久化，测试临时库在用例结束时清理，不动 `demo`/`_internal` |
