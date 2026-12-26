package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverVersionCheck;
import org.junit.Assert;
import org.junit.Test;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * VNC 运行库（jfxvnc + netty）的驱动声明测试。
 *
 * <p>jfxvnc 与其独占的 netty 类库已从发行包剪掉，按 id=jfxvnc 的伪协议驱动在首次
 * 打开 VNC 连接时按需安装。这里钉住四件事：清单里这条声明完整且自带全部类库
 * （jfxvnc-net/ui + netty 全家桶）、开发态构建类路径仍能加载锚点类、入口校验能
 * 找到它、以及「未装驱动绝不放行」这条硬约束。</p>
 *
 * <p>与 pty4j 相同，VNC 页面的 FXML 直接声明 VncImageView，客户端 NO_OP 静态字段
 * 会在类加载时实例化 jfxvnc 渲染服务，发行包未装驱动时构造 tab 即抛
 * NoClassDefFoundError，这就是入口守卫必须在构造 tab 之前拦下的原因。</p>
 *
 * @author oyzh
 * @since 2026-12-22
 */
public class VNCExternalDriverDeclarationTest {

    /**
     * jfxvnc 运行库版本，与 fx-vnc/pom.xml 的 jfxvnc.version 及清单声明一致。
     */
    private static final String JFXVNC_VERSION = "2.0.0-rc10";

    /**
     * netty 版本：全工程（jfxvnc 与 etcdv3 的 jetcd/grpc 共用）统一由 pom 的 netty-bom 锁定为 4.2.16.Final。
     */
    private static final String NETTY_VERSION = "4.2.16.Final";

    /**
     * id=jfxvnc 的声明必须存在，且协议维度就是自身。
     */
    @Test
    public void vncDriverIsDeclared() {
        DriverPackage driver = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("jfxvnc");
        Assert.assertNotNull("missing jfxvnc driver declaration in drivers.json", driver);
        Assert.assertEquals("jfxvnc", driver.getId());
        Assert.assertEquals(List.of("jfxvnc"), driver.getProtocols());
        Assert.assertEquals(JFXVNC_VERSION, driver.getVersion());
        Assert.assertEquals("org.jfxvnc:jfxvnc-net:" + JFXVNC_VERSION, driver.getMaven());
        Assert.assertFalse("jfxvnc driver must declare libraries", driver.getLibraries().isEmpty());
    }

    /**
     * 清单显式列全 jfxvnc + netty 类库：install 时按这里下载，不解析传递树。
     * slf4j-api / javafx-controls 由多处共用，内置不随 jfxvnc 外置，故不在 libraries 里。
     */
    @Test
    public void vncLibrariesAreExplicit() {
        DriverPackage driver = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("jfxvnc");
        List<String> libs = driver.getLibraries();
        Assert.assertTrue(libs.contains("org.jfxvnc:jfxvnc-net:" + JFXVNC_VERSION));
        Assert.assertTrue(libs.contains("org.jfxvnc:jfxvnc-ui:" + JFXVNC_VERSION));
        // netty 4.2 起 codec 拆成 codec-base + codec-compression，jfxvnc 所需 11 个 artifact
        for (String artifact : List.of("netty-common", "netty-buffer", "netty-transport",
                "netty-codec-base", "netty-codec-compression", "netty-resolver", "netty-handler",
                "netty-transport-native-unix-common", "netty-codec-socks",
                "netty-codec-http", "netty-handler-proxy")) {
            Assert.assertTrue("missing netty library: " + artifact,
                    libs.contains("io.netty:" + artifact + ":" + NETTY_VERSION));
        }
        Assert.assertFalse("shared libs must stay built-in, not installed by jfxvnc driver",
                libs.stream().anyMatch(lib -> lib.contains("slf4j") || lib.contains("javafx")));
    }

    /**
     * 开发态构建类路径上有 jfxvnc 锚点类（fx-vnc 以 compile 传递），保证源码能编译、
     * 装完驱动 Append 前有类可用；它不构成「驱动已安装」的证据。
     */
    @Test
    public void vncAnchorIsOnBuildClasspath() {
        Assert.assertTrue("jfxvnc anchor class missing from build classpath",
                ShellProtocolDriverGuard.classpathAvailable("jfxvnc"));
    }

    /**
     * 未装 jfxvnc 驱动时，即使构建类路径里有类库，VNC 也不得放行。
     */
    @Test
    public void vncRequiresInstalledDriver() throws Exception {
        Path emptyDriversDir = Files.createTempDirectory("easyshell-jfxvnc-guard");
        try {
            ShellProtocolDriverRegistry empty = new ShellProtocolDriverRegistry(emptyDriversDir);
            Assert.assertFalse("empty driver dir must not authorize vnc",
                    ShellProtocolDriverGuard.vncInstalled(empty));
            Assert.assertTrue("test precondition: build classpath has jfxvnc classes",
                    ShellProtocolDriverGuard.classpathAvailable("jfxvnc"));
        } finally {
            Files.deleteIfExists(emptyDriversDir);
        }
    }

    /**
     * VNC 入口校验必须命中 jfxvnc 声明，返回非空结论。
     */
    @Test
    public void vncGuardResolvesJfxvncCheck() {
        DriverVersionCheck check = ShellProtocolDriverRegistry.INSTANCE.checkByProtocol("jfxvnc");
        Assert.assertNotNull("vnc guard cannot resolve jfxvnc driver", check);
        Assert.assertEquals("jfxvnc", check.driverId());
        Assert.assertTrue(check.protocols().contains("jfxvnc"));
    }

    /**
     * 共用的 ShellProxyUtil 方法签名不得出现 netty 类型（ftp/telnet/redis/数据库隧道共用它）。
     *
     * <p>netty 已外置，发行包没有它；共用工具类一旦有 netty 类型签名，JVM 加载/反射该类时
     * 就会 NoClassDefFoundError，连不使用 VNC 的连接都受影响。netty 代理构造只能放在
     * VNC 专用、门控放行后才加载的类里（实测：移除 netty 类路径后加载共用类直接失败）。</p>
     */
    @Test
    public void sharedProxyUtilHasNoNettyInSignatures() throws Exception {
        Class<?> proxyUtil = Class.forName("cn.oyzh.easyshell.util.ShellProxyUtil");
        for (Method method : proxyUtil.getDeclaredMethods()) {
            Assert.assertFalse("共用 ShellProxyUtil 方法返回类型不得为 netty: " + method.getName(),
                    method.getReturnType().getName().startsWith("io.netty."));
            for (Class<?> param : method.getParameterTypes()) {
                Assert.assertFalse("共用 ShellProxyUtil 方法参数不得为 netty: " + method.getName(),
                        param.getName().startsWith("io.netty."));
            }
        }
    }
}
