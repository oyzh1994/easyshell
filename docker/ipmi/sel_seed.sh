#!/bin/sh
# 等待 ipmi_sim 就绪后，通过 Add SEL Entry(NetFn 0x0A Cmd 0x44) 写入预置系统事件。
# 注意：
# 1. sim.emu 的 sel_add 会在 BMC 初始化阶段执行，且 ipmi_sim 1.0.13 会忽略调用方给的时间戳，
#    统一用当前 SEL 时钟（此时为启动初期的 Pre-Init 时间），界面只能看到 "+Ns"。
# 2. Add SEL Entry 同样以 SEL 时钟覆盖时间戳，因此每条事件前先用 Set SEL Time(0x0A 0x49)
#    把 SEL 时钟设为目标时间，事件写完后再恢复为当前时间。
set -e

HOST="${IPMI_SEED_HOST:-127.0.0.1}"
PORT="${IPMI_SEED_PORT:-623}"
USER="${IPMI_SEED_USER:-ADMIN}"
PASS="${IPMI_SEED_PASS:-ADMIN}"

IPMI="ipmitool -I lanplus -C 3 -H $HOST -p $PORT -U $USER -P $PASS"

# 等待模拟器监听 623/UDP 并接受会话（最多约 10 秒）
i=0
while [ "$i" -lt 50 ]; do
    if $IPMI mc info >/dev/null 2>&1; then
        break
    fi
    i=$((i + 1))
    sleep 0.2
done
if [ "$i" -ge 50 ]; then
    echo "sel_seed: ipmi_sim not ready, skip seeding" >&2
    exit 0
fi

hexbyte() {
    printf '0x%02x' $(( $1 & 255 ))
}

# 将 SEL 时钟设置为 Unix 秒（4 字节小端）
set_sel_time() {
    $IPMI raw 0x0a 0x49 "$(hexbyte "$1")" "$(hexbyte "$(($1 >> 8))")" \
        "$(hexbyte "$(($1 >> 16))")" "$(hexbyte "$(($1 >> 24))")" >/dev/null 2>&1 || true
}

# 已有 SEL 记录（容器重启后持久化目录 sel.20 仍在）时跳过预置，
# 避免每次容器重启都重复追加同两条预置事件；电源/复位等运行期事件同样保留。
# 但 SEL 时钟在 ipmi_sim 重启后回到 Pre-Init 计时，必须恢复为当前时间，
# 否则后续 chassis_control.sh 追加的电源/复位事件时间戳会显示为 Pre-Init。
entries=$($IPMI sel info 2>/dev/null | sed -n 's/^Entries[[:space:]]*:[[:space:]]*//p' | tr -d ' \r')
if [ -n "$entries" ] && [ "$entries" -gt 0 ] 2>/dev/null; then
    set_sel_time "$(date +%s)"
    exit 0
fi

# Add SEL Entry：记录 ID(2)=0000，记录类型=02(系统事件)，时间戳(4，由 SEL 时钟决定)，
# 生成者 ID(2)=0x0020(BMC 0x20/LUN0)，EvM 版本=04，传感器类型/编号，事件方向类型，事件数据(3)
add_sel() {
    ts=$1
    shift
    set_sel_time "$ts"
    $IPMI raw 0x0a 0x44 0x00 0x00 0x02 \
        0x00 0x00 0x00 0x00 \
        0x20 0x00 0x04 "$@" >/dev/null 2>&1 || true
}

# 1) 2026-12-17 14:20:00 UTC：MBTemp(温度, #1) 超过上限临界阈值（读数 0x9A，阈值 0x90）
#    Event Type 0x01(阈值)，Event Data 1 低 4 位=0x09(Upper Critical going high)
add_sel 1797517200 0x01 0x01 0x01 0x09 0x9a 0x90

# 2) 2026-12-17 14:21:30 UTC：mm1pres(实体存在, #2) 内存模块在位断言
#    Event Type 0x6F(传感器特定)，Event Data 1=0x00(Entity Present)
add_sel 1797517290 0x25 0x02 0x6f 0x00 0xff 0xff

# 恢复 SEL 时钟为当前时间，避免后续事件仍使用预置事件的时间
set_sel_time "$(date +%s)"
