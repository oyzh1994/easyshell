package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.easyshell.llm.LLMMessage;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ListCell;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Headful 回归：思考结束（thinkingCollapsed false→true）必须走立即通道应用折叠，
 * 不能走流式节流通道。否则折叠会被 120ms 节流窗口 + markdown 结构完整判定推迟，
 * 观感上变成“等整段会话输出完才折叠”。
 *
 * 验证方式：折叠状态变化后，消息视图的 generation 必须递增（setMessageNow 的语义），
 * 且 updateScheduled 必须为 false（没有留下排队等待的节流任务）。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class LLMThinkingFoldImmediateTest {

    @Test
    public void thinkingEndAppliesFoldImmediatelyWithoutThrottle() {
        startToolkit();
        AtomicReference<Stage> stageRef = new AtomicReference<>();
        AtomicReference<LLMMessage> messageRef = new AtomicReference<>();

        // 建立列表 + 一条助手消息，先让列表完成布局、cell 渲染出 editor
        runFxAndWait(() -> {
            LLMListView listView = new LLMListView();
            LLMMessage msg = listView.addAssistantMessage("start");
            messageRef.set(msg);
            Stage stage = new Stage();
            stage.setScene(new Scene(new StackPane(listView), 620, 360));
            stage.show();
            stageRef.set(stage);
        });
        for (int i = 0; i < 4; i++) {
            waitForPulse();
        }
        // 设置正文 + agentTrace 内容，确保 editor 真正渲染（沿用已通过的 CellHeightTest 写法）
        String grown = "**思考过程**\n\n"
                + "正在汇总校验结果Agent数据的执行结果...\n\n"
                + "**错误**\n\n"
                + "```json\n{\n  \"error\": {\n    \"code\": \"401\"\n  }\n}\n```\n\n"
                + "**耗时:** 174 ms";
        runFxAndWait(() -> {
            LLMMessage msg = messageRef.get();
            msg.setMessage(grown);
            msg.setAgentTrace(grown);
            msg.setThinking("正在分析这个问题，逐步推理……");
        });
        for (int i = 0; i < 8; i++) {
            waitForPulse();
        }

        // 找到消息视图，记录折叠前的代次
        AtomicReference<LLMMessageView> viewRef = new AtomicReference<>();
        AtomicReference<Long> genBefore = new AtomicReference<>();
        runFxAndWait(() -> {
            Node cell = stageRef.get().getScene().getRoot().lookup(".llm-message-cell");
            assertNotNull("找不到消息单元格", cell);
            ListCell<?> listCell = (ListCell<?>) cell;
            LLMMessageView view = null;
            for (Node n : listCell.lookupAll(".llm-bubble-text")) {
                view = (LLMMessageView) n;
            }
            assertNotNull("找不到消息编辑器", view);
            viewRef.set(view);
            genBefore.set(readLong(view, "generation"));
        });

        // 模拟“思考结束”：设置 thinkingCollapsed=true，触发 thinkingCollapsedListener
        runFxAndWait(() -> messageRef.get().finishThinking());

        // 立即检查（同一个 FX 任务内）：折叠应用必须已发生——
        // generation 递增（走了 setMessageNow），且没有排队的节流任务。
        runFxAndWait(() -> {
            LLMMessageView view = viewRef.get();
            long genAfter = readLong(view, "generation");
            assertTrue("思考结束必须立即应用折叠（generation 应递增）：before="
                            + genBefore.get() + " after=" + genAfter,
                    genAfter > genBefore.get());
            assertFalse("思考结束的折叠不得留下节流排队任务",
                    readBoolean(view, "updateScheduled"));
        });

        runFxAndWait(() -> stageRef.get().close());
    }

    private static long readLong(Object target, String fieldName) {
        try {
            Field f = target.getClass().getDeclaredField(fieldName);
            f.setAccessible(true);
            return f.getLong(target);
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    private static boolean readBoolean(Object target, String fieldName) {
        try {
            Field f = target.getClass().getDeclaredField(fieldName);
            f.setAccessible(true);
            return f.getBoolean(target);
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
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

    private static void waitForPulse() {
        runFxAndWait(() -> {
        });
        try {
            Thread.sleep(50);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AssertionError(ex);
        }
        runFxAndWait(() -> {
        });
    }
}
