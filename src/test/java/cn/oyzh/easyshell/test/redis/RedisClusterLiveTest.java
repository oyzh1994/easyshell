package cn.oyzh.easyshell.test.redis;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.exception.redis.ShellRedisClusterOperationException;
import cn.oyzh.easyshell.redis.ShellRedisClientV2;
import cn.oyzh.easyshell.terminal.redis2.RedisCommandBuilder;
import cn.oyzh.easyshell.terminal.redis2.RedisResponseFormatter;
import org.junit.Assume;
import org.junit.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * 可选的 Redis Cluster 回归测试（{@link ShellRedisClientV2} 的 RedisClusterClient 分支）。
 * <p>
 * 运行方式：{@code mvn -Dtest=RedisClusterLiveTest -Dredis.cluster=true -Dredis.cluster.host=127.0.0.1:7001 -Dredis.password=xxx test}
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class RedisClusterLiveTest {

    @Test
    public void exercisesClusterCommands() throws Exception {
        Assume.assumeTrue("Enable with -Dredis.cluster=true", Boolean.getBoolean("redis.cluster"));
        String host = System.getProperty("redis.cluster.host", "127.0.0.1:7001");
        String password = System.getProperty("redis.cluster.password", System.getProperty("redis.password"));
        Assume.assumeTrue("Provide -Dredis.cluster.password", password != null);

        ShellConnect connect = new ShellConnect();
        connect.setName("redis-cluster-live");
        connect.setHost(host);
        connect.setPassword(password);
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(5);
        connect.setReadonly(false);

        ShellRedisClientV2 client = new ShellRedisClientV2(connect);
        String prefix = "easyshell:cluster:" + UUID.randomUUID() + ":";
        try {
            client.startDatabase(0);
            assertTrue(client.isConnected());
            assertTrue(client.isClusterMode());
            assertEquals("PONG", client.ping());
            assertNotNull(client.info("server"));
            assertEquals("master", client.role().getFirst());
            assertEquals("yes", client.configGet("cluster-enabled").get("cluster-enabled"));
            assertTrue(client.commandDocs("get").containsKey("get"));

            // 写入跨越多个槽位的键
            int count = 40;
            for (int i = 0; i < count; i++) {
                assertEquals("OK", client.set(0, prefix + i, "v" + i));
            }
            // 逐个读回，验证槽位路由
            for (int i = 0; i < count; i++) {
                assertEquals("v" + i, client.get(0, prefix + i));
            }
            // 跨节点聚合
            Set<String> keys = client.keys(0, prefix + "*");
            assertEquals(count, keys.size());
            assertEquals(count, client.dbSize(0));
            assertEquals(count, client.typeMulti(0, keys).size());
            assertEquals("string", client.type(0, prefix + "1"));

            // 各数据结构
            String hashKey = prefix + "hash";
            assertEquals(2, client.hset(0, hashKey, Map.of("a", "1", "b", "2")));
            assertEquals(2, client.hgetAll(0, hashKey).size());
            String listKey = prefix + "list";
            assertEquals(2, client.rpush(0, listKey, "x", "y"));
            assertEquals(List.of("x", "y"), client.lrange(0, listKey, 0, -1));
            String zsetKey = prefix + "zset";
            assertEquals(1, client.zadd(0, zsetKey, Map.of("m", 1.0)));
            assertEquals(List.of("m"), client.zrange(0, zsetKey));
            assertTrue(client.expire(0, hashKey, 100, null) >= 0);
            assertTrue(client.exists(0, hashKey, hashKey) >= 1);

            // 命令会话（集群走集群客户端，不做 SELECT）
            try (var session = client.openCommandSession(0)) {
                assertTrue(session.isCluster());
                Object pong = session.execute(RedisCommandBuilder.build(List.of("ping"), null, List.of()));
                assertTrue(RedisResponseFormatter.format(pong, "\n").contains("PONG"));
                Object setResult = session.execute(
                        RedisCommandBuilder.build(List.of("set", prefix + "session", "1"), null,
                                List.of(prefix + "session")));
                assertTrue(RedisResponseFormatter.format(setResult, "\n").contains("OK"));
            }
            assertEquals("1", client.get(0, prefix + "session"));

            // 集群不支持切库/移动键
            try {
                client.select(1);
                fail("cluster mode must reject SELECT");
            } catch (ShellRedisClusterOperationException ignored) {
            }
            try {
                client.move(prefix + "1", 0, 1);
                fail("cluster mode must reject MOVE");
            } catch (ShellRedisClusterOperationException ignored) {
            }
        } finally {
            try {
                // 清理所有节点
                client.flushDB(0);
            } catch (Exception ignored) {
            }
            client.close();
        }
        assertFalse(client.isConnected());
    }
}
