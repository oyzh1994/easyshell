package cn.oyzh.easyshell.qa.nosql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.valkey.ShellValkeyClient;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Valkey 协议真服务矩阵：走真实 {@link ShellValkeyClient}，覆盖连接元数据、
 * 六大数据类型 CRUD、键生命周期与 Unicode/二进制往返。
 *
 * <p>端点通过 -Dvalkey.host / -Dvalkey.user / -Dvalkey.password 覆盖；
 * 连不上时对全部场景显式记 SKIP。</p>
 *
 * @author oyzh
 *
 * @since 2026-12-13
 */
public class ValkeyProtocolMatrixTest {

    private static final String ID = "valkey";

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static final String[] SCENARIOS = {
            "conn-metadata", "string-crud", "hash-crud", "list-crud",
            "set-zset-crud", "key-lifecycle", "unicode-binary-roundtrip"
    };

    private static String host;

    private static String user;

    private static String password;

    private static boolean available;

    /**
     * 初始化测试环境
     */
    @BeforeClass
    public static void setUp() {
        host = System.getProperty("valkey.host", "127.0.0.1:16380");
        user = System.getProperty("valkey.user", "admin");
        password = System.getProperty("valkey.password", "123456");
        available = NoSqlSupport.reachable(host);
        if (!available) {
            for (String s : SCENARIOS) {
                NoSqlSupport.skipAll(ID, MATRIX, s, "Valkey 端点不可达: " + host);
            }
        }
    }

