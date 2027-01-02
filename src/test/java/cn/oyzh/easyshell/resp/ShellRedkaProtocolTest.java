package cn.oyzh.easyshell.resp;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.exception.resp.ShellRespUnsupportedCommandException;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.redka.ShellRedkaClient;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * Redka 真实服务协议测试。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellRedkaProtocolTest {

    private static final String HOST = System.getProperty("redka.host", "127.0.0.1:16393");

    private ShellRedkaClient connect() throws Exception {
        String[] parts = HOST.split(":");
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(parts[0], Integer.parseInt(parts[1])), 1500);
        }
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-redka");
        connect.setType(ShellPrototype.REDKA);
        connect.setHost(HOST);
        connect.setUser("");
        connect.setPassword("");
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(8);
        connect.setReadonly(false);
        ShellRedkaClient client = new ShellRedkaClient(connect);
        client.startDatabase(0);
        return client;
    }

    @Test
    public void protocolMetadataAndConnectionInfo() throws Exception {
        try (ShellRedkaClient client = connect()) {
            assertEquals(ShellRespProtocol.REDKA, client.protocol());
            ShellConnect check = new ShellConnect();
            check.setType(ShellPrototype.REDKA);
            assertTrue(check.isRedkaType());
            assertTrue("实际版本应包含 Redka 版本: " + client.getActualVersion(), client.getActualVersion().contains("1.0.1"));
            assertEquals("7.2.0", client.getServerVersion());
            assertEquals(1, client.databases().intValue());
            assertEquals("master", String.valueOf(client.role().getFirst()));
            assertTrue(client.info(null).contains("redka_version:1.0.1"));
            assertTrue(client.commandList().stream().anyMatch(c -> c.equalsIgnoreCase("get")));
            assertTrue(client.commandInfoView("get").containsKey("get"));
            assertTrue(client.commandInfoView().containsKey("hget"));
            assertFalse(client.commandInfoView().containsKey("copy"));
            try {
                client.copy(0, "a", "b", null, false);
                fail("Redka 不支持 COPY，应被能力门控拒绝");
            } catch (ShellRespUnsupportedCommandException expected) {
                // expected
            }
            try {
                client.jsonSet(0, "j", "{}");
                fail("Redka 不支持 JSON，应被能力门控拒绝");
            } catch (ShellRespUnsupportedCommandException expected) {
                // expected
            }
        }
    }

    @Test
    public void keyValueOperations() throws Exception {
        try (ShellRedkaClient client = connect()) {
            client.flushDB(0);
            assertEquals("OK", client.set(0, "string:utf8", "你好 Redka"));
            assertEquals("你好 Redka", client.get(0, "string:utf8"));
            assertEquals("string", client.type(0, "string:utf8"));
            assertTrue(client.exists(0, "string:utf8"));
            assertEquals(1, client.expire(0, "string:utf8", 120));
            assertTrue(client.ttl(0, "string:utf8") > 0);
            assertTrue(client.pttl(0, "string:utf8") > 0);
            assertEquals(1, client.persist(0, "string:utf8"));
            assertEquals(-1, client.ttl(0, "string:utf8"));
            assertEquals("OK", client.rename(0, "string:utf8", "string:renamed"));
            assertEquals("你好 Redka", client.get(0, "string:renamed"));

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

            assertTrue(client.keys(0, "*").contains("hash"));
            assertTrue(client.scan(0, "0", null).getResult().size() > 0);
            assertEquals(client.keys(0, "*").size(), client.dbSize(0));
            assertEquals(1, client.del(0, "string:renamed"));
        }
    }
}
