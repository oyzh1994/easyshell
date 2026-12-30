FROM alpine:3.20 AS build

ARG HSQLDB_VERSION=2.7.4

RUN apk add --no-cache openjdk21-jdk-headless wget \
    && mkdir -p /opt/hsqldb /build \
    && wget -q -O /opt/hsqldb/hsqldb.jar \
       "https://repo1.maven.org/maven2/org/hsqldb/hsqldb/${HSQLDB_VERSION}/hsqldb-${HSQLDB_VERSION}.jar"

COPY HsqldbTool.java /build/HsqldbTool.java
RUN javac -encoding UTF-8 -cp /opt/hsqldb/hsqldb.jar -d /build /build/HsqldbTool.java

FROM alpine:3.20

RUN apk add --no-cache openjdk21-jre-headless \
    && mkdir -p /opt/hsqldb/data

COPY --from=build /opt/hsqldb/hsqldb.jar /opt/hsqldb/hsqldb.jar
COPY --from=build /build/HsqldbTool.class /opt/hsqldb/HsqldbTool.class
COPY init.sql /opt/hsqldb/init.sql
COPY start-hsqldb.sh /opt/hsqldb/start-hsqldb.sh

RUN chmod +x /opt/hsqldb/start-hsqldb.sh

WORKDIR /opt/hsqldb
VOLUME ["/opt/hsqldb/data"]
EXPOSE 9001

ENTRYPOINT ["/opt/hsqldb/start-hsqldb.sh"]
