package cn.oyzh.easyshell.mosh;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.ipmi.ShellIpmiLLMTools;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.llm.tool.LLMTools;
import cn.oyzh.easyshell.local.ShellLocalLLMTools;
import cn.oyzh.easyshell.rsh.ShellRshLLMTools;
import cn.oyzh.easyshell.ssh.ShellSSHLLMTools;
import cn.oyzh.easyshell.tabs.mosh.ShellMoshTab;
import cn.oyzh.easyshell.wsl.ShellWslLLMTools;
import dev.langchain4j.agent.tool.Tool;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Mosh LLM 工具测试。
 *
 * @author oyzh
 * @since 2026-12-23
 */
public class ShellMoshLLMToolsTest {

    /**
     * 校验 Mosh 工具名唯一且不与其它协议工具冲突
     */
    @Test
    public void toolNamesAreUniqueAndDoNotConflict() {
        Set<String> names = toolNames(ShellMoshLLMTools.class);
        for (String expected : List.of("mosh_get_connection_info", "mosh_execute_command",
                "mosh_execute_command_with_timeout")) {
            assertTrue("缺少工具: " + expected, names.contains(expected));
        }
        for (Class<?> type : List.of(ShellWslLLMTools.class, ShellSSHLLMTools.class,
                ShellLocalLLMTools.class, ShellIpmiLLMTools.class, ShellRshLLMTools.class)) {
            for (String name : toolNames(type)) {
                assertFalse("工具名冲突: " + name, names.contains(name));
            }
        }
    }

    /**
     * 校验 Mosh tab 实现 LLM 能力接口
     */
    @Test
    public void moshTabImplementsLlmCapability() {
        assertTrue(LLMTabCapability.class.isAssignableFrom(ShellMoshTab.class));
        assertTrue(LLMTools.class.isAssignableFrom(ShellMoshLLMTools.class));
    }

    /**
     * 校验 system 消息包含提示词、环境占位符替换结果且不泄露密码与 Mosh 密钥
     */
    @Test
    public void systemMessageContainsEnvironmentAndHidesSecrets() {
        ShellConnect connect = connect();
        ShellMoshClient client = new ShellMoshClient(connect);
        client.stateProperty().set(ShellConnState.CONNECTED);
        try (ShellMoshLLMTools tools = new ShellMoshLLMTools()) {
            tools.setClient(client);
            String message = tools.systemMessage(LLMExecutionMode.APPROVE);
            assertTrue(message.contains("Mosh 命令工具"));
            assertTrue(message.contains("mosh_get_connection_info"));
            assertTrue(message.contains("mosh_execute_command"));
            assertTrue(message.contains("连接名称：mosh-test"));
            assertTrue(message.contains("目标主机：192.0.2.30"));
            assertTrue(message.contains("端口：2322"));
            assertTrue(message.contains("登录用户：root"));
            assertTrue(message.contains("认证方式：password"));
            assertTrue(message.contains("连接状态：CONNECTED"));
            assertTrue(message.contains("Mosh 密钥已配置：true"));
            assertTrue(message.contains("SSH 命令通道可用：true"));
            assertTrue(message.contains("最大命令超时（秒）：600"));
            assertTrue(message.contains("替我审批"));
            assertFalse("不得泄露密码", message.contains("s3cret"));
            assertFalse("不得泄露 Mosh 密钥", message.contains("MOSHKEY-SECRET"));
            for (String placeholder : List.of("{name}", "{type}", "{host}", "{port}", "{user}", "{authMethod}",
                    "{state}", "{hasMoshKey}", "{sshExecAvailable}", "{maxCommandTimeoutSeconds}")) {
                assertFalse("占位符未替换: " + placeholder, message.contains(placeholder));
            }
        }
    }

