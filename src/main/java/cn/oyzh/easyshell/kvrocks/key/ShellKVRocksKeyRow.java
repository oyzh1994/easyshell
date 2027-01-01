package cn.oyzh.easyshell.kvrocks.key;

/**
 * redis键行
 *
 * @author oyzh
 * @since 2027-01-02
 */
public interface ShellKVRocksKeyRow extends Cloneable {

    /**
     * 获取值
     *
     * @return 值
     */
    String getValue();

    /**
     * 设置值
     *
     * @param value 值
     */
    void setValue(String value);
}
