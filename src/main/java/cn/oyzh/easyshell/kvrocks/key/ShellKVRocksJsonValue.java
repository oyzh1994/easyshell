package cn.oyzh.easyshell.kvrocks.key;

import cn.oyzh.easyshell.util.kvrocks.ShellKVRocksCacheUtil;

/**
 * redis的json值
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksJsonValue implements ShellKVRocksKeyValue<String> {

    /**
     * 构造方法
     */
    public ShellKVRocksJsonValue() {
    }

    /**
     * 构造方法
     *
     * @param value json字符串
     */
    public ShellKVRocksJsonValue(String value) {
        this.setValue(value);
    }

    /**
     * 创建json值
     *
     * @param value json字符串
     * @return json值
     */
    public static ShellKVRocksJsonValue valueOf(String value) {
        return new ShellKVRocksJsonValue(value);
    }

    @Override
    public void setValue(String value) {
        ShellKVRocksCacheUtil.cacheValue(this.hashCode(), value, "value");
    }

    @Override
    public String getValue() {
        return (String) ShellKVRocksCacheUtil.loadValue(this.hashCode(), "value");
    }

    @Override
    public boolean hasValue() {
        return ShellKVRocksCacheUtil.hasValue(this.hashCode(), "value");
    }

    @Override
    public Object getUnSavedValue() {
        return ShellKVRocksCacheUtil.loadValue(this.hashCode(), "unsaved");
    }

    @Override
    public void clearUnSavedValue() {
        ShellKVRocksCacheUtil.deleteValue(this.hashCode(), "unsaved");
    }

    @Override
    public boolean hasUnSavedValue() {
        return ShellKVRocksCacheUtil.hasValue(this.hashCode(), "unsaved");
    }

    @Override
    public void setUnSavedValue(Object unSavedValue) {
        ShellKVRocksCacheUtil.cacheValue(this.hashCode(), unSavedValue, "unsaved");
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
