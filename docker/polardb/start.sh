#!/bin/bash
# PolarDB-X 2.4 开源版容器入口脚本
#
# 2.4.2 镜像（CN 5.6.29-PXC-5.4.19）与旧 2.1.0 的目录布局完全不同：
#   - 运行时目录：/home/polarx/polardbx/build/run
#   - GMS/DN：    run/polardbx-engine/data（镜像自带预初始化数据）
#   - CN：        run/polardbx-sql（conf/server.properties 已预置 metaDbPasswd）
#   - CDC：       run/polardbx-cdc/polardbx-binlog.standalone（CN 启动依赖它完成初始化）
# 官方 entrypoint 每次启动都会 sudo chown -R 整个 build 目录且不做就绪等待，这里改为：
#   1. 启动 GMS/DN 并等待可连接；
#   2. 将 polardbx_root 的密码哈希重置为 CN_PASS（镜像预置哈希未知，导致宿主机/远程无法用
#      polardbx_root/123456 登录；polardbx_root 为保留账号，只能从 GMS 元数据层重置）；
#   3. 启动 CN 与 CDC，等待 CN 可登录且可写；
#   4. 首次启动（数据卷中还没有初始化标记）时导入 init.sql。
set -uo pipefail

BUILD_PATH=${BUILD_PATH:-/home/polarx/polardbx/build}
RUN=$BUILD_PATH/run
ENGINE=$RUN/polardbx-engine
CN=$RUN/polardbx-sql
CDC=$RUN/polardbx-cdc/polardbx-binlog.standalone
MYSQL=$ENGINE/u01/mysql/bin/mysql
MYSQLADMIN=$ENGINE/u01/mysql/bin/mysqladmin
MYSQLD_SAFE=$ENGINE/u01/mysql/bin/mysqld_safe
MY_CNF=$ENGINE/data/my.cnf
DATA=$ENGINE/data
SERVER_PROPS=$CN/conf/server.properties
INIT_MARK=$DATA/.easyshell-initialized
INIT_SQL=/opt/easyshell/init.sql

GMS_PORT=4886
CN_PORT=8527
CN_USER=polardbx_root
CN_PASS=123456
# GalaxySQL 加密 DN 密码使用的密钥，与官方镜像保持一致
CN_DN_KEY=asdf1234ghjk5678
# CN JVM 堆按 mem_size 计算：1024 -> -Xms512m -Xmx512m
export mem_size=${mem_size:-1024}

log() {
  echo "[polardb] $*"
}

fail() {
  log "错误：$*"
  exit 1
}

# 等待 GMS（MySQL 8）可连接
wait_gms_ready() {
  local i
  for i in $(seq 1 180); do
    if "$MYSQL" --host=127.0.0.1 --port="$GMS_PORT" --user=root --protocol=tcp \
        --connect-timeout=3 -e "SELECT 1" >/dev/null 2>&1; then
      return 0
    fi
    sleep 2
  done
  return 1
}

# 执行 GMS SQL，失败时重试（首次启动可能仍在做 InnoDB/XA 恢复或 consensus 尚未就绪）
gms_sql_retry() {
  local sql=$1 i
  for i in $(seq 1 120); do
    if "$MYSQL" --host=127.0.0.1 --port="$GMS_PORT" --user=root --protocol=tcp \
        --connect-timeout=5 -e "$sql" >/dev/null 2>/tmp/gms-sql.err; then
      return 0
    fi
    sleep 3
  done
  cat /tmp/gms-sql.err 2>/dev/null
  return 1
}

# 将 CN 的保留账号 polardbx_root 密码重置为 CN_PASS（SHA1 十六进制，与 PolarDB-X 存储格式一致）
reset_cn_root_password() {
  local hash
  hash=$(printf '%s' "$CN_PASS" | sha1sum | awk '{print $1}')
  [ -n "$hash" ] || fail "计算密码哈希失败"
  gms_sql_retry "UPDATE polardbx_meta_db_polardbx.user_priv SET password='$hash' WHERE user_name='$CN_USER' AND host='%';" \
    || fail "重置 $CN_USER 密码哈希失败"
  log "已同步 $CN_USER 登录凭据"
}

