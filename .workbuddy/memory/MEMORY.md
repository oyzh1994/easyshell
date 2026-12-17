# easyshell 项目长期记忆

> 详细场景、夹具、基线、反向验证见 `skills/database-integration-testing/SKILL.md` 与 `references/object-lifecycle-integration-matrix.md`；当天细节见 `.workbuddy/memory/YYYY-MM-DD.md`。本文件只保留硬性规则和最高频坑。

## 协作与验证（硬性）
- 禁全量 `mvn test`；只跑定向 `mvn -o -Dtest=A,B,C test`。未经明确指令禁止 commit/push；授权只对应一次提交，提交前汇报范围。
- 不删旧代码：整段 `//` 注释并写取代说明；架构断言前 stripComments。旧页原目录全文注释。
- 改 `base-common/base-i18n/base-zookeeper/fx-db` 后在 base 仓库 `mvn -o -pl <模块> -am -DskipTests install`；改 `fx-base` 后 `mvn -o -pl fx-plus -am -DskipTests install`；easyshell 依赖改动后必须装本地再验。
- `-Dtest=` 仍编译全部测试源码；陈旧测试用 `-Dmaven.test.skip=true` + javac/JUnitCore 单跑。真库按 seed provider id 取驱动，缺失放 jar+meta.json 到 `~/.easyshell_dev/drivers/<id>-remote-<version>/`；独立 live 测试调 `qa.JavaFxToolkitSupport.ensureStarted()`。
- IDEA JPS 与 Maven 争用 `target/classes` 会造成 class 缺失/损坏或测试假绿；源码改完串行 clean/compile，勿强杀 IDEA。反向验证必须让关键断言精确 expected/actual 失败，恢复后全绿。

## 架构与 UI
- 9 个 JDBC 方言迁 `cn.oyzh.easyshell.<feature>/<layer>`；DBClient 按方法名+形参精确覆写；SQLServer 无会话级 schema；关库/模式走 `ShellDBScopeTabUtil.scopeTabs()`；DDL 成功后刷新 queryArea/target。
- 公共设计页：`ShellDBTableDesignTab`、公共视图页、公共函数/过程页、公共序列页。H2 序列/函数/过程现已统一到公共页；H2 例程共用节点按分组类型分派菜单/信息页，DDL 走 `H2RoutineSqlGenerator`；高级面板由 `ShellDBTreeItem#functionAdvancedFxml/procedureAdvancedFxml` 提供，保存前经 `ShellDBRoutineAdvanced.validate` 校验。
- 右键菜单：每次右键新建独立 `FXContextMenu`，隐藏旧菜单后只 `setContextMenu(null)`，禁调 `clearContextMenu()`；菜单项由节点持有，需 `setDestroyItemsOnHide(false)`；右键按事件命中单元格取节点（`contextMenuTargetItem`），发现空事件目标用行号兜底；filter 整段 `try/finally{e.consume();}`。详见矩阵 §47.1/§47.2。
- 右键回归必须用 `javafx.scene.robot.Robot` 发真实鼠标事件；手工构造 `ContextMenuEvent` 会绕过平台 pick 链路导致「测试绿、实测错」。真实事件目标是单元格内部节点，须上溯到 TreeCell；窗口稳定后再取 `localToScreen` 坐标，多 Stage 用例单独运行。
- JavaFX 同类的多个用例各建 Stage 时后续 `Platform.runLater` 可能不执行；合并为单 FX runnable。`StageManager.showMask` callback 在后台线程，设计页读写控件须 `FXUtil.runWait(...)`。
- 重命名 tree/tab 一致性：tab 加 `reloadRenamed(newName)`，controller 先 setName（表=tableName/originalName，H2 例程/序列=originalName，事件=event）+`newData=false` 再 `initInfo()`，禁 closeTab。
- 可搜索+可选择输入框统一用 `SelectTextFiled<T>`；覆写 `onTextChanged`（containsIgnoreCase）并用 `selectedItemChanged(Consumer<T>)` 回调；后台初始化候选须 FXUtil.runWait。

