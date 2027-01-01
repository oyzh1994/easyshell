package cn.oyzh.easyshell.util.kvrocks;

import cn.oyzh.easyshell.exception.kvrocks.ShellKVRocksUnsupportedCommandException;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * kvrocks版本工具类
 *
 * @author oyzh
 * @since 2027-01-02
 */

public class ShellKVRocksVersionUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellKVRocksVersionUtil() {
    }

    /**
     * KVRocks 不支持的命令/子命令（Redis 命令表可能未细分或标记为可用）
     */
    private static final Map<String, String> UNSUPPORTED_COMMANDS = Map.of(
            "command list", "99.0.0",
            "command docs", "99.0.0",
            "object encoding", "99.0.0",
            "object idletime", "99.0.0",
            "object refcount", "99.0.0",
            "object freq", "99.0.0",
            "copy db", "99.0.0"
    );

    /**
     * 获取支持的版本
     *
     * @param command 指令
     * @return 支持的版本
     */
    public static String getSupportedVersion(String command) {
        if (command != null) {
            String unsupported = UNSUPPORTED_COMMANDS.get(command.trim().toLowerCase(Locale.ROOT));
            if (unsupported != null) {
                return unsupported;
            }
        }
        ShellKVRocksCommand kvrocksCommand = ShellKVRocksCommandUtil.getCommand(command);
        return kvrocksCommand == null ? "1.0.0" : kvrocksCommand.getAvailable();
    }

    /**
     * 检查指令是否支持
     *
     * @param serverVersion 服务版本
     * @param command       指令
     */
    public static void checkSupported(String serverVersion, String command) {
        String version = getSupportedVersion(command);
        if (!isSupported(serverVersion, version)) {
            throw new ShellKVRocksUnsupportedCommandException(serverVersion, version, command);
        }
    }

    /**
     * 判断指令是否支持
     *
     * @param serverVersion 服务版本
     * @param command       指令
     */
    public static boolean isCommandSupported(String serverVersion, String command) {
        String version = getSupportedVersion(command);
        return isSupported(serverVersion, version);
    }

    /**
     * 判断是否支持
     *
     * @param serverVersion 服务版本
     * @param version       指令版本
     * @return 结果
     */
    public static boolean isSupported(String serverVersion, String version) {
        int[] server = parseVersion(serverVersion);
        int[] required = parseVersion(version);
        if (server == null || required == null) {
            return false;
        }
        for (int i = 0; i < 3; i++) {
            if (server[i] != required[i]) {
                return server[i] > required[i];
            }
        }
        return true;
    }

    /**
     * 解析语义化版本号，忽略 KVRocks 版本后缀（如 2.8.0-rocksdb-v8.5.3）
     *
     * @param version 版本号
     * @return 主版本、次版本、修订版本
     */
    private static int[] parseVersion(String version) {
        if (version == null) {
            return null;
        }
        Matcher matcher = Pattern
                .compile("(\\d+)\\.(\\d+)(?:\\.(\\d+))?")
                .matcher(version);
        if (!matcher.find()) {
            return null;
        }
        int patch = matcher.group(3) == null ? 0 : Integer.parseInt(matcher.group(3));
        return new int[]{
                Integer.parseInt(matcher.group(1)),
                Integer.parseInt(matcher.group(2)),
                patch
        };
    }
}
