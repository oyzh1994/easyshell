#!/usr/bin/env bash
# 给 jpackage 打包出的 EasyShell app image 打中文输入补丁：
# 把 lib/runtime/bin/java 换成包装脚本，启动前自动导出 IBUS_ADDRESS。
#
# 用法（在你自己的终端里执行，不在 WorkBuddy 沙箱终端里）：
#   tools/patch-packaged-ime.sh [EasyShell.app目录] [--force]
# 默认目录：
#   /home/oyzh/Downloads/EasyShell_v1.2.6_linux_x64_release/EasyShell

set -euo pipefail

FORCE=0
POSITIONAL=()
for arg in "$@"; do
    case "$arg" in
        --force) FORCE=1 ;;
        *) POSITIONAL+=("$arg") ;;
    esac
done

APP_DIR="${POSITIONAL[0]:-/home/oyzh/Downloads/EasyShell_v1.2.6_linux_x64_release/EasyShell}"
JAVA="${APP_DIR}/lib/runtime/bin/java"
JAVA_REAL="${APP_DIR}/lib/runtime/bin/java.bin"

if [[ ! -f "$JAVA" ]]; then
    echo "找不到自带运行时 java：$JAVA" >&2
    exit 1
fi
if [[ ! -x "$JAVA" ]]; then
    echo "java 不可执行：$JAVA" >&2
    exit 1
fi
if [[ -e "$JAVA_REAL" && "$FORCE" != "1" ]]; then
    echo "已经打过补丁了：$JAVA_REAL 已存在。" >&2
    echo "如要强制重新生成，请加 --force。" >&2
    exit 1
fi

if [[ ! -e "$JAVA_REAL" ]]; then
    cp -p "$JAVA" "$JAVA_REAL"
elif [[ "$FORCE" == "1" ]]; then
    cp -p "$JAVA_REAL" "$JAVA" 2>/dev/null || true
fi

cat > "$JAVA" <<'EOF'
#!/usr/bin/env bash
# EasyShell 自带运行时的 java 包装器：启动前补齐 IBus 地址，解决 Linux 下 JavaFX 无法提交中文的问题。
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
        shopt -s nullglob
        candidates=( "${bus_dir}"/*-unix-"${display_number}" "${bus_dir}"/*-unix-wayland-* "${bus_dir}"/*-unix-* )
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

exec "$(dirname -- "$0")/java.bin" "$@"
EOF

chmod +x "$JAVA"
bash -n "$JAVA"
"$JAVA" -version >/dev/null 2>&1

echo "补丁完成：$JAVA"
echo "原 java 已备份为：$JAVA_REAL"
echo "现在可以直接双击/运行 $APP_DIR/bin/EasyShell 输入中文了。"
