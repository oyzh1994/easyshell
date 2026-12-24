package cn.oyzh.easyshell.internal;

/**
 * 触发器能力客户端
 * <p>
 * 部分数据库（如 DuckDB）的触发器支持能力取决于引擎版本，
 * 需要客户端在运行时动态判断，而不是固定按数据库方言判定。
 *
 * @author oyzh
 * @since 2026-12-25
 */
public interface ShellTriggerFeatureClient {

    /**
     * 是否支持触发器特性
     *
     * @return 是否支持
     */
    boolean isSupportTriggerFeature();
}