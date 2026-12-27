package cn.oyzh.easyshell.dto.mqttv5;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * MQTT v5 服务信息行
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5InfoItem {

    /**
     * 名称
     */
    private final StringProperty name = new SimpleStringProperty(this, "name", "");

    /**
     * 值
     */
    private final StringProperty value = new SimpleStringProperty(this, "value", "");

    public ShellMqttV5InfoItem() {
    }

    public ShellMqttV5InfoItem(String name, String value) {
        this.name.set(name);
        this.value.set(value);
    }

    /**
     * 获取名称。
     *
     * @return 处理结果。
     */
    public String getName() {
        return this.name.get();
    }

    /**
     * 设置名称。
     *
     * @param name 名称。
     */
    public void setName(String name) {
        this.name.set(name);
    }

    /**
     * 执行 nameProperty 操作。
     *
     * @return 处理结果。
     */
    public StringProperty nameProperty() {
        return this.name;
    }

    /**
     * 获取值。
     *
     * @return 处理结果。
     */
    public String getValue() {
        return this.value.get();
    }

    /**
     * 设置值。
     *
     * @param value 值。
     */
    public void setValue(String value) {
        this.value.set(value);
    }

    /**
     * 执行 valueProperty 操作。
     *
     * @return 处理结果。
     */
    public StringProperty valueProperty() {
        return this.value;
    }
}