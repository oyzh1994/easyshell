package cn.oyzh.easyshell.ipmi;

/**
 * IPMI 开机时长（Get POH Counter 0x06/0x0F）信息。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class IpmiPohInfo {

    /**
     * 每个计数代表的分钟数
     */
    private final int minutesPerCount;

    /**
     * 计数（32 位无符号）
     */
    private final long count;

    /**
     * 构造开机时长信息
     *
     * @param minutesPerCount 每个计数代表的分钟数
     * @param count           计数
     */
    public IpmiPohInfo(int minutesPerCount, long count) {
        this.minutesPerCount = minutesPerCount;
        this.count = count;
    }

    /**
     * 获取每个计数代表的分钟数
     *
     * @return 分钟数
     */
    public int getMinutesPerCount() {
        return this.minutesPerCount;
    }

    /**
     * 获取计数
     *
     * @return 计数
     */
    public long getCount() {
        return this.count;
    }

    /**
     * 总分钟数
     *
     * @return 总分钟数
     */
    public long totalMinutes() {
        return (long) this.minutesPerCount * this.count;
    }

    /**
     * 格式化文本（如 127h 36m）
     *
     * @return 文本
     */
    public String formatText() {
        long minutes = this.totalMinutes();
        long hours = minutes / 60;
        long remain = minutes % 60;
        if (hours > 0) {
            return String.format("%dh %02dm", hours, remain);
        }
        return String.format("%dm", remain);
    }
}
