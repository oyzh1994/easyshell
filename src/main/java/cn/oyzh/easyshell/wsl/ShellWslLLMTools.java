package cn.oyzh.easyshell.wsl;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.LLMUtil;
import cn.oyzh.easyshell.llm.tool.LLMTools;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.List;
import java.util.Map;

/**
 * WSL 命令 LLM 工具。
 *
 * @author oyzh
 * @since 2026-12-23
 */
public class ShellWslLLMTools implements LLMTools {

    /**
     * WSL 客户端
     */
    private ShellWslClient client;

    /**
     * 命令执行器
     */
    private ShellWslCommandExecutor executor;

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellWslClient client) {
        this.client = client;
        if (client != null && client.getShellConnect() != null) {
            this.executor = new ShellWslCommandExecutor(client.getShellConnect());
        } else {
            this.executor = null;
        }
    }

    /**
     * 设置执行器
     *
     * @param executor 执行器
     */
    public void setExecutor(ShellWslCommandExecutor executor) {
        this.executor = executor;
    }

    /**
     * 获取WSL环境信息
     *
     * @return 获取到的WSL环境信息
     */
    @Tool(name = "wsl_get_environment",
            value = "Get read-only information about the bound WSL environment: host OS, distribution, user, working directory, and limits")
    public String getWslEnvironment() {
        if (this.executor == null) {
            return "WSL command executor is unavailable.";
        }
        StringBuilder result = new StringBuilder();
        for (Map.Entry<String, String> entry : this.executor.environment().entrySet()) {
            result.append(entry.getKey()).append(": ").append(entry.getValue()).append('\n');
        }
        return result.toString();
    }

    /**
     * 获取连接信息
     *
     * @return 获取到的连接信息
     */
    @Tool(name = "wsl_get_connection_info",
            value = "Get current WSL connection metadata: state, distribution, configured user, working directory, and OS type")
    public String getConnectionInfo() {
        if (this.executor == null) {
            return "WSL command executor is unavailable.";
        }
        ShellConnect connect = this.executor.getConnect();
        StringBuilder result = new StringBuilder();
        result.append("state: ").append(this.client == null ? "-" : this.client.getState()).append('\n');
        result.append("distribution: ").append(this.value(connect == null ? null : connect.getHost())).append('\n');
        result.append("user: ").append(this.value(connect == null ? null : connect.getUser())).append('\n');
        result.append("workingDirectory: ").append(this.value(connect == null
                ? null : ShellWslOptions.getWorkingDir(connect))).append('\n');
        result.append("osType: ").append(this.value(connect == null ? null : connect.getOsType()));
        return result.toString();
    }

    /**
     * 列出已安装发行版
     *
     * @return 结果字符串
     */
    @Tool(name = "wsl_list_distributions", value = "List installed WSL distributions on this Windows host")
    public String listDistributions() {
        try {
            List<String> distributions = ShellWslCommand.listDistributions();
            if (distributions.isEmpty()) {
                return "No WSL distributions are installed.";
            }
            StringBuilder result = new StringBuilder();
            result.append("count: ").append(distributions.size()).append('\n');
            for (String distribution : distributions) {
                result.append("distribution: ").append(distribution).append('\n');
            }
            return result.toString();
        } catch (Exception ex) {
            return this.failure("List WSL distributions", ex);
        }
    }

    /**
     * 执行命令
     *
     * @param command 命令
     * @return 结果字符串
     */
    @Tool(name = "wsl_execute_command", value = "Execute a command in the bound WSL distribution")
    public String executeCommand(
            @P(name = "command", value = "The command to execute") String command) {
        return this.execute(command, null, ShellWslCommandExecutor.DEFAULT_TIMEOUT_SECONDS);
    }

    /**
     * 在工作目录中执行命令
     *
     * @param workingDirectory 工作目录
     * @param command          命令
     * @param timeoutSeconds   超时秒数
     * @return 结果字符串
     */
    @Tool(name = "wsl_execute_command_in_directory",
            value = "Execute a command in the bound WSL distribution in a specific working directory")
    public String executeCommandInDirectory(
            @P(name = "workingDirectory",
                    value = "Absolute Linux path, ~, or a Windows path inside the WSL distribution") String workingDirectory,
            @P(name = "command", value = "The command to execute") String command,
            @P(name = "timeoutSeconds", value = "Timeout in seconds, maximum 600") long timeoutSeconds) {
        return this.execute(command, workingDirectory, timeoutSeconds);
    }

    /**
     * 执行命令
     *
     * @param command          命令
     * @param workingDirectory 工作目录
     * @param timeoutSeconds   超时秒数
     * @return 结果字符串
     */
    private String execute(String command, String workingDirectory, long timeoutSeconds) {
        if (this.executor == null) {
            return "WSL command executor is unavailable.";
        }
        return this.executor.execute(command, workingDirectory, timeoutSeconds).format();
    }

    /**
     * 获取失败结果
     *
     * @param action 操作
     * @param ex     异常
     * @return 结果字符串
     */
    private String failure(String action, Exception ex) {
        String message = ex.getMessage();
        return action + " failed: " + (StringUtil.isBlank(message)
                ? ex.getClass().getSimpleName() : message);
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
        return text.isBlank() ? "-" : text;
    }

    @Override
    public void close() {
        if (this.executor != null) {
            this.executor.close();
        }
    }

    @Override
    public String systemMessage(LLMExecutionMode executionMode) {
        String base = LLMUtil.readLlmText("wsl_tool.txt");
        String environment = LLMUtil.readLlmText("wsl_environment.txt");
        ShellConnect connect = this.executor == null ? null : this.executor.getConnect();
        for (Map.Entry<String, String> entry : ShellWslCommandExecutor.environment(connect).entrySet()) {
            environment = environment.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        String languageRule = LLMUtil.languageSystemMessage();
        String executionModeText = LLMUtil.executionSystemMessage(executionMode);
        return base + "\n\n" + environment + "\n\n" + languageRule + "\n\n" + executionModeText;
    }
}
