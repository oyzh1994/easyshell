package cn.oyzh.easyshell.util.kvrocks;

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
public class ShellKVRocksCommandUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellKVRocksCommandUtil() {
    }

    /**
     * 版本缓存
     */
    private final static List<ShellKVRocksCommand> COMMANDS = new ArrayList<>();

    static {
        try {
            URL url = ShellKVRocksCommand.class.getResource("/kvrocks_commands.json");
            String json = FileUtil.readString(url, StandardCharsets.UTF_8);
            if (StringUtil.isNotBlank(json)) {
                COMMANDS.addAll(JSONUtil.toList(json, ShellKVRocksCommand.class));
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
    public static List<ShellKVRocksCommand> getCommands() {
        return COMMANDS;
    }

    /**
     * 检查指令是否支持
     *
     * @param command 指令
     */
    public static ShellKVRocksCommand getCommand(String command) {
        if (command != null) {
            for (ShellKVRocksCommand kvrocksCommand : COMMANDS) {
                if (StringUtil.equalsIgnoreCase(kvrocksCommand.getCommand(), command)) {
                    return kvrocksCommand;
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
        ShellKVRocksCommand kvrocksCommand = getCommand(command);
        return kvrocksCommand == null || kvrocksCommand.getDesc() == null ? "" : kvrocksCommand.getDesc();
    }

    /**
     * 检查指令是否支持
     *
     * @param command 指令
     */
    public static String getCommandArgs(String command) {
        ShellKVRocksCommand kvrocksCommand = getCommand(command);
        return kvrocksCommand == null || kvrocksCommand.getArgs() == null ? "" : kvrocksCommand.getArgs();
    }

    /**
     * 检查指令是否支持
     *
     * @param command 指令
     */
    public static String getCommandAvailable(String command) {
        ShellKVRocksCommand kvrocksCommand = getCommand(command);
        return kvrocksCommand == null || kvrocksCommand.getAvailable() == null ? "" : kvrocksCommand.getAvailable();
    }

}
