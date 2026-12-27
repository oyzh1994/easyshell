package cn.oyzh.easyshell.fx.llm;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/**
 * 验证编辑器内附件标记的原子化保护：光标不进入附件内部、退格整块删除、结构损坏回滚。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class LLMAttachmentAtomicTest {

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

    private static void fireKey(LLMView view, KeyCode code) {
        view.getInputArea().fireEvent(new KeyEvent(
                KeyEvent.KEY_PRESSED, "", "", code,
                false, false, false, false));
    }

    @Test
    public void caretCannotEnterAttachmentAndBackspaceDeletesWholeToken() throws Exception {
        startToolkit();
        Path attachment = Files.createTempFile("llm-atomic-", "-note.txt");
        Files.writeString(attachment, "hello");

        AtomicReference<Stage> stageRef = new AtomicReference<>();
        AtomicReference<LLMView> viewRef = new AtomicReference<>();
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
                view.setSelectedFile(attachment.toFile());
            });

            runFxAndWait(() -> {
                LLMView view = viewRef.get();
                String text = view.getInputArea().getText();
                List<LLMAttachmentToken.Span> spans = LLMAttachmentToken.parse(text);
                assertEquals("应有一个附件标记", 1, spans.size());
                assertEquals(1, view.getSelectedFiles().size());

                LLMAttachmentToken.Span span = spans.get(0);
                assertTrue("粘贴生成的附件应带独立序号", span.id() > 0);
                assertEquals("粘贴前后都不应自动追加空格",
                        LLMAttachmentToken.wrap(attachment.getFileName().toString(), span.id()), text);

                // 光标试图落入附件文件名内部，应被推到最近边界
                view.getInputArea().positionCaret(span.start() + 2);
                int guarded = view.getInputArea().caretPosition();
                assertTrue("光标不得停留在附件内部",
                        guarded == span.start() || guarded == span.end());

                // 左方向键应从附件尾部一次跨到附件最前面，而不是被附件挡住
                view.getInputArea().positionCaret(span.end());
                fireKey(view, KeyCode.LEFT);
                assertEquals("左键应跨到附件最前面", span.start(),
                        view.getInputArea().caretPosition());
                fireKey(view, KeyCode.LEFT);
                assertEquals("再按左键才离开附件", Math.max(0, span.start() - 1),
                        view.getInputArea().caretPosition());
                fireKey(view, KeyCode.RIGHT);
                assertEquals("右键应从附件最前面跨到附件后面", span.end(),
                        view.getInputArea().caretPosition());

                // 退格受理由附件整块删除：将光标放到附件之后触发
                view.getInputArea().positionCaret(span.end());
                view.getInputArea().fireEvent(new KeyEvent(
                        KeyEvent.KEY_PRESSED, "", "", KeyCode.BACK_SPACE,
                        false, false, false, false));
                assertTrue("退格后附件标记应被整块移除",
                        LLMAttachmentToken.parse(view.getInputArea().getText()).isEmpty());
                assertTrue("附件标记移除后待发送附件应清空",
                        view.getSelectedFiles().isEmpty());
            });
        } finally {
            Stage stage = stageRef.get();
            if (stage != null) {
                runFxAndWait(stage::close);
            }
            Files.deleteIfExists(attachment);
        }
    }

    @Test
    public void duplicatePastesKeepSeparateAttachmentsWithoutPadding() throws Exception {
        startToolkit();
        Path attachment = Files.createTempFile("llm-duplicate-", "-note.txt");
        Files.writeString(attachment, "hello");

        AtomicReference<Stage> stageRef = new AtomicReference<>();
        AtomicReference<LLMView> viewRef = new AtomicReference<>();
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

                view.getInputArea().replaceText(0, 0, "正文");
                view.getInputArea().positionCaret(2);
                view.addSelectedFiles(List.of(attachment.toFile(), attachment.toFile()));
            });

            runFxAndWait(() -> {
                LLMView view = viewRef.get();
                String text = view.getInputArea().getText();
                List<LLMAttachmentToken.Span> spans = LLMAttachmentToken.parse(text);
                assertEquals("同一文件粘贴两次应保留两个附件", 2, spans.size());
                assertNotEquals("两次粘贴必须使用不同序号", spans.get(0).id(), spans.get(1).id());
                assertEquals("正文和附件之间不应自动补空格", "正文",
                        text.substring(0, text.indexOf(LLMAttachmentToken.START)));
                assertFalse("最后一个附件后面不应自动补空格", text.endsWith(" "));
                assertEquals("待发送附件应保留两个", 2, view.getSelectedFiles().size());
            });
        } finally {
            Stage stage = stageRef.get();
            if (stage != null) {
                runFxAndWait(stage::close);
            }
            Files.deleteIfExists(attachment);
        }
    }

    @Test
    public void malformedTokenTextIsRejectedByStructureCheck() throws Exception {
        startToolkit();
        String S = LLMAttachmentToken.START;
        String E = LLMAttachmentToken.END;
        assertFalse("落单边界不是完整附件", LLMAttachmentToken.isWellFormed(S + "broken"));
        assertFalse("嵌套边界不是完整附件", LLMAttachmentToken.isWellFormed(S + "a" + S + "b" + E));
        assertTrue("完整附件结构合法", LLMAttachmentToken.isWellFormed("正文 " + S + "ok.png" + E));
    }
}