    /**
     * 校验连接信息输出元数据、SSH 命令通道状态且不泄露敏感信息
     */
    @Test
    public void connectionInfoReportsMetadataWithoutSecrets() {
        ShellConnect connect = connect();
        ShellMoshClient client = new ShellMoshClient(connect);
        client.stateProperty().set(ShellConnState.CONNECTED);
        try (ShellMoshLLMTools tools = new ShellMoshLLMTools()) {
            tools.setClient(client);
            String info = tools.getConnectionInfo();
            assertTrue(info.contains("state: CONNECTED"));
            assertTrue(info.contains("name: mosh-test"));
            assertTrue(info.contains("type: Mosh"));
            assertTrue(info.contains("host: 192.0.2.30"));
            assertTrue(info.contains("port: 2322"));
            assertTrue(info.contains("user: root"));
            assertTrue(info.contains("authMethod: password"));
            assertTrue(info.contains("hasMoshKey: true"));
            assertTrue(info.contains("sshExecAvailable: true"));
            assertFalse("不得泄露密码", info.contains("s3cret"));
            assertFalse("不得泄露 Mosh 密钥", info.contains("MOSHKEY-SECRET"));
        }
        ShellConnect keyOnly = keyOnlyConnect();
        try (ShellMoshLLMTools tools = new ShellMoshLLMTools()) {
            tools.setClient(new ShellMoshClient(keyOnly));
            String info = tools.getConnectionInfo();
            assertTrue(info.contains("hasMoshKey: true"));
            assertTrue(info.contains("sshExecAvailable: false"));
            assertFalse("不得泄露 Mosh 密钥", info.contains("MOSHKEY-SECRET"));
        }
        try (ShellMoshLLMTools tools = new ShellMoshLLMTools()) {
            assertEquals("Mosh client is unavailable.", tools.getConnectionInfo());
            assertEquals("Mosh command executor is unavailable.", tools.executeCommand("id"));
            assertEquals("Mosh command executor is unavailable.",
                    tools.executeCommandWithTimeout("id", 10));
        }
        try (ShellMoshLLMTools tools = new ShellMoshLLMTools()) {
            tools.setClient(new ShellMoshClient(null));
            assertEquals("Mosh connection is unavailable.", tools.getConnectionInfo());
        }
    }

    /**
     * 校验 SSH 命令通道可用性判断
     */
    @Test
    public void execAvailabilityDependsOnSshCredentials() {
        assertTrue(ShellMoshCommandExecutor.isExecAvailable(connect()));
        assertFalse(ShellMoshCommandExecutor.isExecAvailable(keyOnlyConnect()));
        assertFalse(ShellMoshCommandExecutor.isExecAvailable(null));

        ShellConnect noUser = connect();
        noUser.setUser("");
        assertFalse(ShellMoshCommandExecutor.isExecAvailable(noUser));

        ShellConnect noHost = connect();
        noHost.setHost("");
        assertFalse(ShellMoshCommandExecutor.isExecAvailable(noHost));

        ShellConnect password = new ShellConnect();
        password.setHost("192.0.2.30:2322");
        password.setUser("root");
        password.setPassword("");
        assertFalse(ShellMoshCommandExecutor.isExecAvailable(password));

        ShellConnect certificate = new ShellConnect();
        certificate.setHost("192.0.2.30:2322");
        certificate.setUser("root");
        certificate.setAuthMethod("certificate");
        certificate.setCertificate("/path/to/key");
        assertTrue(ShellMoshCommandExecutor.isExecAvailable(certificate));
        certificate.setCertificate("");
        assertFalse(ShellMoshCommandExecutor.isExecAvailable(certificate));

        ShellConnect manager = new ShellConnect();
        manager.setHost("192.0.2.30:2322");
        manager.setUser("root");
        manager.setAuthMethod("manager");
        manager.setKeyId("key-1");
        assertTrue(ShellMoshCommandExecutor.isExecAvailable(manager));
        manager.setKeyId("");
        assertFalse(ShellMoshCommandExecutor.isExecAvailable(manager));

        ShellConnect agent = new ShellConnect();
        agent.setHost("192.0.2.30:2322");
        agent.setUser("root");
        agent.setAuthMethod("sshAgent");
        assertTrue(ShellMoshCommandExecutor.isExecAvailable(agent));
    }

