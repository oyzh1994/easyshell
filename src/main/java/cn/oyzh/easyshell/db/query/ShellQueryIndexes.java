package cn.oyzh.easyshell.db.query;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 查询补全索引容器
 * <p>
 * 补全索引必须按连接（连接对象）隔离：不同连接的对象不能混用，否则补全会拿到别的库的数据。
 * 容器以连接标识（{@code 连接对象id}）为键保存索引，<b>不持有客户端或连接对象的强引用</b>，
 * 因此索引可以被安全回收。
 * <p>
 * 索引按需创建：只有真正用到补全（激活作用域/刷新对象）的连接才会有索引，
 * 连接打开时不做任何预加载。
 * <p>
 * 索引闲置回收：连接超过 {@link #DEFAULT_IDLE_TIMEOUT_MS} 未使用时，
 * 在下一次访问时被惰性回收；连接数量超过 {@link #DEFAULT_MAX_CONNECT_SIZE} 时优先回收最久未使用的索引。
 *
 * @param <D> 库（模式）对象类型
 * @param <T> 表对象类型
 * @param <V> 视图对象类型
 * @param <F> 函数对象类型
 * @param <P> 存储过程对象类型
 * @param <S> 序列对象类型
 * @param <E> 事件对象类型
 * @author oyzh
 * @since 2026-12-06
 */
public class ShellQueryIndexes<D, T, V, F, P, S, E> {

    /**
     * 默认闲置回收时长：30分钟未使用即回收
     */
    public static final long DEFAULT_IDLE_TIMEOUT_MS = 30 * 60 * 1000L;

    /**
     * 回收检查的最小间隔：避免每次访问都遍历全部连接
     */
    private static final long EVICT_INTERVAL_MS = 60 * 1000L;

    /**
     * 连接索引数量上限的默认值
     * <p>
     * 上限只是防止索引无限膨胀的兜底：单个索引体积很小（仅对象名列表），
     * 取 32 足以覆盖「同时打开几十个连接来回切换」的常规用法，
     * 又不会让闲置连接长期占着名额把正在用的连接挤掉。
     */
    public static final int DEFAULT_MAX_CONNECT_SIZE = 32;

    /**
     * 连接标识 -> 连接索引
     */
    private final Map<String, Holder> holders = new ConcurrentHashMap<>();

    /**
     * 闲置回收时长
     */
    private volatile long idleTimeoutMs = DEFAULT_IDLE_TIMEOUT_MS;

    /**
     * 连接索引数量上限
     */
    private volatile int maxConnectSize = DEFAULT_MAX_CONNECT_SIZE;

    /**
     * 下次允许回收检查的时间戳
     */
    private final AtomicLong nextEvictTime = new AtomicLong();

    /**
     * 获取连接索引（不存在时按需创建）
     *
     * @param connectId 连接标识，通常为连接对象id
     * @return 连接索引
     */
    public ShellQueryIndex<D, T, V, F, P, S, E> index(String connectId) {
        this.evictIdleIfNeeded();
        return this.holder(connectId).index;
    }

    /**
     * 释放指定连接的索引
     *
     * @param connectId 连接标识
     */
    public void release(String connectId) {
        if (connectId != null) {
            this.holders.remove(connectId);
        }
    }

    /**
     * 释放全部索引
     */
    public void releaseAll() {
        this.holders.clear();
    }

    /**
     * 获取索引数量
     *
     * @return 索引数量
     */
    public int size() {
        return this.holders.size();
    }

    /**
     * 获取闲置回收时长
     *
     * @return 闲置回收时长（毫秒）
     */
    public long getIdleTimeoutMs() {
        return this.idleTimeoutMs;
    }

    /**
     * 设置闲置回收时长
     *
     * @param idleTimeoutMs 闲置回收时长（毫秒）
     */
    public void setIdleTimeoutMs(long idleTimeoutMs) {
        this.idleTimeoutMs = idleTimeoutMs;
    }

    /**
     * 获取连接索引数量上限
     *
     * @return 数量上限
     */
    public int getMaxConnectSize() {
        return this.maxConnectSize;
    }

    /**
     * 设置连接索引数量上限
     *
     * @param maxConnectSize 数量上限
     */
    public void setMaxConnectSize(int maxConnectSize) {
        this.maxConnectSize = maxConnectSize;
    }

    /**
     * 立即回收闲置索引（不做间隔限制）
     *
     * @return 回收数量
     */
    public int evictIdle() {
        long now = System.currentTimeMillis();
        int size = this.holders.size();
        this.holders.entrySet().removeIf(entry -> now - entry.getValue().lastAccess > this.idleTimeoutMs);
        // 数量超限时，回收最久未使用的索引
        int overflow = this.holders.size() - this.maxConnectSize;
        if (overflow > 0) {
            List<Map.Entry<String, Holder>> entries = new ArrayList<>(this.holders.entrySet());
            entries.sort(Comparator.comparingLong(entry -> entry.getValue().lastAccess));
            for (int i = 0; i < overflow; i++) {
                this.holders.remove(entries.get(i).getKey());
            }
        }
        return size - this.holders.size();
    }

    /**
     * 按间隔惰性回收闲置索引
     */
    private void evictIdleIfNeeded() {
        long now = System.currentTimeMillis();
        long next = this.nextEvictTime.get();
        if (now < next) {
            return;
        }
        if (this.nextEvictTime.compareAndSet(next, now + EVICT_INTERVAL_MS)) {
            this.evictIdle();
        }
    }

    /**
     * 获取连接索引持有者，不存在时创建
     *
     * @param connectId 连接标识
     * @return 连接索引持有者
     */
    private Holder holder(String connectId) {
        String key = connectId == null ? "" : connectId;
        Holder holder = this.holders.computeIfAbsent(key, item -> new Holder());
        holder.lastAccess = System.currentTimeMillis();
        return holder;
    }

    /**
     * 连接索引持有者
     */
    private final class Holder {

        /**
         * 连接索引
         */
        private final ShellQueryIndex<D, T, V, F, P, S, E> index = new ShellQueryIndex<>();

        /**
         * 最近访问时间
         */
        private volatile long lastAccess = System.currentTimeMillis();
    }
}
