package cn.oyzh.easyshell.fx;

import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.fx.plus.controls.tree.view.FXTreeItem;
import cn.oyzh.fx.plus.controls.tree.view.FXTreeItemValue;
import cn.oyzh.fx.plus.controls.tree.view.FXTreeView;
import cn.oyzh.fx.plus.menu.ContextMenuManager;
import cn.oyzh.fx.plus.menu.FXContextMenu;
import javafx.application.Platform;
import javafx.event.Event;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeCell;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.PickResult;
import javafx.stage.Stage;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

/**
 * 树节点右键菜单回归：菜单必须来自事件命中的节点，切换/关闭后仍保持正确的菜单项与动作。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class TreeContextMenuReproTest {

    @BeforeClass
    public static void startFx() {
        JavaFxToolkitSupport.ensureStarted();
    }

    @Test
    public void contextMenuTargetsClickedNodeAndSurvivesStateChanges() throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                resetContextMenu();
                FXTreeView tree = new FXTreeView();
                AtomicReference<String> clicked = new AtomicReference<>();
                FXTreeItem<FXTreeItemValue> a = item(tree, "A",
                        "close-schema", () -> clicked.set("A-close"),
                        "refresh-schema", () -> clicked.set("A-refresh"));
                FXTreeItem<FXTreeItemValue> b = item(tree, "B",
                        "add-view", () -> clicked.set("B-add"),
                        "refresh-data", () -> clicked.set("B-refresh"));
                FXTreeItem<FXTreeItemValue> root = item(tree, "root",
                        "root", () -> {
                        }, "root-refresh", () -> {
                        });
                root.getChildren().addAll(a, b);
                tree.setRoot(root);
                root.setExpanded(true);

                Stage stage = new Stage();
                stage.setScene(new Scene(new Group(tree), 400, 300));
                stage.show();
                tree.applyCss();
                tree.layout();

                // 1. 模拟平台先派发右键事件、后完成单元格选中：选中项仍是 A，但事件来自 B。
                tree.getSelectionModel().select(a);
                TreeCell<?> bCell = tree.lookupAll(".tree-cell").stream()
                        .filter(node -> node instanceof TreeCell<?> cell && cell.getTreeItem() == b)
                        .map(node -> (TreeCell<?>) node)
                        .findFirst()
                        .orElseThrow(() -> new AssertionError("B 单元格未渲染"));
                showMenuOnCell(bCell, 10, 40);
                ContextMenu targetMenu = tree.getContextMenu();
                assertNotNull("B 右键应生成菜单", targetMenu);
                assertEquals("菜单必须来自事件命中的 B 节点，而不是残留的 A 选中项",
                        "add-view", targetMenu.getItems().get(0).getText());
                assertEquals("右键应把选中项同步到 B", b, tree.getSelectionModel().getSelectedItem());
                targetMenu.hide();

                // 2. 菜单重建后，菜单项动作必须跟随当前节点，不能执行上一个节点的动作。
                tree.getSelectionModel().select(a);
                showMenu(tree, 10, 10);
                ContextMenu first = tree.getContextMenu();
                assertEquals("close-schema", first.getItems().get(0).getText());
                tree.getSelectionModel().select(b);
                showMenu(tree, 10, 40);
                ContextMenu second = tree.getContextMenu();
                assertEquals("add-view", second.getItems().get(0).getText());
                clicked.set(null);
                second.getItems().get(0).fire();
                assertEquals("新增视图必须执行 B 节点的动作", "B-add", clicked.get());
                second.hide();

                // 3. 旧菜单的延迟隐藏通知晚于新菜单显示时，不得清空新菜单项。
                tree.getSelectionModel().select(a);
                showMenu(tree, 10, 10);
                ContextMenu dismissed = tree.getContextMenu();
                assertTrue("A 菜单应显示", dismissed.isShowing());
                primaryClick(tree);
                dismissed.hide();
                assertFalse("左键后菜单应隐藏", dismissed.isShowing());

                tree.getSelectionModel().select(b);
                ContextMenu stale = new ContextMenu();
                tree.setContextMenu(stale);
                showMenu(tree, 10, 40);
                ContextMenu rebuilt = tree.getContextMenu();
                assertNotNull("B 右键应生成菜单", rebuilt);
                assertNotSame("B 右键必须重建菜单，不能使用残留空菜单", stale, rebuilt);
                assertTrue("B 菜单应显示", rebuilt.isShowing());
                assertFalse("B 菜单应含子项", rebuilt.getItems().isEmpty());
                assertTrue("右键菜单应为 FXContextMenu", rebuilt instanceof FXContextMenu);
                fireStaleHide((FXContextMenu) rebuilt);

                Platform.runLater(() -> {
                    try {
                        assertTrue("延迟隐藏通知不得清掉已重新显示的菜单", rebuilt.isShowing());
                        assertFalse("B 菜单项不得被延迟清理", rebuilt.getItems().isEmpty());
                        assertEquals("add-view", rebuilt.getItems().get(0).getText());
                        clicked.set(null);
                        rebuilt.getItems().get(0).fire();
                        assertEquals("B-add", clicked.get());

                        // 4. 已显示菜单的文案与动作不得被后续右键事件替换。
                        //    旧实现复用全局单例菜单：第二次事件拿不到命中单元格时回退到
                        //    旧选中项，把同一个菜单的 items 换成 A 的，屏幕残留 add-view
                        //    文字却执行 A 的 close-schema（实测“新增视图变成关闭模式”）。
                        tree.getSelectionModel().select(a);
                        showMenuOnCell(bCell, 10, 40);
                        ContextMenu bound = tree.getContextMenu();
                        assertNotNull("B 再次右键应生成菜单", bound);
                        assertEquals("add-view", bound.getItems().get(0).getText());
                        tree.getSelectionModel().select(a);
                        showMenu(tree, 12, 42);
                        assertEquals("已显示菜单的文案不得被后续右键改写",
                                "add-view", bound.getItems().get(0).getText());
                        clicked.set(null);
                        bound.getItems().get(0).fire();
                        assertEquals("新增视图必须始终执行 B 节点的动作，不能执行模式节点的关闭动作",
                                "B-add", clicked.get());
                        stage.hide();
                    } catch (Throwable ex) {
                        error.set(ex);
                    } finally {
                        done.countDown();
                    }
                });
            } catch (Throwable ex) {
                error.set(ex);
                done.countDown();
            }
        });
        assertTrue("FX 线程执行超时", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError(error.get());
        }
    }

    /**
     * 右键菜单是全局单例，用例开始前显式复位，避免外部状态影响断言。
     */
    private static void resetContextMenu() throws Exception {
        Field field = ContextMenuManager.class.getDeclaredField("contextMenu");
        field.setAccessible(true);
        FXContextMenu menu = (FXContextMenu) field.get(null);
        if (menu != null) {
            menu.hide();
            menu.destroy();
            field.set(null, null);
        }
    }

    private static FXTreeItem<FXTreeItemValue> item(FXTreeView tree, String label,
                                                     String firstText, Runnable firstAction,
                                                     String secondText, Runnable secondAction) {
        FXTreeItem<FXTreeItemValue> item = new FXTreeItem<>(tree) {
            @Override
            public List<MenuItem> getMenuItems() {
                MenuItem first = new MenuItem(firstText);
                first.setOnAction(e -> firstAction.run());
                MenuItem second = new MenuItem(secondText);
                second.setOnAction(e -> secondAction.run());
                return List.of(first, second);
            }

            @Override
            public int compareTo(Object other) {
                return this == other ? 0 : 1;
            }
        };
        item.setValue(new MenuItemValue(label));
        return item;
    }

    private static void showMenu(FXTreeView tree, double x, double y) {
        ContextMenuEvent event = new ContextMenuEvent(
                ContextMenuEvent.CONTEXT_MENU_REQUESTED, x, y, x + 100, y + 100, false,
                new PickResult(tree, x, y));
        Event.fireEvent(tree, event);
    }

    private static void showMenuOnCell(TreeCell<?> cell, double x, double y) {
        ContextMenuEvent event = new ContextMenuEvent(
                ContextMenuEvent.CONTEXT_MENU_REQUESTED, x, y, x + 100, y + 100, false,
                new PickResult(cell, x, y));
        Event.fireEvent(cell, event);
    }

    private static void fireStaleHide(FXContextMenu menu) throws Exception {
        Method method = FXContextMenu.class.getDeclaredMethod("handleShowingChanged", boolean.class);
        method.setAccessible(true);
        method.invoke(menu, false);
    }

    private static void primaryClick(FXTreeView tree) {
        MouseEvent event = new MouseEvent(MouseEvent.MOUSE_CLICKED,
                10, 10, 110, 110, MouseButton.PRIMARY, 1,
                false, false, false, false, true, false, false,
                true, false, false, new PickResult(tree, 10, 10));
        Event.fireEvent(tree, event);
    }

    private static class MenuItemValue extends FXTreeItemValue {
        private final String label;

        MenuItemValue(String label) {
            this.label = label;
        }

        @Override
        public String name() {
            return label;
        }
    }
}
