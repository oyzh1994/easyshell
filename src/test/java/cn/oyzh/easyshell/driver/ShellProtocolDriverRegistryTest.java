package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverDefinition;
import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverLibrary;
import cn.oyzh.common.driver.DriverPackageInstaller;
import cn.oyzh.common.driver.DriverVersionCheck;
import cn.oyzh.common.driver.DriverVersionStatus;
import org.junit.Assert;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

/**
 * 协议驱动目录识别测试。
 *
 * <p>用本地 fetcher 把协议驱动装进临时驱动目录，验证「已安装版本」的识别、
 * 版本不一致判定、只认 {@code protocols} 的元数据约定，以及移除时不动共享类库池。</p>
 *
 * @author oyzh
 * @since 2026-12-07
 */
public class ShellProtocolDriverRegistryTest {

    /**
     * 构造 Telnet 协议驱动：一条声明只服务一个协议。
     *
     * @param version 绑定版本
     * @return 协议驱动
     */
    private DriverPackage telnet(String version) {
        DriverPackage driverPackage = new DriverPackage();
        driverPackage.setId("telnet");
        driverPackage.setName("Telnet");
        driverPackage.setProtocols(List.of("telnet"));
        driverPackage.setVersion(version);
        driverPackage.setMaven("commons-net:commons-net:{version}");
        driverPackage.setDependencyMode(DriverDefinition.DEPENDENCY_MODE_DECLARED);
        driverPackage.setLibraries(List.of("commons-net:commons-net:" + version));
        driverPackage.setDriverClass("org.apache.commons.net.telnet.TelnetClient");
        return driverPackage;
    }

    /**
     * 构造 HTTP 协议驱动，用来验证共享目录不会被算到别的协议头上。
     *
     * @param version 绑定版本
     * @return 协议驱动
     */
    private DriverPackage http(String version) {
        DriverPackage driverPackage = new DriverPackage();
        driverPackage.setId("http");
        driverPackage.setName("HTTP");
        driverPackage.setProtocols(List.of("http"));
        driverPackage.setVersion(version);
        driverPackage.setMaven("com.squareup.okhttp3:okhttp-jvm:{version}");
        driverPackage.setDependencyMode(DriverDefinition.DEPENDENCY_MODE_DECLARED);
        driverPackage.setLibraries(List.of("com.squareup.okhttp3:okhttp-jvm:" + version));
        driverPackage.setDriverClass("okhttp3.OkHttpClient");
        return driverPackage;
    }

    /**
     * 本地假下载器。
     */
    private static final class LocalFetcher implements DriverPackageInstaller.ArtifactFetcher {

        @Override
        public void fetch(String coordinate, Path target, Consumer<String> progress) throws Exception {
            Files.createDirectories(target.getParent());
            Files.writeString(target, "fake:" + coordinate, StandardCharsets.UTF_8);
        }
    }

