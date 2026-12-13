package cn.oyzh.easyshell.llm;

import cn.oyzh.easyshell.ShellConst;
import javafx.scene.image.Image;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.PixelReader;
import javafx.scene.input.Clipboard;
import javafx.scene.input.DataFormat;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Copies clipboard files and images into EasyShell's cache before attaching them.
 *
 * @author oyzh
 * @since 2026-11-09
 */
public final class LLMAttachmentCache {

    private static final String ATTACHMENT_DIRECTORY = "llm_attachments";

    /** 纯文本粘贴转为附件的行数阈值：超过该值不再直接粘贴到输入框 */
    public static final int LARGE_TEXT_LINE_LIMIT = 200;

    /** 纯文本粘贴转为附件的字符数阈值：超过该值不再直接粘贴到输入框 */
    public static final int LARGE_TEXT_CHAR_LIMIT = 3000;

    /** 超大文本转为附件时的固定文件名，与 pasted-image.png 风格一致 */
    private static final String PASTED_TEXT_NAME = "pasted-text.txt";

    /**
     * 构造LLMAttachmentCache实例
     */
    private LLMAttachmentCache() {
    }

    /**
     * Extracts the first pasted file or image and copies it into the attachment cache.
     *
     * @param clipboard system clipboard
     * @return cached attachment, or {@code null} when the clipboard has no supported attachment
     * @throws IOException when the attachment cannot be cached
     */
    public static File fromClipboard(Clipboard clipboard) throws IOException {
        List<File> files = fromClipboardFiles(clipboard);
        return files.isEmpty() ? null : files.getFirst();
    }

    /**
     * Extracts all pasted files or images and copies them into the attachment cache.
     * File lists take precedence over a clipboard image, matching common file-manager behavior.
     *
     * @param clipboard system clipboard
     * @return cached attachments, never {@code null}
     * @throws IOException when an attachment cannot be cached
     */
    public static List<File> fromClipboardFiles(Clipboard clipboard) throws IOException {
        if (clipboard == null) {
            return List.of();
        }
        List<File> cached = new ArrayList<>();
        List<File> files = clipboard.getFiles();
        if (files != null) {
            for (File file : files) {
                if (file != null && file.isFile() && file.canRead()) {
                    cached.add(cacheFile(file));
                }
            }
        }
        if (!cached.isEmpty()) {
            return cached;
        }
        for (File file : uriListFiles(clipboard)) {
            cached.add(cacheFile(file));
        }
        if (!cached.isEmpty()) {
            return cached;
        }
        if (clipboard.hasImage()) {
            cached.add(cacheImage(clipboard.getImage()));
        }
        return cached;
    }

    /**
     * 判断纯文本是否达到"超大"阈值：超过 200 行或 3000 字符。
     *
     * <p>两类条件任一满足即视为超大。行数按换行符计数（含最后一行），字符数按
     * {@link String#length()} 统计。空文本或 null 不视为超大。</p>
     *
     * @param text 待判断的纯文本
     * @return 是否超大
     */
    public static boolean isLargeText(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        if (text.length() > LARGE_TEXT_CHAR_LIMIT) {
            return true;
        }
        // 行数 = 换行符数量 + 1（末尾无换行时也是一行）
        int lines = 1;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                lines++;
                if (lines > LARGE_TEXT_LINE_LIMIT) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 把超大纯文本写成附件缓存目录下的临时 txt 文件。
     *
     * <p>与图片/文件附件共用缓存根目录及 UUID 子目录，保证历史会话按文件名回查
     * （{@link #findCached(String)}）同样适用。文件名固定为 pasted-text.txt，
     * 同名多次粘贴由 token 的可见序号区分。</p>
     *
     * @param text 超大纯文本
     * @return 缓存后的临时文件
     * @throws IOException 写入失败时抛出
     */
    public static File cacheLargeText(String text) throws IOException {
        return cacheLargeText(cacheRoot(), text);
    }

    /**
     * 获取超大文本缓存文件（包可见，供测试注入临时根目录）。
     *
     * @param root 缓存根目录
     * @param text 超大纯文本
     * @return 缓存后的临时文件
     * @throws IOException 写入失败时抛出
     */
    static File cacheLargeText(Path root, String text) throws IOException {
        Path directory = Files.createDirectories(root.resolve(UUID.randomUUID().toString()));
        Path target = directory.resolve(PASTED_TEXT_NAME);
        Files.writeString(target, text == null ? "" : text, StandardCharsets.UTF_8);
        return target.toFile();
    }

    /**
     * Checks whether the clipboard contains a supported file or image.
     *
     * @param clipboard system clipboard
     * @return whether a supported attachment is available
     */
    public static boolean hasAttachment(Clipboard clipboard) {
        if (clipboard == null) {
            return false;
        }
        try {
            List<File> files = clipboard.getFiles();
            if (files != null && files.stream().anyMatch(file -> file != null && file.isFile() && file.canRead())) {
                return true;
            }
            return uriListFile(clipboard) != null || clipboard.hasImage();
        } catch (Exception ignored) {
            return false;
        }
    }

    /**
     * Copies a file into the attachment cache.
     *
     * @param source source file
     * @return cached file
     * @throws IOException when the file cannot be copied
     */
    public static File cacheFile(File source) throws IOException {
        return cacheFile(cacheRoot(), source);
    }

    /**
     * 获取缓存文件
     *
     * @param root 根
     * @param source 来源
     * @return 处理结果
     * @throws IOException 异常
     */
    static File cacheFile(Path root, File source) throws IOException {
        if (source == null || !source.isFile() || !source.canRead()) {
            throw new IOException("Attachment is not a readable file: " + source);
        }
        Path directory = Files.createDirectories(root.resolve(UUID.randomUUID().toString()));
        Path target = directory.resolve(safeFileName(source.getName()));
        Files.copy(source.toPath(), target, StandardCopyOption.REPLACE_EXISTING);
        return target.toFile();
    }

    /**
     * Writes a clipboard image as PNG in the attachment cache.
     *
     * @param image clipboard image
     * @return cached PNG file
     * @throws IOException when the image cannot be written
     */
    public static File cacheImage(Image image) throws IOException {
        return cacheImage(cacheRoot(), image);
    }

    /**
     * 获取缓存图片
     *
     * @param root 根
     * @param image 图片
     * @return 处理结果
     * @throws IOException 异常
     */
    static File cacheImage(Path root, Image image) throws IOException {
        if (image == null || image.isError()) {
            throw new IOException("Clipboard image is unavailable");
        }
        int width = (int) Math.round(image.getWidth());
        int height = (int) Math.round(image.getHeight());
        PixelReader reader = image.getPixelReader();
        if (width <= 0 || height <= 0 || reader == null) {
            throw new IOException("Clipboard image is empty");
        }
        int[] pixels = new int[width * height];
        reader.getPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), pixels, 0, width);
        BufferedImage bufferedImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        bufferedImage.setRGB(0, 0, width, height, pixels, 0, width);

        Path directory = Files.createDirectories(root.resolve(UUID.randomUUID().toString()));
        Path target = directory.resolve("pasted-image.png");
        if (!ImageIO.write(bufferedImage, "png", target.toFile())) {
            throw new IOException("No PNG image writer is available");
        }
        return target.toFile();
    }

