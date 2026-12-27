package cn.oyzh.easyshell.llm;

import cn.oyzh.easyshell.controller.llm.ShellLLMFileViewController;
import cn.oyzh.easyshell.fx.llm.LLMAttachmentToken;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * LLM 聊天文件查看器与附件标记测试。
 *
 * @author oyzh
 * @since 2026-12-13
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
     * 查看器控制器不得再引用已删除的工具栏字体条或 WebView/SVG 控件。
     * fontSize 是原版 shellFileView 自带的查看字号下拉，属于合法控件，不在禁止之列。
     */
    @Test
    public void viewerHasNoStaleControls() {
        for (Field field : ShellLLMFileViewController.class.getDeclaredFields()) {
            String name = field.getName();
            assertTrue("stale font bar: " + name, !"fontSizeBar".equals(name));
            assertTrue("stale webview/svg control: " + name,
                    !"svgView".equals(name) && !"svgBox".equals(name));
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

    /**
     * 坚决禁用 WebView：FXML 与控制器都不得出现 WebView/WebEngine 字样。
     * SVG 按原版 shellFileView 设计走文本视图查看。
     */
    @Test
    public void noWebViewAnywhere() throws Throwable {
        java.nio.file.Path fxml = java.nio.file.Paths.get("src", "main", "resources", "fxml", "llm", "shellLLMFileView.fxml");
        String content = java.nio.file.Files.readString(fxml, java.nio.charset.StandardCharsets.UTF_8);
        assertTrue("FXML must not use WebView", !content.contains("WebView"));
        assertTrue("FXML must not import javafx.scene.web", !content.contains("javafx.scene.web"));

        java.nio.file.Path controller = java.nio.file.Paths.get("src", "main", "java", "cn", "oyzh", "easyshell",
                "controller", "llm", "ShellLLMFileViewController.java");
        String code = java.nio.file.Files.readString(controller, java.nio.charset.StandardCharsets.UTF_8);
        assertTrue("controller must not use WebView", !code.contains("WebView"));
        assertTrue("controller must not use WebEngine", !code.contains("WebEngine"));
    }
}
