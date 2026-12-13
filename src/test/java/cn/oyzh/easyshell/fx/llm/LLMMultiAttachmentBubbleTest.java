package cn.oyzh.easyshell.fx.llm;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.junit.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 验证多个附件跟正文在同一个消息气泡里，且只有图片显示缩略图。
 */
public class LLMMultiAttachmentBubbleTest {

    /**
     * 在 FX 线程执行并等待完成。
     */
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

    /**
     * 启动 JavaFX 工具包。
     */
    private static void startToolkit() throws Exception {
        try {
            Platform.startup(() -> Platform.setImplicitExit(false));
        } catch (IllegalStateException ignored) {
            // toolkit already running
        }
    }

    @Test
    public void rendersAllAttachmentsInsideOneBubble() throws Exception {
        Path dir = Files.createTempDirectory("llm-multi-bubble-");
        Path image = dir.resolve("shot.png");
        Path text = dir.resolve("note.txt");
        ImageIO.write(new BufferedImage(32, 24, BufferedImage.TYPE_INT_RGB), "png", image.toFile());
        Files.writeString(text, "hello");

        startToolkit();
        AtomicReference<Stage> stageRef = new AtomicReference<>();
        AtomicReference<LLMView> viewRef = new AtomicReference<>();
        try {
            runFxAndWait(() -> {
                LLMView view = new LLMView();
                String display = LLMAttachmentToken.wrap("shot.png", 1)
                        + "看看"
                        + LLMAttachmentToken.wrap("note.txt", 2);
                view.addUserMessage("看看", List.of(image.toFile(), text.toFile()), display);
                Stage stage = new Stage();
                stage.setScene(new Scene(new StackPane(view), 900, 600));
                stage.show();
                viewRef.set(view);
                stageRef.set(stage);
            });
            runFxAndWait(() -> {
                viewRef.get().getScene().getRoot().applyCss();
                viewRef.get().applyCss();
                viewRef.get().layout();
            });

            AtomicReference<Set<Node>> chips = new AtomicReference<>();
            AtomicReference<Set<Node>> thumbs = new AtomicReference<>();
            AtomicReference<Node> userBubble = new AtomicReference<>();
            AtomicReference<Boolean> imageHasHover = new AtomicReference<>(false);
            AtomicReference<Boolean> inlineWithText = new AtomicReference<>(false);
            AtomicReference<java.util.List<String>> childOrder = new AtomicReference<>();
            runFxAndWait(() -> {
                LLMView view = viewRef.get();
                Set<Node> bubbles = view.lookupAll(".llm-bubble-user");
                assertEquals("应只有一个用户气泡", 1, bubbles.size());
                Node bubble = bubbles.iterator().next();
                userBubble.set(bubble);
                chips.set(bubble.lookupAll(".llm-bubble-attachment"));
                thumbs.set(bubble.lookupAll(".llm-bubble-attachment-thumb"));
                // 按行内流的实际子节点顺序记录，验证正文/附件没有被重排
                java.util.List<String> order = new java.util.ArrayList<>();
                Node bodyText = bubble.lookup(".llm-bubble-inline-text");
                if (bodyText != null && bodyText.getParent() instanceof javafx.scene.text.TextFlow flow) {
                    for (Node child : flow.getChildren()) {
                        if (child instanceof javafx.scene.text.Text textNode) {
                            order.add("T:" + textNode.getText());
                        } else if (child instanceof javafx.scene.control.Label label) {
                            order.add("L:" + label.getText());
                        }
                    }
                }
                childOrder.set(order);
                // 图片附件应注册悬停预览事件，而非直接显示缩略图
                for (Node node : chips.get()) {
                    if ((LLMAttachmentToken.ICON + "shot-1.png")
                            .equals(((javafx.scene.control.Label) node).getText())) {
                        imageHasHover.set(node.getOnMouseEntered() != null);
                        inlineWithText.set(bodyText != null
                                && node.getParent() instanceof javafx.scene.text.TextFlow
                                && node.getParent() == bodyText.getParent());
                    }
                }
            });

            assertEquals("两个附件都应在消息气泡内", 2, chips.get().size());
            assertEquals("消息气泡内不直接显示缩略图", 0, thumbs.get().size());
            assertTrue("图片附件应支持悬停预览", imageHasHover.get());
            assertTrue("附件文件名应与正文在同一行内流中", inlineWithText.get());
            assertEquals("正文与附件的原始顺序应保持不变",
                    List.of("L:" + LLMAttachmentToken.ICON + "shot-1.png", "T:看看",
                            "L:" + LLMAttachmentToken.ICON + "note-2.txt"), childOrder.get());
        } finally {
            Stage stage = stageRef.get();
            if (stage != null) {
                runFxAndWait(stage::close);
            }
            Files.deleteIfExists(image);
            Files.deleteIfExists(text);
            Files.deleteIfExists(dir);
        }
    }
}
