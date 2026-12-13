package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.easyshell.llm.LLMFileContentUtil;
import cn.oyzh.easyshell.llm.LLMFileContentType;
import javafx.scene.image.Image;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 为 LLM 附件生成图片缩略图，并按文件路径缓存，避免列表复用单元格时重复解码。
 * 仅对图片类型附件生成缩略图，其余类型返回 {@code null}。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public final class LLMAttachmentThumbnail {

    /**
     * 缩略图最大宽度
     */
    public static final double MAX_WIDTH = 220;

    /**
     * 缩略图最大高度
     */
    public static final double MAX_HEIGHT = 160;

    /**
     * 缓存上限
     */
    private static final int CACHE_LIMIT = 24;

    /**
     * 缩略图缓存：路径 -> 缩放后的 Image
     */
    private static final Map<String, Image> CACHE = new LinkedHashMap<String, Image>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Image> eldest) {
            return size() > CACHE_LIMIT;
        }
    };

    /**
     * 构造LLMAttachmentThumbnail实例
     */
    private LLMAttachmentThumbnail() {
    }

    /**
     * 判断附件是否为图片。
     *
     * @param file 附件
     * @return 是否图片
     */
    public static boolean isImage(File file) {
        return file != null && LLMFileContentUtil.contentType(file) == LLMFileContentType.IMAGE;
    }

    /**
     * 加载附件缩略图；仅图片返回非 null，其余类型返回 null。
     *
     * @param file 附件
     * @return 缩略图，或非图片类型返回 null
     */
    public static Image load(File file) {
        if (!isImage(file)) {
            return null;
        }
        String key = file.getAbsolutePath();
        Image cached = CACHE.get(key);
        if (cached != null) {
            // 缓存项存在但解码失败时用 null 值占位，直接返回 null
            return cached;
        }
        Image image = null;
        try {
            // 加载完整原图，避免解码期缩放导致宽图被压成横条/裁切；
            // 显示尺寸交给 ImageView 的 fitWidth/fitHeight + preserveRatio 等比控制。
            image = new Image(file.toURI().toString());
            if (image.isError()) {
                image = null;
            }
        } catch (Exception ignored) {
            image = null;
        }
        CACHE.put(key, image);
        return image;
    }
}
