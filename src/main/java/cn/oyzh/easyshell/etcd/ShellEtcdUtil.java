package cn.oyzh.easyshell.etcd;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.Locale;

/**
 * etcd工具
 *
 * @author oyzh
 * @since 2026-12-24
 */
public final class ShellEtcdUtil {

    /**
     * 全量扫描起始键（key与range_end均为\0表示整个键空间）
     */
    public final static byte[] ALL_KEY = new byte[]{0};

    /**
     * 私有构造，禁止实例化
     */
    private ShellEtcdUtil() {
    }

    /**
     * 计算前缀范围的结束值（prefix末尾字节+1，全0xFF时回退到\0）
     *
     * @param prefix 前缀
     * @return 结束值
     */
    public static byte[] prefixEnd(byte[] prefix) {
        if (prefix == null || prefix.length == 0) {
            return ALL_KEY;
        }
        for (int i = prefix.length - 1; i >= 0; i--) {
            if ((prefix[i] & 0xff) < 0xff) {
                byte[] end = Arrays.copyOf(prefix, i + 1);
                end[i] = (byte) ((end[i] & 0xff) + 1);
                return end;
            }
        }
        return ALL_KEY;
    }

    /**
     * 计算分页的下一键（当前键末尾追加\0）
     *
     * @param lastKey 当前页最后一个键
     * @return 下一键
     */
    public static byte[] nextKey(byte[] lastKey) {
        if (lastKey == null) {
            return ALL_KEY;
        }
        return Arrays.copyOf(lastKey, lastKey.length + 1);
    }

    /**
     * base64编码
     *
     * @param bytes 原始字节
     * @return base64文本
     */
    public static String encode(byte[] bytes) {
        if (bytes == null) {
            return "";
        }
        return Base64.getEncoder().encodeToString(bytes);
    }

    /**
     * base64解码
     *
     * @param base64 base64文本
     * @return 原始字节
     */
    public static byte[] decode(String base64) {
        if (base64 == null || base64.isEmpty()) {
            return new byte[0];
        }
        return Base64.getDecoder().decode(base64);
    }

    /**
     * 字节转文本
     *
     * @param bytes 原始字节
     * @return UTF-8文本
     */
    public static String text(byte[] bytes) {
        if (bytes == null) {
            return "";
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    /**
     * 文本转字节
     *
     * @param text 文本
     * @return UTF-8字节
     */
    public static byte[] bytes(String text) {
        if (text == null) {
            return new byte[0];
        }
        return text.getBytes(StandardCharsets.UTF_8);
    }

    /**
     * 格式化字节大小
     *
     * @param bytes 字节数
     * @return 可读大小
     */
    public static String formatSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        String[] units = {"B", "KB", "MB", "GB", "TB"};
        double value = bytes;
        int index = 0;
        while (value >= 1024 && index < units.length - 1) {
            value /= 1024;
            index++;
        }
        return String.format(Locale.ROOT, "%.2f %s", value, units[index]);
    }
}