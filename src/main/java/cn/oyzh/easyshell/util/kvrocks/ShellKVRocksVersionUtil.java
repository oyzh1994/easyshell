package cn.oyzh.easyshell.util.kvrocks;

import cn.oyzh.easyshell.resp.ShellRespProtocol;
import cn.oyzh.easyshell.util.resp.ShellRespVersionUtil;

/**
 * KVROCKS 版本工具入口，复用公共 RESP 版本工具。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public final class ShellKVRocksVersionUtil {

    private ShellKVRocksVersionUtil() {
    }

    public static String getSupportedVersion(String command) {
        return ShellRespVersionUtil.getSupportedVersion(ShellRespProtocol.KVROCKS, command);
    }

    public static void checkSupported(String serverVersion, String command) {
        ShellRespVersionUtil.checkSupported(ShellRespProtocol.KVROCKS, serverVersion, command);
    }

    public static boolean isCommandSupported(String serverVersion, String command) {
        return ShellRespVersionUtil.isCommandSupported(ShellRespProtocol.KVROCKS, serverVersion, command);
    }

    public static boolean isSupported(String serverVersion, String version) {
        return ShellRespVersionUtil.isSupported(serverVersion, version);
    }
}
