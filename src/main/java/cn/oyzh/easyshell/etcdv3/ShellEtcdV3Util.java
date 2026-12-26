package cn.oyzh.easyshell.etcdv3;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.Locale;

/**
 * etcdv3工具
 *
 * @author oyzh
 * @since 2026-12-24
 */
public final class ShellEtcdV3Util {

    /**
     * 全量扫描起始键（key与range_end均为\0表示整个键空间）
     */
    public final static byte[] ALL_KEY = new byte[]{0};

    /**
     * 私有构造，禁止实例化
     */
    private ShellEtcdV3Util() {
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
     * 字节转展示文本（可打印的UTF-8直接展示，二进制或控制字符转义展示）
     *
     * @param bytes 原始字节
     * @return 展示文本
     */
    public static String display(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return "";
        }
        String text = new String(bytes, StandardCharsets.UTF_8);
        boolean printable = text.indexOf('\uFFFD') < 0;
        if (printable) {
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                if (c < 0x20 || c == 0x7F) {
                    printable = false;
                    break;
                }
            }
        }
        if (printable) {
            return text;
        }
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            int value = b & 0xff;
            if (value == 0) {
                builder.append("\\0");
            } else if (value >= 0x20 && value < 0x7f) {
                builder.append((char) value);
            } else {
                builder.append(String.format("\\x%02x", value));
            }
        }
        return builder.toString();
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
     * 解析新增键的完整键名
     *
     * @param parentPrefix 父目录前缀（以 "/" 结尾，可为空）
     * @param input        输入的键名或相对路径
     * @return 完整键名（输入为空返回空字符串）
     */
    public static String resolveKey(String parentPrefix, String input) {
        if (input == null) {
            return "";
        }
        String key = input.trim();
        if (key.isEmpty()) {
            return "";
        }
        if (parentPrefix == null || parentPrefix.isEmpty()) {
            return key;
        }
        // 父目录下输入的键名按相对路径处理，避免出现重复斜杠
        while (key.startsWith("/")) {
            key = key.substring(1);
        }
        if (key.isEmpty()) {
            return "";
        }
        if (!parentPrefix.endsWith("/")) {
            parentPrefix = parentPrefix + "/";
        }
        return parentPrefix + key;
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