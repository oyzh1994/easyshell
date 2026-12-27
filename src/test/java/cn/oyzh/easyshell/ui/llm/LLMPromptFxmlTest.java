package cn.oyzh.easyshell.ui.llm;

import cn.oyzh.easyshell.controller.llm.ShellChatController;
import cn.oyzh.easyshell.controller.llm.ShellLLMAddPromptController;
import cn.oyzh.easyshell.controller.llm.ShellLLMPromptListController;
import cn.oyzh.easyshell.controller.llm.ShellLLMUpdatePromptController;
import cn.oyzh.fx.editor.incubator.control.MarkdownEditor;
import cn.oyzh.fx.plus.gui.svg.glyph.llm.PromptSVGGlyph;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * LLMPromptFxmlTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-21
 */
public class LLMPromptFxmlTest {

    /**
     * 启动JavaFx
     *
     * @throws Exception 异常
     */
    @BeforeClass
    public static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(() -> {
                Platform.setImplicitExit(false);
                startup.countDown();
            });
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue(startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 执行promptPages加载ExpectedControllers处理
     *
     * @throws Throwable 异常
     */
    @Test
    public void promptPagesLoadWithExpectedControllers() throws Throwable {
        assertFxml("/fxml/llm/shellChat.fxml", ShellChatController.class);
        assertFxml("/fxml/llm/shellLLMPromptList.fxml", ShellLLMPromptListController.class);
        assertFxml("/fxml/llm/shellLLMAddPrompt.fxml", ShellLLMAddPromptController.class);
        assertFxml("/fxml/llm/shellLLMUpdatePrompt.fxml", ShellLLMUpdatePromptController.class);
    }

    /**
     * 执行chatUsesPromptGlyphPromptEditorsUseMarkdown处理
     *
     * @throws Throwable 异常
     */
    @Test
    public void chatUsesPromptGlyphAndPromptEditorsUseMarkdown() throws Throwable {
        Throwable[] error = new Throwable[1];
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult chat = FXMLLoaderExt.loadFromUrl("/fxml/llm/shellChat.fxml");
                assertNotNull(findNode((Parent) chat.getNode(), PromptSVGGlyph.class));
                FXMLResult add = FXMLLoaderExt.loadFromUrl("/fxml/llm/shellLLMAddPrompt.fxml");
                assertNotNull(findNode((Parent) add.getNode(), MarkdownEditor.class));
                FXMLResult update = FXMLLoaderExt.loadFromUrl("/fxml/llm/shellLLMUpdatePrompt.fxml");
                assertNotNull(findNode((Parent) update.getNode(), MarkdownEditor.class));
            } catch (Throwable ex) {
                error[0] = ex;
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(20, TimeUnit.SECONDS));
        if (error[0] != null) {
            throw new AssertionError("Prompt UI verification failed", error[0]);
        }
    }

    /**
     * 断言Fxml
     *
     * @param resource 参数
     * @param controllerType controller类型
     * @throws Throwable 异常
     */
    private static void assertFxml(String resource, Class<?> controllerType) throws Throwable {
        Throwable[] error = new Throwable[1];
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl(resource);
                assertNotNull(result.getNode());
                assertTrue(controllerType.isInstance(result.getController()));
            } catch (Throwable ex) {
                error[0] = ex;
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(20, TimeUnit.SECONDS));
        if (error[0] != null) {
            throw new AssertionError("FXML load failed: " + resource, error[0]);
        }
    }

    /**
     * 查找节点
     *
     * @param <T> 泛型类型
     * @param parent 父级
     * @param type 类型
     * @return 处理结果
     */
    private static <T extends Node> T findNode(Parent parent, Class<T> type) {
        for (Node child : parent.getChildrenUnmodifiable()) {
            if (type.isInstance(child)) {
                return type.cast(child);
            }
            if (child instanceof Parent childParent) {
                T result = findNode(childParent, type);
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }
}
