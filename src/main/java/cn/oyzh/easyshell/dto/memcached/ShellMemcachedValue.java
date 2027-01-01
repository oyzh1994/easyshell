package cn.oyzh.easyshell.dto.memcached;

import java.nio.charset.StandardCharsets;

/**
 * memcached 键值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedValue {

    /**
     * 键
     */
    private String key;

    /**
     * 标志位
     */
    private int flags;

    /**
     * cas值（-1表示未知）
     */
    private long cas = -1;

    /**
     * 值数据
     */
    private byte[] value;

    /**
     * 过期时间（毫秒时间戳，-1表示永不过期或未知）
     */
    private long expireAt = -1;

    /**
     * 剩余存活时间（秒，null表示未知，-1表示永不过期）
     */
    private Long ttlSeconds;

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
     * 获取值数据
     *
     * @return 值数据
     */
    public byte[] getValue() {
        return value;
    }

    /**
     * 设置值数据
     *
     * @param value 值数据
     */
    public void setValue(byte[] value) {
        this.value = value;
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
     * 获取值文本
     *
     * @return 值文本
     */
    public String valueText() {
        return new String(this.value == null ? new byte[0] : this.value, StandardCharsets.UTF_8);
    }

    /**
     * 获取值大小
     *
     * @return 值大小（字节）
     */
    public int valueSize() {
        return this.value == null ? 0 : this.value.length;
    }

    /**
     * 是否有cas值
     *
     * @return 结果
     */
    public boolean hasCas() {
        return this.cas >= 0;
    }
}
