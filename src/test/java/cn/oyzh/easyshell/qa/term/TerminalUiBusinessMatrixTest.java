package cn.oyzh.easyshell.qa.term;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.ssh.ShellOscParser;
import cn.oyzh.easyshell.ssh.ShellSSHUtil;
import cn.oyzh.easyshell.ssh.process.ShellProcessInfo;
import cn.oyzh.easyshell.ssh.process.ShellProcessParser;
import org.junit.AfterClass;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.List;
import cn.oyzh.easyshell.ssh.exec.ShellSSHDiskInfo;
import cn.oyzh.easyshell.ssh.exec.ShellSSHExecParser;

import static org.junit.Assert.assertFalse;

/**
 * 终端 UI 业务矩阵：验证终端交互面板背后真实调用的工具、DTO 与解析器逻辑。
 *
 * <p>对标 {@code NoSqlUiBusinessMatrixTest} / {@code FileUiBusinessMatrixTest}，聚焦终端
 * UI 面板依赖、但无需弹窗即可无头驱动的逻辑：连接面板的终端协议与配置默认值、
 * 工作目录的 OSC/提示符回退解析、命令注入安全（引用与 PATH 注入）、服务端信息解析器、
 * 心跳/OSC 开关配置。全部为纯逻辑场景，不依赖真服务。经典案例取自
 * xterm ctlseqs（OSC 7/9、BEL/ST 终止）、esctest（异常序列恢复）、
 * OpenSSH regress（TERM 协商、命令引用）与主流 shell 提示符形态。</p>
 *
 * @author oyzh
 *
 * @since 2026-12-13
 */
public class TerminalUiBusinessMatrixTest {

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static final String UI = "term-ui";

    private static final String ESC = "\u001B";

    private static final String BEL = "\u0007";

