package cn.oyzh.easyshell.mqtt;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mqttv3.ShellMqttV3Options;
import org.junit.Assert;
import org.junit.Test;

/**
 * MQTT 协议子版本选项测试。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ShellMqttProtocolVersionTest {

    /**
     * 验证版本与连接类型、驱动协议映射。
     */
    @Test
    public void mappings() {
        Assert.assertEquals("MQTT v5", ShellMqttProtocolVersion.V5.toString());
        Assert.assertEquals("5.0", ShellMqttProtocolVersion.V5.getCode());
        Assert.assertEquals(ShellPrototype.MQTT, ShellMqttProtocolVersion.V5.getConnectType());
        Assert.assertEquals("mqttv5", ShellMqttProtocolVersion.V5.getDriverProtocol());
        Assert.assertFalse(ShellMqttProtocolVersion.V5.isV3());
        Assert.assertNull(ShellMqttProtocolVersion.V5.getProtocolVersion());

        Assert.assertEquals("MQTT 3.1.1", ShellMqttProtocolVersion.V3_1_1.toString());
        Assert.assertEquals("3.1.1", ShellMqttProtocolVersion.V3_1_1.getCode());
        Assert.assertEquals(ShellPrototype.MQTT, ShellMqttProtocolVersion.V3_1_1.getConnectType());
        Assert.assertEquals("mqttv3", ShellMqttProtocolVersion.V3_1_1.getDriverProtocol());
        Assert.assertTrue(ShellMqttProtocolVersion.V3_1_1.isV3());
        Assert.assertEquals(ShellMqttV3Options.PROTOCOL_VERSION_3_1_1,
                ShellMqttProtocolVersion.V3_1_1.getProtocolVersion());

        Assert.assertEquals("MQTT 3.1", ShellMqttProtocolVersion.V3_1.toString());
        Assert.assertEquals("3.1", ShellMqttProtocolVersion.V3_1.getCode());
        Assert.assertEquals(ShellPrototype.MQTT, ShellMqttProtocolVersion.V3_1.getConnectType());
        Assert.assertEquals("mqttv3", ShellMqttProtocolVersion.V3_1.getDriverProtocol());
        Assert.assertTrue(ShellMqttProtocolVersion.V3_1.isV3());
        Assert.assertEquals(ShellMqttV3Options.PROTOCOL_VERSION_3_1,
                ShellMqttProtocolVersion.V3_1.getProtocolVersion());
    }

    /**
     * 验证子版本通过 extra 属性存取。
     */
    @Test
    public void extrasRoundTrip() {
        ShellConnect connect = new ShellConnect();
        Assert.assertEquals(ShellMqttProtocolVersion.V5, ShellMqttProtocolVersion.get(connect));
        Assert.assertEquals(ShellMqttProtocolVersion.V5, ShellMqttProtocolVersion.get(null));

        ShellMqttProtocolVersion.V3_1_1.storeTo(connect);
        Assert.assertEquals(ShellPrototype.MQTT, connect.getType());
        Assert.assertEquals("3.1.1", connect.getExtra(ShellMqttProtocolVersion.EXTRA_KEY));
        Assert.assertEquals(ShellMqttProtocolVersion.V3_1_1, ShellMqttProtocolVersion.get(connect));

        ShellMqttProtocolVersion.V3_1.storeTo(connect);
        Assert.assertEquals(ShellPrototype.MQTT, connect.getType());
        Assert.assertEquals("3.1", connect.getExtra(ShellMqttProtocolVersion.EXTRA_KEY));
        Assert.assertEquals(ShellMqttProtocolVersion.V3_1, ShellMqttProtocolVersion.get(connect));

        ShellMqttProtocolVersion.V5.storeTo(connect);
        Assert.assertEquals(ShellPrototype.MQTT, connect.getType());
        Assert.assertEquals("5.0", connect.getExtra(ShellMqttProtocolVersion.EXTRA_KEY));
        Assert.assertEquals(ShellMqttProtocolVersion.V5, ShellMqttProtocolVersion.get(connect));
    }

    /**
     * 验证子版本编码解析。
     */
    @Test
    public void codeResolution() {
        Assert.assertEquals(ShellMqttProtocolVersion.V5, ShellMqttProtocolVersion.of("5.0"));
        Assert.assertEquals(ShellMqttProtocolVersion.V5, ShellMqttProtocolVersion.of("5"));
        Assert.assertEquals(ShellMqttProtocolVersion.V3_1_1, ShellMqttProtocolVersion.of("3.1.1"));
        Assert.assertEquals(ShellMqttProtocolVersion.V3_1, ShellMqttProtocolVersion.of("3.1"));
        Assert.assertEquals(ShellMqttProtocolVersion.V5, ShellMqttProtocolVersion.of(null));
        Assert.assertEquals(ShellMqttProtocolVersion.V5, ShellMqttProtocolVersion.of("unknown"));
    }

    /**
     * 验证 V3 选项与公共子版本属性共用同一个 extra 键。
     */
    @Test
    public void v3OptionsShareVersionExtra() {
        ShellConnect connect = new ShellConnect();
        ShellMqttProtocolVersion.V3_1.storeTo(connect);
        Assert.assertEquals(ShellMqttV3Options.PROTOCOL_VERSION_3_1,
                ShellMqttV3Options.getProtocolVersion(connect));
        ShellMqttV3Options.setProtocolVersion(connect, ShellMqttV3Options.PROTOCOL_VERSION_3_1_1);
        Assert.assertEquals(ShellMqttProtocolVersion.V3_1_1, ShellMqttProtocolVersion.get(connect));
    }
}