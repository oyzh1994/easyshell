package cn.oyzh.easyshell.sync.importer;

/**
 * 外部连接配置导入异常
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellConfigImportException extends Exception {

    /**
     * 失败原因
     */
    public enum Reason {
        INVALID_FORMAT,
        PASSPHRASE_REQUIRED,
        WRONG_PASSPHRASE,
        NO_SUPPORTED_CONNECT
    }

    private final Reason reason;

    public ShellConfigImportException(Reason reason) {
        this(reason, null);
    }

    public ShellConfigImportException(Reason reason, Throwable cause) {
        super("External connection import failed: " + reason.name(), cause);
        this.reason = reason;
    }

    public Reason getReason() {
        return this.reason;
    }
}
