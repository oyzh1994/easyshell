package cn.oyzh.easyshell.qa.nosql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.query.dragonfly.ShellDragonflyQueryParam;
import cn.oyzh.easyshell.query.dragonfly.ShellDragonflyQueryResult;
import cn.oyzh.easyshell.terminal.dragonfly.DragonflyCommandDescriptor;
import cn.oyzh.easyshell.terminal.dragonfly.DragonflyCommandRegistry;
import cn.oyzh.easyshell.util.dragonfly.ShellDragonflyCommandUtil;
import cn.oyzh.easyshell.util.dragonfly.ShellDragonflyVersionUtil;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;
import redis.clients.jedis.params.XAddParams;
import redis.clients.jedis.resps.CommandInfo;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Dragonfly 协议真服务矩阵：走真实 {@link ShellDragonflyClient}，覆盖连接元数据、
 * 六大数据类型 CRUD、键生命周期、多库隔离、DUMP+RESTORE 复制、命令元数据、
 * 缺失命令容错、查询执行与 Unicode/二进制往返。
 *
 * <p>端点通过 -Ddragonfly.host / -Ddragonfly.user / -Ddragonfly.password 覆盖；
 * 连不上时对全部场景显式记 SKIP。</p>
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class DragonflyProtocolMatrixTest {

    private static final String ID = "dragonfly";

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static final String[] SCENARIOS = {
            "conn-metadata", "string-crud", "hash-crud", "list-crud",
            "set-zset-crud", "key-lifecycle", "multi-db-isolation",
            "copy-via-dump-restore", "commands-metadata", "extra-types",
            "missing-feature-tolerance", "admin-commands", "query-exec",
            "unicode-binary-roundtrip"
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
        host = System.getProperty("dragonfly.host", "127.0.0.1:16381");
        user = System.getProperty("dragonfly.user", "default");
        password = System.getProperty("dragonfly.password", "123456");
        available = NoSqlSupport.reachable(host);
        if (!available) {
            for (String s : SCENARIOS) {
                NoSqlSupport.skipAll(ID, MATRIX, s, "Dragonfly 端点不可达: " + host);
            }
        }
    }

    /**
     * 输出矩阵
     */
    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render());
        assertFalse("Dragonfly 协议矩阵存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    private static ShellDragonflyClient open() {
        Assume.assumeTrue("Dragonfly 端点不可达", available);
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-dragonfly-protocol");
        connect.setType(ShellPrototype.DRAGONFLY);
        connect.setHost(host);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(5);
        connect.setReadonly(false);
        ShellDragonflyClient client = new ShellDragonflyClient(connect);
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
        ShellDragonflyClient client = open();
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "conn-metadata", "连接、ping、版本、库数、info", () -> {
                assertTrue("应已连接", client.isConnected());
                NoSqlSupport.equals("PONG", client.ping(), "ping 应为 PONG");
                String dragonflyVersion = client.getDragonflyVersion();
                assertTrue("dragonfly 版本不应为空", dragonflyVersion != null && !dragonflyVersion.isBlank());
                String compatibleVersion = client.getServerVersion();
                assertTrue("兼容版本不应为空: " + compatibleVersion,
                        compatibleVersion != null && compatibleVersion.matches("\\d+\\.\\d+\\.\\d+"));
                assertTrue("库数应大于 0", client.databases() > 0);
                assertTrue("info(server) 不应为空", client.info("server") != null && !client.info("server").isBlank());
                assertFalse("默认应为单机模式", client.isClusterMode());
                assertFalse("默认不应为哨兵模式", client.isSentinelMode());
                List<Object> role = client.role();
                assertTrue("role 不应为空", role != null && !role.isEmpty());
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
        ShellDragonflyClient client = open();
        String key = "qa:dragonfly:" + UUID.randomUUID() + ":str";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "string-crud", "set/get/exists/type/ttl/expire/persist/del", () -> {
                NoSqlSupport.equals("OK", client.set(0, key, "hello"), "set 应返回 OK");
                NoSqlSupport.equals("hello", client.get(0, key), "get 应回读");
                assertTrue("exists 应为真", client.exists(0, key));
                NoSqlSupport.equals("string", client.type(0, key), "类型应为 string");
                NoSqlSupport.equals(-1L, client.ttl(0, key), "无 TTL 应为 -1");
                NoSqlSupport.equals(1L, client.expire(0, key, 100, null), "expire 应成功");
                assertTrue("TTL 应大于 0", client.ttl(0, key) > 0);
                assertTrue("PTTL 应大于 0", client.pttl(0, key) > 0);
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
        ShellDragonflyClient client = open();
        String key = "qa:dragonfly:" + UUID.randomUUID() + ":hash";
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
        ShellDragonflyClient client = open();
        String key = "qa:dragonfly:" + UUID.randomUUID() + ":list";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "list-crud", "lpush/rpush/lrange/lindex/lset/lrem", () -> {
                client.lpush(0, key, "b", "a");
                client.rpush(0, key, "c");
                List<String> all = client.lrange(0, key);
                NoSqlSupport.equals(3, all.size(), "列表应有 3 个元素");
                NoSqlSupport.equals("a", all.getFirst(), "lrange 首元素应为 a");
                NoSqlSupport.equals("c", all.getLast(), "lrange 末元素应为 c");
                NoSqlSupport.equals("a", client.lindex(0, key, 0), "lindex(0) 应为 a");
                NoSqlSupport.equals("OK", client.lset(0, key, 0, "a2"), "lset 应成功");
                NoSqlSupport.equals("a2", client.lindex(0, key, 0), "lset 后回读 a2");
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
        ShellDragonflyClient client = open();
        String setKey = "qa:dragonfly:" + UUID.randomUUID() + ":set";
        String zKey = setKey + ":z";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "set-zset-crud", "sadd/smembers/srem 与 zadd/zrange/zscore/zrank", () -> {
                NoSqlSupport.equals(2L, client.sadd(0, setKey, "m1", "m2"), "sadd 应写入 2 成员");
                Set<String> members = client.smembers(0, setKey);
                assertTrue("smembers 应含 m1", members.contains("m1"));
                assertTrue("smembers 应含 m2", members.contains("m2"));
                assertTrue("sismember 应为真", client.sismember(0, setKey, "m1"));
                NoSqlSupport.equals(1L, client.srem(0, setKey, "m1"), "srem 应删除 1 成员");
                assertFalse("删除后不应含 m1", client.smembers(0, setKey).contains("m1"));
                NoSqlSupport.equals("set", client.type(0, setKey), "集合类型应为 set");

                client.zadd(0, zKey, 1.5D, "high");
                client.zadd(0, zKey, -2D, "low");
                List<String> zr = client.zrange(0, zKey);
                NoSqlSupport.equals("low", zr.getFirst(), "zrange 应按分数升序");
                NoSqlSupport.equals("high", zr.getLast(), "zrange 末位应为 high");
                NoSqlSupport.equals(1.5D, client.zscore(0, zKey, "high"), "zscore 应回读 1.5");
                assertTrue("zrank 应存在", client.zrank(0, zKey, "low") != null);
                NoSqlSupport.equals(2, client.zmscore(0, zKey, "low", "high").size(), "zmscore 应返回 2 个分数");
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
        ShellDragonflyClient client = open();
        String prefix = "qa:dragonfly:" + UUID.randomUUID() + ":life:";
        String key = prefix + "k";
        String renamed = prefix + "r";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "key-lifecycle", "keys/rename/dbsize/scan/del", () -> {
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
     * 测试多库隔离与非法库索引
     */
    @Test
    public void multiDbIsolation() throws Throwable {
        if (!available) {
            return;
        }
        ShellDragonflyClient client = open();
        String key = "qa:dragonfly:" + UUID.randomUUID() + ":db";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "multi-db-isolation", "SELECT 0/1 库隔离、DBSIZE 独立、非法库报错", () -> {
                client.set(0, key, "db0-value");
                client.set(1, key, "db1-value");
                NoSqlSupport.equals("db0-value", client.get(0, key), "db0 回读");
                NoSqlSupport.equals("db1-value", client.get(1, key), "db1 回读");
                NoSqlSupport.equals(1L, client.del(1, key), "db1 删除 1 个键");
                assertFalse("db1 删除后不存在", client.exists(1, key));
                assertTrue("db0 应不受影响", client.exists(0, key));
                NoSqlSupport.equals(0L, client.dbSize(1), "db1 删除后为空");
                assertTrue("db0 仍有键", client.dbSize(0) > 0);
                boolean invalidRejected = false;
                try {
                    client.select(99);
                    client.dbSize(99);
                } catch (Exception ex) {
                    invalidRejected = true;
                }
                assertTrue("SELECT 99 应被服务端拒绝", invalidRejected);
                client.select(0);
            });
        } finally {
            client.del(0, key);
            client.del(1, key);
            client.close();
        }
    }

    /**
     * 测试基于 DUMP + RESTORE 的复制能力
     */
    @Test
    public void copyViaDumpRestore() throws Throwable {
        if (!available) {
            return;
        }
        ShellDragonflyClient client = open();
        String prefix = "qa:dragonfly:" + UUID.randomUUID() + ":copy:";
        String src = prefix + "src";
        String dst = prefix + "dst";
        String crossSrc = prefix + "cross-src";
        String crossDst = prefix + "cross-dst";
        String moveKey = prefix + "move";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "copy-via-dump-restore", "同库/跨库复制、TTL 保留、BUSYKEY、缺失源键、MOVE", () -> {
                client.set(0, src, "copy-value");
                client.expire(0, src, 120, null);
                assertTrue("首次复制应成功", client.copy(0, src, dst, 0, false));
                NoSqlSupport.equals("copy-value", client.get(0, dst), "复制后目标键回读");
                assertTrue("复制应保留 TTL", client.ttl(0, dst) > 0);
                assertFalse("目标已存在且不替换应返回 false", client.copy(0, src, dst, 0, false));
                client.set(0, dst, "old-value");
                assertTrue("replace=true 应成功", client.copy(0, src, dst, 0, true));
                NoSqlSupport.equals("copy-value", client.get(0, dst), "替换后为目标值");
                assertFalse("源键不存在应返回 false", client.copy(0, prefix + "missing", dst, 0, true));

                client.set(0, crossSrc, "cross-value");
                assertTrue("跨库复制应成功", client.copy(0, crossSrc, crossDst, 1, false));
                NoSqlSupport.equals("cross-value", client.get(1, crossDst), "目标库回读复制值");

                client.set(0, moveKey, "move-value");
                NoSqlSupport.equals(1L, client.move(moveKey, 0, 1), "move 应返回成功");
                assertFalse("move 后源库不存在", client.exists(0, moveKey));
                NoSqlSupport.equals("move-value", client.get(1, moveKey), "move 后目标库回读");
            });
        } finally {
            client.del(0, src, dst, crossSrc, moveKey);
            client.del(1, crossDst, moveKey);
            client.close();
        }
    }

    /**
     * 测试命令元数据
     */
    @Test
    public void commandsMetadata() throws Throwable {
        if (!available) {
            return;
        }
        ShellDragonflyClient client = open();
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "commands-metadata", "COMMAND/COMMAND INFO/COMMAND DOCS/GETKEYS 与命令注册表", () -> {
                List<String> names = client.commandList();
                assertTrue("commandList 不应为空", names != null && names.size() > 100);
                assertTrue("commandList 应包含 GET", names.stream().anyMatch(name -> "get".equalsIgnoreCase(name)));
                Map<String, CommandInfo> single = client.commandInfo("get");
                assertTrue("commandInfo(get) 应返回 1 条", single != null && single.containsKey("get"));
                CommandInfo info = single.get("get");
                NoSqlSupport.equals(2L, info.getArity(), "GET arity 应为 2");
                assertTrue("GET flags 应含 readonly", info.getFlags() != null && info.getFlags().stream()
                        .anyMatch(flag -> "readonly".equalsIgnoreCase(flag)));
                Map<String, CommandInfo> all = client.commandInfo();
                assertTrue("无参 commandInfo 应返回全量命令", all != null && all.size() > 100 && all.containsKey("get"));
                assertTrue("commandDocs 应安全返回空集合", client.commandDocs().isEmpty());
                assertTrue("commandGetKeys 应安全返回空集合", client.commandGetKeys("GET", "k").isEmpty());

                DragonflyCommandRegistry registry = DragonflyCommandRegistry.load(client);
                assertTrue("命令注册表非空", registry.commandNames().size() > 100);
                DragonflyCommandDescriptor descriptor = registry.find(List.of("get"));
                assertTrue("注册表应包含 GET", descriptor != null && descriptor.name().equalsIgnoreCase("GET"));
                assertTrue("未注册命令应返回 null", registry.find(List.of("not-a-real-command")) == null);

                ShellDragonflyVersionUtil.checkSupported(client.getServerVersion(), "get");
                assertTrue("命令静态元数据非空", !ShellDragonflyCommandUtil.getCommands().isEmpty());
                assertTrue("命令静态元数据包含 GET", ShellDragonflyCommandUtil.getCommand("GET") != null);
            });
        } finally {
            client.close();
        }
    }

    /**
     * 测试扩展数据类型：位图、HyperLogLog、GEO、Stream、JSON
     */
    @Test
    public void extraTypes() throws Throwable {
        if (!available) {
            return;
        }
        ShellDragonflyClient client = open();
        String prefix = "qa:dragonfly:" + UUID.randomUUID() + ":extra:";
        String bitKey = prefix + "bits";
        String hllKey = prefix + "hll";
        String geoKey = prefix + "geo";
        String streamKey = prefix + "stream";
        String jsonKey = prefix + "json";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "extra-types", "setbit/bitcount、pfadd/pfcount、geoadd/geopos、xadd/xrange、jsonSet/jsonGet", () -> {
                assertFalse("初始位应为 false", client.setbit(0, bitKey, 3, true));
                assertTrue("setbit 后应为 true", client.setbit(0, bitKey, 3, false));
                ShellDragonflyQueryParam bitCount = new ShellDragonflyQueryParam();
                bitCount.setDbIndex(0);
                bitCount.setContent("SETBIT " + bitKey + " 5 1");
                assertTrue("SETBIT 查询应成功", client.query(bitCount).isSuccess());

                NoSqlSupport.equals(1L, client.pfadd(0, hllKey, "u1", "u2", "u3"), "pfadd 应返回 1");
                NoSqlSupport.equals(3L, client.pfcount(0, hllKey), "pfcount 应为 3");

                NoSqlSupport.equals(1L, client.geoadd(0, geoKey, 116.40, 39.90, "beijing"), "geoadd 北京");
                client.geoadd(0, geoKey, 121.47, 31.23, "shanghai");
                assertTrue("geopos 应返回坐标", client.geopos(0, geoKey, "beijing") != null
                        && client.geopos(0, geoKey, "beijing").getFirst() != null);

                assertTrue("xadd 应返回条目 ID", client.xadd(0, streamKey, Map.of("f", "v"), new XAddParams()) != null);
                assertTrue("xrange 应有条目", !client.xrange(0, streamKey).isEmpty());

                NoSqlSupport.equals("OK", client.jsonSet(0, jsonKey, "{\"a\":1,\"b\":[1,2,3]}"), "jsonSet 应成功");
                String json = client.jsonGet(0, jsonKey);
                assertTrue("jsonGet 应含字段 a: " + json, json != null && json.contains("\"a\""));
            });
        } finally {
            client.del(0, bitKey, hllKey, geoKey, streamKey, jsonKey);
            client.close();
        }
    }

    /**
     * 测试 Dragonfly 缺失命令的容错行为
     */
    @Test
    public void missingFeatureTolerance() throws Throwable {
        if (!available) {
            return;
        }
        ShellDragonflyClient client = open();
        String key = "qa:dragonfly:" + UUID.randomUUID() + ":missing";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "missing-feature-tolerance", "MEMORY USAGE / OBJECT 等缺失命令安全返回 null", () -> {
                client.set(0, key, "v");
                NoSqlSupport.equals(null, client.memoryUsage(0, key), "MEMORY USAGE 应返回 null");
                NoSqlSupport.equals(null, client.objectEncoding(0, key), "OBJECT ENCODING 应返回 null");
                NoSqlSupport.equals(null, client.objectIdletime(0, key), "OBJECT IDLETIME 应返回 null");
                NoSqlSupport.equals(null, client.objectRefcount(0, key), "OBJECT REFCOUNT 应返回 null");
            });
        } finally {
            client.del(0, key);
            client.close();
        }
    }

    /**
     * 测试管理类命令
     */
    @Test
    public void adminCommands() throws Throwable {
        if (!available) {
            return;
        }
        ShellDragonflyClient client = open();
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "admin-commands", "CLIENT LIST/SLOWLOG/PUBSUB/CONFIG GET", () -> {
                String clientList = client.clientList();
                assertTrue("CLIENT LIST 不应为空", clientList != null && !clientList.isBlank());
                assertTrue("SLOWLOG GET 应可调用", client.slowlogGet() != null);
                assertTrue("PUBSUB CHANNELS 应可调用", client.pubsubChannels(null) != null);
                NoSqlSupport.equals(0L, client.publish("qa:dragonfly:channel", "msg"), "无订阅者时 publish 返回 0");
                Map<String, String> config = client.configGet("databases");
                assertTrue("CONFIG GET databases 应返回值", config != null && config.containsKey("databases"));
            });
        } finally {
            client.close();
        }
    }

    /**
     * 测试查询执行
     */
    @Test
    public void queryExec() throws Throwable {
        if (!available) {
            return;
        }
        ShellDragonflyClient client = open();
        String key = "qa:dragonfly:" + UUID.randomUUID() + ":query";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "query-exec", "query() 执行 SET/GET、错误命令返回失败", () -> {
                ShellDragonflyQueryParam set = new ShellDragonflyQueryParam();
                set.setDbIndex(0);
                set.setContent("SET " + key + " query-value");
                assertTrue("SET 查询应成功", client.query(set).isSuccess());
                ShellDragonflyQueryParam get = new ShellDragonflyQueryParam();
                get.setDbIndex(0);
                get.setContent("GET " + key);
                ShellDragonflyQueryResult result = client.query(get);
                assertTrue("GET 查询应成功", result.isSuccess());
                String value = result.getResult() instanceof byte[] bytes
                        ? new String(bytes, StandardCharsets.UTF_8) : String.valueOf(result.getResult());
                assertTrue("结果应包含 query-value: " + value, value.contains("query-value"));
                ShellDragonflyQueryParam bad = new ShellDragonflyQueryParam();
                bad.setDbIndex(0);
                bad.setContent("NOT_A_REAL_DRAGONFLY_CMD x");
                ShellDragonflyQueryResult failed = client.query(bad);
                assertFalse("非法命令应失败", failed.isSuccess());
                assertTrue("失败应带消息", failed.getMessage() != null && !failed.getMessage().isBlank());
            });
        } finally {
            client.del(0, key);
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
        ShellDragonflyClient client = open();
        String key = "qa:dragonfly:" + UUID.randomUUID() + ":uni";
        String bkeyStr = "qa:dragonfly:" + UUID.randomUUID() + ":bin";
        byte[] bkey = bkeyStr.getBytes(StandardCharsets.UTF_8);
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
            client.del(0, key, bkeyStr);
            client.close();
        }
    }
}
