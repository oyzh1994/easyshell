package cn.oyzh.easyshell.terminal.dragonfly;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyClient;
import redis.clients.jedis.resps.CommandDocument;
import redis.clients.jedis.resps.CommandInfo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * 从 Dragonfly COMMAND/INFO/DOCS 动态发现命令，避免维护命令类和参数硬编码。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public final class DragonflyCommandRegistry {

    /** 以规范化命令名称索引的命令元数据。 */
    private final Map<String, DragonflyCommandDescriptor> commands;

    /**
     * 构造DragonflyCommandRegistry实例
     *
     * @param commands 参数
     */
    private DragonflyCommandRegistry(Map<String, DragonflyCommandDescriptor> commands) {
        this.commands = Map.copyOf(commands);
    }

    /**
     * 从 Dragonfly 服务端加载命令元数据。
     *
     * @param client Dragonfly 客户端
     * @return 命令注册表
     */
    public static DragonflyCommandRegistry load(ShellDragonflyClient client) {
        Map<String, CommandInfo> info = client.commandInfo();
        Map<String, CommandDocument> docs;
        try {
            docs = client.commandDocs();
        } catch (Exception ex) {
            docs = Map.of();
        }
        return from(info, docs);
    }

    /**
     * 使用 {@code COMMAND} 返回值创建命令注册表。
     *
     * @param info Dragonfly 命令信息
     * @return 命令注册表
     */
    public static DragonflyCommandRegistry from(Map<String, CommandInfo> info) {
        return from(info, Map.of());
    }

    /**
     * 使用命令信息和文档创建命令注册表。
     *
     * @param info Dragonfly 命令信息
     * @param docs Dragonfly 命令文档
     * @return 命令注册表
     */
    public static DragonflyCommandRegistry from(Map<String, CommandInfo> info, Map<String, CommandDocument> docs) {
        Map<String, CommandInfo> flat = new LinkedHashMap<>();
        Map<String, List<String>> paths = new LinkedHashMap<>();
        for (Map.Entry<String, CommandInfo> entry : info.entrySet()) {
            String fullName = name(entry.getKey(), entry.getValue()).trim();
            if (fullName.isEmpty()) {
                continue;
            }
            List<String> words = new ArrayList<>(List.of(fullName.split("\\s+")));
            String normalized = normalize(String.join(" ", words));
            flat.put(normalized, entry.getValue());
            paths.put(normalized, words);
        }
        Map<String, DragonflyCommandDescriptor> result = new TreeMap<>();
        for (Map.Entry<String, List<String>> entry : paths.entrySet()) {
            List<String> words = entry.getValue();
            String rootKey = normalize(words.getFirst());
            if (!result.containsKey(rootKey)) {
                List<String> rootPath = new ArrayList<>();
                rootPath.add(words.getFirst());
                result.put(rootKey, buildDescriptor(rootPath, flat, paths, docs));
            }
        }
        return new DragonflyCommandRegistry(result);
    }

    /**
     * 获取全部命令元数据。
     *
     * @return 命令元数据集合
     */
    public Collection<DragonflyCommandDescriptor> commands() {
        return this.commands.values();
    }

    /**
     * 获取排序后的命令名称。
     *
     * @return 命令名称列表
     */
    public List<String> commandNames() {
        return this.commands.values().stream().map(DragonflyCommandDescriptor::displayName).sorted().toList();
    }

    /**
     * 按命令及子命令路径查找元数据。
     *
     * @param tokens 命令词组
     * @return 最接近输入的命令元数据，未找到时返回 {@code null}
     */
    public DragonflyCommandDescriptor find(List<String> tokens) {
        if (CollectionUtil.isEmpty(tokens)) {
            return null;
        }
        DragonflyCommandDescriptor current = this.commands.get(normalize(tokens.getFirst()));
        for (int index = 1; current != null && index < tokens.size(); index++) {
            DragonflyCommandDescriptor next = current.subcommands().get(normalize(tokens.get(index)));
            if (next == null) {
                break;
            }
            current = next;
        }
        return current;
    }

    /**
     * 查找指定前缀的命令或子命令。
     *
     * @param tokens 已输入的命令词组
     * @return 可补全的命令元数据
     */
    public List<DragonflyCommandDescriptor> complete(List<String> tokens) {
        List<String> parts = tokens == null ? List.of() : tokens;
        if (parts.isEmpty()) {
            return new ArrayList<>(this.commands.values());
        }
        if (parts.size() == 1) {
            String prefix = normalize(parts.getFirst());
            return this.commands.values().stream()
                    .filter(command -> normalize(command.name()).startsWith(prefix))
                    .toList();
        }
        DragonflyCommandDescriptor parent = this.find(parts.subList(0, parts.size() - 1));
        if (parent == null) {
            return List.of();
        }
        String prefix = normalize(parts.getLast());
        return parent.subcommands().values().stream()
                .filter(command -> normalize(command.name()).startsWith(prefix))
                .toList();
    }

    /**
     * 递归构建命令及子命令元数据。
     * <p>
     * Dragonfly 的 COMMAND 返回中，带空格的子命令（如 ACL SETUSER）是扁平条目而非嵌套数组，
     * 因此需按命令路径前缀重新组装子命令树。
     *
     * @param path  当前命令路径
     * @param flat  扁平化命令信息（键为规范化的完整命令名）
     * @param paths 规范化完整命令名到原始命令词列表的映射
     * @param docs  命令文档
     * @return 命令元数据
     */
    private static DragonflyCommandDescriptor buildDescriptor(List<String> path, Map<String, CommandInfo> flat,
                                                             Map<String, List<String>> paths,
                                                             Map<String, CommandDocument> docs) {
        String displayName = String.join(" ", path);
        String normalized = normalize(displayName);
        CommandInfo info = flat.get(normalized);
        CommandDocument document = docs.get(normalized);
        Map<String, DragonflyCommandDescriptor> subcommands = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> entry : paths.entrySet()) {
            List<String> words = entry.getValue();
            if (words.size() <= path.size() || !startsWithIgnoreCase(words, path)) {
                continue;
            }
            String next = words.get(path.size());
            String subKey = normalize(next);
            if (!subcommands.containsKey(subKey)) {
                List<String> subPath = new ArrayList<>(path);
                subPath.add(next);
                subcommands.put(subKey, buildDescriptor(subPath, flat, paths, docs));
            }
        }
        if (info != null && info.getSubcommands() != null && !info.getSubcommands().isEmpty()) {
            Map<String, CommandInfo> extraFlat = new LinkedHashMap<>();
            Map<String, List<String>> extraPaths = new LinkedHashMap<>();
            for (Map.Entry<String, CommandInfo> entry : info.getSubcommands().entrySet()) {
                String subName = name(entry.getKey(), entry.getValue());
                List<String> subPath = new ArrayList<>(path);
                subPath.add(subName);
                String subFull = normalize(String.join(" ", subPath));
                extraFlat.putIfAbsent(subFull, entry.getValue());
                extraPaths.putIfAbsent(subFull, subPath);
            }
            flat.putAll(extraFlat);
            paths.putAll(extraPaths);
            for (Map.Entry<String, List<String>> entry : extraPaths.entrySet()) {
                String subKey = normalize(entry.getValue().getLast());
                if (!subcommands.containsKey(subKey)) {
                    subcommands.put(subKey, buildDescriptor(entry.getValue(), flat, paths, docs));
                }
            }
        }
        long arity = info == null ? -1 : info.getArity();
        List<String> flags = info == null ? List.of() : info.getFlags();
        long firstKey = info == null ? 0 : info.getFirstKey();
        long lastKey = info == null ? 0 : info.getLastKey();
        long step = info == null ? 0 : info.getStep();
        return new DragonflyCommandDescriptor(
                displayName,
                path,
                arity,
                flags,
                firstKey,
                lastKey,
                step,
                document == null ? null : document.getSummary(),
                subcommands
        );
    }

    /**
     * 判断命令词列表是否以指定路径开头（忽略大小写）。
     *
     * @param words 命令词列表
     * @param path  命令路径
     * @return 是否匹配
     */
    private static boolean startsWithIgnoreCase(List<String> words, List<String> path) {
        for (int index = 0; index < path.size(); index++) {
            if (!words.get(index).equalsIgnoreCase(path.get(index))) {
                return false;
            }
        }
        return true;
    }

    /**
     * 优先使用 Dragonfly 返回的正式命令名称。
     *
     * @param key  注册表键
     * @param info 命令信息
     * @return 命令名称
     */
    private static String name(String key, CommandInfo info) {
        return StringUtil.isBlank(info.getName()) ? key : info.getName();
    }

    /**
     * 规范化命令名称。
     *
     * @param value 原始名称
     * @return 小写名称
     */
    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }
}
