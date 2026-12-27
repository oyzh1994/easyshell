package cn.oyzh.easyshell.fx.llm;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.SplitPane;
import javafx.scene.layout.Region;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 首次发送后任务状态标签出现不得撑宽聊天面板的回归测试。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class LLMViewTaskStatusWidthTest {

    /**
     * 任务状态标签从隐藏变为显示后，外层分栏与聊天面板宽度应保持不变。
     */
    @Test
    public void showingTaskStatusDoesNotGrowChatPane() {
        startToolkit();
        AtomicReference<Stage> stageRef = new AtomicReference<>();
        AtomicReference<Double> widthBeforeRef = new AtomicReference<>();
        AtomicReference<Double> widthAfterRef = new AtomicReference<>();
        AtomicReference<Double> dividerAfterRef = new AtomicReference<>();
        try {
            runFxAndWait(() -> {
                LLMView view = new LLMView();
                Region main = new Region();
                SplitPane root = new SplitPane(main, view);
                SplitPane.setResizableWithParent(view, false);
                Stage stage = new Stage();
                stage.setScene(new Scene(root, 1300, 700));
                root.setDividerPositions(0.65);
                stage.show();
                root.applyCss();
                root.layout();
                widthBeforeRef.set(view.getWidth());

                Label label = taskStatusLabel(view);
                label.setManaged(true);
                label.setVisible(true);
                label.setText("已结束 · 00:01");
                root.applyCss();
                root.layout();

                widthAfterRef.set(view.getWidth());
                dividerAfterRef.set(root.getDividerPositions()[0]);
                // 运行时间不能被压缩成省略号：标签实际宽度需容纳完整文本
                Text text = new Text(label.getText());
                text.setFont(label.getFont());
                double textWidth = text.getLayoutBounds().getWidth();
                assertTrue("任务状态标签被压缩，文本无法完整显示: labelWidth="
                                + label.getWidth() + ", textWidth=" + textWidth,
                        label.getWidth() >= textWidth);
                stageRef.set(stage);
            });
            double before = widthBeforeRef.get();
            double after = widthAfterRef.get();
            assertEquals("显示任务状态后聊天面板宽度被自动撑大", before, after, 0.5);
            assertEquals("显示任务状态后分栏位置发生偏移", 0.65, dividerAfterRef.get(), 0.001);
            assertTrue("聊天面板宽度异常: " + after, after > 0 && after < 500);
        } finally {
            Stage stage = stageRef.get();
            if (stage != null) {
                runFxAndWait(stage::close);
            }
        }
    }

    /**
     * 获取任务状态标签
     *
     * @param view 视图
     * @return 任务状态标签
     */
    private static Label taskStatusLabel(LLMView view) {
        try {
            Field field = LLMView.class.getDeclaredField("taskStatusLabel");
            field.setAccessible(true);
            return (Label) field.get(view);
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    /**
     * 启动Toolkit
     */
    private static void startToolkit() {
        try {
            Platform.startup(() -> {
                Platform.setImplicitExit(false);
            });
        } catch (IllegalStateException ignored) {
        }
    }

    /**
     * 在FX线程执行并等待完成
     *
     * @param task 任务
     */
    private static void runFxAndWait(Runnable task) {
        if (Platform.isFxApplicationThread()) {
            task.run();
            return;
        }
        AtomicReference<Throwable> failure = new AtomicReference<>();
        CountDownLatch completed = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                task.run();
            } catch (Throwable ex) {
                failure.set(ex);
            } finally {
                completed.countDown();
            }
        });
        try {
            assertTrue("JavaFX task timed out", completed.await(10, TimeUnit.SECONDS));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AssertionError(ex);
        }
        if (failure.get() != null) {
            throw new RuntimeException(failure.get());
        }
    }
}
