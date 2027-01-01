#!/usr/bin/env bash
# InfluxDB 1.8 测试对象初始化脚本（可重复执行）
#   - 逐行执行 init.sql 中的 InfluxQL（DROP/CREATE DATABASE，不依赖容器内 CLI）
#   - 将 init.points 的行协议样例数据写入 demo/autogen
# 用法：bash init.sh   （可用 INFLUXDB_URL 覆盖默认地址）
set -euo pipefail

URL="${INFLUXDB_URL:-http://127.0.0.1:18086}"
USER_NAME="${INFLUXDB_USER:-}"
PASSWORD="${INFLUXDB_PASSWORD:-}"
DIR="$(cd "$(dirname "$0")" && pwd)"

auth=()
if [ -n "$USER_NAME" ]; then
  auth=(-u "$USER_NAME:${PASSWORD}")
fi

query() {
  curl -fsS "${auth[@]}" -XPOST "$URL/query" --data-urlencode "db=${2:-}" --data-urlencode "q=$1"
}

echo "[1/3] waiting for InfluxDB at $URL ..."
for i in $(seq 1 60); do
  if curl -fsS "$URL/ping" >/dev/null 2>&1; then
    break
  fi
  if [ "$i" -eq 60 ]; then
    echo "InfluxDB is not reachable: $URL" >&2
    exit 1
  fi
  sleep 1
done

echo "[2/3] applying init.sql ..."
while IFS= read -r line || [ -n "$line" ]; do
  line="${line%$'\r'}"
  case "$line" in
    ""|\#*|--*) continue ;;
  esac
  query "$line" >/dev/null
  echo "  executed: $line"
done < "$DIR/init.sql"

echo "[3/3] writing init.points ..."
# 去掉 CRLF，保证行协议以 LF 分行
tr -d '\r' < "$DIR/init.points" | curl -fsS "${auth[@]}" -XPOST "$URL/write?db=demo&precision=ns" --data-binary @-

echo "verify databases:"
query 'SHOW DATABASES'
echo
echo "verify demo.object_test:"
query 'SELECT * FROM "object_test" ORDER BY time' demo
echo
echo "verify demo.object_test count:"
query 'SELECT COUNT("value") FROM "object_test"' demo
echo
