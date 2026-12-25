# IPMI 功能对标与迭代清单

> 状态基线：2026-12-18（IPMI 功能迭代、P1 能力与 P2 能力已落地；P1 已提交 `688d5ed66`，P2 见 `changes/v1.2.8.md`）。
> 对标产品：`ipmitool` / FreeIPMI（命令行运维）、Supermicro IPMIView、Dell iDRAC / HPE iLO / 通用 iBMC Web 控制台。
> 关联实现：`../src/main/java/cn/oyzh/easyshell/ipmi`、`src/main/java/cn/oyzh/easyshell/tabs/ipmi`、`docker/ipmi`、`changes/v1.2.8.md`。

## 1. 当前已具备能力（首版）

| 模块 | 已有能力 |
| --- | --- |
| 连接 | 新增/编辑连接表单（主机 + 端口，默认 623），连接树/图标/协议类型，外置模块加载与卸载租约 |
| 设备概览 | 设备 ID、固件、附加固件、IPMI 版本、厂商 ID、产品 ID |
| 机箱状态 | 电源状态、故障状态、电源恢复策略、上次电源事件、故障明细、识别灯状态 |
| 电源控制 | 开机、关机（断电）、重启（PowerCycle）、强制重启（HardReset）、识别灯开/关，均带确认与状态禁用 |
| 详情表格 | 传感器（名称/类型/实体/读数/状态/问题，状态行着色）、FRU 摘要、事件日志（ID/时间/类型/传感器/方向/描述） |
| 原始命令 | 十六进制 NetFn/CMD/Data 输入与 completion code + data 解析 |
| SOL 终端 | 交互式 SOL 控制台、终端尺寸、刷新重连、会话片段 |
| 模拟环境 | OpenIPMI `ipmi_sim` 容器：传感器/FRU/SEL 预置数据、电源/复位/软关机/识别灯控制、电源动作写 SEL |
| 连接稳定性 | 10 秒保活、短消息超时重试、SOL 负载同端点接管、终端关闭不误关共享管理会话 |

## 2. 与同类产品对比后的待补功能

### P0（高频只读诊断、筛选导出与安全操作）

| 方向 | 具体能力 | 实现状态 |
| --- | --- | --- |
| 电源控制 | 增加**软关机（SoftShutdown）**，与强制断电区分，独立确认文案；模拟器同步写入 `Power off/down` SEL 事件 | 已实现（2026-12-18） |
| 机箱/电源信息 | 增加**开机时长（POH）**、**上次重启原因**、**BMC/SEL 时间**展示；BMC 不支持时优雅降级 | 已实现（2026-12-18） |
| 传感器 | 增加编号、阈值列；搜索与「仅异常」筛选；异常计数摘要；行双击/按钮查看完整详情（阈值、状态位、问题）；自动刷新（关闭/5s/10s/30s） | 已实现（2026-12-18） |
| 事件日志 | 关键字搜索、方向筛选、按时间倒序；显示 SEL 时间；复制所选、导出 CSV；**清空 SEL**（Reserve SEL + Clear SEL，强二次确认） | 已实现（2026-12-18） |
| FRU | 行双击/按钮查看完整分区详情（机箱/板卡/产品字段、生产日期、问题列表）；复制所选、导出 CSV | 已实现（2026-12-18） |
| 原始命令 | 常用命令模板下拉（Get Device ID、Get Chassis Status、Get SEL Info、Get SEL Time）；执行历史下拉（本地 SQLite 持久化，按连接隔离，上限 50 条，去重置顶，超限驱逐最早记录）；严格十六进制校验；复制结果 | 已实现（2026-12-18） |
| SOL 终端 | 清屏按钮、会话日志导出（保留最近输出，支持长会话截断） | 已实现（2026-12-18） |
| 巡检报告 | 「导出报告」将设备信息、机箱状态、传感器、FRU、SEL 导出为单文件 HTML，便于排障留档 | 已实现（2026-12-18） |

### P1（贴近 IPMIView / iDRAC 的常用能力）

