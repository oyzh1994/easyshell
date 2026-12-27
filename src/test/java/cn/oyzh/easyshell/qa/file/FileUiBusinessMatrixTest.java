package cn.oyzh.easyshell.qa.file;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.file.ShellFile;
import cn.oyzh.easyshell.file.ShellFileUtil;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.s3.ShellS3File;
import cn.oyzh.easyshell.s3.ShellS3Path;
import cn.oyzh.easyshell.s3.ShellS3RetentionMode;
import cn.oyzh.easyshell.s3.ShellS3Util;
import org.junit.AfterClass;
import org.junit.Test;
import cn.oyzh.common.file.FileNameUtil;

import static org.junit.Assert.assertFalse;

/**
 * 文件协议 UI 业务矩阵：验证四个文件协议 UI 面板背后真实调用的工具、枚举与 DTO。
 *
 * <p>协议矩阵本身覆盖真实 client 的字节往返，本矩阵对标 NoSqlUiBusinessMatrixTest，
 * 聚焦 UI 层真正依赖、但无需弹窗即可无头驱动的逻辑：连接面板的协议/S3 变体判定、
 * S3 文件页的路径与 region/key 解析、文件列表的权限位与大小显示、保留策略下拉映射。
 * 全部为纯逻辑场景，不依赖真服务连接。</p>
 *
 * @author oyzh
 *
 * @since 2026-12-13
 */
public class FileUiBusinessMatrixTest {

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static final String[] SCENARIOS = {
            "ui.connect-protocol", "ui.connect-s3-variant",
            "ui.s3-path-parse", "ui.s3-region-key", "ui.s3-prefix",
            "ui.file-path-util", "ui.file-permission-bits", "ui.file-size-display",
            "ui.file-hidden", "ui.s3-retention-mode"
    };

