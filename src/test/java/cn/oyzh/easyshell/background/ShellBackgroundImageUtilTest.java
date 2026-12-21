package cn.oyzh.easyshell.background;

import org.junit.Test;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 主窗口背景图片工具测试
 *
 * @author oyzh
 * @since 2026-12-21
 */
public class ShellBackgroundImageUtilTest {

    /**
     * 按文件名排序并过滤非图片文件
     *
     * @throws Exception 异常
     */
    @Test
    public void listImagesSortsByNameAndFiltersNonImages() throws Exception {
        Path dir = Files.createTempDirectory("shell-background-util-");
        try {
            Files.writeString(dir.resolve("c.png"), "image");
            Files.writeString(dir.resolve("a.jpg"), "image");
            Files.writeString(dir.resolve("b.jpeg"), "image");
            Files.writeString(dir.resolve("readme.txt"), "text");
            Files.createDirectory(dir.resolve("sub.png"));

            List<File> images = ShellBackgroundImageUtil.listImages(dir.toFile());
            assertEquals(3, images.size());
            assertEquals("a.jpg", images.get(0).getName());
            assertEquals("b.jpeg", images.get(1).getName());
            assertEquals("c.png", images.get(2).getName());
            assertTrue(ShellBackgroundImageUtil.hasImages(dir.toFile()));
        } finally {
            deleteRecursively(dir.toFile());
        }
    }

    /**
     * 下一张图片到结尾后从头开始，并自动跳过已删除图片
     *
     * @throws Exception 异常
     */
    @Test
    public void nextImageWrapsAroundAndSkipsDeletedImages() throws Exception {
        Path dir = Files.createTempDirectory("shell-background-next-");
        try {
            File a = Files.writeString(dir.resolve("a.png"), "image").toFile();
            File b = Files.writeString(dir.resolve("b.png"), "image").toFile();
            File c = Files.writeString(dir.resolve("c.png"), "image").toFile();
            List<File> images = ShellBackgroundImageUtil.listImages(dir.toFile());

            assertEquals(b, ShellBackgroundImageUtil.nextImage(images, a));
            assertEquals(a, ShellBackgroundImageUtil.nextImage(images, c));

            // 删除 a 后，从 b 的下一张应直接跳过 a 回到 c
            Files.delete(a.toPath());
            images = ShellBackgroundImageUtil.listImages(dir.toFile());
            assertEquals(2, images.size());
            assertNull(ShellBackgroundImageUtil.findImage(images, a.getAbsolutePath()));
            assertEquals(c, ShellBackgroundImageUtil.nextImage(images, b));

            // 当前图片已删除时，回退到目录中第一张可用图片
            File resolved = ShellBackgroundImageUtil.resolveImage(dir.toFile(), a.getAbsolutePath());
            assertEquals(b, resolved);

            // 仅剩一张图片时不轮播
            Files.delete(c.toPath());
            assertNull(ShellBackgroundImageUtil.nextImage(dir.toFile(), b.getAbsolutePath()));
            assertTrue(ShellBackgroundImageUtil.hasImages(dir.toFile()));
            Files.delete(b.toPath());
            assertFalse(ShellBackgroundImageUtil.hasImages(dir.toFile()));
        } finally {
            deleteRecursively(dir.toFile());
        }
    }

    /**
     * 轮播间隔规范化
     */
    @Test
    public void normalizeCarouselIntervalClampsToRange() {
        assertEquals(300, ShellBackgroundImageUtil.normalizeCarouselInterval(null));
        assertEquals(30, ShellBackgroundImageUtil.normalizeCarouselInterval(1));
        assertEquals(30, ShellBackgroundImageUtil.normalizeCarouselInterval(30));
        assertEquals(300, ShellBackgroundImageUtil.normalizeCarouselInterval(300));
        assertEquals(86400, ShellBackgroundImageUtil.normalizeCarouselInterval(86400));
        assertEquals(86400, ShellBackgroundImageUtil.normalizeCarouselInterval(100000));
    }

    /**
     * 递归删除测试目录
     *
     * @param file 文件或目录
     */
    private static void deleteRecursively(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteRecursively(child);
            }
        }
        file.delete();
    }
}
