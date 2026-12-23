package cn.oyzh.easyshell.tabs.db.query;

import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.query.mysql.ShellMysqlQueryEditor;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.plus.gui.text.field.HighlightTextField;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 查询主标签页内容搜索测试。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class ShellDBQueryMainTabSearchTest {

    @BeforeClass
    public static void setUp() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
    }

    @Test
    public void searchBarCanLocateSqlKeyword() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/db/query/shellDBQueryMainTab.fxml");
                ShellDBQueryMainTabController controller = (ShellDBQueryMainTabController) result.getController();
                ShellQueryTarget target = (ShellQueryTarget) Proxy.newProxyInstance(
                        ShellQueryTarget.class.getClassLoader(),
                        new Class<?>[]{ShellQueryTarget.class},
                        (proxy, method, args) -> {
                            if ("newQueryEditor".equals(method.getName())) {
                                return new ShellMysqlQueryEditor();
                            }
                            if ("getDialect".equals(method.getName())) {
                                return DBDialect.MYSQL;
                            }
                            return null;
                        });
                ShellQuery query = new ShellQuery();
                query.setContent("-- query\nSELECT * FROM users;\nSELECT id FROM users;");
                controller.init(query, target);

                HighlightTextField filter = (HighlightTextField) field(controller, "filter");
                ShellQueryEditor editor = (ShellQueryEditor) field(controller, "queryArea");
                assertTrue("搜索框应默认显示", filter.isVisible());

                filter.setText("SELECT id");
                invoke(controller, "searchNext");
                assertEquals("应定位并选中匹配的 SQL", "SELECT id", editor.getSelectedText());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("JavaFX task timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
    }

    private static Object field(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static void invoke(Object target, String name) throws Exception {
        Method method = target.getClass().getDeclaredMethod(name);
        method.setAccessible(true);
        method.invoke(target);
    }
}
