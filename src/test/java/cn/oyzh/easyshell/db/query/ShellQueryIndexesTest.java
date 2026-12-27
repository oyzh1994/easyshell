package cn.oyzh.easyshell.db.query;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * 查询索引容器测试。
 * <p>
 * 索引必须按连接隔离、按需创建、闲置回收，并且不持有客户端引用。
 *
 * @author oyzh
 * @since 2026-12-06
 */
public class ShellQueryIndexesTest {

    /**
     * 执行connectionsAreIsolated处理
     */
    @Test
    public void connectionsAreIsolated() {
        ShellQueryIndexes<String, String, String, String, String, String, String> indexes = new ShellQueryIndexes<>();

        ShellQueryIndex<String, String, String, String, String, String, String> first = indexes.index("c1");
        ShellQueryIndex<String, String, String, String, String, String, String> second = indexes.index("c2");

        assertNotSame(first, second);
        first.use("db1").tables().add("t1");
        second.use("db1").tables().add("t2");

        assertEquals(List.of("t1"), first.tables("db1"));
        assertEquals(List.of("t2"), second.tables("db1"));
        // 不同连接的库列表互不影响
        first.databases().add("db1");
        assertTrue(second.databases().isEmpty());
    }

    /**
     * 执行same连接ReusesSame索引处理
     */
    @Test
    public void sameConnectionReusesSameIndex() {
        ShellQueryIndexes<String, String, String, String, String, String, String> indexes = new ShellQueryIndexes<>();
        assertSame(indexes.index("c1"), indexes.index("c1"));
        assertEquals(1, indexes.size());
    }

    /**
     * 执行idle索引IsEvicted处理
     */
    @Test
    public void idleIndexIsEvicted() throws Exception {
        ShellQueryIndexes<String, String, String, String, String, String, String> indexes = new ShellQueryIndexes<>();
        indexes.setIdleTimeoutMs(20);
        indexes.index("c1");
        indexes.index("c2");
        assertEquals(2, indexes.size());

        Thread.sleep(40);
        assertEquals(2, indexes.evictIdle());
        assertEquals(0, indexes.size());
        // 回收后再次访问会重新创建
        indexes.index("c1");
        assertEquals(1, indexes.size());
    }

    /**
     * 执行releaseRemoves索引处理
     */
    @Test
    public void releaseRemovesIndex() {
        ShellQueryIndexes<String, String, String, String, String, String, String> indexes = new ShellQueryIndexes<>();
        indexes.index("c1");
        indexes.release("c1");
        assertEquals(0, indexes.size());
    }

    /**
     * 执行超过上限RecyclesOldest索引处理
     */
    @Test
    public void exceedingLimitRecyclesOldestIndex() throws Exception {
        ShellQueryIndexes<String, String, String, String, String, String, String> indexes = new ShellQueryIndexes<>();
        // 上限可配置，默认值需能覆盖「同时开几十个连接」的常规用法
        assertEquals(ShellQueryIndexes.DEFAULT_MAX_CONNECT_SIZE, indexes.getMaxConnectSize());
        assertTrue("默认上限不应过小", ShellQueryIndexes.DEFAULT_MAX_CONNECT_SIZE >= 32);
        indexes.setMaxConnectSize(3);
        // 关闭闲置回收，仅验证上限策略
        indexes.setIdleTimeoutMs(Long.MAX_VALUE);
        for (int i = 0; i < 8; i++) {
            indexes.index("c" + i);
            Thread.sleep(2);
        }
        indexes.evictIdle();
        assertTrue("索引数量应受上限约束", indexes.size() <= 3);
    }
}
