package cn.oyzh.easyshell.tendis.key;

/**
 * redis键行
 *
 * @author oyzh
 * @since 2027-01-01
 */
public interface ShellTendisKeyRow extends Cloneable {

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
