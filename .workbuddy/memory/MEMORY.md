# easyshell 项目长期记忆

> 细节见 `skills/database-integration-testing/SKILL.md`、矩阵 `references/object-lifecycle-integration-matrix.md`、`docs/access/`；当天见 `.workbuddy/memory/YYYY-MM-DD.md`。

## 硬性规则
- 禁全量 `mvn test`；只跑定向 `mvn -o -Dtest=A,B test`。未经明确指令禁 commit/push；授权仅限一次提交且提交前汇报范围。
- 不删旧代码：整段 `//` 注释并写取代说明；架构断言前 stripComments。
- 改 base 模块 → base 仓 `mvn -o -pl <mod> -am -DskipTests install`；改 fx-base → `mvn -o -pl fx-plus -am -DskipTests install`。
- IDEA JPS 与 Maven 争 `target/classes`；源码改完串行 compile；反向验证须精确 expected/actual 失败后恢复全绿。

## 架构与 UI
- 9 个 JDBC 方言在 `cn.oyzh.easyshell.<feature>/<layer>`；DBClient 按方法名+形参精确覆写；关库/模式走 `ShellDBScopeTabUtil.scopeTabs()`。
- 公共设计页 `ShellDBTableDesignTab`/视图/函数过程/序列页；重命名用 `reloadRenamed(newName)`+`newData=false`+`initInfo()`。
- 右键菜单每右键新建 `FXContextMenu`，隐藏后只 `setContextMenu(null)`（禁 `clearContextMenu()`）；项 `setDestroyItemsOnHide(false)`；回归用 FX Robot 真实鼠标事件。
- 同类多用例各建 Stage 时后续 `Platform.runLater` 可能不执行 → 合并单 FX runnable；`showMask` callback 后台线程用 `FXUtil.runWait`。
- 可搜索下拉统一 `SelectTextFiled<T>`；数据工作流库/模式下拉 `ShellDataDBComboBox` 单候选（SQLite/Access）自动选中首项。
- IPMI 看门狗：`setWatchdog` 启动须置 Timer Running 位 0x40（`IpmiWatchdog.USE_FLAG_RUNNING`），停止不置；`ipmi_sim 1.0.13` 只接受 action=0 且 pre=0 的 Set Watchdog（其余 0xCC，属模拟器限制），默认硬复位在模拟器上必失败。`verifyBeforeConnect` 的 "not loadable" 警告同样要用 `classpathAvailable || driverJarsLoadable` 判定（IPMI provided 不在应用类路径，模块加载器从 drivers/lib 加载）。
- 工具窗口协议驱动页（telnet/zk/IPMI）统一走 `ShellToolController.initDriverToolTabs()` 的 `initDriverToolTab(index, protocol, fxml)`，按顺序插在缓存页前；IPMI 传 fxml=null 走模块加载器。`ShellProtocolDriverGuard.isProtocolAvailable` 对已安装驱动需用 `classpathAvailable || driverJarsLoadable`（IPMI provided 不在真实应用类路径，但驱动 jar 在 drivers/lib）。\n- 工具窗口 zk/telnet 标签页禁止静态 `fx:include`（依赖协议类库，缺驱动导致整个窗口打不开）：`ShellToolController.initDriverToolTabs()` 用 `ShellProtocolDriverGuard.isProtocolAvailable(protocol)` 决定动态加载/隐藏；驱动可用性=已安装可加载或非严格模式开发类路径兜底。
- 多选下拉复选参考 `ShellConnectMultiSelectTextField`（`ChooseTextField`→`PopupManager.parsePopup(ShellConnectMultiSelectPopupController)`，`FXCheckBox` 列表+全选，FXML 用 `prefHeight` 不能用 `realHeight`）；工具窗口标签页经 `ShellProtocolModules.newToolTab(protocol)` 反射创建并挂 `ModuleManaged` 租约，禁在共享 FXML 写 `fx:include`（违反模块隔离）。IPMI 批量入口在工具窗口（无分组，`ShellConnectStore.loadIpmiType()`），设备页 `batchButton`/`openBatch` 仍注释保留。

## 方言坑
- H2 单库多模式、SQLite 删列重建、PG 事务 aborted、SQLServer 按库连接+SCHEMA、DB2 REORG/例程、达梦先建后删/`BM$_`/`SREF_CON_TRIG`、Oracle 例程状态、Trino autocommit、ClickHouse setAutoCommit 假绿、OceanBase socketTimeout、TDengine WebSocket、Derby AutoloadedDriver——详见矩阵/日志。
- 判定用 `isXxxChanged()`；空注释归一 null；`executeSql()` 保存恢复 autoCommit；query-timeout 按元数据产品名。
- i18n：easyshell ascii+`\uXXXX`+LF+`%s`，base-i18n latin-1+CRLF+`{0}`，8 语言同步。
- SVGLoader 只解析 `<path d>` 的 fill/stroke/opacity，图标须纯 path。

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

