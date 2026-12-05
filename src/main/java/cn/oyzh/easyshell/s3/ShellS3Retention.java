package cn.oyzh.easyshell.s3;

/**
 * Bucket 默认保留规则。
 *
 * @author oyzh
 * @since 2026-10-09
 */
public class ShellS3Retention {

    private final ShellS3RetentionMode mode;

    private final Integer days;

    private final Integer years;

    /**
     * 构造ShellS3Retention实例
     *
     * @param mode 模式
     * @param days 参数
     * @param years 参数
     */
    private ShellS3Retention(ShellS3RetentionMode mode, Integer days, Integer years) {
        this.mode = mode;
        this.days = days;
        this.years = years;
    }

    /**
     * 获取Days
     *
     * @param mode 模式
     * @param days 参数
     * @return 处理结果
     */
    public static ShellS3Retention ofDays(ShellS3RetentionMode mode, int days) {
        return new ShellS3Retention(mode, days, null);
    }

    /**
     * 获取Years
     *
     * @param mode 模式
     * @param years 参数
     * @return 处理结果
     */
    public static ShellS3Retention ofYears(ShellS3RetentionMode mode, int years) {
        return new ShellS3Retention(mode, null, years);
    }

    /**
     * 获取模式
     *
     * @return 获取到的模式
     */
    public ShellS3RetentionMode getMode() {
        return this.mode;
    }

    /**
     * 获取Days
     *
     * @return 获取到的Days
     */
    public Integer getDays() {
        return this.days;
    }

    /**
     * 获取Years
     *
     * @return 获取到的Years
     */
    public Integer getYears() {
        return this.years;
    }
}
