package cn.oyzh.easyshell.util.resp;

import cn.oyzh.easyshell.exception.resp.ShellRespUnsupportedCommandException;
import cn.oyzh.easyshell.resp.ShellRespProtocol;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * RESP 版本工具类，按协议命令表检查命令可用版本。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespVersionUtil {

    /**
     * 私有构造，禁止实例化
     */
    private ShellRespVersionUtil() {
    }

    /**
     * 获取支持的版本
     *
     * @param protocol 协议
     * @param command  指令
     * @return 支持的版本
     */
    public static String getSupportedVersion(ShellRespProtocol protocol, String command) {
        if (protocol != null) {
            String unsupported = protocol.unsupportedCommandVersion(command);
            if (unsupported != null) {
                return unsupported;
            }
        }
        ShellRespCommand respCommand = ShellRespCommandUtil.getCommand(protocol, command);
        return respCommand == null ? "1.0.0" : respCommand.getAvailable();
    }

    /**
     * 检查指令是否支持
     *
     * @param protocol      协议
     * @param serverVersion 服务版本
     * @param command       指令
     */
    public static void checkSupported(ShellRespProtocol protocol, String serverVersion, String command) {
        String version = getSupportedVersion(protocol, command);
        if (!isSupported(serverVersion, version)) {
            throw new ShellRespUnsupportedCommandException(serverVersion, version, command);
        }
    }

    /**
     * 判断指令是否支持
     *
     * @param protocol      协议
     * @param serverVersion 服务版本
     * @param command       指令
     * @return 结果
     */
    public static boolean isCommandSupported(ShellRespProtocol protocol, String serverVersion, String command) {
        String version = getSupportedVersion(protocol, command);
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
     * 解析语义化版本号，忽略版本后缀（如 2.8.0-rocksdb-v8.5.3）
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
