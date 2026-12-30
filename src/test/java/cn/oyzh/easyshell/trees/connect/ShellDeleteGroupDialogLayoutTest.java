package cn.oyzh.easyshell.trees.connect;

import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.information.AlertStage;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 非空目录删除三选一弹窗按钮栏布局测试（非模态显示，不触发本地存储）
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellDeleteGroupDialogLayoutTest {

    @BeforeClass
    public static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
    }

    @Test
    public void threeButtonAlertStageFitsLabelsAndClosesOnChoice() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            AlertStage stage = null;
            try {
                FXButton move = new FXButton("移至根目录");
                FXButton delete = new FXButton("删除连接");
                FXButton cancel = new FXButton("取消");
                stage = new AlertStage(Alert.AlertType.CONFIRMATION,
                        "目录「测试」下共有 5 个连接（含子目录），是否一起删除？",
                        List.of(move, delete, cancel));
                stage.show();
                stage.getScene().getRoot().applyCss();
                stage.getScene().getRoot().layout();
                assertTrue("Dialog too narrow for three buttons", stage.getWidth() >= 480);
                assertTrue(move.getWidth() >= 60);
                assertTrue(delete.getWidth() >= 60);
                assertFalse(cancel.getWidth() <= 0);
                delete.fire();
                assertFalse("Stage should close after button clicked", stage.isShowing());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                if (stage != null && stage.isShowing()) {
                    stage.hide();
                }
                done.countDown();
            }
        });
        assertTrue("JavaFX action timed out", done.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
    }
}
