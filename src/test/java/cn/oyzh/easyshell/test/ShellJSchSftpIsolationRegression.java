package cn.oyzh.easyshell.test;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.file.ShellFileUtil;
import cn.oyzh.easyshell.sftp.ShellSFTPClient;
import cn.oyzh.easyshell.sftp.ShellSFTPFile;
import cn.oyzh.easyshell.ssh.ShellBaseSSHClient;
import cn.oyzh.easyshell.ssh.ShellSSHClient;
import cn.oyzh.common.file.FileNameUtil;

import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.util.Queue;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 验证 SFTP 与控制命令使用独立 SSH 会话，且长连接流关闭后立即归还通道。
 *
 * @author oyzh
 * @since 2026-10-25
 */
public final class ShellJSchSftpIsolationRegression {

    /**
     * 构造ShellJSchSftpIsolationRegression实例
     */
    private ShellJSchSftpIsolationRegression() {
    }

    /**
     * 程序入口
     *
     * @param args 参数
     */
    public static void main(String[] args) {
        try {
            run();
            System.out.println("SFTP isolation regression passed");
            System.exit(0);
        } catch (Throwable ex) {
            JulLog.error("Exception caught", ex);
            System.exit(1);
        }
    }

    /**
     * 执行运行逻辑
     *
     * @throws Exception 异常
     */
    private static void run() throws Exception {
        ShellJSchTestHosts.Host host = ShellJSchTestHosts.load(Integer.getInteger("test.host.index", 6));
        int contentSize = Integer.getInteger("test.sftp.stream.size", 2 * 1024 * 1024);
        byte[] content = new byte[contentSize];
        new Random(contentSize).nextBytes(content);
        String remote = null;
        try (ShellSSHClient client = new ShellSSHClient(host.newConnect())) {
            client.setVerifyFailureCallback(value -> null);
            ShellJSchTestHosts.acceptHostKeys(client);
            client.start(15_000);
            ShellSFTPClient sftp = client.sftpClient();
            String remoteDir = client.isWindows() ? client.getUserHome() : "/tmp";
            cleanupStaleFiles(sftp, remoteDir);
            remote = FileNameUtil.concat(remoteDir, "easyshell-sftp-isolation-" + UUID.randomUUID());
            AtomicLong uploadProgress = new AtomicLong();
            try (OutputStream output = sftp.putStream(remote, length -> {
                uploadProgress.addAndGet(length);
                return true;
            })) {
                output.write(content);
            }
            require(uploadProgress.get() == content.length, "stream upload progress mismatch");
            require(delayChannels(sftp).isEmpty(), "closed upload stream leaked its SFTP channel");
            require(!client.isTwoFactorAuthenticationUsed(), "non-2FA host was marked as 2FA");
            require(sftp.getSession() != client.getSession(), "SFTP still shares the control SSH session");

            ShellSFTPFile file = sftp.fileInfo(remote);
            int permitsBefore = availablePermits(sftp);
            AtomicLong downloadProgress = new AtomicLong();
            byte[] downloaded;
            try (InputStream input = sftp.getStream(file, length -> {
                downloadProgress.addAndGet(length);
                return true;
            })) {
                require(client.exec("echo control-ok", 3_000).equals("control-ok"),
                        "control command failed while SFTP stream was open");
                downloaded = input.readAllBytes();
            }
            require(java.util.Arrays.equals(content, downloaded), "stream download content mismatch");
            require(downloadProgress.get() == content.length, "stream download progress mismatch");
            require(delayChannels(sftp).isEmpty(), "closed download stream leaked its SFTP channel");
            require(availablePermits(sftp) == permitsBefore, "closed download stream leaked a dynamic channel permit");
            sftp.getSession().disconnect();
            require(sftp.exist(remote), "SFTP did not reconnect its dedicated session");
            require(client.exec("echo control-after-reconnect", 3_000).equals("control-after-reconnect"),
                    "control session was affected by SFTP reconnect");
            sftp.delete(remote);
            remote = null;
        } finally {
            if (remote != null) {
                cleanup(host, remote);
            }
        }
    }

    /**
     * 执行cleanupStaleFiles处理
     *
     * @param sftp 参数
     * @param remoteDir remote目录
     * @throws Exception 异常
     */
    private static void cleanupStaleFiles(ShellSFTPClient sftp, String remoteDir) throws Exception {
        for (ShellSFTPFile file : sftp.lsFile(remoteDir)) {
            if (!file.isDirectory() && file.getFileName().startsWith("easyshell-sftp-isolation-")) {
                sftp.delete(file.getFilePath());
            }
        }
    }

    /**
     * 执行cleanup处理
     *
     * @param host 主机
     * @param remote 参数
     */
    private static void cleanup(ShellJSchTestHosts.Host host, String remote) {
        try (ShellSSHClient cleanup = new ShellSSHClient(host.newConnect())) {
            cleanup.setVerifyFailureCallback(value -> null);
            ShellJSchTestHosts.acceptHostKeys(cleanup);
            cleanup.start(15_000);
            ShellSFTPClient sftp = cleanup.sftpClient();
            if (sftp.exist(remote)) {
                sftp.delete(remote);
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * 获取延迟Channels
     *
     * @param client 客户端
     * @return 处理结果
     * @throws Exception 异常
     */
    private static Queue<?> delayChannels(ShellSFTPClient client) throws Exception {
        Field field = ShellSFTPClient.class.getDeclaredField("delayChannels");
        field.setAccessible(true);
        return (Queue<?>) field.get(client);
    }

    /**
     * 获取availablePermits
     *
     * @param client 客户端
     * @return 处理结果
     * @throws Exception 异常
     */
    private static int availablePermits(ShellSFTPClient client) throws Exception {
        Field field = ShellBaseSSHClient.class.getDeclaredField("dynamicChannelPermits");
        field.setAccessible(true);
        return ((Semaphore) field.get(client)).availablePermits();
    }

    /**
     * 校验
     *
     * @param condition 条件
     * @param message 消息
     */
    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
