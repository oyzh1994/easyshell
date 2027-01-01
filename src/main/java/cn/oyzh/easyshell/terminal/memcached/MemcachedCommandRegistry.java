package cn.oyzh.easyshell.terminal.memcached;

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
 * memcached 终端与查询命令注册表
 *
 * @author oyzh
 * @since 2027-01-01
 */
public final class MemcachedCommandRegistry {

    /**
     * 命令别名
     */
    private static final Map<String, String> ALIASES = Map.of(
            "get", "get",
            "gets", "gets",
            "del", "delete",
            "rm", "delete",
            "ls", "keys",
            "keylist", "keys",
            "flushall", "flush_all"
    );

    /**
     * 全部命令元数据
     */
    private static final Map<String, MemcachedCommandDescriptor> COMMANDS = loadCommands();

    /**
     * 私有构造，禁止实例化
     */
    private MemcachedCommandRegistry() {
    }

    /**
     * 加载命令元数据
     *
     * @return 命令元数据映射
     */
    private static Map<String, MemcachedCommandDescriptor> loadCommands() {
        Map<String, MemcachedCommandDescriptor> commands = new TreeMap<>();
        add(commands, new MemcachedCommandDescriptor("get", "get <key> [key ...]",
                "Get values by one or more keys"));
        add(commands, new MemcachedCommandDescriptor("gets", "gets <key> [key ...]",
                "Get values with CAS tokens"));
        add(commands, new MemcachedCommandDescriptor("set", "set <key> <value> [--exptime seconds|-e seconds] [--flags N|-f N]",
                "Store a value"));
        add(commands, new MemcachedCommandDescriptor("add", "add <key> <value> [--exptime seconds|-e seconds] [--flags N|-f N]",
                "Store only if the key does not exist"));
        add(commands, new MemcachedCommandDescriptor("replace", "replace <key> <value> [--exptime seconds|-e seconds] [--flags N|-f N]",
                "Store only if the key exists"));
        add(commands, new MemcachedCommandDescriptor("append", "append <key> <value>",
                "Append a value to an existing key"));
        add(commands, new MemcachedCommandDescriptor("prepend", "prepend <key> <value>",
                "Prepend a value to an existing key"));
        add(commands, new MemcachedCommandDescriptor("cas", "cas <key> <value> --cas token [--exptime seconds|-e seconds] [--flags N|-f N]",
                "Store a value if the CAS token matches"));
        add(commands, new MemcachedCommandDescriptor("delete", "delete <key>",
                "Delete a key"));
        add(commands, new MemcachedCommandDescriptor("incr", "incr <key> <delta>",
                "Increment a numeric value"));
        add(commands, new MemcachedCommandDescriptor("decr", "decr <key> <delta>",
                "Decrement a numeric value"));
        add(commands, new MemcachedCommandDescriptor("touch", "touch <key> <exptime>",
                "Update a key expiration time (seconds, 0 means never expire)"));
        add(commands, new MemcachedCommandDescriptor("stats", "stats [general|settings|items|slabs|sizes|reset|<arg>]",
                "Show server statistics"));
        add(commands, new MemcachedCommandDescriptor("version", "version",
                "Show server version"));
        add(commands, new MemcachedCommandDescriptor("flush_all", "flush_all [delay]",
                "Invalidate all items immediately or after delay seconds"));
        add(commands, new MemcachedCommandDescriptor("keys", "keys [limit]",
                "List keys (lru_crawler metadump, fallback stats cachedump)"));
        add(commands, new MemcachedCommandDescriptor("verbosity", "verbosity <level>",
                "Set server verbosity level"));
        add(commands, new MemcachedCommandDescriptor("help", "help [command]",
                "Show command help"));
        add(commands, new MemcachedCommandDescriptor("clear", "clear",
                "Clear the terminal screen"));
        return Collections.unmodifiableMap(commands);
    }

    /**
     * 添加命令
     *
     * @param commands   命令映射
     * @param descriptor 命令元数据
     */
    private static void add(Map<String, MemcachedCommandDescriptor> commands, MemcachedCommandDescriptor descriptor) {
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
    public static Optional<MemcachedCommandDescriptor> find(String command) {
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
    public static Collection<MemcachedCommandDescriptor> commands() {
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
    public static List<MemcachedCommandDescriptor> findCommands(String prefix) {
        String normalizedPrefix = normalize(prefix);
        List<MemcachedCommandDescriptor> result = new ArrayList<>();
        for (MemcachedCommandDescriptor descriptor : COMMANDS.values()) {
            if (normalize(descriptor.name()).startsWith(normalizedPrefix)) {
                result.add(descriptor);
            }
        }
        return result;
    }

    /**
     * 获取命令别名映射（只读）
     *
     * @return 别名映射
     */
    public static Map<String, String> aliases() {
        return new LinkedHashMap<>(ALIASES);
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
