package cn.oyzh.easyshell.local;

import cn.oyzh.easyshell.llm.LLMExecutionMode;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * ShellLocalLLMToolsTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-01
 */
public class ShellLocalLLMToolsTest {

    /**
     * 执行system消息ContainsEnvironment处理
     */
    @Test
    public void systemMessageContainsEnvironment() {
        try (ShellLocalLLMTools tools = new ShellLocalLLMTools()) {
            tools.setExecutor(new ShellLocalCommandExecutor());

            String message = tools.systemMessage(LLMExecutionMode.APPROVE);

            assertTrue(message.contains("本机命令工具"));
            assertTrue(message.contains(System.getProperty("os.name")));
            assertFalse(message.contains("{workingDirectory}"));
        }
    }

    /**
     * 执行命令ReturnsStructured结果
     */
    @Test
    public void executeCommandReturnsStructuredResult() {
        try (ShellLocalLLMTools tools = new ShellLocalLLMTools()) {
            tools.setExecutor(new ShellLocalCommandExecutor());

            String result = tools.executeCommand("echo hello");

            assertTrue(result.contains("exitCode: 0"));
            assertTrue(result.contains("hello"));
        }
    }

    /**
     * 执行returnsLocalEnvironmentWithoutProcessEnvironmentDump处理
     */
    @Test
    public void returnsLocalEnvironmentWithoutProcessEnvironmentDump() {
        try (ShellLocalLLMTools tools = new ShellLocalLLMTools()) {
            tools.setExecutor(new ShellLocalCommandExecutor());

            String environment = tools.getLocalEnvironment();

            assertTrue(environment.contains("os:"));
            assertTrue(environment.contains("workingDirectory:"));
            assertTrue(environment.contains("maxCommandTimeoutSeconds:"));
            assertFalse(environment.contains("PATH:"));
            assertFalse(environment.contains("HOME:"));
        }
    }
}
