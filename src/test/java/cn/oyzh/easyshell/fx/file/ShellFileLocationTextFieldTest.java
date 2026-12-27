package cn.oyzh.easyshell.fx.file;

import cn.oyzh.easyshell.domain.ShellFileCollect;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.fx.plus.controls.text.field.FXTextField;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 文件位置栏（面包屑 + 可编辑输入框）回归测试。
 *
 * @author oyzh
 * @since 2026-12-22
 */
public class ShellFileLocationTextFieldTest {

    @BeforeClass
    public static void startJavaFx() {
        JavaFxToolkitSupport.ensureStarted();
    }

    /**
     * 路径解析：根路径、常规路径、尾部斜杠、home 路径。
     */
    @Test
    public void parsePathSplitsSegments() {
        List<ShellFileLocationTextField.PathSegment> root = ShellFileLocationTextField.parsePath("/");
        assertEquals(1, root.size());
        assertTrue(root.get(0).root());
        assertEquals("/", root.get(0).path());

        List<ShellFileLocationTextField.PathSegment> segments = ShellFileLocationTextField.parsePath("/root/EasyShell");
        assertEquals(3, segments.size());
        assertTrue(segments.get(0).root());
        assertEquals("/", segments.get(0).path());
        assertEquals("root", segments.get(1).name());
        assertEquals("/root", segments.get(1).path());
        assertEquals("EasyShell", segments.get(2).name());
        assertEquals("/root/EasyShell", segments.get(2).path());

        // 尾部斜杠与重复斜杠被规范化
        List<ShellFileLocationTextField.PathSegment> normalized = ShellFileLocationTextField.parsePath("/root//EasyShell/");
        assertEquals(3, normalized.size());
        assertEquals("/root/EasyShell", normalized.get(2).path());

        // home 路径
        List<ShellFileLocationTextField.PathSegment> home = ShellFileLocationTextField.parsePath("~/work/demo");
        assertEquals(3, home.size());
        assertEquals("~", home.get(0).name());
        assertEquals("~", home.get(0).path());
        assertEquals("~/work", home.get(1).path());
        assertEquals("~/work/demo", home.get(2).path());

        assertTrue(ShellFileLocationTextField.parsePath(null).isEmpty());
        assertTrue(ShellFileLocationTextField.parsePath("   ").isEmpty());
    }

    /**
     * 正常态展示面包屑：根节点为图标，历史段可点击跳转，当前段点击进入编辑态。
     */
    @Test
    public void breadcrumbClicksJumpAndCurrentEntersEdit() throws Exception {
        runOnFx(() -> {
            ShellFileLocationTextField bar = new ShellFileLocationTextField();
            AtomicReference<String> jumped = new AtomicReference<>();
            bar.setOnJumpLocation(jumped::set);
            bar.text("/root/EasyShell");

            assertEquals("/root/EasyShell", bar.getLocation());
            assertEquals(3, crumbButtons(bar).size());
            assertNotNull("根段应显示电脑图标", crumbButtons(bar).get(0).getGraphic());
            assertEquals("root", crumbButtons(bar).get(1).getText());
            assertEquals("EasyShell", crumbButtons(bar).get(2).getText());
            assertTrue(crumbButtons(bar).get(2).getStyleClass().contains("location-crumb-current"));
            assertFalse(bar.isEditing());
            assertTrue(crumbPane(bar).isVisible());

            // 点击历史段跳转
            crumbButtons(bar).get(1).fire();
            assertEquals("/root", jumped.get());
            assertFalse("点击历史段不应进入编辑态", bar.isEditing());

            // 点击当前段进入编辑态
            crumbButtons(bar).get(2).fire();
            assertTrue(bar.isEditing());
            assertFalse(crumbPane(bar).isVisible());
            FXTextField field = editField(bar);
            assertTrue(field.isVisible());
            assertEquals("/root/EasyShell", field.getText());
            assertEquals(field.getText().length(), field.getSelection().getLength());
        });
    }

    /**
     * 双击面包屑空白处进入编辑态。
     */
    @Test
    public void doubleClickBlankEntersEdit() throws Exception {
        runOnFx(() -> {
            ShellFileLocationTextField bar = new ShellFileLocationTextField();
            bar.text("/root/EasyShell");
            HBox crumbBox = (HBox) crumbPane(bar).getContent();
            MouseEvent doubleClick = new MouseEvent(MouseEvent.MOUSE_CLICKED, 5, 5, 5, 5,
                    MouseButton.PRIMARY, 2, false, false, false, false,
                    true, false, false, false, false, true, null);
            crumbBox.fireEvent(doubleClick);
            assertTrue("双击面包屑空白处应进入编辑态", bar.isEditing());
            assertTrue(editField(bar).isVisible());
        });
    }

