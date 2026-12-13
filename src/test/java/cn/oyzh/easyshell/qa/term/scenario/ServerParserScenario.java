package cn.oyzh.easyshell.qa.term.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.term.TermAssert;
import cn.oyzh.easyshell.qa.term.TermDriver;
import cn.oyzh.easyshell.qa.term.TermScenario;
import cn.oyzh.easyshell.ssh.docker.ShellDockerParser;
import cn.oyzh.easyshell.ssh.exec.ShellSSHExecParser;
import cn.oyzh.easyshell.ssh.process.ShellProcessInfo;
import cn.oyzh.easyshell.ssh.process.ShellProcessParser;

import java.util.List;
import java.util.Map;

/**
 * SSH 专有场景：服务端命令输出解析（磁盘 / Docker / 进程）。
 *
 * <p>这些解析器只在 SSH 执行通道使用；用固定文本覆盖典型 Linux / Windows
 * 输出格式与 command-not-found 兜底，确保解析逻辑不因协议改造回归。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class ServerParserScenario implements TermScenario {

    private static final String NAME = "server-parser";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(TermDriver driver, CoverageMatrix matrix) {
        if (!driver.supportsServerParser()) {
            TermAssert.skip(driver, matrix, NAME, "server-parser", "协议不使用服务端命令输出解析器");
            return;
        }
        TermAssert.check(driver, matrix, NAME, "disk-parser", () -> {
            String output = "Filesystem Size Used Avail Use% Mounted on\n"
                    + "/dev/sda1 100G 40G 60G 40% /\n";
            List<?> disks = ShellSSHExecParser.diskForLinux(output);
            TermAssert.equals(1, disks.size(), "Linux 磁盘解析条数错误");
            TermAssert.equals("/dev/sda1",
                    ((cn.oyzh.easyshell.ssh.exec.ShellSSHDiskInfo) disks.get(0)).getFileSystem(),
                    "文件系统名解析错误");
            TermAssert.equals("40%",
                    ((cn.oyzh.easyshell.ssh.exec.ShellSSHDiskInfo) disks.get(0)).getUse(),
                    "使用率解析错误");
            TermAssert.equals(List.of(), ShellSSHExecParser.diskForLinux(""),
                    "空输出应解析为空列表");
        });

        TermAssert.check(driver, matrix, NAME, "docker-parser", () -> {
            String ps = "abc123\tnode:20\t\"node app.js\"\t2 days ago\tUp 1 hour\t0.0.0.0:3000->3000/tcp\t/app\n";
            TermAssert.equals(1, ShellDockerParser.ps(ps).size(), "docker ps 解析条数错误");
            TermAssert.equals("abc123", ShellDockerParser.ps(ps).get(0).getContainerId(),
                    "容器 ID 解析错误");
            String images = "node\t20\tabc123\t2 days ago\t300MB\n";
            TermAssert.equals(1, ShellDockerParser.images(images).size(), "docker images 解析条数错误");
            String ports = "3000/tcp -> 0.0.0.0:3000\n";
            TermAssert.equals(1, ShellDockerParser.port(ports).size(), "docker port 解析条数错误");
            String resource = "100\t200\t300\t400\t500\t600\n";
            TermAssert.equals(100L, ShellDockerParser.resource(resource).getMemory(),
                    "docker resource memory 解析错误");
            TermAssert.equals(List.of(), ShellDockerParser.ps("bash: docker: command not found"),
                    "command-not-found 应返回空列表");
        });

        TermAssert.check(driver, matrix, NAME, "process-parser", () -> {
            String output = "USER PID %CPU %MEM VSZ RSS TTY STAT START TIME COMMAND\n"
                    + "root 1 0.0 0.3 23680 14256 ? Ss Oct 23 00:00:54 /sbin/init splash\n";
            List<ShellProcessInfo> processes = ShellProcessParser.psForUnix(output);
            TermAssert.equals(1, processes.size(), "进程解析条数错误");
            TermAssert.equals(1, processes.get(0).getPid(), "进程 PID 解析错误");
            TermAssert.equals("/sbin/init splash", processes.get(0).getCommand(), "进程命令解析错误");

            String ss = """
                    Netid State Recv-Q Send-Q Local Address:Port Peer Address:Port Process
                    tcp LISTEN 0 4096 0.0.0.0:22 0.0.0.0:* users:(("sshd",pid=1188,fd=3))
                    """;
            Map<Integer, List<Integer>> ports = ShellProcessParser.parseLinuxPorts(ss);
            TermAssert.equals(List.of(22), ports.get(1188), "ss 端口解析错误");
        });
    }
}
