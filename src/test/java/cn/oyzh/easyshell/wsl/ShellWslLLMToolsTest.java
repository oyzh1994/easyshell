package cn.oyzh.easyshell.wsl;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.llm.tool.LLMTools;
import cn.oyzh.easyshell.local.ShellLocalLLMTools;
import cn.oyzh.easyshell.ssh.ShellSSHLLMTools;
import cn.oyzh.easyshell.tabs.wsl.ShellWslTab;
import dev.langchain4j.agent.tool.Tool;
import org.junit.Assume;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/**
 * WSL LLM 工具测试；真机用例仅在安装了 WSL 的 Windows 上执行。
 *
 * @author oyzh
 * @since 2026-12-23
 */
public class ShellWslLLMToolsTest {

    private static final String UBUNTU = "Ubuntu-24.04";

    /**
     * 校验 WSL 工具名唯一且不与本机/SSH 工具冲突
     */
    @Test
    public void toolNamesAreUniqueAndDoNotConflict() {
        Set<String> names = toolNames(ShellWslLLMTools.class);
        assertTrue(names.contains("wsl_get_environment"));
        assertTrue(names.contains("wsl_get_connection_info"));
        assertTrue(names.contains("wsl_list_distributions"));
        assertTrue(names.contains("wsl_execute_command"));
        assertTrue(names.contains("wsl_execute_command_in_directory"));
        for (Class<?> type : List.of(ShellLocalLLMTools.class, ShellSSHLLMTools.class)) {
            for (String name : toolNames(type)) {
                assertFalse("工具名冲突: " + name, names.contains(name));
            }
        }
    }

