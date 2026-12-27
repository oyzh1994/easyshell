package cn.oyzh.easyshell.qa.file;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.s3.ShellS3Bucket;
import cn.oyzh.easyshell.s3.ShellS3ClientV2;
import cn.oyzh.easyshell.s3.ShellS3File;
import org.junit.AfterClass;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.List;

import static org.junit.Assert.assertFalse;

/**
 * S3 协议真服务矩阵：走真实 {@link ShellS3ClientV2}，覆盖标准 S3 / MinIO /
 * 阿里云 OSS / 腾讯云 COS / 华为 OBS 五种 s3Type 变体。
 *
 * <p>每个变体一个独立桶，场景覆盖连接元数据、桶生命周期、建目录/列举、
 * 字节上传下载回读、流上传、改名、删除、Unicode 键，统一写入 CoverageMatrix。
 * 连不上或凭据缺失时对全部场景显式 SKIP，绝不静默跳过。</p>
 *
 * @author oyzh
 *
 * @since 2026-12-13
 */
public class S3ProtocolMatrixTest {

    private static final String[] SCENARIOS = {
            "conn-metadata", "bucket-lifecycle", "mkdir-list", "put-get-roundtrip",
            "put-stream", "rename", "delete", "unicode-key",
            "zero-byte", "overwrite", "special-name", "case-sensitive-keys",
            "binary-transparent", "nested-prefix-tree", "dotfile-key"
    };

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render());
        assertFalse("S3 协议矩阵存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    /**
     * 本地 S3 服务（MinIO + RustFS 标准 S3）。
     */
    @Test
    public void localS3Matrix() throws Throwable {
        List<FileEndpoints.Spec> specs = List.of(
                FileEndpoints.s3().get(0), FileEndpoints.s3().get(1));
        for (FileEndpoints.Spec spec : specs) {
            run(spec);
        }
    }

    /**
     * 阿里云 OSS（导出 JSON 凭据）。
     */
    @Test
    public void alibabaOssMatrix() throws Throwable {
        runNamed("阿里云-北京oss");
    }

    /**
     * 腾讯云 COS（导出 JSON 凭据）。
     */
    @Test
    public void tencentCosMatrix() throws Throwable {
        runNamed("腾讯云-cos");
    }

    /**
     * 华为云 OBS（导出 JSON 凭据）。
     */
    @Test
    public void huaweiObsMatrix() throws Throwable {
        runNamed("华为云-北京obs");
    }

    private void runNamed(String name) throws Throwable {
        FileEndpoints.Spec spec = FileEndpoints.s3().stream()
                .filter(item -> name.equals(item.name))
                .findFirst().orElse(null);
        if (spec == null) {
            FileProtocolSupport.skipAll(name, MATRIX, SCENARIOS, "导出 JSON 中无此连接");
            return;
        }
        run(spec);
    }

    private void run(FileEndpoints.Spec spec) throws Throwable {
        String id = spec.name;
        if (!FileProtocolSupport.reachable(spec.host)) {
            FileProtocolSupport.skipAll(id, MATRIX, SCENARIOS, "S3 端点不可达: " + spec.host);
            return;
        }
        ShellS3ClientV2 client = new ShellS3ClientV2(spec.connect());
        String bucketName = "easyshell-qa-" + FileProtocolSupport.suffix();
        // 腾讯云 COS 的 createBucket 会追加 appId 后缀并回写 bucket.setName，
        // 因此对象路径与清理必须使用 createBucket 之后的有效桶名。
        final String[] effectiveBucket = {bucketName};
        try {
            client.start(30_000);
            FileProtocolSupport.check(id, MATRIX, "conn-metadata", "start/isConnected/listBuckets", () -> {
                FileProtocolSupport.isTrue(client.isConnected(), "应已连接");
                FileProtocolSupport.isTrue(client.listBuckets() != null, "桶列表不应为 null");
            });

            ShellS3Bucket bucket = new ShellS3Bucket();
            bucket.setName(bucketName);
            bucket.setRegion(spec.region);
            FileProtocolSupport.check(id, MATRIX, "bucket-lifecycle", "create/get/list/delete bucket", () -> {
                client.createBucket(bucket);
                String actual = bucket.getName();
                effectiveBucket[0] = actual;
                FileProtocolSupport.isTrue(client.exist("/" + actual), "新桶应存在");
                FileProtocolSupport.isTrue(client.getBucket(actual) != null, "getBucket 应返回新桶");
                FileProtocolSupport.isTrue(client.listBuckets().stream()
                        .anyMatch(item -> actual.equals(item.getName())), "桶列表应含新桶");
            });

            String dir = "/" + effectiveBucket[0] + "/qa-dir";
            FileProtocolSupport.check(id, MATRIX, "mkdir-list", "createDir/exist/lsFile", () -> {
                FileProtocolSupport.isTrue(client.createDir(dir), "建目录应成功");
                FileProtocolSupport.isTrue(client.exist(dir), "目录应存在");
                FileProtocolSupport.isTrue(client.fileInfo(dir) != null, "目录 fileInfo 不应为 null");
            });

            byte[] payload = FileProtocolSupport.bytes("s3-qa-payload 中文 😀\n第二行");
            String objectPath = dir + "/data.bin";
            FileProtocolSupport.check(id, MATRIX, "put-get-roundtrip", "put/exist/fileInfo/getStream 字节回读", () -> {
                try (InputStream input = new ByteArrayInputStream(payload)) {
                    client.put(input, objectPath, null);
                }
                FileProtocolSupport.isTrue(client.exist(objectPath), "对象应存在");
                ShellS3File remote = client.fileInfo(objectPath);
                FileProtocolSupport.isTrue(remote != null, "fileInfo 不应为 null");
                FileProtocolSupport.equals("data.bin", remote.getFileName(), "文件名应为 data.bin");
                FileProtocolSupport.equals((long) payload.length, remote.getFileSize(), "文件大小应一致");
                org.junit.Assert.assertArrayEquals("下载字节应逐字节一致", payload,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
                FileProtocolSupport.isTrue(client.lsFile(dir).stream()
                        .anyMatch(item -> "data.bin".equals(item.getFileName())), "列举应含 data.bin");
            });

            String streamPath = dir + "/stream.bin";
            byte[] streamPayload = FileProtocolSupport.bytes("stream-output");
            FileProtocolSupport.check(id, MATRIX, "put-stream", "putStream 写出后 getStream 回读", () -> {
                try (java.io.OutputStream output = client.putStream(streamPath, null)) {
                    output.write(streamPayload);
                }
                ShellS3File remote = client.fileInfo(streamPath);
                FileProtocolSupport.isTrue(remote != null, "流上传对象 fileInfo 不应为 null");
                org.junit.Assert.assertArrayEquals("流上传字节应一致", streamPayload,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
            });

            String renamePath = dir + "/renamed.bin";
            FileProtocolSupport.check(id, MATRIX, "rename", "rename 后旧对象消失新对象可读", () -> {
                ShellS3File remote = client.fileInfo(objectPath);
                FileProtocolSupport.isTrue(remote != null, "改名源对象应存在");
                client.rename(remote, "renamed.bin");
                FileProtocolSupport.isTrue(!client.exist(objectPath), "改名后旧对象不应存在");
                FileProtocolSupport.isTrue(client.exist(renamePath), "改名后新对象应存在");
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

            String unicodeKey = dir + "/中文-😀-键.bin";
            FileProtocolSupport.check(id, MATRIX, "unicode-key", "Unicode 对象键上传下载", () -> {
                byte[] data = FileProtocolSupport.bytes("unicode-value");
                try (InputStream input = new ByteArrayInputStream(data)) {
                    client.put(input, unicodeKey, null);
                }
                ShellS3File remote = client.fileInfo(unicodeKey);
                FileProtocolSupport.isTrue(remote != null, "Unicode 键 fileInfo 不应为 null");
                org.junit.Assert.assertArrayEquals("Unicode 键值应一致", data,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
            });

            String emptyPath = dir + "/empty.bin";
            FileProtocolSupport.check(id, MATRIX, "zero-byte", "空对象上传回读大小与字节均为 0", () -> {
                try (InputStream input = new ByteArrayInputStream(new byte[0])) {
                    client.put(input, emptyPath, null);
                }
                ShellS3File remote = client.fileInfo(emptyPath);
                FileProtocolSupport.isTrue(remote != null, "空对象 fileInfo 不应为 null");
                FileProtocolSupport.equals(0L, remote.getFileSize(), "空对象大小应为 0");
                org.junit.Assert.assertArrayEquals("空对象回读应为空字节", new byte[0],
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
            });

            String overwritePath = dir + "/overwrite.bin";
            byte[] first = FileProtocolSupport.bytes("overwrite-first");
            byte[] second = FileProtocolSupport.bytes("overwrite-second-longer");
            FileProtocolSupport.check(id, MATRIX, "overwrite", "同键重复上传为原子覆盖且回读新值", () -> {
                try (InputStream input = new ByteArrayInputStream(first)) {
                    client.put(input, overwritePath, null);
                }
                try (InputStream input = new ByteArrayInputStream(second)) {
                    client.put(input, overwritePath, null);
                }
                ShellS3File remote = client.fileInfo(overwritePath);
                FileProtocolSupport.isTrue(remote != null, "覆盖后 fileInfo 不应为 null");
                FileProtocolSupport.equals((long) second.length, remote.getFileSize(), "覆盖后大小应为新值长度");
                org.junit.Assert.assertArrayEquals("覆盖后应回读新值", second,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
            });

            String specialPath = dir + "/qa special+&=@,;$.bin";
            byte[] specialPayload = FileProtocolSupport.bytes("special-name-value");
            FileProtocolSupport.check(id, MATRIX, "special-name", "空格与 URL 保留字符对象键逐字节回读", () -> {
                try (InputStream input = new ByteArrayInputStream(specialPayload)) {
                    client.put(input, specialPath, null);
                }
                ShellS3File remote = client.fileInfo(specialPath);
                FileProtocolSupport.isTrue(remote != null, "特殊字符对象键 fileInfo 不应为 null");
                org.junit.Assert.assertArrayEquals("特殊字符对象键值应一致", specialPayload,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
            });

            String upperPath = dir + "/CaseKey.TXT";
            String lowerPath = dir + "/casekey.txt";
            byte[] upperPayload = FileProtocolSupport.bytes("UPPER");
            byte[] lowerPayload = FileProtocolSupport.bytes("lower");
            FileProtocolSupport.check(id, MATRIX, "case-sensitive-keys", "仅大小写不同的对象键互不影响", () -> {
                try (InputStream input = new ByteArrayInputStream(upperPayload)) {
                    client.put(input, upperPath, null);
                }
                try (InputStream input = new ByteArrayInputStream(lowerPayload)) {
                    client.put(input, lowerPath, null);
                }
                ShellS3File upperRemote = client.fileInfo(upperPath);
                ShellS3File lowerRemote = client.fileInfo(lowerPath);
                FileProtocolSupport.isTrue(upperRemote != null && lowerRemote != null, "两个键都应存在");
                org.junit.Assert.assertArrayEquals("大写键应保留自身内容", upperPayload,
                        FileProtocolSupport.readAll(client.getStream(upperRemote, null)));
                org.junit.Assert.assertArrayEquals("小写键应保留自身内容", lowerPayload,
                        FileProtocolSupport.readAll(client.getStream(lowerRemote, null)));
            });

            String binaryPath = dir + "/binary.bin";
            byte[] binary = FileProtocolSupport.binaryPayload();
            FileProtocolSupport.check(id, MATRIX, "binary-transparent", "全字节 0x00..0xFF/NUL/CRLF 逐字节回读", () -> {
                try (InputStream input = new ByteArrayInputStream(binary)) {
                    client.put(input, binaryPath, null);
                }
                ShellS3File remote = client.fileInfo(binaryPath);
                FileProtocolSupport.isTrue(remote != null, "二进制对象 fileInfo 不应为 null");
                FileProtocolSupport.equals((long) binary.length, remote.getFileSize(), "二进制对象大小应一致");
                org.junit.Assert.assertArrayEquals("全字节应逐字节一致", binary,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
            });

            String treeRoot = dir + "/tree";
            FileProtocolSupport.check(id, MATRIX, "nested-prefix-tree", "多层前缀下对象各自独立回读", () -> {
                String nested = treeRoot + "/a/b/c/nested.bin";
                byte[] data = FileProtocolSupport.bytes("nested-s3");
                try (InputStream input = new ByteArrayInputStream(data)) {
                    client.put(input, nested, null);
                }
                ShellS3File remote = client.fileInfo(nested);
                FileProtocolSupport.isTrue(remote != null, "深层前缀对象 fileInfo 不应为 null");
                org.junit.Assert.assertArrayEquals("深层前缀对象字节应一致", data,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
                FileProtocolSupport.isTrue(client.exist(treeRoot + "/a/b/c/nested.bin"), "深层前缀对象应存在");
            });

            String dotPath = dir + "/.hidden-config";
            byte[] dotPayload = FileProtocolSupport.bytes("dot-file-s3");
            FileProtocolSupport.check(id, MATRIX, "dotfile-key", "点开头对象键上传回读", () -> {
                try (InputStream input = new ByteArrayInputStream(dotPayload)) {
                    client.put(input, dotPath, null);
                }
                ShellS3File remote = client.fileInfo(dotPath);
                FileProtocolSupport.isTrue(remote != null, "点开头对象 fileInfo 不应为 null");
                org.junit.Assert.assertArrayEquals("点开头对象字节应一致", dotPayload,
                        FileProtocolSupport.readAll(client.getStream(remote, null)));
            });
        } finally {
            try {
                ShellS3Bucket bucket = new ShellS3Bucket();
                bucket.setName(effectiveBucket[0]);
                client.deleteBucket(bucket, true);
            } catch (Exception ex) {
                System.err.println("[file-qa] 清理 S3 桶 " + effectiveBucket[0] + " 失败: " + ex.getMessage());
            }
            client.close();
        }
    }
}
