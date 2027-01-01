package cn.oyzh.easyshell.exception.tendis;

import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.i18n.I18nResourceBundle;

/**
 * Tendis哨兵操作异常
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTendisSentinelOperationException extends ShellException {

    /**
     * 构造函数
     */
    public ShellTendisSentinelOperationException() {
        this(I18nResourceBundle.i18nString("base.sentinel", "base.notSupport", "base.current", "base.operation"));
        // this("哨兵连接不支持此操作");
    }

    /**
     * 构造函数
     *
     * @param msg 异常信息
     */
    public ShellTendisSentinelOperationException(String msg) {
        super(msg);
    }
}
