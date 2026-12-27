package cn.oyzh.easyshell.db.query;

import org.junit.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * 查询索引作用域测试。
 * <p>
 * 索引按「库+模式」作用域保存，不同作用域的数据互不干扰，
 * 补全时仅使用当前作用域的对象。
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellQueryIndexTest {

    /**
     * 执行scopesAreIsolatedFromEachOther处理
     */
    @Test
    public void scopesAreIsolatedFromEachOther() {
        ShellQueryIndex<String, String, String, String, String, String, String> index = new ShellQueryIndex<>();
        ShellQueryIndex.Scope<String, String, String, String, String, String> first = index.use("db1.schema1");
        ShellQueryIndex.Scope<String, String, String, String, String, String> second = index.use("db1.schema2");

        assertNotSame(first, second);
        first.tables().add("t1");
        second.tables().add("t2");

        assertEquals(List.of("t2"), index.tables());
        assertEquals("db1.schema2", index.currentScope());

        // 切回第一个作用域，数据仍在
        index.use("db1.schema1");
        assertEquals(List.of("t1"), index.tables());
        assertEquals("db1.schema1", index.currentScope());
    }

    /**
     * 执行默认值作用域IsUsedBeforeActivation处理
     */
    @Test
    public void defaultScopeIsUsedBeforeActivation() {
        ShellQueryIndex<String, String, String, String, String, String, String> index = new ShellQueryIndex<>();
        assertTrue(index.tables().isEmpty());
        assertTrue(index.views().isEmpty());
        assertTrue(index.functions().isEmpty());
        assertTrue(index.procedures().isEmpty());
        assertTrue(index.sequences().isEmpty());
        assertTrue(index.events().isEmpty());
        assertNull(index.currentScope());
    }

    /**
     * 执行same作用域ReusesSame索引处理
     */
    @Test
    public void sameScopeReusesTheSameIndex() {
        ShellQueryIndex<String, String, String, String, String, String, String> index = new ShellQueryIndex<>();
        ShellQueryIndex.Scope<String, String, String, String, String, String> first = index.use("db.schema");
        first.tables().add("t1");
        first.setLoaded(true);

        ShellQueryIndex.Scope<String, String, String, String, String, String> second = index.use("db.schema");
        assertSame(first, second);
        assertTrue(second.isLoaded());
        assertEquals(List.of("t1"), index.tables());
    }

    /**
     * 清空Resets作用域数据
     */
    @Test
    public void clearResetsScopeData() {
        ShellQueryIndex<String, String, String, String, String, String, String> index = new ShellQueryIndex<>();
        ShellQueryIndex.Scope<String, String, String, String, String, String> scope = index.use("db.schema");
        scope.tables().add("t1");
        scope.views().add("v1");
        scope.functions().add("f1");
        scope.procedures().add("p1");
        scope.sequences().add("s1");
        scope.events().add("e1");

        scope.clear();

        assertTrue(scope.tables().isEmpty());
        assertTrue(scope.views().isEmpty());
        assertTrue(scope.functions().isEmpty());
        assertTrue(scope.procedures().isEmpty());
        assertTrue(scope.sequences().isEmpty());
        assertTrue(scope.events().isEmpty());
    }

    /**
     * 并发连续激活只占用一次加载任务，避免加载窗口期内堆积大量元数据查询线程。
     * <p>
     * 这是查询输入卡顿的根因防护：加载是异步的，期间 isLoaded 恒为 false，
     * 若仅凭 isLoaded 判重，每次按键都会再启动一个 loadScope 线程。
     */
    @Test
    public void concurrentActivateOnlyStartsOneLoad() throws Exception {
        ShellQueryIndex<String, String, String, String, String, String, String> index = new ShellQueryIndex<>();
        ShellQueryIndex.Scope<String, String, String, String, String, String> scope = index.use("db.schema");

        int threads = 32;
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger acquired = new AtomicInteger();
        for (int i = 0; i < threads; i++) {
            new Thread(() -> {
                try {
                    start.await();
                    if (scope.tryBeginLoad()) {
                        acquired.incrementAndGet();
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            }).start();
        }
        start.countDown();
        done.await();

        assertEquals("并发激活只能有一个线程占用加载任务", 1, acquired.get());
        assertEquals("加载任务实际只发起一次", 1L, scope.loadCount());
        assertTrue("加载中标志应置位", scope.isLoading());
        assertFalse("加载中作用域不应报已加载", scope.isLoaded());

        // 模拟加载完成：释放占用并标记已加载
        scope.setLoaded(true);
        scope.endLoad();
        // 已加载后再次激活不再发起加载
        assertFalse("已加载作用域不得重复发起加载", scope.tryBeginLoad());
        assertEquals(1L, scope.loadCount());
    }

    /**
     * 加载失败后释放占用，下一次激活可以重试（避免失败后永久卡死补全）
     */
    @Test
    public void loadCanRetryAfterRelease() {
        ShellQueryIndex<String, String, String, String, String, String, String> index = new ShellQueryIndex<>();
        ShellQueryIndex.Scope<String, String, String, String, String, String> scope = index.use("db.schema");

        assertTrue(scope.tryBeginLoad());
        assertFalse("加载中不可重复占用", scope.tryBeginLoad());
        // 模拟加载失败：finally 释放占用
        scope.endLoad();
        assertTrue("释放后可重试", scope.tryBeginLoad());
        assertEquals(2L, scope.loadCount());
    }

    /**
     * 库列表并发激活同样只占用一次加载任务
     */
    @Test
    public void concurrentActivateOnlyStartsOneDatabasesLoad() throws Exception {
        ShellQueryIndex<String, String, String, String, String, String, String> index = new ShellQueryIndex<>();

        int threads = 32;
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger acquired = new AtomicInteger();
        for (int i = 0; i < threads; i++) {
            new Thread(() -> {
                try {
                    start.await();
                    if (index.tryBeginDatabasesLoad()) {
                        acquired.incrementAndGet();
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            }).start();
        }
        start.countDown();
        done.await();

        assertEquals("库列表并发激活只能有一个线程占用", 1, acquired.get());
        assertEquals("库列表实际只发起一次加载", 1L, index.databasesLoadCount());
        assertTrue(index.isDatabasesLoading());
        index.setDatabasesLoaded(true);
        index.endDatabasesLoad();
        assertFalse("已加载后不得重复发起", index.tryBeginDatabasesLoad());
    }

    /**
     * 对象变更后除当前作用域外的索引必须失效
     * <p>
     * 变更事件不带作用域，无法精确刷新其它库/模式；这些作用域应被清空并置为未加载，
     * 由下次激活重新拉取，否则补全会读到变更前的旧数据。
     */
    @Test
    public void invalidateOtherScopesKeepsCurrentAndDropsOthers() {
        ShellQueryIndex<String, String, String, String, String, String, String> index = new ShellQueryIndex<>();
        ShellQueryIndex.Scope<String, String, String, String, String, String> other = index.use("db.schema1");
        other.tables().add("t1");
        other.setLoaded(true);
        ShellQueryIndex.Scope<String, String, String, String, String, String> current = index.use("db.schema2");
        current.tables().add("t2");
        current.setLoaded(true);

        index.invalidateOtherScopes();

        // 当前作用域保持原样（由 refreshXxx 精确刷新）
        assertTrue(current.isLoaded());
        assertEquals(List.of("t2"), current.tables());
        // 其它作用域被清空并置为未加载，下次激活会重新拉取
        assertFalse(other.isLoaded());
        assertTrue(other.tables().isEmpty());
        assertEquals(List.of("t2"), index.tables());
    }
}
