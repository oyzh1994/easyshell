package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverDefinition;
import cn.oyzh.common.driver.DriverLayout;
import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverPackages;
import cn.oyzh.common.driver.DriverProtocol;
import cn.oyzh.common.driver.DriverVersionCheck;
import cn.oyzh.common.driver.DriverVersionStatus;
import cn.oyzh.common.util.StringUtil;
import org.junit.Assert;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 协议驱动清单与版本一致性测试。
 *
 * <p>清单以协议为维度：一个协议一条声明，共用同一个 jar 的协议各自声明自己
 * 需要的 {@code libraries}，由共享类库池去重。</p>
 *
 * @author oyzh
 * @since 2026-12-07
 */
public class ShellProtocolDriverTest {

    /**
     * 需要外部类库的协议必须都在清单里声明驱动，否则无法安装、也无法校验版本。
     */
    @Test
    public void everyExternalProtocolHasDriver() {
        ShellProtocolDriverRegistry registry = ShellProtocolDriverRegistry.INSTANCE;
        List<String> missing = new ArrayList<>();
        for (DriverProtocol protocol : DriverProtocol.values()) {
            // JDBC 走自己的驱动清单（drivers 段），不在这套 protocols 清单里
            if (protocol.isBundled() || protocol == DriverProtocol.JDBC) {
                continue;
            }
            if (registry.findByProtocol(protocol.id()) == null) {
                missing.add(protocol.id());
            }
        }
        Assert.assertTrue("missing driver package for protocols: " + missing, missing.isEmpty());
    }

    /**
     * 随应用实现的协议（SSH、VNC、RDP 等）不参与驱动安装与版本校验。
     */
    @Test
    public void builtinProtocolsHaveNoDriverDeclaration() {
        ShellProtocolDriverRegistry registry = ShellProtocolDriverRegistry.INSTANCE;
        // zookeeper 已改为外置驱动：3.4.14 / 3.10.0 两版由 drivers.json 声明
        for (String protocol : List.of("ssh", "sftp", "vnc", "rdp", "mosh", "x11")) {
            Assert.assertTrue(protocol, DriverProtocol.isBundled(protocol));
            Assert.assertNull(protocol, registry.findByProtocol(protocol));
        }
    }

    /**
     * Telnet、RSH、RLogin、FTP 是四个独立协议：各自一条声明，只是都声明了同一个 jar。
     */
    @Test
    public void sharedLibraryProtocolsAreDeclaredPerProtocol() {
        ShellProtocolDriverRegistry registry = ShellProtocolDriverRegistry.INSTANCE;
        Set<String> ids = new LinkedHashSet<>();
        for (String protocol : List.of("telnet", "rsh", "rlogin", "ftp")) {
            DriverPackage driverPackage = registry.findByProtocol(protocol);
            Assert.assertNotNull(protocol, driverPackage);
            // 以协议为维度：一条声明的标识就是协议本身
            Assert.assertEquals(protocol, driverPackage.getId());
            Assert.assertEquals(List.of(protocol), driverPackage.getProtocols());
            // 主制品版本改用 {version} 占位，才能跟着所选版本走
            Assert.assertTrue(protocol, driverPackage.getLibraries()
                    .contains("commons-net:commons-net:{version}"));
            ids.add(driverPackage.getId());
        }
        Assert.assertEquals(4, ids.size());
    }

    /**
     * S3 与 HTTP 各自一条声明；两者都依赖 okhttp，池里只会存一份。
     */
    @Test
    public void s3AndHttpDeclareTheirOwnLibraries() {
        ShellProtocolDriverRegistry registry = ShellProtocolDriverRegistry.INSTANCE;
        DriverPackage s3 = registry.findByProtocol("s3");
        DriverPackage http = registry.findByProtocol("http");
        Assert.assertNotNull(s3);
        Assert.assertNotNull(http);
        Assert.assertEquals("s3", s3.getId());
        Assert.assertEquals("http", http.getId());
        // s3 只服务 s3 一个协议，MinIO/COS/OSS/OBS 只是后端标签
        Assert.assertEquals(List.of("s3"), s3.getProtocols());
        Assert.assertTrue(s3.getVendors().containsAll(List.of("minio", "cos", "oss", "obs")));
        Assert.assertTrue(s3.getLibraries().contains("io.minio:minio:9.0.3"));
        // http 用的是同一份 okhttp，共享池按坐标去重后不会重复下载；另外带 Brotli 解压
        String okhttp = "com.squareup.okhttp3:okhttp-jvm:5.3.2";
        Assert.assertTrue(s3.getLibraries().contains(okhttp));
        Assert.assertTrue(http.getLibraries().contains(okhttp));
        Assert.assertTrue(http.getLibraries().contains("org.brotli:dec:0.1.2"));
        Assert.assertEquals(List.of(okhttp, "com.squareup.okio:okio-jvm:3.16.4",
                "org.brotli:dec:0.1.2"), http.getLibraries());
        // 连接类型都要归一到 s3 协议
        for (String connectType : List.of("S3", "Minio", "COS", "OSS", "OBS")) {
            Assert.assertEquals(connectType, "s3",
                    ShellProtocolDriverRegistry.protocolOf(connectType));
        }
    }

