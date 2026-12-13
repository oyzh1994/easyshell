package cn.oyzh.easyshell.qa.query;

import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.easyshell.db.query.ShellQueryTargets;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.tabs.db.query.ShellDBQueryMainTabController;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.h2.ShellH2TreeView;
import cn.oyzh.easyshell.trees.h2.root.ShellH2RootTreeItem;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import javafx.scene.control.Tab;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.UUID;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.getField;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.invoke;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static org.junit.Assert.assertFalse;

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

            ShellQueryTarget target = runOnFx(() -> {
                ShellH2TreeView view = new ShellH2TreeView();
                view.setClient(driver.client());
                ShellDBTreeItem root = new ShellH2RootTreeItem(view);
                view.root().addChild(root);
                return ShellQueryTargets.of(root);
            });
            ShellDBQueryMainTabController controller = runOnFx(() -> {
                ShellQuery query = new ShellQuery();
                query.setContent("SELECT 1");
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/db/query/shellDBQueryMainTab.fxml");
                ShellDBQueryMainTabController loaded = (ShellDBQueryMainTabController) result.getController();
                loaded.init(query, target);
                return loaded;
            });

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
     * 反射驱动 doRun 并检查 resultTabPane 中的 tab 数量。
     */
    private static void assertTabs(CoverageMatrix matrix, DbDriver driver,
                                   ShellDBQueryMainTabController controller,
                                   String scenario, String sql, int expectedTabs, String message) {
        cn.oyzh.easyshell.qa.scenario.ScenarioAssert.check(driver, matrix, scenario, driver.id(), () -> {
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
                cn.oyzh.easyshell.qa.scenario.ScenarioAssert.equals(expectedTabs, actual, message);
            } catch (Throwable ex) {
                throw new RuntimeException(ex);
            }
        });
    }
}
