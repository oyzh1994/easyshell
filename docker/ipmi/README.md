# IPMI 模拟 BMC（OpenIPMI ipmi_sim）

用于 IPMI 协议开发与回归测试的本地模拟环境：容器内运行 OpenIPMI 的 `ipmi_sim`，暴露标准
IPMI 623/UDP（RMCP / RMCP+），并挂载一条虚拟串口作为 SOL（Serial over LAN）控制台。

## 目录文件

| 文件 | 说明 |
| --- | --- |
| `Dockerfile` | 基于 `alpine:edge`，安装 `openipmi-lanserv`、`ipmitool`、`socat` |
| `entrypoint.sh` | 预编译 SDR 仓库、启动 SOL 交互式 shell 服务、启动 `ipmi_sim` |
| `lan.conf` | 局域网监听配置：623/UDP、管理员账号、各权限认证算法、SOL TCP 端点与机箱控制外部程序 |
| `chassis_control.sh` | 机箱控制外部程序（`lan.conf` 的 `chassis_control`）：处理开关机、重启、识别灯等 Chassis Control 命令，状态保存于容器 `/var/ipmi_sim/chassis/`；电源状态变化/开机复位时异步追加 SEL 事件 |
| `sim.emu` | 仿真机型、传感器、阈值、事件与看门狗脚本 |
| `sim.sdrs` | 文本 SDR（Entity/Sensor/FRU 描述），启动时由 `sdrcomp` 编译 |
| `fru.bin` | 系统板 FRU 二进制数据（256 字节：机箱/板卡/产品信息区），`sim.emu` 的 `mc_add_fru_data` 加载 |
| `sel_seed.sh` | 启动后注入预置 SEL 事件（`Add SEL Entry 0x0A/0x44`），写入前用 `Set SEL Time` 校准事件时间戳；SEL 已有记录时跳过追加，仅恢复 SEL 时钟为当前时间 |
| `mbtemp` | 主板温度传感器（MBTemp）的模拟输入，内容 `96`（℃） |
| `docker-compose.yml` | Compose 启动配置，映射 `623:623/udp` |

## 启动

```sh
cd docker/ipmi
docker compose up -d --build
# 或直接构建后运行
docker build -t easyshell/ipmi:test .
docker run -d --name easyshell-ipmi -p 623:623/udp easyshell/ipmi:test
```

> **端口必须映射到主机 623/UDP**：SOL 会话由 `ipmi_sim` 按 BMC 报告的 623 端口另建会话，
> 映射到 2623 等其它主机端口时普通管理命令正常，但 SOL 控制台打开或读写会超时。

## 账号与模拟对象

- 管理员账号：`ADMIN` / `ADMIN`（另有不可登录的占位用户 `test`）
- 认证方式：RAKP-HMAC-SHA1 / HMAC-MD5 等 RMCP+ 套件，支持固定套件 3
- 传感器：
  - `MBTemp`（温度，传感器号 1）：poll 型，读数 96.0 ℃
  - `mm1pres`（内存模块在位，传感器号 2）：事件型
  - `watchdog`（看门狗，传感器号 0）：事件型
- FRU：1 条系统板 FRU（device id 0；机箱 `ES-CHASSIS-01` / `ESIM-CHASSIS-0001`，板卡 `EasyShell Labs` / `EasyShell IPMI Sim Board` / `ESIM-BOARD-0001` / `ES-BOARD-01`，产品 `EasyShell` / `IPMI Simulator` / `ES-IPMI-SIM` / `2.0` / `ESIM-PROD-0001` / `SIM-ASSET-01`）
- SEL：2 条预置系统事件
  - 2026-12-17 14:20:00 UTC：MBTemp（温度 #1）`Upper Critical Going High` 断言，事件数据 `09 9A 90`
  - 2026-12-17 14:21:30 UTC：mm1pres（实体存在 #2）`Device Present` 断言，事件数据 `00 FF FF`
- 电源控制：默认关机（`/var/ipmi_sim/chassis/power` 初始 `0`），支持开机(`PowerUp`)、关机(`PowerDown`)、重启(`PowerCycle`)、强制重启(`HardReset`) 与识别灯开启/关闭（`Chassis Identify`）
  - `PowerCycle` 由 `ipmi_sim` 先置关机、约 1 秒后自动重新上电（与真实服务器重启过程类似），界面刷新前会等待重新上电完成
  - 电源/复位动作会追加 SEL 事件（模拟真实 BMC）：强制重启 -> `System Boot Initiated #0x01 | Initiated by hard reset`，关机 -> `Power Unit #0x01 | Power off/down`，开机 -> `System Boot Initiated #0x01 | Initiated by power up`；电源循环因模拟器先关机再开机，会依次追加 `Power off/down` 与 `Initiated by power up` 两条；状态未变化时不重复记录
