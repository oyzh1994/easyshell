#!/usr/bin/env bash
# 在 Linux 上启动 EasyShell 时补齐输入法环境变量。
#
# JavaFX 24+ 的 Linux IME 走 GTK_IM_MODULE；GTK 的 ibus 模块会读取
# ~/.config/ibus/bus/* 里的 IBUS_ADDRESS，并校验其中的 IBUS_DAEMON_PID。
# 在 WorkBuddy 等带独立 PID 命名空间的终端里，宿主 ibus-daemon 的 PID 不可见，
# 校验失败导致地址被丢弃，JavaFX 输入框只能收到拼音字母。
# 显式导出 IBUS_ADDRESS 可以绕过这次校验（地址本身仍然指向同一个 ibus 私有总线）。
#
# 用法：
#   tools/run-with-ime.sh mvn exec:java -Dexec.mainClass=cn.oyzh.easyshell.EasyShellBootstrap
#   tools/run-with-ime.sh java -jar target/easyshell-x.y.z.jar

set -euo pipefail

if [[ "$(uname -s)" == "Linux" && -n "${DISPLAY:-}" ]]; then
    export XMODIFIERS="${XMODIFIERS:-@im=ibus}"
    export GTK_IM_MODULE="${GTK_IM_MODULE:-ibus}"
    export QT_IM_MODULE="${QT_IM_MODULE:-ibus}"
    export CLUTTER_IM_MODULE="${CLUTTER_IM_MODULE:-ibus}"

    if [[ -z "${IBUS_ADDRESS:-}" ]]; then
        display_number="${DISPLAY#*:}"
        display_number="${display_number%%.*}"
        bus_dir="${HOME}/.config/ibus/bus"
        candidates=()

        shopt -s nullglob
        # 优先 X11 显示器对应的文件，其次 Wayland，最后兜底任意一个
        for file in "${bus_dir}"/*-unix-"${display_number}"; do
            candidates+=("${file}")
        done
        for file in "${bus_dir}"/*-unix-wayland-*; do
            candidates+=("${file}")
        done
        for file in "${bus_dir}"/*-unix-*; do
            candidates+=("${file}")
        done
        shopt -u nullglob

        for file in "${candidates[@]}"; do
            address="$(sed -n 's/^IBUS_ADDRESS=//p' "${file}" | head -n 1)"
            if [[ -n "${address}" ]]; then
                export IBUS_ADDRESS="${address}"
                if [[ "${EASYSHELL_IME_DEBUG:-0}" == "1" ]]; then
                    echo "IME: IBUS_ADDRESS=${address} (from ${file})" >&2
                fi
                break
            fi
        done
    fi
fi

if [[ $# -eq 0 ]]; then
    set -- mvn exec:java -Dexec.mainClass=cn.oyzh.easyshell.EasyShellBootstrap
fi

exec "$@"
