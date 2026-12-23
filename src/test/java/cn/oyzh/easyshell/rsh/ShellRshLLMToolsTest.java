package cn.oyzh.easyshell.rsh;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.ipmi.ShellIpmiLLMTools;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.llm.tool.LLMTools;
import cn.oyzh.easyshell.local.ShellLocalLLMTools;
import cn.oyzh.easyshell.ssh.ShellSSHLLMTools;
import cn.oyzh.easyshell.tabs.rsh.ShellRshTab;
import cn.oyzh.easyshell.wsl.ShellWslLLMTools;
import dev.langchain4j.agent.tool.Tool;
import org.apache.commons.net.bsd.RCommandClient;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Rsh LLM 工具测试。
 *
 * @author oyzh
 * @since 2026-12-23
 */
public class ShellRshLLMToolsTest {

    /**
     * 校验 Rsh 工具名唯一且不与其它协议工具冲突
     */
    @Test
    public void toolNamesAreUniqueAndDoNotConflict() {
        Set<String> names = toolNames(ShellRshLLMTools.class);
        for (String expected : List.of("rsh_get_connection_info", "rsh_execute_command",
                "rsh_execute_command_with_timeout")) {
            assertTrue("缺少工具: " + expected, names.contains(expected));
        }
        for (Class<?> type : List.of(ShellWslLLMTools.class, ShellSSHLLMTools.class,
                ShellLocalLLMTools.class, ShellIpmiLLMTools.class)) {
            for (String name : toolNames(type)) {
                assertFalse("工具名冲突: " + name, names.contains(name));
            }
        }
    }

    /**
     * 校验 Rsh tab 实现 LLM 能力接口
     */
    @Test
    public void rshTabImplementsLlmCapability() {
        assertTrue(LLMTabCapability.class.isAssignableFrom(ShellRshTab.class));
        assertTrue(LLMTools.class.isAssignableFrom(ShellRshLLMTools.class));
    }

    /**
     * 校验 system 消息包含提示词、环境占位符替换结果且不泄露密码
     */
    @Test
    public void systemMessageContainsEnvironmentAndHidesPassword() {
        ShellConnect connect = connect();
        ShellRshClient client = new ShellRshClient(connect);
        client.stateProperty().set(ShellConnState.CONNECTED);
        try (ShellRshLLMTools tools = new ShellRshLLMTools()) {
            tools.setClient(client);
            String message = tools.systemMessage(LLMExecutionMode.APPROVE);
            assertTrue(message.contains("Rsh 命令工具"));
            assertTrue(message.contains("rsh_get_connection_info"));
            assertTrue(message.contains("rsh_execute_command"));
            assertTrue(message.contains("连接名称：rsh-test"));
            assertTrue(message.contains("目标主机：192.0.2.20"));
            assertTrue(message.contains("端口：514"));
            assertTrue(message.contains("登录用户：admin"));
            assertTrue(message.contains("连接状态：CONNECTED"));
            assertTrue(message.contains("字符集：UTF-8"));
            assertTrue(message.contains("代理：disabled"));
            assertTrue(message.contains("最大命令超时（秒）：600"));
            assertTrue(message.contains("替我审批"));
            assertFalse("不得泄露密码", message.contains("s3cret"));
            for (String placeholder : List.of("{name}", "{type}", "{host}", "{port}", "{user}", "{state}",
                    "{charset}", "{proxy}", "{maxCommandTimeoutSeconds}")) {
                assertFalse("占位符未替换: " + placeholder, message.contains(placeholder));
            }
        }
    }

    /**
     * 校验连接信息输出元数据且不泄露密码
     */
    @Test
    public void connectionInfoReportsMetadataWithoutPassword() {
        ShellConnect connect = connect();
        ShellRshClient client = new ShellRshClient(connect);
        client.stateProperty().set(ShellConnState.CONNECTED);
        try (ShellRshLLMTools tools = new ShellRshLLMTools()) {
            tools.setClient(client);
            String info = tools.getConnectionInfo();
            assertTrue(info.contains("state: CONNECTED"));
            assertTrue(info.contains("name: rsh-test"));
            assertTrue(info.contains("type: Rsh"));
            assertTrue(info.contains("host: 192.0.2.20"));
            assertTrue(info.contains("port: 514"));
            assertTrue(info.contains("user: admin"));
            assertTrue(info.contains("charset: UTF-8"));
            assertTrue(info.contains("proxy: disabled"));
            assertTrue(info.contains("maxCommandTimeoutSeconds: 600"));
            assertFalse("不得泄露密码", info.contains("s3cret"));
        }
        try (ShellRshLLMTools tools = new ShellRshLLMTools()) {
            assertEquals("Rsh client is unavailable.", tools.getConnectionInfo());
            assertEquals("Rsh command executor is unavailable.", tools.executeCommand("echo hi"));
            assertEquals("Rsh command executor is unavailable.",
                    tools.executeCommandWithTimeout("echo hi", 10));
        }
        try (ShellRshLLMTools tools = new ShellRshLLMTools()) {
            tools.setClient(new ShellRshClient(null));
            assertEquals("Rsh connection is unavailable.", tools.getConnectionInfo());
        }
    }