- SOL：ipmi_sim 连接容器内 `127.0.0.1:7777` 的交互式 shell 服务（`socat` + `/bin/sh -i`，带 pty），
  进入终端后可见 `/ #` 提示符，输入命令会真实执行并返回输出（模拟主机串口控制台）

## 验证

```sh
# 设备信息
ipmitool -I lanplus -H 127.0.0.1 -p 623 -U ADMIN -P ADMIN -C 3 mc info

# 传感器（应看到 MBTemp 约 96 degrees C）
ipmitool -I lanplus -H 127.0.0.1 -p 623 -U ADMIN -P ADMIN -C 3 sensor list

# 机箱状态 / 电源控制 / 识别灯 / FRU / SEL
ipmitool -I lanplus -H 127.0.0.1 -p 623 -U ADMIN -P ADMIN -C 3 chassis status
ipmitool -I lanplus -H 127.0.0.1 -p 623 -U ADMIN -P ADMIN -C 3 chassis power on
ipmitool -I lanplus -H 127.0.0.1 -p 623 -U ADMIN -P ADMIN -C 3 chassis power status
ipmitool -I lanplus -H 127.0.0.1 -p 623 -U ADMIN -P ADMIN -C 3 chassis power cycle
ipmitool -I lanplus -H 127.0.0.1 -p 623 -U ADMIN -P ADMIN -C 3 chassis power off
ipmitool -I lanplus -H 127.0.0.1 -p 623 -U ADMIN -P ADMIN -C 3 chassis identify 5
ipmitool -I lanplus -H 127.0.0.1 -p 623 -U ADMIN -P ADMIN -C 3 chassis identify 0
ipmitool -I lanplus -H 127.0.0.1 -p 623 -U ADMIN -P ADMIN -C 3 fru
ipmitool -I lanplus -H 127.0.0.1 -p 623 -U ADMIN -P ADMIN -C 3 sel list

# SOL 控制台（进入后可见 / # 提示符，可执行 ls、echo 等命令，退出用 ~.）
ipmitool -I lanplus -H 127.0.0.1 -p 623 -U ADMIN -P ADMIN -C 3 sol activate
```

## 实现说明

- **为什么固定加密套件 3**：`ipmi_sim` 对会话建立前（SID=0）的 RMCP+ 0x54
  Get Channel Cipher Suites 以经典 RMCP（authtype 0）回包，`ipmi-java` 的能力发现流程
  （`capabilities()` / 默认 `deviceId()`）会一直等待 RMCP+ 回包直至超时。EasyShell 的
  `ShellIpmiClient` 固定使用 `cipherSuite(3)`（跳过能力发现，直接 Open Session），
  套件 17 会被 `ipmi_sim` 以 `Invalid authentication algorithm` 拒绝。
- **OpenIPMI 版本**：`alpine:3.20` 自带的 openipmi-lanserv 2.0.35 只接受 IPMI 1.5，
  RMCP+ 握手会报 `Invalid authtype`；`alpine:edge` 的 2.0.36+（当前 2.0.37）修复了该问题。
- **SOL 串口控制台**：`lan.conf` 中 `sol "tcp:127.0.0.1:7777" 115200 history=4000` 启用 SOL；
  `entrypoint.sh` 用 `socat TCP-LISTEN:7777,bind=127.0.0.1,reuseaddr,fork EXEC:'/bin/sh -i',pty,stderr,setsid,sigint,sane,ctty`
  起带 pty 的交互式 shell 服务（`ctty` 让 pty 成为 shell 的控制终端，避免 job control 警告），
  模拟主机串口控制台上的登录会话：进入终端可见提示符、输入命令能真实执行并返回输出。
  不用 ipmi_sim 直连本地 pty：`ipmi_sim` 1.0.13 在 SOL 停用后 pty 设备会读错误并被关闭，
  10 秒重连窗口内再次激活 SOL 会丢数据；而 TCP 连接在 SOL 会话间不断开，每次 SOL 会话断开后
  socat 结束该 shell，下次激活重新 fork 新的交互 shell。
- **SOL 重复包状态**：`ipmi_sim` 1.0.13 在 SOL 停用后不重置重复包检测状态
  （`last_acked_packet`），而新 SOL 会话的首包序号固定为 1，若与上次会话末包序号相同会被当
  重复包丢弃。自动化测试在写入断言标记前先写一个预热字节推进序号；手工用 ipmitool 反复
  `sol activate` 时，首次输入若无响应可再按一次回车。
- **SDR 持久化**：`sim.emu` 中 `mc_add ... persist_sdr` 必须声明，否则启动时会清空
  SDR 仓库且不加载预编译的 `sdr.20.main`。
- **FRU 数据**：`sim.emu` 使用 `mc_add_fru_data 0x20 0 256 file 0 "/etc/ipmi/fru.bin"`
  （`1.0.13` 要求文件路径带双引号，否则命令解析失败、模拟器不会打开 623/UDP）。
  `fru.bin` 按 IPMI FRU 规范生成：8 字节公共头（各区域偏移为 8 的倍数）、机箱区(40B)、
  板卡区(96B，含 4 字节语言+生产时间前缀)、产品区(88B)，各区域末尾补 0 并写校验和；
  `mc_add_fru_data` 的 FRUSize 为 256，文件需补齐到 256 字节。
