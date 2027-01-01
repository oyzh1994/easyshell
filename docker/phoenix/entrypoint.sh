#!/bin/bash
set -e

export JAVA_HOME=/opt/java/openjdk
export HBASE_HOME=/opt/hbase
export HBASE_CONF_DIR=/opt/hbase/conf
export HBASE_MANAGES_ZK=true

# 启动 HBase 单机模式（HMaster + HRegionServer + ZooKeeper 同进程）
/opt/hbase/bin/hbase-daemon.sh --config /opt/hbase/conf start master

# 等待 ZooKeeper 与 Master Web 端口就绪
for i in $(seq 1 120); do
    if (echo > /dev/tcp/127.0.0.1/2181) >/dev/null 2>&1 \
        && (echo > /dev/tcp/127.0.0.1/16010) >/dev/null 2>&1; then
        break
    fi
    sleep 2
done

# 启动 Phoenix Query Server（Avatica 协议，默认端口 8765）
java -Xmx1024m \
    -cp "/opt/hbase/conf:/opt/phoenix-queryserver-dist/phoenix-queryserver-6.0.0.jar:/opt/phoenix-queryserver/phoenix-client-embedded-hbase-2.6-5.3.1.jar:/opt/hbase/lib/javax.servlet-api-3.1.0.jar:/opt/phoenix-queryserver/jcl-over-slf4j-1.7.36.jar:/opt/hbase/lib/commons-collections-3.2.2.jar:/opt/phoenix-queryserver-dist/lib/*" \
    -Dproc_phoenixserver \
    -Dphoenix.queryserver.http.port=8765 \
    -Dphoenix.queryserver.serialization=PROTOBUF \
    -Dphoenix.queryserver.jmxjsonendpoint.disabled=true \
    -Dphoenix.queryserver.client.jars.enabled=false \
    org.apache.phoenix.queryserver.server.QueryServer &
QPS_PID=$!

cleanup() {
    if kill -0 "$QPS_PID" 2>/dev/null; then
        kill -TERM "$QPS_PID" 2>/dev/null || true
        wait "$QPS_PID" 2>/dev/null || true
    fi
}
trap cleanup TERM INT

# 等待 Query Server 端口就绪
for i in $(seq 1 90); do
    if (echo > /dev/tcp/127.0.0.1/8765) >/dev/null 2>&1; then
        break
    fi
    if ! kill -0 "$QPS_PID" 2>/dev/null; then
        wait "$QPS_PID"
        exit 1
    fi
    sleep 2
done

if ! (echo > /dev/tcp/127.0.0.1/8765) >/dev/null 2>&1; then
    echo "[easyshell] Phoenix Query Server did not start in time" >&2
    cleanup
    exit 1
fi

# 首次启动（数据卷内没有初始化标记）时自动导入 init.sql
if [ ! -f /data/.easyshell-initialized ]; then
    echo "[easyshell] initializing Apache Phoenix test objects..."
    java -cp "/opt/phoenix-queryserver-dist/lib/*:/opt/phoenix-queryserver-dist/phoenix-queryserver-client-6.0.0.jar" \
        org.apache.phoenix.queryserver.client.SqllineWrapper \
        -d org.apache.phoenix.queryserver.client.Driver \
        -u "jdbc:phoenix:thin:url=http://127.0.0.1:8765;serialization=PROTOBUF" \
        -n none -p none \
        --color=false --fastConnect=false --verbose=false \
        --incremental=false --isolation=TRANSACTION_READ_COMMITTED \
        --run=/opt/easyshell/init.sql
    touch /data/.easyshell-initialized
    echo "[easyshell] Apache Phoenix initialization completed"
fi

wait "$QPS_PID"
