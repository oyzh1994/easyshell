package cn.oyzh.easyshell.test.term;

import cn.oyzh.common.system.RuntimeUtil;
import cn.oyzh.easyshell.ssh.ShellSSHUtil;
import cn.oyzh.ssh.util.SSHUtil;
import org.junit.Test;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;

/**
 * SSH 终端与 SSH Agent 套接字获取相关功能的测试
 *
 * @author oyzh
 * @since 2025-06-18
 */
public class TermTest {

    /**
     * 执行test1处理
     */
    @Test
    public void test1() {
        String sockFile = RuntimeUtil.execForStr(new String[]{"bash", "-c", "ls -l $SSH_AUTH_SOCK"});
        String sockFile1 = RuntimeUtil.execForStr(new String[]{"zsh", "-c", "ls -l $SSH_AUTH_SOCK"});
        String sockFile2 = RuntimeUtil.execForStr(new String[]{"zsh", "-c", "echo $SSH_AUTH_SOCK && ssh-add -l"});
        String sockFile3 = RuntimeUtil.execForStr(new String[]{"zsh", "-c", "env"});
        String sockFile4 = RuntimeUtil.execForStr(new String[]{"zsh", "-c", "ssh-add -l"});
        String sockFile5 = RuntimeUtil.execForStr(new String[]{"sh", "-c", "echo -n $SSH_AUTH_SOCK"});
        String sockFile6 = RuntimeUtil.execForStr(new String[]{"sh", "-c", "launchctl getenv SSH_AUTH_SOCK"});

        System.out.println(sockFile);
        System.out.println(sockFile1);
        System.out.println(sockFile2);
        System.out.println(sockFile3);
        System.out.println(sockFile4);
        System.out.println(sockFile5);
        System.out.println(sockFile6);
        System.out.println("---" + RuntimeUtil.execForStr(new String[]{"sh", "-c", "echo $SSH_AGENT_PID"}));
    }

    /**
     * 执行test2处理
     */
    @Test
    public void test2() {
        String sockFile = SSHUtil.getSSHAgentSockFile();
        System.out.println(sockFile);
    }

    /**
     * 执行test3处理
     *
     * @throws Exception 异常
     */
    @Test
    public void test3() throws Exception {
        String sockFile = getSSHAuthSock();
        System.out.println(sockFile);
    }

    /**
     * 执行test4处理
     *
     * @throws Exception 异常
     */
    @Test
    public void test4() throws Exception {
        String sockFile = findSSHAgentSocketByPattern();
        System.out.println(sockFile);
    }

    /**
     * 执行test5处理
     *
     * @throws Exception 异常
     */
    @Test
    public void test5() throws Exception {
        String sockFile = SSHUtil.getSSHAgentSockFile();
        System.out.println(sockFile);
    }

    /**
     * 获取SSHAuthSock
     *
     * @return 获取到的SSHAuthSock
     * @throws Exception 异常
     */
    public static String getSSHAuthSock() throws Exception {
        // Step 1: 获取 ssh-agent 的 PID
        ProcessBuilder pb = new ProcessBuilder("pgrep", "-f", "ssh-agent");
        Process process = pb.start();
        BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
        String pid = reader.readLine();

        if (pid == null || pid.trim().isEmpty()) {
            throw new RuntimeException("ssh-agent is not running.");
        }

        // Step 2: 构造 /proc/<pid>/fd 目录路径（macOS 兼容）
        File fdDir = new File("/dev/fd");
        if (!fdDir.exists()) {
            fdDir = new File("/proc/" + pid.trim() + "/fd"); // Linux only
        }

        if (!fdDir.exists()) {
            throw new RuntimeException("Could not find file descriptors for ssh-agent.");
        }

        // Step 3: 列出所有软链接，寻找指向 ssh-xxx 目录的 socket
        ProcessBuilder lsofPb = new ProcessBuilder("lsof", "-p", pid.trim());
        Process lsofProcess = lsofPb.start();
        BufferedReader lsofReader = new BufferedReader(new InputStreamReader(lsofProcess.getInputStream()));

        String line;
        while ((line = lsofReader.readLine()) != null) {
            if (line.contains("IPv4") && line.contains("TCP") && line.contains("->")) continue;
            if (line.contains("unix") && line.contains("socket")) {
                String[] parts = line.split("\\s+");
                if (parts.length > 8) {
                    String path = parts[8];
                    if (path.contains("/ssh-") && path.contains("agent.")) {
                        System.out.println("Found SSH_AUTH_SOCK path: " + path);
                        return path;
                    }
                }
            }
        }

        throw new RuntimeException("Could not find valid SSH_AUTH_SOCK socket path.");
    }

    /**
     * 查找SSHAgentSocketBy模式
     *
     * @return 结果字符串
     * @throws IOException 异常
     * @throws InterruptedException 异常
     */
    public static String findSSHAgentSocketByPattern() throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder("find", "/tmp/ssh-*/", "-name", "agent.*");
        Process process = pb.start();

        BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
        String path = reader.readLine();

        int exitCode = process.waitFor();
        if (exitCode != 0 || path == null || path.isEmpty()) {
            throw new RuntimeException("No SSH agent socket found in /tmp/ssh-*/");
        }

        return path.trim();
    }

}
