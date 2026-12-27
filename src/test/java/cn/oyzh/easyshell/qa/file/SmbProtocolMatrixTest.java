package cn.oyzh.easyshell.qa.file;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.smb.ShellSMBClient;
import cn.oyzh.easyshell.smb.ShellSMBFile;
import org.junit.AfterClass;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.List;

import static org.junit.Assert.assertFalse;

/**
 * SMB 协议真服务矩阵：走真实 {@link ShellSMBClient}（本地 docker Samba），
 * 覆盖连接元数据、建目录/列举、字节上传下载回读、改名、删除与 Unicode 文件名。
 *
 * @author oyzh
 *
 * @since 2026-12-13
 */
public class SmbProtocolMatrixTest {

    private static final String[] SCENARIOS = {
            "conn-metadata", "mkdir-list", "put-get-roundtrip", "rename", "delete", "unicode-name",
            "zero-byte", "overwrite", "special-name", "case-only-rename",
            "binary-transparent", "nested-tree", "dotfile"
    };

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render());
        assertFalse("SMB 协议矩阵存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    /**
     * 本地 docker Samba。
     */
    @Test
    public void smbMatrix() throws Throwable {
        List<FileEndpoints.Spec> specs = FileEndpoints.smb();
        for (FileEndpoints.Spec spec : specs) {
            run(spec);
        }
    }

    private void run(FileEndpoints.Spec spec) throws Throwable {
        String id = spec.name;
        if (!FileProtocolSupport.reachable(spec.host)) {
            FileProtocolSupport.skipAll(id, MATRIX, SCENARIOS, "SMB 端点不可达: " + spec.host);
            return;
        }
        ShellSMBClient client = new ShellSMBClient(spec.connect());
        String dir = "qa-" + FileProtocolSupport.suffix();
        final boolean[] created = {false};
        try {
            client.start(15_000);
            FileProtocolSupport.check(id, MATRIX, "conn-metadata", "start/isConnected/serverVersion/list", () -> {
                FileProtocolSupport.isTrue(client.isConnected(), "应已连接");
                FileProtocolSupport.isTrue(client.serverVersion() != null, "serverVersion 不应为 null");
                List<ShellSMBFile> files = client.lsFile("/");
                FileProtocolSupport.isTrue(files != null, "根目录列举不应为 null");
            });

            FileProtocolSupport.check(id, MATRIX, "mkdir-list", "createDir/exist/lsFile", () -> {
                client.createDir(dir);
                created[0] = true;
                FileProtocolSupport.isTrue(client.exist(dir), "目录应存在");
                FileProtocolSupport.isTrue(client.fileInfo(dir) != null, "目录 fileInfo 不应为 null");
                FileProtocolSupport.isTrue(client.lsFile(dir).isEmpty(), "新目录列举应为空");
            });

            byte[] payload = FileProtocolSupport.bytes("smb-qa 中文 😀\n第二行");
            String filePath = dir + "/data.bin";
            FileProtocolSupport.check(id, MATRIX, "put-get-roundtrip", "put/exist/fileInfo/getStream 回读", () -> {
                try (InputStream input = new ByteArrayInputStream(payload)) {
                    client.put(input, filePath, null);
                }
                FileProtocolSupport.isTrue(client.exist(filePath), "文件应存在");
                ShellSMBFile remote = client.fileInfo(filePath);
                FileProtocolSupport.isTrue(remote != null, "fileInfo 不应为 null");
                FileProtocolSupport.equals((long) payload.length, remote.getFileSize(), "文件大小应一致");
                org.junit.Assert.assertArrayEquals("下载字节应一致", payload,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
                FileProtocolSupport.isTrue(client.lsFile(dir).stream()
                        .anyMatch(item -> "data.bin".equals(item.getFileName())), "列举应含 data.bin");
            });

            String renamed = dir + "/renamed.bin";
            FileProtocolSupport.check(id, MATRIX, "rename", "rename 后旧文件消失新文件可读", () -> {
                ShellSMBFile remote = client.fileInfo(filePath);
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

            String unicodePath = dir + "/中文-😀.txt";
            FileProtocolSupport.check(id, MATRIX, "unicode-name", "Unicode 文件名上传下载", () -> {
                byte[] data = FileProtocolSupport.bytes("unicode-value");
                try (InputStream input = new ByteArrayInputStream(data)) {
                    client.put(input, unicodePath, null);
                }
                ShellSMBFile remote = client.fileInfo(unicodePath);
                FileProtocolSupport.isTrue(remote != null, "Unicode 文件 fileInfo 不应为 null");
                org.junit.Assert.assertArrayEquals("Unicode 文件字节应一致", data,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
            });

            String emptyPath = dir + "/empty.bin";
            FileProtocolSupport.check(id, MATRIX, "zero-byte", "空文件上传回读 EndOfFile 与字节均为 0", () -> {
                try (InputStream input = new ByteArrayInputStream(new byte[0])) {
                    client.put(input, emptyPath, null);
                }
                ShellSMBFile remote = client.fileInfo(emptyPath);
                FileProtocolSupport.isTrue(remote != null, "空文件 fileInfo 不应为 null");
                FileProtocolSupport.equals(0L, remote.getFileSize(), "空文件实际大小应为 0");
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
                ShellSMBFile remote = client.fileInfo(overwritePath);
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
                ShellSMBFile remote = client.fileInfo(specialPath);
                FileProtocolSupport.isTrue(remote != null, "特殊字符文件 fileInfo 不应为 null");
                org.junit.Assert.assertArrayEquals("特殊字符文件值应一致", specialPayload,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
            });

            String casePath = dir + "/CaseOnly.TXT";
            String caseRenamed = dir + "/caseonly.txt";
            byte[] casePayload = FileProtocolSupport.bytes("case-only-value");
            FileProtocolSupport.check(id, MATRIX, "case-only-rename", "仅大小写改名后目录只保留一个条目", () -> {
                try (InputStream input = new ByteArrayInputStream(casePayload)) {
                    client.put(input, casePath, null);
                }
                ShellSMBFile remote = client.fileInfo(casePath);
                FileProtocolSupport.isTrue(remote != null, "改名源文件应存在");
                client.rename(remote, "caseonly.txt");
                FileProtocolSupport.isTrue(client.exist(caseRenamed), "大小写改名后目标应存在");
                ShellSMBFile renamedInfo = client.fileInfo(caseRenamed);
                FileProtocolSupport.isTrue(renamedInfo != null, "大小写改名后 fileInfo 不应为 null");
                org.junit.Assert.assertArrayEquals("大小写改名后内容应一致", casePayload,
                        FileProtocolSupport.readAll(client.getStream(renamedInfo, null)));
                long matches = client.lsFile(dir).stream()
                        .filter(item -> "caseonly.txt".equalsIgnoreCase(item.getFileName()))
                        .count();
                FileProtocolSupport.equals(1L, matches, "仅大小写改名不应产生重复条目");
            });

            String binaryPath = dir + "/binary.bin";
            byte[] binary = FileProtocolSupport.binaryPayload();
            FileProtocolSupport.check(id, MATRIX, "binary-transparent", "全字节 0x00..0xFF/NUL/CRLF 逐字节回读", () -> {
                try (InputStream input = new ByteArrayInputStream(binary)) {
                    client.put(input, binaryPath, null);
                }
                ShellSMBFile remote = client.fileInfo(binaryPath);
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
                byte[] data = FileProtocolSupport.bytes("nested-smb");
                try (InputStream input = new ByteArrayInputStream(data)) {
                    client.put(input, nested, null);
                }
                ShellSMBFile remote = client.fileInfo(nested);
                FileProtocolSupport.isTrue(remote != null, "深层文件 fileInfo 不应为 null");
                org.junit.Assert.assertArrayEquals("深层文件字节应一致", data,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
                FileProtocolSupport.isTrue(client.lsFile(treeRoot + "/a/b").stream()
                        .anyMatch(item -> "nested.bin".equals(item.getFileName())), "深层目录列举应含 nested.bin");
            });

            String dotPath = dir + "/.hidden-config";
            byte[] dotPayload = FileProtocolSupport.bytes("dot-file-smb");
            FileProtocolSupport.check(id, MATRIX, "dotfile", "点开头文件回读并出现在列举中", () -> {
                try (InputStream input = new ByteArrayInputStream(dotPayload)) {
                    client.put(input, dotPath, null);
                }
                ShellSMBFile remote = client.fileInfo(dotPath);
                FileProtocolSupport.isTrue(remote != null, "点开头文件 fileInfo 不应为 null");
                org.junit.Assert.assertArrayEquals("点开头文件字节应一致", dotPayload,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
                FileProtocolSupport.isTrue(client.lsFile(dir).stream()
                        .anyMatch(item -> ".hidden-config".equals(item.getFileName())), "列举应含点开头文件");
            });
        } finally {
            try {
                // SMB getStream 会把远端 File 句柄放入延迟关闭队列，
                // 不先释放这些句柄就递归删目录会报 STATUS_DIRECTORY_NOT_EMPTY。
                client.closeDelayResources();
                if (created[0]) {
                    client.deleteDirRecursive(dir);
                }
            } catch (Exception ex) {
                System.err.println("[file-qa] 清理 SMB 目录 " + dir + " 失败: " + ex.getMessage());
            }
            client.close();
        }
    }
}
