package cn.oyzh.easyshell.dto.mqttv5;

import java.util.Objects;

/**
 * MQTT v5 用户属性（User Property）
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5UserProperty {

    /**
     * 键
     */
    private String key;

    /**
     * 值
     */
    private String value;

    /**
     * 构造MQTT v5用户属性
     */
    public ShellMqttV5UserProperty() {
    }

    /**
     * 构造MQTT v5用户属性
     *
     * @param key   键
     * @param value 值
     */
    public ShellMqttV5UserProperty(String key, String value) {
        this.key = key;
        this.value = value;
    }

    /**
     * 获取键
     *
     * @return 键
     */
    public String getKey() {
        return key;
    }

    /**
     * 设置键
     *
     * @param key 键
     */
    public void setKey(String key) {
        this.key = key;
    }

    /**
     * 获取值
     *
     * @return 值
     */
    public String getValue() {
        return value;
    }

    /**
     * 设置值
     *
     * @param value 值
     */
    public void setValue(String value) {
        this.value = value;
    }

    /**
     * 是否有效（键非空）
     *
     * @return 结果
     */
    public boolean isValid() {
        return this.key != null && !this.key.isEmpty();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ShellMqttV5UserProperty that)) {
            return false;
        }
        return Objects.equals(key, that.key) && Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(key, value);
    }

    @Override
    public String toString() {
        return (key == null ? "" : key) + "=" + (value == null ? "" : value);
    }
}