## SQL 生成与方言坑
- H2/SQLite 所有有效 `*SqlGenerator` 必须继承 `DBSqlGenerator`，静态入口只构造实例；H2 例程用 `H2RoutineSqlGenerator` + function/procedure 的 Create/Alert 子类。
- 序列原对象必须随 `DBSequenceAlertParam.originalSequence` 经 `DBClient.alertSequence` 传入；H2 client 禁止私有回读 fallback。
- H2 单库多模式：`client.schema()` 固定 PUBLIC，业务对象常在 DEMO。外键引用 schema 回退链为 显式→schema→dbName→连接默认 schema；视图创建/修改必须在视图所属 schema 下执行；查询分组挂在模式节点，保存/回读/upsert 统一 `(dbName=库名, schema=模式名)`；补全索引遍历所有用户 schema，`indexScope=null`，qualifier 禁用 SQLite 的 `main`。
- 表变更判定用 `isXxxChanged()` 非 `hasXxx()`；空注释归一 null；DBFiledTypeComboBox 忽略大小写。纯库级外键 dbName 填库名，库+模式填 schema，且 `selectColumns/selectTablesSimple` 的 dbName 留空。
- DB2：DROP/类型/长度/精度/生成变更触发 REORG PENDING，REORG 在列变更后索引前；`ADMIN_CMD` 用 execute()；主键/唯一键 NOT NULL；catalog 回退 null 且关闭前提交；索引只普通+CLUSTER；RESTRICT≠NO ACTION；标量函数返回值在 SYSCAT.ROUTINEPARMS 是 ORDINAL=0/ROWTYPE='C'；LUW 11.5.8 例程不支持 AUTHID/SQL SECURITY。
- 达梦：DDL 隐式提交不可回滚，约束变更必须「先建后删」的反向防护（检查临时名、触发器 CREATE OR REPLACE、索引 CREATE OR REPLACE INDEX、外键临时名 ADD→校验→必要时 DROP/RENAME）。位图内部表 `BM$_` 从 selectTables/selectTriggers 源头过滤（普通表也 IOT_TYPE='IOT'，不能按 IOT 过滤）；自引用 FK 内部触发器 `SREF_CON_TRIG..._AS` 须在数据落盘/运行文件全程 DISABLE→ENABLE，不能按批次；系统索引 `INDEX<数字>` 不能当普通索引导出；转储外键表排序传 `(null, schema)`；dumpSequence 走 normalizeSequenceCreateDdl。
- SQLite 删列重建过滤 isDeleted()；CHECK/FK 走 table.constraints，索引/触发器走 definition；DDL 参与事务且自动提交连接不能 commit。PG 失败语句致事务 aborted 故唯一表名不预 DROP；money setString；序列 SELECT LAST_VALUE 无 ORDER。SQLServer DROP VIEW 不带库名、中文列 NVARCHAR、双连接 READ_UNCOMMITTED、truncate 先查 isAutoIncrement 再 RESEED。
- 转储→运行SQL：模式级方言 `selectForeignKeyTables(database, schema)` 必须传 `(null, schema)`；运行文件异常只进 messageHandler，矩阵须收集消息断言零异常。
- `connectByDatabase()=true` 仅 SQLServer/MySQL/MariaDB；只有 SQLServer 是「按库连接 + SCHEMA 作用域」错位。凡按对象 dbName 建连接读/改对象，selectXxx 与 helper 必须对称回填或传入 `setDbName(param.getDbName())`+schema；契约测试不能用 `setDatabase(目标库)` 掩盖 bug。外键「被引用模式」getter 只回退 显式→schema，禁止回退 dbName。
- 记录过滤器 `value()` 的 valueBox==null 必须返回 `setValue()`；`executeSql()` 保存并恢复 autoCommit，执行期自动提交；方言差异收在 DialectProfile/RecordDriver，别散落 driver.id()；query-timeout 探针用元数据 getDatabaseProductName。