    /**
     * 输出矩阵
     */
    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render());
        assertFalse("Valkey 协议矩阵存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    private static ShellValkeyClient open() {
        Assume.assumeTrue("Valkey 端点不可达", available);
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-valkey-protocol");
        connect.setHost(host);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(5);
        connect.setReadonly(false);
        ShellValkeyClient client = new ShellValkeyClient(connect);
        client.startDatabase(0);
        return client;
    }

    /**
     * 测试连接与元数据
     */
    @Test
    public void connMetadata() throws Throwable {
        if (!available) {
            return;
        }
        ShellValkeyClient client = open();
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "conn-metadata", "连接、ping、版本、库数、info", () -> {
                assertTrue("应已连接", client.isConnected());
                NoSqlSupport.equals("PONG", client.ping(), "ping 应为 PONG");
                assertTrue("版本不应为空", client.getServerVersion() != null && !client.getServerVersion().isBlank());
                assertTrue("库数应大于 0", client.databases() > 0);
                assertTrue("info(server) 不应为空", client.info("server") != null && !client.info("server").isBlank());
            });
        } finally {
            client.close();
        }
    }

    /**
     * 测试字符串 CRUD
     */
    @Test
    public void stringCrud() throws Throwable {
        if (!available) {
            return;
        }
        ShellValkeyClient client = open();
        String key = "qa:valkey:" + UUID.randomUUID() + ":str";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "string-crud", "set/get/exists/type/ttl/expire/persist/del", () -> {
                NoSqlSupport.equals("OK", client.set(0, key, "hello"), "set 应返回 OK");
                NoSqlSupport.equals("hello", client.get(0, key), "get 应回读");
                assertTrue("exists 应为真", client.exists(0, key));
                NoSqlSupport.equals("string", client.type(0, key), "类型应为 string");
                NoSqlSupport.equals(-1L, client.ttl(0, key), "无 TTL 应为 -1");
                NoSqlSupport.equals(1L, client.expire(0, key, 100, null), "expire 应成功");
                assertTrue("TTL 应大于 0", client.ttl(0, key) > 0);
                NoSqlSupport.equals(1L, client.persist(0, key), "persist 应成功");
                NoSqlSupport.equals(-1L, client.ttl(0, key), "persist 后 TTL 应为 -1");
                NoSqlSupport.equals(1L, client.del(0, key), "del 应删除 1 个键");
                assertFalse("删除后不应存在", client.exists(0, key));
            });
        } finally {
            client.del(0, key);
            client.close();
        }
    }

    /**
     * 测试哈希 CRUD
     */
    @Test
    public void hashCrud() throws Throwable {
        if (!available) {
            return;
        }
        ShellValkeyClient client = open();
        String key = "qa:valkey:" + UUID.randomUUID() + ":hash";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "hash-crud", "hset/hget/hgetAll/hexists/hdel", () -> {
                NoSqlSupport.equals(2L, client.hset(0, key, Map.of("f1", "v1", "f2", "v2")), "hset 应写入 2 字段");
                NoSqlSupport.equals("v1", client.hget(0, key, "f1"), "hget 应回读");
                NoSqlSupport.equals(2, client.hgetAll(0, key).size(), "hgetAll 应返回 2 字段");
                assertTrue("hexists 应为真", client.hexists(0, key, "f1"));
                NoSqlSupport.equals(1L, client.hdel(0, key, "f1"), "hdel 应删除 1 字段");
                assertFalse("删除后字段不应存在", client.hexists(0, key, "f1"));
                NoSqlSupport.equals("hash", client.type(0, key), "类型应为 hash");
            });
        } finally {
            client.del(0, key);
            client.close();
        }
    }

    /**
     * 测试列表 CRUD
     */
    @Test
    public void listCrud() throws Throwable {
        if (!available) {
            return;
        }
        ShellValkeyClient client = open();
        String key = "qa:valkey:" + UUID.randomUUID() + ":list";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "list-crud", "lpush/rpush/lrange", () -> {
                client.lpush(0, key, "b", "a");
                client.rpush(0, key, "c");
                List<String> all = client.lrange(0, key);
                NoSqlSupport.equals(3, all.size(), "列表应有 3 个元素");
                NoSqlSupport.equals("a", all.getFirst(), "lrange 首元素应为 a");
                NoSqlSupport.equals("c", all.getLast(), "lrange 末元素应为 c");
                NoSqlSupport.equals("list", client.type(0, key), "类型应为 list");
            });
        } finally {
            client.del(0, key);
            client.close();
        }
    }

    /**
     * 测试集合与有序集合
     */
    @Test
    public void setZsetCrud() throws Throwable {
        if (!available) {
            return;
        }
        ShellValkeyClient client = open();
        String setKey = "qa:valkey:" + UUID.randomUUID() + ":set";
        String zKey = setKey + ":z";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "set-zset-crud", "sadd/smembers/srem 与 zadd/zrange", () -> {
                NoSqlSupport.equals(2L, client.sadd(0, setKey, "m1", "m2"), "sadd 应写入 2 成员");
                Set<String> members = client.smembers(0, setKey);
                assertTrue("smembers 应含 m1", members.contains("m1"));
                assertTrue("smembers 应含 m2", members.contains("m2"));
                NoSqlSupport.equals(1L, client.srem(0, setKey, "m1"), "srem 应删除 1 成员");
                assertFalse("删除后不应含 m1", client.smembers(0, setKey).contains("m1"));
                NoSqlSupport.equals("set", client.type(0, setKey), "集合类型应为 set");

                client.zadd(0, zKey, 1.5D, "high");
                client.zadd(0, zKey, -2D, "low");
                List<String> zr = client.zrange(0, zKey);
                NoSqlSupport.equals("low", zr.getFirst(), "zrange 应按分数升序");
                NoSqlSupport.equals("high", zr.getLast(), "zrange 末位应为 high");
                NoSqlSupport.equals("zset", client.type(0, zKey), "类型应为 zset");
            });
        } finally {
            client.del(0, setKey, zKey);
            client.close();
        }
    }

    /**
     * 测试键生命周期
     */
    @Test
    public void keyLifecycle() throws Throwable {
        if (!available) {
            return;
        }
        ShellValkeyClient client = open();
        String prefix = "qa:valkey:" + UUID.randomUUID() + ":life:";
        String key = prefix + "k";
        String renamed = prefix + "r";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "key-lifecycle", "keys/rename/dbsize/del", () -> {
                client.set(0, key, "v");
                assertTrue("keys 应回读新建键", client.keys(0, prefix + "*").contains(key));
                NoSqlSupport.equals("OK", client.rename(0, key, renamed), "rename 应成功");
                assertFalse("改名后旧键不应存在", client.exists(0, key));
                assertTrue("改名后新键应存在", client.exists(0, renamed));
                assertTrue("dbSize 应大于 0", client.dbSize(0) > 0);
                NoSqlSupport.equals(1L, client.del(0, renamed), "del 应删除 1 个键");
                assertFalse("删除后不应存在", client.exists(0, renamed));
            });
        } finally {
            client.del(0, key, renamed);
            client.close();
        }
    }

    /**
     * 测试 Unicode 与二进制往返
     */
    @Test
    public void unicodeBinaryRoundtrip() throws Throwable {
        if (!available) {
            return;
        }
        ShellValkeyClient client = open();
        String key = "qa:valkey:" + UUID.randomUUID() + ":uni";
        byte[] bkey = ("qa:valkey:" + UUID.randomUUID() + ":bin").getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] raw = new byte[]{0, 1, 2, (byte) 0xFF, (byte) 0x80, 10, 13, 9, 0};
        String text = "中文 😀 <tag>&\"'\n第二行\tTab  ";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "unicode-binary-roundtrip", "Unicode 文本与裸二进制逐字节往返", () -> {
                client.set(0, key, text);
                NoSqlSupport.equals(text, client.get(0, key), "Unicode 文本应逐字符一致");
                client.set(0, bkey, raw);
                org.junit.Assert.assertArrayEquals("二进制值应逐字节一致", raw, client.get(0, bkey));
            });
        } finally {
            client.del(0, key);
            client.close();
        }
    }
}
