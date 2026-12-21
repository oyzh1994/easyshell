package cn.oyzh.easyshell.fx;

import cn.oyzh.easyshell.event.db.table.ShellDBTableOpenEvent;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.h2.object.H2Schema;
import cn.oyzh.easyshell.h2.object.H2Table;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.component.ComponentTestSupport;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableSubGroupTreeItem;
import cn.oyzh.easyshell.trees.h2.ShellH2TreeView;
import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
import cn.oyzh.easyshell.trees.h2.table.ShellH2TableTreeItem;
import cn.oyzh.event.EventListener;
import cn.oyzh.event.EventSubscribe;
import cn.oyzh.event.EventUtil;
import javafx.scene.Scene;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.input.MouseButton;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 真实鼠标回归：表节点单击打开表，双击稳定展开/收缩子分组；
 * 表子分组（字段/索引/外键/触发器/检查）双击整行即可展开/收缩。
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
    public void singleClickTableOpensAndDoubleClickExpands() throws Throwable {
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
            Robot robot = ComponentTestSupport.runOnFx(Robot::new);

            // 1. 表未打开时双击表节点：应展开子分组，而不是变成只打开表（首击挂起的打开需被取消）
            doubleClickCell(robot, cellPos(viewRef.get(), itemRef.get(), 90));
            awaitExpanded(itemRef.get());
            Thread.sleep(600);
            assertTrue("双击表节点应展开子分组", isExpanded(itemRef.get()));
            assertEquals("双击表节点用于展开/收缩，不应触发打开表", 0, OPEN_COUNT.get());

            // 2. 再次双击表节点：稳定收缩
            Thread.sleep(600);
            doubleClickCell(robot, cellPos(viewRef.get(), itemRef.get(), 90));
            awaitCollapsed(itemRef.get());
            assertFalse("再次双击表节点应收缩", isExpanded(itemRef.get()));

            // 3. 第三次双击表节点：稳定展开
            Thread.sleep(600);
            doubleClickCell(robot, cellPos(viewRef.get(), itemRef.get(), 90));
            awaitExpanded(itemRef.get());
            assertTrue("第三次双击表节点应展开", isExpanded(itemRef.get()));

            // 4. 单击表节点：延迟判定窗口后打开表，不改变展开状态
            Thread.sleep(600);
            singleClickCell(robot, cellPos(viewRef.get(), itemRef.get(), 90));
            long openDeadline = System.currentTimeMillis() + 3000;
            while (System.currentTimeMillis() < openDeadline && OPEN_COUNT.get() == 0) {
                Thread.sleep(20);
            }
            assertTrue("单击表节点应打开表", OPEN_COUNT.get() > 0);
            assertTrue("单击表节点不应改变展开状态", isExpanded(itemRef.get()));

            // 5. 表子节点分组（如“字段”）：双击整行即可展开/收缩，无需点左侧箭头
            Thread.sleep(500);
            AtomicReference<ShellDBTableSubGroupTreeItem> groupRef = new AtomicReference<>();
            ComponentTestSupport.runOnFx(() -> {
                ShellH2TableTreeItem tableItem = itemRef.get();
                for (TreeItem<?> child : tableItem.unfilteredChildren()) {
                    if (child instanceof ShellDBTableSubGroupTreeItem group) {
                        groupRef.set(group);
                        break;
                    }
                }
                assertTrue("表节点应包含子分组节点", groupRef.get() != null);
                return null;
            });
            ShellDBTableSubGroupTreeItem group = groupRef.get();
            assertFalse("子分组初始应为收缩状态", isExpanded(group));
            doubleClickCell(robot, cellPos(viewRef.get(), group, 110));
            long groupDeadline = System.currentTimeMillis() + 5000;
            while (System.currentTimeMillis() < groupDeadline
                    && !(isExpanded(group) && ComponentTestSupport.runOnFx(group::isLoaded))) {
                Thread.sleep(20);
            }
            assertTrue("双击子分组节点应加载并展开", isExpanded(group));
            assertTrue("双击子分组节点应加载子对象", ComponentTestSupport.runOnFx(group::isLoaded));

            // 6. 再次双击已加载子分组：收缩
            Thread.sleep(800);
            doubleClickCell(robot, cellPos(viewRef.get(), group, 110));
            awaitCollapsed(group);
            assertFalse("再次双击已加载子分组应收缩", isExpanded(group));

            // 7. 第三次双击已加载子分组：重新展开
            Thread.sleep(600);
            doubleClickCell(robot, cellPos(viewRef.get(), group, 110));
            awaitExpanded(group);
            assertTrue("再次双击已加载子分组应展开", isExpanded(group));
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

    private static double[] cellPos(ShellH2TreeView view, TreeItem<?> item, double offsetX) throws Throwable {
        return ComponentTestSupport.runOnFx(() -> {
            view.applyCss();
            view.layout();
            TreeCell<?> cell = cellOf(view, item);
            var b = cell.localToScreen(cell.getBoundsInLocal());
            return new double[]{b.getMinX() + offsetX, b.getMinY() + b.getHeight() / 2};
        });
    }

    private static void singleClickCell(Robot robot, double[] pos) throws Throwable {
        ComponentTestSupport.runOnFx(() -> {
            robot.mouseMove(pos[0], pos[1]);
            robot.mousePress(MouseButton.PRIMARY);
            robot.mouseRelease(MouseButton.PRIMARY);
            return null;
        });
    }

    private static void doubleClickCell(Robot robot, double[] pos) throws Throwable {
        ComponentTestSupport.runOnFx(() -> {
            robot.mouseMove(pos[0], pos[1]);
            robot.mousePress(MouseButton.PRIMARY);
            robot.mouseRelease(MouseButton.PRIMARY);
            robot.mousePress(MouseButton.PRIMARY);
            robot.mouseRelease(MouseButton.PRIMARY);
            return null;
        });
    }

    private static TreeCell<?> cellOf(ShellH2TreeView view, TreeItem<?> item) {
        for (var node : view.lookupAll(".tree-cell")) {
            if (node instanceof TreeCell<?> cell && cell.getTreeItem() == item) {
                return cell;
            }
        }
        throw new AssertionError("节点单元格未渲染: " + item);
    }

    private static boolean isExpanded(TreeItem<?> item) throws Throwable {
        return ComponentTestSupport.runOnFx(item::isExpanded);
    }

    private static void awaitExpanded(TreeItem<?> item) throws Throwable {
        long deadline = System.currentTimeMillis() + 3000;
        while (System.currentTimeMillis() < deadline && !isExpanded(item)) {
            Thread.sleep(20);
        }
    }

    private static void awaitCollapsed(TreeItem<?> item) throws Throwable {
        long deadline = System.currentTimeMillis() + 3000;
        while (System.currentTimeMillis() < deadline && isExpanded(item)) {
            Thread.sleep(20);
        }
    }
}
