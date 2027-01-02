package cn.oyzh.easyshell.resp;

import cn.oyzh.easyshell.dicedb.ShellDiceDBClient;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.exception.resp.ShellRespUnsupportedCommandException;
import cn.oyzh.easyshell.internal.ShellPrototype;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * DiceDB 真实服务协议测试。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellDiceDBProtocolTest {

    private static final String HOST = System.getProperty("dicedb.host", "127.0.0.1:16392");

    private ShellDiceDBClient connect() throws Exception {
        String[] parts = HOST.split(":");
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(parts[0], Integer.parseInt(parts[1])), 1500);
        }
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-dicedb");
        connect.setType(ShellPrototype.DICEDB);
        connect.setHost(HOST);
        connect.setUser("");
        connect.setPassword("");
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(8);
        connect.setReadonly(false);
        ShellDiceDBClient client = new ShellDiceDBClient(connect);
        client.startDatabase(0);
        return client;
    }

    @Test
    public void protocolMetadataAndConnectionInfo() throws Exception {
        try (ShellDiceDBClient client = connect()) {
            assertEquals(ShellRespProtocol.DICEDB, client.protocol());
            ShellConnect check = new ShellConnect();
            check.setType(ShellPrototype.DICEDB);
            assertTrue(check.isDiceDBType());
            assertTrue("实际版本应包含 DiceDB 版本: " + client.getActualVersion(), client.getActualVersion().contains("1.0.0"));
            assertEquals("7.2.4", client.getServerVersion());
            assertEquals(16, client.databases().intValue());
            assertEquals("master", String.valueOf(client.role().getFirst()));
            assertTrue(client.commandList().stream().anyMatch(c -> c.equalsIgnoreCase("get")));
            assertTrue(client.commandInfoView("get").containsKey("get"));
            assertTrue(client.commandInfoView().containsKey("hget"));
            assertFalse(client.commandInfoView().containsKey("json.get"));
            assertFalse(client.clientList().isEmpty());
            try {
                client.jsonSet(0, "j", "{}");
                fail("DiceDB 不支持 JSON，应被能力门控拒绝");
            } catch (ShellRespUnsupportedCommandException expected) {
                // expected
            }
        }
    }

    @Test
    public void keyValueOperations() throws Exception {
        try (ShellDiceDBClient client = connect()) {
            client.flushDB(0);
            assertEquals("OK", client.set(0, "string:utf8", "你好 DiceDB"));
            assertEquals("你好 DiceDB", client.get(0, "string:utf8"));
            assertEquals("string", client.type(0, "string:utf8"));
            assertTrue(client.exists(0, "string:utf8"));
            assertEquals(1, client.expire(0, "string:utf8", 120));
            assertTrue(client.ttl(0, "string:utf8") > 0);
            assertTrue(client.pttl(0, "string:utf8") > 0);
            assertEquals(1, client.persist(0, "string:utf8"));
            assertEquals(-1, client.ttl(0, "string:utf8"));
            assertFalse(client.setbit(0, "bits", 7, true));
            assertTrue(client.copy(0, "string:utf8", "string:copy", null, false));
            assertEquals("你好 DiceDB", client.get(0, "string:copy"));
            assertEquals("OK", client.rename(0, "string:copy", "string:renamed"));
            assertTrue(client.memoryUsage(0, "string:utf8") > 0);
            assertNotNull(client.objectEncoding(0, "string:utf8"));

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
            client.xadd(0, "stream", new ShellRespStreamEntryId("1-0"), Map.of("f", "v"));
            assertEquals(1, client.xrange(0, "stream").size());

            assertTrue(client.keys(0, "*").contains("hash"));
            assertTrue(client.scan(0, "0", null).getResult().size() > 0);
            assertEquals(client.keys(0, "*").size(), client.dbSize(0));
            assertEquals(0L, client.publish("qa:channel", "hello"));

            client.select(1);
            client.flushDB(1);
            client.set(1, "db1:key", "v1");
            assertEquals("v1", client.get(1, "db1:key"));
            assertNull(client.get(0, "db1:key"));
            client.select(0);
        }
    }
}
