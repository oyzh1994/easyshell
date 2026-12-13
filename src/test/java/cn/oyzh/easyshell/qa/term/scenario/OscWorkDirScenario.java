package cn.oyzh.easyshell.qa.term.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.term.TermAssert;
import cn.oyzh.easyshell.qa.term.TermDriver;
import cn.oyzh.easyshell.qa.term.TermScenario;
import cn.oyzh.easyshell.ssh.ShellOscParser;
import cn.oyzh.easyshell.ssh.ShellSSHUtil;

/**
 * SSH 专有场景：OSC 工作目录上报与提示符回退解析。
 *
 * <p>OSC 集成是 SSH 终端的增量工作目录能力，其他协议不具备该链路，
 * 显式记录 SKIP。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class OscWorkDirScenario implements TermScenario {

    private static final String NAME = "osc-workdir";

    private static final String ESC = "\u001B";

    private static final String BEL = "\u0007";

    private static final String ST = ESC + "\\";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(TermDriver driver, CoverageMatrix matrix) {
        if (!driver.supportsOsc()) {
            TermAssert.skip(driver, matrix, NAME, "osc-parse", "协议不支持 OSC 工作目录上报");
            return;
        }
        TermAssert.check(driver, matrix, NAME, "osc-parse", () -> {
            ShellOscParser parser = new ShellOscParser();
            TermAssert.equals("/srv/app",
                    parser.parseCwd(ESC + "]7;file://server/srv/app" + BEL), "OSC7 BEL 解析错误");
            TermAssert.equals("/tmp/project",
                    parser.parseCwd(ESC + "]7;file://localhost/tmp/project" + ST), "OSC7 ST 解析错误");
            TermAssert.equals("/opt/data",
                    parser.parseCwd(ESC + "]9;9;/opt/data" + BEL), "OSC9 解析错误");
            TermAssert.equals("user@host:/srv/app$",
                    ShellOscParser.removeOsc("user@host:/srv/app$" + ESC + "]0;title" + BEL),
                    "OSC 标题清理错误");
        });

        TermAssert.check(driver, matrix, NAME, "worker-dir-resolve", () -> {
            TermAssert.equals("/srv/app",
                    ShellSSHUtil.resolveWorkerDir(ESC + "]7;file://server/srv/app" + BEL, "/home/demo"),
                    "工作目录解析（OSC）错误");
            TermAssert.equals("/home/demo",
                    ShellSSHUtil.resolveWorkerDir("[user@host ~]$", "/home/demo"),
                    "工作目录解析（提示符回退）错误");
            TermAssert.equals("/tmp/a b/中文+c",
                    ShellSSHUtil.resolveWorkerDir(
                            ESC + "]7;file:///tmp/a%20b/%E4%B8%AD%E6%96%87+c" + BEL, null),
                    "百分号编码目录解析错误");
        });

        TermAssert.check(driver, matrix, NAME, "command-quote", () -> {
            TermAssert.equals("'echo '\"'\"'x'\"'\"''",
                    ShellSSHUtil.quoteCommand("echo 'x'"), "POSIX 命令引用错误");
            TermAssert.equals("'O''Brien'",
                    ShellSSHUtil.quotePowerShellArgument("O'Brien"), "PowerShell 参数引用错误");
        });
    }
}
