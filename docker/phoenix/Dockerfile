# Apache Phoenix 单容器测试镜像：HBase 2.6.0（单机模式，内含 ZooKeeper）+ Phoenix 5.3.1 + Phoenix Query Server 6.0.0
FROM eclipse-temurin:11-jre-jammy

ARG HBASE_VERSION=2.6.0
ARG PHOENIX_VERSION=5.3.1
ARG PQS_VERSION=6.0.0
ARG PHOENIX_HBASE_PROFILE=2.6

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl ca-certificates procps \
    && rm -rf /var/lib/apt/lists/*

# HBase（单机模式，数据目录 /data）
RUN curl -fsSL "https://archive.apache.org/dist/hbase/${HBASE_VERSION}/hbase-${HBASE_VERSION}-bin.tar.gz" -o /tmp/hbase.tgz \
    && tar -xzf /tmp/hbase.tgz -C /opt \
    && mv "/opt/hbase-${HBASE_VERSION}" /opt/hbase \
    && rm -f /tmp/hbase.tgz

# Phoenix 服务端 jar 放入 HBase lib，嵌入式客户端 jar 供 Query Server 使用
RUN curl -fsSL "https://archive.apache.org/dist/phoenix/phoenix-${PHOENIX_VERSION}/phoenix-hbase-${PHOENIX_HBASE_PROFILE}-${PHOENIX_VERSION}-bin.tar.gz" -o /tmp/phoenix.tgz \
    && mkdir -p /tmp/phoenix /opt/phoenix-queryserver \
    && tar -xzf /tmp/phoenix.tgz -C /tmp/phoenix \
    && cp "/tmp/phoenix/phoenix-hbase-${PHOENIX_HBASE_PROFILE}-${PHOENIX_VERSION}-bin/phoenix-server-hbase-${PHOENIX_HBASE_PROFILE}-${PHOENIX_VERSION}.jar" /opt/hbase/lib/ \
    && cp "/tmp/phoenix/phoenix-hbase-${PHOENIX_HBASE_PROFILE}-${PHOENIX_VERSION}-bin/phoenix-client-embedded-hbase-${PHOENIX_HBASE_PROFILE}-${PHOENIX_VERSION}.jar" /opt/phoenix-queryserver/ \
    && rm -rf /tmp/phoenix /tmp/phoenix.tgz

# Query Server 入口类路径依赖（Phoenix 发行包未附带 jcl-over-slf4j，从 Maven Central 补齐）
RUN curl -fsSL "https://repo1.maven.org/maven2/org/slf4j/jcl-over-slf4j/1.7.36/jcl-over-slf4j-1.7.36.jar" \
    -o /opt/phoenix-queryserver/jcl-over-slf4j-1.7.36.jar

# Phoenix Query Server（独立 Avatica 服务）
RUN curl -fsSL "https://archive.apache.org/dist/phoenix/phoenix-queryserver-${PQS_VERSION}/phoenix-queryserver-${PQS_VERSION}-bin.tar.gz" -o /tmp/pqs.tgz \
    && tar -xzf /tmp/pqs.tgz -C /opt \
    && rm -f /tmp/pqs.tgz \
    && mv "/opt/phoenix-queryserver-${PQS_VERSION}" /opt/phoenix-queryserver-dist

COPY hbase-site.xml /opt/hbase/conf/hbase-site.xml
COPY entrypoint.sh /opt/entrypoint.sh
COPY init.sql /opt/easyshell/init.sql
RUN chmod +x /opt/entrypoint.sh \
    && sed -i 's/^export HBASE_MANAGES_ZK=.*/export HBASE_MANAGES_ZK=true/' /opt/hbase/conf/hbase-env.sh \
    && echo 'export HBASE_MANAGES_ZK=true' >> /opt/hbase/conf/hbase-env.sh

EXPOSE 8765 2181 16010
ENTRYPOINT ["/opt/entrypoint.sh"]
