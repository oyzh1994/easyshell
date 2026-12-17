#!/bin/sh
# OpenIPMI ipmi_sim 外部机箱控制程序（lan.conf: chassis_control "/etc/ipmi/chassis_control.sh 0x20"）。
# 未配置 chassis_control 时 ipmi_sim 对所有 Chassis Control(0x02) / Chassis Identify(0x04)
# 请求返回 0xCC Invalid data field in request。
#
# 调用约定：
#   chassis_control.sh <mc-addr> get [param ...]
#   chassis_control.sh <mc-addr> set <param> <val> [<param> <val> ...]
# get 按查询参数逐行输出 "<param>:<value>"；set 成功无输出。
# 状态保存在 /var/ipmi_sim/chassis 下，容器生命周期内持续有效。

state_dir=/var/ipmi_sim/chassis
power_file="$state_dir/power"
boot_file="$state_dir/boot"
identify_file="$state_dir/identify"

mkdir -p "$state_dir"

read_state() {
    if [ -f "$1" ]; then
        cat "$1"
    else
        printf '%s' "$2"
    fi
}

write_state() {
    printf '%s\n' "$2" > "$1"
}

# 追加一条 SEL 系统事件（Add SEL Entry 0x0A 0x44），模拟真实 BMC 在电源/复位动作时记录事件日志。
# 注意：ipmi_sim 通过 system() 同步调用本脚本，在脚本内直接发 IPMI 命令会等待 ipmi_sim 自身响应而死锁，
# 因此放到后台延迟 0.3 秒（让 ipmi_sim 先处理完当前请求回到事件循环）再经 lanplus 写入。
# 参数：sensorType sensorNum eventType eventData1 eventData2 eventData3
log_sel() {
    (
        sleep 0.3
        ipmitool -I lanplus -C 3 -H 127.0.0.1 -p 623 -U ADMIN -P ADMIN raw 0x0a 0x44 \
            0x00 0x00 0x02 0x00 0x00 0x00 0x00 0x20 0x00 0x04 "$@" >/dev/null 2>&1
    ) </dev/null >/dev/null 2>&1 &
}

device=$1
if [ -z "$device" ]; then
    echo "No device given" >&2
    exit 1
fi
shift
op=$1
if [ -z "$op" ]; then
    echo "No operation given" >&2
    exit 1
fi
shift

do_get() {
    for param in "$@"; do
        case "$param" in
            power)
                echo "power:$(read_state "$power_file" 0)"
                ;;
            boot)
                echo "boot:$(read_state "$boot_file" default)"
                ;;
            identify)
                echo "identify:$(read_state "$identify_file" 0)"
                ;;
            *)
                echo "Invalid parameter: $param" >&2
                exit 1
                ;;
        esac
    done
}

do_set() {
    while [ $# -gt 0 ]; do
        param=$1
        shift
        if [ $# -eq 0 ]; then
            echo "No value present for parameter $param" >&2
            exit 1
        fi
        val=$1
        shift
        case "$param" in
            power)
                case "$val" in
                    0|1)
                        # 仅在实际发生电源状态变化时记录事件：
                        #   关机 -> Power Unit #1 Power off/down（0x09 0x01 0x6f 0x00）
                        #   开机 -> System Boot #1 Power up（0x1d 0x01 0x6f 0x00）
                        old_power=$(read_state "$power_file" 0)
                        if [ "$old_power" != "$val" ]; then
                            if [ "$val" = "0" ]; then
                                log_sel 0x09 0x01 0x6f 0x00 0xff 0xff
                            else
                                log_sel 0x1d 0x01 0x6f 0x00 0xff 0xff
                            fi
                        fi
                        write_state "$power_file" "$val"
                        ;;
                    *)
                        echo "Invalid power value: $val" >&2
                        exit 1
                        ;;
                esac
                ;;
            reset)
                # reset 为复位脉冲，不改变电源状态；若当前为关机则保持关机。
                # 开机状态下记录 System Boot #1 Initiated by hard reset（0x1d 0x01 0x6f 0x01）。
                if [ "$(read_state "$power_file" 0)" = "1" ]; then
                    log_sel 0x1d 0x01 0x6f 0x01 0xff 0xff
                fi
                ;;
            shutdown)
                # SoftShutdown 请求：模拟器直接关机，开机状态转为关机时记录 Power off/down
                if [ "$(read_state "$power_file" 0)" = "1" ]; then
                    log_sel 0x09 0x01 0x6f 0x00 0xff 0xff
                fi
                write_state "$power_file" 0
                ;;
            boot)
                case "$val" in
                    none|pxe|disk|cdrom|bios|default)
                        write_state "$boot_file" "$val"
                        ;;
                    *)
                        echo "Invalid boot value: $val" >&2
                        exit 1
                        ;;
                esac
                ;;
            identify)
                # ipmi_sim 1.0.13 实际传入 "identify <interval> <force>"（部分版本会把
                # interval 与 force 合并成单个参数），取第一个字段落盘并消费 force 参数
                interval=${val%% *}
                write_state "$identify_file" "$interval"
                if [ $# -gt 0 ]; then
                    case "$1" in
                        0|1|true|false)
                            shift
                            ;;
                    esac
                fi
                ;;
            *)
                echo "Invalid parameter: $param" >&2
                exit 1
                ;;
        esac
    done
}

case "$op" in
    get)
        do_get "$@"
        ;;
    set)
        do_set "$@"
        ;;
    check)
        echo "Check is not supported for chassis control" >&2
        exit 1
        ;;
    *)
        echo "Unknown operation: $op" >&2
        exit 1
        ;;
esac
