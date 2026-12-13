package cn.oyzh.easyshell.qa.term.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.term.TermAssert;
import cn.oyzh.easyshell.qa.term.TermDriver;
import cn.oyzh.easyshell.qa.term.TermScenario;
import cn.oyzh.easyshell.terminal.ShellTtyAuthUtil;

import java.io.StringWriter;

/**
 * Telnet / RLogin 场景：交互式登录提示自动应答。
 *
 * <p>两种协议共用 ShellTtyAuthUtil，但连接器传入的行结束符不同（telnet 为
 * CRLF、rlogin 为 CR）。本场景按协议驱动各自的行结束符验证用户名/密码识别、
 * 跨块解析、ANSI 噪声、重试上限与完成后不再应答，确保协议差异被正确传递。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class AuthPromptScenario implements TermScenario {

    private static final String NAME = "prompt-auth";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(TermDriver driver, CoverageMatrix matrix) {
        String lineEnding = driver.authLineEnding();
        if (lineEnding == null) {
            TermAssert.skip(driver, matrix, NAME, "prompt-auth",
                    "该协议不通过用户名/口令提示自动应答");
            return;
        }
        TermAssert.check(driver, matrix, NAME, "username-password", () -> {
            StringWriter writer = new StringWriter();
            ShellTtyAuthUtil util = new ShellTtyAuthUtil();
            char[] login = "host login: ".toCharArray();
            util.authenticate(login, 0, login.length, "alice", "secret", writer, lineEnding);
            char[] password = "Password: ".toCharArray();
            util.authenticate(password, 0, password.length, "alice", "secret", writer, lineEnding);
            TermAssert.equals("alice" + lineEnding + "secret" + lineEnding,
                    writer.toString(), "用户名/口令自动应答错误");
        });

        TermAssert.check(driver, matrix, NAME, "split-ansi", () -> {
            StringWriter writer = new StringWriter();
            ShellTtyAuthUtil util = new ShellTtyAuthUtil();
            String first = "Log";
            util.authenticate(first.toCharArray(), 0, first.length(), "alice", "secret", writer, lineEnding);
            String second = "in: ";
            util.authenticate(second.toCharArray(), 0, second.length(), "alice", "secret", writer, lineEnding);
            String ansi = "\u001B[32mPassword:\u001B[0m ";
            util.authenticate(ansi.toCharArray(), 0, ansi.length(), "alice", "secret", writer, lineEnding);
            TermAssert.equals("alice" + lineEnding + "secret" + lineEnding,
                    writer.toString(), "跨块提示或 ANSI 过滤失败");
        });

        TermAssert.check(driver, matrix, NAME, "retry-limit", () -> {
            StringWriter writer = new StringWriter();
            ShellTtyAuthUtil util = new ShellTtyAuthUtil(2);
            for (int i = 0; i < 3; i++) {
                util.authenticate("Password: ".toCharArray(), 0, 10, "alice", "secret", writer, lineEnding);
            }
            TermAssert.equals("secret" + lineEnding + "secret" + lineEnding,
                    writer.toString(), "重试次数应被限制为 2");
        });

        TermAssert.check(driver, matrix, NAME, "complete", () -> {
            StringWriter writer = new StringWriter();
            ShellTtyAuthUtil util = new ShellTtyAuthUtil();
            util.complete();
            util.authenticate("Password: ".toCharArray(), 0, 10, "alice", "secret", writer, lineEnding);
            TermAssert.equals("", writer.toString(), "complete 后不应再注入凭据");
        });
    }
}