| 方向 | 具体能力 | 实现状态 |
| --- | --- | --- |
| 下次启动设备 | 硬盘 / 网络(PXE) / 光驱 / BIOS，一次性或永久生效（Set/Get System Boot Options 参数 5） | 已实现（模拟器可验证启动设备选择回读；ipmi_sim 不回显 valid/persistent 标志位） |
| 连接高级选项 | 加密套件（默认 3，可选 2/3/7/8/11/12/16/17）、特权级别（Administrator/Operator/User）、消息超时（200-30000ms）、重试次数（0-10） | 已实现（2026-12-18）：存入 `ShellConnect.extras`（`ShellIpmiOptions`），不扩展连接模型字段；连接表单新增「高级」页签 |
| BMC 维护 | BMC 冷/热重启（高危确认）、BMC 自检结果、看门狗状态/设置（含停止/重置倒计时） | 已实现（2026-12-18）：`ShellIpmiClient` 提供 `selfTest/coldReset/warmReset/watchdog/setWatchdog/stopWatchdog/resetWatchdog`；ipmi_sim 自检与冷/热复位返回 0xC1 时优雅降级/提示不支持，看门狗可完整设置/查询/停止/重置（ipmi_sim 仅接受无动作超时动作）；BMC 操作 completion code 失败转为可读提示（`ipmiFailureMessage`，0xCC 附加无效数据字段/看门狗动作说明），不再直接弹堆栈 |
| 连接诊断 | 区分认证失败、加密套件不匹配、超时、端口不可达的提示与排查建议 | 已实现（2026-12-18）：`IpmiDiagnosis` 分类异常与 cause 链，`IpmiDiagnosis.advice` 输出 8 语言排查建议；连接表单测试连接与打开 IPMI 标签页失败均展示建议 |
| 传感器趋势 | 选中传感器读数历史曲线（基于自动刷新采样） | 已实现（2026-12-18）：`IpmiSensorTrend` 内存环形缓冲（每传感器最多 120 点），设备页「传感器趋势」下拉选择带数值读数传感器并以 `FXLineChart` 绘制，手动/自动刷新采样 |

### P2（按产品定位决定）

| 方向 | 具体能力 | 实现状态 |
| --- | --- | --- |
| 多主机批量操作 | 选择多台已保存 IPMI 连接批量刷新状态或执行开机/软关机/强制关机/电源循环/硬复位（电源操作二次确认），逐台输出结果与耗时 | 已实现（2026-12-18）：入口位于「工具」窗口的 **IPMI 批量操作**标签页（`ShellProtocolModules.newToolTab` 按模块隔离动态加入 `ShellToolController` 的 `tabPane`），无分组概念；目标连接使用 `ShellConnectMultiSelectTextField` 下拉复选弹窗（`ShellConnectMultiSelectPopupController`，支持全选；关闭不提交、重新打开按已选恢复、空列表全选未选中），数据源 `ShellConnectStore.loadIpmiType()` 只列 IPMI 连接（重新打开时 `retainExistingSelected` 按 ID 清理已删除的选中项）；`ShellConnectTextField.filterMode` 新增 `ipmi`；执行复用 `IpmiBatchService`/`IpmiBatchAction`（`executeBatch` 单台失败不中断、执行中关闭窗口取消剩余主机且不再更新界面/弹窗）。设备页原 `batchButton`/`openBatch` 仍保持暂隐藏注释，`ShellIpmiBatchController`/`shellIpmiBatch.fxml` 保留待重新设计 |
| 局域网发现 | RMCP/UDP 623 探测认证能力，发现局域网内 IPMI 设备并回填主机地址/端口；支持单 IP、主机名、CIDR 网段，多目标并发与去重 | 已实现（2026-12-18）：`IpmiLanDiscovery`（`Get Channel Authentication Capabilities` 探测，最多 1024 主机/32 线程）、`ShellIpmiDiscoveryController` 窗口，新增/编辑连接表单「局域网发现」按钮回填 |
| 用户管理与 LAN/网络配置（只读） | 设备页展示通道介质/协议、MAC、IP、掩码、网关、VLAN 与 BMC 用户列表（ID、名称、权限级别、IPMI 消息、链路认证、回调） | 已实现（2026-12-18，只读）：设备页「网络与用户」子页（切换选中或首次进入时加载，按 `Get Channel Info` 返回的实际 LAN 通道读取）；写操作（增删改用户/改网络参数）因高权限风险不做，引导前往 BMC 管理界面 |
| DCMI 功耗/温度与功耗曲线 | 展示 DCMI 版本、能力、当前/平均/最小/最大功耗、温度读数与功耗趋势曲线 | 已实现（2026-12-18）：设备页「DCMI」子页，能力/功耗/温度解析类与 `FXLineChart` 功耗曲线；BMC 不支持时显示「不支持」降级提示（`ipmi_sim` 返回 0xC1 走降级分支） |
| LLM 工具 | IPMI 标签页接入 LLM 会话工具选择，提供 BMC 只读诊断与受执行模式约束的控制能力 | 已实现（2026-12-23）：`ShellIpmiTab` 实现 `LLMTabCapability`，新增 `ShellIpmiLLMTools`（只读：连接信息、设备 ID、机箱状态、传感器、FRU、SEL、启动项、看门狗、LAN 配置、用户、DCMI 能力/功耗/温度、POH、重启原因、SEL 时间、自检；控制：电源、识别灯、启动设备、清空 SEL、BMC 时间同步、BMC 冷/热复位、看门狗设置/停止/重置、原始命令）；提示词 `ipmi_tool.txt`、`ipmi_environment.txt` 明确高风险操作边界与 completion code 处理；单测 `ShellIpmiLLMToolsTest` 覆盖工具名冲突、环境占位符、只读/控制/参数校验与失败降级 |
| 不建议投入 | KVM 重定向、虚拟媒体、BIOS/RAID/固件升级（厂商私有协议，`ipmi-java` 不直接支持，超出通用 IPMI 客户端范围） | 不做 |