    /**
     * 清单声明的绑定版本必须与运行期实际链接的类库版本一致。
     *
     * <p>这是「升级应用后驱动版本与实际对接版本不一致要提醒」的判别依据，
     * 开发态（classes 目录）读不到版本时跳过断言。</p>
     */
    @Test
    public void declaredVersionMatchesLinkedLibrary() {
        ShellProtocolDriverRegistry registry = ShellProtocolDriverRegistry.INSTANCE;
        for (DriverPackage driverPackage : registry.drivers()) {
            // 同协议多条驱动线（zk 3.10 / 3.4）锚点类相同、类路径只能链接其中一版：
            // 只校验当前实际生效的那条，避免把未装的可选驱动线误判成过期声明。
            DriverPackage active = registry.activeDriver(driverPackage.getProtocols().getFirst());
            if (active != null && !active.getId().equalsIgnoreCase(driverPackage.getId())) {
                continue;
            }
            String linked = DriverPackages.classpathVersion(driverPackage.getAnchorClass());
            if (StringUtil.isBlank(linked)) {
                continue;
            }
            Assert.assertEquals("driver package " + driverPackage.getId() + " declares a stale version",
                    driverPackage.getVersion(), linked);
        }
    }

    /**
     * 列表只显示协议标签，未安装的驱动也有行（状态为未安装）。
     */
    @Test
    public void listShowsProtocolTagOnlyAndMarksMissingDrivers() {
        ShellProtocolDriverRegistry registry = ShellProtocolDriverRegistry.INSTANCE;
        DriverPackage s3 = registry.findByProtocol("s3");
        Assert.assertNotNull(s3);

        ShellDriverItem item = ShellDriverItem.of(s3, DriverPackages.check(s3, null),
                List.of(), null);
        // s3 族只有 s3 一个协议标签，MinIO/COS/OSS/OBS/RustFS 只是后端，不显示
        Assert.assertEquals(List.of("s3"), item.getTags());
        Assert.assertTrue(item.getVendors().contains("minio"));
        // 没装也要占一行，状态标未安装，动作是「安装」
        Assert.assertFalse(item.isInstalled());
        Assert.assertEquals(ShellDriverItem.Status.MISSING, item.getStatus());
        Assert.assertEquals("--", item.getInstalledText());
        Assert.assertEquals(s3.getVersion(), item.getRequiredText());
    }

    /**
     * 已安装多个版本时，与清单一致的版本让状态成为已安装，其余版本照常列出。
     */
    @Test
    public void multipleVersionsReportInstalledWhenOneMatches() {
        ShellProtocolDriverRegistry registry = ShellProtocolDriverRegistry.INSTANCE;
        DriverPackage redis = registry.findByProtocol("redis");
        Assert.assertNotNull(redis);
        List<String> versions = List.of(redis.getVersion(), "5.2.0");
        ShellDriverItem item = ShellDriverItem.of(redis,
                DriverPackages.check(redis, redis.getVersion()), versions, "remote");
        Assert.assertEquals(ShellDriverItem.Status.INSTALLED, item.getStatus());
        Assert.assertEquals(redis.getVersion() + ", 5.2.0", item.getInstalledText());
    }

