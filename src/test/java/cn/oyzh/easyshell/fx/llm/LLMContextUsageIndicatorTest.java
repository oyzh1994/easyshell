package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.easyshell.llm.model.LLMModelContextWindowUtil;
import cn.oyzh.easyshell.llm.token.LLMTokenUsageStats;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * LLMContextUsageIndicatorTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-21
 */
public class LLMContextUsageIndicatorTest {

    /**
     * 执行showsCircular比率Actual上下文Details处理
     */
    @Test
    public void showsCircularRatioAndActualContextDetails() {
        startToolkit();
        AtomicReference<LLMContextUsageIndicator> indicatorRef = new AtomicReference<>();
        runFxAndWait(() -> {
            LLMContextUsageIndicator indicator = new LLMContextUsageIndicator();
            indicator.update(new LLMTokenUsageStats(
                            13_107, 1_024, 14_131,
                            26_214, 2_048, 28_262,
                            true, 4_000),
                    new LLMModelContextWindowUtil.ContextWindow(128 * 1024, false));
            indicatorRef.set(indicator);
        });
        runFxAndWait(() -> {
            LLMContextUsageIndicator indicator = indicatorRef.get();
            assertEquals(0.1, indicator.ratio(), 0.001);
            String tooltip = indicator.tooltipText();
            assertTrue(tooltip.contains("10%"));
            assertTrue(tooltip.contains("12.8K"));
            assertTrue(tooltip.contains("128K"));
            assertTrue(tooltip.contains("13.8K"));
            assertTrue(tooltip.contains("27.6K"));
            assertTrue(tooltip.contains("00:04"));
        });
    }

    /**
     * 执行reportsUnknownInsteadFabricating容量处理
     */
    @Test
    public void reportsUnknownInsteadOfFabricatingCapacity() {
        startToolkit();
        AtomicReference<LLMContextUsageIndicator> indicatorRef = new AtomicReference<>();
        runFxAndWait(() -> {
            LLMContextUsageIndicator indicator = new LLMContextUsageIndicator();
            indicator.update(new LLMTokenUsageStats(
                            8_000, 1_000, 9_000,
                            8_000, 1_000, 9_000,
                            true, 2_000),
                    LLMModelContextWindowUtil.ContextWindow.UNKNOWN);
            indicatorRef.set(indicator);
        });
        runFxAndWait(() -> {
            LLMContextUsageIndicator indicator = indicatorRef.get();
            assertEquals(-1, indicator.ratio(), 0.001);
            assertTrue(indicator.tooltipText().contains("7.8K"));
            assertFalse(indicator.tooltipText().contains("%"));
        });
    }

