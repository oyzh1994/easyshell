package cn.oyzh.easyshell.terminal.etcdv3;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

/**
 * etcdv3 终端与查询命令注册表
 *
 * @author oyzh
 * @since 2026-12-25
 */
public final class EtcdV3CommandRegistry {

    /**
     * 命令别名
     */
    private static final Map<String, String> ALIASES = Map.of(
            "keys", "ls",
            "list", "ls",
            "delete", "del",
            "rm", "del",
            "members", "member",
            "alarm", "alarm"
    );

    /**
     * 全部命令元数据
     */
    private static final Map<String, EtcdV3CommandDescriptor> COMMANDS = loadCommands();

    /**
     * 私有构造，禁止实例化
     */
    private EtcdV3CommandRegistry() {
    }

    /**
     * 加载命令元数据
     *
     * @return 命令元数据映射
     */
    private static Map<String, EtcdV3CommandDescriptor> loadCommands() {
        Map<String, EtcdV3CommandDescriptor> commands = new TreeMap<>();
        add(commands, new EtcdV3CommandDescriptor("get", "get <key> [--prefix] [--keys-only] [--limit N]",
                "Get key values by exact key or prefix"));
        add(commands, new EtcdV3CommandDescriptor("put", "put <key> <value> [--ttl seconds] [--lease id]",
                "Put a key value, optionally bound to a lease"));
        add(commands, new EtcdV3CommandDescriptor("del", "del <key> [--prefix]",
                "Delete a key or all keys under a prefix"));
        add(commands, new EtcdV3CommandDescriptor("ls", "ls [prefix]",
                "List keys under a prefix"));
        add(commands, new EtcdV3CommandDescriptor("status", "status",
                "Show endpoint status"));
        add(commands, new EtcdV3CommandDescriptor("member", "member list",
                "List cluster members"));
        add(commands, new EtcdV3CommandDescriptor("version", "version",
                "Show server and cluster version"));
        add(commands, new EtcdV3CommandDescriptor("lease", "lease grant <ttl> | revoke <id> | timetolive <id>",
                "Manage leases"));
        add(commands, new EtcdV3CommandDescriptor("alarm", "alarm list",
                "List alarms"));
        add(commands, new EtcdV3CommandDescriptor("help", "help [command]",
                "Show command help"));
        add(commands, new EtcdV3CommandDescriptor("clear", "clear",
                "Clear the terminal screen"));
        return Collections.unmodifiableMap(commands);
    }

    /**
     * 添加命令
     *
     * @param commands   命令映射
     * @param descriptor 命令元数据
     */
    private static void add(Map<String, EtcdV3CommandDescriptor> commands, EtcdV3CommandDescriptor descriptor) {
        commands.put(normalize(descriptor.name()), descriptor);
    }

    /**
     * 解析命令别名
     *
     * @param command 命令名
     * @return 规范命令名
     */
    public static String canonical(String command) {
        String name = normalize(command);
        return ALIASES.getOrDefault(name, name);
    }

    /**
     * 查找命令元数据
     *
     * @param command 命令名
     * @return 命令元数据
     */
    public static Optional<EtcdV3CommandDescriptor> find(String command) {
        return Optional.ofNullable(COMMANDS.get(canonical(command)));
    }

    /**
     * 判断命令是否存在
     *
     * @param command 命令名
     * @return 结果
     */
    public static boolean contains(String command) {
        return COMMANDS.containsKey(canonical(command));
    }

    /**
     * 获取全部命令元数据
     *
     * @return 命令元数据集合
     */
    public static Collection<EtcdV3CommandDescriptor> commands() {
        return COMMANDS.values();
    }

    /**
     * 获取全部命令名称
     *
     * @return 命令名称集合
     */
    public static Set<String> commandNames() {
        return COMMANDS.keySet();
    }

    /**
     * 查找指定前缀的命令
     *
     * @param prefix 命令前缀
     * @return 命令元数据列表
     */
    public static List<EtcdV3CommandDescriptor> findCommands(String prefix) {
        String normalizedPrefix = normalize(prefix);
        List<EtcdV3CommandDescriptor> result = new ArrayList<>();
        for (EtcdV3CommandDescriptor descriptor : COMMANDS.values()) {
            if (normalize(descriptor.name()).startsWith(normalizedPrefix)) {
                result.add(descriptor);
            }
        }
        return result;
    }

    /**
     * 规范化命令名称
     *
     * @param command 命令名称
     * @return 小写命令名称
     */
    private static String normalize(String command) {
        return command == null ? "" : command.toLowerCase(Locale.ROOT);
    }
}