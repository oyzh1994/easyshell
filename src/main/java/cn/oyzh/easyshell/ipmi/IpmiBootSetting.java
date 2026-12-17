package cn.oyzh.easyshell.ipmi;

/**
 * IPMI 启动选项快照（Get System Boot Options 参数 5）。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class IpmiBootSetting {

    /**
     * 启动设备
     */
    private final IpmiBootDevice device;

    /**
     * 是否永久生效（false 为仅下次启动）
     */
    private final boolean persistent;

    /**
     * Boot Flags 有效位（BMC 是否已设置有效启动标志）
     */
    private final boolean valid;

    /**
     * 构造启动选项快照
     *
     * @param device     启动设备
     * @param persistent 是否永久生效
     * @param valid      标志是否有效
     */
    public IpmiBootSetting(IpmiBootDevice device, boolean persistent, boolean valid) {
        this.device = device == null ? IpmiBootDevice.NONE : device;
        this.persistent = persistent;
        this.valid = valid;
    }

    /**
     * 获取启动设备
     *
     * @return 启动设备
     */
    public IpmiBootDevice getDevice() {
        return this.device;
    }

    /**
     * 是否永久生效
     *
     * @return 永久生效返回 true
     */
    public boolean isPersistent() {
        return this.persistent;
    }

    /**
     * 标志是否有效
     *
     * @return 有效返回 true
     */
    public boolean isValid() {
        return this.valid;
    }
}