    /**
     * 获取缓存根
     *
     * @return 处理结果
     */
    static Path cacheRoot() {
        return Path.of(ShellConst.getCachePath(), ATTACHMENT_DIRECTORY);
    }

    /**
     * 按显示名在附件缓存中查找文件。
     *
     * <p>历史会话里保存的是缓存绝对路径；缓存目录被清理或路径失效时，用文件名回查可恢复附件。
     * 显示名可能带可见序号（如 {@code picked-2.svg}），因此同时匹配原文件名。</p>
     *
     * @param displayName 消息或输入框中显示的附件名
     * @return 找到的缓存文件，未找到返回 {@code null}
     */
    public static File findCached(String displayName) {
        if (displayName == null || displayName.isBlank()) {
            return null;
        }
        Path root = cacheRoot();
        if (!Files.isDirectory(root)) {
            return null;
        }
        String original = stripSequence(displayName);
        try (Stream<Path> stream = Files.walk(root)) {
            return stream.filter(Files::isRegularFile)
                    .filter(path -> {
                        String name = path.getFileName().toString();
                        return name.equals(displayName) || name.equals(original);
                    })
                    .map(Path::toFile)
                    .findFirst()
                    .orElse(null);
        } catch (IOException ex) {
            return null;
        }
    }

    /**
     * 去掉显示名中的 {@code -n} 序号，还原原始文件名。
     */
    private static String stripSequence(String displayName) {
        int dot = displayName.lastIndexOf('.');
        int end = dot > 0 ? dot : displayName.length();
        int dash = displayName.lastIndexOf('-', end - 1);
        if (dash > 0 && dash + 1 < end) {
            String suffix = displayName.substring(dash + 1, end);
            if (suffix.chars().allMatch(Character::isDigit)) {
                return displayName.substring(0, dash) + displayName.substring(end);
            }
        }
        return displayName;
    }

    /**
     * 获取URI列表文件
     *
     * @param clipboard 参数
     * @return 处理结果
     */
    private static File uriListFile(Clipboard clipboard) {
        List<File> files = uriListFiles(clipboard);
        return files.isEmpty() ? null : files.getFirst();
    }

    /**
     * 获取URI列表中的所有本地文件。
     */
    private static List<File> uriListFiles(Clipboard clipboard) {
        DataFormat format = DataFormat.lookupMimeType("text/uri-list");
        if (format == null) {
            return List.of();
        }
        Object value = clipboard.getContent(format);
        if (!(value instanceof String text)) {
            return List.of();
        }
        List<File> files = new ArrayList<>();
        for (String line : text.lines().toList()) {
            String candidate = line.trim();
            if (candidate.isEmpty() || candidate.startsWith("#")) {
                continue;
            }
            try {
                File file = new File(URI.create(candidate));
                if (file.isFile() && file.canRead()) {
                    files.add(file);
                }
            } catch (Exception ignored) {
            }
        }
        return files;
    }

    /**
     * 获取safe文件名称
     *
     * @param fileName 文件名称
     * @return 结果字符串
     */
    private static String safeFileName(String fileName) {
        String result = fileName == null ? "" : fileName
                .replace('\\', '_')
                .replace('/', '_')
                .replaceAll("[\\p{Cntrl}<>:\"|?*]", "_")
                .trim();
        return result.isEmpty() ? "attachment" : result;
    }
}
