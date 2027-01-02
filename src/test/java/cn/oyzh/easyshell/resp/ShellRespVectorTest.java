package cn.oyzh.easyshell.resp;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.resp.key.ShellRespKey;
import cn.oyzh.easyshell.resp.key.ShellRespVectorSearchResult;
import cn.oyzh.easyshell.resp.key.ShellRespVectorSetValue;
import cn.oyzh.easyshell.util.resp.ShellRespVectorUtil;
import org.junit.Assume;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * RESP 向量集合功能测试（解析、序列化与真实 Redis 8.2 向量命令）。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellRespVectorTest {

    private static final String HOST = System.getProperty("redis.vector.host", "127.0.0.1:16386");

    private static final String PASSWORD = System.getProperty("redis.vector.password", "123456");

    /**
     * 测试向量文本解析与格式化
     */
    @Test
    public void parseAndFormatVector() {
        assertArrayEquals(new float[]{1, 0.5f, -2}, ShellRespVectorUtil.parseVector("1, 0.5, -2"), 0.0001f);
        assertArrayEquals(new float[]{1, 2, 3}, ShellRespVectorUtil.parseVector("[1 2 3]"), 0.0001f);
        assertArrayEquals(new float[]{1, 2, 3}, ShellRespVectorUtil.parseVector("1\n2\n3"), 0.0001f);
        assertNull(ShellRespVectorUtil.parseVector(""));
        assertNull(ShellRespVectorUtil.parseVector("abc"));
        assertNull(ShellRespVectorUtil.parseVector("1, NaN"));
        assertEquals("1.0, 0.5, -2.0", ShellRespVectorUtil.formatVector(new float[]{1, 0.5f, -2}));
        assertEquals("1.0, 0.5", ShellRespVectorUtil.formatVector(List.of(1D, 0.5D)));
    }

    /**
     * 测试向量键序列化与反序列化
     */
    @Test
    public void serializeAndDeserializeVectorKey() {
        ShellRespKey key = new ShellRespKey();
        key.setType(ShellRespKeyType.VECTOR);
        key.setKey("vector-key");
        key.valueOfVector(3, List.of(
                new ShellRespVectorSetValue.RespVectorRow("alpha", "1, 0, 0", "{\"tag\":\"a\"}"),
                new ShellRespVectorSetValue.RespVectorRow("beta", "0, 1, 0", null)
        ));
        String serialized = ShellRespKeyUtil.serializeNode(key);
        assertNotNull(serialized);
        ShellRespKey parsed = ShellRespKeyUtil.deserializeNode(ShellRespKeyType.VECTOR, serialized);
        assertNotNull(parsed);
        assertTrue(parsed.isVectorKey());
        ShellRespVectorSetValue value = parsed.asVectorSetValue();
        assertEquals(Integer.valueOf(3), value.getDimension());
        assertEquals(2, value.getValue().size());
        assertEquals("alpha", value.getValue().get(0).getValue());
        assertEquals("1, 0, 0", value.getValue().get(0).getVector());
        assertEquals("{\"tag\":\"a\"}", value.getValue().get(0).getAttributes());
        assertEquals("beta", value.getValue().get(1).getValue());
        assertNull(value.getValue().get(1).getAttributes());
    }

    /**
     * 测试真实 Redis 8.2 向量集合能力
     */
    @Test
    public void liveRedisVectorSet() throws Exception {
        String[] hostPort = HOST.split(":");
        boolean reachable = false;
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(hostPort[0], Integer.parseInt(hostPort[1])), 1000);
            reachable = true;
        } catch (Exception ignore) {
        }
        Assume.assumeTrue("Redis 向量测试端点不可达: " + HOST, reachable);

        ShellConnect connect = new ShellConnect();
        connect.setType("redis");
        connect.setHost(HOST);
        connect.setUser("default");
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(3);
        connect.setExecuteTimeOut(5);
        connect.setReadonly(false);
        ShellJedisRespClient client = new ShellJedisRespClient(connect);
        client.startDatabase(0);
        String key = "qa:vector:" + System.nanoTime();
        try {
            assertTrue("Redis 8+ 应支持向量集合", client.supportsVectorSet());
            assertTrue("Redis 8.2+ 应支持 VISMEMBER", client.supportsVismember());

            client.del(0, key);
            assertTrue(client.vadd(0, key, new float[]{1, 0, 0}, "alpha", "{\"tag\":\"a\"}"));
            assertTrue(client.vadd(0, key, new float[]{0, 1, 0}, "beta", "{\"tag\":\"b\"}"));
            assertTrue(client.vadd(0, key, new float[]{1, 1, 0}, "gamma", null));

            assertEquals("vectorset", client.type(0, key));
            assertEquals(3, client.vcard(0, key));
            assertEquals(3, client.vdim(0, key));

            List<String> members = client.vrandmember(0, key, 10);
            assertEquals(3, members.size());
            assertTrue(members.contains("alpha"));
            assertTrue(members.contains("beta"));
            assertTrue(members.contains("gamma"));

            List<Double> alphaVector = client.vemb(0, key, "alpha");
            assertEquals(List.of(1D, 0D, 0D), alphaVector);
            assertEquals("{\"tag\":\"a\"}", client.vgetattr(0, key, "alpha"));

            assertTrue(client.vismember(0, key, "beta"));
            assertFalse(client.vismember(0, key, "missing"));

            List<ShellRespVectorSearchResult> byElement = client.vsimByElement(0, key, "alpha", 2);
            assertEquals(2, byElement.size());
            assertEquals("alpha", byElement.get(0).getMember());
            assertTrue(byElement.get(0).getScore() > 0.999);
            assertEquals("{\"tag\":\"a\"}", byElement.get(0).getAttributes());

            List<ShellRespVectorSearchResult> byVector = client.vsimByVector(0, key, new float[]{1, 1, 0}, 2);
            assertEquals(2, byVector.size());
            assertEquals("gamma", byVector.get(0).getMember());
            assertTrue(byVector.get(0).getScore() > 0.999);
            assertNull(byVector.get(0).getAttributes());

            assertTrue(client.vsetattr(0, key, "beta", ""));
            String cleared = client.vgetattr(0, key, "beta");
            assertTrue(cleared == null || cleared.isEmpty());

            // 反序列化后的向量集合应可完整加载
            ShellRespKey respKey = ShellRespKeyUtil.initKey(0, key, ShellRespKeyType.VECTOR);
            ShellRespKeyUtil.keyValue(respKey, 0, key, client);
            ShellRespVectorSetValue value = respKey.asVectorSetValue();
            assertEquals(Integer.valueOf(3), value.getDimension());
            assertEquals(3, value.getValue().size());
            for (ShellRespVectorSetValue.RespVectorRow row : value.getValue()) {
                if ("alpha".equals(row.getValue())) {
                    assertEquals("1.0, 0.0, 0.0", row.getVector());
                    assertEquals("{\"tag\":\"a\"}", row.getAttributes());
                }
            }

            try {
                client.vadd(0, key, new float[]{1, 2}, "bad", null);
                fail("维度不匹配应抛出异常");
            } catch (Exception ex) {
                assertNotNull(ex.getMessage());
                assertTrue(ex.getMessage().toLowerCase().contains("dimension"));
            }

            assertTrue(client.vrem(0, key, "alpha"));
            assertFalse(client.vismember(0, key, "alpha"));
            assertEquals(2, client.vcard(0, key));
        } finally {
            client.del(0, key);
            client.close();
        }
    }
}
