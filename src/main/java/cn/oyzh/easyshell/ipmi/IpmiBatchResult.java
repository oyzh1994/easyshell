package cn.oyzh.easyshell.ipmi;

/**
 * 单台主机的批量操作结果。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class IpmiBatchResult {

    /**
     * 连接 ID
     */
    private final String connectId;

    /**
     * 连接名称
     */
    private final String name;

    /**
     * 执行的操作
     */
    private final IpmiBatchAction action;

    /**
     * 是否成功
     */
    private final boolean success;

    /**
     * 结果摘要或失败原因
     */
    private final String message;

    /**
     * 耗时（毫秒）
     */
    private final long elapsedMs;

    /**
     * 构造批量操作结果
     *
     * @param connectId 连接 ID
     * @param name      连接名称
     * @param action    操作
     * @param success   是否成功
     * @param message   摘要或失败原因
     * @param elapsedMs 耗时
     */
    public IpmiBatchResult(String connectId, String name, IpmiBatchAction action,
                           boolean success, String message, long elapsedMs) {
        this.connectId = connectId;
        this.name = name;
        this.action = action;
        this.success = success;
        this.message = message;
        this.elapsedMs = elapsedMs;
    }

    public String getConnectId() {
        return this.connectId;
    }

    public String getName() {
        return this.name;
    }

    public IpmiBatchAction getAction() {
        return this.action;
    }

    public boolean isSuccess() {
        return this.success;
    }

    public String getMessage() {
        return this.message;
    }

    public long getElapsedMs() {
        return this.elapsedMs;
    }
}
