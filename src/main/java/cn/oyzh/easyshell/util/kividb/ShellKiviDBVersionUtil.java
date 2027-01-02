package cn.oyzh.easyshell.util.kividb;

import cn.oyzh.easyshell.resp.ShellRespProtocol;
import cn.oyzh.easyshell.util.resp.ShellRespVersionUtil;

/**
 * KiviDB 版本工具入口，复用公共 RESP 版本工具。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public final class ShellKiviDBVersionUtil {

    private ShellKiviDBVersionUtil() {
    }

    public static String getSupportedVersion(String command) {
        return ShellRespVersionUtil.getSupportedVersion(ShellRespProtocol.KIVIDB, command);
    }

    public static void checkSupported(String serverVersion, String command) {
        ShellRespVersionUtil.checkSupported(ShellRespProtocol.KIVIDB, serverVersion, command);
    }

    public static boolean isCommandSupported(String serverVersion, String command) {
        return ShellRespVersionUtil.isCommandSupported(ShellRespProtocol.KIVIDB, serverVersion, command);
    }

    public static boolean isSupported(String serverVersion, String version) {
        return ShellRespVersionUtil.isSupported(serverVersion, version);
    }
}