# 等待 CN 可登录且可写（leader 选举完成）
wait_cn_writable() {
  local i ro
  for i in $(seq 1 240); do
    ro=$("$MYSQL" --host=127.0.0.1 --port="$CN_PORT" --user="$CN_USER" --password="$CN_PASS" \
      --protocol=tcp --connect-timeout=5 -N -B -e "SELECT @@read_only" 2>/dev/null | tr -d '\r' | head -1)
    if [ "$ro" = "0" ]; then
      return 0
    fi
    sleep 2
  done
  return 1
}

cleanup() {
  trap - TERM INT
  log "正在停止 PolarDB-X..."
  pkill -TERM -f 'com.alibaba.polardbx.server.TddlLauncher' 2>/dev/null || true
  pkill -TERM -f 'com.aliyun.polardbx.binlog.daemon.DaemonBootStrap' 2>/dev/null || true
  sleep 2
  "$MYSQLADMIN" --host=127.0.0.1 --port="$GMS_PORT" --user=root --protocol=tcp shutdown >/dev/null 2>&1 \
    || pkill -TERM -x mysqld 2>/dev/null || true
  sleep 2
  exit 0
}

main() {
  trap cleanup TERM INT

  [ -f "$MY_CNF" ] || fail "未找到 GMS 配置：$MY_CNF（请使用 PolarDB-X 2.4.x 镜像）"
  [ -f "$SERVER_PROPS" ] || fail "未找到 CN 配置：$SERVER_PROPS"

  # 清理上一次异常退出可能残留的锁与 pid 文件
  rm -f "$DATA/run/mysql.sock.lock" "$CN/bin/"*.pid "$CDC/bin/daemon.pid"

  log "启动 GMS/DN（数据目录 $DATA）..."
  nohup "$MYSQLD_SAFE" --defaults-file="$MY_CNF" --log-error="$DATA/log/mysqld_safe.err" \
    >/tmp/mysqld-start.log 2>&1 &
  wait_gms_ready || { tail -30 "$DATA/log/mysqld_safe.err" 2>/dev/null; fail "GMS 启动超时"; }
  log "GMS 已就绪（端口 $GMS_PORT）"

  reset_cn_root_password

  log "启动 GalaxySQL CN（mem_size=$mem_size）..."
  cd "$CN" || fail "进入 $CN 失败"
  nohup bin/startup.sh -P "$CN_DN_KEY" >/tmp/cn-start.log 2>&1 &

  log "启动 CDC..."
  (cd "$CDC" && bin/daemon.sh start >/tmp/cdc-start.log 2>&1) || log "CDC 启动命令返回非零，继续等待 CN"

  wait_cn_writable || {
    tail -30 /tmp/cn-start.log 2>/dev/null
    tail -30 "$CN/logs/tddl/tddl.log" 2>/dev/null
    fail "GalaxySQL CN 启动超时或仍为只读"
  }
  log "GalaxySQL CN 已就绪（端口 $CN_PORT）"

  if [ ! -f "$INIT_MARK" ]; then
    log "首次启动：导入初始化 SQL $INIT_SQL ..."
    # 序列不支持 DROP SEQUENCE IF EXISTS，导入前尽力清理旧序列
    "$MYSQL" --host=127.0.0.1 --port="$CN_PORT" --user="$CN_USER" --password="$CN_PASS" --protocol=tcp \
      -e "USE demo; DROP SEQUENCE seq_object_id;" >/dev/null 2>&1 || true
    if [ -f "$INIT_SQL" ]; then
      "$MYSQL" --host=127.0.0.1 --port="$CN_PORT" --user="$CN_USER" --password="$CN_PASS" --protocol=tcp \
        --default-character-set=utf8mb4 < "$INIT_SQL" || fail "导入 $INIT_SQL 失败"
    fi
    touch "$INIT_MARK"
    log "初始化 SQL 导入完成"
  fi

  log "PolarDB-X 启动完成：容器内 127.0.0.1:$CN_PORT，用户 $CN_USER，密码 $CN_PASS，示例库 demo"
  while true; do
    sleep 3600 &
    wait $! || true
  done
}

main "$@"