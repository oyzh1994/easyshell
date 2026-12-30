#!/bin/sh
set -eu

DATA_DIR="/opt/hsqldb/data"
DATABASE_FILE="${DATA_DIR}/easyshell.script"
PASSWORD="${HSQLDB_PASSWORD:-easyshell@2026}"
URL="jdbc:hsqldb:hsql://localhost:9001/easyshell"
TOOL_CP="/opt/hsqldb/hsqldb.jar:/opt/hsqldb"

if [ ! -f "$DATABASE_FILE" ]; then
  java -cp /opt/hsqldb/hsqldb.jar org.hsqldb.server.Server \
    --database.0 "file:${DATA_DIR}/easyshell" \
    --dbname.0 easyshell \
    --port 9001 \
    --silent true \
    --trace false &
  SERVER_PID=$!
  i=0
  until java -cp "$TOOL_CP" HsqldbTool exec "$URL" SA "" "SELECT 1 FROM INFORMATION_SCHEMA.SYSTEM_USERS" >/dev/null 2>&1; do
    i=$((i + 1))
    if [ "$i" -ge 30 ]; then
      echo "HSQLDB server did not become ready" >&2
      kill "$SERVER_PID" || true
      exit 1
    fi
    sleep 1
  done
  java -cp "$TOOL_CP" HsqldbTool init "$URL" SA "" /opt/hsqldb/init.sql
  java -cp "$TOOL_CP" HsqldbTool exec "$URL" SA "" "ALTER USER SA SET PASSWORD '${PASSWORD}'"
  java -cp "$TOOL_CP" HsqldbTool exec "$URL" SA "$PASSWORD" "SHUTDOWN"
  wait "$SERVER_PID" || true
fi

exec java -cp /opt/hsqldb/hsqldb.jar org.hsqldb.server.Server \
  --database.0 "file:${DATA_DIR}/easyshell" \
  --dbname.0 easyshell \
  --port 9001 \
  --silent true \
  --trace false
