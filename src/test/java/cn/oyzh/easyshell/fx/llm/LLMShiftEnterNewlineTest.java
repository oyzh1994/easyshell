package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.fx.editor.incubator.Editor;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;

/**
 * 验证输入框 Shift+Enter 换行。
 *
 * @author oyzh
 * @since 2026-12-20
 */
public class LLMShiftEnterNewlineTest {

    @Test
    public void shiftEnterInsertsNewlineAtCaretAndReplacesSelection() throws Exception {
        startToolkit();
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
            });
            runFxAndWait(() -> {
                LLMView view = viewRef.get();
                Editor input = view.getInputArea();
                input.replaceText(0, 0, "hello");
                input.positionCaret(5);

                KeyEvent shiftEnter = new KeyEvent(KeyEvent.KEY_PRESSED, "\r", "\r",
                        KeyCode.ENTER, true, false, false, false);
                input.fireEvent(shiftEnter);
                assertEquals("Shift+Enter 应在光标处插入换行", "hello\n", normalize(input.getText()));
                assertEquals("Shift+Enter 后文本应保留在输入框（未触发发送清空）", "hello\n", normalize(input.getText()));
                assertEquals("光标应在换行之后", input.getLength(), input.caretPosition());

                // 有选区时替换选区为换行
                input.replaceText(0, input.getLength(), "abcd");
                input.selectRange(1, 3);
                KeyEvent shiftEnterReplace = new KeyEvent(KeyEvent.KEY_PRESSED, "\r", "\r",
                        KeyCode.ENTER, true, false, false, false);
                input.fireEvent(shiftEnterReplace);
                assertEquals("a\nd", normalize(input.getText()));
            });
        } finally {
            Stage stage = stageRef.get();
            if (stage != null) {
                runFxAndWait(stage::close);
            }
        }
    }

    private static String normalize(String text) {
        return text == null ? null : text.replace("\r\n", "\n");
    }

    private static void startToolkit() {
        try {
            Platform.startup(() -> Platform.setImplicitExit(false));
        } catch (IllegalStateException ignored) {
        }
    }

    private static void runFxAndWait(Runnable task) throws Exception {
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
        if (!completed.await(10, TimeUnit.SECONDS)) {
            throw new AssertionError("JavaFX task timed out");
        }
        if (failure.get() != null) {
            throw new RuntimeException(failure.get());
        }
    }
}
