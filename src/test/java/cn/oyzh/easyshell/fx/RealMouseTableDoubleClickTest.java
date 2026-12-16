package cn.oyzh.easyshell.fx;

import cn.oyzh.easyshell.event.db.table.ShellDBTableOpenEvent;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.h2.object.H2Schema;
import cn.oyzh.easyshell.h2.object.H2Table;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.component.ComponentTestSupport;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.trees.h2.ShellH2TreeView;
import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
import cn.oyzh.easyshell.trees.h2.table.ShellH2TableTreeItem;
import cn.oyzh.event.EventListener;
import cn.oyzh.event.EventSubscribe;
import cn.oyzh.event.EventUtil;
import javafx.scene.Scene;
import javafx.scene.control.TreeCell;
import javafx.scene.input.MouseButton;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 真实鼠标回归：表节点双击只打开表，不展开；左箭头单击才展开。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class RealMouseTableDoubleClickTest {

    private static final AtomicInteger OPEN_COUNT = new AtomicInteger();

    private static EventListener listener;

    @BeforeClass
    public static void startFx() {
        JavaFxToolkitSupport.ensureStarted();
        listener = new EventListener() {
            @EventSubscribe
            private void onOpen(ShellDBTableOpenEvent event) {
                OPEN_COUNT.incrementAndGet();
            }
        };
        EventUtil.register(listener);
    }

    @Test
    public void doubleClickTableOpensWithoutExpandingAndArrowExpands() throws Throwable {
        H2Driver d = new H2Driver();
        d.open();
        Stage stage = null;
        try {
            d.execute("CREATE TABLE QA_MOUSE_T (ID INT PRIMARY KEY, NAME VARCHAR(20))");
            ShellH2Client client = (ShellH2Client) d.client();
            H2Table table = client.selectTable(client.tableParam(null, "PUBLIC", "QA_MOUSE_T"));
            OPEN_COUNT.set(0);

            AtomicReference<ShellH2TreeView> viewRef = new AtomicReference<>();
            AtomicReference<ShellH2TableTreeItem> itemRef = new AtomicReference<>();
            AtomicReference<Stage> stageRef = new AtomicReference<>();
            ComponentTestSupport.runOnFx(() -> {
                ShellH2TreeView view = new ShellH2TreeView();
                view.setClient(client);
                view.setShowRoot(false);
                H2Schema schema = client.schema(null, "PUBLIC");
                ShellH2SchemaTreeItem schemaItem = new ShellH2SchemaTreeItem(schema, view);
                view.root().addChild(schemaItem);
                ShellH2TableTreeItem tableItem = new ShellH2TableTreeItem(table, view);
                schemaItem.addChild(tableItem);
                schemaItem.setExpanded(true);

                Stage localStage = new Stage();
                localStage.setX(100);
                localStage.setY(100);
                localStage.setAlwaysOnTop(true);
                localStage.setScene(new Scene(view, 420, 300));
                localStage.show();
                localStage.toFront();
                view.applyCss();
                view.layout();

                viewRef.set(view);
                itemRef.set(tableItem);
                stageRef.set(localStage);
                return null;
            });
            stage = stageRef.get();
            Thread.sleep(800);

            AtomicReference<double[]> tablePos = new AtomicReference<>();
            ComponentTestSupport.runOnFx(() -> {
                ShellH2TreeView view = viewRef.get();
                TreeCell<?> cell = cellOf(view, itemRef.get());
                var b = cell.localToScreen(cell.getBoundsInLocal());
                tablePos.set(new double[]{b.getMinX() + 90, b.getMinY() + b.getHeight() / 2});
                return null;
            });
            double[] pos = tablePos.get();
            Robot robot = ComponentTestSupport.runOnFx(Robot::new);
            ComponentTestSupport.runOnFx(() -> {
                robot.mouseMove(pos[0], pos[1]);
                robot.mousePress(MouseButton.PRIMARY);
                robot.mouseRelease(MouseButton.PRIMARY);
                robot.mousePress(MouseButton.PRIMARY);
                robot.mouseRelease(MouseButton.PRIMARY);
                return null;
            });
            long deadline = System.currentTimeMillis() + 3000;
            while (System.currentTimeMillis() < deadline && OPEN_COUNT.get() == 0) {
                Thread.sleep(20);
            }
            assertTrue("双击表节点应打开表", OPEN_COUNT.get() > 0);
            assertFalse("双击表节点不应展开子分组", isExpanded(itemRef.get()));

            // 单击左侧箭头才展开
            AtomicReference<double[]> arrowPos = new AtomicReference<>();
            ComponentTestSupport.runOnFx(() -> {
                TreeCell<?> cell = cellOf(viewRef.get(), itemRef.get());
                var node = cell.getDisclosureNode();
                if (node == null) {
                    node = cell.lookup(".tree-disclosure-node");
                }
                assertTrue("应渲染展开箭头", node != null);
                var b = node.localToScreen(node.getBoundsInLocal());
                arrowPos.set(new double[]{b.getMinX() + b.getWidth() / 2, b.getMinY() + b.getHeight() / 2});
                return null;
            });
            double[] arrow = arrowPos.get();
            ComponentTestSupport.runOnFx(() -> {
                robot.mouseMove(arrow[0], arrow[1]);
                robot.mousePress(MouseButton.PRIMARY);
                robot.mouseRelease(MouseButton.PRIMARY);
                return null;
            });
            long expandDeadline = System.currentTimeMillis() + 3000;
            while (System.currentTimeMillis() < expandDeadline && !isExpanded(itemRef.get())) {
                Thread.sleep(20);
            }
            assertTrue("单击左箭头应展开表节点", isExpanded(itemRef.get()));
        } finally {
            if (stage != null) {
                Stage finalStage = stage;
                ComponentTestSupport.runOnFx(() -> {
                    finalStage.hide();
                    return null;
                });
            }
            d.close();
        }
    }

    private static TreeCell<?> cellOf(ShellH2TreeView view, ShellH2TableTreeItem item) {
        for (var node : view.lookupAll(".tree-cell")) {
            if (node instanceof TreeCell<?> cell && cell.getTreeItem() == item) {
                return cell;
            }
        }
        throw new AssertionError("表节点单元格未渲染");
    }

    private static boolean isExpanded(ShellH2TableTreeItem item) throws Throwable {
        return ComponentTestSupport.runOnFx(item::isExpanded);
    }

}
