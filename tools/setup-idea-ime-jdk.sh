#!/usr/bin/env bash
# 为 IntelliJ IDEA 创建一个“带中文输入法环境”的 JDK SDK 包装目录。
#
# IDEA 启动 JavaFX 子进程时不会走 tools/run-with-ime.sh，因此子进程拿不到
# 显式导出的 IBUS_ADDRESS。把 Project SDK / Run Configuration JRE / Maven Runner JRE
# 指向本脚本生成的包装 SDK，就能让所有 IDEA 启动的 Java 进程自动补齐 IBus 环境变量。
#
# 用法：
#   tools/setup-idea-ime-jdk.sh [真实JDK目录] [包装SDK目录] [--force]
# 默认：
#   真实JDK目录 = ~/.jdks/openjdk-26.0.2.1
#   包装SDK目录 = <真实JDK目录>-ime

set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
RUNNER="${SCRIPT_DIR}/run-with-ime.sh"

FORCE=0
POSITIONAL=()
for arg in "$@"; do
    case "$arg" in
        --force) FORCE=1 ;;
        *) POSITIONAL+=("$arg") ;;
    esac
done

REAL_JDK="${POSITIONAL[0]:-${HOME}/.jdks/openjdk-26.0.2.1}"
WRAP_JDK="${POSITIONAL[1]:-${REAL_JDK}-ime}"

if [[ ! -x "${REAL_JDK}/bin/java" ]]; then
    echo "找不到可执行的 java：${REAL_JDK}/bin/java" >&2
    exit 1
fi
if [[ ! -x "${RUNNER}" ]]; then
    echo "找不到启动包装器：${RUNNER}" >&2
    exit 1
fi
if [[ -e "${WRAP_JDK}" && "${FORCE}" != "1" ]]; then
    echo "包装 SDK 已存在：${WRAP_JDK}" >&2
    echo "如要重建，请加 --force。" >&2
    exit 1
fi

if [[ -e "${WRAP_JDK}" ]]; then
    rm -rf "${WRAP_JDK}"
fi
mkdir -p "${WRAP_JDK}"
cp -as "${REAL_JDK}/." "${WRAP_JDK}/"
rm -f "${WRAP_JDK}/bin/java" "${WRAP_JDK}/bin/javaw"

cat > "${WRAP_JDK}/bin/java" <<EOF
#!/usr/bin/env bash
# 由 tools/setup-idea-ime-jdk.sh 生成：启动前补齐 IBus 环境变量。
set -euo pipefail
exec "${RUNNER}" "${REAL_JDK}/bin/java" "\$@"
EOF
cp "${WRAP_JDK}/bin/java" "${WRAP_JDK}/bin/javaw"
chmod +x "${WRAP_JDK}/bin/java" "${WRAP_JDK}/bin/javaw"

"${WRAP_JDK}/bin/java" -version >/dev/null 2>&1

echo "已生成 IDEA 用的 SDK：${WRAP_JDK}"
echo "真实 JDK：${REAL_JDK}"
echo
echo "接下来在 IDEA 中任选一处指向它："
echo "  1) File > Project Structure > SDKs > + > Add JDK... 选择 ${WRAP_JDK}"
echo "     然后在 Project / Modules 里把 Project SDK / Module SDK 改成它；"
echo "  2) Run/Debug Configurations > JRE 选择它；"
echo "  3) 若用 Maven 启动：Settings > Build, Execution, Deployment > Build Tools > Maven > Runner > JRE 选择它。"
