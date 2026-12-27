package cn.oyzh.easyshell.fx.llm;

import javafx.application.Platform;
import javafx.scene.image.Image;
import org.junit.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * 附件缩略图工具测试：仅图片生成缩略图，且同一路径缓存复用。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class LLMAttachmentThumbnailTest {

    /**
     * 在 FX 线程执行并等待结果。
     */
    private static <T> T runFx(java.util.function.Supplier<T> supplier) throws Exception {
        if (Platform.isFxApplicationThread()) {
            return supplier.get();
        }
        AtomicReference<T> ref = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.startup(() -> Platform.setImplicitExit(false));
        } catch (IllegalStateException ignored) {
            // toolkit already running
        }
        Platform.runLater(() -> {
            try {
                ref.set(supplier.get());
            } finally {
                latch.countDown();
            }
        });
        if (!latch.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException("FX task timeout");
        }
        return ref.get();
    }

    @Test
    public void onlyImagesProduceThumbnailsAndAreCached() throws Exception {
        Path dir = Files.createTempDirectory("llm-thumb-test");
        Path imageFile = dir.resolve("shot.png");
        BufferedImage bufferedImage = new BufferedImage(640, 480, BufferedImage.TYPE_INT_RGB);
        ImageIO.write(bufferedImage, "png", imageFile.toFile());
        Path textFile = dir.resolve("note.txt");
        Files.writeString(textFile, "hello");
        File imageFileRef = imageFile.toFile();
        File textFileRef = textFile.toFile();

        assertTrue(LLMAttachmentThumbnail.isImage(imageFileRef));
        assertTrue(!LLMAttachmentThumbnail.isImage(textFileRef));

        Image thumb = runFx(() -> LLMAttachmentThumbnail.load(imageFileRef));
        assertNotNull("图片附件应生成缩略图", thumb);
        // 加载完整原图，显示尺寸交给 ImageView 等比控制，避免宽图被压成横条或裁切
        assertTrue("缩略图应保留原始宽度", thumb.getWidth() >= 640);
        assertTrue("缩略图应保留原始高度", thumb.getHeight() >= 480);
        assertNull("非图片附件不应生成缩略图", LLMAttachmentThumbnail.load(textFileRef));

        Image again = runFx(() -> LLMAttachmentThumbnail.load(imageFileRef));
        assertSame("同一路径应复用缓存的缩略图", thumb, again);

        Files.deleteIfExists(imageFile);
        Files.deleteIfExists(textFile);
        Files.deleteIfExists(dir);
    }
}
