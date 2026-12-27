package cn.oyzh.easyshell.ui.llm;

import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import javafx.scene.Parent;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * LLMManagementSearchFxmlTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-21
 */
public class LLMManagementSearchFxmlTest {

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
     * 执行allManagementListsExposeClearableSearchFields处理
     *
     * @throws Exception 异常
     */
    @Test
    public void allManagementListsExposeClearableSearchFields() throws Exception {
        for (String resource : List.of(
                "/fxml/llm/shellLLMSessionList.fxml",
                "/fxml/llm/shellLLMMcpServerList.fxml",
                "/fxml/llm/shellLLMSkillList.fxml",
                "/fxml/llm/shellLLMProviderList.fxml",
                "/fxml/llm/shellLLMPromptList.fxml")) {
            assertSearchField(resource);
        }
    }

    /**
     * 断言Search字段
     *
     * @param resource 参数
     * @throws Exception 异常
     */
    private static void assertSearchField(String resource) throws Exception {
        Throwable[] error = new Throwable[1];
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl(resource);
                Parent root = (Parent) result.getNode();
                assertNotNull(resource, root.lookup("#searchField"));
                assertTrue(root.lookup("#searchField") instanceof ClearableTextField);
            } catch (Throwable ex) {
                error[0] = ex;
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(20, TimeUnit.SECONDS));
        if (error[0] != null) {
            throw new AssertionError("Search field verification failed: " + resource, error[0]);
        }
    }
}
