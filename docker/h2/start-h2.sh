#!/bin/sh
set -eu

DATABASE_FILE="/opt/h2/data/easyshell.mv.db"

if [ ! -f "$DATABASE_FILE" ]; then
  java -cp /opt/h2/h2.jar org.h2.tools.RunScript \
    -url "jdbc:h2:file:/opt/h2/data/easyshell" \
    -user sa \
    -script /opt/h2/init.sql
fi

exec java -cp /opt/h2/h2.jar org.h2.tools.Server \
  -tcp \
  -tcpAllowOthers \
  -tcpPort 9092 \
  -web \
  -webAllowOthers \
  -webPort 8082 \
  -ifNotExists \
  -baseDir /opt/h2/data
