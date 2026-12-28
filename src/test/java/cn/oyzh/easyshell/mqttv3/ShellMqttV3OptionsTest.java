package cn.oyzh.easyshell.mqttv3;

import cn.oyzh.easyshell.domain.ShellConnect;
import org.junit.Assert;
import org.junit.Test;

/**
 * MQTT v3 连接选项测试。
 *
 * @author oyzh
 * @since 2026-12-27
 */
public class ShellMqttV3OptionsTest {

    @Test
    public void defaultsAreStable() {
        ShellConnect connect = new ShellConnect();
        Assert.assertEquals("", ShellMqttV3Options.getClientId(connect));
        String resolved = ShellMqttV3Options.resolveClientId(connect);
        Assert.assertTrue(resolved.startsWith("easyshell-"));
        Assert.assertEquals(22, resolved.length());
        Assert.assertTrue(ShellMqttV3Options.isCleanSession(connect));
        Assert.assertEquals(60, ShellMqttV3Options.getKeepAlive(connect));
        Assert.assertFalse(ShellMqttV3Options.isAutoReconnect(connect));
        Assert.assertFalse(ShellMqttV3Options.isWillEnabled(connect));
        Assert.assertEquals("", ShellMqttV3Options.getWillTopic(connect));
        Assert.assertEquals("", ShellMqttV3Options.getWillPayload(connect));
        Assert.assertEquals(0, ShellMqttV3Options.getWillQos(connect));
        Assert.assertFalse(ShellMqttV3Options.isWillRetain(connect));
        Assert.assertEquals(ShellMqttV3Options.PROTOCOL_VERSION_3_1_1, ShellMqttV3Options.getProtocolVersion(connect));
    }

    @Test
    public void valuesRoundTrip() {
        ShellConnect connect = new ShellConnect();
        ShellMqttV3Options.setClientId(connect, "  client-a  ");
        ShellMqttV3Options.setCleanSession(connect, false);
        ShellMqttV3Options.setKeepAlive(connect, 30);
        ShellMqttV3Options.setAutoReconnect(connect, true);
        ShellMqttV3Options.setWillEnabled(connect, true);
        ShellMqttV3Options.setWillTopic(connect, "will/topic");
        ShellMqttV3Options.setWillPayload(connect, "offline");
        ShellMqttV3Options.setWillQos(connect, 2);
        ShellMqttV3Options.setWillRetain(connect, true);
        ShellMqttV3Options.setProtocolVersion(connect, ShellMqttV3Options.PROTOCOL_VERSION_3_1);

        Assert.assertEquals("client-a", ShellMqttV3Options.getClientId(connect));
        Assert.assertEquals("client-a", ShellMqttV3Options.resolveClientId(connect));
        Assert.assertFalse(ShellMqttV3Options.isCleanSession(connect));
        Assert.assertEquals(30, ShellMqttV3Options.getKeepAlive(connect));
        Assert.assertTrue(ShellMqttV3Options.isAutoReconnect(connect));
        Assert.assertTrue(ShellMqttV3Options.isWillEnabled(connect));
        Assert.assertEquals("will/topic", ShellMqttV3Options.getWillTopic(connect));
        Assert.assertEquals("offline", ShellMqttV3Options.getWillPayload(connect));
        Assert.assertEquals(2, ShellMqttV3Options.getWillQos(connect));
        Assert.assertTrue(ShellMqttV3Options.isWillRetain(connect));
        Assert.assertEquals(ShellMqttV3Options.PROTOCOL_VERSION_3_1, ShellMqttV3Options.getProtocolVersion(connect));
    }

    @Test
    public void valuesAreClamped() {
        ShellConnect connect = new ShellConnect();
        ShellMqttV3Options.setKeepAlive(connect, 1);
        Assert.assertEquals(ShellMqttV3Options.MIN_KEEP_ALIVE, ShellMqttV3Options.getKeepAlive(connect));
        ShellMqttV3Options.setKeepAlive(connect, 99999);
        Assert.assertEquals(ShellMqttV3Options.MAX_KEEP_ALIVE, ShellMqttV3Options.getKeepAlive(connect));
        ShellMqttV3Options.setWillQos(connect, -1);
        Assert.assertEquals(0, ShellMqttV3Options.getWillQos(connect));
        ShellMqttV3Options.setWillQos(connect, 5);
        Assert.assertEquals(2, ShellMqttV3Options.getWillQos(connect));
        ShellMqttV3Options.setProtocolVersion(connect, "5.0");
        Assert.assertEquals(ShellMqttV3Options.PROTOCOL_VERSION_3_1_1, ShellMqttV3Options.getProtocolVersion(connect));
    }

    @Test
    public void optionKeysDoNotCollideWithV5() {
        Assert.assertNotEquals("mqttv5ClientId", ShellMqttV3Options.EXTRA_CLIENT_ID);
        Assert.assertNotEquals("mqttClientId", ShellMqttV3Options.EXTRA_CLIENT_ID);
        Assert.assertTrue(ShellMqttV3Options.EXTRA_CLIENT_ID.startsWith("mqttv3"));
    }
}