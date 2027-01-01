package cn.oyzh.easyshell.resp.key;

import cn.oyzh.easyshell.util.resp.ShellRespCacheUtil;

/**
 * redis的json值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespJsonValue implements ShellRespKeyValue<String> {

    /**
     * 构造方法
     */
    public ShellRespJsonValue() {
    }

    /**
     * 构造方法
     *
     * @param value json字符串
     */
    public ShellRespJsonValue(String value) {
        this.setValue(value);
    }

    /**
     * 创建json值
     *
     * @param value json字符串
     * @return json值
     */
    public static ShellRespJsonValue valueOf(String value) {
        return new ShellRespJsonValue(value);
    }

    @Override
    public void setValue(String value) {
        ShellRespCacheUtil.cacheValue(this.hashCode(), value, "value");
    }

    @Override
    public String getValue() {
        return (String) ShellRespCacheUtil.loadValue(this.hashCode(), "value");
    }

    @Override
    public boolean hasValue() {
        return ShellRespCacheUtil.hasValue(this.hashCode(), "value");
    }

    @Override
    public Object getUnSavedValue() {
        return ShellRespCacheUtil.loadValue(this.hashCode(), "unsaved");
    }

    @Override
    public void clearUnSavedValue() {
        ShellRespCacheUtil.deleteValue(this.hashCode(), "unsaved");
    }

    @Override
    public boolean hasUnSavedValue() {
        return ShellRespCacheUtil.hasValue(this.hashCode(), "unsaved");
    }

    @Override
    public void setUnSavedValue(Object unSavedValue) {
        ShellRespCacheUtil.cacheValue(this.hashCode(), unSavedValue, "unsaved");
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
