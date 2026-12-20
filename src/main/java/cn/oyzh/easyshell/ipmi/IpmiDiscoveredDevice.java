package cn.oyzh.easyshell.ipmi;

import java.util.List;

/**
 * 局域网发现的 IPMI 设备。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class IpmiDiscoveredDevice {

    /**
     * 主机地址
     */
    private final String host;

    /**
     * 端口
     */
    private final int port;

    /**
     * 通道号
     */
    private final int channel;

    /**
     * 是否支持 IPMI 2.0（RMCP+）
     */
    private final boolean ipmiV20;

    /**
     * 支持的认证类型
     */
    private final List<String> authTypes;

    /**
     * 响应耗时（毫秒）
     */
    private final long elapsedMs;

    /**
     * 构造已发现设备
     *
     * @param host      主机地址
     * @param port      端口
     * @param channel   通道号
     * @param ipmiV20   是否支持 IPMI 2.0
     * @param authTypes 认证类型列表
     * @param elapsedMs 响应耗时
     */
    public IpmiDiscoveredDevice(String host, int port, int channel, boolean ipmiV20,
                                List<String> authTypes, long elapsedMs) {
        this.host = host;
        this.port = port;
        this.channel = channel;
        this.ipmiV20 = ipmiV20;
        this.authTypes = authTypes;
        this.elapsedMs = elapsedMs;
    }

    /**
     * IPMI 版本文本
     *
     * @return 版本文本
     */
    public String getVersionText() {
        return this.ipmiV20 ? "IPMI 2.0" : "IPMI 1.5";
    }

    /**
     * 认证方式文本
     *
     * @return 逗号分隔的认证方式
     */
    public String getAuthText() {
        return this.authTypes == null || this.authTypes.isEmpty()
                ? "-"
                : String.join(", ", this.authTypes);
    }

    public String getHost() {
        return this.host;
    }

    public int getPort() {
        return this.port;
    }

    public int getChannel() {
        return this.channel;
    }

    public boolean isIpmiV20() {
        return this.ipmiV20;
    }

    public List<String> getAuthTypes() {
        return this.authTypes;
    }

    public long getElapsedMs() {
        return this.elapsedMs;
    }
}
