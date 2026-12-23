package cn.oyzh.easyshell.mosh;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.LLMUtil;
import cn.oyzh.easyshell.llm.tool.LLMTools;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Mosh 命令 LLM 工具。
 *
 * @author oyzh
 * @since 2026-12-23
 */
public class ShellMoshLLMTools implements LLMTools {

    /**
     * Mosh 客户端
     */
    private ShellMoshClient client;

    /**
     * 命令执行器
     */
    private ShellMoshCommandExecutor executor;

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellMoshClient client) {
        this.client = client;
        if (this.executor != null) {
            this.executor.close();
        }
        ShellConnect connect = client == null ? null : client.getShellConnect();
        this.executor = connect == null ? null : new ShellMoshCommandExecutor(connect);
    }

    /**
     * 设置执行器
     *
     * @param executor 执行器
     */
    public void setExecutor(ShellMoshCommandExecutor executor) {
        this.executor = executor;
    }

    /**
     * 获取连接信息
     *
     * @return 连接信息
     */
    @Tool(name = "mosh_get_connection_info",
            value = "Get non-sensitive metadata for the bound Mosh connection: state, host, port, user, "
                    + "auth method, whether a mosh key is configured (never the key value), and whether an "
                    + "independent SSH exec channel is available")
    public String getConnectionInfo() {
        if (this.client == null) {
            return "Mosh client is unavailable.";
        }
        ShellConnect connect = this.client.getShellConnect();
        if (connect == null) {
            return "Mosh connection is unavailable.";
        }
        Map<String, String> values = this.environmentValues();
        StringBuilder result = new StringBuilder();
        result.append("state: ").append(values.get("state")).append('\n');
        result.append("name: ").append(values.get("name")).append('\n');
        result.append("type: ").append(values.get("type")).append('\n');
        result.append("host: ").append(values.get("host")).append('\n');
        result.append("port: ").append(values.get("port")).append('\n');
        result.append("user: ").append(values.get("user")).append('\n');
        result.append("authMethod: ").append(values.get("authMethod")).append('\n');
        result.append("hasMoshKey: ").append(values.get("hasMoshKey")).append('\n');
        result.append("sshExecAvailable: ").append(values.get("sshExecAvailable"));
        return result.toString();
    }

    /**
     * 执行命令
     *
     * @param command 命令
     * @return 结果字符串
     */
    @Tool(name = "mosh_execute_command",
            value = "Execute one command on the bound Mosh host through a new independent SSH exec connection "
                    + "using the connection's SSH credentials and the default timeout. Does not read or affect the "
                    + "current Mosh terminal. Requires SSH credentials. HIGH RISK: commands run directly on the "
                    + "remote host and may change its state.")
    public String executeCommand(
            @P(name = "command", value = "The shell command to execute") String command) {
        return this.execute(command, ShellMoshCommandExecutor.DEFAULT_TIMEOUT_SECONDS);
    }

    /**
     * 执行命令
     *
     * @param command        命令
     * @param timeoutSeconds 超时秒数
     * @return 结果字符串
     */
    @Tool(name = "mosh_execute_command_with_timeout",
            value = "Execute one command on the bound Mosh host through a new independent SSH exec connection "
                    + "using the connection's SSH credentials and an explicit timeout. Does not read or affect the "
                    + "current Mosh terminal. Requires SSH credentials. HIGH RISK: commands run directly on the "
                    + "remote host and may change its state.")
    public String executeCommandWithTimeout(
            @P(name = "command", value = "The shell command to execute") String command,
            @P(name = "timeoutSeconds", value = "Timeout in seconds, maximum 600") long timeoutSeconds) {
        return this.execute(command, timeoutSeconds);
    }

    /**
     * 执行命令
     *
     * @param command        命令
     * @param timeoutSeconds 超时秒数
     * @return 结果字符串
     */
    private String execute(String command, long timeoutSeconds) {
        if (this.executor == null) {
            return "Mosh command executor is unavailable.";
        }
        return this.executor.execute(command, timeoutSeconds).format();
    }

    /**
     * 收集环境占位符值
     *
     * @return 环境占位符映射
     */
    private Map<String, String> environmentValues() {
        Map<String, String> values = new LinkedHashMap<>();
        ShellMoshClient current = this.client;
        ShellConnect connect = this.executor == null ? null : this.executor.getConnect();
        if (connect == null && current != null) {
            connect = current.getShellConnect();
        }
        int port = connect == null ? -1 : connect.hostPort();
        values.put("name", value(connect == null ? null : connect.getName()));
        values.put("type", value(connect == null ? null : connect.getType()));
        values.put("host", value(connect == null ? null : connect.hostIp()));
        values.put("port", port > 0 ? String.valueOf(port) : "-");
        values.put("user", value(connect == null ? null : connect.getUser()));
        values.put("authMethod", value(connect == null ? null : connect.getAuthMethod()));
        values.put("state", current == null || current.getState() == null
                ? "-" : String.valueOf(current.getState()));
        values.put("hasMoshKey", String.valueOf(connect != null
                && StringUtil.isNotBlank(connect.getMoshKey())));
        values.put("sshExecAvailable", String.valueOf(ShellMoshCommandExecutor.isExecAvailable(connect)));
        values.put("maxCommandTimeoutSeconds", String.valueOf(ShellMoshCommandExecutor.MAX_TIMEOUT_SECONDS));
        return values;
    }

    /**
     * 获取值
     *
     * @param value 值
     * @return 结果字符串
     */
    private String value(Object value) {
        if (value == null) {
            return "-";
        }
        String text = String.valueOf(value);
        return StringUtil.isBlank(text) ? "-" : text;
    }

    @Override
    public void close() {
        if (this.executor != null) {
            this.executor.close();
        }
    }

    @Override
    public String systemMessage(LLMExecutionMode executionMode) {
        String base = LLMUtil.readLlmText("mosh_tool.txt");
        String environment = LLMUtil.readLlmText("mosh_environment.txt");
        for (Map.Entry<String, String> entry : this.environmentValues().entrySet()) {
            environment = environment.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return base + "\n\n" + environment + "\n\n"
                + LLMUtil.languageSystemMessage() + "\n\n"
                + LLMUtil.executionSystemMessage(executionMode);
    }
}
