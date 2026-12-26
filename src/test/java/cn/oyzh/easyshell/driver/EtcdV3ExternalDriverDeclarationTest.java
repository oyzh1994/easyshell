package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverVersionCheck;
import cn.oyzh.easyshell.internal.ShellPrototype;
import org.junit.Assert;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * etcdv3 运行库（jetcd + grpc + vertx + netty）的驱动声明测试。
 *
 * <p>etcdv3 协议的官方 Java 客户端 jetcd 及其中间件已从发行包剪掉，按 id=etcdv3 的协议驱动在首次
 * 连接时按需安装。这里钉住：清单声明完整（版本、坐标、入口类）、libraries 显式列全且与
 * 全工程统一的 netty 4.2.16 一致、开发态构建类路径能加载锚点类、入口校验能解析到声明、
 * 以及驱动目录为空时不得放行连接。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class EtcdV3ExternalDriverDeclarationTest {

    /**
     * jetcd 版本，与 pom 的 etcdv3.version 及清单声明一致（Maven 中央仓库最新稳定版）。
     */
    private static final String ETCD_VERSION = "0.8.8";

    /**
     * grpc 版本，由 jetcd 0.8.8 的 BOM 传递。
     */
    private static final String GRPC_VERSION = "1.84.0";

    /**
     * vertx 版本，由 jetcd 0.8.8 的 grpc-gateway 依赖传递。
     */
    private static final String VERTX_VERSION = "4.5.32";

    /**
     * netty 版本，与 jfxvnc 统一由 pom 的 netty-bom 锁定。
     */
    private static final String NETTY_VERSION = "4.2.16.Final";

    /**
     * id=etcdv3 的声明必须存在，协议标识为自身，坐标与入口类指向 jetcd 官方客户端。
     */
    @Test
    public void etcdv3DriverIsDeclared() {
        DriverPackage driver = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("etcdv3");
        Assert.assertNotNull("missing etcdv3 driver declaration in drivers.json", driver);
        Assert.assertEquals("etcdv3", driver.getId());
        Assert.assertEquals(List.of("etcdv3"), driver.getProtocols());
        Assert.assertEquals("standard", driver.getTags().get(0));
        Assert.assertEquals(ETCD_VERSION, driver.getVersion());
        Assert.assertEquals("io.etcd:jetcd-core:{version}", driver.getMaven());
        Assert.assertEquals("io.etcd.jetcd.Client", driver.getDriverClass());
        Assert.assertEquals("pom", driver.getDependencyMode());
        Assert.assertFalse("etcdv3 driver must declare libraries", driver.getLibraries().isEmpty());
    }

    /**
     * 清单显式列全 jetcd + grpc + vertx + netty 类库：install 时按这里下载，不解析传递树。
     * slf4j-api 由应用内置共享，不随 etcdv3 外置，故不在 libraries 里。
     */
    @Test
    public void etcdv3LibrariesAreExplicit() {
        DriverPackage driver = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("etcdv3");
        List<String> libs = driver.getLibraries();
        // jetcd 四个制品
        for (String artifact : List.of("jetcd-core", "jetcd-api", "jetcd-common", "jetcd-grpc")) {
            Assert.assertTrue("missing jetcd library: " + artifact,
                    libs.contains("io.etcd:" + artifact + ":" + ETCD_VERSION));
        }
        // grpc 八个制品
        for (String artifact : List.of("grpc-api", "grpc-context", "grpc-core", "grpc-netty",
                "grpc-protobuf", "grpc-protobuf-lite", "grpc-stub", "grpc-util")) {
            Assert.assertTrue("missing grpc library: " + artifact,
                    libs.contains("io.grpc:" + artifact + ":" + GRPC_VERSION));
        }
        // vertx 两个制品
        Assert.assertTrue(libs.contains("io.vertx:vertx-core:" + VERTX_VERSION));
        Assert.assertTrue(libs.contains("io.vertx:vertx-grpc:" + VERTX_VERSION));
        // netty 4.2 全套：grpc-netty 1.84.0 依赖 netty 4.2.x（codec 已拆分为 base/compression）
        for (String artifact : List.of("netty-common", "netty-buffer", "netty-transport",
                "netty-resolver", "netty-handler", "netty-transport-native-unix-common",
                "netty-codec-base", "netty-codec-compression", "netty-codec-dns",
                "netty-codec-socks", "netty-codec-http", "netty-codec-http2",
                "netty-resolver-dns", "netty-handler-proxy")) {
            Assert.assertTrue("missing netty library: " + artifact,
                    libs.contains("io.netty:" + artifact + ":" + NETTY_VERSION));
        }
        Assert.assertTrue(libs.contains("io.netty:netty-tcnative-classes:2.0.78.Final"));
        // 其余传递依赖
        Assert.assertTrue(libs.contains("io.perfmark:perfmark-api:0.27.0"));
        Assert.assertTrue(libs.contains("com.google.api.grpc:proto-google-common-protos:2.64.1"));
        Assert.assertTrue(libs.contains("com.google.protobuf:protobuf-java:4.37.0"));
        Assert.assertTrue(libs.contains("com.google.guava:guava:33.7.2-jre"));
        Assert.assertTrue(libs.contains("dev.failsafe:failsafe:3.3.2"));
        // 共享/内置库不随 etcdv3 驱动安装
        Assert.assertFalse("shared slf4j must stay built-in",
                libs.stream().anyMatch(lib -> lib.contains("slf4j")));
        // libraries 必须全部是带明确版本的完整坐标，且不重复
        Assert.assertEquals("libraries 不应有重复坐标", libs.size(), libs.stream().distinct().count());
        for (String lib : libs) {
            String[] parts = lib.split(":");
            Assert.assertEquals("libraries 坐标必须是 groupId:artifactId:version: " + lib, 3, parts.length);
            Assert.assertFalse("libraries 坐标版本不得含占位符: " + lib, parts[2].contains("{"));
        }
    }

    /**
     * 开发态构建类路径上有 jetcd 锚点类（pom 以 compile 声明），保证源码能编译、
     * 装完驱动 Append 前有类可用；它不构成「驱动已安装」的证据。
     */
    @Test
    public void etcdv3AnchorIsOnBuildClasspath() {
        Assert.assertTrue("etcdv3 anchor class missing from build classpath",
                ShellProtocolDriverGuard.classpathAvailable("etcdv3"));
    }

    /**
     * 连接类型 EtcdV3 经协议归一后必须命中 etcdv3 驱动声明，连接前校验才能生效。
     */
    @Test
    public void etcdv3ConnectTypeResolvesDriver() {
        Assert.assertEquals("etcdv3", ShellProtocolDriverRegistry.protocolOf(ShellPrototype.ETCDV3));
        DriverVersionCheck check = ShellProtocolDriverRegistry.INSTANCE.checkByProtocol(ShellPrototype.ETCDV3);
        Assert.assertNotNull("etcdv3 guard cannot resolve etcdv3 driver", check);
        Assert.assertEquals("etcdv3", check.driverId());
        Assert.assertTrue(check.protocols().contains("etcdv3"));
    }

    /**
     * 驱动目录为空时：注册表判定未安装；严格模式下即使开发态类路径有类库也不得放行。
     */
    @Test
    public void etcdv3RequiresInstalledDriverWhenStrict() throws Exception {
        Path emptyDriversDir = Files.createTempDirectory("easyshell-etcdv3-guard");
        String previous = System.getProperty("easyshell.driver.strict");
        try {
            ShellProtocolDriverRegistry empty = new ShellProtocolDriverRegistry(emptyDriversDir);
            Assert.assertFalse("empty driver dir must not report etcdv3 installed", empty.installed("etcdv3"));
            Assert.assertTrue("test precondition: build classpath has jetcd classes",
                    ShellProtocolDriverGuard.classpathAvailable("etcdv3"));
            System.setProperty("easyshell.driver.strict", "true");
            Assert.assertTrue(ShellProtocolDriverGuard.strict());
            Assert.assertFalse("strict mode must not authorize etcdv3 without an installed driver",
                    ShellProtocolDriverGuard.isProtocolAvailable(empty, "etcdv3"));
        } finally {
            if (previous == null) {
                System.clearProperty("easyshell.driver.strict");
            } else {
                System.setProperty("easyshell.driver.strict", previous);
            }
            Files.deleteIfExists(emptyDriversDir);
        }
    }
}