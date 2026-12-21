package cn.oyzh.easyshell.domain;

import org.junit.Test;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 主窗口背景图片设置测试
 *
 * @author oyzh
 * @since 2026-11-10
 */
public class ShellSettingWindowBackgroundTest {

    /**
     * 将defaults转换为SeventyFivePercentOpacity
     */
    @Test
    public void defaultsToSeventyFivePercentOpacity() {
        ShellSetting setting = new ShellSetting();
        assertEquals(75, setting.getWindowBackgroundOpacity());
        assertFalse(setting.isEnableBackgroundImage());
    }

    /**
     * 执行blank图片IsInvalid处理
     */
    @Test
    public void blankImageIsInvalid() {
        ShellSetting setting = new ShellSetting();
        assertTrue(setting.isWindowBackgroundImageInvalid());

        setting.setWindowBackgroundImage("   ");
        assertTrue(setting.isWindowBackgroundImageInvalid());
        assertEquals("   ", setting.getWindowBackgroundImageUrl());
    }

    /**
     * 执行remote图片IsAcceptedAsIs处理
     */
    @Test
    public void remoteImageIsAcceptedAsIs() {
        ShellSetting setting = new ShellSetting();
        setting.setWindowBackgroundImage("https://example.com/background.png");

        assertFalse(setting.isWindowBackgroundImageInvalid());
        assertEquals("https://example.com/background.png", setting.getWindowBackgroundImageUrl());
    }

    /**
     * 将local图片IsConverted转换为文件URL
     *
     * @throws Exception 异常
     */
    @Test
    public void localImageIsConvertedToFileUrl() throws Exception {
        File file = File.createTempFile("fx-shell-background", ".png");
        file.deleteOnExit();
        ShellSetting setting = new ShellSetting();
        setting.setWindowBackgroundImage(file.getAbsolutePath());

        assertFalse(setting.isWindowBackgroundImageInvalid());
        assertTrue(setting.getWindowBackgroundImageUrl().startsWith("file:"));
    }

    /**
     * 执行missingLocal图片IsInvalid处理
     */
    @Test
    public void missingLocalImageIsInvalid() {
        ShellSetting setting = new ShellSetting();
        setting.setWindowBackgroundImage("/path/to/not/exist/background.png");

        assertTrue(setting.isWindowBackgroundImageInvalid());
    }

    /**
     * 复制Keeps窗口BackgroundSettings
     */
    @Test
    public void copyKeepsWindowBackgroundSettings() {
        ShellSetting source = new ShellSetting();
        source.setWindowBackgroundImage("/tmp/background.png");
        source.setWindowBackgroundOpacity(42);
        source.setEnableBackgroundImage(true);

        ShellSetting copy = new ShellSetting();
        copy.copy(source);

        assertEquals("/tmp/background.png", copy.getWindowBackgroundImage());
        assertEquals(42, copy.getWindowBackgroundOpacity());
        assertTrue(copy.isEnableBackgroundImage());
    }

    /**
     * 文件夹作为背景时需要至少包含一张图片
     *
     * @throws Exception 异常
     */
    @Test
    public void folderRequiresAtLeastOneImage() throws Exception {
        Path dir = Files.createTempDirectory("fx-shell-background-folder-");
        try {
            ShellSetting setting = new ShellSetting();
            setting.setWindowBackgroundImage(dir.toString());

            assertTrue(setting.isWindowBackgroundImageDirectory());
            assertTrue(setting.isWindowBackgroundImageInvalid());
            assertEquals("", setting.getWindowBackgroundImageUrl());

            Files.writeString(dir.resolve("b.png"), "image");
            Files.writeString(dir.resolve("note.txt"), "not image");
            assertFalse(setting.isWindowBackgroundImageInvalid());
            assertTrue(setting.getWindowBackgroundImageUrl().contains("b.png"));

            Files.writeString(dir.resolve("a.jpg"), "image");
            assertTrue(setting.getWindowBackgroundImageUrl().contains("a.jpg"));
        } finally {
            deleteRecursively(dir.toFile());
        }
    }

    /**
     * 文件夹背景优先使用当前轮播文件，文件失效时回退到排序后的第一张
     *
     * @throws Exception 异常
     */
    @Test
    public void folderUsesCurrentCarouselFileAndFallsBackWhenDeleted() throws Exception {
        Path dir = Files.createTempDirectory("fx-shell-background-carousel-");
        try {
            File first = Files.writeString(dir.resolve("01.png"), "image").toFile();
            File second = Files.writeString(dir.resolve("02.png"), "image").toFile();
            ShellSetting setting = new ShellSetting();
            setting.setWindowBackgroundImage(dir.toString());
            setting.setWindowBackgroundCarouselFile(second.getAbsolutePath());

            assertFalse(setting.isWindowBackgroundImageInvalid());
            assertTrue(setting.getWindowBackgroundImageUrl().contains("02.png"));

            Files.delete(second.toPath());
            String fallbackUrl = setting.getWindowBackgroundImageUrl();
            assertTrue(fallbackUrl.contains(first.getName()));
        } finally {
            deleteRecursively(dir.toFile());
        }
    }

    /**
     * 填充模式默认为适合，非法值回退适合，复制时保留
     */
    @Test
    public void fillModeDefaultsToFitAndCopyKeepsValue() {
        ShellSetting setting = new ShellSetting();
        assertEquals("fit", setting.getWindowBackgroundFillMode());

        setting.setWindowBackgroundFillMode("tile");
        assertEquals("tile", setting.getWindowBackgroundFillMode());

        setting.setWindowBackgroundFillMode("unknown");
        assertEquals("fit", setting.getWindowBackgroundFillMode());

        ShellSetting source = new ShellSetting();
        source.setWindowBackgroundFillMode("center");
        ShellSetting copy = new ShellSetting();
        copy.copy(source);
        assertEquals("center", copy.getWindowBackgroundFillMode());
    }

    /**
     * 轮播默认关闭、默认间隔 300 秒并限制在 30-86400 秒范围
     */
    @Test
    public void carouselDefaultsAndIntervalRange() {
        ShellSetting setting = new ShellSetting();
        assertFalse(setting.isWindowBackgroundCarousel());
        assertEquals(300, setting.getWindowBackgroundCarouselInterval());

        setting.setWindowBackgroundCarouselInterval(10);
        assertEquals(30, setting.getWindowBackgroundCarouselInterval());

        setting.setWindowBackgroundCarouselInterval(1000000);
        assertEquals(86400, setting.getWindowBackgroundCarouselInterval());

        setting.setWindowBackgroundCarousel(true);
        setting.setWindowBackgroundCarouselInterval(120);
        assertEquals(120, setting.getWindowBackgroundCarouselInterval());
        assertTrue(setting.isWindowBackgroundCarousel());
    }

    /**
     * 复制保留轮播设置
     */
    @Test
    public void copyKeepsCarouselSettings() {
        ShellSetting source = new ShellSetting();
        source.setWindowBackgroundCarousel(true);
        source.setWindowBackgroundCarouselInterval(120);
        source.setWindowBackgroundCarouselFile("/tmp/a.jpg");
        source.setWindowBackgroundCarouselTime(123456L);

        ShellSetting copy = new ShellSetting();
        copy.copy(source);

        assertTrue(copy.isWindowBackgroundCarousel());
        assertEquals(120, copy.getWindowBackgroundCarouselInterval());
        assertEquals("/tmp/a.jpg", copy.getWindowBackgroundCarouselFile());
        assertEquals(Long.valueOf(123456L), copy.getWindowBackgroundCarouselTime());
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
