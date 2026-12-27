package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverLayout;
import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverPackages;
import cn.oyzh.common.driver.DriverProtocol;
import cn.oyzh.common.driver.DriverVersionCheck;
import cn.oyzh.common.driver.DriverVersionPolicy;
import cn.oyzh.common.driver.DriverVersionStatus;
import cn.oyzh.common.util.StringUtil;
import org.junit.Assert;
import org.junit.Test;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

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
        // zookeeper 与 mosh 已改为外置驱动，由 drivers.json 声明
        for (String protocol : List.of("ssh", "sftp", "vnc", "rdp", "x11")) {
            Assert.assertTrue(protocol, DriverProtocol.isBundled(protocol));
            Assert.assertNull(protocol, registry.findByProtocol(protocol));
        }
    }

    /**
     * Mosh 的实现代码随应用发布，只把独占的 protobuf 类库外置为协议驱动。
     *
     * <p>锚点必须是外置 jar 里的类：若写成 org.mosh4j.*，发行包里实现代码本来就在，
     * 守卫会误判类库可用，用户永远不会被引导安装。</p>
     */
    @Test
    public void moshDeclaresProtobufRuntimeDriver() {
        Assert.assertFalse(DriverProtocol.isBundled("mosh"));
        DriverPackage mosh = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("mosh");
        Assert.assertNotNull(mosh);
        Assert.assertEquals("mosh", mosh.getId());
        Assert.assertEquals(List.of("mosh"), mosh.getProtocols());
        Assert.assertEquals("4.37.0", mosh.getVersion());
        Assert.assertEquals("com.google.protobuf.ByteString", mosh.getDriverClass());
        Assert.assertEquals(List.of("com.google.protobuf:protobuf-java:4.37.0"), mosh.getLibraries());
        // 开发态 protobuf 仍在构建类路径上，不能把本地能跑的连接拦下来
        Assert.assertTrue(ShellProtocolDriverGuard.classpathAvailable("mosh"));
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
        Assert.assertTrue(s3.getLibraries().contains("io.minio:minio:9.0.4"));
        // http 用的是同一份 okhttp，共享池按坐标去重后不会重复下载；另外带 Brotli 解压
        // minio 9.0.4 官方 POM 要 okhttp 5.5.1 / okio 3.18.1，s3 与 http 清单必须同步跟上
        String okhttp = "com.squareup.okhttp3:okhttp-jvm:5.5.1";
        Assert.assertTrue(s3.getLibraries().contains(okhttp));
        Assert.assertTrue(http.getLibraries().contains(okhttp));
        Assert.assertTrue(http.getLibraries().contains("org.brotli:dec:0.1.2"));
        Assert.assertEquals(List.of(okhttp, "com.squareup.okio:okio-jvm:3.18.1",
                "org.brotli:dec:0.1.2"), http.getLibraries());
        // 连接类型都要归一到 s3 协议
        for (String connectType : List.of("S3", "Minio", "COS", "OSS", "OBS")) {
            Assert.assertEquals(connectType, "s3",
                    ShellProtocolDriverRegistry.protocolOf(connectType));
        }
        // 历史 zk 连接的 type 可能是 ZK 也可能是 Zookeeper，两者都归一到协议 zookeeper，
        // 否则 ZK 连接查不到驱动声明、守卫放行，发行包里没有 zk 类会抛 NoClassDefFoundError
        for (String connectType : List.of("ZK", "zk", "Zookeeper", "ZOOKEEPER")) {
            Assert.assertEquals(connectType, "zookeeper",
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
        Assert.assertEquals(List.of("s3", "标准"), item.getTags());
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
            // mongodb 属于最后一种：它的三条版本线（4.7.2 / 4.11.5 / 5.17.0）都合法，按服务端版本选，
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
     * JDBC 驱动不做强制升级拦截。
     *
     * <p>同一应用连接的数据库服务器版本可能各不相同，JDBC 驱动选哪个版本由用户按服务端决定，
     * 不与应用编译期绑定。强制升级只作用于 protocols 段声明的外置协议驱动；
     * JDBC 连接类型查不到协议声明，连接前校验必须直接放行。</p>
     */
    @Test
    public void jdbcConnectionsAreNeverBlockedByProtocolGuard() {
        for (String type : List.of("Mysql", "MariaDB", "PostgreSQL", "Oracle",
                "SQLServer", "Dameng", "DB2", "H2", "SQLite")) {
            Assert.assertNull(type, ShellProtocolDriverRegistry.INSTANCE.checkByProtocol(type));
            Assert.assertTrue(type, ShellProtocolDriverGuard.verifyBeforeConnect(type, null));
        }
    }

    /**
     * 真实使用拦截的页面选择：未安装走安装页，版本不一致（偏低/偏高/无法识别）走升级页，
     * 版本一致与 policy=none 不做升级引导。
     */
    @Test
    public void mismatchStatusesOpenUpgradePage() {
        Assert.assertFalse(ShellProtocolDriverGuard.requiresUpgradePage(null));
        for (String installed : List.of("7.0.0", "9.0.0", "unknown")) {
            DriverVersionCheck check = DriverVersionCheck.of("redis", "Redis",
                    List.of("redis"), "8.1.0", installed, DriverVersionPolicy.EXACT, false);
            Assert.assertTrue(installed, check.status().needsAttention());
            Assert.assertTrue(installed, ShellProtocolDriverGuard.requiresUpgradePage(check));
            Assert.assertTrue(installed, ShellProtocolDriverGuard.needsAttention(check));
        }
        DriverVersionCheck match = DriverVersionCheck.of("redis", "Redis",
                List.of("redis"), "8.1.0", "8.1.0", DriverVersionPolicy.EXACT, false);
        Assert.assertEquals(DriverVersionStatus.MATCH, match.status());
        Assert.assertFalse(match.status().needsAttention());
        Assert.assertFalse(ShellProtocolDriverGuard.requiresUpgradePage(match));
        Assert.assertFalse(ShellProtocolDriverGuard.needsAttention(match));

        DriverVersionCheck missing = DriverVersionCheck.of("redis", "Redis",
                List.of("redis"), "8.1.0", null, DriverVersionPolicy.EXACT, false);
        Assert.assertEquals(DriverVersionStatus.MISSING, missing.status());
        // 未安装走安装页（保持「安装」），不算升级页
        Assert.assertFalse(ShellProtocolDriverGuard.requiresUpgradePage(missing));
        Assert.assertTrue(ShellProtocolDriverGuard.needsAttention(missing));

        DriverVersionCheck unchecked = DriverVersionCheck.of("mongodb", "MongoDB",
                List.of("mongodb"), "4.11.5", "5.17.0", DriverVersionPolicy.NONE, false);
        Assert.assertEquals(DriverVersionStatus.UNCHECKED, unchecked.status());
        Assert.assertFalse(ShellProtocolDriverGuard.requiresUpgradePage(unchecked));
        Assert.assertFalse(ShellProtocolDriverGuard.needsAttention(unchecked));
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
     * zk 3.10 与 3.4 是同一条驱动线的两个版本，不是两条驱动线。
     *
     * <p>类加载器本来就只接得下一套 {@code org.apache.zookeeper} 类，拆成两条声明除了让
     * 「设为默认」跨线判重之外没有收益；两个版本并列在同一条声明里，由「设为默认」二选一。</p>
     */
    @Test
    public void zookeeperDeclaresTwoVersionsInOneLine() {
        ShellProtocolDriverRegistry registry = ShellProtocolDriverRegistry.INSTANCE;
        DriverPackage zookeeper = registry.findById("zookeeper");
        Assert.assertNotNull(zookeeper);
        Assert.assertNull("3.4 已合并进 zookeeper", registry.findById("zookeeper34"));
        Assert.assertEquals(List.of("zookeeper"), zookeeper.getProtocols());
        // 推荐版本仍是 3.10：未安装时引导安装落在它上面
        Assert.assertEquals("3.10.0", zookeeper.getVersion());
        Assert.assertEquals(List.of("3.10.0", "3.4.14"), zookeeper.declaredVersions());
        Assert.assertEquals("zookeeper", registry.findByProtocol("zookeeper").getId());
        Assert.assertEquals("zookeeper", registry.activeDriver("zookeeper").getId());
        // 每个版本声明自己能连的服务端：3.10 只认 3.5+，3.4 认 3.5 以下（含更早的 3.3 / 3.2）。
        // 驱动类同名、能连的服务端却不同，范围是唯一能说明这件事的地方
        Assert.assertEquals("3.5+", zookeeper.target("3.10.0").serverRange());
        Assert.assertEquals("<3.5", zookeeper.target("3.4.14").serverRange());
    }

    /**
     * 工具箱入口可用性判断：未装驱动时非严格模式允许构建类路径兜底，严格模式下不可用；
     * 类路径上本就没有入口类的协议始终不可用。
     */
    @Test
    public void protocolAvailabilityReflectsDriverAndClasspath() throws Exception {
        Path dir = Files.createTempDirectory("easyshell-driver-avail-");
        try {
            ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(dir);
            Assert.assertTrue(ShellProtocolDriverGuard.isProtocolAvailable(registry, "zookeeper"));
            Assert.assertTrue(ShellProtocolDriverGuard.isProtocolAvailable(registry, "telnet"));
            Assert.assertTrue(ShellProtocolDriverGuard.isProtocolAvailable(registry, "ipmi"));
            Assert.assertFalse(ShellProtocolDriverGuard.isProtocolAvailable(registry, "ssh"));
            String property = "easyshell.driver.strict";
            String previous = System.getProperty(property);
            try {
                System.setProperty(property, "true");
                Assert.assertFalse(ShellProtocolDriverGuard.isProtocolAvailable(registry, "zookeeper"));
                Assert.assertFalse(ShellProtocolDriverGuard.isProtocolAvailable(registry, "telnet"));
                Assert.assertFalse(ShellProtocolDriverGuard.isProtocolAvailable(registry, "ipmi"));
                Assert.assertFalse(ShellProtocolDriverGuard.isProtocolAvailable(registry, "zk"));
            } finally {
                if (previous == null) {
                    System.clearProperty(property);
                } else {
                    System.setProperty(property, previous);
                }
            }
        } finally {
            Files.deleteIfExists(dir);
        }
    }

    /**
     * 「已安装但本进程不可加载」告警判定：入口类不在应用类路径但驱动 jar 可加载入口类时
     * 不应告警（IPMI 模块隔离场景）；jar 缺失或入口类加载不到才需要告警。
     *
     * @throws Exception 异常
     */
    @Test
    public void unloadableWarningSkipsDriverJarsThatCanLoadEntryClass() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-driver-warn-");
        try {
            JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
            Assert.assertNotNull("需要 JDK 编译器生成测试驱动类", compiler);
            Path source = drivers.resolve("src/cn/oyzh/probe/ProbeDriver.java");
            Files.createDirectories(source.getParent());
            Files.writeString(source, "package cn.oyzh.probe;\npublic class ProbeDriver {}\n",
                    StandardCharsets.UTF_8);
            Path classes = drivers.resolve("classes");
            Files.createDirectories(classes);
            int exit = compiler.run(null, null, null, "-d", classes.toString(), source.toString());
            Assert.assertEquals("测试驱动类应编译成功", 0, exit);
            // 驱动 jar 放在临时驱动目录的共享类库池中，不进入应用类路径
            Path jar = drivers.resolve("lib/probe-driver-1.0.0.jar");
            Files.createDirectories(jar.getParent());
            try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(jar))) {
                zip.putNextEntry(new ZipEntry("cn/oyzh/probe/ProbeDriver.class"));
                zip.write(Files.readAllBytes(classes.resolve("cn/oyzh/probe/ProbeDriver.class")));
                zip.closeEntry();
            }
            Path versionDir = drivers.resolve("probe-remote-1.0.0");
            Files.createDirectories(versionDir);
            Files.writeString(versionDir.resolve("meta.json"),
                    "{\"id\":\"probe\",\"protocols\":[\"probe\"],\"version\":\"1.0.0\",\"files\":["
                            + "{\"coordinate\":\"probe:probe:1.0.0\",\"path\":\"lib/probe-driver-1.0.0.jar\"}]}",
                    StandardCharsets.UTF_8);
            ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);

            DriverPackage probe = new DriverPackage();
            probe.setId("probe");
            probe.setProtocols(List.of("probe"));
            probe.setVersion("1.0.0");
            probe.setDriverClass("cn.oyzh.probe.ProbeDriver");
            Assert.assertFalse("探针类不应在应用类路径上", ShellProtocolDriverGuard.classpathAvailable(probe));
            Assert.assertTrue("驱动 jar 应能加载入口类",
                    ShellProtocolDriverGuard.driverJarsLoadable(registry, probe));
            Assert.assertFalse("入口类不在应用类路径但驱动 jar 可加载时不应告警",
                    ShellProtocolDriverGuard.shouldWarnUnloadable(registry, probe));

            DriverPackage broken = new DriverPackage();
            broken.setId("probe");
            broken.setProtocols(List.of("probe"));
            broken.setVersion("1.0.0");
            broken.setDriverClass("cn.oyzh.probe.MissingDriver");
            Assert.assertTrue("驱动 jar 加载不到入口类时应告警",
                    ShellProtocolDriverGuard.shouldWarnUnloadable(registry, broken));
            Assert.assertTrue("空驱动应告警",
                    ShellProtocolDriverGuard.shouldWarnUnloadable(registry, null));

            // IPMI：入口类在应用类路径时不应告警
            DriverPackage ipmi = registry.findByProtocol("ipmi");
            Assert.assertNotNull(ipmi);
            Assert.assertFalse("IPMI 不应被误报不可加载",
                    ShellProtocolDriverGuard.shouldWarnUnloadable(registry, ipmi));
        } finally {
            deleteRecursively(drivers);
        }
    }

    /**
     * 递归删除临时目录
     *
     * @param root 根目录
     * @throws IOException 异常
     */
    private static void deleteRecursively(Path root) throws IOException {
        try (Stream<Path> stream = Files.walk(root)) {
            for (Path path : stream.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        }
    }

    /**
     * jute 只在 3.10 上需要独立制品；3.4 内联，所以按版本覆盖类库清单。
     */
    @Test
    public void zookeeperLibrariesDifferPerVersion() {
        ShellProtocolDriverRegistry registry = ShellProtocolDriverRegistry.INSTANCE;
        String cli = "commons-cli:commons-cli:1.11.0";
        String jute = "org.apache.zookeeper:zookeeper-jute:{version}";
        DriverPackage zookeeper = registry.findById("zookeeper");
        Assert.assertNotNull(zookeeper);
        // 3.10：主制品 + 独立 jute + CLI
        Assert.assertTrue(zookeeper.librariesFor("3.10.0")
                .contains("org.apache.zookeeper:zookeeper:{version}"));
        Assert.assertTrue(zookeeper.librariesFor("3.10.0").contains(jute));
        Assert.assertTrue(zookeeper.librariesFor("3.10.0").contains(cli));
        // 3.4：jar 内联 jute，去仓库找 zookeeper-jute:3.4.14 会 404
        Assert.assertTrue(zookeeper.librariesFor("3.4.14")
                .contains("org.apache.zookeeper:zookeeper:{version}"));
        Assert.assertTrue(zookeeper.librariesFor("3.4.14").contains(cli));
        Assert.assertFalse(zookeeper.librariesFor("3.4.14").contains(jute));
        // 未声明的版本回落到驱动级清单
        Assert.assertEquals(zookeeper.getLibraries(), zookeeper.librariesFor("9.9.9"));
    }
}
