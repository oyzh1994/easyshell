ARG POLARDB_IMAGE=polardbx-opensource-registry.cn-beijing.cr.aliyuncs.com/polardbx/polardb-x:v2.4.2_5.4.19
FROM ${POLARDB_IMAGE}

# 官方 2.4.2 镜像以 polarx 用户运行，自带预初始化的 GMS/DN 数据与 CN 配置（/home/polarx/polardbx/build/run）。
# 构建期只做三件事：
#   1. 预建日志/binlog/env 目录并归属 polarx，供命名卷初始化时继承权限；
#   2. 将入口脚本与初始化 SQL 打入镜像并统一为 LF 换行；
#   3. 通过 mem_size 控制 CN 堆大小（1024 -> -Xms512m -Xmx512m）、GMS 缓冲池保持镜像预置值。
USER root
ENV BUILD_PATH=/home/polarx/polardbx/build \
    mem_size=1024

RUN mkdir -p /opt/easyshell /home/polarx/logs /home/polarx/binlog /home/polarx/env \
    && chown -R polarx:polarx /home/polarx/logs /home/polarx/binlog /home/polarx/env

COPY start.sh /opt/easyshell/start.sh
COPY init.sql /opt/easyshell/init.sql
RUN sed -i 's/\r$//' /opt/easyshell/start.sh \
    && chmod 755 /opt/easyshell/start.sh \
    && chown -R polarx:polarx /opt/easyshell

USER polarx
WORKDIR /home/polarx

# 数据卷只持久化会变化的状态目录，避免把 3GB+ 的程序目录复制进命名卷：
#   - GMS/DN 数据目录（含 my.cnf、data、日志）
#   - CN 配置目录（含 server.properties、logback.xml）
#   - CDC 运行所需日志、binlog 与 env
VOLUME ["/home/polarx/polardbx/build/run/polardbx-engine/data", "/home/polarx/polardbx/build/run/polardbx-sql/conf", "/home/polarx/logs", "/home/polarx/binlog", "/home/polarx/env"]
EXPOSE 8527
ENTRYPOINT ["/opt/easyshell/start.sh"]