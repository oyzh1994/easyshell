package cn.oyzh.easyshell.exception.garnet;

import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.i18n.I18nResourceBundle;

/**
 * Garnet哨兵操作异常
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellGarnetSentinelOperationException extends ShellException {

    /**
     * 构造函数
     */
    public ShellGarnetSentinelOperationException() {
        this(I18nResourceBundle.i18nString("base.sentinel", "base.notSupport", "base.current", "base.operation"));
        // this("哨兵连接不支持此操作");
    }

    /**
     * 构造函数
     *
     * @param msg 异常信息
     */
    public ShellGarnetSentinelOperationException(String msg) {
        super(msg);
    }
}
