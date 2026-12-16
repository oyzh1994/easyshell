package cn.oyzh.easyshell.module;

import org.junit.Test;

import java.lang.ref.WeakReference;
import java.net.URL;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * 模块类加载器池的回收策略测试。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ModuleClassLoaderPoolTest {

    /**
     * 空 URL 的受管模块加载器工厂。
     *
     * @param closeCount 清理动作计数器
     * @return 加载器工厂
     */
    private static ModuleClassLoaderPool.LoaderFactory factory(AtomicInteger closeCount) {
        return () -> {
            ManagedModuleClassLoader loader = new ManagedModuleClassLoader(
                    "k", ModuleSpec.builder("k").build(), new URL[0]);
            loader.addCloseAction(closeCount::incrementAndGet);
            return loader;
        };
    }

    /**
     * 即时策略：最后一个租约释放即关闭并移除条目，重复关闭幂等。
     *
     * @throws Exception 异常
     */
    @Test
    public void immediatePolicyRetiresOnLastLeaseRelease() throws Exception {
        AtomicInteger closeCount = new AtomicInteger();
        ModuleClassLoaderPool pool = new ModuleClassLoaderPool(
                ModuleClassLoaderPool.ReclaimPolicy.IMMEDIATE, 60_000L, 60_000L);
        ModuleLease first = pool.acquire("k", factory(closeCount));
        ManagedModuleClassLoader loader = first.loader();
        ModuleLease second = pool.acquire("k", factory(closeCount));
        assertSame("同一键在租约期内复用加载器", loader, second.loader());
        assertEquals(2, pool.activeCount("k"));

        second.close();
        assertEquals(1, pool.activeCount("k"));
        assertEquals(1, pool.loaderCount());
        assertFalse(loader.isClosed());

        first.close();
        assertEquals(0, pool.activeCount("k"));
        assertEquals(0, pool.loaderCount());
        assertTrue(loader.isClosed());
        assertEquals(1, closeCount.get());

        first.close();
        assertEquals("租约关闭幂等", 1, closeCount.get());

        ModuleLease third = pool.acquire("k", factory(closeCount));
        assertNotSame("退役后重新获取创建新加载器", loader, third.loader());
        third.close();
        assertEquals(2, closeCount.get());
    }

    /**
     * 延迟策略：宽限期内重新获取复用热加载器，宽限期满后自动关闭。
     *
     * @throws Exception 异常
     */
    @Test
    public void delayedPolicyReusesDuringGraceAndClosesWhenExpired() throws Exception {
        AtomicInteger closeCount = new AtomicInteger();
        ModuleClassLoaderPool pool = new ModuleClassLoaderPool(
                ModuleClassLoaderPool.ReclaimPolicy.DELAYED, 300L, 60_000L);
        ModuleLease first = pool.acquire("k", factory(closeCount));
        ManagedModuleClassLoader loader = first.loader();
        first.close();
        assertEquals(1, pool.loaderCount());
        assertEquals(1, pool.idleCount());
        assertFalse(loader.isClosed());

        ModuleLease second = pool.acquire("k", factory(closeCount));
        assertSame("宽限期内复用", loader, second.loader());
        second.close();
        assertEquals(0, pool.activeCount("k"));

        awaitClosed(loader);
        assertEquals(0, pool.loaderCount());
        assertEquals(0, pool.idleCount());
        assertEquals(1, closeCount.get());
    }

    /**
     * 定期策略：释放时不立即退役，靠扫描按空闲时间回收。
     *
     * @throws Exception 异常
     */
    @Test
    public void periodicPolicyRetiresOnlyAfterSweep() throws Exception {
        AtomicInteger closeCount = new AtomicInteger();
        ModuleClassLoaderPool pool = new ModuleClassLoaderPool(
                ModuleClassLoaderPool.ReclaimPolicy.PERIODIC, 0L, 60_000L);
        ModuleLease lease = pool.acquire("k", factory(closeCount));
        ManagedModuleClassLoader loader = lease.loader();
        lease.close();
        assertEquals(1, pool.loaderCount());
        assertEquals(1, pool.idleCount());
        assertFalse("周期策略释放时不应立即关闭", loader.isClosed());
        assertEquals(0, closeCount.get());

        assertEquals(1, pool.sweepNow());
        assertTrue(loader.isClosed());
        assertEquals(0, pool.loaderCount());
        assertEquals(1, closeCount.get());
        assertEquals(0, pool.sweepNow());
    }

    /**
     * 定期策略：后台扫描任务自动回收到期空闲加载器。
     *
     * @throws Exception 异常
     */
    @Test
    public void periodicSweepSchedulerReclaimsIdleLoader() throws Exception {
        AtomicInteger closeCount = new AtomicInteger();
        ModuleClassLoaderPool pool = new ModuleClassLoaderPool(
                ModuleClassLoaderPool.ReclaimPolicy.PERIODIC, 0L, 30L);
        ModuleLease lease = pool.acquire("k", factory(closeCount));
        ManagedModuleClassLoader loader = lease.loader();
        lease.close();
        awaitClosed(loader);
        assertEquals(0, pool.loaderCount());
        assertEquals(1, closeCount.get());
    }

    /**
     * 显式退役受活动租约保护，租约释放后可立即退役而不等宽限期。
     *
     * @throws Exception 异常
     */
    @Test
    public void explicitRetireWaitsForActiveLeaseThenClosesImmediately() throws Exception {
        AtomicInteger closeCount = new AtomicInteger();
        ModuleClassLoaderPool pool = new ModuleClassLoaderPool(
                ModuleClassLoaderPool.ReclaimPolicy.DELAYED, 60_000L, 60_000L);
        ModuleLease lease = pool.acquire("k", factory(closeCount));
        ManagedModuleClassLoader loader = lease.loader();
        assertFalse("有活动租约时跳过退役", pool.retire("k"));
        assertEquals(1, pool.activeCount("k"));
        assertFalse(loader.isClosed());

        lease.close();
        assertEquals(1, pool.idleCount());
        assertTrue("释放后可显式立即退役", pool.retire("k"));
        assertTrue(loader.isClosed());
        assertEquals(0, pool.loaderCount());
        assertEquals(1, closeCount.get());
        assertFalse("重复退役返回 false", pool.retire("k"));
    }

    /**
     * 租约关闭后再次获取加载器会抛错，且关闭不泄漏加载器引用。
     *
     * @throws Exception 异常
     */
    @Test
    public void closedLeaseRejectsLoaderAccess() throws Exception {
        AtomicInteger closeCount = new AtomicInteger();
        ModuleClassLoaderPool pool = new ModuleClassLoaderPool(
                ModuleClassLoaderPool.ReclaimPolicy.PERIODIC, 60_000L, 60_000L);
        ModuleLease lease = pool.acquire("k", factory(closeCount));
        assertNotNull(lease.loader());
        assertEquals("k", lease.key());
        lease.close();
        assertTrue(lease.isClosed());
        assertNull(lease.key());
        try {
            lease.loader();
            fail("closed lease should not expose loader");
        } catch (IllegalStateException expected) {
            // 预期异常
        }
        assertTrue(pool.retire("k"));
    }

    /**
     * 等待加载器关闭。
     *
     * @param loader 加载器
     * @throws InterruptedException 中断
     */
    private static void awaitClosed(ManagedModuleClassLoader loader) throws InterruptedException {
        long deadline = System.nanoTime() + 5_000_000_000L;
        while (!loader.isClosed() && System.nanoTime() < deadline) {
            Thread.sleep(10L);
        }
        assertTrue("加载器应在回收策略触发后关闭", loader.isClosed());
    }
}
