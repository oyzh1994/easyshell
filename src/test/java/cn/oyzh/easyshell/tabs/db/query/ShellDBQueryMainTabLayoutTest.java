package cn.oyzh.easyshell.tabs.db.query;

import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.query.mysql.ShellMysqlQueryEditor;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.plus.controls.pane.FXSplitPane;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.SplitPane;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 查询主标签页的编辑器插入布局测试。
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class ShellDBQueryMainTabLayoutTest {

    /**
     * 启动 JavaFX 工具包
     */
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

    /**
     * 动态插入的编辑器应随分割面板伸缩，并保持占满编辑区
     */
    @Test
    public void insertedEditorFillsSplitPane() throws Throwable {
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
                            String name = method.getName();
                            if ("newQueryEditor".equals(name)) {
                                return new ShellMysqlQueryEditor();
                            }
                            if ("getDialect".equals(name)) {
                                return DBDialect.MYSQL;
                            }
                            return null;
                        });
                controller.init(new ShellQuery(), target);

                FXSplitPane pane = (FXSplitPane) field(controller, "splitPane");
                Node editor = (Node) field(controller, "queryArea");
                assertEquals(2, pane.getItems().size());
                assertTrue("editor must resize with split pane", SplitPane.isResizableWithParent(editor));
                assertEquals(1D, pane.getDividerPositions()[0], 0.0001D);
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

    /**
     * 读取私有字段
     *
     * @param target 对象
     * @param name   字段名
     * @return 字段值
     * @throws Exception 异常
     */
    private static Object field(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }
}
