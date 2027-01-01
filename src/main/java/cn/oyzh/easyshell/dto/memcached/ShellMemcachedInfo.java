package cn.oyzh.easyshell.dto.memcached;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * memcached 服务端信息（版本与统计快照）
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedInfo {

    /**
     * 服务端版本
     */
    private String version;

    /**
     * 统计数据（保持服务端原始顺序）
     */
    private Map<String, String> stats = new LinkedHashMap<>();

    /**
     * 获取服务端版本
     *
     * @return 服务端版本
     */
    public String getVersion() {
        return version;
    }

    /**
     * 设置服务端版本
     *
     * @param version 服务端版本
     */
    public void setVersion(String version) {
        this.version = version;
    }

    /**
     * 获取统计数据
     *
     * @return 统计数据
     */
    public Map<String, String> getStats() {
        return stats;
    }

    /**
     * 设置统计数据
     *
     * @param stats 统计数据
     */
    public void setStats(Map<String, String> stats) {
        this.stats = stats == null ? new LinkedHashMap<>() : new LinkedHashMap<>(stats);
    }

    /**
     * 获取原始统计值
     *
     * @param name 统计项名称
     * @return 统计值
     */
    public String text(String name) {
        return this.stats.get(name);
    }

    /**
     * 获取长整型统计值
     *
     * @param name 统计项名称
     * @return 统计值，缺失或非法时返回0
     */
    public long number(String name) {
        String value = this.stats.get(name);
        if (value == null || value.isBlank()) {
            return 0;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    /**
     * 获取运行时长（秒）
     *
     * @return 运行时长
     */
    public long uptime() {
        return this.number("uptime");
    }

    /**
     * 获取当前连接数
     *
     * @return 当前连接数
     */
    public long currConnections() {
        return this.number("curr_connections");
    }

    /**
     * 获取总连接数
     *
     * @return 总连接数
     */
    public long totalConnections() {
        return this.number("total_connections");
    }

    /**
     * 获取当前项数
     *
     * @return 当前项数
     */
    public long currItems() {
        return this.number("curr_items");
    }

    /**
     * 获取总项数
     *
     * @return 总项数
     */
    public long totalItems() {
        return this.number("total_items");
    }

    /**
     * 获取已用内存（字节）
     *
     * @return 已用内存
     */
    public long bytes() {
        return this.number("bytes");
    }

    /**
     * 获取最大内存（字节）
     *
     * @return 最大内存
     */
    public long limitMaxBytes() {
        return this.number("limit_maxbytes");
    }

    /**
     * 获取get命令次数
     *
     * @return get命令次数
     */
    public long cmdGet() {
        return this.number("cmd_get");
    }

    /**
     * 获取set命令次数
     *
     * @return set命令次数
     */
    public long cmdSet() {
        return this.number("cmd_set");
    }

    /**
     * 获取命中次数
     *
     * @return 命中次数
     */
    public long getHits() {
        return this.number("get_hits");
    }

    /**
     * 获取未命中次数
     *
     * @return 未命中次数
     */
    public long getMisses() {
        return this.number("get_misses");
    }

    /**
     * 获取驱逐次数
     *
     * @return 驱逐次数
     */
    public long evictions() {
        return this.number("evictions");
    }

    /**
     * 获取过期未取次数
     *
     * @return 过期未取次数
     */
    public long expiredUnfetched() {
        return this.number("expired_unfetched");
    }

    /**
     * 获取线程数
     *
     * @return 线程数
     */
    public long threads() {
        return this.number("threads");
    }

    /**
     * 获取命中率（0-100）
     *
     * @return 命中率
     */
    public double hitRate() {
        long hits = this.getHits();
        long misses = this.getMisses();
        long total = hits + misses;
        if (total <= 0) {
            return 0;
        }
        return hits * 100.0 / total;
    }
}
