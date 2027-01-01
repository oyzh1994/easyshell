package cn.oyzh.easyshell.exception.resp;

import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.i18n.I18nResourceBundle;

/**
 * Resp哨兵操作异常
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespSentinelOperationException extends ShellException {

    /**
     * 构造函数
     */
    public ShellRespSentinelOperationException() {
        this(I18nResourceBundle.i18nString("base.sentinel", "base.notSupport", "base.current", "base.operation"));
        // this("哨兵连接不支持此操作");
    }

    /**
     * 构造函数
     *
     * @param msg 异常信息
     */
    public ShellRespSentinelOperationException(String msg) {
        super(msg);
    }
}
