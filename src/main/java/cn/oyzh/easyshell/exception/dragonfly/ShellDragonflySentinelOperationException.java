package cn.oyzh.easyshell.exception.dragonfly;

import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.i18n.I18nResourceBundle;

/**
 * Dragonfly哨兵操作异常
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflySentinelOperationException extends ShellException {

    /**
     * 构造函数
     */
    public ShellDragonflySentinelOperationException() {
        this(I18nResourceBundle.i18nString("base.sentinel", "base.notSupport", "base.current", "base.operation"));
        // this("哨兵连接不支持此操作");
    }

    /**
     * 构造函数
     *
     * @param msg 异常信息
     */
    public ShellDragonflySentinelOperationException(String msg) {
        super(msg);
    }
}
