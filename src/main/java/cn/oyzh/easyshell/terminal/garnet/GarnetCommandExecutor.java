package cn.oyzh.easyshell.terminal.garnet;

import cn.oyzh.easyshell.garnet.ShellGarnetCommandSession;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 执行任意 Garnet 命令参数，不为每条 Garnet 命令维护 Java 处理器。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class GarnetCommandExecutor {

    /** 需要保持在同一事务会话中的 Garnet 命令。 */
    private static final Set<String> TRANSACTION_COMMANDS = Set.of("multi", "exec", "discard", "watch", "unwatch");

    /**
     * 执行 Garnet 命令。
     *
     * @param args       完整命令参数
     * @param descriptor 命令元数据，可为空
     * @param session    Garnet 命令会话
     * @return Garnet 原始返回值
     * @throws Exception 命令执行失败
     */
    public Object execute(List<String> args, GarnetCommandDescriptor descriptor,
                          ShellGarnetCommandSession session) throws Exception {
        List<String> keys = this.commandKeys(args, session);
        return session.execute(GarnetCommandBuilder.build(args, descriptor, keys));
    }

    /**
     * 获取可用于 Jedis 路由的键参数。
     *
     * @param args    完整命令参数
     * @param session Garnet 命令会话
     * @return 键参数列表
     */
    private List<String> commandKeys(List<String> args, ShellGarnetCommandSession session) {
        String commandName = args.getFirst().toLowerCase(Locale.ROOT);
        if (session.isTransaction() || TRANSACTION_COMMANDS.contains(commandName)) {
            return List.of();
        }
        try {
            return session.commandGetKeys(args);
        } catch (Exception ignored) {
            return List.of();
        }
    }
}
