FROM alpine:3.20

ARG H2_VERSION=2.5.252

RUN apk add --no-cache openjdk21-jre-headless wget \
    && mkdir -p /opt/h2/data \
    && wget -q -O /opt/h2/h2.jar \
       "https://repo1.maven.org/maven2/com/h2database/h2/${H2_VERSION}/h2-${H2_VERSION}.jar"

COPY init.sql /opt/h2/init.sql
COPY start-h2.sh /opt/h2/start-h2.sh

RUN chmod +x /opt/h2/start-h2.sh

WORKDIR /opt/h2
VOLUME ["/opt/h2/data"]
EXPOSE 9092 8082

ENTRYPOINT ["/opt/h2/start-h2.sh"]
