package cn.oyzh.easyshell.terminal.resp;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.resp.ShellRespClient;
import cn.oyzh.easyshell.resp.ShellRespCommandDocument;
import cn.oyzh.easyshell.resp.ShellRespCommandInfo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * 从 Resp COMMAND/INFO/DOCS 动态发现命令，避免维护命令类和参数硬编码。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public final class RespCommandRegistry {

    /** 以规范化命令名称索引的命令元数据。 */
    private final Map<String, RespCommandDescriptor> commands;

    /**
     * 构造RespCommandRegistry实例
     *
     * @param commands 参数
     */
    private RespCommandRegistry(Map<String, RespCommandDescriptor> commands) {
        this.commands = Map.copyOf(commands);
    }

    /**
     * 从 Resp 服务端加载命令元数据。
     *
     * @param client Resp 客户端
     * @return 命令注册表
     */
    public static RespCommandRegistry load(ShellRespClient client) {
        Map<String, ShellRespCommandInfo> info = client.commandInfoView();
        Map<String, ShellRespCommandDocument> docs;
        try {
            docs = client.commandDocsView();
        } catch (Exception ex) {
            docs = Map.of();
        }
        return from(info, docs);
    }

    /**
     * 使用 {@code COMMAND} 返回值创建命令注册表。
     *
     * @param info Resp 命令信息
     * @return 命令注册表
     */
    public static RespCommandRegistry from(Map<String, ShellRespCommandInfo> info) {
        return from(info, Map.of());
    }

    /**
     * 使用命令信息和文档创建命令注册表。
     *
     * @param info Resp 命令信息
     * @param docs Resp 命令文档
     * @return 命令注册表
     */
    public static RespCommandRegistry from(Map<String, ShellRespCommandInfo> info, Map<String, ShellRespCommandDocument> docs) {
        Map<String, ShellRespCommandInfo> flat = new LinkedHashMap<>();
        Map<String, List<String>> paths = new LinkedHashMap<>();
        for (Map.Entry<String, ShellRespCommandInfo> entry : info.entrySet()) {
            collect(name(entry.getKey(), entry.getValue()), entry.getValue(), flat, paths);
        }
        Map<String, RespCommandDescriptor> result = new TreeMap<>();
        for (List<String> words : paths.values()) {
            String rootKey = normalize(words.getFirst());
            if (!result.containsKey(rootKey)) {
                result.put(rootKey, buildDescriptor(List.of(words.getFirst()), flat, paths, docs));
            }
        }
        return new RespCommandRegistry(result);
    }

    /**
     * 获取全部命令元数据。
     *
     * @return 命令元数据集合
     */
    public Collection<RespCommandDescriptor> commands() {
        return this.commands.values();
    }

    /**
     * 获取排序后的命令名称。
     *
     * @return 命令名称列表
     */
    public List<String> commandNames() {
        return this.commands.values().stream().map(RespCommandDescriptor::displayName).sorted().toList();
    }

    /**
     * 按命令及子命令路径查找元数据。
     *
     * @param tokens 命令词组
     * @return 最接近输入的命令元数据，未找到时返回 {@code null}
     */
    public RespCommandDescriptor find(List<String> tokens) {
        if (CollectionUtil.isEmpty(tokens)) {
            return null;
        }
        RespCommandDescriptor current = this.commands.get(normalize(tokens.getFirst()));
        for (int index = 1; current != null && index < tokens.size(); index++) {
            RespCommandDescriptor next = current.subcommands().get(normalize(tokens.get(index)));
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
    public List<RespCommandDescriptor> complete(List<String> tokens) {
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
        RespCommandDescriptor parent = this.find(parts.subList(0, parts.size() - 1));
        if (parent == null) {
            return List.of();
        }
        String prefix = normalize(parts.getLast());
        return parent.subcommands().values().stream()
                .filter(command -> normalize(command.name()).startsWith(prefix))
                .toList();
    }

    /**
     * 收集扁平及嵌套命令路径元数据。
     *
     * @param fullName 完整命令名称
     * @param info     命令信息
     * @param flat     扁平化命令信息
     * @param paths    规范化完整命令名到命令词列表的映射
     */
    private static void collect(String fullName, ShellRespCommandInfo info,
                                Map<String, ShellRespCommandInfo> flat, Map<String, List<String>> paths) {
        if (StringUtil.isBlank(fullName)) {
            return;
        }
        String displayName = String.join(" ", fullName.trim().split("\\s+"));
        List<String> words = List.of(displayName.split("\\s+"));
        String normalized = normalize(displayName);
        flat.putIfAbsent(normalized, info);
        paths.putIfAbsent(normalized, words);
        if (info.getSubcommands() != null) {
            for (Map.Entry<String, ShellRespCommandInfo> entry : info.getSubcommands().entrySet()) {
                collect(displayName + " " + name(entry.getKey(), entry.getValue()), entry.getValue(), flat, paths);
            }
        }
    }

    /**
     * 递归构建命令及子命令元数据。
     * <p>
     * 部分服务端（如 Dragonfly）的 COMMAND 返回中，带空格的子命令是扁平条目而非嵌套数组，
     * 因此按命令路径前缀重新组装子命令树，同时兼容原生嵌套结构。
     *
     * @param path  当前命令路径
     * @param flat  扁平化命令信息
     * @param paths 规范化完整命令名到命令词列表的映射
     * @param docs  命令文档
     * @return 命令元数据
     */
    private static RespCommandDescriptor buildDescriptor(List<String> path, Map<String, ShellRespCommandInfo> flat,
                                                          Map<String, List<String>> paths,
                                                          Map<String, ShellRespCommandDocument> docs) {
        String displayName = String.join(" ", path);
        String normalized = normalize(displayName);
        ShellRespCommandInfo info = flat.get(normalized);
        ShellRespCommandDocument document = docs.get(normalized);
        Map<String, RespCommandDescriptor> subcommands = new LinkedHashMap<>();
        for (List<String> words : paths.values()) {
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
        return new RespCommandDescriptor(
                displayName,
                path,
                info == null ? -1 : info.getArity(),
                info == null ? List.of() : info.getFlags(),
                info == null ? 0 : info.getFirstKey(),
                info == null ? 0 : info.getLastKey(),
                info == null ? 0 : info.getStep(),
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
     * 优先使用 Resp 返回的正式命令名称。
     *
     * @param key  注册表键
     * @param info 命令信息
     * @return 命令名称
     */
    private static String name(String key, ShellRespCommandInfo info) {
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
