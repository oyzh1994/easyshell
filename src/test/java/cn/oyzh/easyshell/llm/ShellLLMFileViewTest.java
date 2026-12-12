package cn.oyzh.easyshell.llm;

import cn.oyzh.easyshell.controller.llm.ShellLLMFileViewController;
import cn.oyzh.easyshell.fx.llm.LLMAttachmentToken;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * LLM 聊天文件查看器与附件标记测试。
 */
public class ShellLLMFileViewTest {

    private static final String FXML = "/fxml/llm/shellLLMFileView.fxml";

    @BeforeClass
    public static void initToolkit() throws Throwable {
        try {
            Platform.startup(() -> {
            });
        } catch (IllegalStateException alreadyStarted) {
            // toolkit 已启动
        }
    }

    /**
     * 查看器 FXML 可被加载且绑定到专用控制器。
     */
    @Test
    public void fileViewFxmlLoads() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl(FXML);
                assertNotNull("node", result.getNode());
                assertEquals("controller", ShellLLMFileViewController.class,
                        result.getController().getClass());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("FXML load timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("FXML load failed", error.get());
        }
    }

    /**
     * 附件 token 的可见序号解析稳定，供查看器按文件名定位文件。
     */
    @Test
    public void attachmentTokenRoundTrip() {
        String token = LLMAttachmentToken.wrap("picked-1.svg", 2);
        var spans = LLMAttachmentToken.parse(token);
        assertEquals(1, spans.size());
        assertEquals("picked-1.svg", spans.getFirst().name());
        assertEquals(2, spans.getFirst().id());
        assertTrue(LLMAttachmentToken.isWellFormed(token));
        assertEquals("", LLMAttachmentToken.strip(token).trim());
    }
}
