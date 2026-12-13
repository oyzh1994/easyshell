package cn.oyzh.easyshell.db.query;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 查询补全索引
 * <p>
 * 每个索引实例只描述一个连接（连接对象）的数据，连接之间的索引互不共享，
 * 由 {@link ShellQueryIndexes} 按连接标识管理并负责闲置回收。
 * <p>
 * 索引内部按作用域保存，作用域为「库+模式」组合（{@code 库.模式}）或单层的库名/模式名；
 * 补全时仅使用当前作用域的对象，其他库与模式的数据不加载。库列表（模式列表）与作用域无关，
 * 属于连接级数据。
 *
 * @param <D> 库（模式）对象类型
 * @param <T> 表对象类型
 * @param <V> 视图对象类型
 * @param <F> 函数对象类型
 * @param <P> 存储过程对象类型
 * @param <S> 序列对象类型
 * @param <E> 事件对象类型
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellQueryIndex<D, T, V, F, P, S, E> {

    /**
     * 作用域索引集合
     */
    private final Map<String, Scope<T, V, F, P, S, E>> scopes = new ConcurrentHashMap<>();

    /**
     * 最大作用域缓存数量，超出后清理历史作用域，避免单个连接的索引持续膨胀
     */
    private static final int MAX_SCOPE_SIZE = 20;

    /**
     * 库（模式）列表，属于连接级数据
     */
    private final List<D> databases = new CopyOnWriteArrayList<>();

    /**
     * 库（模式）列表是否已加载
     */
    private volatile boolean databasesLoaded;

    /**
     * 库（模式）列表是否正在加载（CAS 防重入）
     * <p>
     * 库列表加载为异步任务，加载期间 {@link #databasesLoaded} 仍为 false，
     * 查询编辑器每次按键都会触发补全激活，若仅凭 loaded 判重会在加载窗口期
     * 重复启动大量 selectSchemas/selectDatabases 线程，打满连接池并卡住输入。
     */
    private final AtomicBoolean databasesLoading = new AtomicBoolean(false);

    /**
     * 库（模式）列表实际发起加载的次数（诊断用，验证防重入）
     */
    private final AtomicLong databasesLoadCount = new AtomicLong();

    /**
     * 空作用域，未激活任何作用域时使用
     */
    private final Scope<T, V, F, P, S, E> empty = new Scope<>();

    /**
     * 当前作用域名称
     */
    private volatile String currentScope;

    /**
     * 当前作用域索引
     */
    private volatile Scope<T, V, F, P, S, E> current;

    /**
     * 激活作用域
     * <p>
     * 作用域的索引数据在加载完成后才会生效，加载前补全拿到的为空列表。
     *
     * @param scope 作用域名称
     * @return 作用域索引
     */
    public Scope<T, V, F, P, S, E> use(String scope) {
        String key = scope == null ? "" : scope;
        Scope<T, V, F, P, S, E> index = this.scopes.computeIfAbsent(key, item -> new Scope<>());
        this.currentScope = key;
        this.current = index;
        // 清理历史作用域，仅保留当前作用域
        if (this.scopes.size() > MAX_SCOPE_SIZE) {
            this.scopes.entrySet().removeIf(entry -> !entry.getKey().equals(key));
        }
        return index;
    }

    /**
     * 获取指定作用域的索引（不改变当前作用域）
     *
     * @param scope 作用域名称
     * @return 作用域索引
     */
    public Scope<T, V, F, P, S, E> scopeOf(String scope) {
        String key = scope == null ? "" : scope;
        return this.scopes.computeIfAbsent(key, item -> new Scope<>());
    }

    /**
     * 获取当前作用域名称
     *
     * @return 作用域名称，未激活时返回 null
     */
    public String currentScope() {
        return this.currentScope;
    }

    /**
     * 获取当前作用域索引
     *
     * @return 作用域索引
     */
    public Scope<T, V, F, P, S, E> current() {
        Scope<T, V, F, P, S, E> scope = this.current;
        return scope == null ? this.empty : scope;
    }

    /**
     * 失效其它作用域
     * <p>
     * 对象变更事件只声明对象种类，不保证携带作用域：变更可能发生在非当前库/模式下。
     * 当前作用域由各族的 {@code refreshXxx} 精确刷新，其余作用域在这里清空并标记为未加载，
     * 下次激活时按需重新拉取，避免补全读到变更前的旧数据。
     */
    public void invalidateOtherScopes() {
        String current = this.currentScope == null ? "" : this.currentScope;
        this.scopes.forEach((key, scope) -> {
            if (!key.equals(current)) {
                scope.clear();
                scope.setLoaded(false);
            }
        });
    }

    /**
     * 获取库（模式）列表
     *
     * @return 库（模式）列表
     */
    public List<D> databases() {
        return this.databases;
    }

    /**
     * 库（模式）列表是否已加载
     *
     * @return 结果
     */
    public boolean isDatabasesLoaded() {
        return this.databasesLoaded;
    }

    /**
     * 设置库（模式）列表是否已加载
     *
     * @param loaded 是否已加载
     */
    public void setDatabasesLoaded(boolean loaded) {
        this.databasesLoaded = loaded;
    }

    /**
     * 尝试占用库（模式）列表加载任务（CAS 防重入）
     * <p>
     * 未加载且无其它加载任务在途时占用成功，调用方负责在加载结束后调用
     * {@link #endDatabasesLoad()}；已加载或已有任务在加载时返回 false，
     * 避免查询编辑器连续按键在加载窗口期重复发起库列表查询。
     *
     * @return true=本次占用成功，需要发起加载
     */
    public boolean tryBeginDatabasesLoad() {
        if (this.databasesLoaded) {
            return false;
        }
        if (this.databasesLoading.compareAndSet(false, true)) {
            this.databasesLoadCount.incrementAndGet();
            return true;
        }
        return false;
    }

    /**
     * 结束库（模式）列表加载，释放防重入标志
     */
    public void endDatabasesLoad() {
        this.databasesLoading.set(false);
    }

    /**
     * 库（模式）列表是否正在加载
     *
     * @return 结果
     */
    public boolean isDatabasesLoading() {
        return this.databasesLoading.get();
    }

    /**
     * 库（模式）列表实际发起加载的次数（诊断用）
     *
     * @return 加载次数
     */
    public long databasesLoadCount() {
        return this.databasesLoadCount.get();
    }

    /**
     * 获取表列表
     *
     * @return 表列表
     */
    public List<T> tables() {
        return this.current().tables();
    }

    /**
     * 获取指定作用域的表列表
     *
     * @param scope 作用域名称
     * @return 表列表
     */
    public List<T> tables(String scope) {
        return this.scopeOf(scope).tables();
    }

    /**
     * 获取视图列表
     *
     * @return 视图列表
     */
    public List<V> views() {
        return this.current().views();
    }

    /**
     * 获取指定作用域的视图列表
     *
     * @param scope 作用域名称
     * @return 视图列表
     */
    public List<V> views(String scope) {
        return this.scopeOf(scope).views();
    }

    /**
     * 获取函数列表
     *
     * @return 函数列表
     */
    public List<F> functions() {
        return this.current().functions();
    }

    /**
     * 获取指定作用域的函数列表
     *
     * @param scope 作用域名称
     * @return 函数列表
     */
    public List<F> functions(String scope) {
        return this.scopeOf(scope).functions();
    }

    /**
     * 获取存储过程列表
     *
     * @return 存储过程列表
     */
    public List<P> procedures() {
        return this.current().procedures();
    }

    /**
     * 获取指定作用域的存储过程列表
     *
     * @param scope 作用域名称
     * @return 存储过程列表
     */
    public List<P> procedures(String scope) {
        return this.scopeOf(scope).procedures();
    }

    /**
     * 获取序列列表
     *
     * @return 序列列表
     */
    public List<S> sequences() {
        return this.current().sequences();
    }

    /**
     * 获取指定作用域的序列列表
     *
     * @param scope 作用域名称
     * @return 序列列表
     */
    public List<S> sequences(String scope) {
        return this.scopeOf(scope).sequences();
    }

    /**
     * 获取事件列表
     *
     * @return 事件列表
     */
    public List<E> events() {
        return this.current().events();
    }

    /**
     * 获取指定作用域的事件列表
     *
     * @param scope 作用域名称
     * @return 事件列表
     */
    public List<E> events(String scope) {
        return this.scopeOf(scope).events();
    }

    /**
     * 作用域索引
     *
     * @param <T> 表对象类型
     * @param <V> 视图对象类型
     * @param <F> 函数对象类型
     * @param <P> 存储过程对象类型
     * @param <S> 序列对象类型
     * @param <E> 事件对象类型
     */
    public static class Scope<T, V, F, P, S, E> {

        /**
         * 表列表
         */
        private final List<T> tables = new CopyOnWriteArrayList<>();

        /**
         * 视图列表
         */
        private final List<V> views = new CopyOnWriteArrayList<>();

        /**
         * 函数列表
         */
        private final List<F> functions = new CopyOnWriteArrayList<>();

        /**
         * 存储过程列表
         */
        private final List<P> procedures = new CopyOnWriteArrayList<>();

        /**
         * 序列列表
         */
        private final List<S> sequences = new CopyOnWriteArrayList<>();

        /**
         * 事件列表
         */
        private final List<E> events = new CopyOnWriteArrayList<>();

        /**
         * 是否已加载
         */
        private volatile boolean loaded;

        /**
         * 是否正在加载（CAS 防重入）
         * <p>
         * 作用域加载为异步任务，加载期间 {@link #loaded} 仍为 false。
         * 查询编辑器每次按键都会触发补全激活，若仅凭 loaded 判重，
         * 加载窗口期内会重复启动大量 loadScope 线程，每线程执行多类元数据查询，
         * 快速输入即可堆积几十个线程打满连接池并卡住输入。
         */
        private final AtomicBoolean loading = new AtomicBoolean(false);

        /**
         * 实际发起加载的次数（诊断用，验证防重入）
         */
        private final AtomicLong loadCount = new AtomicLong();

        /**
         * 获取表列表
         *
         * @return 表列表
         */
        public List<T> tables() {
            return this.tables;
        }

        /**
         * 获取视图列表
         *
         * @return 视图列表
         */
        public List<V> views() {
            return this.views;
        }

        /**
         * 获取函数列表
         *
         * @return 函数列表
         */
        public List<F> functions() {
            return this.functions;
        }

        /**
         * 获取存储过程列表
         *
         * @return 存储过程列表
         */
        public List<P> procedures() {
            return this.procedures;
        }

        /**
         * 获取序列列表
         *
         * @return 序列列表
         */
        public List<S> sequences() {
            return this.sequences;
        }

        /**
         * 获取事件列表
         *
         * @return 事件列表
         */
        public List<E> events() {
            return this.events;
        }

        /**
         * 是否已加载
         *
         * @return 结果
         */
        public boolean isLoaded() {
            return this.loaded;
        }

        /**
         * 设置是否已加载
         *
         * @param loaded 是否已加载
         */
        public void setLoaded(boolean loaded) {
            this.loaded = loaded;
        }

        /**
         * 尝试占用作用域加载任务（CAS 防重入）
         * <p>
         * 未加载且无其它加载任务在途时占用成功，调用方负责在加载结束后调用
         * {@link #endLoad()}；已加载或已有任务在加载时返回 false。
         *
         * @return true=本次占用成功，需要发起加载
         */
        public boolean tryBeginLoad() {
            if (this.loaded) {
                return false;
            }
            if (this.loading.compareAndSet(false, true)) {
                this.loadCount.incrementAndGet();
                return true;
            }
            return false;
        }

        /**
         * 结束作用域加载，释放防重入标志
         */
        public void endLoad() {
            this.loading.set(false);
        }

        /**
         * 作用域是否正在加载
         *
         * @return 结果
         */
        public boolean isLoading() {
            return this.loading.get();
        }

        /**
         * 实际发起加载的次数（诊断用）
         *
         * @return 加载次数
         */
        public long loadCount() {
            return this.loadCount.get();
        }

        /**
         * 清空索引数据
         */
        public void clear() {
            this.tables.clear();
            this.views.clear();
            this.functions.clear();
            this.procedures.clear();
            this.sequences.clear();
            this.events.clear();
        }
    }
}
