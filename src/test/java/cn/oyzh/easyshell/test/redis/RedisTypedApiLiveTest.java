package cn.oyzh.easyshell.test.redis;

import cn.oyzh.easyshell.resp.ShellRespStreamEntryId;

import cn.oyzh.easyshell.resp.ShellRespXAddParams;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.redis.ShellRedisClientV2;
import cn.oyzh.easyshell.resp.ShellRespKeyType;
import cn.oyzh.easyshell.terminal.resp.RespCommandBuilder;
import cn.oyzh.easyshell.terminal.resp.RespResponseFormatter;
import org.junit.Assume;
import org.junit.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 可选的本地 Redis 类型化 API 回归测试（{@link ShellRedisClientV2}）。
 * <p>
 * 运行方式：{@code mvn -Dtest=RedisTypedApiLiveTest -Dredis.v2.live=true -Dredis.user=xxx -Dredis.password=xxx test}
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class RedisTypedApiLiveTest {

    /**
     * 服务端是否支持某个命令（用于跳过依赖模块的断言）
     *
     * @param client 客户端
     * @param name   命令名称
     * @return 结果
     */
    private boolean supported(ShellRedisClientV2 client, String name) {
        try {
            return client.commandInfo(name).containsKey(name);
        } catch (Exception ex) {
            return false;
        }
    }

    @Test
    public void exercisesTypedCommands() throws Exception {
        Assume.assumeTrue("Enable with -Dredis.v2.live=true", Boolean.getBoolean("redis.v2.live"));
        String host = System.getProperty("redis.host", "127.0.0.1:8379");
        String user = System.getProperty("redis.user");
        String password = System.getProperty("redis.password");
        Assume.assumeTrue("Provide -Dredis.user and -Dredis.password", user != null && password != null);

        ShellConnect connect = new ShellConnect();
        connect.setName("redis-typed-live");
        connect.setHost(host);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setConnectTimeOut(3);
        connect.setExecuteTimeOut(3);
        connect.setReadonly(false);

        ShellRedisClientV2 client = new ShellRedisClientV2(connect);
        String suffix = UUID.randomUUID().toString();
        String prefix = "easyshell:typed:" + suffix + ":";
        try {
            client.startDatabase(0);
            assertTrue(client.isConnected());
            assertEquals("PONG", client.ping());
            assertTrue(client.getServerVersion() != null);
            assertTrue(client.databases() > 0);
            assertEquals("master", client.role().getFirst());
            assertNotNull(client.info("server"));
            assertNotNull(client.configGet("databases").get("databases"));
            assertNotNull(client.clientList());
            assertTrue(client.commandList().contains("get"));
            assertTrue(client.commandInfo("get").containsKey("get"));
            assertTrue(client.commandDocs("get").containsKey("get"));
            assertNotNull(client.slowlogGet(10));
            assertNotNull(client.pubsubChannels("*"));
            assertEquals(Set.of(), client.keys(0, prefix + "none:*"));

            // 字符串
            String strKey = prefix + "str";
            assertEquals("OK", client.set(0, strKey, "hello"));
            assertEquals("hello", client.get(0, strKey));
            assertTrue(client.exists(0, strKey));
            assertEquals(2, client.exists(0, strKey, strKey));
            assertEquals("string", client.type(0, strKey));
            assertEquals(-1, client.ttl(0, strKey));
            assertEquals(1, client.expire(0, strKey, 100, null));
            assertTrue(client.ttl(0, strKey) > 0);
            assertEquals(1, client.persist(0, strKey));
            assertEquals(-1, client.ttl(0, strKey));
            assertEquals(-1, client.pttl(0, strKey));
            assertEquals("raw", client.set(0, strKey.getBytes(), "raw".getBytes()) == null ? "raw"
                    : new String(client.get(0, strKey.getBytes())));
            // SETBIT 返回的是旧值，首次设置应为 false
            assertFalse(client.setbit(0, prefix + "bit", 7, true));
            assertTrue(client.setbit(0, prefix + "bit", 7, true));
            assertNotNull(client.objectEncoding(0, strKey));
            assertTrue(client.memoryUsage(0, strKey) > 0);
            assertNotNull(client.objectIdletime(0, strKey));
            assertNotNull(client.objectRefcount(0, strKey));

            // 哈希
            String hashKey = prefix + "hash";
            assertEquals(2, client.hset(0, hashKey, Map.of("f1", "v1", "f2", "v2")));
            assertEquals(1, client.hset(0, hashKey, "f3", "v3"));
            assertEquals("v1", client.hget(0, hashKey, "f1"));
            assertEquals(3, client.hgetAll(0, hashKey).size());
            assertTrue(client.hexists(0, hashKey, "f1"));
            assertEquals("OK", client.hmset(0, prefix + "hash2", Map.of("a", "1")));
            assertEquals(1, client.hdel(0, hashKey, "f3"));

            // 列表
            String listKey = prefix + "list";
            assertEquals(2, client.lpush(0, listKey, "b", "a"));
            assertEquals(3, client.rpush(0, listKey, "c"));
            assertEquals(List.of("a", "b", "c"), client.lrange(0, listKey, 0, -1));
            assertEquals(List.of("a", "b", "c"), client.lrange(0, listKey));
            assertEquals("a", client.lindex(0, listKey, 0));
            assertEquals("OK", client.lset(0, listKey, 0, "aa"));
            assertEquals("aa", client.lindex(0, listKey, 0));
            assertEquals(1, client.lrem(0, listKey, 1, "aa"));
            assertEquals(1, client.lrem(0, listKey, "b"));
            assertEquals(2, client.lpushx(0, listKey, "x"));
            assertEquals(3, client.rpushx(0, listKey, "y"));

            // 集合
            String setKey = prefix + "set";
            assertEquals(2, client.sadd(0, setKey, "m1", "m2"));
            assertTrue(client.sismember(0, setKey, "m1"));
            assertEquals(Set.of("m1", "m2"), client.smembers(0, setKey));
            assertEquals(1, client.srem(0, setKey, "m2"));

            // 有序集合
            String zsetKey = prefix + "zset";
            assertEquals(1, client.zadd(0, zsetKey, 1.5, "one"));
            assertEquals(1, client.zadd(0, zsetKey, Map.of("two", 2.5)));
            assertEquals(List.of("one", "two"), client.zrange(0, zsetKey, 0, -1));
            assertEquals(List.of("one", "two"), client.zrange(0, zsetKey));
            assertEquals(Long.valueOf(0), client.zrank(0, zsetKey, "one"));
            assertEquals(Double.valueOf(1.5), client.zscore(0, zsetKey, "one"));
            assertEquals(List.of(1.5, 2.5), client.zmscore(0, zsetKey, "one", "two"));
            assertEquals(List.of(1.5, 2.5), client.zmscore_ext(0, zsetKey, "one", "two"));
            assertEquals(1, client.zrem(0, zsetKey, "two"));

            // HyperLogLog
            String pfKey = prefix + "pf";
            assertEquals(1, client.pfadd(0, pfKey, "a", "b", "c"));
            assertEquals(3, client.pfcount(0, pfKey));

            // 地理位置
            String geoKey = prefix + "geo";
            assertEquals(1, client.geoadd(0, geoKey, 116.40, 39.90, "beijing"));
            assertEquals(1, client.geopos(0, geoKey, "beijing").size());
            assertNotNull(client.geopos(0, geoKey, "beijing").getFirst().getLongitude());

            // 流
            String streamKey = prefix + "stream";
            assertNotNull(client.xadd(0, streamKey, Map.of("k", "v"), new ShellRespXAddParams().id(ShellRespStreamEntryId.NEW_ENTRY)));
            assertNotNull(client.xadd(0, streamKey, ShellRespStreamEntryId.NEW_ENTRY, Map.of("k2", "v2")));
            assertEquals(2, client.xrange(0, streamKey).size());
            assertEquals(2, client.xrange(0, streamKey, null, null, 10).size());

            // JSON（需要 RedisJSON 模块）
            if (this.supported(client, "JSON.SET")) {
                String jsonKey = prefix + "json";
                assertEquals("OK", client.jsonSet(0, jsonKey, "{\"a\":1}"));
                assertTrue(client.jsonGet(0, jsonKey).contains("\"a\""));
            }

            // 键空间
            Set<String> keys = client.keys(0, prefix + "*");
            assertTrue(keys.contains(strKey));
            assertEquals(keys, client.allKeys(0, prefix + "*"));
            assertTrue(client.keys(0, prefix + "*", ShellRespKeyType.HASH).contains(hashKey));
            assertFalse(client.keys(0, prefix + "*", ShellRespKeyType.HASH).contains(strKey));
            assertTrue(client.dbSize(0) >= keys.size());
            assertNotNull(client.scan(0, "0", null).getResult());
            assertEquals(keys.size(), client.typeMulti(0, keys).size());
            assertTrue(client.fullKeys(prefix + "*").containsKey(0));

            // 复制/移动/重命名/删除
            String copySource = prefix + "copy-src";
            client.set(0, copySource, "1");
            assertTrue(client.copy(0, copySource, prefix + "copy-dst", null, false));
            assertTrue(client.exists(0, prefix + "copy-dst"));
            assertTrue(client.copy(0, copySource, prefix + "copy-db", 1, false));
            assertEquals(1, client.move(prefix + "copy-db", 1, 2));
            assertEquals("OK", client.rename(0, prefix + "copy-dst", prefix + "copy-renamed"));
            assertTrue(client.del(0, prefix + "copy-renamed") >= 1);
            assertEquals(1, client.del(0, List.of(copySource)));

            // 库隔离：切换到 db3 写入，再回来确认互不可见
            String dbKey = prefix + "db3";
            assertEquals("OK", client.set(3, dbKey, "in-db3"));
            assertTrue(client.exists(3, dbKey));
            assertFalse(client.exists(0, dbKey));
            try (var session = client.openCommandSession(0)) {
                Object pong = session.execute(List.of("ping"), List.of());
                assertTrue(RespResponseFormatter.format(pong, "\n").contains("PONG"));
            }

            // 清理
            assertEquals("OK", client.flushDB(0));
            assertEquals(Set.of(), client.keys(0, prefix + "*"));
        } finally {
            client.close();
        }
        assertFalse(client.isConnected());
    }

    /**
     * 空指针保护：JSON.GET 不存在的键应返回 null 而不是抛异常
     *
     * @throws Exception 异常
     */
    @Test
    public void jsonGetMissingKeyReturnsNull() throws Exception {
        Assume.assumeTrue("Enable with -Dredis.v2.live=true", Boolean.getBoolean("redis.v2.live"));
        String user = System.getProperty("redis.user");
        String password = System.getProperty("redis.password");
        Assume.assumeTrue("Provide -Dredis.user and -Dredis.password", user != null && password != null);
        ShellConnect connect = new ShellConnect();
        connect.setName("redis-json-missing");
        connect.setHost(System.getProperty("redis.host", "127.0.0.1:8379"));
        connect.setUser(user);
        connect.setPassword(password);
        connect.setConnectTimeOut(3);
        connect.setExecuteTimeOut(3);
        ShellRedisClientV2 client = new ShellRedisClientV2(connect);
        try {
            client.startDatabase(0);
            if (!this.supported(client, "JSON.SET")) {
                return;
            }
            assertNull(client.jsonGet(0, "easyshell:typed:missing:" + UUID.randomUUID()));
        } finally {
            client.close();
        }
    }
}
