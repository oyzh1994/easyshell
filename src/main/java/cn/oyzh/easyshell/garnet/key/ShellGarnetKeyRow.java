package cn.oyzh.easyshell.garnet.key;

/**
 * redis键行
 *
 * @author oyzh
 * @since 2027-01-02
 */
public interface ShellGarnetKeyRow extends Cloneable {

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
