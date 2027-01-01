package cn.oyzh.easyshell.dto.memcached;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * memcached 键元数据
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedKeyItem {

    /**
     * 键
     */
    private String key;

    /**
     * 标志位（-1表示未知）
     */
    private int flags = -1;

    /**
     * cas值（-1表示未知）
     */
    private long cas = -1;

    /**
     * 数据大小（-1表示未知）
     */
    private long size = -1;

    /**
     * 过期时间（毫秒时间戳，-1表示永不过期或未知）
     */
    private long expireAt = -1;

    /**
     * 剩余存活时间（秒，null表示未知，-1表示永不过期）
     */
    private Long ttlSeconds;

    /**
     * 最后访问时间（毫秒时间戳，-1表示未知）
     */
    private long lastAccessAt = -1;

    /**
     * 是否被访问过（null表示未知）
     */
    private Boolean fetched;

    /**
     * slab类别（-1表示未知）
     */
    private int cls = -1;

    /**
     * 其他原始字段
     */
    private Map<String, String> extras = new LinkedHashMap<>();

    /**
     * 获取键
     *
     * @return 键
     */
    public String getKey() {
        return key;
    }

    /**
     * 设置键
     *
     * @param key 键
     */
    public void setKey(String key) {
        this.key = key;
    }

    /**
     * 获取标志位
     *
     * @return 标志位
     */
    public int getFlags() {
        return flags;
    }

    /**
     * 设置标志位
     *
     * @param flags 标志位
     */
    public void setFlags(int flags) {
        this.flags = flags;
    }

    /**
     * 获取cas值
     *
     * @return cas值
     */
    public long getCas() {
        return cas;
    }

    /**
     * 设置cas值
     *
     * @param cas cas值
     */
    public void setCas(long cas) {
        this.cas = cas;
    }

    /**
     * 获取数据大小
     *
     * @return 数据大小
     */
    public long getSize() {
        return size;
    }

    /**
     * 设置数据大小
     *
     * @param size 数据大小
     */
    public void setSize(long size) {
        this.size = size;
    }

    /**
     * 获取过期时间
     *
     * @return 过期时间（毫秒时间戳，-1表示永不过期或未知）
     */
    public long getExpireAt() {
        return expireAt;
    }

    /**
     * 设置过期时间
     *
     * @param expireAt 过期时间（毫秒时间戳）
     */
    public void setExpireAt(long expireAt) {
        this.expireAt = expireAt;
    }

    /**
     * 获取剩余存活时间
     *
     * @return 剩余存活时间（秒，null表示未知，-1表示永不过期）
     */
    public Long getTtlSeconds() {
        return ttlSeconds;
    }

    /**
     * 设置剩余存活时间
     *
     * @param ttlSeconds 剩余存活时间（秒）
     */
    public void setTtlSeconds(Long ttlSeconds) {
        this.ttlSeconds = ttlSeconds;
    }

    /**
     * 获取最后访问时间
     *
     * @return 最后访问时间（毫秒时间戳，-1表示未知）
     */
    public long getLastAccessAt() {
        return lastAccessAt;
    }

    /**
     * 设置最后访问时间
     *
     * @param lastAccessAt 最后访问时间（毫秒时间戳）
     */
    public void setLastAccessAt(long lastAccessAt) {
        this.lastAccessAt = lastAccessAt;
    }

    /**
     * 获取是否被访问过
     *
     * @return 结果
     */
    public Boolean getFetched() {
        return fetched;
    }

    /**
     * 设置是否被访问过
     *
     * @param fetched 是否被访问过
     */
    public void setFetched(Boolean fetched) {
        this.fetched = fetched;
    }

    /**
     * 获取slab类别
     *
     * @return slab类别
     */
    public int getCls() {
        return cls;
    }

    /**
     * 设置slab类别
     *
     * @param cls slab类别
     */
    public void setCls(int cls) {
        this.cls = cls;
    }

    /**
     * 获取其他原始字段
     *
     * @return 其他原始字段
     */
    public Map<String, String> getExtras() {
        return extras;
    }

    /**
     * 设置其他原始字段
     *
     * @param extras 其他原始字段
     */
    public void setExtras(Map<String, String> extras) {
        this.extras = extras;
    }

    /**
     * 是否有TTL信息
     *
     * @return 结果
     */
    public boolean hasTtl() {
        return this.ttlSeconds != null;
    }
}
