package cn.oyzh.easyshell.llm;

import java.time.Duration;

/**
 * LLMRequestTimeout 枚举。
 *
 * @author oyzh
 * @since 2026-11-12
 */
public enum LLMRequestTimeout {

    MINUTES_10(10),
    MINUTES_20(20),
    MINUTES_30(30),
    MINUTES_60(60),
    UNLIMITED(0);

    public static final int DEFAULT_MINUTES = MINUTES_30.minutes;

    private final int minutes;

    /**
     * 构造LLMRequestTimeout实例
     *
     * @param minutes 参数
     */
    LLMRequestTimeout(int minutes) {
        this.minutes = minutes;
    }

    /**
     * 获取Minutes
     *
     * @return 获取到的Minutes
     */
    public int getMinutes() {
        return this.minutes;
    }

    /**
     * 获取时长
     *
     * @return 获取到的时长
     */
    public Duration getDuration() {
        return this == UNLIMITED ? null : Duration.ofMinutes(this.minutes);
    }

    /**
     * 从Minutes
     *
     * @param minutes 参数
     * @return 处理结果
     */
    public static LLMRequestTimeout fromMinutes(Integer minutes) {
        if (minutes != null) {
            for (LLMRequestTimeout timeout : values()) {
                if (timeout.minutes == minutes) {
                    return timeout;
                }
            }
        }
        return MINUTES_30;
    }
}