    /**
     * 每个驱动包都能得到结论，且结论状态不为空。
     */
    @Test
    public void everyPackageProducesCheck() {
        ShellProtocolDriverRegistry registry = ShellProtocolDriverRegistry.INSTANCE;
        List<DriverVersionCheck> checks = registry.checks();
        Assert.assertEquals(registry.drivers().size(), checks.size());
        for (DriverVersionCheck check : checks) {
            Assert.assertNotNull(check);
            Assert.assertNotNull(check.driverId(), check.status());
            Assert.assertTrue(check.driverId(), StringUtil.isNotBlank(check.expected()));
            Assert.assertNotNull(check.status());
            Assert.assertFalse(check.protocols().isEmpty());
            // 三种合法形态：与清单一致、需要用户处理（装/升级）、声明 policy=none 明确不比对。
            // mongodb 属于最后一种：它的三条版本线（4.7.2 / 4.11.5 / 5.16.0）都合法，按服务端版本选，
            // 用 exact 比对会把「按需装 5.x」误报成版本偏高。
            if (check.status() != DriverVersionStatus.MATCH
                    && check.status() != DriverVersionStatus.UNCHECKED) {
                Assert.assertTrue(check.driverId(), check.status().needsAttention());
            }
        }
    }

    /**
     * 协议驱动与 JDBC 驱动共用同一套目录布局。
     */
    @Test
    public void protocolDriverSharesDriverLayout() {
        String dirName = DriverLayout.versionDirName("telnet", "remote", "3.13.0", null);
        Assert.assertEquals("telnet-remote-3.13.0", dirName);
        DriverLayout.DirName parsed = DriverLayout.parse(dirName);
        Assert.assertNotNull(parsed);
        Assert.assertEquals("telnet", parsed.identifier());
        Assert.assertEquals("3.13.0", parsed.version());
    }

    /**
     * 协议类库在构建类路径上，但发行包里不携带。
     *
     * <p>连接前校验用这个判断区分「开发态能跑」与「发行版缺驱动」：类库是 compile
     * 作用域，测试（和 IDE 直跑）的类路径上入口类可加载，所以驱动目录没记录时也不会
     * 误拦；发行包由 spring-boot excludes 剪掉这些库，加载不到才会提示安装。</p>
     */
    @Test
    public void protocolLibrariesStayOnBuildClasspath() {
        Assert.assertTrue(ShellProtocolDriverGuard.classpathAvailable("redis"));
        Assert.assertTrue(ShellProtocolDriverGuard.classpathAvailable("http"));
        Assert.assertTrue(ShellProtocolDriverGuard.classpathAvailable("telnet"));
        // 未声明的协议没有入口类，按不可用处理
        Assert.assertFalse(ShellProtocolDriverGuard.classpathAvailable("ssh"));
        Assert.assertFalse(ShellProtocolDriverGuard.classpathAvailable("not-a-protocol"));
    }

    /**
     * 严格模式关掉「构建类路径已有类库」的兜底，让开发环境也能验证缺驱动链路。
     */
    @Test
    public void strictModeIgnoresBuildClasspath() {
        String property = "easyshell.driver.strict";
        String previous = System.getProperty(property);
        try {
            System.setProperty(property, "true");
            Assert.assertTrue(ShellProtocolDriverGuard.strict());
            Assert.assertFalse(ShellProtocolDriverGuard.devFallback("redis"));
        } finally {
            if (previous == null) {
                System.clearProperty(property);
            } else {
                System.setProperty(property, previous);
            }
        }
        // 默认（非严格）下，构建类路径上有类库就算可用
        Assert.assertFalse(ShellProtocolDriverGuard.strict());
        Assert.assertTrue(ShellProtocolDriverGuard.devFallback("redis"));
    }

    /**
     * MongoDB 的 sync/core/bson 全部由驱动包提供，清单里显式声明，开发态仍在构建类路径上。
     */
    @Test
    public void mongodbLibrariesAreDeclaredInManifest() {
        DriverPackage mongodb = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("mongodb");
        Assert.assertNotNull(mongodb);
        Assert.assertTrue(mongodb.getLibraries()
                .contains("org.mongodb:mongodb-driver-sync:{version}"));
        Assert.assertTrue(mongodb.getLibraries()
                .contains("org.mongodb:mongodb-driver-core:{version}"));
        Assert.assertTrue(mongodb.getLibraries().contains("org.mongodb:bson:{version}"));
        Assert.assertTrue(mongodb.getLibraries()
                .contains("org.mongodb:bson-record-codec:{version}"));
        Assert.assertTrue(ShellProtocolDriverGuard.classpathAvailable("mongodb"));
    }

