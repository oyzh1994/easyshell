package cn.oyzh.easyshell.llm.session;

import cn.oyzh.easyshell.fx.llm.LLMSessionConnectFilterTextField;
import cn.oyzh.fx.plus.controller.ControllerFactory;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.fxml.JavaFXBuilderFactory;
import javafx.scene.Parent;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.URL;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * LLM会话历史页面加载测试
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class LLMSessionListFxmlTest {

    /**
     * 启动JavaFX工具包
     *
     * @throws Exception 异常
     */
    @BeforeClass
    public static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 会话历史页面应正常加载并包含连接筛选控件
     *
     * @throws Throwable 异常
     */
    @Test
    public void loadsSessionListWithConnectFilter() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLLoader loader = new FXMLLoader();
                loader.setBuilderFactory(new JavaFXBuilderFactory());
                loader.setControllerFactory(new ControllerFactory());
                loader.setResources(I18nResourceBundle.INSTANCE);
                URL url = this.getClass().getResource("/fxml/llm/shellLLMSessionList.fxml");
                loader.setLocation(url);
                Parent root = loader.load();
                assertNotNull(root);
                assertNotNull(loader.getController());
                LLMSessionConnectFilterTextField filterField =
                        (LLMSessionConnectFilterTextField) root.lookup("#connectFilterField");
                assertNotNull(filterField);
                assertNotNull(root.lookup("#searchField"));
                assertNotNull(root.lookup("#sessionTableView"));
                assertFalse(filterField.isUnselectedSelected());
                assertNull(filterField.getSelectedConnect());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("FXML load timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
    }
}