    /**
     * 校验命令执行委托、默认与显式超时以及结果格式化
     */
    @Test
    public void executeDelegatesToExecutorAndFormatsResult() {
        ShellConnect connect = connect();
        StubRshExecutor executor = new StubRshExecutor(connect);
        try (ShellRshLLMTools tools = new ShellRshLLMTools()) {
            tools.setClient(new ShellRshClient(connect));
            tools.setExecutor(executor);
            String result = tools.executeCommand("echo hello");
            assertEquals("echo hello", executor.command);
            assertEquals(ShellRshCommandExecutor.DEFAULT_TIMEOUT_SECONDS, executor.timeoutSeconds);
            assertTrue(result.contains("OUTPUT:"));
            assertTrue(result.contains("hello"));

            tools.executeCommandWithTimeout("slow-cmd", 30);
            assertEquals("slow-cmd", executor.command);
            assertEquals(30, executor.timeoutSeconds);

            executor.result = new ShellRshCommandExecutor.CommandResult("partial", null, true, true);
            String timed = tools.executeCommand("slow-cmd");
            assertTrue(timed.contains("timedOut: true"));
            assertTrue(timed.contains("outputTruncated: true"));
            assertTrue(timed.contains("partial"));

            executor.result = ShellRshCommandExecutor.CommandResult.failure(
                    "Rsh command failed: Permission denied");
            String failed = tools.executeCommand("id");
            assertTrue(failed.contains("error: Rsh command failed: Permission denied"));
            assertTrue(failed.contains("OUTPUT:\n(empty)"));
            assertFalse(failed.contains("timedOut"));
        }
    }

    /**
     * 校验执行器参数校验与失败返回
     */
    @Test
    public void executorValidatesAndFormatsFailures() {
        ShellConnect connect = connect();
        try (ShellRshCommandExecutor executor = new ShellRshCommandExecutor(connect)) {
            assertTrue(executor.execute("", 0).format().contains("error: Command is required."));
        }
        try (ShellRshCommandExecutor executor = new ShellRshCommandExecutor(null)) {
            assertTrue(executor.execute("id", 0).format().contains("error: Rsh connection is unavailable."));
        }
        ShellConnect noHost = connect();
        noHost.setHost("");
        try (ShellRshCommandExecutor executor = new ShellRshCommandExecutor(noHost)) {
            assertTrue(executor.execute("id", 0).format().contains("error: Rsh host is not configured."));
        }
        ShellConnect noPort = connect();
        noPort.setHost("192.0.2.20");
        try (ShellRshCommandExecutor executor = new ShellRshCommandExecutor(noPort)) {
            assertTrue(executor.execute("id", 0).format().contains("error: Rsh port is not configured."));
        }
        ShellConnect noUser = connect();
        noUser.setUser("");
        try (ShellRshCommandExecutor executor = new ShellRshCommandExecutor(noUser)) {
            assertTrue(executor.execute("id", 0).format().contains("error: Rsh user is not configured."));
        }
        ShellRshCommandExecutor closedExecutor = new ShellRshCommandExecutor(connect);
        closedExecutor.close();
        assertTrue(closedExecutor.execute("id", 0).format()
                .contains("error: Rsh command executor is closed."));

        ShellRshCommandExecutor failingExecutor = new ShellRshCommandExecutor(connect) {
            @Override
            protected RCommandClient newClient() {
                throw new IllegalStateException("client factory failure");
            }
        };
        try {
            assertTrue(failingExecutor.execute("id", 0).format()
                    .contains("error: Rsh command failed: client factory failure"));
        } finally {
            failingExecutor.close();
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
     * 构造 Rsh 连接
     *
     * @return 连接
     */
    private static ShellConnect connect() {
        ShellConnect connect = new ShellConnect();
        connect.setName("rsh-test");
        connect.setType("Rsh");
        connect.setHost("192.0.2.20:514");
        connect.setUser("admin");
        connect.setPassword("s3cret");
        connect.setCharset("UTF-8");
        connect.setConnectTimeOut(10);
        return connect;
    }

    /**
     * 可控 Rsh 命令执行器测试替身
     */
    private static final class StubRshExecutor extends ShellRshCommandExecutor {

        private String command;

        private long timeoutSeconds = -1;

        private CommandResult result = new CommandResult("hello\n", null, false, false);

        private StubRshExecutor(ShellConnect connect) {
            super(connect);
        }

        @Override
        public CommandResult execute(String command, long timeoutSeconds) {
            this.command = command;
            this.timeoutSeconds = timeoutSeconds;
            return this.result;
        }
    }
}
