package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverFiles;
import cn.oyzh.common.util.NumberUtil;
import org.junit.Assert;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * 驱动版本文件大小计算测试。
 *
 * <p>文件大小取自磁盘上的真实文件，而不是元数据里记录的大小：协议驱动的类库落在共享池里，
 * 按版本目录的 {@code meta.json} 引用清单还原；JDBC 驱动的版本目录直接放 jar。
 * 格式化复用 base-common 的 {@link NumberUtil#formatSize(double, Integer)}。</p>
 *
 * @author oyzh
 * @since 2026-12-23
 */
public class ShellDriverVersionSizeTest {

    /**
     * 按真实文件累加字节数，缺失文件跳过。
     */
    @Test
    public void fileSizeSumsActualFiles() throws IOException {
        Path dir = Files.createTempDirectory("easyshell-driver-size-");
        try {
            Path first = dir.resolve("a.jar");
            Path second = dir.resolve("b.jar");
            byte[] firstBytes = new byte[1024];
            byte[] secondBytes = new byte[2048];
            Files.write(first, firstBytes);
            Files.write(second, secondBytes);
            Path missing = dir.resolve("missing.jar");

            Assert.assertEquals(3072L,
                    ShellDriverVersionItem.fileSize(List.of(first, second, missing)));
            Assert.assertEquals("3.00KB",
                    NumberUtil.formatSize(ShellDriverVersionItem.fileSize(List.of(first, second)), 2));
            Assert.assertEquals(0L, ShellDriverVersionItem.fileSize(List.of()));
        } finally {
            DriverFiles.deleteRecursively(dir);
        }
    }

    /**
     * 协议驱动按 meta.json 的 files 清单定位共享池中的真实文件。
     */
    @Test
    public void protocolVersionFilesResolveFromMetadata() throws IOException {
        Path driversDir = Files.createTempDirectory("easyshell-driver-protocol-size-");
        try {
            Path versionDir = driversDir.resolve("s3-remote-9.0.3");
            Files.createDirectories(versionDir);
            Path jar = driversDir.resolve("lib/io.minio/minio/9.0.3/minio-9.0.3.jar");
            Files.createDirectories(jar.getParent());
            Files.write(jar, new byte[4096]);
            String meta = "{\"id\":\"s3\",\"version\":\"9.0.3\",\"files\":["
                    + "{\"path\":\"lib/io.minio/minio/9.0.3/minio-9.0.3.jar\",\"size\":9999}]}";
            Files.writeString(versionDir.resolve("meta.json"), meta, StandardCharsets.UTF_8);

            ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(driversDir);
            ShellProtocolDriverRegistry.ExternalVersion external =
                    new ShellProtocolDriverRegistry.ExternalVersion("9.0.3", versionDir, 0L);
            List<Path> files = registry.versionFiles(external);

            Assert.assertEquals(List.of(jar), files);
            // 元数据里的 size 不等于真实大小时以真实文件为准
            Assert.assertEquals(4096L, ShellDriverVersionItem.fileSize(files));
        } finally {
            DriverFiles.deleteRecursively(driversDir);
        }
    }

    /**
     * 历史布局没有 files 清单时回落为版本目录里的 jar。
     */
    @Test
    public void protocolVersionFilesFallbackToLegacyJars() throws IOException {
        Path driversDir = Files.createTempDirectory("easyshell-driver-legacy-size-");
        try {
            Path versionDir = driversDir.resolve("s3-remote-9.0.3");
            Files.createDirectories(versionDir);
            Path jar = versionDir.resolve("minio-9.0.3.jar");
            Files.write(jar, new byte[512]);

            ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(driversDir);
            ShellProtocolDriverRegistry.ExternalVersion external =
                    new ShellProtocolDriverRegistry.ExternalVersion("9.0.3", versionDir, 0L);
            List<Path> files = registry.versionFiles(external);

            Assert.assertEquals(List.of(jar), files);
            Assert.assertEquals(512L, ShellDriverVersionItem.fileSize(files));
        } finally {
            DriverFiles.deleteRecursively(driversDir);
        }
    }
}
