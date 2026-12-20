FROM alpine:edge
# 2.0.36 及以上的 openipmi-lanserv（alpine:edge 当前为 2.0.37）修复了 RMCP+ 报文
# （06 00 ff 07 06 ...）被误判为 Invalid authtype 的问题，alpine:3.20 自带的
# 2.0.35 只接受 IPMI 1.5，ipmitool -I lanplus / ipmi-java 都会握手失败。
RUN apk add --no-cache openipmi-lanserv ipmitool socat
COPY lan.conf /etc/ipmi/lan.conf
COPY sim.emu /etc/ipmi/sim.emu
COPY sim.sdrs /etc/ipmi/sim.sdrs
COPY fru.bin /etc/ipmi/fru.bin
COPY mbtemp /etc/ipmi/mbtemp
COPY entrypoint.sh /entrypoint.sh
COPY chassis_control.sh /etc/ipmi/chassis_control.sh
COPY sel_seed.sh /etc/ipmi/sel_seed.sh
RUN chmod +x /entrypoint.sh /etc/ipmi/chassis_control.sh /etc/ipmi/sel_seed.sh
EXPOSE 623/udp
ENTRYPOINT ["/entrypoint.sh"]
