package cn.oyzh.easyshell.ipmi;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 传感器读数趋势采样（内存环形缓冲）。
 *
 * <p>设备页每次刷新（手动刷新或自动刷新）时对带数值读数的传感器记录采样点，
 * 每个传感器最多保留 {@link #MAX_SAMPLES} 个点，超出后驱逐最早采样。</p>
 *
 * @author oyzh
 * @since 2026-12-18
 */
public final class IpmiSensorTrend {

    /**
     * 每个传感器最大采样点数
     */
    public static final int MAX_SAMPLES = 120;

    /**
     * 传感器编号到采样序列的映射
     */
    private final Map<Integer, Deque<Sample>> samples = new LinkedHashMap<>();

    /**
     * 记录采样点
     *
     * @param sensorNumber 传感器编号
     * @param value        数值读数
     * @param timestamp    时间戳（毫秒）
     */
    public synchronized void record(int sensorNumber, double value, long timestamp) {
        Deque<Sample> queue = this.samples.computeIfAbsent(sensorNumber, key -> new ArrayDeque<>());
        queue.addLast(new Sample(timestamp, value));
        while (queue.size() > MAX_SAMPLES) {
            queue.removeFirst();
        }
    }

    /**
     * 获取指定传感器的采样点副本（按时间正序）
     *
     * @param sensorNumber 传感器编号
     * @return 采样列表
     */
    public synchronized List<Sample> samples(int sensorNumber) {
        Deque<Sample> queue = this.samples.get(sensorNumber);
        return queue == null ? new ArrayList<>() : new ArrayList<>(queue);
    }

    /**
     * 获取指定传感器的采样数量
     *
     * @param sensorNumber 传感器编号
     * @return 数量
     */
    public synchronized int size(int sensorNumber) {
        Deque<Sample> queue = this.samples.get(sensorNumber);
        return queue == null ? 0 : queue.size();
    }

    /**
     * 清空全部采样
     */
    public synchronized void clear() {
        this.samples.clear();
    }

    /**
     * 采样点
     */
    public static final class Sample {

        /**
         * 采样时间戳（毫秒）
         */
        private final long timestamp;

        /**
         * 采样数值
         */
        private final double value;

        /**
         * 构造采样点
         *
         * @param timestamp 时间戳
         * @param value     数值
         */
        public Sample(long timestamp, double value) {
            this.timestamp = timestamp;
            this.value = value;
        }

        /**
         * 获取时间戳
         *
         * @return 毫秒时间戳
         */
        public long getTimestamp() {
            return timestamp;
        }

        /**
         * 获取数值
         *
         * @return 数值
         */
        public double getValue() {
            return value;
        }
    }
}
