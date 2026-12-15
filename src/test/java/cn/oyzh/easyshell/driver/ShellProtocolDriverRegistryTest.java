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
    public void installedProtocolIsReported() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        DriverPackageInstaller.install(drivers, null, List.of(), this.telnet("3.13.0"), null, new LocalFetcher());
        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);

        // 连接表单要用这个结论代替「下拉框只有一项 = 未安装」
        Assert.assertTrue(registry.installed("telnet"));
        Assert.assertFalse(registry.installed("ftp"));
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
        Assert.assertNull(registry.installedVersion(this.http("5.5.1")));
        Assert.assertEquals(DriverVersionStatus.MISSING,
                registry.check(this.http("5.5.1")).status());
        Assert.assertNull(registry.installedVersion(this.telnet("3.13.0")));
    }

    @Test
    public void exactIdentifierWinsOverSingleProtocolDirectory() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        DriverPackage http = this.http("5.5.1");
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

        // 按标识命中优先，识别到的仍是正规安装的 5.5.1
        Assert.assertEquals(DriverVersionStatus.MATCH, check.status());
        Assert.assertEquals("5.5.1", check.installed());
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

    /**
     * MongoDB 的两条版本线：清单声明、并存安装、各自元数据里都是自己版本的 jar。
     *
     * <p>这是唯一需要「两套驱动」的协议——4.x 与 5.x 各自覆盖服务端的不同区间，
     * 而且两条线里的同名 jar 版本不同，共享池按坐标去重不能串版本。</p>
     */
    @Test
    public void mongodbInstallsAllVersionLinesSideBySide() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        DriverPackage mongodb = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("mongodb");
        Assert.assertNotNull(mongodb);
        // 三条线的服务端下限各不相同（2.6 / 3.6 / 4.2），缺一条就有服务端连不上
        Assert.assertTrue(mongodb.declaredVersions().contains("4.7.2"));
        Assert.assertTrue(mongodb.declaredVersions().contains("4.11.5"));
        Assert.assertTrue(mongodb.declaredVersions().contains("5.17.0"));

        DriverPackageInstaller.Installed legacy = DriverPackageInstaller.install(
                drivers, null, List.of(), mongodb, "4.7.2", null, new LocalFetcher());
        DriverPackageInstaller.Installed compat = DriverPackageInstaller.install(
                drivers, null, List.of(), mongodb, "4.11.5", null, new LocalFetcher());
        DriverPackageInstaller.Installed modern = DriverPackageInstaller.install(
                drivers, null, List.of(), mongodb, "5.17.0", null, new LocalFetcher());

        // 每条线各自一个目录，后装的不会把先装的清掉
        Assert.assertTrue(Files.isDirectory(legacy.dir()));
        Assert.assertTrue(Files.isDirectory(compat.dir()));
        Assert.assertTrue(Files.isDirectory(modern.dir()));
        Assert.assertNotEquals(legacy.dir(), compat.dir());
        Assert.assertNotEquals(compat.dir(), modern.dir());

        String legacyMeta = Files.readString(legacy.dir().resolve("meta.json"), StandardCharsets.UTF_8);
        String compatMeta = Files.readString(compat.dir().resolve("meta.json"), StandardCharsets.UTF_8);
        String modernMeta = Files.readString(modern.dir().resolve("meta.json"), StandardCharsets.UTF_8);
        Assert.assertTrue(legacyMeta, legacyMeta.contains("mongodb-driver-sync-4.7.2.jar"));
        Assert.assertTrue(compatMeta, compatMeta.contains("mongodb-driver-sync-4.11.5.jar"));
        Assert.assertTrue(modernMeta, modernMeta.contains("mongodb-driver-sync-5.17.0.jar"));
        // 元数据的 files 里不能混进别的线的 jar，否则类加载器会把多个版本都挂上
        Assert.assertFalse(legacyMeta, legacyMeta.contains("mongodb-driver-sync-4.11.5.jar"));
        Assert.assertFalse(legacyMeta, legacyMeta.contains("mongodb-driver-sync-5.17.0.jar"));
        Assert.assertFalse(compatMeta, compatMeta.contains("mongodb-driver-sync-5.17.0.jar"));
        Assert.assertFalse(modernMeta, modernMeta.contains("mongodb-driver-sync-4.7.2.jar"));

        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);
        Assert.assertEquals(3, registry.installedVersions(mongodb).size());
        // policy=none：三条线都不做强制比对，装哪个都不该被判成「需要处理」
        Assert.assertEquals(DriverVersionStatus.UNCHECKED, registry.check(mongodb).status());
    }

    /**
     * 没设默认时先取清单声明的版本，声明的版本没装才回落到已装最高版本。
     */
    @Test
    public void representativePrefersDeclaredVersionThenNewest() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        DriverPackage zookeeper = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("zookeeper");
        Assert.assertNotNull(zookeeper);
        // 清单声明 3.10.0，先只装备选的 3.4.14
        DriverPackageInstaller.install(drivers, null, List.of(), zookeeper, "3.4.14",
                null, new LocalFetcher());
        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);
        Assert.assertEquals("3.4.14", registry.representativeVersion(zookeeper));

        // 声明的版本装上后取代备选版本，即使备选更高
        DriverPackageInstaller.install(drivers, null, List.of(), zookeeper, "3.10.0",
                null, new LocalFetcher());
        Assert.assertEquals("3.10.0", registry.representativeVersion(zookeeper));
    }

    /**
     * 三条线都装好后，默认版本决定实际接哪一套 jar。
     *
     * <p>这是「一个驱动 + 三个可选版本」的核心：装了几套不影响结论，用户点「设为默认」
     * 才是决定因素；切换后 {@code versionDir} 指向另一条线的目录，重启即换 jar。</p>
     */
    @Test
    public void mongodbDefaultVersionSwitchesBetweenLines() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        DriverPackage mongodb = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("mongodb");
        Assert.assertNotNull(mongodb);
        for (String version : List.of("4.7.2", "4.11.5", "5.17.0")) {
            DriverPackageInstaller.install(drivers, null, List.of(), mongodb, version,
                    null, new LocalFetcher());
        }
        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);

        // 没指定默认时优先清单声明的版本（mongodb 4.11.5）：policy=none 只说明
        // 「装哪个都不算错」，不等于「随便挑一个」——连接总要有个确定的 jar
        Assert.assertEquals("4.11.5", registry.representativeVersion(mongodb));

        // 切到老服务端那条线：目录换成 4.7.2，另外两条仍留在驱动目录里备用
        ShellDriverDefaults.setVersion(drivers, "mongodb", "4.7.2");
        Assert.assertEquals("4.7.2", registry.representativeVersion(mongodb));
        Assert.assertEquals("4.7.2", ShellDriverClassLoaders.activeVersion(registry, mongodb));
        Path dir = ShellDriverClassLoaders.versionDir(registry, mongodb);
        Assert.assertNotNull(dir);
        Assert.assertTrue(dir.getFileName().toString().contains("4.7.2"));
        Assert.assertEquals(3, registry.installedVersions(mongodb).size());

        // 再切到有官方代理的那条线，生效目录跟着变
        ShellDriverDefaults.setVersion(drivers, "mongodb", "4.11.5");
        Assert.assertEquals("4.11.5", ShellDriverClassLoaders.activeVersion(registry, mongodb));
        Path compat = ShellDriverClassLoaders.versionDir(registry, mongodb);
        Assert.assertNotNull(compat);
        Assert.assertTrue(compat.getFileName().toString().contains("4.11.5"));

        // 记录不参与元数据：各版本目录里的 jar 依旧只属于自己
        String legacyMeta = Files.readString(
                registry.installedVersion(mongodb).dir().resolve("meta.json"), StandardCharsets.UTF_8);
        Assert.assertTrue(legacyMeta.contains("mongodb-driver-sync-4.11.5.jar"));
        Assert.assertFalse(legacyMeta.contains("mongodb-driver-sync-4.7.2.jar"));
    }

    /**
     * zookeeper 是一条驱动线两个版本：装了几个版本，也只有一个真正生效。
     *
     * <p>3.10.0 与 3.4.14 是同一批全限定名（{@code org.apache.zookeeper.*}），类加载器只接得下
     * 一套，所以「装了两个版本」对用户没有意义，有意义的是「现在用的是哪一个」：默认记录优先，
     * 没设过就按清单推荐版本，再没有才取最高。换版本要重启，判据是 {@code activeVersion(protocol)}。</p>
     */
    @Test
    public void zookeeperKeepsSingleActiveVersion() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        DriverPackage zookeeper = ShellProtocolDriverRegistry.INSTANCE.findById("zookeeper");
        Assert.assertNotNull(zookeeper);
        Assert.assertNull("3.4 已合并进同一条驱动线",
                ShellProtocolDriverRegistry.INSTANCE.findById("zookeeper34"));

        // 只装 3.4.14：没得挑，生效的就是它
        DriverPackageInstaller.install(drivers, null, List.of(), zookeeper, "3.4.14",
                null, new LocalFetcher());
        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);
        Assert.assertEquals(List.of("3.4.14"), installed(zookeeper, registry));
        Assert.assertEquals("3.4.14", registry.activeVersion("zookeeper"));
        Assert.assertEquals(List.of("zookeeper"),
                zookeeperLines(ShellDriverClassLoaders.appendableDrivers(registry)));

        // 再装 3.10.0：清单推荐版本优先，接入类路径的仍只有一套
        DriverPackageInstaller.install(drivers, null, List.of(), zookeeper, "3.10.0",
                null, new LocalFetcher());
        Assert.assertEquals(List.of("3.10.0", "3.4.14"), installed(zookeeper, registry));
        Assert.assertEquals("3.10.0", registry.activeVersion("zookeeper"));
        Assert.assertEquals(1, zookeeperLines(ShellDriverClassLoaders.appendableDrivers(registry)).size());

        // 把 3.4 设为默认：记录写在这条驱动线上，生效版本跟着换
        registry.setDefaultVersion(zookeeper, "3.4.14");
        Assert.assertEquals("3.4.14", ShellDriverDefaults.versionOf(drivers, "zookeeper"));
        Assert.assertEquals("3.4.14", registry.activeVersion("zookeeper"));
    }

    /**
     * 合并前装下的 {@code zookeeper34} 目录，合并后仍算作这条驱动线的 3.4.14。
     *
     * <p>老目录里的元数据标识是 {@code zookeeper34}，按新标识精确匹配不到；但同一协议只剩一条
     * 声明时按协议认领是安全的，所以这里走 loose 匹配接住它，用户不用重新装一遍。</p>
     */
    @Test
    public void legacySplitDirectoryIsAdoptedByMergedLine() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        DriverPackage zookeeper = ShellProtocolDriverRegistry.INSTANCE.findById("zookeeper");
        Assert.assertNotNull(zookeeper);

        // 造一条合并前的 3.4 驱动线，只用它装目录
        DriverPackage legacy = new DriverPackage();
        legacy.setId("zookeeper34");
        legacy.setProtocols(List.of("zookeeper"));
        legacy.setVersion("3.4.14");
        legacy.setMaven("org.apache.zookeeper:zookeeper:{version}");
        legacy.setDependencyMode(DriverDefinition.DEPENDENCY_MODE_DECLARED);
        legacy.setLibraries(List.of("org.apache.zookeeper:zookeeper:{version}"));
        DriverPackageInstaller.install(drivers, null, List.of(), legacy, "3.4.14",
                null, new LocalFetcher());

        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);
        Assert.assertEquals(List.of("3.4.14"), installed(zookeeper, registry));
        Assert.assertEquals("3.4.14", registry.activeVersion("zookeeper"));
    }

    /**
     * 历史连接的 {@code ZK} 类型必须能查到 zookeeper 驱动声明，否则连接守卫放行、
     * 发行包里没有 zk 类会抛 {@code NoClassDefFoundError}。
     *
     * <p>{@code ZOOKEEPER} 类型一直正常，这条锁的是旧数据里并存的类型。</p>
     */
    @Test
    public void legacyZKTypeFindsZookeeperDriver() {
        ShellProtocolDriverRegistry registry = ShellProtocolDriverRegistry.INSTANCE;
        Assert.assertNotNull(registry.checkByProtocol("ZK"));
        Assert.assertNotNull(registry.checkByProtocol("zk"));
        Assert.assertNotNull(registry.checkByProtocol("Zookeeper"));
        Assert.assertEquals("zookeeper", registry.checkByProtocol("ZK").driverId());
        // activeDriver 收的是已归一的协议标识；守卫里传的 key 也是 protocolOf 之后的值
        Assert.assertNotNull(registry.activeDriver(ShellProtocolDriverRegistry.protocolOf("ZK")));
        Assert.assertEquals("zookeeper",
                registry.activeDriver(ShellProtocolDriverRegistry.protocolOf("ZK")).getId());
    }

    /**
     * 共享类库池整个被删掉后，安装记录还在但驱动必须识别为失效。
     */
    @Test
    public void missingLibraryPoolMarksDriverInvalid() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        DriverPackage telnet = this.telnet("3.13.0");
        DriverPackageInstaller.install(drivers, null, List.of(), telnet, null, new LocalFetcher());
        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);

        Assert.assertTrue(registry.installed("telnet"));
        Assert.assertFalse(registry.invalid(telnet));
        Assert.assertTrue(registry.installedVersion(telnet).valid());

        // 删掉整个 lib 池：meta.json 还在，但 files 引用的 jar 全没了
        DriverPackageInstaller.deleteDirectory(DriverLibrary.root(drivers));
        Assert.assertTrue(registry.invalid(telnet));
        Assert.assertTrue(registry.invalid("telnet"));
        Assert.assertTrue(ShellProtocolDriverGuard.invalidProtocol(registry, "telnet"));

        List<ShellProtocolDriverRegistry.ExternalVersion> versions =
                registry.installedVersions(telnet);
        Assert.assertEquals(1, versions.size());
        Assert.assertFalse(versions.getFirst().valid());
        Assert.assertTrue(versions.getFirst().problem().contains("incomplete"));
        Assert.assertNull(registry.installedVersion(telnet));
        Assert.assertNull(registry.representativeVersion(telnet));
        Assert.assertNull(registry.activeVersion("telnet"));
        Assert.assertEquals(DriverVersionStatus.MISSING, registry.check(telnet).status());
        Assert.assertFalse(registry.invalidReason(telnet).isBlank());
    }

    /**
     * 类库文件只缺一部分（多制品里少一个）也算失效。
     */
    @Test
    public void partialLibraryMissingMarksDriverInvalid() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        DriverPackage telnet = this.telnet("3.13.0");
        telnet.setLibraries(List.of("commons-net:commons-net:3.13.0",
                "org.example:extra:1.0"));
        DriverPackageInstaller.install(drivers, null, List.of(), telnet, null, new LocalFetcher());
        Path extra = DriverLibrary.path(drivers, "org.example:extra:1.0");
        Assert.assertNotNull(extra);
        Assert.assertTrue(Files.isRegularFile(extra));

        Files.delete(extra);
        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);
        ShellProtocolDriverRegistry.ExternalVersion version =
                registry.installedVersions(telnet).getFirst();
        Assert.assertFalse(version.valid());
        Assert.assertTrue(version.problem(), version.problem().contains("missing=1"));
        Assert.assertTrue(registry.invalid(telnet));
    }

    /**
     * 文件还在但大小与元数据记录不一致（下载截断/被改写）同样按失效处理。
     */
    @Test
    public void damagedLibraryFileMarksDriverInvalid() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        DriverPackage telnet = this.telnet("3.13.0");
        DriverPackageInstaller.install(drivers, null, List.of(), telnet, null, new LocalFetcher());
        Path jar = DriverLibrary.path(drivers, "commons-net:commons-net:3.13.0");
        Assert.assertNotNull(jar);
        Files.writeString(jar, "truncated", StandardCharsets.UTF_8);

        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);
        ShellProtocolDriverRegistry.ExternalVersion version =
                registry.installedVersions(telnet).getFirst();
        Assert.assertFalse(version.valid());
        Assert.assertTrue(version.problem(), version.problem().contains("damaged=1"));
        Assert.assertTrue(registry.invalid(telnet));
    }

    /**
     * 元数据损坏时仍能按目录名认出驱动并标记失效，不会凭空消失。
     */
    @Test
    public void corruptMetadataMarksDriverInvalid() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        Path dir = drivers.resolve("telnet-remote-3.13.0");
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("meta.json"), "{broken", StandardCharsets.UTF_8);

        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);
        Assert.assertTrue(registry.invalid(telnet("3.13.0")));
        ShellProtocolDriverRegistry.ExternalVersion version =
                registry.installedVersions(telnet("3.13.0")).getFirst();
        Assert.assertEquals("3.13.0", version.version());
        Assert.assertFalse(version.valid());
        Assert.assertTrue(version.problem().contains("metadata"));
    }

    /**
     * 同一驱动还有一个完好版本时，另一个版本的记录损坏不把整行判成失效。
     */
    @Test
    public void validVersionKeepsDriverUsableWhenAnotherRecordIsBroken() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        DriverPackage telnet = this.telnet("3.13.0");
        telnet.setVersions(List.of("3.11.1"));
        // 两个版本各用自己版本的 jar，才能只破坏旧版本文件
        telnet.setLibraries(List.of("commons-net:commons-net:{version}"));
        DriverPackageInstaller.install(drivers, null, List.of(), telnet, "3.13.0",
                null, new LocalFetcher());
        DriverPackageInstaller.install(drivers, null, List.of(), telnet, "3.11.1",
                null, new LocalFetcher());
        // 只破坏旧版本引用的 jar
        Path oldJar = DriverLibrary.path(drivers, "commons-net:commons-net:3.11.1");
        Assert.assertNotNull(oldJar);
        Files.delete(oldJar);

        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);
        List<ShellProtocolDriverRegistry.ExternalVersion> versions =
                registry.installedVersions(telnet);
        Assert.assertEquals(2, versions.size());
        Assert.assertEquals(1, versions.stream().filter(ShellProtocolDriverRegistry.ExternalVersion::valid).count());
        Assert.assertEquals(1, versions.stream().filter(version -> !version.valid()).count());
        Assert.assertFalse(registry.invalid(telnet));
        Assert.assertEquals("3.13.0", registry.representativeVersion(telnet));
        Assert.assertEquals(DriverVersionStatus.MATCH, registry.check(telnet).status());
    }

    /**
     * 已安装版本号列表。
     *
     * @param driverPackage 协议驱动
     * @param registry      注册表
     * @return 版本号，按版本从高到低
     */
    private static List<String> installed(DriverPackage driverPackage,
                                          ShellProtocolDriverRegistry registry) {
        return registry.installedVersions(driverPackage).stream()
                .map(ShellProtocolDriverRegistry.ExternalVersion::version).toList();
    }

    /**
     * 从待接入列表里挑出绑定 zookeeper 协议的条目。
     *
     * <p>其余协议本来就只有一条声明，混在一起断言个数没有意义，这里只看同协议的多条线。</p>
     *
     * @param packages 待接入的驱动声明
     * @return 绑定 zookeeper 协议的驱动标识
     */
    private static List<String> zookeeperLines(List<DriverPackage> packages) {
        return packages.stream().filter(driverPackage -> driverPackage.binds("zookeeper"))
                .map(DriverPackage::getId).toList();
    }
}
