package cn.oyzh.easyshell.util.garnet;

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
 * @since 2027-01-02
 */
public class ShellGarnetCommandUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellGarnetCommandUtil() {
    }

    /**
     * 版本缓存
     */
    private final static List<ShellGarnetCommand> COMMANDS = new ArrayList<>();

    static {
        try {
            URL url = ShellGarnetCommand.class.getResource("/garnet_commands.json");
            String json = FileUtil.readString(url, StandardCharsets.UTF_8);
            if (StringUtil.isNotBlank(json)) {
                COMMANDS.addAll(JSONUtil.toList(json, ShellGarnetCommand.class));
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
    public static List<ShellGarnetCommand> getCommands() {
        return COMMANDS;
    }

    /**
     * 检查指令是否支持
     *
     * @param command 指令
     */
    public static ShellGarnetCommand getCommand(String command) {
        if (command != null) {
            for (ShellGarnetCommand garnetCommand : COMMANDS) {
                if (StringUtil.equalsIgnoreCase(garnetCommand.getCommand(), command)) {
                    return garnetCommand;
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
        ShellGarnetCommand garnetCommand = getCommand(command);
        return garnetCommand == null || garnetCommand.getDesc() == null ? "" : garnetCommand.getDesc();
    }

    /**
     * 检查指令是否支持
     *
     * @param command 指令
     */
    public static String getCommandArgs(String command) {
        ShellGarnetCommand garnetCommand = getCommand(command);
        return garnetCommand == null || garnetCommand.getArgs() == null ? "" : garnetCommand.getArgs();
    }

    /**
     * 检查指令是否支持
     *
     * @param command 指令
     */
    public static String getCommandAvailable(String command) {
        ShellGarnetCommand garnetCommand = getCommand(command);
        return garnetCommand == null || garnetCommand.getAvailable() == null ? "" : garnetCommand.getAvailable();
    }

}
