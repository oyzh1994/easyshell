package cn.oyzh.easyshell.mqttv5;

import cn.oyzh.easyshell.domain.ShellConnect;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * MQTT v5 连接选项测试：默认值、范围裁剪、extras 存储与客户端ID生成。
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5OptionsTest {

    @Test
    public void defaults() {
        ShellConnect connect = new ShellConnect();
        assertEquals("", ShellMqttV5Options.getClientId(connect));
        assertTrue(ShellMqttV5Options.isCleanStart(connect));
        assertEquals(0, ShellMqttV5Options.getSessionExpiry(connect));
        assertEquals(60, ShellMqttV5Options.getKeepAlive(connect));
        assertFalse(ShellMqttV5Options.isAutoReconnect(connect));
        assertFalse(ShellMqttV5Options.isWillEnabled(connect));
        assertEquals("", ShellMqttV5Options.getWillTopic(connect));
        assertEquals("", ShellMqttV5Options.getWillPayload(connect));
        assertEquals(0, ShellMqttV5Options.getWillQos(connect));
        assertFalse(ShellMqttV5Options.isWillRetain(connect));
        assertEquals(0, ShellMqttV5Options.getWillDelay(connect));
        assertNull(connect.getExtra(ShellMqttV5Options.EXTRA_CLIENT_ID));
    }

    @Test
    public void settersUseExtras() {
        ShellConnect connect = new ShellConnect();
        ShellMqttV5Options.setClientId(connect, "  client-a  ");
        ShellMqttV5Options.setCleanStart(connect, false);
        ShellMqttV5Options.setSessionExpiry(connect, 300);
        ShellMqttV5Options.setKeepAlive(connect, 30);
        ShellMqttV5Options.setAutoReconnect(connect, true);
        ShellMqttV5Options.setWillEnabled(connect, true);
        ShellMqttV5Options.setWillTopic(connect, " will/topic ");
        ShellMqttV5Options.setWillPayload(connect, "offline");
        ShellMqttV5Options.setWillQos(connect, 2);
        ShellMqttV5Options.setWillRetain(connect, true);
        ShellMqttV5Options.setWillDelay(connect, 15);

        assertEquals("client-a", ShellMqttV5Options.getClientId(connect));
        assertEquals("client-a", connect.getExtra(ShellMqttV5Options.EXTRA_CLIENT_ID));
        assertFalse(ShellMqttV5Options.isCleanStart(connect));
        assertEquals(300, ShellMqttV5Options.getSessionExpiry(connect));
        assertEquals(30, ShellMqttV5Options.getKeepAlive(connect));
        assertTrue(ShellMqttV5Options.isAutoReconnect(connect));
        assertTrue(ShellMqttV5Options.isWillEnabled(connect));
        assertEquals("will/topic", ShellMqttV5Options.getWillTopic(connect));
        assertEquals("offline", ShellMqttV5Options.getWillPayload(connect));
        assertEquals(2, ShellMqttV5Options.getWillQos(connect));
        assertTrue(ShellMqttV5Options.isWillRetain(connect));
        assertEquals(15, ShellMqttV5Options.getWillDelay(connect));
    }

    @Test
    public void boundsAreClamped() {
        ShellConnect connect = new ShellConnect();
        ShellMqttV5Options.setSessionExpiry(connect, -5);
        assertEquals(0, ShellMqttV5Options.getSessionExpiry(connect));
        ShellMqttV5Options.setSessionExpiry(connect, Integer.MAX_VALUE);
        assertEquals(ShellMqttV5Options.MAX_SESSION_EXPIRY, ShellMqttV5Options.getSessionExpiry(connect));

        ShellMqttV5Options.setKeepAlive(connect, 1);
        assertEquals(ShellMqttV5Options.MIN_KEEP_ALIVE, ShellMqttV5Options.getKeepAlive(connect));
        ShellMqttV5Options.setKeepAlive(connect, 99999);
        assertEquals(ShellMqttV5Options.MAX_KEEP_ALIVE, ShellMqttV5Options.getKeepAlive(connect));

        ShellMqttV5Options.setWillQos(connect, -1);
        assertEquals(0, ShellMqttV5Options.getWillQos(connect));
        ShellMqttV5Options.setWillQos(connect, 5);
        assertEquals(2, ShellMqttV5Options.getWillQos(connect));

        ShellMqttV5Options.setWillDelay(connect, -1);
        assertEquals(0, ShellMqttV5Options.getWillDelay(connect));
        ShellMqttV5Options.setWillDelay(connect, 999999);
        assertEquals(ShellMqttV5Options.MAX_WILL_DELAY, ShellMqttV5Options.getWillDelay(connect));
    }

    @Test
    public void rawStringExtrasAreParsed() {
        ShellConnect connect = new ShellConnect();
        connect.putExtra(ShellMqttV5Options.EXTRA_CLEAN_START, "false");
        connect.putExtra(ShellMqttV5Options.EXTRA_AUTO_RECONNECT, "true");
        connect.putExtra(ShellMqttV5Options.EXTRA_SESSION_EXPIRY, "120");
        connect.putExtra(ShellMqttV5Options.EXTRA_KEEP_ALIVE, "45");
        connect.putExtra(ShellMqttV5Options.EXTRA_WILL_ENABLED, "true");
        connect.putExtra(ShellMqttV5Options.EXTRA_WILL_QOS, "1");
        connect.putExtra(ShellMqttV5Options.EXTRA_WILL_RETAIN, "true");
        connect.putExtra(ShellMqttV5Options.EXTRA_WILL_DELAY, "8");
        connect.putExtra(ShellMqttV5Options.EXTRA_SESSION_EXPIRY, "not-number");
        assertEquals(0, ShellMqttV5Options.getSessionExpiry(connect));
        connect.putExtra(ShellMqttV5Options.EXTRA_SESSION_EXPIRY, "120");
        assertFalse(ShellMqttV5Options.isCleanStart(connect));
        assertTrue(ShellMqttV5Options.isAutoReconnect(connect));
        assertEquals(120, ShellMqttV5Options.getSessionExpiry(connect));
        assertEquals(45, ShellMqttV5Options.getKeepAlive(connect));
        assertTrue(ShellMqttV5Options.isWillEnabled(connect));
        assertEquals(1, ShellMqttV5Options.getWillQos(connect));
        assertTrue(ShellMqttV5Options.isWillRetain(connect));
        assertEquals(8, ShellMqttV5Options.getWillDelay(connect));
    }

    @Test
    public void clientIdResolution() {
        ShellConnect connect = new ShellConnect();
        String generated = ShellMqttV5Options.resolveClientId(connect);
        assertTrue("自动生成的客户端ID应以 easyshell- 开头: " + generated, generated.startsWith("easyshell-"));
        assertEquals(10 + 12, generated.length());
        String another = ShellMqttV5Options.generateClientId();
        assertTrue(another.startsWith("easyshell-"));
        assertTrue("每次生成的客户端ID应不同", !generated.equals(another));
        ShellMqttV5Options.setClientId(connect, "my-client");
        assertEquals("my-client", ShellMqttV5Options.resolveClientId(connect));
        // null 连接不抛异常
        assertEquals("", ShellMqttV5Options.getClientId(null));
        assertTrue(ShellMqttV5Options.isCleanStart(null));
        assertEquals(60, ShellMqttV5Options.getKeepAlive(null));
        ShellMqttV5Options.setClientId(null, "x");
        ShellMqttV5Options.setKeepAlive(null, 10);
    }
}