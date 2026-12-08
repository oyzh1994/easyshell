package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverPackage;
import org.junit.Assert;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * 协议驱动类库接入应用类路径的版本选择测试。
 *
 * <p>多版本并存时只能接一套 jar（同名类先命中者胜），所以这里钉住两件事：
 * 清单声明版本优先于「最高的已装版本」，以及 jar 列表按元数据的引用清单解析
 * （含老格式目录的回落）。真正加载类需要压缩启动器，不在单测范围内。</p>
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class ShellDriverClassLoadersTest {

    /**
     * 构造 Redis 协议驱动，声明两个可用版本。
     *
     * @param version 清单要求版本
     * @return 协议驱动
     */
    private DriverPackage redis(String version) {
        DriverPackage driverPackage = new DriverPackage();
        driverPackage.setId("redis");
        driverPackage.setName("Redis");
        driverPackage.setProtocols(List.of("redis"));
        driverPackage.setVersion(version);
        driverPackage.setVersions(List.of("5.1.0", "5.2.0"));
        driverPackage.setDriverClass("redis.clients.jedis.Jedis");
        return driverPackage;
    }

    /**
     * 造一个已安装版本目录，jar 落在共享类库池并写进 meta.json 的 files。
     *
     * @param drivers  驱动根目录
     * @param version  版本
     * @return 版本目录
     */
    private Path install(Path drivers, String version) throws Exception {
        Path dir = drivers.resolve("redis-remote-" + version);
        Files.createDirectories(dir);
        String relative = "lib/redis.clients/jedis/" + version + "/jedis-" + version + ".jar";
        Path jar = drivers.resolve(relative.replace('/', java.io.File.separatorChar));
        Files.createDirectories(jar.getParent());
        Files.writeString(jar, "fake:jedis:" + version, StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("meta.json"),
                "{\"id\":\"redis\",\"protocols\":[\"redis\"],\"version\":\"" + version
                        + "\",\"files\":[{\"coordinate\":\"redis.clients:jedis:" + version
                        + "\",\"path\":\"" + relative + "\"}]}",
                StandardCharsets.UTF_8);
        return dir;
    }

    @Test
    public void declaredVersionWinsOverHigherInstalled() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        this.install(drivers, "5.1.0");
        this.install(drivers, "5.2.0");
        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);

        // 清单要求 5.1.0，即使 5.2.0 更高也只接 5.1.0 那一套
        Path dir = ShellDriverClassLoaders.versionDir(registry, this.redis("5.1.0"));

        Assert.assertNotNull(dir);
        Assert.assertEquals("redis-remote-5.1.0", dir.getFileName().toString());
    }

    @Test
    public void highestVersionUsedWhenDeclaredVersionMissing() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        this.install(drivers, "5.1.0");
        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);

        // 清单要求 5.2.0 但没装，回落到唯一已装的 5.1.0
        Path dir = ShellDriverClassLoaders.versionDir(registry, this.redis("5.2.0"));

        Assert.assertNotNull(dir);
        Assert.assertEquals("redis-remote-5.1.0", dir.getFileName().toString());
    }

    @Test
    public void jarsFollowMetadataFiles() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        this.install(drivers, "5.2.0");
        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);

        List<Path> jars = ShellDriverClassLoaders.jars(registry, this.redis("5.2.0"));

        Assert.assertEquals(1, jars.size());
        Assert.assertEquals("jedis-5.2.0.jar", jars.getFirst().getFileName().toString());
        Assert.assertTrue(Files.isRegularFile(jars.getFirst()));
    }

    /**
     * 用户指定的默认版本优先于清单声明与「最高已装」。
     *
     * <p>协议类库一个 JVM 只接得一套，「装了多个」最后必须收敛成一个结论；
     * 这个结论由用户的显式选择决定，而不是版本号大小。</p>
     */
    @Test
    public void defaultVersionWinsOverDeclaredAndHighest() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        this.install(drivers, "5.1.0");
        this.install(drivers, "5.2.0");
        ShellProtocolDriverDefaults.setVersion(drivers, "redis", "5.1.0");
        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);

        // 清单要求 5.2.0 且 5.2.0 已装，默认指定了 5.1.0 就接 5.1.0
        Assert.assertEquals("5.1.0", ShellDriverClassLoaders.activeVersion(registry, this.redis("5.2.0")));
        Path dir = ShellDriverClassLoaders.versionDir(registry, this.redis("5.2.0"));
        Assert.assertNotNull(dir);
        Assert.assertEquals("redis-remote-5.1.0", dir.getFileName().toString());
    }

    /**
     * 默认版本被移除后回落到清单策略，不让整条协议因为一条记录变得不可用。
     */
    @Test
    public void missingDefaultVersionFallsBack() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        this.install(drivers, "5.1.0");
        this.install(drivers, "5.2.0");
        // 指向一个没装的版本
        ShellProtocolDriverDefaults.setVersion(drivers, "redis", "5.3.0");
        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);

        Assert.assertEquals("5.2.0", ShellDriverClassLoaders.activeVersion(registry, this.redis("5.2.0")));
    }

    /**
     * 删掉默认版本时记录一起清掉，否则记录会一直指着一个不存在的版本。
     */
    @Test
    public void removingDefaultVersionClearsRecord() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        this.install(drivers, "5.1.0");
        this.install(drivers, "5.2.0");
        ShellProtocolDriverDefaults.setVersion(drivers, "redis", "5.1.0");
        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);

        Assert.assertTrue(registry.remove(this.redis("5.1.0"), "5.1.0"));

        Assert.assertNull(ShellProtocolDriverDefaults.versionOf(drivers, "redis"));
        Assert.assertEquals("5.2.0", registry.representativeVersion(this.redis("5.2.0")));
    }

    @Test
    public void legacyDirectoryFallsBackToJarsInside() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        Path dir = drivers.resolve("redis-remote-5.2.0");
        Files.createDirectories(dir);
        // 老版本安装的目录：没有 files 清单，jar 直接放在版本目录里
        Files.writeString(dir.resolve("jedis-5.2.0.jar"), "fake:jedis", StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("pool2-2.12.0.jar"), "fake:pool2", StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("meta.json"),
                "{\"id\":\"redis\",\"protocols\":[\"redis\"],\"version\":\"5.2.0\"}",
                StandardCharsets.UTF_8);
        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);

        List<Path> jars = ShellDriverClassLoaders.jars(registry, this.redis("5.2.0"));

        Assert.assertEquals(2, jars.size());
    }

    @Test
    public void missingPackageHasNoJars() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);

        Assert.assertNull(ShellDriverClassLoaders.versionDir(registry, this.redis("5.2.0")));
        Assert.assertTrue(ShellDriverClassLoaders.jars(registry, this.redis("5.2.0")).isEmpty());
    }

    @Test
    public void selfCheckReportsMissingInstall() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);

        ShellDriverClassLoaders.DriverJarCheck check =
                ShellDriverClassLoaders.selfCheck(registry, this.redis("5.2.0"));

        Assert.assertEquals(0, check.jars());
        Assert.assertFalse(check.loadable());
        Assert.assertEquals("driver not installed", check.error());
    }

    @Test
    public void selfCheckRejectsJarWithoutAnchorClass() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        this.install(drivers, "5.2.0");
        ShellProtocolDriverRegistry registry = new ShellProtocolDriverRegistry(drivers);

        // 版本目录里的 jar 是假的（没有 redis.clients.jedis.Jedis），
        // 隔离加载器必须加载不出入口类，而不是靠构建类路径兜底蒙混过关
        ShellDriverClassLoaders.DriverJarCheck check =
                ShellDriverClassLoaders.selfCheck(registry, this.redis("5.2.0"));

        Assert.assertEquals(1, check.jars());
        Assert.assertFalse(check.loadable());
        Assert.assertNotNull(check.error());
        Assert.assertTrue(check.describe().contains("NOT self-contained"));
    }
}
