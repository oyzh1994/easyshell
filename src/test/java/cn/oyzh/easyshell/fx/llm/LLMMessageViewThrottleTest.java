package cn.oyzh.easyshell.fx.llm;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ListCell;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Headful 回归：验证 LLMMessageView 的流式节流不会因单元格复用而串台，
 * 且高频更新后最终内容一定完整渲染。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class LLMMessageViewThrottleTest {

    @Test
    public void staleScheduledRenderMustNotLeakIntoReboundCell() {
        startToolkit();
        LLMMessageView view = runFx(LLMMessageView::new);

        // 绑定第一条消息并立即渲染
        runFxAndWait(() -> view.setMessageNow("第一条消息", null));
        assertTrue(view.getText().contains("第一条"));

        // 模拟流式高频更新：连续排队多次 setMessage（内容结构完整，会尽快落渲染）
        // 最后一次内容故意使用未闭合代码块，让它进入延后排队
        for (int i = 0; i < 10; i++) {
            final int index = i;
            runFxAndWait(() -> view.setMessage("第一条-流式-" + index, null));
        }
        runFxAndWait(() -> view.setMessage("```java\n半截代码", null));

        // 此刻上一条消息还有排队的渲染任务未执行。复用单元格绑定第二条消息：
        // setMessageNow 递增代次，旧任务必须失效。
        runFxAndWait(() -> view.setMessageNow("第二条消息", null));
        assertTrue(view.getText().contains("第二条"));

        // 等待足够时间，让所有残留的旧任务都有机会执行
        waitForThrottleWindows();
        assertTrue("旧消息的延迟渲染不得覆盖新消息",
                view.getText().contains("第二条"));
        assertFalse("旧消息内容不得串入新消息",
                view.getText().contains("第一条") || view.getText().contains("半截代码"));
    }

    @Test
    public void finalContentRendersAfterHighFrequencyUpdates() {
        startToolkit();
        LLMMessageView view = runFx(LLMMessageView::new);
        runFxAndWait(() -> view.setMessageNow("", null));

        String[] tokens = {"**思考**", "第一", "第二", "第三", "结", "束"};
        StringBuilder accumulated = new StringBuilder();
        for (String token : tokens) {
            accumulated.append(token);
            final String snapshot = accumulated.toString();
            runFxAndWait(() -> view.setMessage(snapshot, null));
        }
        // 最终态：结构完整
        final String finalText = accumulated.toString();
        runFxAndWait(() -> view.setMessage(finalText, null));

        waitForThrottleWindows();
        assertTrue("最终内容必须完整渲染", view.getText().contains("结束"));
    }

    @Test
    public void unclosedStructureIsEventuallyRendered() {
        startToolkit();
        LLMMessageView view = runFx(LLMMessageView::new);
        runFxAndWait(() -> view.setMessageNow("", null));

        // 结构始终未闭合：连续延后不得超过上限，最终内容仍需渲染
        runFxAndWait(() -> view.setMessage("```java\nint a = 1;\n未闭合", null));
        waitForThrottleWindows(3);
        assertTrue("结构未闭合也不能永久不渲染",
                view.getText().contains("未闭合"));
    }

    private static void startToolkit() {
        try {
            Platform.startup(() -> Platform.setImplicitExit(false));
        } catch (IllegalStateException ignored) {
            // toolkit already running
        }
    }

    private static void runFxAndWait(Runnable task) {
        runFx(() -> {
            task.run();
            return null;
        });
    }

    private static <T> T runFx(java.util.concurrent.Callable<T> task) {
        if (Platform.isFxApplicationThread()) {
            try {
                return task.call();
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        }
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        CountDownLatch completed = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                result.set(task.call());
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
        return result.get();
    }

    /** 等待若干节流窗口，让所有排队的渲染任务执行完 */
    private static void waitForThrottleWindows() {
        waitForThrottleWindows(2);
    }

    private static void waitForThrottleWindows(int windows) {
        runFxAndWait(() -> {
        });
        try {
            Thread.sleep(160L * windows);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AssertionError(ex);
        }
        runFxAndWait(() -> {
        });
    }
}
