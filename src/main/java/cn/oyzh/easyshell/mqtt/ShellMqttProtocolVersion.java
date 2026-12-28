package cn.oyzh.easyshell.mqtt;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;

/**
 * MQTT 协议子版本选项
 *
 * @author oyzh
 * @since 2026-12-28
 */
public enum ShellMqttProtocolVersion {

    /**
     * MQTT v5
     */
    V5("MQTT v5", "5.0", "mqttv5"),

    /**
     * MQTT 3.1.1
     */
    V3_1_1("MQTT 3.1.1", "3.1.1", "mqttv3"),

    /**
     * MQTT 3.1
     */
    V3_1("MQTT 3.1", "3.1", "mqttv3");

    /**
     * 子版本扩展键
     */
    public static final String EXTRA_KEY = "mqttProtocolVersion";

    /**
     * 显示名称
     */
    private final String label;

    /**
     * 子版本编码
     */
    private final String code;

    /**
     * 驱动协议标识
     */
    private final String driverProtocol;

    /**
     * 构造
     *
     * @param label          显示名称
     * @param code           子版本编码
     * @param driverProtocol 驱动协议标识
     */
    ShellMqttProtocolVersion(String label, String code, String driverProtocol) {
        this.label = label;
        this.code = code;
        this.driverProtocol = driverProtocol;
    }

    /**
     * 获取显示名称
     *
     * @return 显示名称
     */
    public String getLabel() {
        return this.label;
    }

    /**
     * 获取子版本编码
     *
     * @return 子版本编码
     */
    public String getCode() {
        return this.code;
    }

    /**
     * 获取连接类型
     *
     * @return 连接类型
     */
    public String getConnectType() {
        return ShellPrototype.MQTT;
    }

    /**
     * 获取驱动协议标识
     *
     * @return 驱动协议标识
     */
    public String getDriverProtocol() {
        return this.driverProtocol;
    }

    /**
     * 获取 MQTT v3 协议版本
     *
     * @return 协议版本，v5 返回 null
     */
    public String getProtocolVersion() {
        return this.isV3() ? this.code : null;
    }

    /**
     * 是否为 MQTT v3 协议
     *
     * @return 结果
     */
    public boolean isV3() {
        return "mqttv3".equals(this.driverProtocol);
    }

    /**
     * 写入连接到子版本扩展属性
     *
     * @param connect 连接
     */
    public void storeTo(ShellConnect connect) {
        if (connect != null) {
            connect.putExtra(EXTRA_KEY, this.code);
            connect.setType(ShellPrototype.MQTT);
        }
    }

    /**
     * 读取连接的子版本，未设置时默认 MQTT v5
     *
     * @param connect 连接
     * @return 子版本
     */
    public static ShellMqttProtocolVersion get(ShellConnect connect) {
        Object value = connect == null ? null : connect.getExtra(EXTRA_KEY);
        return of(value == null ? null : value.toString());
    }

    /**
     * 根据子版本编码解析版本选项
     *
     * @param code 子版本编码
     * @return 版本选项，未知编码默认 MQTT v5
     */
    public static ShellMqttProtocolVersion of(String code) {
        String value = code == null ? "" : code.trim();
        if ("3.1".equals(value)) {
            return V3_1;
        }
        if ("3.1.1".equals(value)) {
            return V3_1_1;
        }
        return V5;
    }

    @Override
    public String toString() {
        return this.label;
    }
}