package cn.oyzh.easyshell.exception.kvrocks;

import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.i18n.I18nResourceBundle;

/**
 * KVRocks哨兵操作异常
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksSentinelOperationException extends ShellException {

    /**
     * 构造函数
     */
    public ShellKVRocksSentinelOperationException() {
        this(I18nResourceBundle.i18nString("base.sentinel", "base.notSupport", "base.current", "base.operation"));
        // this("哨兵连接不支持此操作");
    }

    /**
     * 构造函数
     *
     * @param msg 异常信息
     */
    public ShellKVRocksSentinelOperationException(String msg) {
        super(msg);
    }
}
