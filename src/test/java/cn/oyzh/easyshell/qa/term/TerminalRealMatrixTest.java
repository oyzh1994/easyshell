package cn.oyzh.easyshell.qa.term;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.ssh.ShellSSHClient;
import cn.oyzh.easyshell.ssh.ShellSSHShell;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import cn.oyzh.easyshell.ssh.ShellSSHUtil;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 终端真服务矩阵：产品 SSH 客户端真实连接本地 docker SSH（qa-sftp，127.0.0.1:2222）。
 *
 * <p>区别于 {@link TerminalProtocolMatrixTest} 的协议适配层逻辑校验，本矩阵走真实
 * 会话：exec 通道的字节透明 / 大输出 / UTF-8 / CJK / 二进制，pty 通道的 TERM 协商、
 * OSC 7 工作目录上报、窗口尺寸（SIGWINCH）、提示符与 bracketed paste，以及认证失败、
 * 重连、资源释放。经典案例取自 xterm ctlseqs、OpenSSH regress（connect / exit-status /
 * rekey / envpass）、libssh2 test_read.c（分块读取）与 tmux regress（尺寸 / UTF-8）。
 * 连接信息可用 -Dterm.ssh.host / -Dterm.ssh.user / -Dterm.ssh.password 覆盖。</p>
 *
 * @author oyzh
 *
 * @since 2026-12-13
 */
public class TerminalRealMatrixTest {

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static final String SSH = "docker-ssh";

    private static final String HOST = System.getProperty("term.ssh.host", "127.0.0.1:2222");

    private static final String USER = System.getProperty("term.ssh.user", "root");

    private static final String PASSWORD = System.getProperty("term.ssh.password", "123456");

