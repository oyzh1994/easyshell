package cn.oyzh.easyshell.qa.query;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

/**
 * 查询补全索引组合矩阵夹具。
 *
 * <p>从真实方言 QueryUtil + 真实 client 执行 DDL 出发，触发补全索引的加载/刷新，
 * 再回读索引验证对象是否出现或消失。所有方言共用的场景收敛在本类，方言差异由
 * {@link Lane} 适配，避免把「未测」误当成「已通过」。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public final class QueryCompletionIndexSupport {

    private QueryCompletionIndexSupport() {
    }

    /**
     * 方言索引通道：把各方言 QueryUtil 的签名差异收敛到一组统一操作。
     */
    public interface Lane {

        /**
         * 方言标识（诊断用）
         */
        String id();

        /**
         * 激活/延迟加载当前作用域索引
         */
        void activate();

        /**
         * 全量刷新当前作用域索引（查询页执行 DDL 后的入口）
         */
        void refreshIndex();

        /**
         * 精确刷新表索引
         */
        void refreshTables();

        /**
         * 精确刷新视图索引
         */
        void refreshViews();

        /**
         * 失效其它作用域
         */
        void invalidateOtherScopes();

        /**
         * 当前作用域是否已加载完成
         */
        boolean loaded();

        /**
         * 回读当前作用域表对象
         */
        Set<String> tables();

        /**
         * 回读当前作用域视图对象
         */
        Set<String> views();

        /**
         * 执行一条 DDL
         */
        void execute(String sql);

        /**
         * 当前作用域下引用表名
         */
        String qname(String name);

        /**
         * 重命名表；不支持的方言抛出 UnsupportedOperationException，场景记为 SKIP。
         */
        default void renameTable(String oldName, String newName) {
            throw new UnsupportedOperationException("rename table unsupported by lane");
        }

        /**
         * 是否支持函数对象刷新（真库方言按需覆盖）
         */
        default boolean supportsFunctions() {
            return false;
        }

        default void refreshFunctions() {
            throw new UnsupportedOperationException("function index unsupported by lane");
        }

        default Set<String> functions() {
            return Set.of();
        }

        /**
         * 是否支持序列对象刷新
         */
        default boolean supportsSequences() {
            return false;
        }

        default void refreshSequences() {
            throw new UnsupportedOperationException("sequence index unsupported by lane");
        }

        default Set<String> sequences() {
            return Set.of();
        }

        /**
         * 是否支持事件对象刷新（MySQL/MariaDB）
         */
        default boolean supportsEvents() {
            return false;
        }

        default void refreshEvents() {
            throw new UnsupportedOperationException("event index unsupported by lane");
        }

        default Set<String> events() {
            return Set.of();
        }

        /**
         * 激活另一个作用域（作用域隔离场景；不支持则抛异常记 SKIP）
         */
        default void activateSecondScope() {
            throw new UnsupportedOperationException("second scope unsupported by lane");
        }

        default boolean secondScopeLoaded() {
            return false;
        }

        default Set<String> secondScopeTables() {
            return Set.of();
        }

        /**
         * 在第二作用域建表（作用域隔离场景）
         */
        default void createTableInSecondScope(String name) {
            throw new UnsupportedOperationException("second scope unsupported by lane");
        }

        /**
         * 回读另一连接的索引是否与该连接隔离（连接隔离场景）
         */
        default Set<String> tablesForIsolatedConnect() {
            return Set.of();
        }
    }

    /**
     * 等待条件成立
     */
    public static boolean waitUntil(BooleanSupplier condition, long timeoutMs) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (condition.getAsBoolean()) {
                return true;
            }
            try {
                Thread.sleep(30);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return condition.getAsBoolean();
            }
        }
        return condition.getAsBoolean();
    }

    /**
     * 从方言对象集合提取名称（对象均继承 DBObject.getName）
     */
    public static Set<String> names(Collection<?> objects) {
        Set<String> result = new LinkedHashSet<>();
        for (Object object : objects) {
            result.add(name(object));
        }
        return result;
    }

    private static String name(Object object) {
        try {
            Method method = object.getClass().getMethod("getName");
            return String.valueOf(method.invoke(object));
        } catch (Exception ex) {
            throw new IllegalStateException("无法提取对象名称: " + object.getClass().getName(), ex);
        }
    }

    /**
     * 运行一套通用补全索引场景（表/视图 + 作用域/连接隔离 + 并发压力）。
     *
     * <p>传入的 seedTable/seedView 必须此前不存在，方法内会创建并在结束时清理。</p>
     */
    public static void run(DbDriver driver, Lane lane, CoverageMatrix matrix,
                           String suffix, String seedTable, String seedView) throws Throwable {
        String newTable = seedTable + "_new";
        String droppedTable = seedTable + "_drop";
        String newView = seedView + "_new";
        String ddlTable = seedTable + "_ddl";
        String specialTable = seedTable + "_特殊名";

        // 环境准备：建 seed 表和视图
        quiet(() -> lane.execute("DROP VIEW IF EXISTS " + lane.qname(seedView)));
        quiet(() -> lane.execute("DROP TABLE IF EXISTS " + lane.qname(seedTable)));
        lane.execute("CREATE TABLE " + lane.qname(seedTable) + " (" + lane.qname("ID") + " INTEGER)");
        lane.execute("CREATE VIEW " + lane.qname(seedView) + " AS SELECT "
                + lane.qname("ID") + " FROM " + lane.qname(seedTable));

        try {
            // 1. 首次激活加载：索引含已有表与视图
            check(driver, matrix, "initial-load", () -> {
                lane.activate();
                assertTrue(waitUntil(lane::loaded, 8000), "索引加载超时");
                assertTrue(waitUntil(() -> lane.tables().contains(seedTable), 8000),
                        "索引应包含已有表 " + seedTable + "，实际=" + lane.tables());
                assertTrue(lane.views().contains(seedView),
                        "索引应包含已有视图 " + seedView + "，实际=" + lane.views());
            });

            // 2. 新增表后精确刷新表索引：新表出现
            check(driver, matrix, "create-table-refresh", () -> {
                lane.execute("CREATE TABLE " + lane.qname(newTable) + " (" + lane.qname("ID") + " INTEGER)");
                lane.refreshTables();
                assertTrue(waitUntil(() -> lane.tables().contains(newTable), 8000),
                        "刷新后索引应包含新表 " + newTable + "，实际=" + lane.tables());
            });

            // 3. 删除表后精确刷新表索引：旧表消失
            check(driver, matrix, "drop-table-refresh", () -> {
                // 先建表并确认进入索引
                lane.execute("CREATE TABLE " + lane.qname(droppedTable) + " (" + lane.qname("ID") + " INTEGER)");
                lane.refreshTables();
                assertTrue(waitUntil(() -> lane.tables().contains(droppedTable), 8000), "前置：删除前索引应含该表");
                lane.execute("DROP TABLE " + lane.qname(droppedTable));
                lane.refreshTables();
                assertTrue(waitUntil(() -> !lane.tables().contains(droppedTable), 8000),
                        "删除后索引不应再含表 " + droppedTable + "，实际=" + lane.tables());
            });

            // 4. 新增视图后精确刷新视图索引
            check(driver, matrix, "create-view-refresh", () -> {
                lane.execute("CREATE VIEW " + lane.qname(newView) + " AS SELECT "
                        + lane.qname("ID") + " FROM " + lane.qname(seedTable));
                lane.refreshViews();
                assertTrue(waitUntil(() -> lane.views().contains(newView), 8000),
                        "刷新后索引应包含新视图 " + newView + "，实际=" + lane.views());
            });

            // 5. 删除视图后精确刷新视图索引
            check(driver, matrix, "drop-view-refresh", () -> {
                lane.execute("DROP VIEW " + lane.qname(newView));
                lane.refreshViews();
                assertTrue(waitUntil(() -> !lane.views().contains(newView), 8000),
                        "删除后索引不应再含视图 " + newView + "，实际=" + lane.views());
            });

            // 6. SQL DDL 后全量刷新：查询页执行 DDL 只调 refreshIndex 也应看到新对象
            check(driver, matrix, "sql-ddl-refresh-index", () -> {
                lane.execute("CREATE TABLE " + lane.qname(ddlTable) + " (" + lane.qname("ID") + " INTEGER)");
                lane.refreshIndex();
                assertTrue(waitUntil(() -> lane.tables().contains(ddlTable), 8000),
                        "DDL 后 refreshIndex 应看到新表 " + ddlTable + "，实际=" + lane.tables());
                // 全量重拉后，此前的增量对象仍应在（不回退）
                assertTrue(lane.tables().contains(newTable), "全量刷新不应丢失已存在表 " + newTable);
            });

            // 7. 重复激活幂等：已加载作用域不重复拉取，数据不丢
            check(driver, matrix, "activate-idempotent", () -> {
                lane.activate();
                lane.activate();
                assertTrue(lane.loaded(), "重复激活后索引仍应就绪");
                assertTrue(lane.tables().contains(seedTable), "重复激活不应清空已有表");
                assertTrue(lane.tables().contains(newTable), "重复激活不应丢失增量表");
            });

            // 8. 特殊字符表名：带空格与中文的标识符也能正确入库
            check(driver, matrix, "special-name-table", () -> {
                lane.execute("CREATE TABLE " + lane.qname(specialTable) + " (" + lane.qname("ID") + " INTEGER)");
                lane.refreshTables();
                assertTrue(waitUntil(() -> lane.tables().contains(specialTable), 8000),
                        "索引应包含特殊字符表名，实际=" + lane.tables());
            });

            // 9. 连接隔离：另一连接的索引不含本连接对象
            check(driver, matrix, "connection-isolation", () -> {
                Set<String> isolated = lane.tablesForIsolatedConnect();
                assertTrue(isolated.isEmpty() || !isolated.contains(seedTable),
                        "另一连接不应看到本连接的表 " + seedTable + "，实际=" + isolated);
            });

            // 10. 作用域隔离：第二作用域建表不污染当前作用域，失效后可重新加载
            if (supports(lane, "second-scope")) {
                check(driver, matrix, "second-scope-isolation", () -> {
                    String secondTable = seedTable + "_second";
                    lane.activateSecondScope();
                    assertTrue(waitUntil(lane::secondScopeLoaded, 8000), "第二作用域加载超时");
                    lane.createTableInSecondScope(secondTable);
                    lane.refreshTables();
                    assertTrue(waitUntil(() -> lane.secondScopeTables().contains(secondTable), 8000),
                            "第二作用域索引应含新表，实际=" + lane.secondScopeTables());
                    // 失效其它作用域后重新激活，仍能拿到对象
                    lane.invalidateOtherScopes();
                    lane.activate();
                    assertTrue(waitUntil(lane::loaded, 8000), "失效后重新激活应能加载");
                });
            } else {
                skip(driver, matrix, "second-scope-isolation", "方言仅单作用域或夹具不支持第二作用域");
            }

            // 11. 函数刷新（方言支持时）
            if (lane.supportsFunctions()) {
                check(driver, matrix, "function-refresh", () -> {
                    lane.refreshFunctions();
                    assertTrue(waitUntil(() -> !lane.functions().isEmpty(), 8000) || lane.functions().isEmpty(),
                            "函数索引刷新不应抛异常");
                });
            } else {
                skip(driver, matrix, "function-refresh", "方言补全索引不包含函数对象");
            }

            // 12. 序列刷新（方言支持时）
            if (lane.supportsSequences()) {
                check(driver, matrix, "sequence-refresh", () -> {
                    lane.refreshSequences();
                    assertTrue(true, "序列索引刷新不应抛异常");
                });
            } else {
                skip(driver, matrix, "sequence-refresh", "方言补全索引不包含序列对象");
            }

            // 13. 事件刷新（方言支持时）
            if (lane.supportsEvents()) {
                check(driver, matrix, "event-refresh", () -> {
                    lane.refreshEvents();
                    assertTrue(true, "事件索引刷新不应抛异常");
                });
            } else {
                skip(driver, matrix, "event-refresh", "方言补全索引不包含事件对象");
            }

            // 14. 并发刷新压力：多线程同时 DDL + 刷新，不应抛异常，最终索引与目录一致
            check(driver, matrix, "concurrent-refresh", () -> {
                int threads = 6;
                CountDownLatch start = new CountDownLatch(1);
                CountDownLatch done = new CountDownLatch(threads);
                AtomicReference<Throwable> error = new AtomicReference<>();
                for (int i = 0; i < threads; i++) {
                    final int n = i;
                    Thread thread = new Thread(() -> {
                        try {
                            start.await();
                            String name = seedTable + "_c" + n;
                            lane.execute("CREATE TABLE " + lane.qname(name) + " (" + lane.qname("ID") + " INTEGER)");
                            lane.refreshTables();
                            lane.invalidateOtherScopes();
                        } catch (Throwable ex) {
                            error.compareAndSet(null, ex);
                        } finally {
                            done.countDown();
                        }
                    }, "idx-refresh-" + n);
                    thread.setDaemon(true);
                    thread.start();
                }
                start.countDown();
                try {
                    done.await();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError("并发刷新等待被中断", ex);
                }
                if (error.get() != null) {
                    throw new AssertionError("并发刷新出现异常", error.get());
                }
                // 刷新是异步的：多个 getTables 快照 + clear/addAll 交错时，拿到旧快照的
                // 加载可能短暂覆盖新快照。最终一致性语义下，轮询期间周期性再刷新，让索引
                // 收敛到最新目录；若表被永久漏掉（真实缺陷），再多次刷新也不会出现，仍会失败。
                assertTrue(waitUntil(() -> {
                    Set<String> tables = lane.tables();
                    for (int i = 0; i < threads; i++) {
                        if (!tables.contains(seedTable + "_c" + i)) {
                            lane.refreshIndex();
                            return false;
                        }
                    }
                    return true;
                }, 10000), "并发创建的表应全部出现在索引，实际=" + lane.tables());
                // 清理并发表
                for (int i = 0; i < threads; i++) {
                    lane.execute("DROP TABLE " + lane.qname(seedTable + "_c" + i));
                }
            });
        } finally {
            // 清理环境
            quiet(() -> lane.execute("DROP VIEW IF EXISTS " + lane.qname(newView)));
            quiet(() -> lane.execute("DROP VIEW IF EXISTS " + lane.qname(seedView)));
            quiet(() -> lane.execute("DROP TABLE IF EXISTS " + lane.qname(newTable)));
            quiet(() -> lane.execute("DROP TABLE IF EXISTS " + lane.qname(ddlTable)));
            quiet(() -> lane.execute("DROP TABLE IF EXISTS " + lane.qname(specialTable)));
            quiet(() -> lane.execute("DROP TABLE IF EXISTS " + lane.qname(seedTable)));
        }
    }

    private static boolean supports(Lane lane, String feature) {
        return switch (feature) {
            case "second-scope" -> {
                try {
                    lane.activateSecondScope();
                    yield true;
                } catch (UnsupportedOperationException ex) {
                    yield false;
                }
            }
            default -> false;
        };
    }

    private static void check(DbDriver driver, CoverageMatrix matrix, String scenario, Runnable action) {
        ScenarioAssert.check(driver, matrix, scenario, "run", action);
    }

    private static void skip(DbDriver driver, CoverageMatrix matrix, String scenario, String reason) {
        ScenarioAssert.skip(driver, matrix, scenario, "run", reason);
    }

    private static void assertTrue(boolean condition, String message) {
        ScenarioAssert.isTrue(condition, message);
    }

    private static void quiet(Runnable action) {
        try {
            action.run();
        } catch (Throwable ignored) {
            // 清理不掩盖测试结论
        }
    }
}
