package cn.oyzh.easyshell.dragonfly.key;

import cn.oyzh.easyshell.util.dragonfly.ShellDragonflyCacheUtil;

/**
 * dragonfly的json值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyJsonValue implements ShellDragonflyKeyValue<String> {

    /**
     * 构造方法
     */
    public ShellDragonflyJsonValue() {
    }

    /**
     * 构造方法
     *
     * @param value json字符串
     */
    public ShellDragonflyJsonValue(String value) {
        this.setValue(value);
    }

    /**
     * 创建json值
     *
     * @param value json字符串
     * @return json值
     */
    public static ShellDragonflyJsonValue valueOf(String value) {
        return new ShellDragonflyJsonValue(value);
    }

    @Override
    public void setValue(String value) {
        ShellDragonflyCacheUtil.cacheValue(this.hashCode(), value, "value");
    }

    @Override
    public String getValue() {
        return (String) ShellDragonflyCacheUtil.loadValue(this.hashCode(), "value");
    }

    @Override
    public boolean hasValue() {
        return ShellDragonflyCacheUtil.hasValue(this.hashCode(), "value");
    }

    @Override
    public Object getUnSavedValue() {
        return ShellDragonflyCacheUtil.loadValue(this.hashCode(), "unsaved");
    }

    @Override
    public void clearUnSavedValue() {
        ShellDragonflyCacheUtil.deleteValue(this.hashCode(), "unsaved");
    }

    @Override
    public boolean hasUnSavedValue() {
        return ShellDragonflyCacheUtil.hasValue(this.hashCode(), "unsaved");
    }

    @Override
    public void setUnSavedValue(Object unSavedValue) {
        ShellDragonflyCacheUtil.cacheValue(this.hashCode(), unSavedValue, "unsaved");
    }

    /**
     * 获取字符串值
     *
     * @return 字符串值
     */
    public String stringValue() {
        Object value = this.getValue();
        if (value instanceof String s) {
            return s;
        }
        if (value instanceof byte[] bytes) {
            return new String(bytes);
        }
        return "";
    }
}