    /**
     * Ctrl+L 进入编辑态，Esc 取消并恢复面包屑。
     */
    @Test
    public void ctrlLEntersEditAndEscCancels() throws Exception {
        runOnFx(() -> {
            ShellFileLocationTextField bar = new ShellFileLocationTextField();
            AtomicReference<String> jumped = new AtomicReference<>();
            bar.setOnJumpLocation(jumped::set);
            bar.text("/root/EasyShell");

            bar.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.L, false, true, false, false));
            assertTrue("Ctrl+L 应进入编辑态", bar.isEditing());
            FXTextField field = editField(bar);
            field.setText("/changed");
            bar.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ESCAPE, false, false, false, false));
            assertFalse("Esc 应退出编辑态", bar.isEditing());
            assertNull("Esc 不应触发跳转", jumped.get());
            assertTrue(crumbPane(bar).isVisible());
            assertFalse(field.isVisible());
            assertEquals("/root/EasyShell", bar.getLocation());
        });
    }

    /**
     * 编辑态回车提交跳转并退出编辑态；空白输入取消。
     */
    @Test
    public void enterCommitsPathAndBlankCancels() throws Exception {
        runOnFx(() -> {
            ShellFileLocationTextField bar = new ShellFileLocationTextField();
            List<String> jumped = new ArrayList<>();
            bar.setOnJumpLocation(path -> {
                jumped.add(path);
                bar.text(path);
            });
            bar.text("/root/EasyShell");
            bar.beginEdit();
            FXTextField field = editField(bar);

            field.setText("  /var/log  ");
            field.getOnAction().handle(new ActionEvent());
            assertEquals(List.of("/var/log"), jumped);
            assertFalse(bar.isEditing());
            assertEquals("/var/log", bar.getLocation());
            assertEquals("外部 text() 更新后应展示新面包屑", 3, crumbButtons(bar).size());
            assertEquals("log", crumbButtons(bar).get(2).getText());

            // 空白输入直接取消，不触发跳转
            bar.beginEdit();
            field.setText("   ");
            field.getOnAction().handle(new ActionEvent());
            assertFalse(bar.isEditing());
            assertEquals(1, jumped.size());
            assertEquals("/var/log", bar.getLocation());
        });
    }

    /**
     * 编辑态下外部导航（text/clear）应退出编辑态并刷新面包屑。
     */
    @Test
    public void externalTextUpdateEndsEditing() throws Exception {
        runOnFx(() -> {
            ShellFileLocationTextField bar = new ShellFileLocationTextField();
            bar.text("/root");
            bar.beginEdit();
            assertTrue(bar.isEditing());
            bar.text("/opt/app/");
            assertFalse("外部导航应退出编辑态", bar.isEditing());
            assertEquals("/opt/app", bar.getLocation());
            assertEquals("app", crumbButtons(bar).get(2).getText());

            bar.beginEdit();
            bar.clear();
            assertFalse(bar.isEditing());
            assertEquals("", bar.getLocation());
            assertTrue(crumbButtons(bar).isEmpty());
        });
    }

    /**
     * 历史记录保留最近 20 条并追加收藏路径（去重）。
     */
    @Test
    public void historyAndCollectsFeedItemList() throws Exception {
        runOnFx(() -> {
            ShellFileLocationTextField bar = new ShellFileLocationTextField();
            for (int i = 0; i < 22; i++) {
                bar.text("/dir" + i);
            }
            ShellFileCollect collect = new ShellFileCollect();
            collect.setContent("/fav");
            ShellFileCollect duplicate = new ShellFileCollect();
            duplicate.setContent("/dir21");
            bar.setFileCollectSupplier(() -> List.of(collect, duplicate));

            List<String> items = bar.itemList();
            assertEquals("最近 20 条 + 1 条收藏", 21, items.size());
            assertEquals("/dir2", items.get(0));
            assertEquals("/dir21", items.get(19));
            assertEquals("/fav", items.get(20));
            assertFalse(items.contains("/dir0"));
            assertFalse(items.contains("/dir1"));

            // 重复跳转同一路径不会重复追加
            bar.text("/fav");
            bar.text("/fav");
            List<String> afterRepeat = bar.itemList();
            assertEquals("历史仍只保留 20 条", 20, afterRepeat.size());
            assertEquals("/fav", afterRepeat.get(19));
            assertFalse(afterRepeat.contains("/dir2"));
            assertEquals(1, afterRepeat.stream().filter("/fav"::equals).count());
        });
    }

    private static ScrollPane crumbPane(ShellFileLocationTextField bar) {
        return (ScrollPane) bar.getChildren().get(0);
    }

    private static List<Button> crumbButtons(ShellFileLocationTextField bar) {
        HBox box = (HBox) crumbPane(bar).getContent();
        List<Button> buttons = new ArrayList<>();
        for (Node node : box.getChildren()) {
            if (node instanceof Button button) {
                buttons.add(button);
            }
        }
        return buttons;
    }

    private static FXTextField editField(ShellFileLocationTextField bar) {
        return (FXTextField) bar.getChildren().get(1);
    }

    private static void runOnFx(Runnable task) throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                task.run();
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("FX task timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("location bar test failed", error.get());
        }
    }
}
