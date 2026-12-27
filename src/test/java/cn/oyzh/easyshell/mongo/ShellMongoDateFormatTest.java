package cn.oyzh.easyshell.mongo;

import cn.oyzh.easyshell.util.mongo.ShellMongoUtil;
import org.junit.Test;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * ShellMongoUtil 日期格式化线程安全回归测试。
 * 原 public static SimpleDateFormat 在并发 format/parse 下会串数据，
 * 这里验证 ThreadLocal 改造后各线程结果互不干扰。
 *
 * @author oyzh
 * @since 2026-12-21
 */
public class ShellMongoDateFormatTest {

    private static final String PATTERN = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'";

    /**
     * 验证 formatDate 与旧格式输出一致，且支持毫秒时间戳。
     */
    @Test
    public void formatMatchesLegacyPattern() {
        Date date = new Date(1_700_000_000_123L);
        SimpleDateFormat legacy = new SimpleDateFormat(PATTERN, Locale.ROOT);
        assertEquals(legacy.format(date), ShellMongoUtil.formatDate(date));
        assertEquals(legacy.format(date), ShellMongoUtil.formatDate(date.getTime()));
        assertNull(ShellMongoUtil.formatDate(null));
    }

    /**
     * 验证 parseDate 与 formatDate 往返一致。
     */
    @Test
    public void parseRoundTrips() throws Exception {
        Date date = new Date(1_700_000_000_123L);
        String text = ShellMongoUtil.formatDate(date);
        assertEquals(date, ShellMongoUtil.parseDate(text));
    }

    /**
     * 验证 newDateFormat 每次返回独立实例，不共享可变状态。
     */
    @Test
    public void newDateFormatReturnsIndependentInstances() {
        SimpleDateFormat a = ShellMongoUtil.newDateFormat();
        SimpleDateFormat b = ShellMongoUtil.newDateFormat();
        assertNotSame(a, b);
        assertEquals(PATTERN, a.toPattern());
        assertEquals(PATTERN, b.toPattern());
    }

    /**
     * 并发格式化不同日期：每线程结果必须与各自期望值一致。
     * 共享 SimpleDateFormat 在此场景会因内部 Calendar 状态竞争产生错误文本。
     */
    @Test
    public void concurrentFormatDoesNotInterleave() throws Exception {
        int threads = 16;
        int rounds = 500;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();
        List<java.util.concurrent.Future<?>> futures = new ArrayList<>();
        for (int t = 0; t < threads; t++) {
            final long base = 1_700_000_000_000L + t * 1_000L;
            futures.add(pool.submit(() -> {
                try {
                    start.await();
                    SimpleDateFormat legacy = new SimpleDateFormat(PATTERN, Locale.ROOT);
                    for (int i = 0; i < rounds; i++) {
                        Date date = new Date(base + i);
                        String expected = legacy.format(date);
                        String actual = ShellMongoUtil.formatDate(date);
                        if (!expected.equals(actual)) {
                            error.compareAndSet(null, new AssertionError(
                                    "format mismatch: expected " + expected + " but got " + actual));
                            return;
                        }
                    }
                } catch (Throwable ex) {
                    error.compareAndSet(null, ex);
                }
            }));
        }
        start.countDown();
        pool.shutdown();
        assertTrue("pool did not terminate", pool.awaitTermination(60, TimeUnit.SECONDS));
        for (java.util.concurrent.Future<?> f : futures) {
            f.get();
        }
        if (error.get() != null) {
            throw new AssertionError("concurrent format corrupted state", error.get());
        }
    }

    /**
     * 并发解析不同文本：每线程结果必须与期望时间戳一致。
     */
    @Test
    public void concurrentParseDoesNotInterleave() throws Exception {
        int threads = 16;
        int rounds = 300;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();
        List<java.util.concurrent.Future<?>> futures = new ArrayList<>();
        for (int t = 0; t < threads; t++) {
            final long base = 1_700_000_000_000L + t * 1_000L;
            futures.add(pool.submit(() -> {
                try {
                    start.await();
                    SimpleDateFormat legacy = new SimpleDateFormat(PATTERN, Locale.ROOT);
                    for (int i = 0; i < rounds; i++) {
                        long ts = base + i;
                        String text = legacy.format(new Date(ts));
                        long parsed = ShellMongoUtil.parseDate(text).getTime();
                        if (ts != parsed) {
                            error.compareAndSet(null, new AssertionError(
                                    "parse mismatch: expected " + ts + " but got " + parsed));
                            return;
                        }
                    }
                } catch (Throwable ex) {
                    error.compareAndSet(null, ex);
                }
            }));
        }
        start.countDown();
        pool.shutdown();
        assertTrue("pool did not terminate", pool.awaitTermination(60, TimeUnit.SECONDS));
        for (java.util.concurrent.Future<?> f : futures) {
            f.get();
        }
        if (error.get() != null) {
            throw new AssertionError("concurrent parse corrupted state", error.get());
        }
    }
}