- IPMI P2（2026-12-18）：批量操作 `IpmiBatchService.execute(connect, action, timeout)`（多目标窗口 `ShellIpmiBatchController`，刷新摘要 `power=..., sensors=N, abnormal=N, firmware=...`）；局域网发现 `IpmiLanDiscovery.discover/expandTargets`（RMCP AuthCap 0x06/0x38 探测，CIDR /31 /32 边界，最多 1024 主机/32 线程），连接表单 `discoverButton` 回调回填 hostIp/hostPort；设备页「网络与用户」只读（0x06/0x42、0x0C/0x02 param 1/2/3/4/12、0x06/0x44 ch=1+uid、0x06/0x46 uid；`IpmiLanConfig.normalize` 剥离 0x11 前缀并校验连续掩码）；「DCMI」子页（0x2C/0x01/0x02/0x10，不支持 0xC1 降级，功耗趋势 key=-1 环形缓冲）。ipmi_sim 限制：DCMI 全 0xC1；LAN 响应字节不足致 IP/MAC 常为 `-`；用户列表 3 个（含 ADMIN）。坑：Stage FXML 用 `<VBox.margin>` 必须显式 import `javafx.scene.layout.VBox`/`HBox`（FXMLLoaderExt 失败会吞异常返回 null node 但 controller 非空）；StageController 无 `initialize(URL,ResourceBundle)` 改放 `onWindowShown`；`getSelectedIndex()` 返回 int。测试 `IpmiP2SupportTest`/`ShellIpmiP2FxmlTest`/`IpmiTest` 18/`IpmiProtocolMatrixTest` 24 场景。

- IPMI 收尾（2026-12-18 21:00）：设备页 BMC completion code 失败走 `ipmiFailureMessage` 友好提示（0xCC→看门狗动作提示），非 completion code 仍异常弹窗；批量工具页 `closed` 标志 + `IpmiBatchService.executeBatch` 取消后停剩余主机/不再动 UI；`loadTargets` 用 `retainExistingSelected` 清已删除已选；`ShellProtocolDriverGuard.shouldWarnUnloadable(registry,pkg)` 同时接受 `classpathAvailable || driverJarsLoadable`，`verifyBeforeConnect` 用传入 registry 的 active 驱动判定；`shell.ipmi.toolTitle` 删除（`batchRun` 仍供旧批量 FXML）。测试边界：`ShellIpmiP2FxmlTest` 9（弹窗交互/已选失效/错误提示）、`IpmiP2SupportTest` 9、`IpmiP1SupportTest` 7、`ShellProtocolDriverTest` 19。
- IPMI P2 收尾（2026-12-18）：批量窗口 `groupCombo` 按分组筛选（`IpmiBatchService.filterTargets` + `GROUP_UNGROUPED`，分组复用 ShellGroupStore/ShellConnect.groupId）；`ShellIpmiClient.lanConfig()/users()` 先 `Get Channel Info 0x06/0x42 0x0E` 经 `IpmiLanConfig.resolveChannel` 取实际通道（回退 1）；网络子页采集条件 `isSelected && (!silent || !networkLoaded)`；发现窗口端口默认 623、超时 200-5000ms。刻意不做：用户/网络写操作、KVM/虚拟媒体/固件升级。
## 数据 / QA
- 查询 doRun/explain 用 `hasQueryResult(isSuccess&&!columnList().isEmpty())`；补全索引 CAS `tryBeginLoad/endLoad`。
- 矩阵无静默跳过；非 SQL 数据流转 `NoSqlDataFlowMatrixTest`；跳板/子用户矩阵；`DBQueryResults.isSuccess()` 不含单语句失败须逐 result。
- Access（UCanAccess 5.4.0）：独立原生协议 `ShellAccessClient`，单文件无 schema、只读客户端强制；视图/表说明经 `ShellAccessJetHelper` 反射 Jackcess 写 `MSysObjects/MSysQueries`；CHECK 恒不支持；整表重建临时名+摘除依赖视图；约束/索引名上限 64；`executeSql/executeSqlList` 分流 CREATE/DROP VIEW；`invalidateRegistry` 按 canonical path 清 `DBReferenceSingleton.dbRegistry`。详见 `docs/access/`。