    /**
     * 校验 system 消息包含 WSL 提示词与环境占位符替换结果
     */
    @Test
    public void systemMessageContainsEnvironment() {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.WSL);
        connect.setHost(UBUNTU);
        connect.setUser("oyzh");
        ShellWslOptions.setWorkingDir(connect, "C:\\Users\\oyzh");
        try (ShellWslLLMTools tools = new ShellWslLLMTools()) {
            tools.setExecutor(new ShellWslCommandExecutor(connect));
            String message = tools.systemMessage(LLMExecutionMode.APPROVE);
            assertTrue(message.contains("WSL 命令工具"));
            assertTrue(message.contains(UBUNTU));
            assertTrue(message.contains("/mnt/c/Users/oyzh"));
            assertFalse(message.contains("{distribution}"));
            assertFalse(message.contains("{workingDirectory}"));
            assertFalse(message.contains("{maxCommandTimeoutSeconds}"));
        }
    }

    /**
     * 校验 WSL tab 实现 LLM 能力接口
     */
    @Test
    public void wslTabImplementsLlmCapability() {
        assertTrue(LLMTabCapability.class.isAssignableFrom(ShellWslTab.class));
        assertTrue(LLMTools.class.isAssignableFrom(ShellWslLLMTools.class));
    }

    /**
     * 校验关闭后的执行器拒绝执行
     */
    @Test
    public void closedExecutorRejectsCommands() {
        ShellWslCommandExecutor executor = new ShellWslCommandExecutor(new ShellConnect());
        executor.close();
        ShellWslCommandExecutor.CommandResult result = executor.execute("echo hello");
        assertNotEquals(0, result.exitCode());
        assertTrue(result.stderr().contains("closed"));
    }

    /**
     * 校验在真实 WSL 发行版中执行命令并返回结构化结果
     *
     * @throws Exception 异常
     */
    @Test
    public void executeCommandRunsInsideDistribution() throws Exception {
        Assume.assumeTrue(ShellWslCommand.isAvailable());
        Assume.assumeTrue(ShellWslCommand.listDistributions().contains(UBUNTU));
        ShellConnect connect = connect(UBUNTU, null, "/tmp");
        try (ShellWslLLMTools tools = new ShellWslLLMTools()) {
            tools.setExecutor(new ShellWslCommandExecutor(connect));
            String result = tools.executeCommand("echo hello; pwd");
            assertTrue("应执行成功: " + result, result.contains("exitCode: 0"));
            assertTrue("应包含命令输出: " + result, result.contains("hello"));
            assertTrue("应使用配置的工作目录: " + result, result.contains("/tmp"));
            String info = tools.getConnectionInfo();
            assertTrue(info.contains("distribution: " + UBUNTU));
            assertTrue(info.contains("workingDirectory: /tmp"));
            String environment = tools.getWslEnvironment();
            assertTrue(environment.contains("distribution: " + UBUNTU));
            assertTrue(environment.contains("maxCommandTimeoutSeconds: " + ShellWslCommandExecutor.MAX_TIMEOUT_SECONDS));
            String distributions = tools.listDistributions();
            assertTrue(distributions.contains("distribution: " + UBUNTU));
        }
    }

    /**
     * 校验指定工作目录支持 Windows 路径归一化
     *
     * @throws Exception 异常
     */
    @Test
    public void executeCommandInDirectoryNormalizesWindowsPath() throws Exception {
        Assume.assumeTrue(ShellWslCommand.isAvailable());
        Assume.assumeTrue(ShellWslCommand.listDistributions().contains(UBUNTU));
        try (ShellWslLLMTools tools = new ShellWslLLMTools()) {
            tools.setExecutor(new ShellWslCommandExecutor(connect(UBUNTU, null, null)));
            String result = tools.executeCommandInDirectory("C:\\Users\\oyzh", "pwd", 30);
            assertTrue("应执行成功: " + result, result.contains("exitCode: 0"));
            assertTrue("应进入归一化路径: " + result, result.contains("/mnt/c/Users/oyzh"));
        }
    }

    /**
     * 校验切换用户生效
     *
     * @throws Exception 异常
     */
    @Test
    public void executeCommandRespectsUser() throws Exception {
        Assume.assumeTrue(ShellWslCommand.isAvailable());
        Assume.assumeTrue(ShellWslCommand.listDistributions().contains(UBUNTU));
        try (ShellWslLLMTools tools = new ShellWslLLMTools()) {
            tools.setExecutor(new ShellWslCommandExecutor(connect(UBUNTU, "root", "/tmp")));
            String result = tools.executeCommand("whoami");
            assertTrue("应执行成功: " + result, result.contains("exitCode: 0"));
            assertTrue("应使用 root 用户: " + result, result.contains("root"));
        }
    }

    /**
     * 校验不可用发行版返回失败信息
     *
     * @throws Exception 异常
     */
    @Test
    public void executeCommandRejectsMissingDistribution() throws Exception {
        Assume.assumeTrue(ShellWslCommand.isAvailable());
        try (ShellWslLLMTools tools = new ShellWslLLMTools()) {
            tools.setExecutor(new ShellWslCommandExecutor(connect("NoSuchDistro-ForTest", null, null)));
            String result = tools.executeCommand("echo hello");
            assertFalse("应返回失败: " + result, result.contains("exitCode: 0"));
            assertTrue("应包含 WSL 错误码: " + result, result.contains("Wsl/Service/WSL_E_DISTRO_NOT_FOUND"));
        }
    }

    /**
     * 获取工具名集合
     *
     * @param type 类型
     * @return 工具名集合
     */
    private static Set<String> toolNames(Class<?> type) {
        Set<String> names = new HashSet<>();
        for (Method method : type.getMethods()) {
            Tool tool = method.getAnnotation(Tool.class);
            if (tool != null) {
                assertTrue("工具名重复: " + tool.name(), names.add(tool.name()));
            }
        }
        return names;
    }

    /**
     * 构造 WSL 连接
     *
     * @param distribution 发行版
     * @param user         用户
     * @param workingDir   工作目录
     * @return 连接
     */
    private static ShellConnect connect(String distribution, String user, String workingDir) {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.WSL);
        connect.setHost(distribution);
        connect.setUser(user);
        ShellWslOptions.setWorkingDir(connect, workingDir);
        return connect;
    }
}
