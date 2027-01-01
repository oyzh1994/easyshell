package cn.oyzh.easyshell.exception.tendis;

import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.i18n.I18nResourceBundle;

/**
 * Tendis集群操作异常
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTendisClusterOperationException extends ShellException {

    /**
     * 构造函数
     */
    public ShellTendisClusterOperationException() {
        this(I18nResourceBundle.i18nString("base.cluster", "base.notSupport", "base.current", "base.operation"));
        // this("Cluster集群不支持此操作");
    }

    /**
     * 构造函数
     *
     * @param msg 异常信息
     */
    public ShellTendisClusterOperationException(String msg) {
        super(msg);
    }
}
