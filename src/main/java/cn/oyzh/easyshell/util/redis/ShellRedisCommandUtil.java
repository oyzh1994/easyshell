package cn.oyzh.easyshell.util.redis;

import cn.oyzh.common.file.FileUtil;
import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;

import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * redis命令工具类
 *
 * @author oyzh
 * @since 2025-09-01
 */
public class ShellRedisCommandUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellRedisCommandUtil() {
    }

    /**
     * 版本缓存
     */
    private final static List<ShellRedisCommand> COMMANDS = new ArrayList<>();

    static {
        try {
            URL url = ShellRedisCommand.class.getResource("/redis_commands.json");
            String json = FileUtil.readString(url, StandardCharsets.UTF_8);
            if (StringUtil.isNotBlank(json)) {
                COMMANDS.addAll(JSONUtil.toList(json, ShellRedisCommand.class));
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
    public static List<ShellRedisCommand> getCommands() {
        return COMMANDS;
    }

    /**
     * 检查指令是否支持
     *
     * @param command 指令
     */
    public static ShellRedisCommand getCommand(String command) {
        if (command != null) {
            for (ShellRedisCommand redisCommand : COMMANDS) {
                if (StringUtil.equalsIgnoreCase(redisCommand.getCommand(), command)) {
                    return redisCommand;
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
        ShellRedisCommand redisCommand = getCommand(command);
        return redisCommand == null || redisCommand.getDesc() == null ? "" : redisCommand.getDesc();
    }

    /**
     * 检查指令是否支持
     *
     * @param command 指令
     */
    public static String getCommandArgs(String command) {
        ShellRedisCommand redisCommand = getCommand(command);
        return redisCommand == null || redisCommand.getArgs() == null ? "" : redisCommand.getArgs();
    }

    /**
     * 检查指令是否支持
     *
     * @param command 指令
     */
    public static String getCommandAvailable(String command) {
        ShellRedisCommand redisCommand = getCommand(command);
        return redisCommand == null || redisCommand.getAvailable() == null ? "" : redisCommand.getAvailable();
    }

}
