package cn.oyzh.easyshell.util.tendis;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.file.FileUtil;
import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.util.StringUtil;

import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * redis命令工具类
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTendisCommandUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellTendisCommandUtil() {
    }

    /**
     * 版本缓存
     */
    private final static List<ShellTendisCommand> COMMANDS = new ArrayList<>();

    static {
        try {
            URL url = ShellTendisCommand.class.getResource("/tendis_commands.json");
            String json = FileUtil.readString(url, StandardCharsets.UTF_8);
            if (StringUtil.isNotBlank(json)) {
                COMMANDS.addAll(JSONUtil.toList(json, ShellTendisCommand.class));
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
    }

    /**
     * 获取Commands
     *
     * @return 获取到的Commands
     */
    public static List<ShellTendisCommand> getCommands() {
        return COMMANDS;
    }

    /**
     * 检查指令是否支持
     *
     * @param command 指令
     */
    public static ShellTendisCommand getCommand(String command) {
        if (command != null) {
            for (ShellTendisCommand tendisCommand : COMMANDS) {
                if (StringUtil.equalsIgnoreCase(tendisCommand.getCommand(), command)) {
                    return tendisCommand;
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
        ShellTendisCommand tendisCommand = getCommand(command);
        return tendisCommand == null || tendisCommand.getDesc() == null ? "" : tendisCommand.getDesc();
    }

    /**
     * 检查指令是否支持
     *
     * @param command 指令
     */
    public static String getCommandArgs(String command) {
        ShellTendisCommand tendisCommand = getCommand(command);
        return tendisCommand == null || tendisCommand.getArgs() == null ? "" : tendisCommand.getArgs();
    }

    /**
     * 检查指令是否支持
     *
     * @param command 指令
     */
    public static String getCommandAvailable(String command) {
        ShellTendisCommand tendisCommand = getCommand(command);
        return tendisCommand == null || tendisCommand.getAvailable() == null ? "" : tendisCommand.getAvailable();
    }

}
