package cn.oyzh.easyshell.dragonfly;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.llm.LLMDBToolsUtil;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.tool.LLMTools;
import cn.oyzh.easyshell.llm.LLMUtil;
import cn.oyzh.easyshell.terminal.dragonfly.DragonflyCommandDescriptor;
import cn.oyzh.easyshell.terminal.dragonfly.DragonflyCommandExecutor;
import cn.oyzh.easyshell.terminal.dragonfly.DragonflyCommandRegistry;
import cn.oyzh.easyshell.terminal.dragonfly.DragonflyCommandTokenizer;
import cn.oyzh.easyshell.terminal.dragonfly.DragonflyResponseFormatter;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * LLM tools bound to a Dragonfly connection.
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyLLMTools implements LLMTools {

    private int dbIndex;

    private ShellDragonflyClient client;

    private DragonflyCommandRegistry registry;

    private ShellDragonflyCommandSession commandSession;

    private final DragonflyCommandExecutor commandExecutor = new DragonflyCommandExecutor();

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellDragonflyClient client) {
        this.client = client;
    }

    /**
     * 执行命令
     *
     * @param command 命令
     * @return 结果字符串
     */
    @Tool(name = "dragonfly_execute_command", value = "Execute a Dragonfly command on the bound connection")
    public String executeCommand(
            @P(name = "command", value = "Dragonfly command") String command) {
        return this.executeCommand(command, this.dbIndex);
    }

    /**
     * 执行命令
     *
     * @param command 命令
     * @param dbIndex 数据库索引
     * @return 结果字符串
     */
    @Tool(name = "dragonfly_execute_command_in_database", value = "Execute a Dragonfly command on a selected database")
    public String executeCommand(
            @P(name = "command", value = "Dragonfly command") String command,
            @P(name = "dbIndex", value = "Dragonfly database index") int dbIndex) {
        if (this.client == null) {
            return "Dragonfly client is unavailable.";
        }
        if (StringUtil.isBlank(command)) {
            return "Command is required.";
        }
        if (dbIndex < 0) {
            return "Database index must be non-negative.";
        }
        try {
            List<String> args = DragonflyCommandTokenizer.tokenize(command);
            if (args.isEmpty()) {
                return "Command is required.";
            }
            if (this.commandSession != null && this.dbIndex != dbIndex) {
                this.closeCommandSession();
            }
            this.dbIndex = dbIndex;
            DragonflyCommandDescriptor descriptor = this.registry().find(args);
            if (this.client.isReadonly() && this.isWriteCommand(descriptor)) {
                throw new ShellReadonlyOperationException();
            }
            if (this.commandSession == null) {
                this.commandSession = this.client.openCommandSession(this.dbIndex);
            }
            Object response = this.commandExecutor.execute(args, descriptor, this.commandSession);
            if (args.getFirst().equalsIgnoreCase("select") && args.size() == 2) {
                this.dbIndex = Integer.parseInt(args.get(1));
            }
            return DragonflyResponseFormatter.format(response, "\n");
        } catch (Exception ex) {
            this.closeCommandSession();
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 获取服务端信息
     *
     * @param section 参数
     * @return 获取到的服务端信息
     */
    @Tool(name = "dragonfly_get_server_info", value = "Get Dragonfly server information for one INFO section, such as server, clients, memory, stats, or keyspace")
    public String getServerInfo(
            @P(name = "section", value = "Optional INFO section; empty returns the default section") String section) {
        if (this.client == null) {
            return "Dragonfly client is unavailable.";
        }
        try {
            String info = this.client.info(StringUtil.isBlank(section) ? null : section.trim());
            return StringUtil.isBlank(info) ? "OK" : this.truncate(info);
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 获取服务端版本
     *
     * @return 获取到的服务端版本
     */
    @Tool(name = "dragonfly_get_server_version", value = "Get the Dragonfly server version")
    public String getServerVersion() {
        if (this.client == null) {
            return "Dragonfly client is unavailable.";
        }
        try {
            return "serverVersion: " + this.client.getDragonflyVersion();
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 获取列表Databases
     *
     * @return 结果字符串
     */
    @Tool(name = "dragonfly_list_databases", value = "List configured Dragonfly database indexes without selecting them")
    public String listDatabases() {
        if (this.client == null) {
            return "Dragonfly client is unavailable.";
        }
        try {
            int count = this.client.databases();
            List<String> indexes = new ArrayList<>(Math.max(count, 0));
            for (int index = 0; index < count; index++) {
                indexes.add(String.valueOf(index));
            }
            return LLMDBToolsUtil.formatList("dbIndex", indexes, null, 1000);
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 获取数据库信息
     *
     * @param dbIndex 数据库索引
     * @return 获取到的数据库信息
     */
    @Tool(name = "dragonfly_get_database_info", value = "Get read-only statistics for one Dragonfly database")
    public String getDatabaseInfo(
            @P(name = "dbIndex", value = "Dragonfly database index") int dbIndex) {
        if (this.client == null) {
            return "Dragonfly client is unavailable.";
        }
        if (dbIndex < 0) {
            return "Database index must be non-negative.";
        }
        try {
            return "dbIndex: " + dbIndex + "\nkeyCount: " + this.client.dbSize(dbIndex);
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 获取键信息
     *
     * @param dbIndex 数据库索引
     * @param key 键
     * @return 获取到的键信息
     */
    @Tool(name = "dragonfly_get_key_info", value = "Get read-only metadata for one Dragonfly key: type, TTL, memory usage, encoding, reference count, and idle time")
    public String getKeyInfo(
            @P(name = "dbIndex", value = "Dragonfly database index") int dbIndex,
            @P(name = "key", value = "Dragonfly key") String key) {
        if (this.client == null) {
            return "Dragonfly client is unavailable.";
        }
        if (dbIndex < 0) {
            return "Database index must be non-negative.";
        }
        if (StringUtil.isBlank(key)) {
            return "Key is required.";
        }
        try {
            StringBuilder result = new StringBuilder();
            result.append("dbIndex: ").append(dbIndex).append('\n');
            result.append("key: ").append(key).append('\n');
            result.append("type: ").append(this.client.type(dbIndex, key)).append('\n');
            result.append("ttlSeconds: ").append(this.client.ttl(dbIndex, key)).append('\n');
            result.append("pttlMilliseconds: ").append(this.client.pttl(dbIndex, key)).append('\n');
            result.append("memoryUsageBytes: ").append(this.value(this.client.memoryUsage(dbIndex, key))).append('\n');
            result.append("encoding: ").append(this.value(this.client.objectEncoding(dbIndex, key))).append('\n');
            result.append("refCount: ").append(this.value(this.client.objectRefcount(dbIndex, key))).append('\n');
            result.append("idleSeconds: ").append(this.value(this.client.objectIdletime(dbIndex, key)));
            return result.toString();
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 获取列表Commands
     *
     * @param filter 参数
     * @param maxResults 最大值Results
     * @return 结果字符串
     */
    @Tool(name = "dragonfly_list_commands", value = "List Dragonfly commands supported by the connected server")
    public String listCommands(
            @P(name = "filter", value = "Optional case-insensitive command name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        if (this.client == null) {
            return "Dragonfly client is unavailable.";
        }
        try {
            return LLMDBToolsUtil.formatList("command", this.client.commandList(), filter, maxResults);
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 获取值
     *
     * @param value 值
     * @return 结果字符串
     */
    private String value(Object value) {
        return value == null ? "-" : String.valueOf(value);
    }

    /**
     * 截断
     *
     * @param value 值
     * @return 结果字符串
     */
    private String truncate(String value) {
        int maxChars = 64 * 1024;
        return value.length() <= maxChars ? value : value.substring(0, maxChars) + "\n... output truncated";
    }

    /**
     * 获取registry
     *
     * @return 处理结果
     */
    private DragonflyCommandRegistry registry() {
        if (this.registry == null) {
            try {
                this.registry = DragonflyCommandRegistry.load(this.client);
            } catch (Exception ex) {
                this.registry = DragonflyCommandRegistry.from(Map.of());
            }
        }
        return this.registry;
    }

    /**
     * 判断是否为写入命令
     *
     * @param descriptor 参数
     * @return 是否满足条件
     */
    private boolean isWriteCommand(DragonflyCommandDescriptor descriptor) {
        return descriptor != null
                && descriptor.flags().stream().anyMatch(flag -> flag.equalsIgnoreCase("write"));
    }

    /**
     * 关闭命令会话
     */
    private void closeCommandSession() {
        if (this.commandSession != null) {
            try {
                this.commandSession.close();
            } catch (Exception ignored) {
            }
            this.commandSession = null;
        }
    }

    @Override
    public void close() {
        this.closeCommandSession();
    }

    @Override
    public String systemMessage(LLMExecutionMode executionMode) {
        String base = LLMUtil.readLlmText("dragonfly_tool.txt");
        String languageRule = LLMUtil.languageSystemMessage();
        String executionModeText = LLMUtil.executionSystemMessage(executionMode);
        return base + "\n\n" + languageRule + "\n\n" + executionModeText;
    }
}
