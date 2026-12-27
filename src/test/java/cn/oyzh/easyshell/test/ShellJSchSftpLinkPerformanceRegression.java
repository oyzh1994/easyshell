package cn.oyzh.easyshell.test;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.sftp.ShellSFTPFile;
import cn.oyzh.easyshell.sftp.ShellSFTPUtil;
import cn.oyzh.easyshell.ssh.ShellSSHClient;
import com.jcraft.jsch.ChannelSftp;

import java.util.ArrayList;
import java.util.List;

/**
 * 验证目录列举阶段只识别链接类型，不提前解析链接目标。
 *
 * @author oyzh
 * @since 2026-10-22
 */
public final class ShellJSchSftpLinkPerformanceRegression {

    private static final List<String> DEFAULT_PATHS = List.of(
            "/usr/bin", "/usr/local/bin", "/bin", "/sbin", "/usr/sbin");

    /**
     * 构造ShellJSchSftpLinkPerformanceRegression实例
     */
    private ShellJSchSftpLinkPerformanceRegression() {
    }

    /**
     * 程序入口
     *
     * @param args 参数
     */
    public static void main(String[] args) {
        try {
            run();
            System.out.println("JSch SFTP link performance regression passed");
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
        int hostIndex = Integer.getInteger("test.host.index", 1);
        long maxMillis = Long.getLong("test.sftp.link.max.ms", 1000L);
        int iterations = Integer.getInteger("test.sftp.link.iterations", 3);
        List<String> paths = System.getProperty("test.sftp.link.paths") == null
                ? DEFAULT_PATHS
                : List.of(System.getProperty("test.sftp.link.paths").split(","));
        ShellJSchTestHosts.Host host = ShellJSchTestHosts.load(hostIndex);
        System.out.println("SFTP link performance target: " + host);

        try (ShellSSHClient client = new ShellSSHClient(host.newConnect())) {
            client.setVerifyFailureCallback(current -> null);
            ShellJSchTestHosts.acceptHostKeys(client);
            client.start(15000);

            String linkPath = findLinkDirectory(client, paths);
            System.out.println("link directory: " + linkPath);

            for (String path : paths) {
                if (!directoryExists(client, path)) {
                    System.out.println(path + " skipped: directory is unavailable");
                    continue;
                }
                long raw = measureRawLs(client, path);
                long best = Long.MAX_VALUE;
                long worst = 0L;
                List<ShellSFTPFile> files = List.of();
                for (int i = 0; i < iterations; i++) {
                    long start = System.nanoTime();
                    files = client.sftpClient().lsFile(path);
                    long elapsed = elapsedMillis(start);
                    best = Math.min(best, elapsed);
                    worst = Math.max(worst, elapsed);
                }
                System.out.println(path + " entries=" + files.size() + ", links=" + linkCount(files)
                        + ", raw=" + raw + "ms, best=" + best + "ms, worst=" + worst + "ms");
                requireLazyLinks(path, files);
                if (path.equals(linkPath)) {
                    require(worst <= maxMillis, path + " directory listing took " + worst
                            + "ms, expected <= " + maxMillis + "ms");
                }
            }

            requireLazyClickResolution(client, linkPath);
            System.out.println("SFTP link lazy click resolution verified");
        }
    }

    /**
     * 查找Link目录
     *
     * @param client 客户端
     * @param paths 参数
     * @return 结果字符串
     * @throws Exception 异常
     */
    private static String findLinkDirectory(ShellSSHClient client, List<String> paths) throws Exception {
        for (String path : paths) {
            if (!directoryExists(client, path)) {
                continue;
            }
            List<ShellSFTPFile> files = client.sftpClient().lsFile(path);
            if (linkCount(files) > 0) {
                requireLazyLinks(path, files);
                return path;
            }
        }
        throw new IllegalStateException("no directory containing symlinks was found: " + paths);
    }

    /**
     * 判断是否目录Exists
     *
     * @param client 客户端
     * @param path 路径
     * @return 是否满足条件
     * @throws Exception 异常
     */
    private static boolean directoryExists(ShellSSHClient client, String path) throws Exception {
        String output = client.exec("test -d " + quote(path) + " && echo present || true");
        return output != null && output.contains("present");
    }

    /**
     * 获取measureRawLs
     *
     * @param client 客户端
     * @param path 路径
     * @return 处理结果
     * @throws Exception 异常
     */
    private static long measureRawLs(ShellSSHClient client, String path) throws Exception {
        ChannelSftp channel = (ChannelSftp) client.getSession().openChannel("sftp");
        try {
            channel.setFilenameEncoding(client.getCharset().name());
            channel.connect(15000);
            long start = System.nanoTime();
            channel.ls(path);
            return elapsedMillis(start);
        } finally {
            channel.disconnect();
        }
    }

    /**
     * 校验LazyClickResolution
     *
     * @param client 客户端
     * @param path 路径
     * @throws Exception 异常
     */
    private static void requireLazyClickResolution(ShellSSHClient client, String path) throws Exception {
        List<ShellSFTPFile> files = client.sftpClient().lsFile(path);
        ShellSFTPFile link = files.stream()
                .filter(ShellSFTPFile::isLink)
                .filter(file -> file.getLinkAttrs() == null)
                .findFirst()
                .orElse(null);
        require(link != null, "no unresolved link found in " + path);
        long start = System.nanoTime();
        ShellSFTPUtil.realpath(link, client.sftpClient());
        long elapsed = elapsedMillis(start);
        require(link.getLinkAttrs() != null, "link target was not resolved on demand: " + link.getFileName());
        System.out.println("link click resolution: name=" + link.getFileName() + ", elapsed=" + elapsed + "ms");
    }

    /**
     * 校验LazyLinks
     *
     * @param path 路径
     * @param files 参数
     */
    private static void requireLazyLinks(String path, List<ShellSFTPFile> files) {
        List<String> resolved = new ArrayList<>();
        for (ShellSFTPFile file : files) {
            if (file.isLink() && file.getLinkAttrs() != null) {
                resolved.add(file.getFileName());
            }
        }
        require(resolved.isEmpty(), path + " eagerly resolved links: " + resolved);
    }

    /**
     * 校验LinkEntries
     *
     * @param path 路径
     * @param files 参数
     */
    private static void requireLinkEntries(String path, List<ShellSFTPFile> files) {
        require(linkCount(files) > 0, path + " does not contain any symlink entries");
    }

    /**
     * 获取link数量
     *
     * @param files 参数
     * @return 处理结果
     */
    private static long linkCount(List<ShellSFTPFile> files) {
        return files.stream().filter(ShellSFTPFile::isLink).count();
    }

    /**
     * 获取elapsedMillis
     *
     * @param start 参数
     * @return 处理结果
     */
    private static long elapsedMillis(long start) {
        return (System.nanoTime() - start) / 1_000_000L;
    }

    /**
     * 引用
     *
     * @param value 值
     * @return 结果字符串
     */
    private static String quote(String value) {
        return "'" + value.replace("'", "'\"'\"'") + "'";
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
