package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.easyshell.llm.model.LLMModelContextWindowUtil;
import cn.oyzh.easyshell.llm.model.LLMModelOutputTokenUtil;
import cn.oyzh.easyshell.llm.model.LLMCustomModel;
import cn.oyzh.easyshell.llm.model.LLMModelChoice;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Menu;
import javafx.scene.control.RadioMenuItem;
import javafx.stage.Stage;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 自定义模型输入/输出Token菜单绑定测试。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class LLMViewModelTokenMenuTest {

    /**
     * 自定义模型能力参数绑定且菜单只读
     */
    @Test
    public void customModelBindsInputAndOutputTokenMenusAsReadOnly() {
        startToolkit();
        AtomicReference<Stage> stageRef = new AtomicReference<>();
        AtomicReference<LLMView> viewRef = new AtomicReference<>();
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
                LLMCustomModel model = new LLMCustomModel();
                model.setUid("custom-uid");
                model.setName("Custom");
                model.setModelId("custom-model");
                model.setContextWindowTokens(128 * 1024);
                model.setMaxOutputTokens(16 * 1024);
                try {
                    Field updatingField = LLMView.class.getDeclaredField("updatingModels");
                    updatingField.setAccessible(true);
                    Field comboField = LLMView.class.getDeclaredField("modelComboBox");
                    comboField.setAccessible(true);
                    @SuppressWarnings("unchecked")
                    ComboBox<LLMModelChoice> combo =
                            (ComboBox<LLMModelChoice>) comboField.get(view);
                    boolean oldUpdating = updatingField.getBoolean(view);
                    updatingField.setBoolean(view, true);
                    try {
                        combo.getItems().setAll(LLMModelChoice.custom(model));
                        combo.setValue(LLMModelChoice.custom(model));
                    } finally {
                        updatingField.setBoolean(view, oldUpdating);
                    }
                } catch (Exception ex) {
                    throw new RuntimeException(ex);
                }

                assertEquals(16 * 1024, view.getLlmMaxOutputTokens());

                Menu outputMenu = this.buildMenu(view, "buildMaxOutputTokensMenu");
                assertEquals(LLMModelOutputTokenUtil.OPTIONS.size(),
                        outputMenu.getItems().size());
                assertTrue(outputMenu.getItems().stream()
                        .allMatch(item -> item instanceof RadioMenuItem radio
                                && radio.isDisable()));
                RadioMenuItem outputSelected = outputMenu.getItems().stream()
                        .map(RadioMenuItem.class::cast)
                        .filter(RadioMenuItem::isSelected)
                        .findFirst()
                        .orElse(null);
                assertNotNull(outputSelected);
                assertEquals("16K", outputSelected.getText());

                Menu inputMenu = this.buildMenu(view, "buildContextWindowMenu");
                assertEquals(LLMModelContextWindowUtil.OPTIONS.size(),
                        inputMenu.getItems().size());
                assertTrue(inputMenu.getItems().stream()
                        .allMatch(item -> item instanceof RadioMenuItem radio
                                && radio.isDisable()));
                assertTrue(inputMenu.getItems().stream()
                        .anyMatch(item -> "32K".equals(item.getText())));
                RadioMenuItem inputSelected = inputMenu.getItems().stream()
                        .map(RadioMenuItem.class::cast)
                        .filter(RadioMenuItem::isSelected)
                        .findFirst()
                        .orElse(null);
                assertNotNull(inputSelected);
                assertEquals("128K", inputSelected.getText());
            });
        } finally {
            Stage stage = stageRef.get();
            if (stage != null) {
                runFxAndWait(stage::close);
            }
        }
    }

    /**
     * 获取菜单
     *
     * @param view 视图
     * @param name 方法名
     * @return 菜单
     */
    private Menu buildMenu(LLMView view, String name) {
        try {
            Method method = LLMView.class.getDeclaredMethod(name);
            method.setAccessible(true);
            return (Menu) method.invoke(view);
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
