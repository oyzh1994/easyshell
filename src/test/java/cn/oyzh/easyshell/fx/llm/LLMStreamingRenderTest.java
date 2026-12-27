package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.easyshell.llm.LLMMessage;
import javafx.application.Platform;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ListCell;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Headful 回归：流式输出期间的助手消息由轻量 Canvas 视图绘制，
 * 思考链 / Agent 轨迹压缩为简短状态行；流式结束后切回富文本视图并渲染完整内容。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class LLMStreamingRenderTest {

    /**
     * 流式阶段使用 Canvas 绘制并压缩状态行，结束后切回富文本且不遮挡 meta。
     */
    @Test
    public void streamingUsesCanvasAndCompressesStatusUntilFinished() {
        startToolkit();
        AtomicReference<Stage> stageRef = new AtomicReference<>();
        AtomicReference<LLMListView> listRef = new AtomicReference<>();
        AtomicReference<LLMMessage> messageRef = new AtomicReference<>();

        runFxAndWait(() -> {
            LLMListView listView = new LLMListView();
            // 与控制器流式回调一致：首个思考片段会先清掉占位文本
            LLMMessage message = listView.addAssistantMessage("");
            listRef.set(listView);
            messageRef.set(message);
            Stage stage = new Stage();
            stage.setScene(new Scene(new StackPane(listView), 620, 420));
            stage.show();
            stageRef.set(stage);
        });
        for (int i = 0; i < 3; i++) {
            waitForPulse();
        }

        LLMListView listView = listRef.get();
        LLMMessage message = messageRef.get();
        StringBuilder thinking = new StringBuilder();
        for (int i = 0; i < 60; i++) {
            thinking.append("正在分析第 ").append(i + 1).append(" 步的执行细节并校验结果。");
        }
        String answer = "**结论**\n\n- 第一项检查通过\n- 第二项检查通过\n\n```json\n{\"ok\": true}\n```";
        runFxAndWait(() -> {
            listView.appendThinking(message, thinking.toString());
            listView.appendMessage(message, answer);
            message.finishThinking();
        });
        waitForRender();

        runFxAndWait(() -> {
            Stage stage = stageRef.get();
            stage.getScene().getRoot().applyCss();
            stage.getScene().getRoot().layout();
            assertTrue("助手消息应进入流式状态", message.isStreaming());

            LLMStreamingMessageView streaming = findNode(
                    stage.getScene().getRoot(), LLMStreamingMessageView.class);
            LLMMessageView richText = findNode(stage.getScene().getRoot(), LLMMessageView.class);
            assertNotNull("找不到流式 Canvas 视图", streaming);
            assertNotNull("找不到富文本消息视图", richText);
            assertTrue("流式阶段 Canvas 视图应可见", streaming.isVisible());
            assertTrue("流式阶段 Canvas 视图应参与布局", streaming.isManaged());
            assertFalse("流式阶段富文本视图应隐藏", richText.isVisible());
            assertFalse("流式阶段富文本视图不应参与布局", richText.isManaged());

            assertEquals("Canvas 只绘制正文，不混入思考链",
                    answer, streaming.getRenderedAnswer());
            assertTrue("流式视图应有实际高度",
                    streaming.getHeight() > 10 && streaming.getLayoutHeight() > 10);
            assertTrue("思考链应压缩为状态行，而不是完整排版：lines="
                            + streaming.getDrawLineCount(),
                    streaming.getDrawLineCount() <= 10);
            double expectedHeight = streaming.getLayoutHeight();
            assertTrue("Canvas 高度应与布局高度一致：canvas=" + streaming.getHeight()
                            + " layout=" + expectedHeight,
                    Math.abs(streaming.getHeight() - expectedHeight) <= 2);

            ListCell<?> cell = findMessageCell(stage.getScene().getRoot(), 0);
            assertTrue("单元格高度(" + cell.getHeight() + ")必须覆盖流式视图高度("
                            + expectedHeight + ")，否则正文与 meta 重叠",
                    cell.getHeight() >= expectedHeight - 2);
            Node meta = cell.lookup(".llm-meta");
            assertNotNull("找不到消息 meta", meta);
            Bounds streamBounds = streaming.localToScene(streaming.getBoundsInLocal());
            Bounds metaBounds = meta.localToScene(meta.getBoundsInLocal());
            assertTrue("流式正文底部(" + streamBounds.getMaxY()
                            + ")不得越过 meta 顶部(" + metaBounds.getMinY() + ")",
                    streamBounds.getMaxY() <= metaBounds.getMinY() + 1);
        });

        // 流式结束：切回富文本并渲染最终完整内容
        runFxAndWait(message::endStreaming);
        waitForRender();
        runFxAndWait(() -> {
            Stage stage = stageRef.get();
            stage.getScene().getRoot().applyCss();
            stage.getScene().getRoot().layout();
            assertFalse("结束后应退出流式状态", message.isStreaming());

            LLMStreamingMessageView streaming = findNode(
                    stage.getScene().getRoot(), LLMStreamingMessageView.class);
            LLMMessageView richText = findNode(stage.getScene().getRoot(), LLMMessageView.class);
            assertNotNull(streaming);
            assertNotNull(richText);
            assertFalse("流式结束后 Canvas 视图应隐藏", streaming.isVisible());
            assertFalse("流式结束后 Canvas 视图不应参与布局", streaming.isManaged());
            assertTrue("流式结束后富文本视图应可见", richText.isVisible());
            assertTrue("流式结束后富文本视图应参与布局", richText.isManaged());
            assertTrue("富文本应包含完整正文：text=" + richText.getText(),
                    richText.getText().contains("第一项检查通过")
                            && richText.getText().contains("\"ok\": true"));

            ListCell<?> cell = findMessageCell(stage.getScene().getRoot(), 0);
            Node meta = cell.lookup(".llm-meta");
            assertNotNull(meta);
            Bounds textBounds = richText.localToScene(richText.getBoundsInLocal());
            Bounds metaBounds = meta.localToScene(meta.getBoundsInLocal());
            assertTrue("切回富文本后正文底部(" + textBounds.getMaxY()
                            + ")不得越过 meta 顶部(" + metaBounds.getMinY() + ")",
                    textBounds.getMaxY() <= metaBounds.getMinY() + 1);
        });

        runFxAndWait(() -> stageRef.get().close());
    }

    /**
     * 后台线程追加流式片段并结束流式，视图切换必须落在 FX 线程且内容完整。
     */
    @Test
    public void backgroundStreamingSwitchBetweenViewsIsSafe() throws Exception {
        startToolkit();
        AtomicReference<Stage> stageRef = new AtomicReference<>();
        AtomicReference<LLMListView> listRef = new AtomicReference<>();
        AtomicReference<LLMMessage> messageRef = new AtomicReference<>();

        runFxAndWait(() -> {
            LLMListView listView = new LLMListView();
            LLMMessage message = listView.addAssistantMessage("");
            listRef.set(listView);
            messageRef.set(message);
            Stage stage = new Stage();
            stage.setScene(new Scene(new StackPane(listView), 620, 360));
            stage.show();
            stageRef.set(stage);
        });
        for (int i = 0; i < 3; i++) {
            waitForPulse();
        }

        LLMListView listView = listRef.get();
        LLMMessage message = messageRef.get();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Thread producer = new Thread(() -> {
            try {
                for (int i = 0; i < 50; i++) {
                    listView.appendMessage(message, "chunk-" + i + " ");
                }
            } catch (Throwable ex) {
                failure.set(ex);
            }
        }, "llm-streaming-render-test");
        producer.start();
        producer.join(10_000L);
        assertFalse("producer thread hung", producer.isAlive());
        assertEquals(null, failure.get());
        waitForRender();

        runFxAndWait(() -> {
            Stage stage = stageRef.get();
            stage.getScene().getRoot().applyCss();
            stage.getScene().getRoot().layout();
            assertTrue("后台追加应触发布局流式状态", message.isStreaming());
            LLMStreamingMessageView streaming = findNode(
                    stage.getScene().getRoot(), LLMStreamingMessageView.class);
            LLMMessageView richText = findNode(stage.getScene().getRoot(), LLMMessageView.class);
            assertTrue("流式视图应显示后台追加内容",
                    streaming.isVisible() && streaming.getRenderedAnswer().contains("chunk-49"));
            assertFalse("富文本视图应隐藏", richText.isVisible());
        });

        Thread finisher = new Thread(message::endStreaming, "llm-streaming-end-test");
        finisher.start();
        finisher.join(10_000L);
        assertFalse("endStreaming thread hung", finisher.isAlive());
        waitForRender();

        runFxAndWait(() -> {
            Stage stage = stageRef.get();
            stage.getScene().getRoot().applyCss();
            stage.getScene().getRoot().layout();
            assertFalse(message.isStreaming());
            LLMMessageView richText = findNode(stage.getScene().getRoot(), LLMMessageView.class);
            assertTrue("结束后切回富文本并包含全部片段", richText.isVisible()
                    && richText.getText().contains("chunk-0")
                    && richText.getText().contains("chunk-49"));
        });

        runFxAndWait(() -> stageRef.get().close());
    }

    /**
     * 单元格复用时，上一条流式消息的 Canvas 视图不得残留到普通消息上。
     */
    @Test
    public void reusedCellDoesNotLeakStreamingView() {
        startToolkit();
        runFxAndWait(() -> {
            LLMMessageCell cell = new LLMMessageCell(new SimpleBooleanProperty(true));
            LLMMessage streaming = LLMMessage.llm("streaming answer");
            streaming.beginStreaming();
            cell.updateItem(streaming, false);
            Node row = cell.getGraphic();
            assertNotNull("单元格未设置消息行", row);
            LLMStreamingMessageView streamingView = findNode(row, LLMStreamingMessageView.class);
            LLMMessageView richText = findNode(row, LLMMessageView.class);
            assertNotNull(streamingView);
            assertNotNull(richText);
            assertTrue("流式消息应显示 Canvas 视图", streamingView.isVisible());
            assertFalse("流式消息应隐藏富文本视图", richText.isVisible());

            LLMMessage normal = LLMMessage.llm("normal answer");
            cell.updateItem(normal, false);
            assertFalse("复用后 Canvas 视图不得残留", streamingView.isVisible());
            assertFalse("复用后 Canvas 视图不应参与布局", streamingView.isManaged());
            assertTrue("复用后富文本视图应显示新消息", richText.isVisible());
            assertTrue("富文本视图应渲染新消息内容：text=" + richText.getText(),
                    richText.getText().contains("normal answer"));
            assertFalse("上一条流式内容不得串入新消息",
                    richText.getText().contains("streaming answer"));
        });
    }

    /**
     * 流式内容增高后，同一次布局内必须完成贴底，底部不得先溢出视口再在下一帧弹回。
     */
    @Test
    public void streamingGrowthStaysPinnedWithinSameLayoutPass() {
        startToolkit();
        AtomicReference<Stage> stageRef = new AtomicReference<>();
        AtomicReference<LLMListView> listRef = new AtomicReference<>();
        AtomicReference<LLMMessage> messageRef = new AtomicReference<>();
        runFxAndWait(() -> {
            LLMListView listView = new LLMListView();
            for (int i = 0; i < 6; i++) {
                listView.addUserMessage("历史消息 " + i + "\nline 2\nline 3\nline 4");
            }
            LLMMessage message = listView.addAssistantMessage("");
            message.replaceMessage("初始行");
            message.beginStreaming();
            listRef.set(listView);
            messageRef.set(message);
            Stage stage = new Stage();
            stage.setScene(new Scene(new StackPane(listView), 620, 300));
            stage.show();
            stageRef.set(stage);
        });
        for (int i = 0; i < 4; i++) {
            waitForPulse();
        }
        runFxAndWait(() -> {
            Stage stage = stageRef.get();
            LLMListView listView = listRef.get();
            javafx.scene.Parent root = stage.getScene().getRoot();
            root.applyCss();
            root.layout();
            int lastIndex = listView.getItems().size() - 1;
            ListCell<?> cell = findMessageCell(root, lastIndex);
            LLMStreamingMessageView streaming = findNode(
                    cell.getGraphic(), LLMStreamingMessageView.class);
            assertNotNull("找不到流式视图", streaming);
            root.applyCss();
            root.layout();
            double beforeBottom = cell.localToScene(cell.getBoundsInLocal()).getMaxY();
            double viewportBottom = listView.localToScene(listView.getBoundsInLocal()).getMaxY();
            assertTrue("初始状态应已贴底：cellBottom=" + beforeBottom
                    + " viewportBottom=" + viewportBottom,
                    beforeBottom <= viewportBottom + 1);

            // 内容显著增高：模拟流式画布刷新 + 单元格高度变化触发的布局
            StringBuilder grown = new StringBuilder();
            for (int i = 0; i < 14; i++) {
                grown.append("新增的流式正文第 ").append(i + 1).append(" 行\n");
            }
            streaming.setContentNow(grown.toString(), java.util.List.of());
            listView.refreshMessageLayoutForFold((LLMMessageCell) cell);
            root.applyCss();
            root.layout();

            double grownBottom = cell.localToScene(cell.getBoundsInLocal()).getMaxY();
            double grownViewportBottom = listView.localToScene(
                    listView.getBoundsInLocal()).getMaxY();
            assertTrue("内容增高后必须在同一帧贴底，不得溢出视口：cellBottom=" + grownBottom
                            + " viewportBottom=" + grownViewportBottom,
                    grownBottom <= grownViewportBottom + 1);
        });
        runFxAndWait(() -> stageRef.get().close());
    }

    /**
     * 流式输出期间状态行/内容瞬时变矮时，画布高度必须保持历史最大值，
     * 否则底部贴底的列表会让上方已有文字下移一帧再弹回（肉眼即闪屏）。
     */
    @Test
    public void streamingHeightNeverShrinksWithinSameWidth() {
        startToolkit();
        runFxAndWait(() -> {
            LLMStreamingMessageView streaming = new LLMStreamingMessageView();
            streaming.setMaxWidth(360);
            streaming.measurementWidthProperty().set(360);
            StringBuilder tall = new StringBuilder();
            for (int i = 0; i < 12; i++) {
                tall.append("状态行 / 正文第 ").append(i + 1).append(" 行\n");
            }
            streaming.setContentNow(tall.toString(), java.util.List.of());
            double tallHeight = streaming.getLayoutHeight();
            assertTrue("初始内容应有明显高度", tallHeight > 80);
            streaming.setContentNow("仅剩一行", java.util.List.of());
            assertEquals("同一宽度下流式高度不得瞬间回落", tallHeight,
                    streaming.getLayoutHeight(), 0.01);
            assertEquals("Canvas 高度应保持历史最大值", tallHeight,
                    streaming.prefHeight(360), 0.01);
            // 宽度变化（滚动条显隐、窗口缩放）时允许按新宽度重新计算真实高度
            streaming.measurementWidthProperty().set(900);
            streaming.setContentNow("仅剩一行", java.util.List.of());
            assertTrue("宽度变化后应允许回落为真实高度",
                    streaming.getLayoutHeight() < tallHeight);
        });
    }

    /**
     * 占位消息切换到流式状态时不得先变成空白气泡塌陷：控制器会先调用 beginStreaming
     * 再清空占位文案，此处验证该顺序下气泡高度保持稳定。
     */
    @Test
    public void placeholderToStreamingKeepsBubbleHeight() {
        startToolkit();
        AtomicReference<Stage> stageRef = new AtomicReference<>();
        AtomicReference<LLMListView> listRef = new AtomicReference<>();
        AtomicReference<LLMMessage> messageRef = new AtomicReference<>();
        runFxAndWait(() -> {
            LLMListView listView = new LLMListView();
            listView.addUserMessage("请检查配置");
            LLMMessage message = listView.addAssistantMessage(
                    cn.oyzh.easyshell.util.ShellI18nHelper.thinkingPlaceholder());
            listRef.set(listView);
            messageRef.set(message);
            Stage stage = new Stage();
            stage.setScene(new Scene(new StackPane(listView), 620, 420));
            stage.show();
            stageRef.set(stage);
        });
        waitForRender();
        double[] before = new double[1];
        runFxAndWait(() -> {
            Stage stage = stageRef.get();
            javafx.scene.Parent root = stage.getScene().getRoot();
            root.applyCss();
            root.layout();
            ListCell<?> cell = findMessageCell(root, 1);
            before[0] = cell.getHeight();
            assertTrue("占位气泡应有正常高度：" + before[0], before[0] > 30);
            messageRef.get().beginStreaming();
            listRef.get().replaceMessage(messageRef.get(), "");
            root.applyCss();
            root.layout();
            ListCell<?> after = findMessageCell(root, 1);
            assertTrue("切换到流式占位状态后气泡不应塌陷：before=" + before[0]
                            + " after=" + after.getHeight(),
                    after.getHeight() >= before[0] - 4);
        });
        runFxAndWait(() -> stageRef.get().close());
    }

    /**
     * 内容不足一屏、滚动条隐藏时，VirtualFlow 的 max 仍是单元格数量；
     * 自动贴底逻辑不得据此把 value 写成 max（会驱动出越界 position，造成消息跳动）。
     */
    @Test
    public void hiddenScrollBarDoesNotFakeAutoScroll() {
        startToolkit();
        AtomicReference<Stage> stageRef = new AtomicReference<>();
        AtomicReference<LLMListView> listRef = new AtomicReference<>();
        AtomicReference<LLMMessage> messageRef = new AtomicReference<>();
        runFxAndWait(() -> {
            LLMListView listView = new LLMListView();
            listView.addUserMessage("短问题");
            LLMMessage message = listView.addAssistantMessage("");
            message.beginStreaming();
            listRef.set(listView);
            messageRef.set(message);
            Stage stage = new Stage();
            stage.setScene(new Scene(new StackPane(listView), 620, 700));
            stage.show();
            stageRef.set(stage);
        });
        waitForRender();
        runFxAndWait(() -> {
            LLMListView listView = listRef.get();
            listView.appendMessage(messageRef.get(), "短回答第一行\n\n短回答第二行");
        });
        waitForRender();
        runFxAndWait(() -> {
            LLMListView listView = listRef.get();
            LLMListViewSkin skin = (LLMListViewSkin) listView.getSkin();
            javafx.scene.control.ScrollBar bar = skin.getVerticalScrollBar();
            assertNotNull("找不到垂直滚动条", bar);
            assertFalse("内容未超过一屏时滚动条应隐藏", bar.isVisible());
            java.util.List<Double> writtenValues = new java.util.ArrayList<>();
            bar.valueProperty().addListener((observable, oldValue, newValue) ->
                    writtenValues.add(newValue.doubleValue()));
            listView.applyCss();
            listView.layout();
            assertTrue("隐藏滚动条阶段不得把 value 写成单元格数量：" + writtenValues,
                    writtenValues.stream().allMatch(value -> value <= 1.0 + 1.0e-6));
            assertEquals("布局后滚动条应保持在起点", 0.0, bar.getValue(), 1.0e-6);
        });
        runFxAndWait(() -> stageRef.get().close());
    }

    private static ListCell<?> findMessageCell(Node root, int index) {
        for (Node node : root.lookupAll(".llm-message-cell")) {
            if (node instanceof ListCell<?> cell && cell.getItem() != null && cell.getIndex() == index) {
                return cell;
            }
        }
        throw new AssertionError("找不到已绑定消息的单元格：index=" + index);
    }

    private static <T extends Node> T findNode(Node root, Class<T> type) {
        if (type.isInstance(root)) {
            return type.cast(root);
        }
        if (root instanceof javafx.scene.Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                T found = findNode(child, type);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void startToolkit() {
        try {
            Platform.startup(() -> Platform.setImplicitExit(false));
        } catch (IllegalStateException ignored) {
            // toolkit already running
        }
    }

    private static void waitForRender() {
        for (int i = 0; i < 4; i++) {
            waitForPulse();
        }
        try {
            Thread.sleep(200);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AssertionError(ex);
        }
        for (int i = 0; i < 3; i++) {
            waitForPulse();
        }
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
}
