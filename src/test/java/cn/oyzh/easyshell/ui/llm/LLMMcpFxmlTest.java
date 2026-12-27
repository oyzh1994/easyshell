package cn.oyzh.easyshell.ui.llm;

import cn.oyzh.easyshell.controller.llm.ShellLLMAddMcpServerController;
import cn.oyzh.easyshell.controller.llm.ShellChatController;
import cn.oyzh.easyshell.controller.llm.ShellLLMMcpServerListController;
import cn.oyzh.easyshell.controller.llm.ShellLLMMcpImportController;
import cn.oyzh.easyshell.controller.llm.ShellLLMUpdateMcpServerController;
import cn.oyzh.fx.plus.gui.svg.glyph.JSONSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.RefreshSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.llm.TestSVGGlyph;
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
 * LLMMcpFxmlTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-20
 */
public class LLMMcpFxmlTest {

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
     * 执行mcpPages加载ExpectedControllers处理
     *
     * @throws Throwable 异常
     */
    @Test
    public void mcpPagesLoadWithExpectedControllers() throws Throwable {
        assertFxml("/fxml/llm/shellChat.fxml", ShellChatController.class);
        assertFxml("/fxml/llm/shellLLMMcpServerList.fxml", ShellLLMMcpServerListController.class);
        assertFxml("/fxml/llm/shellLLMMcpImport.fxml", ShellLLMMcpImportController.class);
        assertFxml("/fxml/llm/shellLLMAddMcpServer.fxml", ShellLLMAddMcpServerController.class);
        assertFxml("/fxml/llm/shellLLMUpdateMcpServer.fxml", ShellLLMUpdateMcpServerController.class);
    }

    /**
     * 执行mcp列表UsesRequestedTestJSONGlyphs处理
     *
     * @throws Throwable 异常
     */
    @Test
    public void mcpListUsesRequestedTestAndJsonGlyphs() throws Throwable {
        Throwable[] error = new Throwable[1];
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/fxml/llm/shellLLMMcpServerList.fxml");
                Parent root = (Parent) result.getNode();
                assertNotNull(findNode(root, TestSVGGlyph.class));
                assertNotNull(findNode(root, JSONSVGGlyph.class));
                assertNotNull(findNode(root, RefreshSVGGlyph.class));
            } catch (Throwable ex) {
                error[0] = ex;
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(20, TimeUnit.SECONDS));
        if (error[0] != null) {
            throw new AssertionError("MCP icon UI verification failed", error[0]);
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
