package cn.oyzh.easyshell.exception.resp;

import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.i18n.I18nResourceBundle;

/**
 * Resp集群操作异常
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespClusterOperationException extends ShellException {

    /**
     * 构造函数
     */
    public ShellRespClusterOperationException() {
        this(I18nResourceBundle.i18nString("base.cluster", "base.notSupport", "base.current", "base.operation"));
        // this("Cluster集群不支持此操作");
    }

    /**
     * 构造函数
     *
     * @param msg 异常信息
     */
    public ShellRespClusterOperationException(String msg) {
        super(msg);
    }
}
