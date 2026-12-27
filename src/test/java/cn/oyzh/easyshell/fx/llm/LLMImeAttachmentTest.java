package cn.oyzh.easyshell.fx.llm;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.input.InputMethodEvent;
import javafx.scene.input.InputMethodHighlight;
import javafx.scene.input.InputMethodTextRun;
import javafx.stage.Stage;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 验证输入法（IME）在附件后输入文字时不会破坏附件结构、也不会因回滚打断皮肤 IME 状态。
 * 复现场景：连续插入两个同名附件后，用输入法组合输入一段文字。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class LLMImeAttachmentTest {

    private static void startToolkit() throws Exception {
        try {
            Platform.startup(() -> Platform.setImplicitExit(false));
        } catch (IllegalStateException ignored) {
            // toolkit already running
        }
    }

    private static void runFxAndWait(Runnable task) throws Exception {
        if (Platform.isFxApplicationThread()) {
            task.run();
            return;
        }
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                task.run();
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                latch.countDown();
            }
        });
        if (!latch.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException("FX task timeout");
        }
        if (error.get() != null) {
            throw new AssertionError(error.get());
        }
    }

    /** 模拟一次输入法组合：先 composed 拼音，再 committed 目标文字 */
    private static void fireIme(LLMView view, String composed, String committed) {
        InputMethodTextRun run = new InputMethodTextRun(
                composed, InputMethodHighlight.SELECTED_RAW);
        InputMethodEvent composedEvent = new InputMethodEvent(
                InputMethodEvent.INPUT_METHOD_TEXT_CHANGED, List.of(run), "", composed.length());
        InputMethodEvent committedEvent = new InputMethodEvent(
                InputMethodEvent.INPUT_METHOD_TEXT_CHANGED, List.of(),
                committed, committed.length());
        view.getInputArea().fireEvent(composedEvent);
        view.getInputArea().fireEvent(committedEvent);
    }

    @Test
    public void imeInputAfterTwoAttachmentsKeepsTokensWellFormed() throws Exception {
        startToolkit();
        Path first = Files.createTempFile("llm-ime-", "-a.txt");
        Path second = Files.createTempFile("llm-ime-", "-b.txt");
        Files.writeString(first, "a");
        Files.writeString(second, "b");

        AtomicReference<Stage> stageRef = new AtomicReference<>();
        AtomicReference<LLMView> viewRef = new AtomicReference<>();
        AtomicReference<Throwable> imeError = new AtomicReference<>();
        try {
            runFxAndWait(() -> {
                LLMView view = new LLMView();
                Stage stage = new Stage();
                stage.setScene(new Scene(view, 700, 500));
                stage.show();
                view.applyCss();
                view.layout();
                stageRef.set(stage);
                viewRef.set(view);
                view.addSelectedFiles(List.of(first.toFile(), second.toFile()));
            });

            runFxAndWait(() -> {
                LLMView view = viewRef.get();
                String text = view.getInputArea().getText();
                assertEquals("应插入两个附件", 2, LLMAttachmentToken.parse(text).size());
                assertTrue("插入后结构完整", LLMAttachmentToken.isWellFormed(text));
            });

            // 在两个附件之后，模拟多轮输入法组合输入中文（贴近真实连续打字）
            runFxAndWait(() -> {
                LLMView view = viewRef.get();
                try {
                    fireIme(view, "zhongwen", "中文");
                    fireIme(view, "shuru", "输入");
                    fireIme(view, "ceshi", "测试");
                } catch (Throwable ex) {
                    imeError.set(ex);
                }
            });

            if (imeError.get() != null) {
                throw new AssertionError("IME 输入触发异常", imeError.get());
            }

            runFxAndWait(() -> {
                LLMView view = viewRef.get();
                String text = view.getInputArea().getText();
                assertTrue("IME 输入后附件结构应保持完整",
                        LLMAttachmentToken.isWellFormed(text));
                assertEquals("IME 输入后两个附件仍在",
                        2, LLMAttachmentToken.parse(text).size());
                assertTrue("IME 提交文字应写入正文", text.contains("中文输入测试"));
            });
        } finally {
            Stage stage = stageRef.get();
            if (stage != null) {
                runFxAndWait(stage::close);
            }
            Files.deleteIfExists(first);
            Files.deleteIfExists(second);
        }
    }
}
