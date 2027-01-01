package cn.oyzh.easyshell.exception.dragonfly;

import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.i18n.I18nResourceBundle;

/**
 * Dragonfly集群操作异常
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyClusterOperationException extends ShellException {

    /**
     * 构造函数
     */
    public ShellDragonflyClusterOperationException() {
        this(I18nResourceBundle.i18nString("base.cluster", "base.notSupport", "base.current", "base.operation"));
        // this("Cluster集群不支持此操作");
    }

    /**
     * 构造函数
     *
     * @param msg 异常信息
     */
    public ShellDragonflyClusterOperationException(String msg) {
        super(msg);
    }
}
