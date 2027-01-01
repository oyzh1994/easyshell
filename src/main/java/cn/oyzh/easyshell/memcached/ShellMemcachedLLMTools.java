package cn.oyzh.easyshell.memcached;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.memcached.ShellMemcachedInfo;
import cn.oyzh.easyshell.dto.memcached.ShellMemcachedKeyItem;
import cn.oyzh.easyshell.dto.memcached.ShellMemcachedValue;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.LLMUtil;
import cn.oyzh.easyshell.llm.tool.LLMTools;
import cn.oyzh.easyshell.terminal.memcached.MemcachedCommandExecutor;
import cn.oyzh.easyshell.terminal.memcached.MemcachedCommandTokenizer;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * memcached LLM 工具。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedLLMTools implements LLMTools {

    /**
     * memcached 客户端
     */
    private ShellMemcachedClient client;

    /**
     * 命令执行器
     */
    private final MemcachedCommandExecutor commandExecutor = new MemcachedCommandExecutor();

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellMemcachedClient client) {
        this.client = client;
    }

    /**
     * 获取连接信息
     *
     * @return 连接信息
     */
    @Tool(name = "memcached_get_connection_info",
            value = "Get non-sensitive metadata for the bound memcached connection: name, endpoint, state and "
                    + "read-only mode. Credentials are never returned.")
    public String getConnectionInfo() {
        if (this.client == null) {
            return "memcached client is unavailable.";
        }
        ShellConnect connect = this.client.getShellConnect();
        StringBuilder result = new StringBuilder();
        result.append("name: ").append(value(connect == null ? null : connect.getName())).append('\n');
        result.append("endpoint: ").append(value(this.client.endpoint())).append('\n');
        result.append("state: ").append(value(this.client.stateProperty() == null ? null : this.client.stateProperty().get())).append('\n');
        result.append("readonly: ").append(connect != null && connect.isReadonly()).append('\n');
        result.append("ssl: ").append(connect != null && connect.isSSLMode());
        return result.toString();
    }

    /**
     * 获取服务端版本
     *
     * @return 服务端版本
     */
    @Tool(name = "memcached_get_version", value = "Get the memcached server version string.")
    public String getVersion() {
        if (this.client == null) {
            return "memcached client is unavailable.";
        }
        try {
            return "version: " + value(this.client.version());
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 获取统计信息
     *
     * @param section 统计分类
     * @return 统计文本
     */
    @Tool(name = "memcached_get_stats",
            value = "Get memcached statistics. section can be general (default), settings, items, slabs or sizes.")
    public String getStats(
            @P(name = "section", value = "Statistics section: general, settings, items, slabs or sizes", required = false) String section) {
        if (this.client == null) {
            return "memcached client is unavailable.";
        }
        try {
            String type = StringUtil.isBlank(section) ? "general" : section.trim();
            if ("reset".equalsIgnoreCase(type)) {
                return "Execution failed: stats reset is a write operation; use memcached_execute_command if the user explicitly requested it.";
            }
            Map<String, String> stats;
            if ("general".equalsIgnoreCase(type)) {
                stats = this.client.stats();
            } else if ("settings".equalsIgnoreCase(type) || "items".equalsIgnoreCase(type)
                    || "slabs".equalsIgnoreCase(type) || "sizes".equalsIgnoreCase(type)) {
                stats = this.client.stats(type.toLowerCase());
            } else {
                return "Execution failed: unsupported stats section: " + type;
            }
            StringBuilder builder = new StringBuilder();
            for (Map.Entry<String, String> entry : stats.entrySet()) {
                if (builder.length() > 0) {
                    builder.append('\n');
                }
                builder.append(entry.getKey()).append(" = ").append(entry.getValue());
            }
            return builder.length() == 0 ? "No statistics returned." : this.truncate(builder.toString());
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 列出键
     *
     * @param limit   数量上限
     * @param keyword 关键字过滤
     * @return 键列表文本
     */
    @Tool(name = "memcached_list_keys",
            value = "List memcached keys (metadata only, no values) using lru_crawler metadump with stats cachedump fallback. "
                    + "Supports optional keyword substring filter and limit.")
    public String listKeys(
            @P(name = "limit", value = "Maximum number of keys to return, 0 means unlimited", required = false) Integer limit,
            @P(name = "keyword", value = "Optional case-sensitive substring filter on key name", required = false) String keyword) {
        if (this.client == null) {
            return "memcached client is unavailable.";
        }
        try {
            int max = limit == null || limit < 0 ? 0 : limit;
            List<ShellMemcachedKeyItem> keys = this.client.keyList(max);
            StringBuilder builder = new StringBuilder();
            int count = 0;
            for (ShellMemcachedKeyItem item : keys) {
                if (StringUtil.isNotEmpty(keyword) && (item.getKey() == null || !item.getKey().contains(keyword))) {
                    continue;
                }
                if (builder.length() > 0) {
                    builder.append('\n');
                }
                builder.append(item.getKey());
                builder.append(" (size=").append(item.getSize());
                if (item.getTtlSeconds() != null) {
                    builder.append(", ttl=").append(item.getTtlSeconds());
                }
                builder.append(')');
                count++;
            }
            return count == 0 ? "No keys found." : this.truncate(builder.toString());
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 读取键值
     *
     * @param key 键
     * @return 键值文本
     */
    @Tool(name = "memcached_get_key",
            value = "Get a single memcached item: value, flags, CAS token, size and TTL. Large values are truncated.")
    public String getKey(@P(name = "key", value = "Memcached key name") String key) {
        if (this.client == null) {
            return "memcached client is unavailable.";
        }
        if (StringUtil.isEmpty(key)) {
            return "Key is required.";
        }
        try {
            ShellMemcachedValue value = this.client.load(key);
            if (value == null) {
                return "Key not found: " + key;
            }
            StringBuilder result = new StringBuilder();
            result.append("key: ").append(value.getKey()).append('\n');
            result.append("flags: ").append(value.getFlags()).append('\n');
            result.append("cas: ").append(value.hasCas() ? value.getCas() : "-").append('\n');
            result.append("bytes: ").append(value.valueSize()).append('\n');
            result.append("ttl: ").append(value.getTtlSeconds() == null ? "-" : value.getTtlSeconds()).append('\n');
            result.append("value:\n").append(this.truncate(this.cell(value.valueText())));
            return result.toString();
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 写入键值
     *
     * @param key     键
     * @param value   值
     * @param exptime 过期时间（秒）
     * @param flags   标志位
     * @return 执行结果
     */
    @Tool(name = "memcached_set_key",
            value = "Store a value into memcached with set. exptime is seconds (0 means never expire); flags is optional.")
    public String setKey(
            @P(name = "key", value = "Memcached key name") String key,
            @P(name = "value", value = "Value text (UTF-8)") String value,
            @P(name = "exptime", value = "Expiration time in seconds, 0 means never expire", required = false) Integer exptime,
            @P(name = "flags", value = "Client flags, defaults to 0", required = false) Integer flags) {
        if (this.client == null) {
            return "memcached client is unavailable.";
        }
        try {
            if (StringUtil.isEmpty(key)) {
                return "Key is required.";
            }
            int exp = exptime == null ? 0 : exptime;
            int flg = flags == null ? 0 : flags;
            this.client.set(key, value == null ? new byte[0] : value.getBytes(StandardCharsets.UTF_8), flg, exp);
            return "STORED";
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 删除键
     *
     * @param key 键
     * @return 执行结果
     */
    @Tool(name = "memcached_delete_key", value = "Delete a key from memcached.")
    public String deleteKey(@P(name = "key", value = "Memcached key name") String key) {
        if (this.client == null) {
            return "memcached client is unavailable.";
        }
        try {
            if (StringUtil.isEmpty(key)) {
                return "Key is required.";
            }
            return this.client.delete(key) ? "DELETED" : "NOT_FOUND";
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 执行终端命令
     *
     * @param command 命令
     * @return 结果
     */
    @Tool(name = "memcached_execute_command",
            value = "Execute one memcached terminal command on the bound connection. Supported commands: "
                    + "get/gets <key> [key ...], set/add/replace <key> <value> [--exptime seconds] [--flags N], "
                    + "append/prepend <key> <value>, cas <key> <value> --cas token, delete <key>, incr/decr <key> <delta>, "
                    + "touch <key> <exptime>, stats [general|settings|items|slabs|sizes|reset], version, flush_all [delay], "
                    + "keys [limit], verbosity <level>, help [command].")
    public String executeCommand(
            @P(name = "command", value = "memcached command without shell prompt") String command) {
        if (this.client == null) {
            return "memcached client is unavailable.";
        }
        if (StringUtil.isBlank(command)) {
            return "Command is required.";
        }
        try {
            String input = command.strip();
            if (input.endsWith(";")) {
                input = input.substring(0, input.length() - 1).stripTrailing();
            }
            List<String> args = MemcachedCommandTokenizer.tokenize(input);
            if (args.isEmpty()) {
                return "Command is required.";
            }
            String result = this.commandExecutor.execute(this.client, args);
            return StringUtil.isBlank(result) ? "OK" : this.truncate(result);
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 获取值文本
     *
     * @param value 值
     * @return 文本
     */
    private String value(Object value) {
        if (value == null) {
            return "-";
        }
        String text = String.valueOf(value);
        return StringUtil.isBlank(text) ? "-" : text;
    }

    /**
     * 截断单元格文本
     *
     * @param value 文本
     * @return 结果
     */
    private String cell(String value) {
        if (value == null) {
            return "";
        }
        int maxCellChars = 4096;
        return value.length() <= maxCellChars ? value : value.substring(0, maxCellChars) + "\n... value truncated";
    }

    /**
     * 截断输出
     *
     * @param value 文本
     * @return 结果
     */
    private String truncate(String value) {
        if (value == null) {
            return "";
        }
        int maxChars = 64 * 1024;
        return value.length() <= maxChars ? value : value.substring(0, maxChars) + "\n... output truncated";
    }

    /**
     * 格式化异常
     *
     * @param ex 异常
     * @return 结果
     */
    private String failure(Exception ex) {
        String message = ex == null ? null : ex.getMessage();
        return "Execution failed: " + (StringUtil.isBlank(message)
                ? (ex == null ? "Unknown error" : ex.getClass().getSimpleName()) : message);
    }

    @Override
    public String systemMessage(LLMExecutionMode executionMode) {
        String base = LLMUtil.readLlmText("memcached_tool.txt");
        String languageRule = LLMUtil.languageSystemMessage();
        String executionModeText = LLMUtil.executionSystemMessage(executionMode);
        return base + "\n\n" + languageRule + "\n\n" + executionModeText;
    }
}
