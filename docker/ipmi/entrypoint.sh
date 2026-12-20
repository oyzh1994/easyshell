#!/bin/sh
set -e

STATE_DIR=/var/ipmi_sim/IPMI-SIM-SERVER
mkdir -p "$STATE_DIR"

# 1. 将文本 SDR 编译为 ipmi_sim 的持久化仓库格式（mc_add ... persist_sdr 会加载它）
if [ ! -f "$STATE_DIR/sdr.20.main" ]; then
    sdrcomp -o "$STATE_DIR/sdr.20.main" /etc/ipmi/sim.sdrs
fi

# 2. SOL 串口控制台：ipmi_sim 通过 TCP 连接 127.0.0.1:7777（见 lan.conf），
#    由 socat 接带 pty 的交互式 shell，模拟真实主机串口控制台上的登录会话：
#    可看到提示符、输入命令并获取执行输出，而不是纯回显。
#    不用 ipmi_sim 直连本地 pty：ipmi_sim 1.0.13 在 SOL 停用后 pty 设备读错误会被关闭，
#    10 秒重连窗口内再次激活 SOL 会丢数据；TCP 连接在 SOL 会话间保持不断开，
#    每次 SOL 会话断开后 socat 结束该 shell，下次激活重新 fork 新的交互 shell。
socat TCP-LISTEN:7777,bind=127.0.0.1,reuseaddr,fork EXEC:'/bin/sh -i',pty,stderr,setsid,sigint,sane,ctty &
SOCAT_PID=$!
sleep 0.3

# 3. 启动模拟器（-n 使用 /dev/null 作为控制台，避免容器 stdin 不支持 epoll）
ipmi_sim -n -c /etc/ipmi/lan.conf -f /etc/ipmi/sim.emu &
SIM_PID=$!

# 4. 注入预置 SEL 事件（Add SEL Entry 0x0A 0x44，保留记录里的时间戳）
/etc/ipmi/sel_seed.sh >/dev/null 2>&1 &

forward() {
    kill -TERM "$SIM_PID" "$SOCAT_PID" 2>/dev/null || true
}
trap forward INT TERM

wait "$SIM_PID"