## 数据与 QA harness
- 查询：doRun/explain 用 `hasQueryResult(isSuccess&&!columnList().isEmpty())` 开结果 tab；补全索引用 CAS `tryBeginLoad/endLoad` 防按键堆积，refreshIndex 强制刷新不走 CAS。H2 schema 前缀补全仍未支持。
- `qa/DbDriver+Scenario+CoverageMatrix+ScenarioAssert` 的 PASS/FAIL/SKIP 无静默跳过；连接从导出 json 注入 env，密码不回显；达梦 schema 用 `prop("dameng.schema","DAMENG_SCHEMA",USER)`。非 SQL 数据流转矩阵 `qa/nosql/full/NoSqlDataFlowMatrixTest`。
- 跳板/代理与受限子用户真库矩阵：`qa/network/DbJumpProxyLiveMatrixTest`（7 方言×直连/1级/2级跳板/4 代理，H2 非直连 SKIP）、`qa/permission/SubUserPermissionLiveMatrixTest`（8 方言最小权限+合理权限错误）；SOCKS5 握手 IP 字面量必须用 ATYP 0x01/0x04 且 readFully 完整消费响应；DB2 子用户需容器 useradd，PG 删角色前 `DROP OWNED BY`；`DBQueryResults.isSuccess()` 不含单语句失败须逐 result 检查。详见 skill 与矩阵 §57/§58。
- H2 SQL 拆分：Java 源码 `$$...$$` 块由 dollar quote 保护，不能再叠加 routineMode；H2SqlDialect 使用 `SqlLexicalProfile.H2`。
- Oracle：例程签名类型 BIGINT→NUMBER、JSON→CLOB（不能是受约束的 NUMBER(19)），BIGINT 返回值须 `ALL_OBJECTS.STATUS=VALID` 验收；编译异常附 ALL_ERRORS；函数 create 用 `CREATE OR REPLACE FUNCTION`；`selectFunctionsSimple(full=false)` 不用 null 覆盖 params/returnParam/definition。
- i18n：easyshell 用 ascii+\uXXXX+LF+%s，base-i18n 用 latin-1+CRLF+{0}，8 语言；新增 FXML 文案必须同步 8 个资源包。

- IPMI 标签页双 Tab：`ShellIpmiTabController`（`ShellParentTabController`）经 `fx:include` 管 `ShellIpmiTermTabController`/`ShellIpmiDeviceTabController`（`SubTabController`）；`FixedTab` 根无 `getStylesheets()`，CSS 加到 `root.getContent()`；FXML 用 `HBox.hgrow` 必须 import `javafx.scene.layout.HBox`。设备页查询用 `StageManager.showMask` 后台 + `FXUtil.runWait` 更新 UI，`replaceClient` 的 UI 更新也要 `FXUtil.runWait`。

- IPMI SOL 负载独占：同端点旧客户端未关闭会导致新客户端 `in use by another session`；`ShellIpmiClient` 用进程内 `ACTIVE_CLIENTS` + `openSolConsole` 冲突时释放同端点旧客户端 SOL/会话后重试，`close()` 幂等同步。终端刷新须先关闭旧终端并 `IOUtil.close(oldClient)` 再启动新客户端。