## 3. 界面信息架构决定

- 顶层保持两个子标签，顺序调整为：**「服务器」在前、「终端」在后**（终端 SOL 使用频率低于设备/状态巡检）。
- 新开发功能不单独增加顶层标签，全部收敛在「服务器」内：
  - 顶部：连接状态、**导出报告**、刷新；
  - 概览卡片：设备信息；
  - 机箱面板：电源/故障徽标、恢复策略、上次电源事件、故障明细、识别灯状态、**开机时长、上次重启原因、BMC 时间**，以及电源/识别灯操作区（含**软关机**）；
  - 详情子页：**传感器**（搜索/仅异常/自动刷新/详情）、**FRU**（详情/复制/导出）、**事件日志**（搜索/方向/清空/复制/导出）、**启动与维护**（下次启动设备、BMC 时间同步）、**BMC 维护**（自检/复位/看门狗）、**传感器趋势**、**网络与用户**（只读）、**DCMI**（功耗/温度/曲线）、**原始命令**（模板/历史/复制）；
  - 顶部工具条原**批量操作**入口（弹窗选择多台已保存 IPMI 连接执行刷新/电源操作）因入口与 UI 形态待重新设计**暂隐藏**（`batchButton`/`openBatch` 注释保留），新入口改到「工具」窗口的 **IPMI 批量操作**标签页（无分组、连接多选下拉复选框）；新增/编辑连接表单新增**局域网发现**入口（扫描后回填主机与端口）。
- 状态与错误文案统一走 `ShellI18nHelper` 与 8 语言资源包；表格行/详情文本保持技术术语与界面已有风格一致。

## 4. 验证方式

- 定向协议测试：`mvn -o -Dtest=IpmiTest,IpmiProtocolMatrixTest test`（模拟器容器 `easyshell-ipmi` 运行于 `127.0.0.1:623/UDP`）。
- P1/P2 支持类单测：`IpmiP1SupportTest`（7 项，含看门狗 Timer Use 运行位 0x40 解析）、`IpmiP2SupportTest`（9 项：LAN/用户解析、LAN 通道解析、DCMI 能力/功耗/温度解析、发现目标展开、批量结果模型与分组过滤、批量顺序执行单台失败不中断与取消后停止）。
- UI 装载测试：`ShellIpmiTabFxmlTest`、`ShellIpmiConnectFxmlTest`、`ShellIpmiP2FxmlTest`（9 项：批量/发现弹窗控件绑定、默认端口 623/超时 800ms、动作方法；工具窗口 IPMI 批量标签页装载、模块加载器创建与租约回收、连接多选下拉弹窗交互（初始勾选/全选联动/取消不提交/提交回传/重开恢复/空列表）、已选连接失效清理、BMC completion code 失败提示格式化）、`ShellIpmiConnectSupportTest`。
- 驱动告警测试：`ShellProtocolDriverTest`（19 项：含临时驱动 jar 加载入口类的告警判定——入口类不在应用类路径但驱动 jar 可加载时不告警，jar 缺失/入口类不存在时告警）、`ShellDriverClassLoadersTest`（10 项）。
- 历史存储测试：`ShellIpmiRawHistoryStoreTest`（临时 SQLite：持久化、去重置顶、连接隔离、上限 50 驱逐最早记录）。
- LLM 工具测试：`ShellIpmiLLMToolsTest`（工具名唯一且不与 WSL/SSH/本机工具冲突、环境占位符替换与凭据不泄露、标签页能力接口、只读格式化、控制参数映射与校验、完成码/超时失败降级）、`LLMToolNameUniquenessTest`、`ModuleIsolationArchitectureTest`。
- i18n 校验：`I18nResourceIntegrityTest` 的键集一致、占位符一致、zh_TW 禁词、`ShellI18nHelper` 键覆盖用例。
- 模拟器容器：`cd docker/ipmi && docker compose up -d --build` 重建后手工回归软关机、启动设备、清空 SEL、终端清屏/导出日志、工具窗口的 IPMI 批量操作（多选下拉、无分组）与局域网发现。
- P2 模拟器限制：`ipmi_sim` 对 DCMI 命令（0x2C/0x01、0x02、0x10）均返回 0xC1，DCMI 子页按不支持降级展示；LAN 参数响应带前导 `0x11` 且字节不足，IP/MAC/VLAN 可能解析为 `-`/默认值；用户列表（含 ADMIN）、局域网发现（127.0.0.1:623）与批量刷新/开机可实测通过。
