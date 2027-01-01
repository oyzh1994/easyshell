package cn.oyzh.easyshell.garnet.key;

import cn.oyzh.easyshell.util.garnet.ShellGarnetCacheUtil;

/**
 * redis的json值
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellGarnetJsonValue implements ShellGarnetKeyValue<String> {

    /**
     * 构造方法
     */
    public ShellGarnetJsonValue() {
    }

    /**
     * 构造方法
     *
     * @param value json字符串
     */
    public ShellGarnetJsonValue(String value) {
        this.setValue(value);
    }

    /**
     * 创建json值
     *
     * @param value json字符串
     * @return json值
     */
    public static ShellGarnetJsonValue valueOf(String value) {
        return new ShellGarnetJsonValue(value);
    }

    @Override
    public void setValue(String value) {
        ShellGarnetCacheUtil.cacheValue(this.hashCode(), value, "value");
    }

    @Override
    public String getValue() {
        return (String) ShellGarnetCacheUtil.loadValue(this.hashCode(), "value");
    }

    @Override
    public boolean hasValue() {
        return ShellGarnetCacheUtil.hasValue(this.hashCode(), "value");
    }

    @Override
    public Object getUnSavedValue() {
        return ShellGarnetCacheUtil.loadValue(this.hashCode(), "unsaved");
    }

    @Override
    public void clearUnSavedValue() {
        ShellGarnetCacheUtil.deleteValue(this.hashCode(), "unsaved");
    }

    @Override
    public boolean hasUnSavedValue() {
        return ShellGarnetCacheUtil.hasValue(this.hashCode(), "unsaved");
    }

    @Override
    public void setUnSavedValue(Object unSavedValue) {
        ShellGarnetCacheUtil.cacheValue(this.hashCode(), unSavedValue, "unsaved");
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
