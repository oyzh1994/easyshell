package cn.oyzh.easyshell.ipmi;

/**
 * DCMI 功耗读数（Get Power Reading，NetFn 0x2C / Cmd 0x02）。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class IpmiDcmiPowerReading {

    /**
     * 当前功耗（瓦）
     */
    private final int currentPower;

    /**
     * 统计周期内最小功耗（瓦）
     */
    private final int minimumPower;

    /**
     * 统计周期内最大功耗（瓦）
     */
    private final int maximumPower;

    /**
     * 统计周期内平均功耗（瓦）
     */
    private final int averagePower;

    /**
     * 时间戳（秒）
     */
    private final long timestamp;

    /**
     * 统计采样周期（毫秒）
     */
    private final long samplePeriodMs;

    /**
     * 状态字节
     */
    private final int state;

    /**
     * 构造功耗读数
     *
     * @param currentPower   当前功耗
     * @param minimumPower   最小功耗
     * @param maximumPower   最大功耗
     * @param averagePower   平均功耗
     * @param timestamp      时间戳
     * @param samplePeriodMs 采样周期（毫秒）
     * @param state          状态字节
     */
    public IpmiDcmiPowerReading(int currentPower, int minimumPower, int maximumPower, int averagePower,
                                long timestamp, long samplePeriodMs, int state) {
        this.currentPower = currentPower;
        this.minimumPower = minimumPower;
        this.maximumPower = maximumPower;
        this.averagePower = averagePower;
        this.timestamp = timestamp;
        this.samplePeriodMs = samplePeriodMs;
        this.state = state;
    }

    /**
     * 解析功耗读数响应。
     *
     * <p>响应布局：组扩展 0xDC、当前功耗、最小功耗、最大功耗、平均功耗（各 2 字节小端）、
     * 时间戳（4 字节小端）、采样周期（4 字节小端，毫秒）、状态（1 字节）。</p>
     *
     * @param data 响应数据（不含完成码）
     * @return 功耗读数，数据非法返回 null
     */
    public static IpmiDcmiPowerReading parse(byte[] data) {
        if (data == null || data.length < 18 || (data[0] & 0xFF) != IpmiDcmiCapabilities.GROUP_EXTENSION) {
            return null;
        }
        int current = u16(data, 1);
        int min = u16(data, 3);
        int max = u16(data, 5);
        int average = u16(data, 7);
        long timestamp = u32(data, 9);
        long sample = u32(data, 13);
        int state = data[17] & 0xFF;
        return new IpmiDcmiPowerReading(current, min, max, average, timestamp, sample, state);
    }

    /**
     * 读取 2 字节小端无符号整数
     *
     * @param data  数据
     * @param index 偏移
     * @return 数值
     */
    private static int u16(byte[] data, int index) {
        return (data[index] & 0xFF) | ((data[index + 1] & 0xFF) << 8);
    }

    /**
     * 读取 4 字节小端无符号整数
     *
     * @param data  数据
     * @param index 偏移
     * @return 数值
     */
    private static long u32(byte[] data, int index) {
        return (data[index] & 0xFFL)
                | ((data[index + 1] & 0xFFL) << 8)
                | ((data[index + 2] & 0xFFL) << 16)
                | ((data[index + 3] & 0xFFL) << 24);
    }

    /**
     * 功耗限制是否处于激活状态（状态字节 bit6）
     *
     * @return 激活返回 true
     */
    public boolean isPowerLimitActive() {
        return (this.state & 0x40) != 0;
    }

    /**
     * 获取当前Power。
     *
     * @return 处理结果。
     */
    public int getCurrentPower() {
        return this.currentPower;
    }

    /**
     * 获取MinimumPower。
     *
     * @return 处理结果。
     */
    public int getMinimumPower() {
        return this.minimumPower;
    }

    /**
     * 获取MaximumPower。
     *
     * @return 处理结果。
     */
    public int getMaximumPower() {
        return this.maximumPower;
    }

    /**
     * 获取AveragePower。
     *
     * @return 处理结果。
     */
    public int getAveragePower() {
        return this.averagePower;
    }

    /**
     * 获取Timestamp。
     *
     * @return 处理结果。
     */
    public long getTimestamp() {
        return this.timestamp;
    }

    /**
     * 获取SamplePeriodMs。
     *
     * @return 处理结果。
     */
    public long getSamplePeriodMs() {
        return this.samplePeriodMs;
    }

    /**
     * 获取状态。
     *
     * @return 处理结果。
     */
    public int getState() {
        return this.state;
    }
}
