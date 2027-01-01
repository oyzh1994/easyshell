package cn.oyzh.easyshell.terminal.resp;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.resp.ShellRespCommandSession;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 执行任意 RESP 命令参数，以公共命令会话屏蔽 Jedis / Valkey 驱动差异。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class RespCommandExecutor {

    /** 需要保持在同一事务会话中的 RESP 命令。 */
    private static final Set<String> TRANSACTION_COMMANDS = Set.of("multi", "exec", "discard", "watch", "unwatch");

    /**
     * 执行 RESP 命令。
     *
     * @param args       完整命令参数
     * @param descriptor 命令元数据，可为空
     * @param session    RESP 命令会话
     * @return 原始返回值
     * @throws Exception 命令执行失败
     */
    public Object execute(List<String> args, RespCommandDescriptor descriptor,
                          ShellRespCommandSession session) throws Exception {
        List<String> keys = this.commandKeys(args, session);
        List<Integer> keyPositions = this.keyPositions(args, keys, descriptor);
        return session.execute(args, keyPositions);
    }

    /**
     * 获取可用于集群路由的键参数。
     *
     * @param args    完整命令参数
     * @param session RESP 命令会话
     * @return 键参数列表
     */
    private List<String> commandKeys(List<String> args, ShellRespCommandSession session) {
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

    /**
     * 计算命令参数中需要标记为键的位置。
     *
     * @param args       完整命令参数
     * @param keys       服务端返回的键参数
     * @param descriptor 命令元数据
     * @return 键参数下标集合
     */
    private List<Integer> keyPositions(List<String> args, List<String> keys, RespCommandDescriptor descriptor) {
        Set<Integer> positions = new HashSet<>();
        if (CollectionUtil.isNotEmpty(keys)) {
            int searchFrom = 1;
            for (String key : keys) {
                int found = -1;
                for (int index = searchFrom; index < args.size(); index++) {
                    if (args.get(index).equals(key)) {
                        found = index;
                        break;
                    }
                }
                if (found >= 0) {
                    positions.add(found);
                    searchFrom = found + 1;
                }
            }
        }
        if (!positions.isEmpty() || descriptor == null) {
            return positions.stream().sorted().toList();
        }
        long first = descriptor.firstKey();
        long last = descriptor.lastKey();
        long step = descriptor.step() <= 0 ? 1 : descriptor.step();
        if (first <= 0) {
            return List.of();
        }
        if (last < 0) {
            last = args.size() - 1;
        }
        for (long index = first; index <= last && index < args.size(); index += step) {
            positions.add((int) index);
        }
        return positions.stream().sorted().toList();
    }
}
