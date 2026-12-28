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
 * MQTT v3 运行库（Eclipse Paho MQTTv3 Client）的驱动声明测试。
 *
 * @author oyzh
 * @since 2026-12-27
 */
public class MqttV3ExternalDriverDeclarationTest {

    private static final String MQTTV3_VERSION = "1.2.5";

    @Test
    public void mqttv3DriverIsDeclared() {
        DriverPackage driver = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("mqttv3");
        Assert.assertNotNull("missing mqttv3 driver declaration in drivers.json", driver);
        Assert.assertEquals("mqttv3", driver.getId());
        Assert.assertEquals("MQTT v3", driver.getName());
        Assert.assertEquals(List.of("mqttv3"), driver.getProtocols());
        Assert.assertEquals("standard", driver.getTags().get(0));
        Assert.assertEquals(MQTTV3_VERSION, driver.getVersion());
        Assert.assertEquals("org.eclipse.paho:org.eclipse.paho.client.mqttv3:{version}", driver.getMaven());
        Assert.assertEquals("org.eclipse.paho.client.mqttv3.MqttAsyncClient", driver.getDriverClass());
        Assert.assertEquals(List.of("org.eclipse.paho:org.eclipse.paho.client.mqttv3:" + MQTTV3_VERSION), driver.getLibraries());
    }

    @Test
    public void mqttv3AnchorIsOnBuildClasspath() {
        Assert.assertTrue("mqttv3 anchor class missing from build classpath",
                ShellProtocolDriverGuard.classpathAvailable("mqttv3"));
    }

    @Test
    public void mqttv3ConnectTypeResolvesDriver() {
        Assert.assertEquals("mqttv3", ShellMqttProtocolVersion.V3_1_1.getDriverProtocol());
        DriverVersionCheck check = ShellProtocolDriverRegistry.INSTANCE.checkByProtocol(ShellMqttProtocolVersion.V3_1_1.getDriverProtocol());
        Assert.assertNotNull("mqttv3 guard cannot resolve mqttv3 driver", check);
        Assert.assertEquals("mqttv3", check.driverId());
        Assert.assertTrue(check.protocols().contains("mqttv3"));
    }

    @Test
    public void mqttv3RequiresInstalledDriverWhenStrict() throws Exception {
        Path emptyDriversDir = Files.createTempDirectory("easyshell-mqttv3-guard");
        String previous = System.getProperty("easyshell.driver.strict");
        try {
            ShellProtocolDriverRegistry empty = new ShellProtocolDriverRegistry(emptyDriversDir);
            Assert.assertFalse("empty driver dir must not report mqttv3 installed", empty.installed("mqttv3"));
            System.setProperty("easyshell.driver.strict", "true");
            Assert.assertTrue(ShellProtocolDriverGuard.strict());
            Assert.assertFalse("strict mode must not authorize mqttv3 without an installed driver",
                    ShellProtocolDriverGuard.isProtocolAvailable(empty, "mqttv3"));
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