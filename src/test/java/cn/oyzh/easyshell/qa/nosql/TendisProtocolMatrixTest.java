package cn.oyzh.easyshell.qa.nosql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.tendis.ShellTendisClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.util.tendis.ShellTendisVersionUtil;
import cn.oyzh.easyshell.query.tendis.ShellTendisQueryParam;
import cn.oyzh.easyshell.query.tendis.ShellTendisQueryResult;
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
 * Tendis 协议真服务矩阵：走真实 {@link ShellTendisClient}，覆盖连接元数据、
 * 六大数据类型 CRUD、键生命周期、Unicode/二进制往返、发布订阅与脚本。
 *
 * <p>端点通过 -Dtendis.host / -Dtendis.user / -Dtendis.password 覆盖；
 * 连不上时对全部场景显式记 SKIP，绝不静默跳过。</p>
 *
 * @author oyzh
 *
 * @since 2027-01-01
 */
public class TendisProtocolMatrixTest {

    private static final String ID = "tendis";

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static final String[] SCENARIOS = {
            "conn-metadata", "string-crud", "hash-crud", "list-crud",
            "set-zset-crud", "key-lifecycle", "unicode-binary-roundtrip",
            "pubsub-script", "tendis-compat"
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
        host = System.getProperty("tendis.host", "127.0.0.1:16381");
        user = System.getProperty("tendis.user", "");
        password = System.getProperty("tendis.password", "123456");
        available = NoSqlSupport.reachable(host);
        if (!available) {
            for (String s : SCENARIOS) {
                NoSqlSupport.skipAll(ID, MATRIX, s, "Tendis 端点不可达: " + host);
            }
        }
    }

