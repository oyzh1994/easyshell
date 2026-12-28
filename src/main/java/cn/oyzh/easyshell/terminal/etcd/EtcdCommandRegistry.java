package cn.oyzh.easyshell.terminal.etcd;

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
 * etcd 终端与查询命令注册表
 *
 * @author oyzh
 * @since 2026-12-25
 */
public final class EtcdCommandRegistry {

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
    private static final Map<String, EtcdCommandDescriptor> COMMANDS = loadCommands();

    /**
     * 私有构造，禁止实例化
     */
    private EtcdCommandRegistry() {
    }

    /**
     * 加载命令元数据
     *
     * @return 命令元数据映射
     */
    private static Map<String, EtcdCommandDescriptor> loadCommands() {
        Map<String, EtcdCommandDescriptor> commands = new TreeMap<>();
        add(commands, new EtcdCommandDescriptor("get", "get <key> [--prefix] [--keys-only] [--limit N]",
                "Get key values by exact key or prefix"));
        add(commands, new EtcdCommandDescriptor("put", "put <key> <value> [--ttl seconds] [--lease id]",
                "Put a key value, optionally bound to a lease"));
        add(commands, new EtcdCommandDescriptor("del", "del <key> [--prefix]",
                "Delete a key or all keys under a prefix"));
        add(commands, new EtcdCommandDescriptor("ls", "ls [prefix]",
                "List keys under a prefix"));
        add(commands, new EtcdCommandDescriptor("status", "status",
                "Show endpoint status"));
        add(commands, new EtcdCommandDescriptor("member", "member list",
                "List cluster members"));
        add(commands, new EtcdCommandDescriptor("version", "version",
                "Show server and cluster version"));
        add(commands, new EtcdCommandDescriptor("lease", "lease grant <ttl> | revoke <id> | timetolive <id>",
                "Manage leases"));
        add(commands, new EtcdCommandDescriptor("alarm", "alarm list",
                "List alarms"));
        add(commands, new EtcdCommandDescriptor("help", "help [command]",
                "Show command help"));
        add(commands, new EtcdCommandDescriptor("clear", "clear",
                "Clear the terminal screen"));
        return Collections.unmodifiableMap(commands);
    }

    /**
     * 添加命令
     *
     * @param commands   命令映射
     * @param descriptor 命令元数据
     */
    private static void add(Map<String, EtcdCommandDescriptor> commands, EtcdCommandDescriptor descriptor) {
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
    public static Optional<EtcdCommandDescriptor> find(String command) {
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
    public static Collection<EtcdCommandDescriptor> commands() {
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
    public static List<EtcdCommandDescriptor> findCommands(String prefix) {
        String normalizedPrefix = normalize(prefix);
        List<EtcdCommandDescriptor> result = new ArrayList<>();
        for (EtcdCommandDescriptor descriptor : COMMANDS.values()) {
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