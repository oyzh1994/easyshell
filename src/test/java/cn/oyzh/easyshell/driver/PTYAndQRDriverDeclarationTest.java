package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverVersionCheck;
import org.junit.Assert;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * 本地终端（pty4j）与二维码（ZXing）运行库的驱动声明测试。
 *
 * <p>两个类库已从发行包剪掉，分别按 id=pty4j / id=zxing 的伪协议驱动按需安装。
 * 这里钉住四件事：清单里两条声明完整、锚点类仍在开发态构建类路径上（源码能编译）、
 * 入口校验能找到对应声明、以及「未装驱动绝不放行」这条硬约束。
 *
 * <p>与 POI 不同，pty4j 的类型直接出现在终端 widget 的方法签名里（PtyProcess），
 * 已实测无 pty4j 类路径时反射解析 widget 会抛 NoClassDefFoundError；
 * 这就是入口守卫必须在构造 widget 之前拦下的原因。</p>
 *
 * @author oyzh
 * @since 2026-12-21
 */
public class PTYAndQRDriverDeclarationTest {

    /**
     * id=pty4j 的声明必须存在，且协议维度就是自身。
     */
    @Test
    public void ptyDriverIsDeclared() {
        DriverPackage driver = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("pty4j");
        Assert.assertNotNull("missing pty4j driver declaration in drivers.json", driver);
        Assert.assertEquals("pty4j", driver.getId());
        Assert.assertEquals(List.of("pty4j"), driver.getProtocols());
        Assert.assertNotNull("pty4j driver must declare a version", driver.getVersion());
        Assert.assertEquals("org.jetbrains.pty4j:pty4j:0.14.0", driver.getMaven());
        Assert.assertTrue("pty4j driver must declare libraries", driver.getLibraries().isEmpty() == false);
        Assert.assertTrue(driver.getLibraries().contains("org.jetbrains.pty4j:pty4j:0.14.0"));
    }

    /**
     * id=zxing 的声明必须存在，且协议维度就是自身。
     */
    @Test
    public void qrDriverIsDeclared() {
        DriverPackage driver = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("zxing");
        Assert.assertNotNull("missing zxing driver declaration in drivers.json", driver);
        Assert.assertEquals("zxing", driver.getId());
        Assert.assertEquals(List.of("zxing"), driver.getProtocols());
        Assert.assertNotNull("zxing driver must declare a version", driver.getVersion());
        Assert.assertEquals("com.google.zxing:core:3.5.4", driver.getMaven());
        Assert.assertTrue(driver.getLibraries().contains("com.google.zxing:core:3.5.4"));
    }

    /**
     * 共享运行库不能随 pty4j 外置：kotlin/jna/slf4j 由 okhttp、fx-rdp、jediterm 在用。
     */
    @Test
    public void ptyLibrariesStaySharedBuiltIn() {
        DriverPackage driver = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("pty4j");
        List<String> libs = driver.getLibraries();
        Assert.assertFalse("shared libs must stay built-in, not installed by pty4j driver",
                libs.stream().anyMatch(lib -> lib.contains("kotlin-stdlib")
                        || lib.contains("jna") || lib.contains("slf4j")
                        || lib.contains("annotations")));
    }

    /**
     * 开发态构建类路径上有两个锚点类（pty4j 经 fx-tty 传递、zxing 直接声明），
     * 保证源码能编译、装完驱动 Append 前有类可用；它不构成「驱动已安装」的证据。
     */
    @Test
    public void anchorsAreOnBuildClasspath() {
        Assert.assertTrue("pty4j anchor class missing from build classpath",
                ShellProtocolDriverGuard.classpathAvailable("pty4j"));
        Assert.assertTrue("zxing anchor class missing from build classpath",
                ShellProtocolDriverGuard.classpathAvailable("zxing"));
    }

    /**
     * 未装驱动时，即使构建类路径里有类库，终端与二维码也不得放行。
     */
    @Test
    public void runtimeLibrariesRequireInstalledDriver() throws Exception {
        Path emptyDriversDir = Files.createTempDirectory("easyshell-runtime-guard");
        try {
            ShellProtocolDriverRegistry empty = new ShellProtocolDriverRegistry(emptyDriversDir);
            Assert.assertFalse("empty driver dir must not authorize terminal",
                    ShellProtocolDriverGuard.pty4jInstalled(empty));
            Assert.assertFalse("empty driver dir must not authorize qrcode",
                    ShellProtocolDriverGuard.zxingInstalled(empty));
            Assert.assertTrue("test precondition: build classpath has pty4j classes",
                    ShellProtocolDriverGuard.classpathAvailable("pty4j"));
            Assert.assertTrue("test precondition: build classpath has zxing classes",
                    ShellProtocolDriverGuard.classpathAvailable("zxing"));
        } finally {
            Files.deleteIfExists(emptyDriversDir);
        }
    }

    /**
     * 入口校验必须命中各自的声明，返回非空结论。
     */
    @Test
    public void guardsResolveDriverChecks() {
        DriverVersionCheck ptyCheck = ShellProtocolDriverRegistry.INSTANCE.checkByProtocol("pty4j");
        Assert.assertNotNull("terminal guard cannot resolve pty4j driver", ptyCheck);
        Assert.assertEquals("pty4j", ptyCheck.driverId());
        Assert.assertTrue(ptyCheck.protocols().contains("pty4j"));

        DriverVersionCheck qrCheck = ShellProtocolDriverRegistry.INSTANCE.checkByProtocol("zxing");
        Assert.assertNotNull("qrcode guard cannot resolve zxing driver", qrCheck);
        Assert.assertEquals("zxing", qrCheck.driverId());
        Assert.assertTrue(qrCheck.protocols().contains("zxing"));
    }
}
