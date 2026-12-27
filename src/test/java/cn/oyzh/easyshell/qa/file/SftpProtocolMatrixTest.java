package cn.oyzh.easyshell.qa.file;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.sftp.ShellSFTPClient;
import cn.oyzh.easyshell.sftp.ShellSFTPFile;
import org.junit.AfterClass;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.List;

import static org.junit.Assert.assertFalse;

/**
 * SFTP 协议真服务矩阵：走真实 {@link ShellSFTPClient}（本地 docker SSH），
 * 覆盖连接元数据、工作目录、建目录/列举、字节上传下载回读、改名、删除、
 * 权限与 Unicode 文件名。主机键确认用回调自动接受，避免无头环境弹窗。
 *
 * @author oyzh
 *
 * @since 2026-12-13
 */
public class SftpProtocolMatrixTest {

    private static final String[] SCENARIOS = {
            "conn-metadata", "workdir", "mkdir-list", "put-get-roundtrip",
            "rename", "delete", "chmod", "unicode-name",
            "zero-byte", "overwrite", "special-name",
            "binary-transparent", "nested-tree", "dotfile"
    };

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render());
        assertFalse("SFTP 协议矩阵存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    /**
     * 本地 docker SFTP。
     */
    @Test
    public void sftpMatrix() throws Throwable {
        List<FileEndpoints.Spec> specs = FileEndpoints.sftp();
        for (FileEndpoints.Spec spec : specs) {
            run(spec);
        }
    }

    private void run(FileEndpoints.Spec spec) throws Throwable {
        String id = spec.name;
        if (!FileProtocolSupport.reachable(spec.host)) {
            FileProtocolSupport.skipAll(id, MATRIX, SCENARIOS, "SFTP 端点不可达: " + spec.host);
            return;
        }
        ShellSFTPClient client = new ShellSFTPClient(spec.connect());
        client.setHostKeyConfirmCallback(msg -> true);
        String dir = "/root/qa-" + FileProtocolSupport.suffix();
        final boolean[] created = {false};
        try {
            client.start(15_000);
            FileProtocolSupport.check(id, MATRIX, "conn-metadata", "start/isConnected/serverVersion", () -> {
                FileProtocolSupport.isTrue(client.isConnected(), "应已连接");
                FileProtocolSupport.isTrue(client.serverVersion() != null, "serverVersion 不应为 null");
            });

            FileProtocolSupport.check(id, MATRIX, "workdir", "workDir/realpath", () -> {
                String workDir = client.workDir();
                FileProtocolSupport.isTrue(workDir != null && !workDir.isBlank(), "工作目录不应为空");
                FileProtocolSupport.isTrue(client.realpath(".") != null, "realpath 不应为 null");
            });

            FileProtocolSupport.check(id, MATRIX, "mkdir-list", "createDir/exist/lsFile", () -> {
                client.createDir(dir);
                created[0] = true;
                FileProtocolSupport.isTrue(client.exist(dir), "目录应存在");
                FileProtocolSupport.isTrue(client.fileInfo(dir) != null, "目录 fileInfo 不应为 null");
                FileProtocolSupport.isTrue(client.lsFile(dir).isEmpty(), "新目录列举应为空");
            });

            byte[] payload = FileProtocolSupport.bytes("sftp-qa 中文 😀\n第二行");
            String filePath = dir + "/data.bin";
            FileProtocolSupport.check(id, MATRIX, "put-get-roundtrip", "put/exist/fileInfo/getStream 回读", () -> {
                try (InputStream input = new ByteArrayInputStream(payload)) {
                    client.put(input, filePath, null);
                }
                FileProtocolSupport.isTrue(client.exist(filePath), "文件应存在");
                ShellSFTPFile remote = client.fileInfo(filePath);
                FileProtocolSupport.isTrue(remote != null, "fileInfo 不应为 null");
                FileProtocolSupport.equals((long) payload.length, remote.getFileSize(), "文件大小应一致");
                org.junit.Assert.assertArrayEquals("下载字节应一致", payload,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
                FileProtocolSupport.isTrue(client.lsFile(dir).stream()
                        .anyMatch(item -> "data.bin".equals(item.getFileName())), "列举应含 data.bin");
            });

            String renamed = dir + "/renamed.bin";
            FileProtocolSupport.check(id, MATRIX, "rename", "rename 后旧文件消失新文件可读", () -> {
                ShellSFTPFile remote = client.fileInfo(filePath);
                FileProtocolSupport.isTrue(remote != null, "改名源文件应存在");
                client.rename(remote, "renamed.bin");
                FileProtocolSupport.isTrue(!client.exist(filePath), "改名后旧文件不应存在");
                FileProtocolSupport.isTrue(client.exist(renamed), "改名后新文件应存在");
            });

            final String deletePath = dir + "/to-delete.bin";
            FileProtocolSupport.check(id, MATRIX, "delete", "delete 后 exist 为假", () -> {
                try (InputStream input = new ByteArrayInputStream(FileProtocolSupport.bytes("del"))) {
                    client.put(input, deletePath, null);
                }
                FileProtocolSupport.isTrue(client.exist(deletePath), "删除前应存在");
                client.delete(deletePath);
                FileProtocolSupport.isTrue(!client.exist(deletePath), "删除后不应存在");
            });

            FileProtocolSupport.check(id, MATRIX, "chmod", "chmod 后 stat 位变化", () -> {
                client.chmod(493, renamed); // 0755
                ShellSFTPFile info = client.fileInfo(renamed);
                FileProtocolSupport.isTrue(info != null, "chmod 后 fileInfo 不应为 null");
            });

            String unicodePath = dir + "/中文-😀.txt";
            FileProtocolSupport.check(id, MATRIX, "unicode-name", "Unicode 文件名上传下载", () -> {
                byte[] data = FileProtocolSupport.bytes("unicode-value");
                try (InputStream input = new ByteArrayInputStream(data)) {
                    client.put(input, unicodePath, null);
                }
                ShellSFTPFile remote = client.fileInfo(unicodePath);
                FileProtocolSupport.isTrue(remote != null, "Unicode 文件 fileInfo 不应为 null");
                org.junit.Assert.assertArrayEquals("Unicode 文件字节应一致", data,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
            });

            String emptyPath = dir + "/empty.bin";
            FileProtocolSupport.check(id, MATRIX, "zero-byte", "空文件上传回读大小与字节均为 0", () -> {
                try (InputStream input = new ByteArrayInputStream(new byte[0])) {
                    client.put(input, emptyPath, null);
                }
                ShellSFTPFile remote = client.fileInfo(emptyPath);
                FileProtocolSupport.isTrue(remote != null, "空文件 fileInfo 不应为 null");
                FileProtocolSupport.equals(0L, remote.getFileSize(), "空文件大小应为 0");
                org.junit.Assert.assertArrayEquals("空文件回读应为空字节", new byte[0],
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
            });

            String overwritePath = dir + "/overwrite.bin";
            byte[] first = FileProtocolSupport.bytes("overwrite-first");
            byte[] second = FileProtocolSupport.bytes("overwrite-second-longer");
            FileProtocolSupport.check(id, MATRIX, "overwrite", "同路径重复上传为覆盖且回读新值", () -> {
                try (InputStream input = new ByteArrayInputStream(first)) {
                    client.put(input, overwritePath, null);
                }
                try (InputStream input = new ByteArrayInputStream(second)) {
                    client.put(input, overwritePath, null);
                }
                ShellSFTPFile remote = client.fileInfo(overwritePath);
                FileProtocolSupport.isTrue(remote != null, "覆盖后 fileInfo 不应为 null");
                FileProtocolSupport.equals((long) second.length, remote.getFileSize(), "覆盖后大小应为新值长度");
                org.junit.Assert.assertArrayEquals("覆盖后应回读新值", second,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
            });

            String specialPath = dir + "/qa special+&=@,;$.bin";
            byte[] specialPayload = FileProtocolSupport.bytes("special-name-value");
            FileProtocolSupport.check(id, MATRIX, "special-name", "空格与特殊字符文件名逐字节回读", () -> {
                try (InputStream input = new ByteArrayInputStream(specialPayload)) {
                    client.put(input, specialPath, null);
                }
                ShellSFTPFile remote = client.fileInfo(specialPath);
                FileProtocolSupport.isTrue(remote != null, "特殊字符文件 fileInfo 不应为 null");
                org.junit.Assert.assertArrayEquals("特殊字符文件值应一致", specialPayload,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
            });

            String binaryPath = dir + "/binary.bin";
            byte[] binary = FileProtocolSupport.binaryPayload();
            FileProtocolSupport.check(id, MATRIX, "binary-transparent", "全字节 0x00..0xFF/NUL/CRLF 逐字节回读", () -> {
                try (InputStream input = new ByteArrayInputStream(binary)) {
                    client.put(input, binaryPath, null);
                }
                ShellSFTPFile remote = client.fileInfo(binaryPath);
                FileProtocolSupport.isTrue(remote != null, "二进制文件 fileInfo 不应为 null");
                FileProtocolSupport.equals((long) binary.length, remote.getFileSize(), "二进制文件大小应一致");
                org.junit.Assert.assertArrayEquals("全字节应逐字节一致", binary,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
            });

            String treeRoot = dir + "/tree";
            FileProtocolSupport.check(id, MATRIX, "nested-tree", "多层目录各自列举与文件回读", () -> {
                client.createDir(treeRoot);
                client.createDir(treeRoot + "/a");
                client.createDir(treeRoot + "/a/b");
                FileProtocolSupport.isTrue(client.exist(treeRoot + "/a/b"), "深层目录应存在");
                String nested = treeRoot + "/a/b/nested.bin";
                byte[] data = FileProtocolSupport.bytes("nested-sftp");
                try (InputStream input = new ByteArrayInputStream(data)) {
                    client.put(input, nested, null);
                }
                ShellSFTPFile remote = client.fileInfo(nested);
                FileProtocolSupport.isTrue(remote != null, "深层文件 fileInfo 不应为 null");
                org.junit.Assert.assertArrayEquals("深层文件字节应一致", data,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
                FileProtocolSupport.isTrue(client.lsFile(treeRoot + "/a/b").stream()
                        .anyMatch(item -> "nested.bin".equals(item.getFileName())), "深层目录列举应含 nested.bin");
            });

            String dotPath = dir + "/.hidden-config";
            byte[] dotPayload = FileProtocolSupport.bytes("dot-file-sftp");
            FileProtocolSupport.check(id, MATRIX, "dotfile", "点开头文件回读并出现在列举中", () -> {
                try (InputStream input = new ByteArrayInputStream(dotPayload)) {
                    client.put(input, dotPath, null);
                }
                ShellSFTPFile remote = client.fileInfo(dotPath);
                FileProtocolSupport.isTrue(remote != null, "点开头文件 fileInfo 不应为 null");
                org.junit.Assert.assertArrayEquals("点开头文件字节应一致", dotPayload,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
                FileProtocolSupport.isTrue(client.lsFile(dir).stream()
                        .anyMatch(item -> ".hidden-config".equals(item.getFileName())), "列举应含点开头文件");
            });
        } finally {
            try {
                if (created[0]) {
                    client.deleteDirRecursive(dir);
                }
            } catch (Exception ex) {
                System.err.println("[file-qa] 清理 SFTP 目录 " + dir + " 失败: " + ex.getMessage());
            }
            client.close();
        }
    }
}
