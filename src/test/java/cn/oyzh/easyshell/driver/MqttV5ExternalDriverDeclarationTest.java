package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverVersionCheck;
import cn.oyzh.easyshell.mqtt.ShellMqttProtocolVersion;
import org.junit.Assert;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * MQTT v5 运行库（Eclipse Paho MQTTv5 Client）的驱动声明测试。
 *
 * <p>Paho MQTTv5 客户端为单 jar 自包含库，从发行包剪掉，按 id=mqttv5 的协议驱动在首次连接时
 * 按需安装。这里钉住：清单声明完整（版本、坐标、入口类、libraries 显式列全）、开发态构建
 * 类路径可加载锚点类、连接类型 Mqttv5 命中驱动声明，以及驱动目录为空时严格模式不得放行。</p>
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class MqttV5ExternalDriverDeclarationTest {

    private static final String MQTTV5_VERSION = "1.2.5";

    @Test
    public void mqttDriverIsDeclared() {
        DriverPackage driver = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("mqttv5");
        Assert.assertNotNull("missing mqttv5 driver declaration in drivers.json", driver);
        Assert.assertEquals("mqttv5", driver.getId());
        Assert.assertEquals("MQTT v5", driver.getName());
        Assert.assertEquals(List.of("mqttv5"), driver.getProtocols());
        Assert.assertEquals("standard", driver.getTags().get(0));
        Assert.assertEquals(MQTTV5_VERSION, driver.getVersion());
        Assert.assertEquals("org.eclipse.paho:org.eclipse.paho.mqttv5.client:{version}", driver.getMaven());
        Assert.assertEquals("org.eclipse.paho.mqttv5.client.MqttAsyncClient", driver.getDriverClass());
        Assert.assertEquals(List.of("org.eclipse.paho:org.eclipse.paho.mqttv5.client:" + MQTTV5_VERSION), driver.getLibraries());
    }

    @Test
    public void mqttAnchorIsOnBuildClasspath() {
        Assert.assertTrue("mqttv5 anchor class missing from build classpath",
                ShellProtocolDriverGuard.classpathAvailable("mqttv5"));
    }

    @Test
    public void mqttConnectTypeResolvesDriver() {
        Assert.assertEquals("mqttv5", ShellMqttProtocolVersion.V5.getDriverProtocol());
        DriverVersionCheck check = ShellProtocolDriverRegistry.INSTANCE.checkByProtocol(ShellMqttProtocolVersion.V5.getDriverProtocol());
        Assert.assertNotNull("mqttv5 guard cannot resolve mqttv5 driver", check);
        Assert.assertEquals("mqttv5", check.driverId());
        Assert.assertTrue(check.protocols().contains("mqttv5"));
    }

    @Test
    public void mqttRequiresInstalledDriverWhenStrict() throws Exception {
        Path emptyDriversDir = Files.createTempDirectory("easyshell-mqttv5-guard");
        String previous = System.getProperty("easyshell.driver.strict");
        try {
            ShellProtocolDriverRegistry empty = new ShellProtocolDriverRegistry(emptyDriversDir);
            Assert.assertFalse("empty driver dir must not report mqttv5 installed", empty.installed("mqttv5"));
            Assert.assertTrue("test precondition: build classpath has paho mqttv5 classes",
                    ShellProtocolDriverGuard.classpathAvailable("mqttv5"));
            System.setProperty("easyshell.driver.strict", "true");
            Assert.assertTrue(ShellProtocolDriverGuard.strict());
            Assert.assertFalse("strict mode must not authorize mqttv5 without an installed driver",
                    ShellProtocolDriverGuard.isProtocolAvailable(empty, "mqttv5"));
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