    private static final String FILE = "file-ui";

    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render());
        assertFalse("文件协议 UI 业务矩阵存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    /**
     * 连接面板：协议类型判定。
     */
    @Test
    public void connectProtocolDetect() {
        FileProtocolSupport.check(FILE, MATRIX, "ui.connect-protocol", "S3/SMB/WebDAV/SFTP/FTP 判定", () -> {
            FileProtocolSupport.isTrue(FileProtocolSupport.connect("s3", "h", "u", "p").isS3Type(), "s3 应判为 S3");
            FileProtocolSupport.isTrue(FileProtocolSupport.connect("S3", "h", "u", "p").isS3Type(), "大小写不敏感");
            FileProtocolSupport.isTrue(FileProtocolSupport.connect("smb", "h", "u", "p").isSMBType(), "smb 应判为 SMB");
            FileProtocolSupport.isTrue(FileProtocolSupport.connect("webdav", "h", "u", "p").isWebdavType(), "webdav 判定");
            FileProtocolSupport.isTrue(FileProtocolSupport.connect("sftp", "h", "u", "p").isSFTPType(), "sftp 判定");
            FileProtocolSupport.isTrue(FileProtocolSupport.connect("ftp", "h", "u", "p").isFTPType(), "ftp 判定");
            FileProtocolSupport.isTrue(!FileProtocolSupport.connect("s3", "h", "u", "p").isSMBType(), "s3 不应判为 SMB");
        });
    }

    /**
     * 连接面板：S3 五种变体判定（显式 s3Type 与 host 后缀两条路径）。
     */
    @Test
    public void connectS3VariantDetect() {
        FileProtocolSupport.check(FILE, MATRIX, "ui.connect-s3-variant", "显式 s3Type 与 host 后缀推断", () -> {
            ShellConnect minio = FileProtocolSupport.connect("s3", "127.0.0.1:9000", "u", "p");
            minio.setS3Type("minio");
            FileProtocolSupport.isTrue(minio.isMinioS3Type(), "显式 minio");
            FileProtocolSupport.isTrue(!minio.isAlibabaS3Type(), "minio 不应判为阿里云");

            ShellConnect ali = FileProtocolSupport.connect("s3", "https://oss-cn-beijing.aliyuncs.com", "u", "p");
            FileProtocolSupport.isTrue(ali.isAlibabaS3Type(), "host 后缀推断阿里云");
            ShellConnect tx = FileProtocolSupport.connect("s3", "https://cos.ap-beijing.myqcloud.com", "u", "p");
            FileProtocolSupport.isTrue(tx.isTencentS3Type(), "host 后缀推断腾讯云");
            ShellConnect hw = FileProtocolSupport.connect("s3", "https://obs.cn-north-4.myhuaweicloud.com", "u", "p");
            FileProtocolSupport.isTrue(hw.isHuaweiS3Type(), "host 后缀推断华为云");

            ShellConnect std = FileProtocolSupport.connect("s3", "https://s3.amazonaws.com", "u", "p");
            std.setS3Type("s3");
            FileProtocolSupport.isTrue(std.isStandardS3Type(), "显式标准 S3");
            FileProtocolSupport.isTrue(!std.isMinioS3Type(), "标准 S3 不应判为 minio");
        });
    }

    /**
     * S3 文件页：路径解析（桶名/文件键/文件名/父目录/前缀）。
     */
    @Test
    public void s3PathParse() {
        FileProtocolSupport.check(FILE, MATRIX, "ui.s3-path-parse", "ShellS3Path 路径拆解", () -> {
            ShellS3Path path = ShellS3Path.of("/my-bucket/qa-dir/data.bin");
            FileProtocolSupport.equals("my-bucket", path.bucketName(), "桶名");
            FileProtocolSupport.equals("qa-dir/data.bin", path.filePath(), "文件键");
            FileProtocolSupport.equals("data.bin", path.fileName(), "文件名");
            FileProtocolSupport.equals("qa-dir", path.parentPath(), "父目录");
            FileProtocolSupport.equals("qa-dir/data.bin/", path.prefix(), "前缀应补尾斜杠");

            // 无前导斜杠的输入会被归一化：首段当作桶名，文件键为空
            ShellS3Path rootFile = ShellS3Path.of("bucket-only.txt");
            FileProtocolSupport.equals("bucket-only.txt", rootFile.bucketName(), "无前导斜杠时首段为桶名");
            FileProtocolSupport.equals("/", rootFile.filePath(), "仅桶名时文件键为根");
        });
    }

    /**
     * S3 文件页：region 与文件 key 解析。
     */
    @Test
    public void s3RegionKey() {
        FileProtocolSupport.check(FILE, MATRIX, "ui.s3-region-key", "parseRegion/parseFileKey", () -> {
            FileProtocolSupport.equals("oss-cn-beijing", ShellS3Util.parseRegion("https://oss-cn-beijing.aliyuncs.com"), "阿里云 region");
            FileProtocolSupport.equals("ap-beijing", ShellS3Util.parseRegion("https://cos.ap-beijing.myqcloud.com"), "腾讯云 region");
            FileProtocolSupport.equals("cn-north-4", ShellS3Util.parseRegion("https://obs.cn-north-4.myhuaweicloud.com"), "华为云 region");
            FileProtocolSupport.equals(null, ShellS3Util.parseRegion("http://127.0.0.1:9000"), "本地 S3 无云 region");
            FileProtocolSupport.equals("qa/data.bin", ShellS3Util.parseFileKey("/qa/data.bin"), "文件 key 去前导斜杠");
            FileProtocolSupport.equals("qa/data.bin", ShellS3Util.parseFileKey("qa/data.bin"), "无前导斜杠 key 原样");
        });
    }

    /**
     * S3 前缀转换（目录与对象键的 UI 展示口径）。
     */
    @Test
    public void s3Prefix() {
        FileProtocolSupport.check(FILE, MATRIX, "ui.s3-prefix", "toPrefix 斜杠归一化", () -> {
            FileProtocolSupport.equals("", ShellS3Util.toPrefix("/"), "根路径前缀为空");
            FileProtocolSupport.equals("qa/", ShellS3Util.toPrefix("/qa"), "前导斜杠去除并补尾斜杠");
            FileProtocolSupport.equals("qa/", ShellS3Util.toPrefix("qa/"), "已有尾斜杠不重复补");
            FileProtocolSupport.equals("qa/dir/", ShellS3Util.toPrefix("qa/dir"), "多级目录");
        });
    }

    /**
     * 文件面板：路径工具（父路径/文件名/拼接/归一化）。
     */
    @Test
    public void filePathUtil() {
        FileProtocolSupport.check(FILE, MATRIX, "ui.file-path-util", "parent/name/concat/fixFilePath/isNormal", () -> {
            FileProtocolSupport.equals("/qa", FileNameUtil.parent("/qa/data.bin"), "父路径");
            FileProtocolSupport.equals("/", FileNameUtil.parent("/data.bin"), "根级父路径");
            FileProtocolSupport.equals("data.bin", FileNameUtil.name("/qa/data.bin"), "文件名");
            FileProtocolSupport.equals("/qa/data.bin", FileNameUtil.concat("/qa", "data.bin"), "拼接-补斜杠");
            FileProtocolSupport.equals("/qa/data.bin", FileNameUtil.concat("/qa/", "/data.bin"), "拼接-去重斜杠");
            FileProtocolSupport.equals("/qa/dir/data.bin", FileNameUtil.concat("/qa\\dir", "data.bin"), "反斜杠归一化为正斜杠");
            FileProtocolSupport.isTrue(!ShellFileUtil.isNormal(".") && !ShellFileUtil.isNormal(".."), "当前/返回目录非正常文件");
            FileProtocolSupport.isTrue(ShellFileUtil.isNormal("data.bin"), "常规文件");
        });
    }

    /**
     * 权限面板：rwx/八进制/整数三种口径互转。
     */
    @Test
    public void filePermissionBits() {
        FileProtocolSupport.check(FILE, MATRIX, "ui.file-permission-bits", "rwxToOctal/octalToRwx/toPermissionInt", () -> {
            FileProtocolSupport.equals("0755", ShellFileUtil.rwxToOctal("drwxr-xr-x"), "带类型位的 rwx 转八进制");
            FileProtocolSupport.equals("0644", ShellFileUtil.rwxToOctal("-rw-r--r--"), "普通文件 rwx 转八进制");
            FileProtocolSupport.equals("rwxr-xr-x", ShellFileUtil.octalToRwx("755"), "八进制转 rwx");
            FileProtocolSupport.equals("rw-------", ShellFileUtil.octalToRwx("600"), "八进制 600 转 rwx");
            FileProtocolSupport.equals(755, ShellFileUtil.toPermissionInt("drwxr-xr-x"), "rwx 转整数");

            boolean threw = false;
            try {
                ShellFileUtil.octalToRwx("999");
            } catch (IllegalArgumentException ex) {
                threw = true;
            }
            FileProtocolSupport.isTrue(threw, "非法八进制权限应抛异常");
        });
    }

    /**
     * 文件列表：大小显示口径（目录显示 -，文件走 NumberUtil.formatSize）。
     */
    @Test
    public void fileSizeDisplay() {
        FileProtocolSupport.check(FILE, MATRIX, "ui.file-size-display", "getFileSizeDisplay 目录/当前项/文件", () -> {
            ShellS3File dir = new ShellS3File("bucket", "/", "qa-dir", true, 0L, null);
            FileProtocolSupport.equals("-", dir.getFileSizeDisplay(), "目录显示 -");
            ShellS3File current = new ShellS3File("bucket", "/", ".", false, 0L, null);
            FileProtocolSupport.equals("-", current.getFileSizeDisplay(), "当前目录项显示 -");
            ShellS3File parent = new ShellS3File("bucket", "/", "..", false, 0L, null);
            FileProtocolSupport.equals("-", parent.getFileSizeDisplay(), "返回目录项显示 -");
            ShellS3File file = new ShellS3File("bucket", "/qa", "data.bin", false, 1024L, null);
            String display = file.getFileSizeDisplay();
            FileProtocolSupport.isTrue(display != null && !display.isEmpty() && !"-".equals(display),
                    "普通文件应显示大小: " + display);
        });
    }

    /**
     * 文件列表：隐藏文件与当前/返回目录项判定（UI 过滤前置条件）。
     */
    @Test
    public void fileHiddenAndSpecial() {
        FileProtocolSupport.check(FILE, MATRIX, "ui.file-hidden", "isHiddenFile/isCurrentFile/isReturnDirectory/isNormal", () -> {
            ShellFile hidden = new ShellS3File("bucket", "/", ".env", false, 10L, null);
            FileProtocolSupport.isTrue(hidden.isHiddenFile(), "点开头文件为隐藏文件");
            FileProtocolSupport.isTrue(hidden.isNormal(), "隐藏文件仍是正常文件");
            ShellFile current = new ShellS3File("bucket", "/", ".", true, 0L, null);
            FileProtocolSupport.isTrue(current.isCurrentFile(), "当前目录项判定");
            FileProtocolSupport.isTrue(!current.isNormal(), "当前目录项非正常文件");
            ShellFile parent = new ShellS3File("bucket", "/", "..", true, 0L, null);
            FileProtocolSupport.isTrue(parent.isReturnDirectory(), "返回目录项判定");
            ShellFile normal = new ShellS3File("bucket", "/", "data.bin", false, 10L, null);
            FileProtocolSupport.isTrue(!normal.isHiddenFile(), "普通文件非隐藏");
        });
    }

    /**
     * 保留策略下拉：模式与索引互转。
     */
    @Test
    public void s3RetentionMode() {
        FileProtocolSupport.check(FILE, MATRIX, "ui.s3-retention-mode", "COMPLIANCE/GOVERNANCE 与索引互转", () -> {
            FileProtocolSupport.equals(ShellS3RetentionMode.COMPLIANCE, ShellS3RetentionMode.ofIndex(0), "索引 0 为 COMPLIANCE");
            FileProtocolSupport.equals(ShellS3RetentionMode.GOVERNANCE, ShellS3RetentionMode.ofIndex(1), "索引 1 为 GOVERNANCE");
            FileProtocolSupport.equals(ShellS3RetentionMode.GOVERNANCE, ShellS3RetentionMode.ofIndex(9), "非法索引回退 GOVERNANCE");
            FileProtocolSupport.equals(0, ShellS3RetentionMode.COMPLIANCE.toIndex(), "COMPLIANCE 索引 0");
            FileProtocolSupport.equals(1, ShellS3RetentionMode.GOVERNANCE.toIndex(), "GOVERNANCE 索引 1");
        });
    }
}
