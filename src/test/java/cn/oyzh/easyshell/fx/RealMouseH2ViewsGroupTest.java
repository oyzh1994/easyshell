package cn.oyzh.easyshell.fx;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeCell;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeView;
import javafx.scene.input.MouseButton;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.util.Callback;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DatabaseSVGGlyph;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 真实 H2 视图分组节点 + 真实鼠标右键回归。
 * <p>
 * 生产节点是富文本模式且带 extra() 数量文本，RichTreeItemBox 会生成多层子节点，
 * 右键命中数量文本时事件 target 链与纯文本节点不同。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class RealMouseH2ViewsGroupTest {

    @BeforeClass
    public static void startFx() {
        JavaFxToolkitSupport.ensureStarted();
    }

    private static final StringBuilder LOG = new StringBuilder();
    private static volatile RichTreeView tree;
    private static volatile Stage stage;
    private static RichTreeItem<RichTreeItemValue> schemaItem;
    private static ShellDBViewsTreeItem<?> viewsGroup;

    @Test
    public void realRightClickOnViewsGroupShowsAddView() throws Exception {
        CountDownLatch built = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();

        Platform.runLater(() -> {
            try {
                RichTreeView localTree = new RichTreeView();
                localTree.setCellFactory((Callback<TreeView<?>, TreeCell<?>>) p -> new RichTreeCell<>());

                // 模式节点（模拟 H2 模式）：菜单是「关闭模式」等
                schemaItem = new RichTreeItem<>(localTree) {
                    @Override
                    public java.util.List<javafx.scene.control.MenuItem> getMenuItems() {
                        javafx.scene.control.MenuItem close = new javafx.scene.control.MenuItem("close-schema");
                        close.setOnAction(e -> LOG.append("[ACT] close-schema\n"));
                        javafx.scene.control.MenuItem refresh = new javafx.scene.control.MenuItem("refresh-schema");
                        refresh.setOnAction(e -> LOG.append("[ACT] refresh-schema\n"));
                        return java.util.List.of(close, refresh);
                    }

                    @Override
                    public int compareTo(Object other) {
                        return this == other ? 0 : 1;
                    }
                };
                RichTreeItemValue schemaValue = new RichTreeItemValue(schemaItem) {
                    private final SVGGlyph glyph =
                            new DatabaseSVGGlyph();

                    @Override
                    public SVGGlyph graphic() {
                        return this.glyph;
                    }

                    @Override
                    public String name() {
                        return "PUBLIC";
                    }
                };
                schemaValue.setRichMode(true);
                schemaItem.setValue(schemaValue);

                // 真实生产类：视图分组节点（富文本 + extra 数量）
                viewsGroup = new ShellDBViewsTreeItem<>(localTree);
                schemaItem.unfilteredChildren().add(viewsGroup);

                RichTreeItem<RichTreeItemValue> root = new RichTreeItem<>(localTree) {
                    @Override
                    public java.util.List<javafx.scene.control.MenuItem> getMenuItems() {
                        return java.util.List.of(new javafx.scene.control.MenuItem("root"));
                    }

                    @Override
                    public int compareTo(Object other) {
                        return this == other ? 0 : 1;
                    }
                };
                RichTreeItemValue rootValue = new RichTreeItemValue(root) {
                    private final SVGGlyph glyph =
                            new DatabaseSVGGlyph();

                    @Override
                    public SVGGlyph graphic() {
                        return this.glyph;
                    }

                    @Override
                    public String name() {
                        return "root";
                    }
                };
                rootValue.setRichMode(true);
                root.setValue(rootValue);
                root.unfilteredChildren().add(schemaItem);
                localTree.setRoot(root);
                root.setExpanded(true);
                schemaItem.setExpanded(true);

                Stage localStage = new Stage();
                localStage.setX(100);
                localStage.setY(100);
                localStage.setAlwaysOnTop(true);
                localStage.setScene(new Scene(localTree, 400, 300));
                localStage.show();
                localStage.toFront();
                localTree.applyCss();
                localTree.layout();

                tree = localTree;
                stage = localStage;
                built.countDown();
            } catch (Throwable ex) {
                error.set(ex);
                JulLog.error("Exception caught", ex);
                built.countDown();
            }
        });
        if (!built.await(30, TimeUnit.SECONDS)) {
            throw new AssertionError("build 超时");
        }
        if (error.get() != null) {
            throw new AssertionError("build 异常: " + error.get() + "\n" + LOG, error.get());
        }
        Thread.sleep(2000);

        CountDownLatch clicked = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                // 预选模式节点：模拟「选中项与右键目标不一致」
                tree.getSelectionModel().select(schemaItem);
                TreeCell<?> vCell = tree.lookupAll(".tree-cell").stream()
                        .filter(n -> n instanceof TreeCell<?> c && c.getTreeItem() == viewsGroup)
                        .map(n -> (TreeCell<?>) n)
                        .findFirst()
                        .orElseThrow(() -> new AssertionError("视图分组单元格未渲染"));
                var vb = vCell.localToScreen(vCell.getBoundsInLocal());
                double vx = vb.getMinX() + vb.getWidth() / 2;
                double vy = vb.getMinY() + vb.getHeight() / 2;
                LOG.append("[aimViews] x=").append(vx).append(" y=").append(vy).append('\n');

                Robot robot = new Robot();
                robot.mouseMove(vx, vy);
                robot.mousePress(MouseButton.SECONDARY);
                robot.mouseRelease(MouseButton.SECONDARY);
                clicked.countDown();
            } catch (Throwable ex) {
                error.set(ex);
                clicked.countDown();
            }
        });
        if (!clicked.await(30, TimeUnit.SECONDS)) {
            throw new AssertionError("click 超时");
        }
        if (error.get() != null) {
            throw new AssertionError("click 异常: " + error.get() + "\n" + LOG, error.get());
        }
        Thread.sleep(1500);

        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<List<String>> menuItems = new AtomicReference<>();
        AtomicReference<String> selectedItem = new AtomicReference<>();
        AtomicReference<Boolean> menuShowing = new AtomicReference<>(false);
        Platform.runLater(() -> {
            try {
                ContextMenu menu = tree.getContextMenu();
                menuItems.set(menu == null ? List.of()
                        : menu.getItems().stream().map(javafx.scene.control.MenuItem::getText).toList());
                selectedItem.set(nm(tree.getSelectionModel().getSelectedItem()));
                menuShowing.set(menu != null && menu.isShowing());
                stage.hide();
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        if (!done.await(30, TimeUnit.SECONDS)) {
            throw new AssertionError("report 超时");
        }
        if (error.get() != null) {
            throw new AssertionError("异常: " + error.get() + "\n" + LOG, error.get());
        }
        List<String> items = menuItems.get();
        assertTrue("右键应显示菜单: " + LOG, Boolean.TRUE.equals(menuShowing.get()));
        assertTrue("菜单项不足: " + items, items != null && items.size() >= 2);
        assertEquals("菜单必须来自鼠标命中的视图分组，而非残留选中项: " + items, "添加视图", items.get(0));
        assertEquals("第二项应为刷新数据: " + items, "刷新数据", items.get(1));
        assertEquals("右键应同步选中视图分组: " + LOG, "视图", selectedItem.get());
    }

    private static String nm(Object treeItem) {
        if (!(treeItem instanceof RichTreeItem<?> it) || it.getValue() == null) {
            return "null";
        }
        return it.getValue().name();
    }
}
