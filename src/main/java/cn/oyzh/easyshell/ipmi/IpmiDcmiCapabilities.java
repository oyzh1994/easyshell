package cn.oyzh.easyshell.ipmi;

/**
 * DCMI 能力信息（Get DCMI Capabilities Info，NetFn 0x2C / Cmd 0x01）。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class IpmiDcmiCapabilities {

    /**
     * 组扩展标识
     */
    public static final int GROUP_EXTENSION = 0xDC;

    /**
     * 一致性版本号
     */
    private final int conformance;

    /**
     * 版本字节
     */
    private final int revision;

    /**
     * 平台必备能力位图（selector=0x01 的 data_byte1）
     */
    private final int mandatoryCapabilities;

    /**
     * 平台可选能力位图（selector=0x01 的 data_byte2）
     */
    private final int optionalCapabilities;

    /**
     * 管理访问能力位图（selector=0x01 的 data_byte3）
     */
    private final int accessCapabilities;

    /**
     * 保留/扩展字节（selector=0x01 的 data_byte4）
     */
    private final int reserved;

    /**
     * 构造 DCMI 能力信息
     *
     * @param conformance           一致性版本
     * @param revision              版本字节
     * @param mandatoryCapabilities 必备能力位图
     * @param optionalCapabilities  可选能力位图
     * @param accessCapabilities    管理访问能力位图
     * @param reserved              保留字节
     */
    public IpmiDcmiCapabilities(int conformance, int revision, int mandatoryCapabilities,
                                int optionalCapabilities, int accessCapabilities, int reserved) {
        this.conformance = conformance;
        this.revision = revision;
        this.mandatoryCapabilities = mandatoryCapabilities;
        this.optionalCapabilities = optionalCapabilities;
        this.accessCapabilities = accessCapabilities;
        this.reserved = reserved;
    }

    /**
     * 解析 DCMI 能力响应。
     *
     * <p>响应布局：组扩展 0xDC、一致性版本（2 字节小端）、版本字节、data_byte1..4。</p>
     *
     * @param data 响应数据（不含完成码）
     * @return 能力信息，数据非法返回 null
     */
    public static IpmiDcmiCapabilities parse(byte[] data) {
        if (data == null || data.length < 8 || (data[0] & 0xFF) != GROUP_EXTENSION) {
            return null;
        }
        int conformance = (data[1] & 0xFF) | ((data[2] & 0xFF) << 8);
        int revision = data[3] & 0xFF;
        return new IpmiDcmiCapabilities(conformance, revision,
                data[4] & 0xFF, data[5] & 0xFF, data[6] & 0xFF, data[7] & 0xFF);
    }

    /**
     * 是否支持功耗管理
     *
     * @return 支持返回 true
     */
    public boolean isPowerManagementSupported() {
        return (this.optionalCapabilities & 0x01) != 0;
    }

    /**
     * 是否支持温度监控
     *
     * @return 支持返回 true
     */
    public boolean isTemperatureSupported() {
        return (this.mandatoryCapabilities & 0x08) != 0;
    }

    /**
     * DCMI 规范版本文本（如 1.5）
     *
     * @return 版本文本
     */
    public String getVersionText() {
        return switch (this.conformance) {
            case 0x0001 -> "1.0";
            case 0x0101 -> "1.1";
            case 0x0501 -> "1.5";
            default -> this.revision > 0
                    ? String.valueOf(this.revision)
                    : "-";
        };
    }

    /**
     * 获取Conformance。
     *
     * @return 处理结果。
     */
    public int getConformance() {
        return this.conformance;
    }

    /**
     * 获取Revision。
     *
     * @return 处理结果。
     */
    public int getRevision() {
        return this.revision;
    }

    /**
     * 获取MandatoryCapabilities。
     *
     * @return 处理结果。
     */
    public int getMandatoryCapabilities() {
        return this.mandatoryCapabilities;
    }

    /**
     * 获取OptionalCapabilities。
     *
     * @return 处理结果。
     */
    public int getOptionalCapabilities() {
        return this.optionalCapabilities;
    }

    /**
     * 获取AccessCapabilities。
     *
     * @return 处理结果。
     */
    public int getAccessCapabilities() {
        return this.accessCapabilities;
    }

    /**
     * 获取Reserved。
     *
     * @return 处理结果。
     */
    public int getReserved() {
        return this.reserved;
    }
}
