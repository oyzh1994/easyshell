package cn.oyzh.easyshell.rsh;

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
 * Rsh 命令 LLM 工具。
 *
 * @author oyzh
 * @since 2026-12-23
 */
public class ShellRshLLMTools implements LLMTools {

    /**
     * Rsh 客户端
     */
    private ShellRshClient client;

    /**
     * 命令执行器
     */
    private ShellRshCommandExecutor executor;

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellRshClient client) {
        this.client = client;
        if (this.executor != null) {
            this.executor.close();
        }
        ShellConnect connect = client == null ? null : client.getShellConnect();
        this.executor = connect == null ? null : new ShellRshCommandExecutor(connect);
    }

    /**
     * 设置执行器
     *
     * @param executor 执行器
     */
    public void setExecutor(ShellRshCommandExecutor executor) {
        this.executor = executor;
    }

    /**
     * 获取连接信息
     *
     * @return 连接信息
     */
    @Tool(name = "rsh_get_connection_info",
            value = "Get non-sensitive metadata for the bound Rsh connection: state, host, port, user, "
                    + "charset, proxy usage, and command execution limits. Passwords are never returned.")
    public String getConnectionInfo() {
        if (this.client == null) {
            return "Rsh client is unavailable.";
        }
        ShellConnect connect = this.client.getShellConnect();
        if (connect == null) {
            return "Rsh connection is unavailable.";
        }
        Map<String, String> values = this.environmentValues();
        StringBuilder result = new StringBuilder();
        result.append("state: ").append(values.get("state")).append('\n');
        result.append("name: ").append(values.get("name")).append('\n');
        result.append("type: ").append(values.get("type")).append('\n');
        result.append("host: ").append(values.get("host")).append('\n');
        result.append("port: ").append(values.get("port")).append('\n');
        result.append("user: ").append(values.get("user")).append('\n');
        result.append("charset: ").append(values.get("charset")).append('\n');
        result.append("proxy: ").append(values.get("proxy")).append('\n');
        result.append("maxCommandTimeoutSeconds: ")
                .append(values.get("maxCommandTimeoutSeconds"));
        return result.toString();
    }

    /**
     * 执行命令
     *
     * @param command 命令
     * @return 结果字符串
     */
    @Tool(name = "rsh_execute_command",
            value = "Execute one non-interactive command on the bound rsh host through a new independent rsh "
                    + "connection using the default timeout. Returns merged command output; rsh does not provide "
                    + "an exit code. HIGH RISK: commands run directly on the remote host and may change its state.")
    public String executeCommand(
            @P(name = "command", value = "The non-interactive command to execute") String command) {
        return this.execute(command, ShellRshCommandExecutor.DEFAULT_TIMEOUT_SECONDS);
    }

    /**
     * 执行命令
     *
     * @param command        命令
     * @param timeoutSeconds 超时秒数
     * @return 结果字符串
     */
    @Tool(name = "rsh_execute_command_with_timeout",
            value = "Execute one non-interactive command on the bound rsh host through a new independent rsh "
                    + "connection with an explicit timeout. Returns merged command output; rsh does not provide "
                    + "an exit code. HIGH RISK: commands run directly on the remote host and may change its state.")
    public String executeCommandWithTimeout(
            @P(name = "command", value = "The non-interactive command to execute") String command,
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
            return "Rsh command executor is unavailable.";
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
        ShellRshClient current = this.client;
        ShellConnect connect = current == null ? null : current.getShellConnect();
        if (connect == null && this.executor != null) {
            connect = this.executor.getConnect();
        }
        int port = connect == null ? -1 : connect.hostPort();
        values.put("name", value(connect == null ? null : connect.getName()));
        values.put("type", value(connect == null ? null : connect.getType()));
        values.put("host", value(connect == null ? null : connect.hostIp()));
        values.put("port", port > 0 ? String.valueOf(port) : "-");
        values.put("user", value(connect == null ? null : connect.getUser()));
        values.put("state", current == null || current.getState() == null
                ? "-" : String.valueOf(current.getState()));
        values.put("charset", value(connect == null ? null : connect.getCharset()));
        values.put("proxy", connect != null && connect.isEnableProxy() ? "enabled" : "disabled");
        values.put("maxCommandTimeoutSeconds", String.valueOf(ShellRshCommandExecutor.MAX_TIMEOUT_SECONDS));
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
        String base = LLMUtil.readLlmText("rsh_tool.txt");
        String environment = LLMUtil.readLlmText("rsh_environment.txt");
        for (Map.Entry<String, String> entry : this.environmentValues().entrySet()) {
            environment = environment.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return base + "\n\n" + environment + "\n\n"
                + LLMUtil.languageSystemMessage() + "\n\n"
                + LLMUtil.executionSystemMessage(executionMode);
    }
}
