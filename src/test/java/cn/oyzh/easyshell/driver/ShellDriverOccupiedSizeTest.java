package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverFiles;
import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.util.NumberUtil;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverRegistry;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import org.junit.Assert;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * 驱动总占用空间统计测试。
 *
 * <p>按磁盘真实文件求和，跨版本、跨驱动引用同一个 jar 时只算一次；
 * 未安装版本和缺失文件不计入。格式化复用
 * {@link NumberUtil#formatSize(double, Integer)}。</p>
 *
 * @author oyzh
 * @since 2026-12-23
 */
public class ShellDriverOccupiedSizeTest {

    /**
     * 多个已安装版本共享 jar 时去重，未安装版本不计入。
     */
    @Test
    public void totalInstalledSizeDeduplicatesSharedJars() throws IOException {
        Path driversDir = Files.createTempDirectory("easyshell-driver-occupied-");
        try {
            Path shared = driversDir.resolve("custom/shared");
            Files.createDirectories(shared);
            Files.write(shared.resolve("a.jar"), new byte[1024]);
            Files.write(shared.resolve("b.jar"), new byte[2048]);
            Path other = driversDir.resolve("custom/other");
            Files.createDirectories(other);
            Files.write(other.resolve("c.jar"), new byte[512]);

            JdbcDriverVersion first = jdbcVersion("1.0", "custom/shared", true);
            JdbcDriverVersion second = jdbcVersion("2.0", "custom/shared", true);
            JdbcDriverVersion uninstalled = jdbcVersion("3.0", "custom/other", false);
            JdbcDriver firstDriver = jdbcDriver("TEST_FIRST", List.of(first, second, uninstalled));
            JdbcDriver secondDriver = jdbcDriver("TEST_SECOND", List.of(first));
            List<ShellDriverItem> items = List.of(
                    ShellDriverItem.ofJdbcGroup(List.of(firstDriver)),
                    ShellDriverItem.ofJdbcGroup(List.of(secondDriver)));
            ShellProtocolDriverRegistry protocolRegistry =
                    new ShellProtocolDriverRegistry(driversDir);
            JdbcDriverRegistry jdbcRegistry =
                    new JdbcDriverRegistry(driversDir, ShellJdbcDriverContext.SEED_RESOURCE);

            long total = ShellDriverVersionItem.totalInstalledSize(
                    items, protocolRegistry, jdbcRegistry);
            Assert.assertEquals(3072L, total);
            Assert.assertEquals("3.00KB", NumberUtil.formatSize(total, 2));
            Assert.assertEquals(0L, ShellDriverVersionItem.totalInstalledSize(
                    List.of(), protocolRegistry, jdbcRegistry));
        } finally {
            DriverFiles.deleteRecursively(driversDir);
        }
    }

    /**
     * 协议驱动多个版本引用共享类库池里的同一个 jar 时只算一次。
     */
    @Test
    public void totalInstalledSizeDeduplicatesProtocolSharedPool() throws IOException {
        Path driversDir = Files.createTempDirectory("easyshell-driver-occupied-protocol-");
        try {
            Path jar = driversDir.resolve("lib/io.minio/minio/9.0.3/minio-9.0.3.jar");
            Files.createDirectories(jar.getParent());
            Files.write(jar, new byte[4096]);
            String relative = "lib/io.minio/minio/9.0.3/minio-9.0.3.jar";
            for (String version : List.of("9.0.3", "8.0.3")) {
                Path versionDir = driversDir.resolve("s3-remote-" + version);
                Files.createDirectories(versionDir);
                String meta = "{\"id\":\"s3\",\"version\":\"" + version + "\",\"files\":[{"
                        + "\"path\":\"" + relative + "\",\"size\":9999}]}";
                Files.writeString(versionDir.resolve("meta.json"), meta, StandardCharsets.UTF_8);
            }
            DriverPackage driverPackage = new DriverPackage();
            driverPackage.setId("s3");
            driverPackage.setVersion("9.0.3");
            driverPackage.setVersions(List.of("8.0.3"));
            ShellDriverItem item = ShellDriverItem.of(
                    driverPackage, null, List.of("9.0.3", "8.0.3"), "remote");
            ShellProtocolDriverRegistry protocolRegistry =
                    new ShellProtocolDriverRegistry(driversDir);
            JdbcDriverRegistry jdbcRegistry =
                    new JdbcDriverRegistry(driversDir, ShellJdbcDriverContext.SEED_RESOURCE);

            long total = ShellDriverVersionItem.totalInstalledSize(
                    List.of(item), protocolRegistry, jdbcRegistry);
            Assert.assertEquals(4096L, total);
            Assert.assertEquals("4.00KB", NumberUtil.formatSize(total, 2));
        } finally {
            DriverFiles.deleteRecursively(driversDir);
        }
    }

    /**
     * 构造 JDBC 版本条目。
     *
     * @param version   版本号
     * @param jarDir    相对驱动根目录的 jar 目录
     * @param installed 是否已安装
     * @return 版本条目
     */
    private static JdbcDriverVersion jdbcVersion(String version, String jarDir, boolean installed) {
        JdbcDriverVersion entry = new JdbcDriverVersion();
        entry.setVersion(version);
        entry.setSource(JdbcDriverVersion.SOURCE_LOCAL);
        entry.setJarDir(jarDir);
        entry.setInstalled(installed);
        return entry;
    }

    /**
     * 构造 JDBC 驱动线。
     *
     * @param id       标识
     * @param versions 版本列表
     * @return 驱动线
     */
    private static JdbcDriver jdbcDriver(String id, List<JdbcDriverVersion> versions) {
        JdbcDriver driver = new JdbcDriver();
        driver.setId(id);
        driver.setType(id);
        driver.setName(id);
        driver.setVersions(versions);
        return driver;
    }
}
