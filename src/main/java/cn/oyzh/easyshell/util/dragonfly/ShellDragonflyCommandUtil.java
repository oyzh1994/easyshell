package cn.oyzh.easyshell.util.dragonfly;

import cn.oyzh.common.log.JulLog;

import cn.oyzh.common.file.FileUtil;
import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.util.StringUtil;

import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * dragonfly命令工具类
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyCommandUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellDragonflyCommandUtil() {
    }

    /**
     * 版本缓存
     */
    private final static List<ShellDragonflyCommand> COMMANDS = new ArrayList<>();

    static {
        try {
            URL url = ShellDragonflyCommand.class.getResource("/dragonfly_commands.json");
            String json = FileUtil.readString(url, StandardCharsets.UTF_8);
            if (StringUtil.isNotBlank(json)) {
                COMMANDS.addAll(JSONUtil.toList(json, ShellDragonflyCommand.class));
            }
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyCommandUtil.", ex);
        }
    }

    /**
     * 获取Commands
     *
     * @return 获取到的Commands
     */
    public static List<ShellDragonflyCommand> getCommands() {
        return COMMANDS;
    }

    /**
     * 检查指令是否支持
     *
     * @param command 指令
     */
    public static ShellDragonflyCommand getCommand(String command) {
        if (command != null) {
            for (ShellDragonflyCommand dragonflyCommand : COMMANDS) {
                if (StringUtil.equalsIgnoreCase(dragonflyCommand.getCommand(), command)) {
                    return dragonflyCommand;
                }
            }
        }
        return null;
    }

    /**
     * 检查指令是否支持
     *
     * @param command 指令
     */
    public static String getCommandDesc(String command) {
        ShellDragonflyCommand dragonflyCommand = getCommand(command);
        return dragonflyCommand == null || dragonflyCommand.getDesc() == null ? "" : dragonflyCommand.getDesc();
    }

    /**
     * 检查指令是否支持
     *
     * @param command 指令
     */
    public static String getCommandArgs(String command) {
        ShellDragonflyCommand dragonflyCommand = getCommand(command);
        return dragonflyCommand == null || dragonflyCommand.getArgs() == null ? "" : dragonflyCommand.getArgs();
    }

    /**
     * 检查指令是否支持
     *
     * @param command 指令
     */
    public static String getCommandAvailable(String command) {
        ShellDragonflyCommand dragonflyCommand = getCommand(command);
        return dragonflyCommand == null || dragonflyCommand.getAvailable() == null ? "" : dragonflyCommand.getAvailable();
    }

}