- IPMI 连接表单：`hostIp` + `hostPort`（默认 623）拆分，保存仍拼 `host:port` 存 `ShellConnect.host`（IPv6 加方括号）；高级选项（加密套件默认 3/可选 2,3,7,8,11,12,16,17、特权级别 Administrator/Operator/User、消息超时 200-30000ms、重试 0-10）存 `ShellConnect.extras`（键 `ipmiCipherSuite/ipmiPrivilege/ipmiRetries/ipmiMessageTimeout`，读写统一走 `ShellIpmiOptions`），不扩展连接表字段；测试连接失败由 `IpmiDiagnosis` 分类（认证/套件不匹配/超时/端口不可达）并给出 8 语言排查建议（`IpmiDiagnosis.advice`）。
- IPMI P1 维护与趋势（2026-12-18）：`ShellIpmiClient` 新增 `selfTest()/coldReset()/warmReset()`（0xC1→null 或抛 `UnsupportedOperationException`，冷热复位需确认）、`watchdog()/setWatchdog(...)/stopWatchdog()/resetWatchdog()`（Set 0x06/0x24 固定 6 字节 小端 countdown×100ms；ipmi_sim 只接受 action=0，其他动作回 0xCC；Reset 0x06/0x22 在模拟器 cc=0）；设备页新增「BMC 维护」「传感器趋势」子页（`IpmiSensorTrend` 每传感器环形缓冲 120 点，自动/手动刷新采样，`FXLineChart` 展示）。`IpmiSensorTrend`/`IpmiP1SupportTest`/`ShellIpmiConnectSupportTest` 覆盖选项与解析。
## 通用 JDBC 兼容驱动坑
- ClickHouse 驱动不支持 `setAutoCommit(false)`，代理包装成 `UndeclaredThrowableException`（message=null 会让 `DBQueryResults.isSuccess()` 假绿、results 为 null）；`ShellJdbcClient.executeSql` 必须捕获并按自动提交继续，回滚也要捕获任意 `Exception`，异常消息为空时回退类名。
- openGauss/Kingbase 的 `isValid` 复用带 queryTimeout 的 PreparedStatement，`killTimerTask` 偶发互锁导致测试永久挂住；`ShellJdbcConnManager` 对 `jdbc:opengauss:`/`jdbc:kingbase8:` 只做 `isClosed()` 校验（jstack 证据：`PgStatement.killTimerTask` TIMED_WAITING）。
- OceanBase JDBC 必须带 `?socketTimeout=60000`（默认 10s 在 Windows overlayfs 下 DDL 偶发 `Connection timed out`）；MINI 模式 `OB_MEMORY_LIMIT=5G` 只够 sys+test 两个 2G 单元，DDL 报 `-4013`，需 6G 并对已有卷 `ALTER RESOURCE UNIT test_unit MEMORY_SIZE='3G'`。
- 金仓社区镜像仅 `DB_MODE=sqlserver`：`TIMESTAMP` 改 `DATETIME`、无 BLOB/MySQL 式 `COMMENT =`，二进制用 `decode(...,'hex')::varbinary`；openGauss 用 `COMMENT ON TABLE` 与 BYTEA/JSON。
- Trino：memory/tpch catalog 只支持 autocommit 写入，驱动却接受 `setAutoCommit(false)`（ClickHouse 的异常捕获法无效）→ `beginTransaction` 按 metadata 产品名含 trino 跳过事务（新增 `isAutocommitOnlyProduct`）。**纯数字版本**：`DriverLayout.VERSION_VALUE` 的点号段为 `{0,5}`（原 `{1,5}` 导致 Trino 435 被 normalize 成 unknown），已支持纯数字大版本；目录/meta/latestVersion/test 统一用真实版本 `435`，不要再退回 `435.0` 权宜之计。改 base-common 后须 `mvn -o -pl base-common -am -DskipTests install`。
- TDengine 3.6.0：WebSocket 驱动 `com.taosdata.jdbc.ws.WebSocketDriver` 只接受 `jdbc:TAOS-WS://`（非 TAOS-WebSocket），dist 用 classifier `@dist`；CLI stdin 管道导入逐字符解析致 USE 失效，须 `taos -s` 逐条全限定执行，时序表首列必须 TIMESTAMP。容器坑：镜像 fqdn 写死 buildkitsandbox（FQDN 错删 /var/lib/taos/* 重建），磁盘 >95% 触发 `minimalDataDirGB=2.0` 拒建表（taos.cfg 调 minimalDataDirGB 0.1 + diskUsageThreshold 0.99 后 restart）。
- Derby 10.17：SPI 驱动类 `org.apache.derby.iapi.jdbc.AutoloadedDriver`（EmbeddedDriver 已移出主 jar），`StandardException` 拆到 derbyshared（meta.json depFiles 必带 derbyshared jar）；别名列名默认大写需 `AS "c"`；嵌入式无容器 `jdbc:derby:memory:xxx;create=true`。
- 国内 Docker 镜像源 `docker.m.daocloud.io` 可拉 trino/tdengine/influxdb/opengauss/oceanbase/kingbase/clickhouse 等；Firebird/CockroachDB/CrateDB/Doris/Presto 在该源 manifest FAIL。
- IPMI 模拟器电源/识别灯：`ipmi_sim` 未配 `lan.conf` 的 `chassis_control "<prog> 0x20"` 时 Chassis Control(0x02)/Identify(0x04) 一律回 `0xCC`；`docker/ipmi/chassis_control.sh` 实现 `get power|boot`、`set power|reset|shutdown|boot|identify`（状态在 `/var/ipmi_sim/chassis/`，初始关机；`identify` 实参可能为合并的 `"<interval> <force>"`）。`PowerCycle` 是模拟器先 `set power 0` 约 1s 后再 `set power 1`，设备页/测试刷新状态前须等待重新上电（UI `awaitPowerCycle` 最多 5s）；`Get Chassis Status` 只回 3 字节，`identifyState()` 为 empty。

- IPMI 模拟器 FRU/SEL：`sim.emu` 的 `mc_add_fru_data ... file 0 "/etc/ipmi/fru.bin"` 路径必须加引号；FRU 板卡区前缀 4B（语言+3B mfg 时间），区域长度为 8 倍数+校验和。`sel_add`/Add SEL Entry 都会被 SEL 时钟覆盖时间戳，须在 entrypoint 用 `sel_seed.sh` 先 Set SEL Time(0x0A 0x49) 再 Add SEL Entry(0x0A 0x44)，结束恢复当前时间；`sel_seed.sh` 须幂等（重启已有 SEL 时跳过追加但必须重设 SEL 时钟为当前时间，否则 ipmi_sim 重启后回到 Pre-Init 计时）。电源/复位事件由 `chassis_control.sh` 异步写 SEL（`log_sel` 后台 sleep 0.3s 再 lanplus raw 0x0a 0x44，因 ipmi_sim 同步调用脚本，直接发会自锁）：reset（开机时）→ `0x1d 0x01 0x6f 0x01`（Initiated by hard reset），power 0/shutdown → `0x09 0x01 0x6f 0x00`（Power off/down），power 1 → `0x1d 0x01 0x6f 0x00`（Initiated by power up）；仅状态变化时记录，PowerCycle 产生 off + power up 两条。

- IPMI 会话保活/超时：`ipmi_sim` 会话约 30s 空闲过期，`ipmi-java` 默认 keepAlive 30s 会踩边界（31s 后首包超时），`ShellIpmiClient` 必须 `keepAlive(10s)` + 短 messageTimeout/重试（2s×2）+ 操作总 timeout≥20s；首次连接校验需单独受调用方 timeout 约束（`validateConnection`）。`SolConsole` 去活导致终端线程结束时，`ShellIpmiTtyConnector.close()` 只能 `releaseSolConsole()`，禁止关闭共享 `ShellIpmiClient`（否则后续管理操作全报 `IPMI client is not connected`）。

- IPMI 功能迭代（服务器页）：顶层 tab 顺序服务器在前/终端在后，新功能全在服务器页内（子页传感器/FRU/SEL/启动与维护/原始命令 + 软关机/POH/重启原因/BMC 时间/导出 HTML 报告/自动刷新）；终端工具条清屏+导出会话日志（`ShellIpmiTtyConnector.getSessionLog()` 上限 256K）。`ShellIpmiClient.clearSel()` 的 Clear SEL 第 6 字节必须 `0xAA`（`0x00` 仅查进度不清空），raw 非 0 完成码需手动判断；`ipmi_sim` Boot Options 参数 5 Get 数据 selector 在 data[3]、flags 在 data[2]（模拟器不回显 valid/persistent，只回读设备选择）；`poh/restartCause` 0xC1 返回 null 优雅降级。测试：`IpmiTest` 14 项、`IpmiProtocolMatrixTest` 15 场景、`ShellIpmiTabFxmlTest` 校验 Tab 顺序/新控件/8 语言标签。
- IPMI 原始命令历史本地持久化：`t_ipmi_raw_history`（`ShellIpmiRawHistory`/`ShellIpmiRawHistoryStore`，`MAX_SIZE=50`，按连接 `iid` 隔离，`saveCommand` 去重置顶 + `saveTime=max(now,latest+1)` 严格递增 + 超限驱逐最早记录）；`ShellIpmiDeviceTabController.init(client)` 调 `loadRawHistory()`。`ShellIpmiRawHistoryStoreTest` 2 项覆盖持久化/去重/隔离/驱逐。
- IPMI 自动刷新须同时判断设备子标签 `root.isSelected()` 与顶层 IPMI 标签 `getTab().isSelected()`（`onTabInit` 订阅 selectedProperty，切换标签暂停/恢复）；`ShellIpmiClient.bootSetting()` 非 0 完成码返回 null。
