package cn.oyzh.easyshell.exception.dragonfly;

import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.i18n.I18nHelper;

/**
 * Dragonfly不支持的命令异常
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyUnsupportedCommandException extends ShellException {

    /**
     * 构造函数
     *
     * @param serverVersion    服务版本
     * @param supportedVersion 支持命令的最低服务版本
     * @param command          命令
     */
    public ShellDragonflyUnsupportedCommandException(String serverVersion, String supportedVersion, String command) {
        super(ShellI18nHelper.dragonflyUnsupportedCommand(command));
        // super("指令:" + command + " 不支持，服务版本为:" + serverVersion + " 最低支持命令的服务版本为:" + supportedVersion);
    }
}