    private static final String ST = ESC + "\\";

    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render("Terminal UI business QA coverage matrix"));
        assertFalse("终端 UI 业务矩阵存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    private static ShellConnect connect(String type) {
        ShellConnect connect = new ShellConnect();
        connect.setId("qa-term-ui");
        connect.setName("qa-term-ui");
        connect.setType(type);
        connect.setHost("127.0.0.1:2222");
        connect.setUser("u");
        connect.setPassword("p");
        return connect;
    }

    /**
     * 连接面板：终端协议判定。终端页只对交互型协议开放。
     */
    @Test
    public void termProtocolDetect() {
        ScenarioAssert.check(UI, MATRIX, "ui.term-protocol", "交互型协议判定", () -> {
            ScenarioAssert.isTrue(connect("ssh").isTermType(), "ssh 应为终端协议");
            ScenarioAssert.isTrue(connect("telnet").isTermType(), "telnet 应为终端协议");
            ScenarioAssert.isTrue(connect("serial").isTermType(), "serial 应为终端协议");
            ScenarioAssert.isTrue(connect("rlogin").isTermType(), "rlogin 应为终端协议");
            ScenarioAssert.isTrue(connect("rsh").isTermType(), "rsh 应为终端协议");
            ScenarioAssert.isTrue(!connect("s3").isTermType(), "s3 不应为终端协议");
        });
    }

    /**
     * 连接面板：终端配置默认值。空值应回落到产品默认，不能让 UI 显示 null。
     */
    @Test
    public void termConfigDefaults() {
        ScenarioAssert.check(UI, MATRIX, "ui.term-config", "termType/charset/超时默认值", () -> {
            ShellConnect connect = connect("ssh");
            ScenarioAssert.equals("xterm-256color", connect.getTermType(), "termType 默认");
            ScenarioAssert.equals("utf-8", connect.getCharset(), "charset 默认");
            ScenarioAssert.equals(5, connect.getConnectTimeOut(), "connectTimeOut 默认");
            ScenarioAssert.equals(3, connect.getExecuteTimeOut(), "executeTimeOut 默认");
            ScenarioAssert.equals(30, connect.getSessionTimeOut(), "sessionTimeOut 默认");
            // 非法低值也应回落到下限，避免 UI 传入 0 导致连接立即超时
            connect.setConnectTimeOut(1);
            connect.setSessionTimeOut(0);
            ScenarioAssert.equals(5, connect.getConnectTimeOut(), "connectTimeOut 下限回落");
            ScenarioAssert.equals(30, connect.getSessionTimeOut(), "sessionTimeOut 下限回落");
        });
    }

    /**
     * OSC 工作目录解析：xterm ctlseqs 的 BEL/ST 两种终止符与多种 shell 实现。
     */
    @Test
    public void oscCwdParsing() {
        ScenarioAssert.check(UI, MATRIX, "ui.osc-cwd", "OSC7/OSC9 BEL/ST 解析", () -> {
            ShellOscParser parser = new ShellOscParser();
            ScenarioAssert.equals("/srv/app",
                    parser.parseCwd(ESC + "]7;file://server/srv/app" + BEL), "OSC7 BEL");
            ScenarioAssert.equals("/tmp/project",
                    parser.parseCwd(ESC + "]7;file://localhost/tmp/project" + ST), "OSC7 ST");
            ScenarioAssert.equals("/opt/data",
                    parser.parseCwd(ESC + "]9;9;/opt/data" + BEL), "OSC9 ConEmu");
            ScenarioAssert.equals("/tmp/a b/中文+c",
                    parser.parseCwd(ESC + "]7;file:///tmp/a%20b/%E4%B8%AD%E6%96%87+c" + BEL),
                    "百分号编码，+ 不得转空格");
            // Windows 盘符路径统一规范化为 POSIX 风格 /C:/...（与 Git Bash/MSYS2 一致）
            ScenarioAssert.equals("/C:/Users/demo",
                    parser.parseCwd(ESC + "]7;file:///C:/Users/demo" + BEL), "Windows file URI 规范化");
        });
    }

    /**
     * OSC 增量解析：esctest 式异常序列恢复——分片到达、未终止序列不得吞掉后续输出、
     * 非法百分号与控制字符不得污染目录。
     */
    @Test
    public void oscIncrementalRecovery() {
        ScenarioAssert.check(UI, MATRIX, "ui.osc-recovery", "OSC 分片与异常恢复", () -> {
            ShellOscParser parser = new ShellOscParser();
            // 完整 OSC 跨两块到达：状态机必须保留半条序列
            ScenarioAssert.equals(null, parser.parseCwd("prompt$ " + ESC + "]7;file://h/east"), "半条 OSC 不应产出目录");
            ScenarioAssert.equals("/east/west", parser.parseCwd("/west" + BEL + "prompt$ "), "跨块 OSC 续传");
            // 未终止 OSC 遇换行应放弃，后续普通输出不得被吞
            parser.reset();
            ScenarioAssert.equals(null, parser.parseCwd(ESC + "]7;file://h/bad\n"), "未终止 OSC 应放弃");
            ScenarioAssert.equals(null, parser.parseCwd("normal output"), "后续输出不应被吞");
            // 控制字符注入：OSC 载荷含 CR/LF 时不可作为目录
            ScenarioAssert.equals(null, parser.parseCwd(ESC + "]7;file://h/tmp/bad\n/path" + BEL), "控制字符应拒绝");
            // reset 后状态干净
            parser.reset();
            ScenarioAssert.equals("/clean", parser.parseCwd(ESC + "]7;file://h/clean" + BEL), "reset 后可正常解析");
        });
    }

    /**
     * 工作目录提示符回退：主流 shell 提示符形态（bash/zsh/fish/PowerShell）与 git 装饰。
     * 对标 tmux prompt 检测与 xterm OSC 133 的回退需求。
     */
    @Test
    public void promptWorkDirFallback() {
        ScenarioAssert.check(UI, MATRIX, "ui.prompt-workdir", "提示符回退解析", () -> {
            ScenarioAssert.equals("/srv/app",
                    ShellSSHUtil.resolveWorkerDir("[user@host srv/app]#", "/home/user"), "方括号提示符");
            ScenarioAssert.equals("/home/user",
                    ShellSSHUtil.resolveWorkerDir("user@host:~$", "/home/user"), "~ 展开");
            ScenarioAssert.equals("/tmp/demo",
                    ShellSSHUtil.resolveWorkerDir("user@host:/tmp/demo$", "/home/user"), "冒号提示符");
            // Windows 路径统一规范化为 /C:/... 形式
            ScenarioAssert.equals("/C:/work",
                    ShellSSHUtil.resolveWorkerDir("PS C:\\work>", "C:\\Users\\u"), "PowerShell 提示符");
            // OSC 优先于提示符
            ScenarioAssert.equals("/osc/path",
                    ShellSSHUtil.resolveWorkerDir(ESC + "]7;file://h/osc/path" + BEL + "user@host:~$", "/home/user"),
                    "OSC 应优先于提示符");
            // 纯命令输出无提示符时不猜测，返回 null（不能把普通输出误判成目录）
            ScenarioAssert.equals(null,
                    ShellSSHUtil.resolveWorkerDir("just a plain output line", "/home/user"), "无提示符不误判");
        });
    }

    /**
     * 命令注入安全：POSIX / cmd.exe / PowerShell 参数引用（OpenSSH regress 的引用边界）。
     */
    @Test
    public void commandQuoting() {
        ScenarioAssert.check(UI, MATRIX, "ui.command-quote", "POSIX/CMD/PowerShell 引用", () -> {
            ScenarioAssert.equals("'echo '\"'\"'x'\"'\"''", ShellSSHUtil.quoteCommand("echo 'x'"), "POSIX 单引号转义");
            ScenarioAssert.equals("'a b'", ShellSSHUtil.quoteCommand("a b"), "POSIX 空格引用");
            ScenarioAssert.equals("\"a b\"", ShellSSHUtil.quoteCmdArgument("a b"), "CMD 参数引用");
            ScenarioAssert.equals("\"ab\"", ShellSSHUtil.quoteCmdArgument("a\"b"), "CMD 去双引号");
            ScenarioAssert.equals("'O''Brien'", ShellSSHUtil.quotePowerShellArgument("O'Brien"), "PowerShell 单引号双写");
        });
    }

    /**
     * PATH 注入：POSIX/CSH/CMD/PowerShell/Windows-POSIX 与不安全路径回退。
     * 包级可见的 ShellExecCommandResolver 通过反射驱动，避免为测试放宽可见性。
     */
    @Test
    public void pathInjection() throws Exception {
        ScenarioAssert.checkThrows(UI, MATRIX, "ui.path-injection", "各 shell PATH 注入与回退", () -> {
            Class<?> resolver = Class.forName("cn.oyzh.easyshell.ssh.ShellExecCommandResolver");
            Class<?> family = Class.forName("cn.oyzh.easyshell.ssh.ShellExecCommandResolver$Family");
            Method resolve = resolver.getDeclaredMethod("resolve", String.class, String.class, family);
            resolve.setAccessible(true);
            Object posix = Enum.valueOf((Class) family, "POSIX");
            Object csh = Enum.valueOf((Class) family, "CSH");
            Object cmd = Enum.valueOf((Class) family, "CMD");
            Object ps = Enum.valueOf((Class) family, "POWERSHELL");
            Object unsupported = Enum.valueOf((Class) family, "UNSUPPORTED");

            String p = (String) resolve.invoke(null, "echo ok", "/custom/bin", posix);
            ScenarioAssert.isTrue(p.contains("PATH='/custom/bin':\"$PATH\"; export PATH; "), "POSIX 注入片段");
            ScenarioAssert.isTrue(p.endsWith("echo ok"), "POSIX 保留原命令");
            ScenarioAssert.equals("setenv PATH '/custom/bin':\"$PATH\"; echo ok",
                    resolve.invoke(null, "echo ok", "/custom/bin", csh), "CSH 注入");
            ScenarioAssert.equals("echo ok", resolve.invoke(null, "echo ok", "/custom/bin", unsupported), "UNSUPPORTED 回退");
            // 危险字符路径必须原样返回，避免注入破坏命令。NUL/CR/LF 是跨 shell 通用危险字符。
            ScenarioAssert.equals("echo ok", resolve.invoke(null, "echo ok", "C:/bad\"path", cmd), "CMD 危险路径回退");
            ScenarioAssert.equals("echo ok", resolve.invoke(null, "echo ok", "C:/bad\npath", ps), "PS 换行路径回退");
            ScenarioAssert.equals("echo ok", resolve.invoke(null, "echo ok", "C:/bad\rpath", posix), "POSIX CR 路径回退");
            // 单引号在 PowerShell 下被安全双写，属于合法注入而非回退
            String psQuoted = (String) resolve.invoke(null, "echo ok", "C:/bad'path", ps);
            ScenarioAssert.isTrue(psQuoted.contains("''"), "PS 单引号应双写转义");
        });
    }

    /**
     * 服务端信息解析：磁盘、进程、端口，来自真实命令输出格式的样本（OpenSSH exec 通道）。
     */
    @Test
    public void serverInfoParsing() {
        ScenarioAssert.check(UI, MATRIX, "ui.server-info", "磁盘/进程/端口解析", () -> {
            List<?> disks = ShellSSHExecParser.diskForLinux(
                    "Filesystem Size Used Avail Use% Mounted on\n/dev/sda1 100G 40G 60G 40% /\n");
            ScenarioAssert.equals(1, disks.size(), "磁盘解析条数");
            ScenarioAssert.equals("40%",
                    ((ShellSSHDiskInfo) disks.get(0)).getUse(), "磁盘使用率");
            ScenarioAssert.equals(List.of(),
                    ShellSSHExecParser.diskForLinux(""), "空输出解析");
            List<ShellProcessInfo> processes =
                    ShellProcessParser.psForUnix(
                            "USER PID %CPU %MEM VSZ RSS TTY STAT START TIME COMMAND\n"
                                    + "root 1 0.0 0.3 23680 14256 ? Ss Oct 23 00:00:54 /sbin/init\n");
            ScenarioAssert.equals(1, processes.size(), "进程解析条数");
            ScenarioAssert.equals("/sbin/init", processes.get(0).getCommand(), "进程命令");
        });
    }

    /**
     * 终端连接配置：心跳间隔与 OSC 开关的 DTO 读写与非法值回退。
     */
    @Test
    public void termConnectConfig() {
        ScenarioAssert.check(UI, MATRIX, "ui.term-connect-config", "心跳/OSC 开关配置", () -> {
            ShellConnect connect = connect("ssh");
            ScenarioAssert.equals(60, ShellSSHUtil.getHeartbeatInterval(connect), "心跳默认 60");
            ShellSSHUtil.setHeartbeatInterval(connect, 120);
            ScenarioAssert.equals(120, ShellSSHUtil.getHeartbeatInterval(connect), "心跳可配置");
            ShellSSHUtil.setHeartbeatInterval(connect, 99999);
            ScenarioAssert.equals(60, ShellSSHUtil.getHeartbeatInterval(connect), "超范围心跳回落默认");
            ScenarioAssert.equals(false, ShellSSHUtil.isEnableOscWorkerDir(connect), "OSC 默认关闭");
            ShellSSHUtil.setEnableOscWorkerDir(connect, true);
            ScenarioAssert.equals(true, ShellSSHUtil.isEnableOscWorkerDir(connect), "OSC 可开启");
        });
    }
}
