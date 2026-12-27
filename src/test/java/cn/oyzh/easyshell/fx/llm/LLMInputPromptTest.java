package cn.oyzh.easyshell.fx.llm;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.input.InputMethodEvent;
import javafx.scene.input.InputMethodHighlight;
import javafx.scene.input.InputMethodTextRun;
import javafx.stage.Stage;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 验证输入框占位提示在输入（含输入法组合）时立即消失，清空后恢复。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class LLMInputPromptTest {

    @Test
    public void placeholderHidesImmediatelyOnInputAndImeComposition() throws Exception {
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
                Label prompt = inputPrompt(view);
                assertTrue("初始为空时应显示占位提示", prompt.isVisible());

                // 普通输入：文本写入同一次同步更新中占位即消失
                view.getInputArea().replaceText(0, 0, "a");
                assertFalse("输入文字后占位提示应立即消失", prompt.isVisible());

                // 清空：占位提示恢复
                view.getInputArea().replaceText(0, view.getInputArea().getText().length(), "");
                assertTrue("清空输入后占位提示应恢复", prompt.isVisible());

                // 输入法组合中（尚未提交）：占位提示也应立即消失，不与组合文本重叠
                InputMethodTextRun run = new InputMethodTextRun("zhong", InputMethodHighlight.SELECTED_RAW);
                view.getInputArea().fireEvent(new InputMethodEvent(
                        InputMethodEvent.INPUT_METHOD_TEXT_CHANGED, List.of(run), "", 5));
                assertFalse("输入法组合输入时占位提示应立即消失", prompt.isVisible());
            });
        } finally {
            Stage stage = stageRef.get();
            if (stage != null) {
                runFxAndWait(stage::close);
            }
        }
    }

    private static Label inputPrompt(LLMView view) {
        try {
            Field field = LLMView.class.getDeclaredField("inputPrompt");
            field.setAccessible(true);
            return (Label) field.get(view);
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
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
