package cn.oyzh.easyshell.util.resp;

import cn.oyzh.common.file.FileUtil;
import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.resp.ShellRespProtocol;

import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * RESP 命令元数据工具，按协议加载各自兼容的命令表。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespCommandUtil {

    /**
     * 各协议命令缓存
     */
    private static final Map<ShellRespProtocol, List<ShellRespCommand>> COMMANDS = new EnumMap<>(ShellRespProtocol.class);

    /**
     * 私有构造，禁止实例化
     */
    private ShellRespCommandUtil() {
    }

    /**
     * 获取协议的命令
     *
     * @param protocol 协议
     * @return 命令列表
     */
    public static List<ShellRespCommand> getCommands(ShellRespProtocol protocol) {
        if (protocol == null) {
            return Collections.emptyList();
        }
        return COMMANDS.computeIfAbsent(protocol, key -> loadCommands(key.key()));
    }

    /**
     * 加载命令表
     *
     * @param name 协议标识
     * @return 命令列表
     */
    private static List<ShellRespCommand> loadCommands(String name) {
        List<ShellRespCommand> commands = new ArrayList<>();
        try {
            URL url = ShellRespCommand.class.getResource("/" + name + "_commands.json");
            if (url != null) {
                String json = FileUtil.readString(url, StandardCharsets.UTF_8);
                if (StringUtil.isNotBlank(json)) {
                    commands.addAll(JSONUtil.toList(json, ShellRespCommand.class));
                }
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return commands;
    }

    /**
     * 获取命令
     *
     * @param protocol 协议
     * @param command  命令
     * @return 命令
     */
    public static ShellRespCommand getCommand(ShellRespProtocol protocol, String command) {
        if (command != null && protocol != null) {
            for (ShellRespCommand respCommand : getCommands(protocol)) {
                if (StringUtil.equalsIgnoreCase(respCommand.getCommand(), command)) {
                    return respCommand;
                }
            }
        }
        return null;
    }

    /**
     * 获取命令描述
     *
     * @param protocol 协议
     * @param command  命令
     * @return 命令描述
     */
    public static String getCommandDesc(ShellRespProtocol protocol, String command) {
        ShellRespCommand respCommand = getCommand(protocol, command);
        return respCommand == null || respCommand.getDesc() == null ? "" : respCommand.getDesc();
    }

    /**
     * 获取命令参数
     *
     * @param protocol 协议
     * @param command  命令
     * @return 命令参数
     */
    public static String getCommandArgs(ShellRespProtocol protocol, String command) {
        ShellRespCommand respCommand = getCommand(protocol, command);
        return respCommand == null || respCommand.getArgs() == null ? "" : respCommand.getArgs();
    }

    /**
     * 获取命令可用版本
     *
     * @param protocol 协议
     * @param command  命令
     * @return 可用版本
     */
    public static String getCommandAvailable(ShellRespProtocol protocol, String command) {
        ShellRespCommand respCommand = getCommand(protocol, command);
        return respCommand == null || respCommand.getAvailable() == null ? "" : respCommand.getAvailable();
    }
}
