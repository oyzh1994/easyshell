package cn.oyzh.easyshell.tendis.key;

import cn.oyzh.easyshell.util.tendis.ShellTendisCacheUtil;

/**
 * redis的json值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTendisJsonValue implements ShellTendisKeyValue<String> {

    /**
     * 构造方法
     */
    public ShellTendisJsonValue() {
    }

    /**
     * 构造方法
     *
     * @param value json字符串
     */
    public ShellTendisJsonValue(String value) {
        this.setValue(value);
    }

    /**
     * 创建json值
     *
     * @param value json字符串
     * @return json值
     */
    public static ShellTendisJsonValue valueOf(String value) {
        return new ShellTendisJsonValue(value);
    }

    @Override
    public void setValue(String value) {
        ShellTendisCacheUtil.cacheValue(this.hashCode(), value, "value");
    }

    @Override
    public String getValue() {
        return (String) ShellTendisCacheUtil.loadValue(this.hashCode(), "value");
    }

    @Override
    public boolean hasValue() {
        return ShellTendisCacheUtil.hasValue(this.hashCode(), "value");
    }

    @Override
    public Object getUnSavedValue() {
        return ShellTendisCacheUtil.loadValue(this.hashCode(), "unsaved");
    }

    @Override
    public void clearUnSavedValue() {
        ShellTendisCacheUtil.deleteValue(this.hashCode(), "unsaved");
    }

    @Override
    public boolean hasUnSavedValue() {
        return ShellTendisCacheUtil.hasValue(this.hashCode(), "unsaved");
    }

    @Override
    public void setUnSavedValue(Object unSavedValue) {
        ShellTendisCacheUtil.cacheValue(this.hashCode(), unSavedValue, "unsaved");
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