- **SEL 预置事件**：不能写在 `sim.emu` 的 `sel_add` 中——`ipmi_sim 1.0.13` 会在 BMC 初始化阶段
  执行 `sel_add`，且忽略调用方提供的时间戳，统一使用启动初期的 Pre-Init 时钟；
  `Add SEL Entry(0x0A/0x44)` 同样以当前 SEL 时钟覆盖时间戳。因此由 `entrypoint.sh` 在模拟器就绪后
  调用 `sel_seed.sh`：每条事件前先 `Set SEL Time(0x0A/0x49)` 设为该事件的目标 Unix 时间，
  再发 `Add SEL Entry`，全部写完后恢复 SEL 时钟为容器当前时间。预置事件时间固定为
  2026-12-17 14:20:00 / 14:21:30 UTC，便于界面与测试断言。
  `sel_seed.sh` 幂等：容器重启后 `/var/ipmi_sim/IPMI-SIM-SERVER/sel.20` 仍在，已有 SEL 记录时
  跳过预置追加，但仍会把 SEL 时钟恢复为当前时间（否则 `ipmi_sim` 重启后时钟回到 Pre-Init 计时，
  后续事件时间戳会显示 `+Ns`/`Pre-Init`）。
- **电源/复位事件写 SEL**：`chassis_control.sh` 在电源状态实际变化或开机状态下执行 reset 时调用
  `Add SEL Entry(0x0A/0x44)` 追加事件：`Power Unit #1` 事件类型 `6Fh` 偏移 `00h`（Power off/down），
  `System Boot Initiated #1` 事件类型 `6Fh` 偏移 `00h`（Initiated by power up）/ 偏移 `01h`
  （Initiated by hard reset）。`chassis_control.sh` 由 `ipmi_sim` 通过 `system()` 同步调用，
  脚本内直接发 IPMI 命令会等待 `ipmi_sim` 自身响应而死锁，因此必须后台延迟 0.3 秒后再用
  `ipmitool -I lanplus ... raw 0x0a 0x44 ...` 写入（输出重定向到 `/dev/null` 避免阻塞调用方）。
- **机箱控制为何返回 0xCC**：`ipmi_sim` 的 Chassis Control(0x00/0x02) 与 Chassis Identify(0x00/0x04)
  依赖 `lan.conf` 的 `chassis_control "<外部程序> <MC地址>"`；未配置时所有电源/识别灯命令
  一律返回 `0xCC Invalid data field in request`。本环境配置
  `chassis_control "/etc/ipmi/chassis_control.sh 0x20"`，脚本按 OpenIPMI 约定实现
  `get power|boot` 与 `set power|reset|boot|identify|shutdown`，状态写入容器内
  `/var/ipmi_sim/chassis/`（`power`、`boot`、`identify`），重建容器后恢复默认（关机）。
  注意 `ipmi_sim 1.0.13` 调用 `identify` 时会传入 `identify <interval> <force>`（可能合并为
  单个参数），脚本取首个字段保存 interval；`PowerCycle` 对应 `set power 0` 后由模拟器延迟约
  1 秒再调 `set power 1`，界面/测试刷新状态前需等待重新上电。

- **看门狗限制**：`ipmi_sim 1.0.13` 的 Set Watchdog Timer(0x06/0x24) 仅接受超时动作=无动作(0) 且预超时中断=无(0)，
  其它动作（硬复位/下电/电源循环）或预超时中断一律返回 `0xCC Invalid data field in request`；
  真机（OpenBMC/FreeBSD ipmi 驱动等）支持这些动作。Get Watchdog Timer(0x06/0x25) 可读回用途、Timer Running 位、
  倒计时与当前剩余倒计时，Reset(0x06/0x22) 可用。自动化测试与界面验证请使用「无动作」。

## 自动化测试

- `src/test/java/cn/oyzh/easyshell/qa/ipmi/IpmiProtocolMatrixTest.java`：IPMI 协议矩阵
  （连接元数据、机箱状态、电源控制与识别灯、传感器、FRU、SEL、原始命令、SOL 写入并执行 shell 命令、认证失败、不可达失败、关闭会话，共 13 个场景）；
  端点不可达时对全部场景显式记 SKIP。
- `src/test/java/cn/oyzh/easyshell/test/ipmi/IpmiTest.java`：ipmi-java 2.2.01 同步 API 冒烟测试
  （含电源控制与识别灯命令回归）。

```sh
# 运行 IPMI 协议矩阵（需先启动本容器且占用 623/UDP）
mvn -o -Dtest=IpmiProtocolMatrixTest test
mvn -o -Dtest=IpmiTest test
```
