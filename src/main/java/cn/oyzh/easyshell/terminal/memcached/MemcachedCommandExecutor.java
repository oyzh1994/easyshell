package cn.oyzh.easyshell.terminal.memcached;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.memcached.ShellMemcachedKeyItem;
import cn.oyzh.easyshell.dto.memcached.ShellMemcachedValue;
import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.easyshell.memcached.ShellMemcachedUtil;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * memcached 命令执行器，供查询标签页、终端与 LLM 工具共用
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class MemcachedCommandExecutor {

    /**
     * 执行命令
     *
     * @param client memcached客户端
     * @param args   命令参数
     * @return 命令输出
     * @throws Exception 执行失败
     */
    public String execute(ShellMemcachedClient client, List<String> args) throws Exception {
        return this.executeResult(client, args).getOutput();
    }

    /**
     * 解析并执行一行命令
     *
     * @param client memcached客户端
     * @param line   命令行
     * @return 命令结果
     * @throws Exception 执行失败
     */
    public MemcachedCommandResult executeLine(ShellMemcachedClient client, String line) throws Exception {
        List<String> args = MemcachedCommandTokenizer.tokenize(line);
        if (CollectionUtil.isEmpty(args)) {
            return new MemcachedCommandResult();
        }
        return this.executeResult(client, args);
    }

    /**
     * 执行命令并返回结构化结果
     *
     * @param client memcached客户端
     * @param args   命令参数
     * @return 命令结果
     * @throws Exception 执行失败
     */
    public MemcachedCommandResult executeResult(ShellMemcachedClient client, List<String> args) throws Exception {
        if (client == null) {
            throw new IllegalStateException("Memcached client is not connected");
        }
        if (CollectionUtil.isEmpty(args)) {
            throw new IllegalArgumentException("No command entered");
        }
        String original = args.getFirst();
        String command = MemcachedCommandRegistry.canonical(original);
        List<String> rest = args.subList(1, args.size());
        MemcachedCommandResult result = new MemcachedCommandResult();
        result.setCommand(command);
        switch (command) {
            case "get" -> this.get(client, rest, result, false);
            case "gets" -> this.get(client, rest, result, true);
            case "set" -> this.store(client, rest, result, "set");
            case "add" -> this.store(client, rest, result, "add");
            case "replace" -> this.store(client, rest, result, "replace");
            case "append" -> this.store(client, rest, result, "append");
            case "prepend" -> this.store(client, rest, result, "prepend");
            case "cas" -> this.cas(client, rest, result);
            case "delete" -> this.delete(client, rest, result);
            case "incr" -> this.incrDecr(client, rest, result, "incr");
            case "decr" -> this.incrDecr(client, rest, result, "decr");
            case "touch" -> this.touch(client, rest, result);
            case "stats" -> this.stats(client, rest, result);
            case "version" -> this.version(client, result);
            case "flush_all" -> this.flushAll(client, rest, result);
            case "keys" -> this.keys(client, rest, result);
            case "verbosity" -> this.verbosity(client, rest, result);
            case "help" -> result.setOutput(MemcachedHelpCommandHandler.render(String.join(" ", args)));
            case "clear" -> result.setOutput("");
            default -> throw new IllegalArgumentException("Unknown command: " + original);
        }
        return result;
    }

    /**
     * 查询键值
     *
     * @param client memcached客户端
     * @param args   参数
     * @param result 命令结果
     * @param withCas 是否包含cas
     */
    private void get(ShellMemcachedClient client, List<String> args, MemcachedCommandResult result, boolean withCas) {
        if (args.isEmpty()) {
            throw new IllegalArgumentException("Usage: " + this.usage(withCas ? "gets" : "get"));
        }
        for (String arg : args) {
            if (arg.startsWith("-") && arg.length() > 1) {
                throw new IllegalArgumentException("Unknown option: " + arg);
            }
        }
        List<ShellMemcachedValue> values = client.getValues(new ArrayList<>(args), withCas);
        result.setTarget(String.join(" ", args));
        result.setValues(values);
        result.setOutput(this.formatValues(values, withCas));
    }

    /**
     * 格式化键值输出
     *
     * @param values  键值列表
     * @param withCas 是否展示cas
     * @return 文本
     */
    private String formatValues(List<ShellMemcachedValue> values, boolean withCas) {
        if (CollectionUtil.isEmpty(values)) {
            return "END";
        }
        StringBuilder builder = new StringBuilder();
        for (ShellMemcachedValue value : values) {
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append(value.getKey()).append(" = ").append(value.valueText());
            if (withCas) {
                builder.append(" (flags=").append(value.getFlags())
                        .append(", cas=").append(value.getCas()).append(')');
            }
        }
        return builder.toString();
    }

    /**
     * 存储类命令（set/add/replace/append/prepend）
     *
     * @param client  memcached客户端
     * @param args    参数
     * @param result  命令结果
     * @param command 命令
     */
    private void store(ShellMemcachedClient client, List<String> args, MemcachedCommandResult result, String command) {
        if (args.size() < 2) {
            throw new IllegalArgumentException("Usage: " + this.usage(command));
        }
        String key = args.get(0);
        String value = args.get(1);
        ShellMemcachedUtil.validateKey(key);
        WriteOptions options = this.parseWriteOptions(args.subList(2, args.size()), false, command);
        result.setTarget(key);
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        switch (command) {
            case "set" -> {
                client.set(key, bytes, options.flags, options.exptime);
                result.setOutput("STORED");
            }
            case "add" -> result.setOutput(client.add(key, bytes, options.flags, options.exptime) ? "STORED" : "NOT_STORED");
            case "replace" -> result.setOutput(client.replace(key, bytes, options.flags, options.exptime) ? "STORED" : "NOT_STORED");
            case "append" -> {
                if (options.hasOptions()) {
                    throw new IllegalArgumentException("append does not support --exptime/--flags/--cas");
                }
                result.setOutput(client.append(key, bytes) ? "STORED" : "NOT_STORED");
            }
            case "prepend" -> {
                if (options.hasOptions()) {
                    throw new IllegalArgumentException("prepend does not support --exptime/--flags/--cas");
                }
                result.setOutput(client.prepend(key, bytes) ? "STORED" : "NOT_STORED");
            }
            default -> throw new IllegalArgumentException("Unknown store command: " + command);
        }
    }

    /**
     * cas存储命令
     *
     * @param client memcached客户端
     * @param args   参数
     * @param result 命令结果
     */
    private void cas(ShellMemcachedClient client, List<String> args, MemcachedCommandResult result) {
        if (args.size() < 2) {
            throw new IllegalArgumentException("Usage: " + this.usage("cas"));
        }
        String key = args.get(0);
        String value = args.get(1);
        ShellMemcachedUtil.validateKey(key);
        WriteOptions options = this.parseWriteOptions(args.subList(2, args.size()), true, "cas");
        result.setTarget(key);
        boolean stored = client.cas(key, value.getBytes(StandardCharsets.UTF_8), options.flags, options.exptime, options.cas);
        result.setOutput(stored ? "STORED" : "NOT_STORED");
    }

    /**
     * 写命令选项
     *
     * @param args        选项参数
     * @param casRequired 是否要求cas
     * @param command     命令名
     * @return 选项
     */
    private WriteOptions parseWriteOptions(List<String> args, boolean casRequired, String command) {
        WriteOptions options = new WriteOptions();
        for (int i = 0; i < args.size(); i++) {
            String arg = args.get(i);
            String lower = arg.toLowerCase(Locale.ROOT);
            if ("--exptime".equals(lower) || "-e".equals(lower)) {
                if (++i >= args.size()) {
                    throw new IllegalArgumentException("Missing value for " + arg);
                }
                options.exptime = this.parseInt(args.get(i), arg, true);
            } else if (lower.startsWith("--exptime=")) {
                options.exptime = this.parseInt(arg.substring("--exptime=".length()), "--exptime", true);
            } else if ("--flags".equals(lower) || "-f".equals(lower)) {
                if (++i >= args.size()) {
                    throw new IllegalArgumentException("Missing value for " + arg);
                }
                options.flags = this.parseInt(args.get(i), arg, true);
            } else if (lower.startsWith("--flags=")) {
                options.flags = this.parseInt(arg.substring("--flags=".length()), "--flags", true);
            } else if ("--cas".equals(lower)) {
                if (++i >= args.size()) {
                    throw new IllegalArgumentException("Missing value for " + arg);
                }
                options.cas = this.parseLong(args.get(i), arg, true);
            } else if (lower.startsWith("--cas=")) {
                options.cas = this.parseLong(arg.substring("--cas=".length()), "--cas", true);
            } else if (arg.startsWith("-")) {
                throw new IllegalArgumentException("Unknown option: " + arg);
            } else {
                throw new IllegalArgumentException("Unexpected argument: " + arg);
            }
        }
        if (casRequired && options.cas == null) {
            throw new IllegalArgumentException("Missing value for --cas");
        }
        if ("set".equals(command) || "add".equals(command) || "replace".equals(command) || "cas".equals(command)) {
            if (options.exptime < 0) {
                throw new IllegalArgumentException("--exptime must not be negative");
            }
        }
        return options;
    }

    /**
     * 解析整数
     *
     * @param text      文本
     * @param name      名称
     * @param nonNegative 是否非负
     * @return 整数
     */
    private int parseInt(String text, String name, boolean nonNegative) {
        try {
            int value = Integer.parseInt(text);
            if (nonNegative && value < 0) {
                throw new IllegalArgumentException(name + " must not be negative");
            }
            return value;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid value for " + name + ": " + text);
        }
    }

    /**
     * 解析长整数
     *
     * @param text        文本
     * @param name        名称
     * @param nonNegative 是否非负
     * @return 长整数
     */
    private long parseLong(String text, String name, boolean nonNegative) {
        try {
            long value = Long.parseLong(text);
            if (nonNegative && value < 0) {
                throw new IllegalArgumentException(name + " must not be negative");
            }
            return value;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid value for " + name + ": " + text);
        }
    }

    /**
     * 删除命令
     *
     * @param client memcached客户端
     * @param args   参数
     * @param result 命令结果
     */
    private void delete(ShellMemcachedClient client, List<String> args, MemcachedCommandResult result) {
        if (args.size() != 1) {
            throw new IllegalArgumentException("Usage: " + this.usage("delete"));
        }
        String key = args.get(0);
        if (key.startsWith("-") && key.length() > 1) {
            throw new IllegalArgumentException("Unknown option: " + key);
        }
        result.setTarget(key);
        result.setOutput(client.delete(key) ? "DELETED" : "NOT_FOUND");
    }

    /**
     * incr/decr命令
     *
     * @param client  memcached客户端
     * @param args    参数
     * @param result  命令结果
     * @param command 命令
     */
    private void incrDecr(ShellMemcachedClient client, List<String> args, MemcachedCommandResult result, String command) {
        if (args.size() != 2) {
            throw new IllegalArgumentException("Usage: " + this.usage(command));
        }
        String key = args.get(0);
        long delta = this.parseLong(args.get(1), "<delta>", true);
        result.setTarget(key);
        Long value = "incr".equals(command) ? client.incr(key, delta) : client.decr(key, delta);
        result.setOutput(value == null ? "NOT_FOUND" : String.valueOf(value));
    }

    /**
     * touch命令
     *
     * @param client memcached客户端
     * @param args   参数
     * @param result 命令结果
     */
    private void touch(ShellMemcachedClient client, List<String> args, MemcachedCommandResult result) {
        if (args.size() != 2) {
            throw new IllegalArgumentException("Usage: " + this.usage("touch"));
        }
        String key = args.get(0);
        int exptime = this.parseInt(args.get(1), "<exptime>", true);
        result.setTarget(key);
        result.setOutput(client.touch(key, exptime) ? "TOUCHED" : "NOT_FOUND");
    }

    /**
     * stats命令
     *
     * @param client memcached客户端
     * @param args   参数
     * @param result 命令结果
     */
    private void stats(ShellMemcachedClient client, List<String> args, MemcachedCommandResult result) {
        if (args.size() > 1) {
            throw new IllegalArgumentException("Usage: " + this.usage("stats"));
        }
        String type = args.isEmpty() ? "general" : args.getFirst().toLowerCase(Locale.ROOT);
        if ("reset".equals(type)) {
            client.statsReset();
            result.setTarget("reset");
            result.setOutput("RESET");
            return;
        }
        Map<String, String> stats;
        if ("general".equals(type) || "default".equals(type)) {
            stats = client.stats();
            result.setStatsType("general");
        } else if ("settings".equals(type) || "items".equals(type) || "slabs".equals(type) || "sizes".equals(type)) {
            stats = client.stats(type);
            result.setStatsType(type);
        } else {
            if (type.startsWith("-")) {
                throw new IllegalArgumentException("Unknown option: " + type);
            }
            stats = client.stats(type);
            result.setStatsType(type);
        }
        result.setTarget(type);
        result.setStats(stats);
        StringBuilder builder = new StringBuilder();
        for (Map.Entry<String, String> entry : stats.entrySet()) {
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append("STAT ").append(entry.getKey()).append(' ').append(entry.getValue());
        }
        result.setOutput(builder.toString());
    }

    /**
     * version命令
     *
     * @param client memcached客户端
     * @param result 命令结果
     */
    private void version(ShellMemcachedClient client, MemcachedCommandResult result) {
        String version = client.version();
        result.setVersion(version);
        result.setTarget(version);
        result.setOutput("VERSION " + version);
    }

    /**
     * flush_all命令
     *
     * @param client memcached客户端
     * @param args   参数
     * @param result 命令结果
     */
    private void flushAll(ShellMemcachedClient client, List<String> args, MemcachedCommandResult result) {
        if (args.size() > 1) {
            throw new IllegalArgumentException("Usage: " + this.usage("flush_all"));
        }
        int delay = args.isEmpty() ? 0 : this.parseInt(args.getFirst(), "<delay>", true);
        result.setTarget(String.valueOf(delay));
        result.setOutput(client.flushAll(delay) ? "OK" : "FAILED");
    }

    /**
     * keys命令
     *
     * @param client memcached客户端
     * @param args   参数
     * @param result 命令结果
     */
    private void keys(ShellMemcachedClient client, List<String> args, MemcachedCommandResult result) {
        if (args.size() > 1) {
            throw new IllegalArgumentException("Usage: " + this.usage("keys"));
        }
        int limit = args.isEmpty() ? 0 : this.parseInt(args.getFirst(), "<limit>", true);
        List<ShellMemcachedKeyItem> keys = client.keyList(limit);
        result.setKeys(keys);
        StringBuilder builder = new StringBuilder();
        for (ShellMemcachedKeyItem item : keys) {
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append(item.getKey());
        }
        result.setOutput(builder.length() == 0 ? "END" : builder.toString());
    }

    /**
     * verbosity命令
     *
     * @param client memcached客户端
     * @param args   参数
     * @param result 命令结果
     */
    private void verbosity(ShellMemcachedClient client, List<String> args, MemcachedCommandResult result) {
        if (args.size() != 1) {
            throw new IllegalArgumentException("Usage: " + this.usage("verbosity"));
        }
        int level = this.parseInt(args.getFirst(), "<level>", true);
        client.verbosity(level);
        result.setTarget(String.valueOf(level));
        result.setOutput("OK");
    }

    /**
     * 获取命令用法
     *
     * @param command 命令名
     * @return 用法
     */
    private String usage(String command) {
        return MemcachedCommandRegistry.find(command).map(MemcachedCommandDescriptor::usage).orElse(command);
    }

    /**
     * 写命令选项
     */
    private static class WriteOptions {
        /**
         * 标志位
         */
        private int flags;

        /**
         * 过期时间
         */
        private int exptime;

        /**
         * cas值
         */
        private Long cas;

        /**
         * 是否包含选项
         *
         * @return 结果
         */
        private boolean hasOptions() {
            return this.flags != 0 || this.exptime != 0 || this.cas != null;
        }
    }
}
