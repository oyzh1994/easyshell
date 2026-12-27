package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.easyshell.llm.LLMMessage;
import cn.oyzh.fx.editor.incubator.EditorSkin;
import com.sun.jfx.incubator.scene.control.richtext.VFlow;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ListCell;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.junit.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Headful 回归：流式内容从短变长后，消息单元格的高度必须覆盖编辑器实际渲染高度，
 * 否则正文和 meta 会溢出气泡、与相邻消息重叠。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class LLMMessageCellHeightTest {

    @Test
    public void cellHeightMustCoverGrownStreamingContent() {
        startToolkit();
        AtomicReference<Stage> stageRef = new AtomicReference<>();
        AtomicReference<LLMMessage> messageRef = new AtomicReference<>();

        // 一条很短的初始消息，先让列表完成布局并缓存 cell 高度
        runFxAndWait(() -> {
            LLMListView listView = new LLMListView();
            LLMMessage msg = listView.addAssistantMessage("start");
            messageRef.set(msg);
            StackPane root = new StackPane(listView);
            Stage stage = new Stage();
            stage.setScene(new Scene(root, 620, 360));
            stage.show();
            stageRef.set(stage);
        });
        for (int i = 0; i < 4; i++) {
            waitForPulse();
        }

        // 模拟流式追加 + agent trace：内容显著变长，带代码块
        String grown = "**思考过程**\n\n"
                + "正在汇总校验结果Agent数据的执行结果...\n\n"
                + "**错误**\n\n"
                + "```json\n{\n"
                + "  \"error\": {\n"
                + "    \"message\": \"Invalid API Key\",\n"
                + "    \"param\": \"Please provide valid API Key\",\n"
                + "    \"code\": \"401\"\n"
                + "  }\n}\n```\n\n"
                + "**耗时:** 174 ms";
        runFxAndWait(() -> {
            LLMMessage msg = messageRef.get();
            msg.setMessage(grown);
            msg.setAgentTrace(grown);
        });
        for (int i = 0; i < 8; i++) {
            waitForPulse();
        }

        // 读取 cell 高度与编辑器实际渲染高度
        AtomicReference<double[]> measureRef = new AtomicReference<>();
        runFxAndWait(() -> {
            Stage stage = stageRef.get();
            stage.getScene().getRoot().applyCss();
            stage.getScene().getRoot().layout();
            Node found = stage.getScene().getRoot().lookup(".llm-message-cell");
            assertNotNull("找不到消息单元格", found);
            ListCell<?> cell = (ListCell<?>) found;
            LLMMessageView view = null;
            for (Node n : cell.lookupAll(".llm-bubble-text")) {
                view = (LLMMessageView) n;
            }
            assertNotNull("找不到消息编辑器", view);
            double cellHeight = cell.getHeight();
            double editorPref = view.prefHeight(-1);
            double editorActual = -1;
            if (view.getSkin() instanceof EditorSkin skin) {
                VFlow flow = skin.getVFlow();
                if (flow != null) {
                    editorActual = flow.prefHeight(-1);
                }
            }
            measureRef.set(new double[]{cellHeight, editorPref, editorActual});
        });
        double[] m = measureRef.get();
        double cellHeight = m[0];
        double editorNeed = m[2] > 10 ? m[2] : m[1];
        assertTrue("单元格高度(" + cellHeight + ")必须覆盖内容高度(" + editorNeed + ")，"
                        + "否则正文与 meta 溢出气泡重叠",
                cellHeight >= editorNeed - 2);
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