    /**
     * 输出矩阵
     */
    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render());
        assertFalse("Tendis 协议矩阵存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    private static ShellTendisClient open() {
        Assume.assumeTrue("Tendis 端点不可达", available);
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-tendis-protocol");
        connect.setType(ShellPrototype.TENDIS);
        connect.setHost(host);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(5);
        connect.setReadonly(false);
        ShellTendisClient client = new ShellTendisClient(connect);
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
        ShellTendisClient client = open();
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "conn-metadata", "连接、ping、版本、库数、info、role", () -> {
                assertTrue("应已连接", client.isConnected());
                NoSqlSupport.equals("PONG", client.ping(), "ping 应为 PONG");
                assertTrue("版本不应为空", client.getServerVersion() != null && !client.getServerVersion().isBlank());
                assertTrue("库数应大于 0", client.databases() > 0);
                assertTrue("info(server) 不应为空", client.info("server") != null && !client.info("server").isBlank());
                assertTrue("role 应返回主/从信息", client.role() != null && !client.role().isEmpty());
                assertTrue("命令列表应含 get", client.commandList().contains("get"));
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
        ShellTendisClient client = open();
        String key = "qa:tendis:" + UUID.randomUUID() + ":str";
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
        ShellTendisClient client = open();
        String key = "qa:tendis:" + UUID.randomUUID() + ":hash";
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
        ShellTendisClient client = open();
        String key = "qa:tendis:" + UUID.randomUUID() + ":list";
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
        ShellTendisClient client = open();
        String setKey = "qa:tendis:" + UUID.randomUUID() + ":set";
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
        ShellTendisClient client = open();
        String prefix = "qa:tendis:" + UUID.randomUUID() + ":life:";
        String key = prefix + "k";
        String renamed = prefix + "r";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "key-lifecycle", "keys/rename/move/dbSize/del", () -> {
                client.set(0, key, "v");
                assertTrue("keys 应回读新建键", client.keys(0, prefix + "*").contains(key));
                NoSqlSupport.equals("OK", client.rename(0, key, renamed), "rename 应成功");
                assertFalse("改名后旧键不应存在", client.exists(0, key));
                assertTrue("改名后新键应存在", client.exists(0, renamed));
                // Tendis 不支持 MOVE，按协议能力明确拒绝（不发送到服务端）
                boolean moveRejected = false;
                try {
                    client.move(renamed, 0, 1);
                } catch (Exception ex) {
                    moveRejected = true;
                }
                assertTrue("Tendis 应拒绝 MOVE", moveRejected);
                assertTrue("拒绝 MOVE 后源键仍存在", client.exists(0, renamed));
                assertTrue("dbSize 应大于 0", client.dbSize(0) > 0);
                // 独立数据库隔离：db1 写入不出现在 db0
                String db1Key = prefix + "db1";
                client.set(1, db1Key, "v1");
                assertTrue("db1 应可写入", client.exists(1, db1Key));
                assertFalse("db1 键不应出现在 db0", client.exists(0, db1Key));
                client.del(1, db1Key);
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
        ShellTendisClient client = open();
        String key = "qa:tendis:" + UUID.randomUUID() + ":uni";
        byte[] bkey = ("qa:tendis:" + UUID.randomUUID() + ":bin").getBytes(java.nio.charset.StandardCharsets.UTF_8);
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

    /**
     * 测试发布订阅与脚本
     */
    @Test
    public void pubsubScript() throws Throwable {
        if (!available) {
            return;
        }
        ShellTendisClient client = open();
        String key = "qa:tendis:" + UUID.randomUUID() + ":eval";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "pubsub-script", "publish 返回订阅数、命令元数据解析", () -> {
                long receivers = client.publish("qa:chan:" + UUID.randomUUID(), "hello");
                assertTrue("publish 应返回非负订阅数", receivers >= 0);
                assertTrue("commandInfo 应返回 get 元数据", client.commandInfo("get").containsKey("get"));
                assertTrue("commandGetKeys 应解析出键", client.commandGetKeys("GET", key).contains(key));
            });
        } finally {
            client.del(0, key);
            client.close();
        }
    }

    /**
     * 测试 Tendis 兼容特性：带后缀版本解析、INFO 解析、ROLE 回退、无 MEMORY 容错、命令元数据、EVAL
     */
    @Test
    public void tendisCompat() throws Throwable {
        if (!available) {
            return;
        }
        ShellTendisClient client = open();
        String key = "qa:tendis:" + UUID.randomUUID() + ":compat";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "tendis-compat", "版本/INFO/ROLE/命令元数据/EVAL/不支持命令容错", () -> {
                String version = client.getServerVersion();
                assertTrue("版本应带 rocksdb 后缀: " + version, version != null && version.contains("rocksdb"));
                assertTrue("版本比较应剥离后缀", ShellTendisVersionUtil.isSupported(version, "2.8.0"));
                assertFalse("2.8.0 不应被误判支持 3.2.0", ShellTendisVersionUtil.isSupported(version, "3.2.0"));
                assertFalse("2.8.0 不支持 2.8.12", ShellTendisVersionUtil.isSupported(version, "2.8.12"));
                assertTrue("role 应回退为 master", "master".equalsIgnoreCase(String.valueOf(client.role().getFirst())));
                assertTrue("commandList 应含 get", client.commandList().contains("get"));
                assertTrue("commandInfo 应含 get", client.commandInfo("get").containsKey("get"));
                assertTrue("memoryUsage 应容错为 null", client.memoryUsage(0, key) == null);
                NoSqlSupport.equals("OK", client.set(0, key, "compat"), "set");
                ShellTendisQueryParam evalParam = new ShellTendisQueryParam();
                evalParam.setDbIndex(0);
                evalParam.setContent("EVAL \"return redis.call('GET', KEYS[1])\" 1 " + key);
                ShellTendisQueryResult evalResult = client.query(evalParam);
                assertTrue("EVAL 查询应成功: " + evalResult.getMessage(), evalResult.isSuccess());
                Object eval = evalResult.getResult();
                String evalText = eval instanceof byte[] bytes ? new String(bytes, java.nio.charset.StandardCharsets.UTF_8) : String.valueOf(eval);
                assertTrue("EVAL 应返回真实值: " + evalText, evalText.contains("compat"));
                // 不支持的命令在客户端版本门控阶段被拒绝
                boolean copyRejected = false;
                try {
                    client.copy(0, key, key + ":copy", 0, true);
                } catch (Exception ex) {
                    copyRejected = true;
                }
                assertTrue("Tendis 应拒绝 COPY", copyRejected);
            });
        } finally {
            client.del(0, key);
            client.close();
        }
    }
}
