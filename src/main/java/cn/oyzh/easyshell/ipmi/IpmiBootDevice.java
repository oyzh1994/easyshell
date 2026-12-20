package cn.oyzh.easyshell.ipmi;

/**
 * IPMI 下次启动设备（Set/Get System Boot Options 参数 5 的 Boot Device Selector）。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public enum IpmiBootDevice {

    /**
     * 不修改（无覆盖）
     */
    NONE(0x00),

    /**
     * 硬盘
     */
    HDD(0x08),

    /**
     * 网络（PXE）
     */
    PXE(0x04),

    /**
     * 光驱
     */
    CDROM(0x14),

    /**
     * BIOS 设置
     */
    BIOS(0x18);

    /**
     * Boot Device Selector 原始值
     */
    private final int selector;

    /**
     * 构造启动设备
     *
     * @param selector 选择器值
     */
    IpmiBootDevice(int selector) {
        this.selector = selector;
    }

    /**
     * 获取选择器值
     *
     * @return 选择器值
     */
    public int selector() {
        return this.selector;
    }

    /**
     * 根据响应字节解析启动设备（忽略低 2 位保留位）
     *
     * @param value 原始字节
     * @return 启动设备，未知值返回 {@link #NONE}
     */
    public static IpmiBootDevice fromSelector(int value) {
        int selector = value & 0xFC;
        for (IpmiBootDevice device : values()) {
            if (device.selector == selector) {
                return device;
            }
        }
        return NONE;
    }
}
