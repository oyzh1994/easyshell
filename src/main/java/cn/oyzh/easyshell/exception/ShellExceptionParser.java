package cn.oyzh.easyshell.exception;

import cn.oyzh.common.log.JulLog;
import java.util.function.Function;

/**
 * ssh异常解析器
 *
 * @author oyzh
 * @since 2023-08-16
 */
public class ShellExceptionParser implements Function<Throwable, String> {

    /**
     * 当前实例
     */
    public final static ShellExceptionParser INSTANCE = new ShellExceptionParser();

    @Override
    public String apply(Throwable e) {
        if (e == null) {
            return null;
        }
        Throwable target = unwrap(e);
        String message = target.getMessage();
        if (message == null || message.isBlank()) {
            message = e.getMessage();
        }
        if (target instanceof UnsupportedOperationException
                || target instanceof IllegalArgumentException) {
            return message;
        }
        JulLog.error("Exception caught", e);
        return message;
    }

    private Throwable unwrap(Throwable e) {
        Throwable current = e;
        for (int i = 0; i < 32; i++) {
            Throwable cause = current.getCause();
            if (cause == null || cause == current) {
                break;
            }
            String message = current.getMessage();
            if (message == null || message.isBlank() || message.equals(cause.toString())) {
                current = cause;
                continue;
            }
            break;
        }
        return current;
    }
}
