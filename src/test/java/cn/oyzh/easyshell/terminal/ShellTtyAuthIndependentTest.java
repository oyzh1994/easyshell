package cn.oyzh.easyshell.terminal;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellLoginScript;
import cn.oyzh.easyshell.login.ShellLoginScriptOptions;
import cn.oyzh.easyshell.rlogin.ShellRLoginClient;
import cn.oyzh.easyshell.rlogin.ShellRLoginTtyConnector;
import cn.oyzh.easyshell.telnet.ShellTelnetClient;
import cn.oyzh.easyshell.telnet.ShellTelnetTtyConnector;
import org.junit.Test;

import java.io.IOException;
import java.io.StringWriter;
import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * 验证内置认证与登录脚本互不排斥：配置登录脚本时认证流程仍独立执行。
 *
 * @author oyzh
 * @since 2026-12-22
 */
public class ShellTtyAuthIndependentTest {

    /**
     * 构造已配置凭据和登录脚本的连接
     *
     * @return 连接配置
     */
    private static ShellConnect createConnect() {
        ShellConnect connect = new ShellConnect();
        connect.setUser("alice");
        connect.setPassword("secret");
        ShellLoginScript script = new ShellLoginScript();
        script.setPattern("ready");
        script.setContent("echo ready\n");
        ShellLoginScriptOptions.setScripts(connect, List.of(script));
        return connect;
    }

    /**
     * Telnet 配置登录脚本时仍独立执行内置认证
     *
     * @throws Exception 异常
     */
    @Test
    public void telnetAuthRunsIndependentlyOfLoginScripts() throws Exception {
        StringWriter writer = new StringWriter();
        TestTelnetConnector connector = new TestTelnetConnector(new ShellTelnetClient(createConnect()), writer);

        connector.feed("login: ");
        assertEquals("alice\r\n", writer.toString());

        connector.feed("Password: ");
        assertEquals("alice\r\nsecret\r\n", writer.toString());
    }

    /**
     * RLogin 配置登录脚本时仍独立执行内置认证
     *
     * @throws Exception 异常
     */
    @Test
    public void rloginAuthRunsIndependentlyOfLoginScripts() throws Exception {
        StringWriter writer = new StringWriter();
        TestRLoginConnector connector = new TestRLoginConnector(new ShellRLoginClient(createConnect()), writer);

        connector.feed("login: ");
        assertEquals("alice\r", writer.toString());

        connector.feed("Password: ");
        assertEquals("alice\rsecret\r", writer.toString());
    }

    /**
     * Telnet 未配置用户名或密码时只跳过对应的认证提示
     *
     * @throws Exception 异常
     */
    @Test
    public void telnetSkipsMissingCredentialOnly() throws Exception {
        ShellConnect connect = createConnect();
        connect.setUser(" ");
        StringWriter writer = new StringWriter();
        TestTelnetConnector connector = new TestTelnetConnector(new ShellTelnetClient(connect), writer);

        connector.feed("login: ");
        assertEquals("", writer.toString());
        connector.feed("\r\nPassword: ");
        assertEquals("secret\r\n", writer.toString());
    }

    /**
     * Telnet 写入时孤立回车补全为 CRLF，避免延迟换行与选项协商交错
     *
     * @throws Exception 异常
     */
    @Test
    public void telnetNormalizesBareCarriageReturnToCrlf() throws Exception {
        StringWriter writer = new StringWriter();
        TestTelnetConnector connector = new TestTelnetConnector(new ShellTelnetClient(new ShellConnect()), writer);
        connector.write("root\r");
        connector.write("a\r\nb\nc\r");
        assertEquals("root\r\na\r\nb\nc\r\n", writer.toString());
    }

    /**
     * 测试用 Telnet 连接器
     */
    private static final class TestTelnetConnector extends ShellTelnetTtyConnector {

        private TestTelnetConnector(ShellTelnetClient client, StringWriter writer) {
            super(client);
            this.writer = writer;
        }

        private void feed(String text) throws IOException {
            char[] buf = text.toCharArray();
            this.doRead(buf, 0, buf.length);
        }
    }

    /**
     * 测试用 RLogin 连接器
     */
    private static final class TestRLoginConnector extends ShellRLoginTtyConnector {

        private TestRLoginConnector(ShellRLoginClient client, StringWriter writer) {
            super(client);
            this.writer = writer;
        }

        private void feed(String text) throws IOException {
            char[] buf = text.toCharArray();
            this.doRead(buf, 0, buf.length);
        }
    }
}
