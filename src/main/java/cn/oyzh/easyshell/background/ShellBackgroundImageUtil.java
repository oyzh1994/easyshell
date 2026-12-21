package cn.oyzh.easyshell.background;

import cn.oyzh.common.util.StringUtil;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 主窗口背景图片工具：负责图片/文件夹识别、图片列表排序、轮播间隔规范化及下一张图片解析。
 * <p>
 * 选择文件夹作为背景时，仅扫描文件夹下第一层的图片文件，并按文件名排序。
 *
 * @author oyzh
 * @since 2026-12-21
 */
public final class ShellBackgroundImageUtil {

    /**
     * 轮播间隔最小值（秒）
     */
    public static final int MIN_CAROUSEL_INTERVAL_SECONDS = 30;

    /**
     * 轮播间隔默认值（秒）
     */
    public static final int DEFAULT_CAROUSEL_INTERVAL_SECONDS = 300;

    /**
     * 轮播间隔最大值（秒）
     */
    public static final int MAX_CAROUSEL_INTERVAL_SECONDS = 86400;

    /**
     * 轮播线程检查间隔（秒）
     */
    public static final int CAROUSEL_CHECK_INTERVAL_SECONDS = 5;

    /**
     * 支持的图片扩展名
     */
    private static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "bmp");

    /**
     * 构造ShellBackgroundImageUtil实例
     */
    private ShellBackgroundImageUtil() {
    }

    /**
     * 判断文件是否为支持的图片文件
     *
     * @param file 文件
     * @return 是否为图片文件
     */
    public static boolean isImageFile(File file) {
        if (file == null || !file.isFile()) {
            return false;
        }
        String name = file.getName();
        int index = name.lastIndexOf('.');
        if (index < 1 || index == name.length() - 1) {
            return false;
        }
        return IMAGE_EXTENSIONS.contains(name.substring(index + 1).toLowerCase(Locale.ROOT));
    }

    /**
     * 获取文件夹下按文件名排序的图片列表
     *
     * @param folder 文件夹
     * @return 图片列表，文件夹不存在或没有图片时返回空列表
     */
    public static List<File> listImages(File folder) {
        List<File> images = new ArrayList<>();
        if (folder == null || !folder.isDirectory()) {
            return images;
        }
        File[] files = folder.listFiles();
        if (files == null || files.length == 0) {
            return images;
        }
        for (File file : files) {
            if (file != null && file.isFile() && isImageFile(file)) {
                images.add(file);
            }
        }
        images.sort(Comparator.comparing(File::getName));
        return images;
    }

    /**
     * 判断文件夹是否包含至少一张图片
     *
     * @param folder 文件夹
     * @return 是否包含图片
     */
    public static boolean hasImages(File folder) {
        if (folder == null || !folder.isDirectory()) {
            return false;
        }
        File[] files = folder.listFiles();
        if (files == null) {
            return false;
        }
        for (File file : files) {
            if (file != null && file.isFile() && isImageFile(file)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 判断路径是否为包含至少一张图片的文件夹
     *
     * @param folderPath 文件夹路径
     * @return 是否为有效图片文件夹
     */
    public static boolean hasImages(String folderPath) {
        if (!isDirectory(folderPath)) {
            return false;
        }
        return hasImages(new File(folderPath));
    }

    /**
     * 判断路径是否为本地目录（排除远程地址与空路径）
     *
     * @param path 路径
     * @return 是否为本地目录
     */
    public static boolean isDirectory(String path) {
        if (StringUtil.isBlank(path) || StringUtil.startWithAnyIgnoreCase(path, "http", "https")) {
            return false;
        }
        return new File(path).isDirectory();
    }

    /**
     * 规范化轮播间隔（秒）
     *
     * @param seconds 间隔秒数，null 时取默认值
     * @return 规范化后的间隔秒数
     */
    public static int normalizeCarouselInterval(Integer seconds) {
        if (seconds == null) {
            return DEFAULT_CAROUSEL_INTERVAL_SECONDS;
        }
        return Math.max(MIN_CAROUSEL_INTERVAL_SECONDS, Math.min(MAX_CAROUSEL_INTERVAL_SECONDS, seconds));
    }

    /**
     * 规范化路径，用于比较当前轮播文件与目录中的图片
     *
     * @param path 路径
     * @return 规范化后的路径，空路径返回 null
     */
    public static String normalizePath(String path) {
        if (StringUtil.isBlank(path)) {
            return null;
        }
        try {
            return new File(path).getAbsoluteFile().toPath().normalize().toString();
        } catch (Exception ex) {
            return new File(path).getAbsolutePath();
        }
    }

    /**
     * 在图片列表中查找当前轮播文件
     *
     * @param images 图片列表
     * @param path   当前轮播文件路径
     * @return 匹配的图片，找不到返回 null
     */
    public static File findImage(List<File> images, String path) {
        if (images == null || images.isEmpty() || StringUtil.isBlank(path)) {
            return null;
        }
        String normalized = normalizePath(path);
        for (File image : images) {
            if (normalized != null && normalized.equals(normalizePath(image.getAbsolutePath()))) {
                return image;
            }
        }
        // 兼容仅记录文件名的情况
        if (!new File(path).isAbsolute()) {
            for (File image : images) {
                if (image.getName().equals(path)) {
                    return image;
                }
            }
        }
        return null;
    }

    /**
     * 解析文件夹当前应显示的图片：优先当前轮播文件，否则取排序后的第一张
     *
     * @param folder      文件夹
     * @param currentPath 当前轮播文件路径
     * @return 图片文件，目录不存在或没有图片时返回 null
     */
    public static File resolveImage(File folder, String currentPath) {
        List<File> images = listImages(folder);
        if (images.isEmpty()) {
            return null;
        }
        File current = findImage(images, currentPath);
        return current == null ? images.get(0) : current;
    }

    /**
     * 获取图片在列表中的索引
     *
     * @param images 图片列表
     * @param target 目标图片
     * @return 索引，找不到返回 -1
     */
    public static int indexOfImage(List<File> images, File target) {
        if (images == null || images.isEmpty() || target == null) {
            return -1;
        }
        File found = findImage(images, target.getAbsolutePath());
        return found == null ? -1 : images.indexOf(found);
    }

    /**
     * 获取下一张轮播图片，到结尾后从头开始
     *
     * @param images  图片列表
     * @param current 当前图片
     * @return 下一张图片；图片数量不足 2 张时返回 null
     */
    public static File nextImage(List<File> images, File current) {
        if (images == null || images.size() <= 1) {
            return null;
        }
        int index = indexOfImage(images, current);
        if (index < 0) {
            return images.get(0);
        }
        return images.get((index + 1) % images.size());
    }

    /**
     * 获取文件夹中的下一张轮播图片
     *
     * @param folder      文件夹
     * @param currentPath 当前轮播文件路径
     * @return 下一张图片；文件夹中没有或只有一张图片时返回 null
     */
    public static File nextImage(File folder, String currentPath) {
        List<File> images = listImages(folder);
        if (images.size() <= 1) {
            return null;
        }
        File current = findImage(images, currentPath);
        return nextImage(images, current);
    }
}
