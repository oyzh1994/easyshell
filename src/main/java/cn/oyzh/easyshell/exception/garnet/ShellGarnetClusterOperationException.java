package cn.oyzh.easyshell.exception.garnet;

import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.i18n.I18nResourceBundle;

/**
 * Garnet集群操作异常
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellGarnetClusterOperationException extends ShellException {

    /**
     * 构造函数
     */
    public ShellGarnetClusterOperationException() {
        this(I18nResourceBundle.i18nString("base.cluster", "base.notSupport", "base.current", "base.operation"));
        // this("Cluster集群不支持此操作");
    }

    /**
     * 构造函数
     *
     * @param msg 异常信息
     */
    public ShellGarnetClusterOperationException(String msg) {
        super(msg);
    }
}
