FROM ubuntu:24.04

ENV DEBIAN_FRONTEND=noninteractive
RUN sed -i 's|http://archive.ubuntu.com/ubuntu|http://mirrors.aliyun.com/ubuntu|g; s|http://security.ubuntu.com/ubuntu|http://mirrors.aliyun.com/ubuntu|g' /etc/apt/sources.list.d/ubuntu.sources \
    && apt-get update \
    && apt-get install -y --no-install-recommends \
        ca-certificates \
        libtommath1 \
        libtomcrypt1 \
        libicu74 \
        libncursesw6 \
        libtinfo6 \
        libstdc++6 \
    && rm -rf /var/lib/apt/lists/*

COPY Firebird-5.0.5.2084-0-linux-x64.tar.gz /tmp/firebird.tar.gz
RUN tar -xzf /tmp/firebird.tar.gz -C /tmp \
    && cd /tmp/Firebird-5.0.5.2084-0-linux-x64 \
    && ./install.sh -silent \
    && PW=$(sed -n 's/^ISC_PASSWORD=//p' /opt/firebird/SYSDBA.password | head -n 1) \
    && /opt/firebird/bin/gsec -user sysdba -password "$PW" -modify sysdba -pw masterkey \
    && rm -f /opt/firebird/SYSDBA.password \
    && rm -rf /tmp/Firebird-5.0.5.2084-0-linux-x64 /tmp/firebird.tar.gz

RUN mkdir -p /firebird/data \
    && chown -R firebird:firebird /firebird /opt/firebird \
    && printf '%s\n' 'DatabaseAccess = Full' 'ServerMode = Super' 'WireCrypt = Enabled' 'AuthServer = Srp, Legacy_Auth' >> /opt/firebird/firebird.conf

EXPOSE 3050

CMD ["/opt/firebird/bin/fbguard", "-forever"]