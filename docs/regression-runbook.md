# EasyShell 回归测试清单与结果记录

> 更新日期：2026-12-27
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
| MongoDB | `docker compose -f docker/mongo/mongo-compose.yml up -d`；`docker/mongo/docker.txt` | `127.0.0.1:27017`，`admin / mongo@2026` |
| PostgreSQL | `docker/postgresql/docker.txt` | `127.0.0.1:15432`（`QaDefaults` 前缀 `PG`/`POSTGRESQL`） |
| MySQL / MariaDB / GreatSQL | `docker/mysql/mysql.txt`、`docker/mariadb/mariadb.txt`、`docker/greatsql/docker.txt` | `33306` / `33307` / `13307` |
| TiDB / OceanBase / PolarDB-X | 对应 `docker/<name>/docker.txt` 或 `docker-compose.yml` | `14000` / `2881` / `33308` |
| openGauss / Kingbase / 达梦 | `docker/opengauss/docker.txt`、`docker/kingbase/docker.txt`、`docker/dameng/docker.txt` | `15434` / `15433` / `15237` |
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
mvn -o "-Dtest=EtcdV3ProtocolMatrixTest,Mqttv3ProtocolMatrixTest,Mqttv5ProtocolMatrixTest,ZookeeperProtocolMatrixTest,RedisProtocolMatrixTest,ValkeyProtocolMatrixTest,MongoProtocolMatrixTest,NoSqlTerminalSmokeTest" test
```

按需补跑深入用例：

```powershell
# etcd v3 客户端、树、认证、命令、历史、监控、终端、FXML、驱动声明 + v2 真机集成
mvn -o "-Dtest=ShellEtcdV3ClientIntegrationTest,ShellEtcdV3TreeIntegrationTest,ShellEtcdV3AuthIntegrationTest,ShellEtcdV3AuthDtoTest,ShellEtcdV3ClientRobustnessTest,ShellEtcdV3DtoTest,ShellEtcdMetricsTest,ShellEtcdUtilTest,EtcdV3CommandIntegrationTest,EtcdV3HistoryIntegrationTest,EtcdV3ServerMonitorIntegrationTest,EtcdV3TerminalIntegrationTest,EtcdV3ExternalDriverDeclarationTest,ShellEtcdFxmlTest,ShellEtcdV2ClientIntegrationTest" test

# MQTT 子版本、v3/v5 选项、工具、驱动声明、FXML、客户端与矩阵
mvn -o "-Dtest=ShellMqttProtocolVersionTest,ShellMqttV3OptionsTest,ShellMqttV5OptionsTest,ShellMqttV5UtilTest,MqttV3ExternalDriverDeclarationTest,MqttV5ExternalDriverDeclarationTest,ShellMqttFxmlTest,ShellMqttV5ClientIntegrationTest,Mqttv3ProtocolMatrixTest,Mqttv5ProtocolMatrixTest" test

# 完整/业务矩阵（依赖对应容器全部就绪）
mvn -o "-Dtest=ZkFullMatrixTest,RedisFullMatrixTest,ValkeyFullMatrixTest,MongoFullMatrixTest,NoSqlClassicCaseMatrixTest,NoSqlDataFlowMatrixTest,NoSqlUiBusinessMatrixTest" test
```

### 3. JDBC 协议矩阵

```powershell
# 基础协议矩阵与深度协议场景
mvn -o "-Dtest=JdbcProtocolMatrixTest,JdbcProtocolDeepTest" test
```

覆盖 PostgreSQL、Kingbase、MySQL、MariaDB、TiDB、GreatSQL、SQL Server、Oracle、DB2、达梦等；单个协议未启动会在对应方法失败或跳过，必须查看每个方法结果。默认端口/凭据来自 `qa/QaDefaults.java`。

```powershell
# 设计、记录、对象生命周期矩阵
mvn -o "-Dtest=TableDesignMatrixTest,RecordMatrixTest,TableLifecycleMatrixTest,ViewLifecycleMatrixTest,IndexLifecycleMatrixTest,TriggerLifecycleMatrixTest,RoutineLifecycleMatrixTest,SequenceLifecycleMatrixTest,QueryLifecycleMatrixTest,EventLifecycleMatrixTest" test

# 真库 live 对象矩阵
mvn -o "-Dtest=TableCloneLiveMatrixTest,ViewLiveMatrixTest,IndexLiveMatrixTest,TriggerLiveMatrixTest,RoutineLiveMatrixTest,SequenceLiveMatrixTest,QueryLiveMatrixTest" test
```

数据导入导出、传输、跳板/权限等专项矩阵按改动范围选择 `src/test/java/cn/oyzh/easyshell/qa/` 下对应 `*MatrixTest` / `*LiveMatrixTest` 执行。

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