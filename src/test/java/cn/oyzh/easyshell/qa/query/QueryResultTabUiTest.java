package cn.oyzh.easyshell.qa.query;

import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.easyshell.db.query.ShellQueryTargets;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.qa.driver.HsqldbDriver;
import cn.oyzh.easyshell.tabs.db.query.ShellDBQueryMainTabController;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.h2.ShellH2TreeView;
import cn.oyzh.easyshell.trees.h2.root.ShellH2RootTreeItem;
import cn.oyzh.easyshell.trees.hsqldb.ShellHsqldbTreeView;
import cn.oyzh.easyshell.trees.hsqldb.root.ShellHsqldbRootTreeItem;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import javafx.scene.control.Tab;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.getField;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.invoke;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 查询结果 tab 行为测试：驱动真实查询主标签页控制器的 doRun，
 * 断言 SELECT 开结果 tab、DML/DDL 只留信息 tab。
 *
 * <p>这是对「非查询语句被识别成查询语句误开 tab」缺陷的 UI 层回归。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class QueryResultTabUiTest {

    private static final String TABLE = "QA_UI_TAB";

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
    }

    @Test
    public void selectOpensResultTabDmlDoesNot() throws Throwable {
        H2Driver driver = new H2Driver();
        driver.open();
        CoverageMatrix matrix = new CoverageMatrix();
        try {
            String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
            String table = TABLE + "_" + suffix;
            driver.execute("DROP TABLE IF EXISTS " + driver.quote(table));
            driver.execute("CREATE TABLE " + driver.quote(table)
                    + " (" + driver.quote("ID") + " INTEGER NOT NULL, "
                    + driver.quote("NAME") + " VARCHAR(32))");
            driver.execute("INSERT INTO " + driver.quote(table) + " VALUES (1, 'a')");

            ShellDBQueryMainTabController controller = createController(driver);

            assertTabs(matrix, driver, controller, "select-opens-tab",
                    "SELECT " + driver.quote("ID") + " FROM " + driver.quote(table), 2,
                    "SELECT 应打开结果 tab（信息 tab + 结果 tab）");
            assertTabs(matrix, driver, controller, "insert-no-tab",
                    "INSERT INTO " + driver.quote(table) + " VALUES (2, 'b')", 1,
                    "INSERT 不应打开结果 tab，只保留信息 tab");
            assertTabs(matrix, driver, controller, "update-no-tab",
                    "UPDATE " + driver.quote(table) + " SET " + driver.quote("NAME")
                            + " = 'c' WHERE " + driver.quote("ID") + " = 1", 1,
                    "UPDATE 不应打开结果 tab");
            assertTabs(matrix, driver, controller, "ddl-no-tab",
                    "CREATE TABLE " + driver.quote("qa_ui_tab_ddl_" + suffix)
                            + " (" + driver.quote("ID") + " INTEGER)", 1,
                    "DDL 不应打开结果 tab");

            System.out.println(matrix.render());
            assertFalse(matrix.failureSummary(), matrix.hasFailure());
        } finally {
            driver.close();
        }
    }

    /**
     * 连续多次执行 SELECT，每次都应选中第一个结果 tab，而不是回落到信息 tab。
     * <p>
     * 回归：旧结果 tab 曾被延迟移除，新结果 tab 先以索引 1 加入，{@code select(1)} 选中了
     * 即将删除的旧 tab，删除后选中项回落到信息 tab，表现为第二次及以后执行停留在信息页。
     */
    @Test
    public void repeatedSelectKeepsResultTabSelected() throws Throwable {
        H2Driver driver = new H2Driver();
        driver.open();
        CoverageMatrix matrix = new CoverageMatrix();
        try {
            String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
            String table = TABLE + "_SEL_" + suffix;
            driver.execute("CREATE TABLE " + driver.quote(table) + " (" + driver.quote("ID") + " INTEGER)");
            driver.execute("INSERT INTO " + driver.quote(table) + " VALUES (1)");
            ShellDBQueryMainTabController controller = createController(driver);
            String sql = "SELECT " + driver.quote("ID") + " FROM " + driver.quote(table);

            for (int round = 1; round <= 3; round++) {
                int finalRound = round;
                ScenarioAssert.check(driver, matrix, "select-round-" + round, driver.id(), () -> {
                    try {
                        runOnFx(() -> {
                            invoke(controller, "doRun", sql);
                            return null;
                        });
                        // 等待可能的延迟队列任务（如历史遗留的 runLater 移除）全部执行完再读取选中项
                        String selectedId = runOnFx(() -> {
                            FXTabPane pane = (FXTabPane) getField(controller, "resultTabPane");
                            Tab selected = pane.getSelectionModel().getSelectedItem();
                            return selected == null ? null : selected.getId();
                        });
                        int tabCount = runOnFx(() -> {
                            FXTabPane pane = (FXTabPane) getField(controller, "resultTabPane");
                            return pane.getTabs().size();
                        });
                        ScenarioAssert.equals(2, tabCount,
                                "第 " + finalRound + " 次 SELECT 后只应保留信息 tab 与一个结果 tab");
                        ScenarioAssert.equals("resultTab", selectedId,
                                "第 " + finalRound + " 次 SELECT 应选中结果 tab");
                    } catch (Throwable ex) {
                        throw new RuntimeException(ex);
                    }
                });
            }

            ScenarioAssert.check(driver, matrix, "dml-selects-info", driver.id(), () -> {
                try {
                    runOnFx(() -> {
                        invoke(controller, "doRun", "INSERT INTO " + driver.quote(table) + " VALUES (2)");
                        return null;
                    });
                    String selectedId = runOnFx(() -> {
                        FXTabPane pane = (FXTabPane) getField(controller, "resultTabPane");
                        Tab selected = pane.getSelectionModel().getSelectedItem();
                        return selected == null ? null : selected.getId();
                    });
                    ScenarioAssert.equals("infoTab", selectedId,
                            "无结果集的 DML 应选中信息 tab");
                } catch (Throwable ex) {
                    throw new RuntimeException(ex);
                }
            });

            System.out.println(matrix.render());
            assertFalse(matrix.failureSummary(), matrix.hasFailure());
        } finally {
            driver.close();
        }
    }

    /**
     * doRun 从后台线程调用时，SQL 保持后台执行，UI 渲染切回 FX 线程。
     */
    @Test
    public void doRunFromBackgroundThreadUpdatesTabs() throws Throwable {
        H2Driver driver = new H2Driver();
        driver.open();
        try {
            String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
            String table = TABLE + "_BG_" + suffix;
            driver.execute("CREATE TABLE " + driver.quote(table) + " (" + driver.quote("ID") + " INTEGER)");
            driver.execute("INSERT INTO " + driver.quote(table) + " VALUES (1)");
            ShellDBQueryMainTabController controller = createController(driver);

            AtomicReference<Throwable> error = new AtomicReference<>();
            CountDownLatch done = new CountDownLatch(1);
            Thread thread = new Thread(() -> {
                try {
                    invoke(controller, "doRun", "SELECT " + driver.quote("ID") + " FROM " + driver.quote(table));
                } catch (Throwable ex) {
                    error.set(ex);
                } finally {
                    done.countDown();
                }
            }, "qa-doRun-background");
            thread.start();
            assertTrue(done.await(20, TimeUnit.SECONDS));
            if (error.get() != null) {
                throw error.get();
            }
            FXTabPane pane = (FXTabPane) getField(controller, "resultTabPane");
            int actual = runOnFx(() -> pane.getTabs() == null ? 0 : pane.getTabs().size());
            assertEquals(2, actual);
        } finally {
            driver.close();
        }
    }

    @Test
    public void hsqldbSelectOpensResultTabDmlDoesNot() throws Throwable {
        HsqldbDriver driver = new HsqldbDriver();
        driver.open();
        CoverageMatrix matrix = new CoverageMatrix();
        try {
            String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
            String table = TABLE + "_HSQ_" + suffix;
            driver.execute("CREATE TABLE " + driver.quote(table)
                    + " (" + driver.quote("ID") + " INTEGER NOT NULL, "
                    + driver.quote("NAME") + " VARCHAR(32))");
            driver.execute("INSERT INTO " + driver.quote(table) + " VALUES (1, 'a')");
            ShellDBQueryMainTabController controller = createController(driver);

            assertTabs(matrix, driver, controller, "select-opens-tab",
                    "SELECT " + driver.quote("ID") + " FROM " + driver.quote(table), 2,
                    "SELECT 应打开结果 tab（信息 tab + 结果 tab）");
            assertTabs(matrix, driver, controller, "insert-no-tab",
                    "INSERT INTO " + driver.quote(table) + " VALUES (2, 'b')", 1,
                    "INSERT 不应打开结果 tab，只保留信息 tab");
            assertTabs(matrix, driver, controller, "update-no-tab",
                    "UPDATE " + driver.quote(table) + " SET " + driver.quote("NAME")
                            + " = 'c' WHERE " + driver.quote("ID") + " = 1", 1,
                    "UPDATE 不应打开结果 tab");
            assertTabs(matrix, driver, controller, "repeated-select-tab",
                    "SELECT " + driver.quote("ID") + " FROM " + driver.quote(table), 2,
                    "连续 SELECT 仍应只保留一个结果 tab");
            assertTabs(matrix, driver, controller, "ddl-no-tab",
                    "CREATE TABLE " + driver.quote("QA_UI_TAB_DDL_" + suffix)
                            + " (" + driver.quote("ID") + " INTEGER)", 1,
                    "DDL 不应打开结果 tab");
            assertTabs(matrix, driver, controller, "dml-after-select-info-tab",
                    "INSERT INTO " + driver.quote(table) + " VALUES (3, 'c')", 1,
                    "SELECT 之后执行 DML 不应保留结果 tab");

            System.out.println(matrix.render());
            assertFalse(matrix.failureSummary(), matrix.hasFailure());
        } finally {
            driver.close();
        }
    }

    /**
     * 创建绑定到 H2 目标的查询页控制器。
     */
    private static ShellDBQueryMainTabController createController(DbDriver driver) throws Throwable {
        ShellQueryTarget target = runOnFx(() -> {
            ShellDBTreeItem root;
            if (driver instanceof HsqldbDriver hsqldbDriver) {
                ShellHsqldbTreeView view = new ShellHsqldbTreeView();
                view.setClient(hsqldbDriver.client());
                root = new ShellHsqldbRootTreeItem(view);
                view.root().addChild(root);
            } else {
                H2Driver h2Driver = (H2Driver) driver;
                ShellH2TreeView view = new ShellH2TreeView();
                view.setClient(h2Driver.client());
                root = new ShellH2RootTreeItem(view);
                view.root().addChild(root);
            }
            return ShellQueryTargets.of(root);
        });
        return runOnFx(() -> {
            ShellQuery query = new ShellQuery();
            query.setContent("SELECT 1");
            FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/db/query/shellDBQueryMainTab.fxml");
            ShellDBQueryMainTabController loaded = (ShellDBQueryMainTabController) result.getController();
            loaded.init(query, target);
            return loaded;
        });
    }

    /**
     * 反射驱动 doRun 并检查 resultTabPane 中的 tab 数量。
     */
    private static void assertTabs(CoverageMatrix matrix, DbDriver driver,
                                   ShellDBQueryMainTabController controller,
                                   String scenario, String sql, int expectedTabs, String message) {
        ScenarioAssert.check(driver, matrix, scenario, driver.id(), () -> {
            try {
                runOnFx(() -> {
                    invoke(controller, "doRun", sql);
                    return null;
                });
                FXTabPane pane = (FXTabPane) getField(controller, "resultTabPane");
                int actual = runOnFx(() -> {
                    java.util.List<Tab> tabs = pane.getTabs();
                    return tabs == null ? 0 : tabs.size();
                });
                ScenarioAssert.equals(expectedTabs, actual, message);
            } catch (Throwable ex) {
                throw new RuntimeException(ex);
            }
        });
    }
}