    /**
     * 执行compactToolbarKeeps上下文Ring位置Fixed大小处理
     *
     * @throws Exception 异常
     */
    @Test
    public void compactToolbarKeepsContextRingAtFixedSize() throws Exception {
        startToolkit();
        AtomicReference<Stage> stageRef = new AtomicReference<>();
        AtomicReference<LLMView> viewRef = new AtomicReference<>();
        AtomicReference<Double> sessionWidth = new AtomicReference<>();
        AtomicReference<Double> modelWidth = new AtomicReference<>();
        Path attachment = Files.createTempFile(
                "llm-context-attachment-", "-a-very-long-diagnostic-log-name.txt");
        Files.writeString(attachment, "context attachment");
        runFxAndWait(() -> {
            LLMView view = new LLMView();
            Stage stage = new Stage();
            stage.setScene(new Scene(view, 520, 560));
            stage.show();
            view.applyCss();
            view.layout();
            stageRef.set(stage);
            viewRef.set(view);
        });
        try {
            runFxAndWait(() -> {
                LLMView view = viewRef.get();
                LLMContextUsageIndicator indicator = view.getContextUsageIndicator();
                assertTrue(indicator.getWidth() >= 28);
                assertTrue(indicator.getParent().getLayoutBounds().getWidth() >= 36);
                assertEquals(LLMModelContextWindowUtil.DEFAULT_TOKENS,
                        view.getModelCapability().getContextWindowTokens());
                // 会话/模型下拉框保持设计宽度（SELECTOR_WIDTH=180），留少量测量余量
                assertTrue(view.getSessionTabComboBox().getWidth() >= 175);
                assertTrue(view.getModelComboBox().getWidth() >= 175);
                sessionWidth.set(view.getSessionTabComboBox().getWidth());
                modelWidth.set(view.getModelComboBox().getWidth());
                view.setSelectedFile(attachment.toFile());
                assertEquals(1, view.getSelectedFiles().size());
            });
            runFxAndWait(() -> {
                LLMView view = viewRef.get();
                view.applyCss();
                view.layout();
                LLMContextUsageIndicator indicator = view.getContextUsageIndicator();
                assertTrue(indicator.isVisible());
                assertTrue(indicator.getWidth() >= 28);
                assertTrue(indicator.getParent().getLayoutBounds().getWidth() >= 36);
                assertTrue(view.getSessionTabComboBox().getWidth()
                        >= sessionWidth.get() - 0.5);
                assertTrue(view.getModelComboBox().getWidth()
                        >= modelWidth.get() - 0.5);
                // 附件作为文本标记插入编辑器，与正文一起混排，无独立 chip 控件
                String inputText = view.getInputArea().getText();
                assertEquals(LLMAttachmentToken.wrap(attachment.getFileName().toString(),
                                LLMAttachmentToken.parse(inputText).getFirst().id()),
                        inputText.trim());
                assertEquals(1, LLMAttachmentToken.parse(inputText).size());
                assertEquals(attachment.getFileName().toString(),
                        LLMAttachmentToken.parse(inputText).getFirst().name());
                assertEquals(0, view.lookupAll(".llm-attachment-chip").size());
            });
        } finally {
            runFxAndWait(stageRef.get()::close);
            Files.deleteIfExists(attachment);
        }
    }

    /**
     * 执行zeroUsageDoesNotRenderAsCompressedDot处理
     */
    @Test
    public void zeroUsageDoesNotRenderAsCompressedDot() {
        startToolkit();
        AtomicReference<LLMContextUsageIndicator> indicatorRef = new AtomicReference<>();
        runFxAndWait(() -> {
            LLMContextUsageIndicator indicator = new LLMContextUsageIndicator();
            indicator.update(new LLMTokenUsageStats(
                            0, 0, 0,
                            0, 0, 0,
                            true, 1_000),
                    new LLMModelContextWindowUtil.ContextWindow(
                            LLMModelContextWindowUtil.DEFAULT_TOKENS, false));
            indicatorRef.set(indicator);
        });
        runFxAndWait(() -> {
            LLMContextUsageIndicator indicator = indicatorRef.get();
            assertEquals(0, indicator.ratio(), 0.001);
            assertTrue("progress arc must be hidden below 1%", !indicator.isProgressVisible());
        });
    }

    /**
     * 执行usageBelowOnePercentStillShows小型ProgressDot处理
     */
    @Test
    public void usageBelowOnePercentStillShowsSmallProgressDot() {
        startToolkit();
        AtomicReference<LLMContextUsageIndicator> indicatorRef = new AtomicReference<>();
        runFxAndWait(() -> {
            LLMContextUsageIndicator indicator = new LLMContextUsageIndicator();
            indicator.update(new LLMTokenUsageStats(
                            100, 20, 120,
                            100, 20, 120,
                            true, 1_000),
                    new LLMModelContextWindowUtil.ContextWindow(
                            LLMModelContextWindowUtil.DEFAULT_TOKENS, false));
            indicatorRef.set(indicator);
        });
        runFxAndWait(() -> {
            LLMContextUsageIndicator indicator = indicatorRef.get();
            assertTrue(indicator.ratio() > 0);
            assertTrue(indicator.ratio() < 0.01);
            assertTrue(indicator.isProgressVisible());
            assertTrue(indicator.tooltipText().contains("256K"));
        });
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
     * 运行FxWait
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
