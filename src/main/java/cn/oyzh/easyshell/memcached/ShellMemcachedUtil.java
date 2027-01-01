package cn.oyzh.easyshell.memcached;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.memcached.ShellMemcachedKeyItem;
import cn.oyzh.easyshell.exception.ShellException;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * memcached 工具类
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedUtil {

    /**
     * 键最大长度（字节）
     */
    public static final int MAX_KEY_LENGTH = 250;

    /**
     * cachedump 行正则：ITEM <key> [<bytes> b; <exp> s] <cas>
     */
    private static final Pattern CACHEDUMP_PATTERN = Pattern.compile("^ITEM (\\S+) \\[(\\d+) b; (-?\\d+) s\\](?: (\\d+))?$");

    /**
     * 私有构造，禁止实例化
     */
    private ShellMemcachedUtil() {
    }

    /**
     * 是否合法的键名
     * <p>memcached 要求键名非空、长度不超过 250 字节，且不能包含空格及控制字符</p>
     *
     * @param key 键名
     * @return 结果
     */
    public static boolean isValidKey(String key) {
        if (StringUtil.isEmpty(key)) {
            return false;
        }
        byte[] bytes = key.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_KEY_LENGTH) {
            return false;
        }
        for (int i = 0; i < key.length(); i++) {
            char c = key.charAt(i);
            if (c <= 0x20 || c == 0x7f) {
                return false;
            }
        }
        return true;
    }

    /**
     * 校验键名
     *
     * @param key 键名
     * @throws ShellException 键名不合法时抛出
     */
    public static void validateKey(String key) {
        if (StringUtil.isEmpty(key)) {
            throw new ShellException("Key is empty");
        }
        if (!isValidKey(key)) {
            throw new ShellException("Invalid key: keys must be at most 250 bytes and must not contain whitespace or control characters");
        }
    }

    /**
     * 解码 metadump 输出的百分号编码键名
     *
     * @param encoded 编码后的键名
     * @return 原始键名
     */
    public static String decodeMetaKey(String encoded) {
        if (encoded == null || encoded.indexOf('%') < 0) {
            return encoded;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream(encoded.length());
        for (int i = 0; i < encoded.length(); i++) {
            char c = encoded.charAt(i);
            if (c == '%' && i + 2 < encoded.length()) {
                int hi = Character.digit(encoded.charAt(i + 1), 16);
                int lo = Character.digit(encoded.charAt(i + 2), 16);
                if (hi >= 0 && lo >= 0) {
                    out.write((hi << 4) + lo);
                    i += 2;
                    continue;
                }
            }
            byte[] bytes = String.valueOf(c).getBytes(StandardCharsets.UTF_8);
            out.write(bytes, 0, bytes.length);
        }
        return out.toString(StandardCharsets.UTF_8);
    }

    /**
     * 解析 metadump 输出行
     * <p>示例：key=foo exp=-1 la=1700000000 cas=12 fetch=yes cls=1 size=68</p>
     *
     * @param line 输出行
     * @param now  当前时间（毫秒）
     * @return 键元数据，非法行返回null
     */
    public static ShellMemcachedKeyItem parseMetaDumpLine(String line, long now) {
        if (StringUtil.isEmpty(line) || !line.startsWith("key=")) {
            return null;
        }
        ShellMemcachedKeyItem item = new ShellMemcachedKeyItem();
        try {
            for (String field : line.split(" ")) {
                int idx = field.indexOf('=');
                if (idx <= 0 || idx == field.length() - 1) {
                    continue;
                }
                String name = field.substring(0, idx);
                String value = field.substring(idx + 1);
                switch (name) {
                    case "key" -> item.setKey(decodeMetaKey(value));
                    case "exp" -> {
                        long exp = Long.parseLong(value);
                        if (exp > 0) {
                            item.setExpireAt(exp * 1000);
                            item.setTtlSeconds(Math.max(0, exp - now / 1000));
                        } else {
                            item.setExpireAt(-1);
                            item.setTtlSeconds(-1L);
                        }
                    }
                    case "la" -> {
                        long la = Long.parseLong(value);
                        item.setLastAccessAt(la > 0 ? la * 1000 : -1);
                    }
                    case "cas" -> item.setCas(Long.parseLong(value));
                    case "fetch" -> item.setFetched("yes".equalsIgnoreCase(value));
                    case "cls" -> item.setCls(Integer.parseInt(value));
                    case "size" -> item.setSize(Long.parseLong(value));
                    case "flags" -> item.setFlags(Integer.parseInt(value));
                    default -> item.getExtras().put(name, value);
                }
            }
        } catch (Exception ex) {
            JulLog.warn("memcached metadump line parse error: {}", line, ex);
            return null;
        }
        if (StringUtil.isEmpty(item.getKey())) {
            return null;
        }
        return item;
    }

    /**
     * 解析 stats cachedump 输出行
     * <p>示例：ITEM foo [12 b; 1700000000 s] 123</p>
     *
     * @param line 输出行
     * @param now  当前时间（毫秒）
     * @return 键元数据，非法行返回null
     */
    public static ShellMemcachedKeyItem parseCachedumpLine(String line, long now) {
        if (StringUtil.isEmpty(line)) {
            return null;
        }
        Matcher matcher = CACHEDUMP_PATTERN.matcher(line);
        if (!matcher.matches()) {
            return null;
        }
        try {
            ShellMemcachedKeyItem item = new ShellMemcachedKeyItem();
            item.setKey(matcher.group(1));
            item.setSize(Long.parseLong(matcher.group(2)));
            long exp = Long.parseLong(matcher.group(3));
            if (exp > 0) {
                item.setExpireAt(exp * 1000);
                item.setTtlSeconds(Math.max(0, exp - now / 1000));
            } else {
                item.setExpireAt(-1);
                item.setTtlSeconds(-1L);
            }
            if (matcher.group(4) != null) {
                item.setCas(Long.parseLong(matcher.group(4)));
            }
            return item;
        } catch (Exception ex) {
            JulLog.warn("memcached cachedump line parse error: {}", line, ex);
            return null;
        }
    }

    /**
     * 格式化字节大小
     *
     * @param bytes 字节数
     * @return 文本
     */
    public static String formatSize(long bytes) {
        if (bytes < 0) {
            return "—";
        }
        if (bytes < 1024) {
            return bytes + " B";
        }
        double value = bytes;
        String[] units = {"KB", "MB", "GB", "TB", "PB"};
        int unit = -1;
        while (value >= 1024 && unit < units.length - 1) {
            value /= 1024;
            unit++;
        }
        return String.format(Locale.ROOT, "%.2f %s", value, units[unit]);
    }

    /**
     * 格式化运行时长
     *
     * @param seconds 秒数
     * @return 文本
     */
    public static String formatUptime(long seconds) {
        if (seconds <= 0) {
            return "0s";
        }
        long days = seconds / 86400;
        long hours = (seconds % 86400) / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;
        StringBuilder builder = new StringBuilder();
        if (days > 0) {
            builder.append(days).append("d ");
        }
        if (hours > 0 || days > 0) {
            builder.append(hours).append("h ");
        }
        if (minutes > 0 || hours > 0 || days > 0) {
            builder.append(minutes).append("m ");
        }
        builder.append(secs).append("s");
        return builder.toString();
    }

    /**
     * 格式化TTL文本
     *
     * @param ttlSeconds 剩余存活时间（秒，null未知，-1永不过期）
     * @return 文本
     */
    public static String formatTtl(Long ttlSeconds) {
        if (ttlSeconds == null) {
            return "—";
        }
        if (ttlSeconds < 0) {
            return "∞";
        }
        return formatUptime(ttlSeconds);
    }

    /**
     * 状态是否为错误行
     *
     * @param line 响应行
     * @return 结果
     */
    public static boolean isErrorLine(String line) {
        return line != null && (line.equals("ERROR") || line.startsWith("CLIENT_ERROR") || line.startsWith("SERVER_ERROR"));
    }
}
