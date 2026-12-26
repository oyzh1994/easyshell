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

    public String getName() {
        return this.name.get();
    }

    public void setName(String name) {
        this.name.set(name);
    }

    public StringProperty nameProperty() {
        return this.name;
    }

    public String getValue() {
        return this.value.get();
    }

    public void setValue(String value) {
        this.value.set(value);
    }

    public StringProperty valueProperty() {
        return this.value;
    }
}