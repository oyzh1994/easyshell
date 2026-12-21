package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverVersionCheck;
import org.junit.Assert;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Excel 导入导出运行库（POI）的驱动声明测试。
 *
 * <p>POI 类库已从发行包剪掉，按 id=poi 的伪协议驱动在首次导入/导出 Excel 时按需安装。
 * 这里钉住四件事：清单里这条声明完整且自带全部类库、开发态构建类路径仍能加载锚点类
 * （compile 传递，装完驱动 Append 之前编译不报错）、导入导出入口的校验能找到它、
 * 以及「未装驱动绝不放行」这条硬约束。</p>
 *
 * @author oyzh
 * @since 2026-12-21
 */
public class POIDriverDeclarationTest {

    /**
     * POI 运行库版本：与父 pom 的 poi.version 及 drivers.json 声明保持一致。
     * POI 6.0.1 依赖 xmlbeans 5.4.1（5.5.1 时为 5.3.0）。
     */
    private static final String POI_VERSION = "6.0.1";
    private static final String XMLBEANS_VERSION = "5.4.1";

    /**
     * id=poi 的声明必须存在，且协议维度就是自身。
     */
    @Test
    public void poiDriverIsDeclared() {
        DriverPackage driver = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("poi");
        Assert.assertNotNull("missing poi driver declaration in drivers.json", driver);
        Assert.assertEquals("poi", driver.getId());
        Assert.assertEquals(List.of("poi"), driver.getProtocols());
        Assert.assertEquals(POI_VERSION, driver.getVersion());
        Assert.assertEquals("org.apache.poi:poi-ooxml:" + POI_VERSION, driver.getMaven());
        Assert.assertFalse("poi driver must declare libraries", driver.getLibraries().isEmpty());
    }

    /**
     * 清单显式列全 POI 类库：install 时按这里下载，不解析传递树。
     * commons-compress/commons-codec/log4j-api/commons-math3 由 minio/okhttp 在用，
     * 内置不随 POI 外置，故不在 libraries 里。
     */
    @Test
    public void poiLibrariesAreExplicit() {
        DriverPackage driver = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("poi");
        List<String> libs = driver.getLibraries();
        Assert.assertTrue(libs.contains("org.apache.poi:poi:" + POI_VERSION));
        Assert.assertTrue(libs.contains("org.apache.poi:poi-ooxml:" + POI_VERSION));
        Assert.assertTrue(libs.contains("org.apache.poi:poi-ooxml-lite:" + POI_VERSION));
        Assert.assertTrue(libs.contains("org.apache.xmlbeans:xmlbeans:" + XMLBEANS_VERSION));
        Assert.assertTrue(libs.contains("com.github.virtuald:curvesapi:1.08"));
        Assert.assertFalse("shared libs must stay built-in, not installed by poi driver",
                libs.stream().anyMatch(lib -> lib.contains("commons-compress")
                        || lib.contains("commons-codec") || lib.contains("log4j-api")));
    }

    /**
     * 开发态构建类路径上有 POI 锚点类（fx-db 以 compile 传递），保证源码能编译、
     * 装完驱动 Append 前有类可用；它不构成「驱动已安装」的证据。
     */
    @Test
    public void poiAnchorIsOnBuildClasspath() {
        Assert.assertTrue("poi anchor class missing from build classpath",
                ShellProtocolDriverGuard.classpathAvailable("poi"));
    }

    /**
     * 未装 POI 驱动时，即使构建类路径里有 poi，导入导出也不得放行。
     */
    @Test
    public void excelRequiresInstalledDriver() throws Exception {
        Path emptyDriversDir = Files.createTempDirectory("easyshell-poi-guard");
        try {
            ShellProtocolDriverRegistry empty = new ShellProtocolDriverRegistry(emptyDriversDir);
            Assert.assertFalse("empty driver dir must not authorize excel",
                    ShellProtocolDriverGuard.poiInstalled(empty));
            Assert.assertTrue("test precondition: build classpath has poi classes",
                    ShellProtocolDriverGuard.classpathAvailable("poi"));
        } finally {
            Files.deleteIfExists(emptyDriversDir);
        }
    }

    /**
     * 导入导出入口的校验必须命中 poi 声明，返回非空结论。
     */
    @Test
    public void excelGuardResolvesPoiCheck() {
        DriverVersionCheck check = ShellProtocolDriverRegistry.INSTANCE.checkByProtocol("poi");
        Assert.assertNotNull("excel guard cannot resolve poi driver", check);
        Assert.assertEquals("poi", check.driverId());
        Assert.assertTrue(check.protocols().contains("poi"));
    }
}