    @Test
    public void installedPackageIsDetected() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        DriverPackage driverPackage = this.telnet("3.13.0");
        DriverPackageInstaller.install(drivers, null, List.of(), driverPackage, null, new LocalFetcher());

        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);
        DriverVersionCheck check = registry.check(driverPackage);

        Assert.assertNotNull(check);
        Assert.assertEquals(DriverVersionStatus.MATCH, check.status());
        Assert.assertEquals("3.13.0", check.installed());
        Assert.assertNotNull(registry.installedVersion(driverPackage));
    }

    @Test
    public void outdatedPackageIsReported() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        // 先装旧版本，再用绑定新版本的清单去校验
        DriverPackageInstaller.install(drivers, null, List.of(),
                this.telnet("3.12.0"), null, new LocalFetcher());

        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);
        DriverVersionCheck check = registry.check(this.telnet("3.13.0"));

        Assert.assertEquals(DriverVersionStatus.OUTDATED, check.status());
        Assert.assertEquals("3.12.0", check.installed());
        Assert.assertTrue(check.needsUpgrade());
    }

    @Test
    public void metadataWithoutProtocolsIsIgnored() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        Path dir = drivers.resolve("commons-net-remote-3.13.0");
        Files.createDirectories(dir);
        // 元数据只认 protocols 列表，单个 protocol 字段不再参与匹配
        Files.writeString(dir.resolve("meta.json"),
                "{\"id\":\"another-pkg\",\"protocol\":\"telnet\",\"version\":\"3.13.0\"}",
                StandardCharsets.UTF_8);

        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);

        Assert.assertNull(registry.installedVersion(this.telnet("3.13.0")));
    }

    @Test
    public void unrelatedDriverDirectoryIsIgnored() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        Path dir = drivers.resolve("MYSQL-remote-9.7.0");
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("meta.json"),
                "{\"id\":\"MYSQL\",\"protocols\":[\"jdbc\"],\"version\":\"9.7.0\"}",
                StandardCharsets.UTF_8);

        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);

        // JDBC 的目录不能被协议驱动误认成已安装
        Assert.assertNull(registry.installedVersion(this.telnet("3.13.0")));
        // 协议驱动不随应用发布，找不到目录就是未安装
        Assert.assertEquals(DriverVersionStatus.MISSING,
                registry.check(this.telnet("3.13.0")).status());
        Assert.assertNull(registry.sourceOf(this.telnet("3.13.0")));
    }

    @Test
    public void sharedDirectoryIsNotClaimedBySingleProtocol() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        Path dir = drivers.resolve("s3-minio-remote-9.0.3");
        Files.createDirectories(dir);
        // 早期把 s3 与 http 写在同一个包里的目录：一个目录服务两个协议
        Files.writeString(dir.resolve("meta.json"),
                "{\"id\":\"s3-minio\",\"protocols\":[\"s3\",\"http\"],\"version\":\"9.0.3\"}",
                StandardCharsets.UTF_8);

        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);

        // 共享目录不能算任何一个协议的已安装版本，否则 http 会显示成 9.0.3（minio 的版本）
        Assert.assertNull(registry.installedVersion(this.http("5.3.2")));
        Assert.assertEquals(DriverVersionStatus.MISSING,
                registry.check(this.http("5.3.2")).status());
        Assert.assertNull(registry.installedVersion(this.telnet("3.13.0")));
    }

    @Test
    public void exactIdentifierWinsOverSingleProtocolDirectory() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        DriverPackage http = this.http("5.3.2");
        // 正规安装：目录标识就是协议
        DriverPackageInstaller.install(drivers, null, List.of(), http, null, new LocalFetcher());
        // 手工放置的单协议目录：标识不同，版本也不同
        Path manual = drivers.resolve("okhttp-remote-4.12.0");
        Files.createDirectories(manual);
        Files.writeString(manual.resolve("meta.json"),
                "{\"id\":\"okhttp\",\"protocols\":[\"http\"],\"version\":\"4.12.0\"}",
                StandardCharsets.UTF_8);

        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);
        DriverVersionCheck check = registry.check(http);

        // 按标识命中优先，识别到的仍是正规安装的 5.3.2
        Assert.assertEquals(DriverVersionStatus.MATCH, check.status());
        Assert.assertEquals("5.3.2", check.installed());
    }

    @Test
    public void multipleVersionsCoexistAndRemovePerVersion() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        DriverPackage driverPackage = this.telnet("3.13.0");
        driverPackage.setVersions(List.of("3.11.1"));
        DriverPackageInstaller.install(drivers, null, List.of(), driverPackage, "3.13.0",
                null, new LocalFetcher());
        DriverPackageInstaller.install(drivers, null, List.of(), driverPackage, "3.11.1",
                null, new LocalFetcher());

        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);
        // 声明了多个版本就允许并存，不再互相替换
        Assert.assertEquals(2, registry.installedVersions(driverPackage).size());
        Assert.assertEquals("3.13.0", registry.installedVersions(driverPackage).getFirst().version());
        // 代表版本与清单一致，状态是已安装
        Assert.assertEquals(DriverVersionStatus.MATCH, registry.check(driverPackage).status());

        // 按版本移除，只删该版本目录
        Assert.assertTrue(registry.remove(driverPackage, "3.11.1"));
        Assert.assertEquals(1, registry.installedVersions(driverPackage).size());
        Assert.assertEquals(DriverVersionStatus.MATCH, registry.check(driverPackage).status());
        Assert.assertFalse(registry.remove(driverPackage, "3.11.1"));

        Assert.assertTrue(registry.remove(driverPackage, "3.13.0"));
        Assert.assertEquals(DriverVersionStatus.MISSING, registry.check(driverPackage).status());
    }

    @Test
    public void undeclaredVersionIsRejected() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        DriverPackage driverPackage = this.telnet("3.13.0");
        try {
            DriverPackageInstaller.install(drivers, null, List.of(), driverPackage, "3.12.0",
                    null, new LocalFetcher());
            Assert.fail("安装清单未声明的版本应当被拒绝");
        } catch (IllegalStateException ex) {
            Assert.assertTrue(ex.getMessage(), ex.getMessage().contains("3.12.0"));
        }
    }

    @Test
    public void undeclaredVersionCanBeImportedAfterConfirm() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        DriverPackage driverPackage = this.telnet("3.13.0");
        Path source = Files.createTempDirectory("easyshell-import-");
        // 文件名带版本：JarFile 打不开时会回落到文件名推断，够用来验证探测与导入
        Path jar = source.resolve("commons-net-3.12.0.jar");
        Files.writeString(jar, "fake jar", StandardCharsets.UTF_8);

        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);
        // 导入页靠这个探测值决定是否提醒「不符合当前要求」
        Assert.assertEquals("3.12.0", registry.probeLocalVersion(driverPackage, source));
        Assert.assertFalse("未声明的版本应当被判定为不符合要求",
                driverPackage.supportsVersion("3.12.0"));

        // 严格入口（仓库安装/默认导入）仍然拒绝清单未声明的版本
        try {
            registry.importLocal(driverPackage, jar, null);
            Assert.fail("严格导入应当拒绝清单未声明的版本");
        } catch (IllegalStateException ex) {
            Assert.assertTrue(ex.getMessage(), ex.getMessage().contains("3.13.0"));
        }

        // 宽松入口（用户确认后）按 jar 自报的版本落盘
        DriverPackageInstaller.Installed installed = registry.importLocal(driverPackage, jar, null, true);
        Assert.assertEquals("3.12.0", installed.version());
        Assert.assertEquals("3.12.0", registry.installedVersion(driverPackage).version());
    }

    @Test
    public void removeKeepsSharedLibrary() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        DriverPackage driverPackage = this.telnet("3.13.0");
        DriverPackageInstaller.install(drivers, null, List.of(), driverPackage, null, new LocalFetcher());
        Path jar = DriverLibrary.path(drivers, "commons-net:commons-net:3.13.0");
        Assert.assertNotNull(jar);
        Assert.assertTrue(Files.isRegularFile(jar));

        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);
        Assert.assertTrue(registry.remove(driverPackage));

        // 只删驱动目录：jar 可能还被 RSH/RLogin/FTP 引用，必须留在池里
        Assert.assertNull(registry.installedVersion(driverPackage));
        Assert.assertEquals(DriverVersionStatus.MISSING, registry.check(driverPackage).status());
        Assert.assertTrue(Files.isRegularFile(jar));
        // 再装一次不需要重新下载，复用池里的 jar
        DriverPackageInstaller.Installed installed = DriverPackageInstaller.install(
                drivers, null, List.of(), driverPackage, null, new LocalFetcher());
        Assert.assertEquals(1, installed.reused());
    }
}
