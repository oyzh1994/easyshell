package cn.oyzh.easyshell.qa.file;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.webdav.ShellWebdavClient;
import cn.oyzh.easyshell.webdav.ShellWebdavFile;
import org.junit.AfterClass;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.List;

import static org.junit.Assert.assertFalse;

/**
 * WebDAV 协议真服务矩阵：走真实 {@link ShellWebdavClient}，覆盖 Basic / Digest /
 * 坚果云三个 WebDAV 端点。场景覆盖连接元数据、建目录/列举、字节上传下载回读、
 * 改名、删除、Unicode 文件名。
 *
 * @author oyzh
 *
 * @since 2026-12-13
 */
public class WebdavProtocolMatrixTest {

    private static final String[] SCENARIOS = {
            "conn-metadata", "mkdir-list", "put-get-roundtrip", "rename", "delete", "unicode-name",
            "zero-byte", "overwrite", "special-name",
            "binary-transparent", "nested-tree", "dotfile"
    };

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render());
        assertFalse("WebDAV 协议矩阵存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    /**
     * 本地 docker Basic / Digest + 坚果云。
     */
    @Test
    public void webdavMatrix() throws Throwable {
        List<FileEndpoints.Spec> specs = FileEndpoints.webdav();
        for (FileEndpoints.Spec spec : specs) {
            run(spec);
        }
    }

    private void run(FileEndpoints.Spec spec) throws Throwable {
        String id = spec.name;
        if (!FileProtocolSupport.reachable(spec.host)) {
            FileProtocolSupport.skipAll(id, MATRIX, SCENARIOS, "WebDAV 端点不可达: " + spec.host);
            return;
        }
        ShellWebdavClient client = new ShellWebdavClient(spec.connect());
        String dir = "qa-" + FileProtocolSupport.suffix();
        String root = "/" + dir;
        final boolean[] created = {false};
        try {
            client.start(15_000);
            FileProtocolSupport.check(id, MATRIX, "conn-metadata", "start/isConnected/list", () -> {
                FileProtocolSupport.isTrue(client.isConnected(), "应已连接");
                List<ShellWebdavFile> files = client.lsFile("/");
                FileProtocolSupport.isTrue(files != null, "根目录列举不应为 null");
            });

            FileProtocolSupport.check(id, MATRIX, "mkdir-list", "createDir/exist/lsFile", () -> {
                client.createDir(root);
                created[0] = true;
                FileProtocolSupport.isTrue(client.exist(root), "目录应存在");
                FileProtocolSupport.isTrue(client.fileInfo(root) != null, "目录 fileInfo 不应为 null");
                FileProtocolSupport.isTrue(client.lsFile(root).isEmpty(), "新目录列举应为空");
            });

            byte[] payload = FileProtocolSupport.bytes("webdav-qa 中文 😀\n第二行");
            String filePath = root + "/data.bin";
            FileProtocolSupport.check(id, MATRIX, "put-get-roundtrip", "put/exist/fileInfo/getStream 回读", () -> {
                try (InputStream input = new ByteArrayInputStream(payload)) {
                    client.put(input, filePath, null);
                }
                FileProtocolSupport.isTrue(client.exist(filePath), "文件应存在");
                ShellWebdavFile remote = client.fileInfo(filePath);
                FileProtocolSupport.isTrue(remote != null, "fileInfo 不应为 null");
                org.junit.Assert.assertArrayEquals("下载字节应一致", payload,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
                FileProtocolSupport.isTrue(client.lsFile(root).stream()
                        .anyMatch(item -> "data.bin".equals(item.getFileName())), "列举应含 data.bin");
            });

            String renamed = root + "/renamed.bin";
            FileProtocolSupport.check(id, MATRIX, "rename", "rename 后旧文件消失新文件可读", () -> {
                ShellWebdavFile remote = client.fileInfo(filePath);
                FileProtocolSupport.isTrue(remote != null, "改名源文件应存在");
                client.rename(remote, "renamed.bin");
                FileProtocolSupport.isTrue(!client.exist(filePath), "改名后旧文件不应存在");
                FileProtocolSupport.isTrue(client.exist(renamed), "改名后新文件应存在");
            });

            final String deletePath = root + "/to-delete.bin";
            FileProtocolSupport.check(id, MATRIX, "delete", "delete 后 exist 为假", () -> {
                try (InputStream input = new ByteArrayInputStream(FileProtocolSupport.bytes("del"))) {
                    client.put(input, deletePath, null);
                }
                FileProtocolSupport.isTrue(client.exist(deletePath), "删除前应存在");
                client.delete(deletePath);
                FileProtocolSupport.isTrue(!client.exist(deletePath), "删除后不应存在");
            });

            String unicodePath = root + "/中文-😀.txt";
            FileProtocolSupport.check(id, MATRIX, "unicode-name", "Unicode 文件名上传下载", () -> {
                byte[] data = FileProtocolSupport.bytes("unicode-value");
                try (InputStream input = new ByteArrayInputStream(data)) {
                    client.put(input, unicodePath, null);
                }
                ShellWebdavFile remote = client.fileInfo(unicodePath);
                FileProtocolSupport.isTrue(remote != null, "Unicode 文件 fileInfo 不应为 null");
                org.junit.Assert.assertArrayEquals("Unicode 文件字节应一致", data,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
            });

            String emptyPath = root + "/empty.bin";
            FileProtocolSupport.check(id, MATRIX, "zero-byte", "空文件上传回读大小与字节均为 0", () -> {
                try (InputStream input = new ByteArrayInputStream(new byte[0])) {
                    client.put(input, emptyPath, null);
                }
                ShellWebdavFile remote = client.fileInfo(emptyPath);
                FileProtocolSupport.isTrue(remote != null, "空文件 fileInfo 不应为 null");
                FileProtocolSupport.equals(0L, remote.getFileSize(), "空文件大小应为 0");
                org.junit.Assert.assertArrayEquals("空文件回读应为空字节", new byte[0],
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
            });

            String overwritePath = root + "/overwrite.bin";
            byte[] first = FileProtocolSupport.bytes("overwrite-first");
            byte[] second = FileProtocolSupport.bytes("overwrite-second-longer");
            FileProtocolSupport.check(id, MATRIX, "overwrite", "同路径重复上传为覆盖且回读新值", () -> {
                try (InputStream input = new ByteArrayInputStream(first)) {
                    client.put(input, overwritePath, null);
                }
                try (InputStream input = new ByteArrayInputStream(second)) {
                    client.put(input, overwritePath, null);
                }
                ShellWebdavFile remote = client.fileInfo(overwritePath);
                FileProtocolSupport.isTrue(remote != null, "覆盖后 fileInfo 不应为 null");
                FileProtocolSupport.equals((long) second.length, remote.getFileSize(), "覆盖后大小应为新值长度");
                org.junit.Assert.assertArrayEquals("覆盖后应回读新值", second,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
            });

            String specialPath = root + "/qa special+&=@,;$.bin";
            byte[] specialPayload = FileProtocolSupport.bytes("special-name-value");
            FileProtocolSupport.check(id, MATRIX, "special-name", "空格与 URL 保留字符文件名逐字节回读", () -> {
                try (InputStream input = new ByteArrayInputStream(specialPayload)) {
                    client.put(input, specialPath, null);
                }
                ShellWebdavFile remote = client.fileInfo(specialPath);
                FileProtocolSupport.isTrue(remote != null, "特殊字符文件名 fileInfo 不应为 null");
                org.junit.Assert.assertArrayEquals("特殊字符文件值应一致", specialPayload,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
            });

            String binaryPath = root + "/binary.bin";
            byte[] binary = FileProtocolSupport.binaryPayload();
            FileProtocolSupport.check(id, MATRIX, "binary-transparent", "全字节 0x00..0xFF/NUL/CRLF 逐字节回读", () -> {
                try (InputStream input = new ByteArrayInputStream(binary)) {
                    client.put(input, binaryPath, null);
                }
                ShellWebdavFile remote = client.fileInfo(binaryPath);
                FileProtocolSupport.isTrue(remote != null, "二进制文件 fileInfo 不应为 null");
                FileProtocolSupport.equals((long) binary.length, remote.getFileSize(), "二进制文件大小应一致");
                org.junit.Assert.assertArrayEquals("全字节应逐字节一致", binary,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
            });

            String treeRoot = root + "/tree";
            FileProtocolSupport.check(id, MATRIX, "nested-tree", "多层目录各自列举与文件回读", () -> {
                client.createDir(treeRoot);
                client.createDir(treeRoot + "/a");
                client.createDir(treeRoot + "/a/b");
                FileProtocolSupport.isTrue(client.exist(treeRoot + "/a/b"), "深层目录应存在");
                String nested = treeRoot + "/a/b/nested.bin";
                byte[] data = FileProtocolSupport.bytes("nested-webdav");
                try (InputStream input = new ByteArrayInputStream(data)) {
                    client.put(input, nested, null);
                }
                ShellWebdavFile remote = client.fileInfo(nested);
                FileProtocolSupport.isTrue(remote != null, "深层文件 fileInfo 不应为 null");
                org.junit.Assert.assertArrayEquals("深层文件字节应一致", data,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
                FileProtocolSupport.isTrue(client.lsFile(treeRoot + "/a/b").stream()
                        .anyMatch(item -> "nested.bin".equals(item.getFileName())), "深层目录列举应含 nested.bin");
            });

            String dotPath = root + "/.hidden-config";
            byte[] dotPayload = FileProtocolSupport.bytes("dot-file-webdav");
            FileProtocolSupport.check(id, MATRIX, "dotfile", "点开头文件回读并出现在列举中", () -> {
                try (InputStream input = new ByteArrayInputStream(dotPayload)) {
                    client.put(input, dotPath, null);
                }
                ShellWebdavFile remote = client.fileInfo(dotPath);
                FileProtocolSupport.isTrue(remote != null, "点开头文件 fileInfo 不应为 null");
                org.junit.Assert.assertArrayEquals("点开头文件字节应一致", dotPayload,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
                FileProtocolSupport.isTrue(client.lsFile(root).stream()
                        .anyMatch(item -> ".hidden-config".equals(item.getFileName())), "列举应含点开头文件");
            });
        } finally {
            try {
                if (created[0]) {
                    // 旧实现：坚果云会拒绝直接删除非空目录（403），这里改为失败后逐项清理。
                    // client.deleteDirRecursive(root);
                    cleanupDir(client, root);
                }
            } catch (Exception ex) {
                System.err.println("[file-qa] 清理 WebDAV 目录 " + root + " 失败: " + ex.getMessage());
            }
            client.close();
        }
    }

    /**
     * 清理测试目录：优先整目录删除，云端点拒绝非空目录删除时逐项清理。
     */
    private static void cleanupDir(ShellWebdavClient client, String dir) throws Exception {
        try {
            client.deleteDirRecursive(dir);
        } catch (Exception primary) {
            List<ShellWebdavFile> files;
            try {
                files = client.lsFile(dir);
            } catch (Exception ex) {
                throw new Exception("列举待清理目录失败: " + ex.getMessage(), ex);
            }
            for (ShellWebdavFile file : files) {
                String path = file.getFilePath();
                try {
                    if (file.isDirectory()) {
                        cleanupDir(client, path);
                    } else {
                        client.delete(path);
                    }
                } catch (Exception ex) {
                    throw new Exception("删除子项失败: " + path + ", " + ex.getMessage(), ex);
                }
            }
            try {
                client.deleteDir(dir);
            } catch (Exception dirEx) {
                // 坚果云拒绝带尾斜杠的目录 DELETE，也拒绝按普通资源路径删除空目录。
                try {
                    client.delete(dir);
                } catch (Exception fileEx) {
                    // 子项已清空；云端点不允许删除目录时保留空目录，显式提示，避免残留在测试报告中静默丢失。
                    System.err.println("[file-qa] 端点不允许删除目录，仅清理子项: " + dir
                            + ", " + dirEx.getMessage() + " / " + fileEx.getMessage());
                }
            }
        }
    }
}
