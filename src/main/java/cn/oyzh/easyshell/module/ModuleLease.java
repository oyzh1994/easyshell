package cn.oyzh.easyshell.module;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 模块类加载器租约。
 *
 * <p>每次获取模块都通过租约计数；最后一个租约关闭后模块才进入空闲，按池策略
 * 延迟退役。租约关闭幂等，关闭后不再暴露加载器。</p>
 *
 * @author oyzh
 * @since 2026-12-16
 */
public final class ModuleLease implements AutoCloseable {

    /**
     * 所属加载器池。
     */
    private final ModuleClassLoaderPool pool;

    /**
     * 池条目，关闭后清空以避免持有加载器引用。
     */
    private ModuleClassLoaderPool.Entry entry;

    /**
     * 是否已关闭。
     */
    private final AtomicBoolean closed = new AtomicBoolean();

    /**
     * 构造ModuleLease实例
     *
     * @param pool  加载器池
     * @param entry 池条目
     */
    ModuleLease(ModuleClassLoaderPool pool, ModuleClassLoaderPool.Entry entry) {
        this.pool = pool;
        this.entry = entry;
    }

    /**
     * 获取模块键。
     *
     * @return 模块键，已关闭时返回 null
     */
    public String key() {
        return this.closed.get() || this.entry == null ? null : this.entry.key;
    }

    /**
     * 获取模块类加载器。
     *
     * @return 模块类加载器
     * @throws IllegalStateException 租约已关闭
     */
    public ManagedModuleClassLoader loader() {
        if (this.closed.get() || this.entry == null) {
            throw new IllegalStateException("module lease is closed");
        }
        return this.entry.loader;
    }

    /**
     * 是否已关闭。
     *
     * @return 已关闭返回 true
     */
    public boolean isClosed() {
        return this.closed.get();
    }

    /**
     * 归还租约，重复调用无副作用。
     */
    @Override
    public void close() {
        if (!this.closed.compareAndSet(false, true)) {
            return;
        }
        ModuleClassLoaderPool.Entry released = this.entry;
        this.entry = null;
        if (released != null) {
            this.pool.release(released);
        }
    }
}