    /**
     * 校验命令执行委托、默认与显式超时以及结果格式化
     */
    @Test
    public void executeDelegatesToExecutorAndFormatsResult() {
        ShellConnect connect = connect();
        StubMoshExecutor executor = new StubMoshExecutor(connect);
        try (ShellMoshLLMTools tools = new ShellMoshLLMTools()) {
            tools.setClient(new ShellMoshClient(connect));
            tools.setExecutor(executor);
            String result = tools.executeCommand("echo hello");
            assertEquals("echo hello", executor.command);
            assertEquals(ShellMoshCommandExecutor.DEFAULT_TIMEOUT_SECONDS, executor.timeoutSeconds);
            assertTrue(result.contains("OUTPUT:"));
            assertTrue(result.contains("hello"));

            tools.executeCommandWithTimeout("slow-cmd", 30);
            assertEquals("slow-cmd", executor.command);
            assertEquals(30, executor.timeoutSeconds);

            executor.result = new ShellMoshCommandExecutor.CommandResult("partial", null, true);
            String truncated = tools.executeCommand("slow-cmd");
            assertTrue(truncated.contains("outputTruncated: true"));
            assertTrue(truncated.contains("partial"));

            executor.result = ShellMoshCommandExecutor.CommandResult.failure(
                    "Mosh command failed: Auth fail");
            String failed = tools.executeCommand("id");
            assertTrue(failed.contains("error: Mosh command failed: Auth fail"));
            assertTrue(failed.contains("OUTPUT:\n(empty)"));
        }
    }

    /**
     * 校验执行器参数校验与无 SSH 凭据时的明确失败
     */
    @Test
    public void executorValidatesAndRejectsMissingSshCredentials() {
        ShellConnect connect = connect();
        try (ShellMoshCommandExecutor executor = new ShellMoshCommandExecutor(connect)) {
            assertTrue(executor.execute("", 0).format().contains("error: Command is required."));
        }
        try (ShellMoshCommandExecutor executor = new ShellMoshCommandExecutor(null)) {
            assertTrue(executor.execute("id", 0).format().contains("error: Mosh connection is unavailable."));
        }
        try (ShellMoshCommandExecutor executor = new ShellMoshCommandExecutor(keyOnlyConnect())) {
            String output = executor.execute("id", 0).format();
            assertTrue(output.contains("error: Mosh SSH exec is unavailable"));
            assertTrue(output.contains("no SSH credentials"));
        }
        ShellMoshCommandExecutor closedExecutor = new ShellMoshCommandExecutor(connect);
        closedExecutor.close();
        assertTrue(closedExecutor.execute("id", 0).format()
                .contains("error: Mosh command executor is closed."));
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
     * 构造 Mosh 连接
     *
     * @return 连接
     */
    private static ShellConnect connect() {
        ShellConnect connect = new ShellConnect();
        connect.setName("mosh-test");
        connect.setType("Mosh");
        connect.setHost("192.0.2.30:2322");
        connect.setUser("root");
        connect.setPassword("s3cret");
        connect.setAuthMethod("password");
        connect.setMoshKey("MOSHKEY-SECRET");
        connect.setCharset("UTF-8");
        connect.setConnectTimeOut(10);
        return connect;
    }

    /**
     * 构造仅配置 Mosh 密钥的连接
     *
     * @return 连接
     */
    private static ShellConnect keyOnlyConnect() {
        ShellConnect connect = new ShellConnect();
        connect.setName("mosh-key-only");
        connect.setType("Mosh");
        connect.setHost("192.0.2.30:60001");
        connect.setMoshKey("MOSHKEY-SECRET");
        connect.setConnectTimeOut(10);
        return connect;
    }

    /**
     * 可控 Mosh 命令执行器测试替身
     */
    private static final class StubMoshExecutor extends ShellMoshCommandExecutor {

        private String command;

        private long timeoutSeconds = -1;

        private CommandResult result = new CommandResult("hello\n", null, false);

        private StubMoshExecutor(ShellConnect connect) {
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