    @BeforeClass
    public static void probeService() {
        // 本矩阵走纯 SSH 会话，不构造 JavaFX 控件；不启动 toolkit，避免非守护线程拖住 JVM 退出。
        //（ShellClientChecker 心跳的 "Toolkit not initialized" 是无害日志，与场景判定无关。）
        try {
            java.net.Socket socket = new java.net.Socket();
            socket.connect(new java.net.InetSocketAddress(host(), port()), 3000);
            socket.close();
        } catch (Exception ex) {
            throw new IllegalStateException("本地 SSH 服务不可达，请先启动 docker qa-sftp: " + HOST, ex);
        }
    }

    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render("Terminal real-service QA coverage matrix"));
        assertFalse("终端真服务矩阵存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    private static String host() {
        int idx = HOST.lastIndexOf(':');
        return idx > 0 ? HOST.substring(0, idx) : HOST;
    }

    private static int port() {
        int idx = HOST.lastIndexOf(':');
        if (idx <= 0) {
            return 22;
        }
        try {
            return Integer.parseInt(HOST.substring(idx + 1));
        } catch (NumberFormatException ex) {
            return 22;
        }
    }

    private static ShellConnect connect() {
        return connect("xterm-256color");
    }

    private static ShellSSHClient client() {
        return client(connect());
    }

    private static ShellSSHClient client(String termType) {
        return client(connect(termType));
    }

    /**
     * 统一构造客户端并禁用认证失败弹窗。
     *
     * <p>产品默认 verifyFailureCallback = ShellSSHUtil::onVerifyFailure，错误密码时会
     * FXUtil.runWait(ShellViewFactory.sshAuth(...)) 弹模态认证窗并同步等待，无头测试里会
     * 阻塞流程（启动 toolkit 后尤其明显，曾挂住）。测试客户端必须把回调替换为直接返回
     * null，让认证失败立即抛异常，不弹任何界面。</p>
     */
    private static ShellSSHClient client(ShellConnect connect) {
        ShellSSHClient client = new ShellSSHClient(connect);
        client.setVerifyFailureCallback(c -> null);
        return client;
    }

    private static ShellConnect connect(String termType) {
        ShellConnect connect = new ShellConnect();
        connect.setId("qa-term-real");
        connect.setName("qa-term-real");
        connect.setType("ssh");
        connect.setHost(HOST);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setCharset("UTF-8");
        connect.setTermType(termType);
        connect.setConnectTimeOut(6);
        return connect;
    }

    private static String b64(String s) {
        return Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 连接元数据：真实会话建立、whoami、连接状态。对标 OpenSSH regress connect。
     */
    @Test
    public void connectAndMetadata() {
        ScenarioAssert.checkThrows(SSH, MATRIX, "real.connect", "真实会话与 whoami", () -> {
            ShellSSHClient client = client();
            try {
                client.start(6000);
                assertTrue("应建立真实连接", client.isConnected());
                ScenarioAssert.equals("root", client.execUtf8("whoami").trim(), "whoami");
                ScenarioAssert.equals("/root", client.execUtf8("pwd").trim(), "初始工作目录");
            } finally {
                client.close();
            }
        });
    }

    /**
     * 认证失败：错误密码必须进入 FAILED 状态且抛异常，不得静默返回可用连接。
     */
    @Test
    public void authFailure() {
        ScenarioAssert.checkThrows(SSH, MATRIX, "real.auth-failure", "错误密码认证失败", () -> {
            ShellConnect bad = connect();
            bad.setPassword("definitely-wrong-password");
            bad.setConnectTimeOut(3);
            ShellSSHClient client = client(bad);
            boolean threw = false;
            try {
                client.start(3000);
            } catch (Exception ex) {
                threw = true;
            } finally {
                client.close();
            }
            assertTrue("错误密码必须抛认证异常", threw);
        });
    }

    /**
     * exec 字节透明：CRLF/LF 原样保留、NUL 不截断（对标 OpenSSH exec 通道与
     * libssh2 test_read.c 的分块读取不变量）。用 Base64 包裹避免显示层干扰。
     */
    @Test
    public void execByteTransparency() {
        ScenarioAssert.checkThrows(SSH, MATRIX, "real.exec-bytes", "CRLF/LF 与 NUL 透明", () -> {
            ShellSSHClient client = client();
            try {
                client.start(6000);
                String crlf = client.execUtf8("printf 'A\\r\\nB\\nC'");
                ScenarioAssert.equals(b64("A\r\nB\nC"), b64(crlf), "CRLF/LF 应逐字节保留");
                String nul = client.execUtf8("printf 'a\\000b'");
                ScenarioAssert.equals(b64("a\0b"), b64(nul), "NUL 不应截断输出");
            } finally {
                client.close();
            }
        });
    }

    /**
     * exec UTF-8/CJK/emoji：多字节字符跨缓冲区完整回读（对标 tmux UTF-8-test）。
     */
    @Test
    public void execUtf8() {
        ScenarioAssert.checkThrows(SSH, MATRIX, "real.exec-utf8", "中文/emoji 回读", () -> {
            ShellSSHClient client = client();
            try {
                client.start(6000);
                ScenarioAssert.equals("中文😀", client.execUtf8("printf '中文😀'"), "UTF-8 多字节回读");
                String path = client.execUtf8("printf '/tmp/中文 目录'");
                ScenarioAssert.equals("/tmp/中文 目录", path, "含空格与中文路径回读");
            } finally {
                client.close();
            }
        });
    }

    /**
     * exec 大输出：2000 行 seq 完整回读，行数与首尾不丢（对标 libssh2 大块读取）。
     */
    @Test
    public void execLargeOutput() {
        ScenarioAssert.checkThrows(SSH, MATRIX, "real.exec-large", "大输出分块不丢字节", () -> {
            ShellSSHClient client = client();
            try {
                client.start(6000);
                String out = client.execUtf8("seq 1 2000");
                java.util.List<String> lines = out.lines().toList();
                ScenarioAssert.equals(2000, lines.size(), "2000 行应完整回读");
                ScenarioAssert.equals("1", lines.get(0), "首行");
                ScenarioAssert.equals("2000", lines.get(lines.size() - 1), "末行");
            } finally {
                client.close();
            }
        });
    }

    /**
     * exec 退出码：非 0 退出不应丢失已产生的输出（对标 OpenSSH regress exit-status）。
     */
    @Test
    public void execExitStatus() {
        ScenarioAssert.checkThrows(SSH, MATRIX, "real.exec-exit", "非 0 退出保留输出", () -> {
            ShellSSHClient client = client();
            try {
                client.start(6000);
                ScenarioAssert.equals("hi", client.execUtf8("printf hi; exit 7").trim(), "退出前输出应保留");
            } finally {
                client.close();
            }
        });
    }

    /**
     * TERM 协商：exec 通道 TERM=dumb；pty 通道应回显连接配置的 xterm-256color
     * （对标 RFC 4254 pty-req 与 OpenSSH envpass）。
     */
    @Test
    public void termNegotiation() {
        ScenarioAssert.checkThrows(SSH, MATRIX, "real.term-negotiate", "exec/pty TERM 协商", () -> {
            ShellSSHClient execClient = client();
            try {
                execClient.start(6000);
                ScenarioAssert.equals("dumb", execClient.execUtf8("printf %s \"$TERM\"").trim(), "exec 通道 TERM");
            } finally {
                execClient.close();
            }
            ShellSSHClient ptyClient = client("xterm-256color");
            try {
                ptyClient.start(6000);
                ShellSSHShell shell = ptyClient.openShell();
                drain(shell.getInputStream(), 300);
                write(shell, "printf 'TERM=<%s>\\n' \"$TERM\"\n");
                String out = drain(shell.getInputStream(), 700);
                assertTrue("pty TERM 应为 xterm-256color: " + out, out.contains("TERM=<xterm-256color>"));
            } finally {
                ptyClient.close();
            }
        });
    }

    /**
     * OSC 7 工作目录上报：pty 中 shell 通过 OSC 7 上报当前目录，产品解析器应还原
     *（对标 xterm ctlseqs OSC 7 与 VTE/kitty 的 cwd 上报）。
     */
    @Test
    public void oscWorkerDir() {
        ScenarioAssert.checkThrows(SSH, MATRIX, "real.osc-workdir", "真实 OSC7 上报解析", () -> {
            ShellSSHClient client = client();
            try {
                client.start(6000);
                ShellSSHShell shell = client.openShell();
                drain(shell.getInputStream(), 300);
                write(shell, "printf '\\033]7;file://qa-host/tmp/osc-real\\007'; pwd\n");
                String out = drain(shell.getInputStream(), 800);
                String resolved = ShellSSHUtil.resolveWorkerDir(out, "/root");
                ScenarioAssert.equals("/tmp/osc-real", resolved, "真实 OSC7 目录解析");
            } finally {
                client.close();
            }
        });
    }

    /**
     * 窗口尺寸：pty resize 后远端 stty size 应反映新尺寸（对标 RFC 4254 window-change
     * 与 OpenSSH regress resize；SIGWINCH 链路三段中的远端感知）。
     */
    @Test
    public void terminalResize() {
        ScenarioAssert.checkThrows(SSH, MATRIX, "real.resize", "pty resize 远端感知", () -> {
            ShellSSHClient client = client();
            try {
                client.start(6000);
                ShellSSHShell shell = client.openShell();
                client.setPtySize(132, 43, 0, 0);
                Thread.sleep(600); // setPtySize 有防抖
                drain(shell.getInputStream(), 300);
                write(shell, "stty size\n");
                String out = drain(shell.getInputStream(), 700);
                assertTrue("远端 stty 应反映 43 132: " + out, out.contains("43 132"));
            } finally {
                client.close();
            }
        });
    }

    /**
     * 提示符与 bracketed paste：pty 输出应含真实 shell 提示符，且开启 bracketed paste
     * 模式（对标 xterm ctlseqs DECSET 2004 与 tmux paste 回归）。
     */
    @Test
    public void promptAndBracketedPaste() {
        ScenarioAssert.checkThrows(SSH, MATRIX, "real.prompt-paste", "提示符与 bracketed paste", () -> {
            ShellSSHClient client = client();
            try {
                client.start(6000);
                ShellSSHShell shell = client.openShell();
                String banner = drain(shell.getInputStream(), 700);
                assertTrue("应出现 shell 提示符: " + banner, banner.contains("#") || banner.contains("$"));
                assertTrue("应开启 bracketed paste (ESC[?2004h): " + banner, banner.contains("?2004h"));
            } finally {
                client.close();
            }
        });
    }

    /**
     * 重连：reconnect 后会话应可继续执行命令（对标 OpenSSH regress rekey / connect）。
     */
    @Test
    public void reconnect() {
        ScenarioAssert.checkThrows(SSH, MATRIX, "real.reconnect", "重连后仍可执行", () -> {
            ShellSSHClient client = client();
            try {
                client.start(6000);
                ScenarioAssert.equals("before", client.execUtf8("printf before").trim(), "重连前");
                client.reconnect();
                assertTrue("重连后应连接", client.isConnected());
                ScenarioAssert.equals("after", client.execUtf8("printf after").trim(), "重连后");
            } finally {
                client.close();
            }
        });
    }

    /** 读取输出直到空闲（无头 telnet/pty 交互的通用做法）。 */
    private static String drain(InputStream in, long idleMillis) throws Exception {
        StringBuilder sb = new StringBuilder();
        long last = System.currentTimeMillis();
        byte[] buf = new byte[4096];
        while (System.currentTimeMillis() - last < idleMillis) {
            if (in.available() > 0) {
                int n = in.read(buf);
                if (n > 0) {
                    sb.append(new String(buf, 0, n, StandardCharsets.UTF_8));
                    last = System.currentTimeMillis();
                }
            } else {
                Thread.sleep(25);
            }
        }
        return sb.toString();
    }

    /** 向 pty 写入命令。 */
    private static void write(ShellSSHShell shell, String command) throws Exception {
        OutputStream out = shell.getOutputStream();
        out.write(command.getBytes(StandardCharsets.UTF_8));
        out.flush();
    }
}
