package cn.oyzh.easyshell.http;

import cn.oyzh.common.util.StringUtil;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.io.Serializable;

/**
 * HTTP 键值行，用于请求参数、请求头、表单和环境变量。
 *
 * @author oyzh
 * @since 2026-11-08
 */
public class ShellHttpKeyValue implements Serializable {

    /**
     * 是否启用
     */
    private final BooleanProperty enabled = new SimpleBooleanProperty(true);

    /**
     * 键
     */
    private final StringProperty key = new SimpleStringProperty("");

    /**
     * 值
     */
    private final StringProperty value = new SimpleStringProperty("");

    /**
     * 是否文件
     */
    private final BooleanProperty file = new SimpleBooleanProperty(false);

    /**
     * 描述
     */
    private final StringProperty description = new SimpleStringProperty("");

    /**
     * 创建空行
     */
    public ShellHttpKeyValue() {
    }

    /**
     * 创建键值行
     *
     * @param key   键
     * @param value 值
     */
    public ShellHttpKeyValue(String key, String value) {
        this.key.set(key == null ? "" : key);
        this.value.set(value == null ? "" : value);
    }

    /**
     * 判断是否为Enabled
     *
     * @return 是否满足条件
     */
    public boolean isEnabled() {
        return enabled.get();
    }

    /**
     * 设置Enabled
     *
     * @param enabled 参数
     */
    public void setEnabled(boolean enabled) {
        this.enabled.set(enabled);
    }

    /**
     * 获取enabled属性
     *
     * @return 处理结果
     */
    public BooleanProperty enabledProperty() {
        return enabled;
    }

    /**
     * 获取键
     *
     * @return 获取到的键
     */
    public String getKey() {
        return key.get();
    }

    /**
     * 设置键
     *
     * @param key 键
     */
    public void setKey(String key) {
        this.key.set(key == null ? "" : key);
    }

    /**
     * 获取键属性
     *
     * @return 结果字符串
     */
    public StringProperty keyProperty() {
        return key;
    }

    /**
     * 获取值
     *
     * @return 获取到的值
     */
    public String getValue() {
        return value.get();
    }

    /**
     * 设置值
     *
     * @param value 值
     */
    public void setValue(String value) {
        this.value.set(value == null ? "" : value);
    }

    /**
     * 获取值属性
     *
     * @return 结果字符串
     */
    public StringProperty valueProperty() {
        return value;
    }

    /**
     * 判断是否为文件
     *
     * @return 是否满足条件
     */
    public boolean isFile() {
        return file.get();
    }

    /**
     * 设置文件
     *
     * @param file 文件
     */
    public void setFile(boolean file) {
        this.file.set(file);
    }

    /**
     * 获取文件属性
     *
     * @return 处理结果
     */
    public BooleanProperty fileProperty() {
        return file;
    }

    /**
     * 获取Description
     *
     * @return 获取到的Description
     */
    public String getDescription() {
        return description.get();
    }

    /**
     * 设置Description
     *
     * @param description 参数
     */
    public void setDescription(String description) {
        this.description.set(description == null ? "" : description);
    }

    /**
     * 获取description属性
     *
     * @return 结果字符串
     */
    public StringProperty descriptionProperty() {
        return description;
    }

    /**
     * 是否为空行。
     *
     * @return 结果
     */
    public boolean isEmpty() {
        return StringUtil.isBlank(this.getKey()) && StringUtil.isBlank(this.getValue());
    }

    /**
     * 复制当前行。
     *
     * @return 新行
     */
    public ShellHttpKeyValue copy() {
        ShellHttpKeyValue copy = new ShellHttpKeyValue(this.getKey(), this.getValue());
        copy.setEnabled(this.isEnabled());
        copy.setFile(this.isFile());
        copy.setDescription(this.getDescription());
        return copy;
    }

    @Override
    public String toString() {
        return this.getKey() + "=" + this.getValue();
    }
}