    /**
     * zk 3.10 与 3.4 是两条独立驱动线：同一协议、不同标识、不同版本，互不覆盖。
     */
    @Test
    public void zookeeperIsSplitIntoTwoDriverLines() {
        ShellProtocolDriverRegistry registry = ShellProtocolDriverRegistry.INSTANCE;
        DriverPackage latest = registry.findById("zookeeper");
        DriverPackage legacy = registry.findById("zookeeper34");
        Assert.assertNotNull(latest);
        Assert.assertNotNull(legacy);
        // 两条都绑定 zookeeper 协议，但 id 与版本不同
        Assert.assertEquals(List.of("zookeeper"), latest.getProtocols());
        Assert.assertEquals(List.of("zookeeper"), legacy.getProtocols());
        Assert.assertEquals("3.10.0", latest.getVersion());
        Assert.assertEquals(List.of("3.10.0"), latest.getVersions());
        Assert.assertEquals("3.4.14", legacy.getVersion());
        Assert.assertEquals(List.of("3.4.14"), legacy.getVersions());
        // 默认驱动线仍是 3.10：按协议找包、未安装时引导安装都落在它上面
        Assert.assertEquals("zookeeper", registry.findByProtocol("zookeeper").getId());
        Assert.assertEquals("zookeeper", registry.activeDriver("zookeeper").getId());
    }

    /**
     * commons-cli 随 zk 驱动安装：两条驱动线的 libraries 都显式声明它。
     */
    @Test
    public void zookeeperDriverDeclaresCommonsCli() {
        ShellProtocolDriverRegistry registry = ShellProtocolDriverRegistry.INSTANCE;
        String cli = "commons-cli:commons-cli:1.11.0";
        DriverPackage latest = registry.findById("zookeeper");
        DriverPackage legacy = registry.findById("zookeeper34");
        Assert.assertNotNull(latest);
        Assert.assertNotNull(legacy);
        // 3.10 需要独立的 jute 制品；3.4 的 jar 内联 jute，不需要
        Assert.assertTrue(latest.getLibraries()
                .contains("org.apache.zookeeper:zookeeper:{version}"));
        Assert.assertTrue(latest.getLibraries()
                .contains("org.apache.zookeeper:zookeeper-jute:{version}"));
        Assert.assertTrue(latest.getLibraries().contains(cli));
        Assert.assertTrue(legacy.getLibraries()
                .contains("org.apache.zookeeper:zookeeper:{version}"));
        Assert.assertTrue(legacy.getLibraries().contains(cli));
        Assert.assertFalse(legacy.getLibraries().contains("org.apache.zookeeper:zookeeper-jute:{version}"));
    }

    /**
     * 两条 zk 驱动线并存时不能串版本：只认驱动标识精确命中的版本目录。
     */
    @Test
    public void zookeeperDriverLinesDoNotCrossClaimVersions() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-zk-drivers-");
        DriverPackage legacy = new DriverPackage();
        legacy.setId("zookeeper34");
        legacy.setName("ZooKeeper 3.4.x");
        legacy.setProtocols(List.of("zookeeper"));
        legacy.setVersion("3.4.14");
        legacy.setMaven("org.apache.zookeeper:zookeeper:{version}");
        legacy.setDependencyMode(DriverDefinition.DEPENDENCY_MODE_DECLARED);
        legacy.setLibraries(List.of("org.apache.zookeeper:zookeeper:3.4.14"));
        legacy.setDriverClass("org.apache.zookeeper.ZooKeeper");
        // 3.4 的目录元数据标识是 zookeeper34，不是 zookeeper
        Path dir = drivers.resolve("zookeeper34-remote-3.4.14");
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("meta.json"),
                "{\"id\":\"zookeeper34\",\"protocols\":[\"zookeeper\"],\"version\":\"3.4.14\"}",
                StandardCharsets.UTF_8);

        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);
        DriverPackage latest = new DriverPackage();
        latest.setId("zookeeper");
        latest.setName("ZooKeeper 3.5+");
        latest.setProtocols(List.of("zookeeper"));
        latest.setVersion("3.10.0");
        latest.setMaven("org.apache.zookeeper:zookeeper:{version}");
        latest.setDependencyMode(DriverDefinition.DEPENDENCY_MODE_DECLARED);
        latest.setLibraries(List.of("org.apache.zookeeper:zookeeper:3.10.0"));
        latest.setDriverClass("org.apache.zookeeper.ZooKeeper");

        // 3.10 条目不能把 3.4 的目录认成自己的已安装版本
        Assert.assertNull(registry.installedVersion(latest));
        Assert.assertEquals(DriverVersionStatus.MISSING, registry.check(latest).status());
        // 3.4 条目按标识精确命中
        Assert.assertEquals(DriverVersionStatus.MATCH, registry.check(legacy).status());
    }
}
