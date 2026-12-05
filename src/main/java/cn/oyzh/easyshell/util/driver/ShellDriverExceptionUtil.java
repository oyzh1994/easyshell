package cn.oyzh.easyshell.util.driver;

import cn.oyzh.fx.db.DBDriverNotFoundException;

/**
 * JDBC Provider 异常判断。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public final class ShellDriverExceptionUtil {

    /**
     * 构造ShellDriverExceptionUtil实例
     */
    private ShellDriverExceptionUtil() {
    }

    /**
     * 判断异常链中是否包含缺失驱动异常。
     *
     * @param ex 异常
     * @return 结果
     */
    public static boolean isMissingDriver(Throwable ex) {
        Throwable current = ex;
        while (current != null) {
            if (current instanceof DBDriverNotFoundException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
