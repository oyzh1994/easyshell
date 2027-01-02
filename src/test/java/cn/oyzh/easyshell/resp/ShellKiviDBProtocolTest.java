package cn.oyzh.easyshell.resp;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.exception.resp.ShellRespUnsupportedCommandException;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.kividb.ShellKiviDBClient;
import cn.oyzh.easyshell.util.kividb.ShellKiviDBVersionUtil;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * KiviDB 真实服务协议测试。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKiviDBProtocolTest {

    private static final String HOST = System.getProperty("kividb.host", "127.0.0.1:16390");
    private static final String USER = System.getProperty("kividb.user", "");
    private static final String PASSWORD = System.getProperty("kividb.password", "123456");

    private ShellKiviDBClient connect() throws Exception {
        String[] parts = HOST.split(":");
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(parts[0], Integer.parseInt(parts[1])), 1500);
        }
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-kividb");
        connect.setType(ShellPrototype.KIVIDB);
        connect.setHost(HOST);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(8);
        connect.setReadonly(false);
        ShellKiviDBClient client = new ShellKiviDBClient(connect);
        client.startDatabase(0);
        return client;
    }

    @Test
    public void protocolMetadataAndConnectionInfo() throws Exception {
        try (ShellKiviDBClient client = connect()) {
            assertEquals(ShellRespProtocol.KIVIDB, client.protocol());
            assertTrue(connect().getShellConnect().isKiviDBType());
            assertTrue("实际版本应包含 KiviDB 版本", client.getActualVersion().contains("1.3.3"));
            assertEquals("8.10.0", client.getServerVersion());
            assertEquals(16, client.databases().intValue());
            assertEquals("master", String.valueOf(client.role().getFirst()));
            assertEquals("standalone", client.infoProp().getRespMode());
            List<String> commands = client.commandList();
            assertTrue(commands.stream().anyMatch(c -> c.equalsIgnoreCase("get")));
            assertTrue(client.commandInfoView("get").containsKey("get"));
            assertTrue(client.commandInfoView().containsKey("get"));
            try {
                ShellKiviDBVersionUtil.checkSupported(client.getServerVersion(), "eval");
                fail("KiviDB 默认镜像未启用 Lua，应拒绝 EVAL");
            } catch (ShellRespUnsupportedCommandException expected) {
                // expected
            }
        }
    }

    @Test
    public void keyValueOperations() throws Exception {
        try (ShellKiviDBClient client = connect()) {
            client.flushDB(0);
            assertEquals("OK", client.set(0, "string:utf8", "你好 KiviDB"));
            assertEquals("你好 KiviDB", client.get(0, "string:utf8"));
            assertEquals("string", client.type(0, "string:utf8"));
            assertTrue(client.exists(0, "string:utf8"));
            assertEquals(1, client.expire(0, "string:utf8", 120));
            assertTrue(client.ttl(0, "string:utf8") > 0);
            assertTrue(client.pttl(0, "string:utf8") > 0);
            assertEquals(1, client.persist(0, "string:utf8"));
            assertEquals(-1, client.ttl(0, "string:utf8"));
            assertFalse(client.setbit(0, "bits", 7, true));

            assertEquals(2, client.hset(0, "hash", Map.of("f1", "v1", "f2", "v2")));
            assertEquals("v1", client.hget(0, "hash", "f1"));
            assertEquals(2, client.hgetAll(0, "hash").size());
            assertEquals(1, client.hdel(0, "hash", "f1"));

            assertEquals(2, client.lpush(0, "list", "b", "a"));
            assertEquals(List.of("a", "b"), client.lrange(0, "list", 0, -1));
            assertEquals("OK", client.lset(0, "list", 0, "z"));
            assertEquals(1, client.lrem(0, "list", 1, "b"));

            assertEquals(2, client.sadd(0, "set", "a", "b"));
            assertEquals(Set.of("a", "b"), client.smembers(0, "set"));
            assertTrue(client.sismember(0, "set", "a"));
            assertEquals(1, client.srem(0, "set", "a"));

            assertEquals(2, client.zadd(0, "zset", Map.of("a", 1.5, "b", 2.5)));
            assertEquals(List.of("a", "b"), client.zrange(0, "zset"));
            assertEquals(List.of(1.5, 2.5), client.zmscore_ext(0, "zset", "a", "b"));
            assertEquals(1, client.zrem(0, "zset", "a"));

            assertEquals(1, client.pfadd(0, "hll", "a", "b"));
            assertEquals(2, client.pfcount(0, "hll"));
            assertEquals(1, client.geoadd(0, "geo", 119.3, 26.08, "fuzhou"));
            assertEquals(1, client.geopos(0, "geo", "fuzhou").size());

            assertEquals("OK", client.rename(0, "string:utf8", "string:renamed"));
            assertTrue(client.exists(0, "string:renamed"));
            assertTrue(client.copy(0, "string:renamed", "string:copy", null, false));
            assertEquals("你好 KiviDB", client.get(0, "string:copy"));

            assertTrue(client.keys(0, "*").contains("hash"));
            assertTrue(client.scan(0, "0", null).getResult().size() > 0);
            assertEquals(client.keys(0, "*").size(), client.dbSize(0));
            assertEquals(0L, client.publish("qa:channel", "hello"));
        }
    }
}
