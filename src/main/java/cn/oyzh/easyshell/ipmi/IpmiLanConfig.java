package cn.oyzh.easyshell.ipmi;

import java.util.Arrays;
import java.util.Locale;

/**
 * IPMI LAN/网络配置（Get Channel Info 0x06/0x42 与 Get LAN Configuration Parameters 0x0C/0x02）。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class IpmiLanConfig {

    /**
     * 通道信息是否可用
     */
    private boolean channelInfoAvailable;

    /**
     * 通道号
     */
    private int channel;

    /**
     * 通道介质类型（0x04 = 802.3 LAN）
     */
    private int medium;

    /**
     * 通道协议类型（0x01 = IPMB-1.0，0x04 = IPMI-2.0 等）
     */
    private int protocolType;

    /**
     * 会话支持字节
     */
    private int sessionSupport;

    /**
     * 厂商 ID
     */
    private int vendorId = -1;

    /**
     * IP 地址
     */
    private String ipAddress = "-";

    /**
     * 子网掩码
     */
    private String subnetMask = "-";

    /**
     * 默认网关
     */
    private String gateway = "-";

    /**
     * MAC 地址
     */
    private String macAddress = "-";

    /**
     * VLAN ID，-1 表示未知
     */
    private int vlanId = -1;

    /**
     * VLAN 优先级，-1 表示未知
     */
    private int vlanPriority = -1;

    /**
     * 从 Get Channel Info 响应中解析实际通道号。
     *
     * @param channelInfo Get Channel Info 响应数据（不含完成码）
     * @return 通道号（大于 0 时返回响应通道号），不可用时回退到 1
     */
    public static int resolveChannel(byte[] channelInfo) {
        if (channelInfo != null && channelInfo.length > 0) {
            int channel = channelInfo[0] & 0xFF;
            if (channel > 0) {
                return channel;
            }
        }
        return 0x01;
    }

    /**
     * 解析网络配置。
     *
     * @param channel     请求的通道号
     * @param channelInfo Get Channel Info 响应数据（不含完成码），不可用传 null
     * @param ipData      LAN 参数 1（IP 地址）响应数据
     * @param subnetData  LAN 参数 2（子网掩码）响应数据
     * @param gatewayData LAN 参数 3（默认网关）响应数据
     * @param macData     LAN 参数 4（MAC 地址）响应数据
     * @param vlanData    LAN 参数 12（VLAN）响应数据
     * @return 网络配置
     */
    public static IpmiLanConfig parse(int channel, byte[] channelInfo,
                                      byte[] ipData, byte[] subnetData, byte[] gatewayData,
                                      byte[] macData, byte[] vlanData) {
        IpmiLanConfig config = new IpmiLanConfig();
        config.channel = channel;
        if (channelInfo != null && channelInfo.length >= 7) {
            config.channelInfoAvailable = true;
            config.channel = channelInfo[0] & 0xFF;
            config.medium = channelInfo[1] & 0xFF;
            config.protocolType = channelInfo[2] & 0xFF;
            config.sessionSupport = channelInfo[3] & 0xFF;
            config.vendorId = (channelInfo[4] & 0xFF)
                    | ((channelInfo[5] & 0xFF) << 8)
                    | ((channelInfo[6] & 0xFF) << 16);
        }
        byte[] ip = normalize(ipData, 4);
        if (ip != null) {
            config.ipAddress = formatIpv4(ip);
        }
        byte[] subnet = normalize(subnetData, 4);
        if (subnet != null && isValidSubnetMask(subnet)) {
            config.subnetMask = formatIpv4(subnet);
        }
        byte[] gateway = normalize(gatewayData, 4);
        if (gateway != null) {
            config.gateway = formatIpv4(gateway);
        }
        byte[] mac = normalize(macData, 6);
        if (mac != null) {
            config.macAddress = formatMac(mac);
        }
        byte[] vlan = normalize(vlanData, 2);
        if (vlan != null) {
            config.vlanPriority = (vlan[0] >> 4) & 0x0F;
            config.vlanId = ((vlan[0] & 0x0F) << 8) | (vlan[1] & 0xFF);
        }
        return config;
    }

    /**
     * 规整参数数据：兼容部分实现响应前置 0x11 参数字节或附加尾部字节的情况。
     *
     * @param data     原始响应数据
     * @param expected 期望长度
     * @return 长度为 expected 的数组，数据不足返回 null
     */
    private static byte[] normalize(byte[] data, int expected) {
        if (data == null || data.length < expected) {
            return null;
        }
        if (data.length == expected) {
            return data;
        }
        if (data[0] == 0x11) {
            byte[] rest = Arrays.copyOfRange(data, 1, data.length);
            if (rest.length >= expected) {
                return Arrays.copyOf(rest, expected);
            }
        }
        return Arrays.copyOf(data, expected);
    }

    /**
     * 是否为连续有效的 IPv4 子网掩码
     *
     * @param subnet 掩码字节
     * @return 有效返回 true
     */
    private static boolean isValidSubnetMask(byte[] subnet) {
        long mask = 0;
        for (byte b : subnet) {
            mask = (mask << 8) | (b & 0xFF);
        }
        long inverted = (~mask) & 0xFFFFFFFFL;
        return inverted == 0 || (inverted & (inverted + 1)) == 0;
    }

    /**
     * 格式化 IPv4 地址
     *
     * @param bytes 4 字节地址
     * @return 点分十进制字符串
     */
    private static String formatIpv4(byte[] bytes) {
        return String.format(Locale.ROOT, "%d.%d.%d.%d",
                bytes[0] & 0xFF, bytes[1] & 0xFF, bytes[2] & 0xFF, bytes[3] & 0xFF);
    }

    /**
     * 格式化 MAC 地址
     *
     * @param bytes 6 字节地址
     * @return 大写冒号分隔字符串
     */
    private static String formatMac(byte[] bytes) {
        StringBuilder builder = new StringBuilder(17);
        for (int i = 0; i < bytes.length; i++) {
            if (i > 0) {
                builder.append(':');
            }
            builder.append(String.format(Locale.ROOT, "%02X", bytes[i] & 0xFF));
        }
        return builder.toString();
    }

    /**
     * 通道介质名称
     *
     * @return 名称
     */
    public String getMediumName() {
        return switch (this.medium) {
            case 0x01 -> "IPMB";
            case 0x02 -> "ICMB 1.0";
            case 0x04 -> "802.3 LAN";
            case 0x05 -> "Serial/Modem";
            case 0x06 -> "Other LAN";
            default -> "-";
        };
    }

    /**
     * 通道协议名称
     *
     * @return 名称
     */
    public String getProtocolName() {
        return switch (this.protocolType) {
            case 0x01 -> "IPMB-1.0";
            case 0x02 -> "CMOS";
            case 0x03 -> "ICMB-1.0";
            case 0x04 -> "IPMI-2.0";
            case 0x05 -> "OEM";
            default -> "-";
        };
    }

    /**
     * 判断是否Channel信息Available。
     *
     * @return 判断结果。
     */
    public boolean isChannelInfoAvailable() {
        return this.channelInfoAvailable;
    }

    /**
     * 获取Channel。
     *
     * @return 处理结果。
     */
    public int getChannel() {
        return this.channel;
    }

    /**
     * 获取Medium。
     *
     * @return 处理结果。
     */
    public int getMedium() {
        return this.medium;
    }

    /**
     * 获取Protocol类型。
     *
     * @return 处理结果。
     */
    public int getProtocolType() {
        return this.protocolType;
    }

    /**
     * 获取会话Support。
     *
     * @return 处理结果。
     */
    public int getSessionSupport() {
        return this.sessionSupport;
    }

    /**
     * 获取Vendor标识。
     *
     * @return 处理结果。
     */
    public int getVendorId() {
        return this.vendorId;
    }

    /**
     * 获取IpAddress。
     *
     * @return 处理结果。
     */
    public String getIpAddress() {
        return this.ipAddress;
    }

    /**
     * 获取SubnetMask。
     *
     * @return 处理结果。
     */
    public String getSubnetMask() {
        return this.subnetMask;
    }

    /**
     * 获取Gateway。
     *
     * @return 处理结果。
     */
    public String getGateway() {
        return this.gateway;
    }

    /**
     * 获取MacAddress。
     *
     * @return 处理结果。
     */
    public String getMacAddress() {
        return this.macAddress;
    }

    /**
     * 获取Vlan标识。
     *
     * @return 处理结果。
     */
    public int getVlanId() {
        return this.vlanId;
    }

    /**
     * 获取VlanPriority。
     *
     * @return 处理结果。
     */
    public int getVlanPriority() {
        return this.vlanPriority;
    }
}
