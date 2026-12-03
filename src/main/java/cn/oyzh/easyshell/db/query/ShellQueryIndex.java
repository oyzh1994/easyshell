package cn.oyzh.easyshell.db.query;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 查询补全索引
 * <p>
 * 索引按作用域保存，作用域为「库+模式」组合（{@code 库.模式}）或单层的库名/模式名。
 * 补全时仅使用当前作用域的对象，其他库与模式的数据不再加载，
 * 库列表与模式列表仍可单独展示。
 *
 * @param <T> 表对象类型
 * @param <V> 视图对象类型
 * @param <F> 函数对象类型
 * @param <P> 存储过程对象类型
 * @param <S> 序列对象类型
 * @param <E> 事件对象类型
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellQueryIndex<T, V, F, P, S, E> {

    /**
     * 作用域索引集合
     */
    private final Map<String, Scope<T, V, F, P, S, E>> scopes = new ConcurrentHashMap<>();

    /**
     * 最大作用域缓存数量，超出后清理历史作用域，避免内存持续增长
     */
    private static final int MAX_SCOPE_SIZE = 50;

    /**
     * 默认作用域索引，未激活任何作用域时使用
     */
    private final Scope<T, V, F, P, S, E> defaultScope = new Scope<>();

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
        return scope == null ? this.defaultScope : scope;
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
     * 获取视图列表
     *
     * @return 视图列表
     */
    public List<V> views() {
        return this.current().views();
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
     * 获取存储过程列表
     *
     * @return 存储过程列表
     */
    public List<P> procedures() {
        return this.current().procedures();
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
     * 获取事件列表
     *
     * @return 事件列表
     */
    public List<E> events() {
        return this.current().events();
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
