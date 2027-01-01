package cn.oyzh.easyshell.qa.nosql.full;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.etcd.ShellEtcdUtil;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mongo.ShellMongoClient;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.query.mongo.ShellMongoExecuteResult;
import cn.oyzh.easyshell.query.redis.ShellRedisQueryParam;
import cn.oyzh.easyshell.query.redis.ShellRedisQueryResult;
import cn.oyzh.easyshell.query.valkey.ShellValkeyQueryParam;
import cn.oyzh.easyshell.query.valkey.ShellValkeyQueryResult;
import cn.oyzh.easyshell.query.tendis.ShellTendisQueryParam;
import cn.oyzh.easyshell.query.tendis.ShellTendisQueryResult;
import cn.oyzh.easyshell.query.kvrocks.ShellKVRocksQueryParam;
import cn.oyzh.easyshell.query.kvrocks.ShellKVRocksQueryResult;
import cn.oyzh.easyshell.kvrocks.ShellKVRocksClient;
import cn.oyzh.easyshell.query.garnet.ShellGarnetQueryParam;
import cn.oyzh.easyshell.query.garnet.ShellGarnetQueryResult;
import cn.oyzh.easyshell.garnet.ShellGarnetClient;
import cn.oyzh.easyshell.redis.ShellRedisClientV2;
import cn.oyzh.easyshell.util.mongo.ShellMongoColumnUtil;
import cn.oyzh.easyshell.valkey.ShellValkeyClient;
import cn.oyzh.easyshell.tendis.ShellTendisClient;
import cn.oyzh.easyshell.zk.ShellZKClient;
import org.apache.zookeeper.CreateMode;
import org.apache.zookeeper.KeeperException;
import org.apache.zookeeper.ZooDefs;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static cn.oyzh.easyshell.qa.nosql.full.NoSqlFullSupport.*;

/**
 * 非 SQL 协议经典案例矩阵。
 *
 * <p>从业界经典一致性套件提炼可在本产品客户端 API 上复现的边界用例，用真服务验证：
 * <ul>
 *   <li>Redis 官方 Tcl {@code tests/unit/type/string.tcl}：空串≠nil、SETNX、
 *       二进制安全（含 \r\n 与伪协议文本）、WRONGTYPE 精确错误码；</li>
 *   <li>Valkey（Redis 协议兼容）同族经典用例；</li>
 *   <li>Tendis（Redis 协议兼容）同族经典用例与不支持命令错误传播；</li>
 *   <li>Garnet（Redis 协议兼容）同族经典用例与不支持命令错误传播；</li>
 *   <li>ZooKeeper 官方 {@code org.apache.zookeeper.test.ZooKeeperTestClient}：
 *       NODEEXISTS / NOTEMPTY / NOCHILDRENFOREPHEMERALS 精确错误码、null 数据零长度、
 *       getChildren 一致性；</li>
 *   <li>MongoDB CRUD spec prose tests：_id 自动生成、重复键错误、四字节 Unicode 往返、
 *       非法库名（含 NUL）不得静默截断。</li>
 * </ul>
 * 每个断言都落在真服务回读或精确异常码上，能力差异显式 SKIP，不把服务端语义误判为产品缺陷。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class NoSqlClassicCaseMatrixTest {

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static List<ShellConnect> CONNECTS;
    private static boolean redisOk, valkeyOk, tendisOk, kvrocksOk, garnetOk, zkOk, mongoOk, etcdv3Ok;

    private static final String[] SCENARIOS = {
            "redis.empty-vs-nil", "redis.setnx", "redis.binary-safe", "redis.wrongtype",
            "valkey.empty-vs-nil", "valkey.setnx", "valkey.wrongtype",
            "tendis.empty-vs-nil", "tendis.setnx", "tendis.binary-safe", "tendis.wrongtype",
            "tendis.unknown-command",
            "garnet.empty-vs-nil", "garnet.setnx", "garnet.binary-safe", "garnet.wrongtype",
            "garnet.unknown-command",
            "kvrocks.empty-vs-nil", "kvrocks.setnx", "kvrocks.binary-safe", "kvrocks.wrongtype",
            "kvrocks.unknown-command",
            "zk.node-exists", "zk.not-empty", "zk.ephemeral-no-children",
            "zk.null-data", "zk.getchildren-consistency",
            "mongo.auto-id", "mongo.duplicate-key", "mongo.unicode-4byte", "mongo.nul-dbname",
            "etcd.empty-value-vs-missing", "etcd.binary-safe", "etcd.revision-monotonic"
    };

    @BeforeClass
    public static void setUp() throws Exception {
        ensureFx();
        CONNECTS = loadExports();
        redisOk = reachable(System.getProperty("redis.host", "127.0.0.1:16379"));
        valkeyOk = reachable(System.getProperty("valkey.host", "127.0.0.1:16380"));
        tendisOk = reachable(System.getProperty("tendis.host", "127.0.0.1:16381"));
        garnetOk = reachable(System.getProperty("garnet.host", "127.0.0.1:16383"));
        kvrocksOk = reachable(System.getProperty("kvrocks.host", "127.0.0.1:16382"));
        zkOk = reachable(System.getProperty("zk.host", "127.0.0.1:2181"));
        mongoOk = reachable(System.getProperty("mongo.host", "127.0.0.1:27017"));
        etcdv3Ok = reachable(System.getProperty("etcd.host", "127.0.0.1:2379"));
        if (!redisOk) skipGroup(REDIS, "Redis 端点不可达");
        if (!valkeyOk) skipGroup(VALKEY, "Valkey 端点不可达");
        if (!tendisOk) skipGroup(TENDIS, "Tendis 端点不可达");
        if (!garnetOk) skipGroup(GARNET, "Garnet 端点不可达");
        if (!kvrocksOk) skipGroup(KVROCKS, "KVRocks 端点不可达");
        if (!zkOk) skipGroup(ZK, "ZK 端点不可达");
        if (!mongoOk) skipGroup(MONGO, "Mongo 端点不可达");
        if (!etcdv3Ok) skipGroup(ETCDV3, "etcdv3 端点不可达");
    }

    private static void skipGroup(String driver, String reason) {
        for (String s : SCENARIOS) {
            if (s.startsWith(driver + ".")) {
                skip(driver, MATRIX, s, "connection", reason);
            }
        }
    }

    @AfterClass
    public static void finish() {
        finishMatrix("非 SQL 经典案例矩阵", MATRIX);
    }

    private static ShellRedisClientV2 openRedis() {
        Assume.assumeTrue("Redis 不可达", redisOk);
        ShellRedisClientV2 c = new ShellRedisClientV2(redis(CONNECTS));
        c.startDatabase(0);
        return c;
    }

    private static ShellValkeyClient openValkey() {
        Assume.assumeTrue("Valkey 不可达", valkeyOk);
        ShellValkeyClient c = new ShellValkeyClient(valkey(CONNECTS));
        c.startDatabase(0);
        return c;
    }

    private static ShellTendisClient openTendis() {
        Assume.assumeTrue("Tendis 不可达", tendisOk);
        ShellTendisClient c = new ShellTendisClient(tendis(CONNECTS));
        c.startDatabase(0);
        return c;
    }

    private static ShellGarnetClient openGarnet() {
        Assume.assumeTrue("Garnet 不可达", garnetOk);
        ShellGarnetClient c = new ShellGarnetClient(garnet(CONNECTS));
        c.startDatabase(0);
        return c;
    }

    private static ShellKVRocksClient openKVRocks() {
        Assume.assumeTrue("KVRocks 不可达", kvrocksOk);
        ShellKVRocksClient c = new ShellKVRocksClient(kvrocks(CONNECTS));
        c.startDatabase(0);
        return c;
    }

    private static ShellZKClient openZk() throws Throwable {
        Assume.assumeTrue("ZK 不可达", zkOk);
        ShellZKClient c = new ShellZKClient(zk(CONNECTS));
        c.start(5000);
        return c;
    }

    private static ShellMongoClient openMongo() throws Throwable {
        Assume.assumeTrue("Mongo 不可达", mongoOk);
        ShellConnect template = mongo(CONNECTS);
        template.setType(ShellPrototype.MONGO);
        ShellMongoColumnUtil.init();
        ShellMongoClient c = new ShellMongoClient(template);
        c.start(5000);
        return c;
    }

    private static String rkey(String tag) {
        return "qa:classic:redis:" + suffix() + ":" + tag;
    }

    private static String vkey(String tag) {
        return "qa:classic:valkey:" + suffix() + ":" + tag;
    }

    private static String tkey(String tag) {
        return "qa:classic:tendis:" + suffix() + ":" + tag;
    }

    private static String gkey(String tag) {
        return "qa:classic:garnet:" + suffix() + ":" + tag;
    }

    private static String kkey(String tag) {
        return "qa:classic:kvrocks:" + suffix() + ":" + tag;
    }

    private static ShellEtcdV3Client openEtcdV3() {
        Assume.assumeTrue("etcdv3 不可达", etcdv3Ok);
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ETCD);
        connect.setName("qa-classic-etcdv3");
        connect.setHost(System.getProperty("etcd.host", "127.0.0.1:2379"));
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(10);
        connect.setReadonly(false);
        ShellEtcdV3Client c = new ShellEtcdV3Client(connect);
        c.start(5000);
        return c;
    }

    private static String eprefix() {
        return "qa-classic-etcdv3-" + suffix() + "/";
    }

    private static void eclean(ShellEtcdV3Client c, String prefix) {
        try {
            if (c.isConnected()) c.deletePrefix(prefix);
        } catch (Exception ignored) {
        }
    }

    // ==================== Redis 经典案例（官方 string.tcl） ====================

    /** 空串 bulk string $0 不能与 null bulk string $-1 混淆。 */
    @Test
    public void redisEmptyVsNil() throws Throwable {
        if (!redisOk) return;
        ShellRedisClientV2 c = openRedis();
        String k = rkey("empty");
        String missing = rkey("missing");
        try {
            check(REDIS, MATRIX, "redis.empty-vs-nil", "SET 空串 GET 回读空串（≠null），缺失键 GET=null", () -> {
                eq("OK", c.set(0, k, ""), "SET 空串");
                String got = c.get(0, k);
                org.junit.Assert.assertNotNull("空串应回读为空字符串而非 null", got);
                eq("", got, "空串值");
                org.junit.Assert.assertNull("不存在的键应返回 null", c.get(0, missing));
            });
        } finally {
            c.del(0, k, missing);
            c.close();
        }
    }

    /** SETNX：仅当键不存在时设置成功（官方 SETNX target key missing/exists）。 */
    @Test
    public void redisSetnx() throws Throwable {
        if (!redisOk) return;
        ShellRedisClientV2 c = openRedis();
        String k = rkey("setnx");
        try {
            check(REDIS, MATRIX, "redis.setnx", "query SETNX 不存在返回 1、已存在返回 0 且不覆盖", () -> {
                eq(1L, ((Number) queryRedis(c, "SETNX " + k + " first").getResult()).longValue(), "首次 SETNX=1");
                eq(0L, ((Number) queryRedis(c, "SETNX " + k + " second").getResult()).longValue(), "重复 SETNX=0");
                eq("first", c.get(0, k), "SETNX 不覆盖已有值");
            });
        } finally {
            c.del(0, k);
            c.close();
        }
    }

    /** 二进制安全：值含 CRLF、NUL 与伪 RESP 文本应逐字节往返（官方 binary-safe）。 */
    @Test
    public void redisBinarySafe() throws Throwable {
        if (!redisOk) return;
        ShellRedisClientV2 c = openRedis();
        byte[] k = rkey("bin").getBytes(StandardCharsets.UTF_8);
        byte[] payload = "*3\r\n$3\r\nSET\r\n$5\r\nhello\r\n".getBytes(StandardCharsets.UTF_8);
        byte[] raw = new byte[payload.length + 3];
        System.arraycopy(payload, 0, raw, 0, payload.length);
        raw[payload.length] = 0;
        raw[payload.length + 1] = 13;
        raw[payload.length + 2] = (byte) 0xFF;
        try {
            check(REDIS, MATRIX, "redis.binary-safe", "含伪协议文本/CRLF/NUL 的二进制值逐字节往返", () -> {
                c.set(0, k, raw);
                org.junit.Assert.assertArrayEquals("二进制逐字节一致", raw, c.get(0, k));
            });
        } finally {
            c.del(0, new String(k, StandardCharsets.UTF_8));
            c.close();
        }
    }

    /** WRONGTYPE：对 string 键执行 HGET，错误码须被客户端精确传播。 */
    @Test
    public void redisWrongtype() throws Throwable {
        if (!redisOk) return;
        ShellRedisClientV2 c = openRedis();
        String k = rkey("wrongtype");
        try {
            check(REDIS, MATRIX, "redis.wrongtype", "string 键执行 HGET 精确返回 WRONGTYPE", () -> {
                c.set(0, k, "plain-string");
                ShellRedisQueryResult r = queryRedis(c, "HGET " + k + " field");
                org.junit.Assert.assertFalse("HGET 类型错误应失败", r.isSuccess());
                org.junit.Assert.assertTrue("错误应含 WRONGTYPE: " + r.getMessage(),
                        str(r.getMessage()).toUpperCase().contains("WRONGTYPE"));
            });
        } finally {
            c.del(0, k);
            c.close();
        }
    }

    private static ShellRedisQueryResult queryRedis(ShellRedisClientV2 c, String cmd) {
        ShellRedisQueryParam p = new ShellRedisQueryParam();
        p.setDbIndex(0);
        p.setContent(cmd);
        return c.query(p);
    }

    // ==================== Valkey 经典案例（Redis 协议兼容） ====================

    @Test
    public void valkeyEmptyVsNil() throws Throwable {
        if (!valkeyOk) return;
        ShellValkeyClient c = openValkey();
        String k = vkey("empty");
        String missing = vkey("missing");
        try {
            check(VALKEY, MATRIX, "valkey.empty-vs-nil", "SET 空串 GET 回读空串（≠null），缺失键 GET=null", () -> {
                eq("OK", c.set(0, k, ""), "SET 空串");
                String got = c.get(0, k);
                org.junit.Assert.assertNotNull("空串不应为 null", got);
                eq("", got, "空串值");
                org.junit.Assert.assertNull("缺失键应为 null", c.get(0, missing));
            });
        } finally {
            c.del(0, k, missing);
            c.close();
        }
    }

    @Test
    public void valkeySetnx() throws Throwable {
        if (!valkeyOk) return;
        ShellValkeyClient c = openValkey();
        String k = vkey("setnx");
        try {
            check(VALKEY, MATRIX, "valkey.setnx", "query SETNX 不存在返回 1、已存在返回 0 且不覆盖", () -> {
                eq(1L, ((Number) queryValkey(c, "SETNX " + k + " first").getResult()).longValue(), "首次 SETNX=1");
                eq(0L, ((Number) queryValkey(c, "SETNX " + k + " second").getResult()).longValue(), "重复 SETNX=0");
                eq("first", c.get(0, k), "SETNX 不覆盖已有值");
            });
        } finally {
            c.del(0, k);
            c.close();
        }
    }

    @Test
    public void valkeyWrongtype() throws Throwable {
        if (!valkeyOk) return;
        ShellValkeyClient c = openValkey();
        String k = vkey("wrongtype");
        try {
            check(VALKEY, MATRIX, "valkey.wrongtype", "string 键执行 HGET 精确返回 WRONGTYPE", () -> {
                c.set(0, k, "plain-string");
                ShellValkeyQueryResult r = queryValkey(c, "HGET " + k + " field");
                org.junit.Assert.assertFalse("HGET 类型错误应失败", r.isSuccess());
                org.junit.Assert.assertTrue("错误应含 WRONGTYPE: " + r.getMessage(),
                        str(r.getMessage()).toUpperCase().contains("WRONGTYPE"));
            });
        } finally {
            c.del(0, k);
            c.close();
        }
    }

    private static ShellValkeyQueryResult queryValkey(ShellValkeyClient c, String cmd) {
        ShellValkeyQueryParam p = new ShellValkeyQueryParam();
        p.setDbIndex(0);
        p.setContent(cmd);
        return c.query(p);
    }

    // ==================== Tendis 经典案例（Redis 协议兼容） ====================

    @Test
    public void tendisEmptyVsNil() throws Throwable {
        if (!tendisOk) return;
        ShellTendisClient c = openTendis();
        String k = tkey("empty");
        String missing = tkey("missing");
        try {
            check(TENDIS, MATRIX, "tendis.empty-vs-nil", "SET 空串 GET 回读空串（≠null），缺失键 GET=null", () -> {
                eq("OK", c.set(0, k, ""), "SET 空串");
                String got = c.get(0, k);
                org.junit.Assert.assertNotNull("空串不应为 null", got);
                eq("", got, "空串值");
                org.junit.Assert.assertNull("缺失键应为 null", c.get(0, missing));
            });
        } finally {
            c.del(0, k, missing);
            c.close();
        }
    }

    @Test
    public void tendisSetnx() throws Throwable {
        if (!tendisOk) return;
        ShellTendisClient c = openTendis();
        String k = tkey("setnx");
        try {
            check(TENDIS, MATRIX, "tendis.setnx", "query SETNX 不存在返回 1、已存在返回 0 且不覆盖", () -> {
                eq(1L, ((Number) queryTendis(c, "SETNX " + k + " first").getResult()).longValue(), "首次 SETNX=1");
                eq(0L, ((Number) queryTendis(c, "SETNX " + k + " second").getResult()).longValue(), "重复 SETNX=0");
                eq("first", c.get(0, k), "SETNX 不覆盖已有值");
            });
        } finally {
            c.del(0, k);
            c.close();
        }
    }

    @Test
    public void tendisBinarySafe() throws Throwable {
        if (!tendisOk) return;
        ShellTendisClient c = openTendis();
        String k = tkey("binary");
        byte[] kbytes = k.getBytes(StandardCharsets.UTF_8);
        byte[] raw = new byte[]{'*', '2', '\r', '\n', '$', '3', '\r', '\n', 'S', 'E', 'T', 0, (byte) 0xFF, '\r', '\n'};
        try {
            check(TENDIS, MATRIX, "tendis.binary-safe", "包含伪 RESP 文本/CRLF/NUL/0xFF 的二进制值逐字节往返", () -> {
                c.set(0, kbytes, raw);
                org.junit.Assert.assertArrayEquals("二进制值逐字节一致", raw, c.get(0, kbytes));
                eq("OK", c.set(0, k, "plain"), "字符串 set 正常");
                eq("plain", c.get(0, k), "字符串 get 正常");
            });
        } finally {
            c.del(0, k);
            c.close();
        }
    }

    @Test
    public void tendisWrongtype() throws Throwable {
        if (!tendisOk) return;
        ShellTendisClient c = openTendis();
        String k = tkey("wrongtype");
        try {
            check(TENDIS, MATRIX, "tendis.wrongtype", "string 键执行 HGET 精确返回 WRONGTYPE", () -> {
                c.set(0, k, "plain-string");
                ShellTendisQueryResult r = queryTendis(c, "HGET " + k + " field");
                org.junit.Assert.assertFalse("HGET 类型错误应失败", r.isSuccess());
                org.junit.Assert.assertTrue("错误应含 WRONGTYPE: " + r.getMessage(),
                        str(r.getMessage()).toUpperCase().contains("WRONGTYPE"));
            });
        } finally {
            c.del(0, k);
            c.close();
        }
    }

    @Test
    public void tendisUnknownCommand() throws Throwable {
        if (!tendisOk) return;
        ShellTendisClient c = openTendis();
        String k = tkey("move");
        try {
            check(TENDIS, MATRIX, "tendis.unknown-command", "Tendis 不支持的 MOVE 经 query 透传服务端 unknown command 错误", () -> {
                c.set(0, k, "v");
                ShellTendisQueryResult r = queryTendis(c, "MOVE " + k + " 1");
                org.junit.Assert.assertFalse("服务端不支持的命令应失败", r.isSuccess());
                org.junit.Assert.assertTrue("错误应含 unknown command: " + r.getMessage(),
                        str(r.getMessage()).toLowerCase().contains("unknown command"));
                eq("v", c.get(0, k), "失败后源键保持不变");
            });
        } finally {
            c.del(0, k);
            c.close();
        }
    }

    private static ShellTendisQueryResult queryTendis(ShellTendisClient c, String cmd) {
        ShellTendisQueryParam p = new ShellTendisQueryParam();
        p.setDbIndex(0);
        p.setContent(cmd);
        return c.query(p);
    }

    // ==================== Garnet 经典案例（Redis 协议兼容） ====================

    @Test
    public void garnetEmptyVsNil() throws Throwable {
        if (!garnetOk) return;
        ShellGarnetClient c = openGarnet();
        String k = gkey("empty");
        String missing = gkey("missing");
        try {
            check(GARNET, MATRIX, "garnet.empty-vs-nil", "SET 空串 GET 回读空串（≠null），缺失键 GET=null", () -> {
                eq("OK", c.set(0, k, ""), "SET 空串");
                String got = c.get(0, k);
                org.junit.Assert.assertNotNull("空串不应为 null", got);
                eq("", got, "空串值");
                org.junit.Assert.assertNull("缺失键应为 null", c.get(0, missing));
            });
        } finally {
            c.del(0, k, missing);
            c.close();
        }
    }

    @Test
    public void garnetSetnx() throws Throwable {
        if (!garnetOk) return;
        ShellGarnetClient c = openGarnet();
        String k = gkey("setnx");
        try {
            check(GARNET, MATRIX, "garnet.setnx", "query SETNX 不存在返回 1、已存在返回 0 且不覆盖", () -> {
                eq(1L, ((Number) queryGarnet(c, "SETNX " + k + " first").getResult()).longValue(), "首次 SETNX=1");
                eq(0L, ((Number) queryGarnet(c, "SETNX " + k + " second").getResult()).longValue(), "重复 SETNX=0");
                eq("first", c.get(0, k), "SETNX 不覆盖已有值");
            });
        } finally {
            c.del(0, k);
            c.close();
        }
    }

    @Test
    public void garnetBinarySafe() throws Throwable {
        if (!garnetOk) return;
        ShellGarnetClient c = openGarnet();
        String k = gkey("binary");
        byte[] kbytes = k.getBytes(StandardCharsets.UTF_8);
        byte[] raw = new byte[]{'*', '2', '\r', '\n', '$', '3', '\r', '\n', 'S', 'E', 'T', 0, (byte) 0xFF, '\r', '\n'};
        try {
            check(GARNET, MATRIX, "garnet.binary-safe", "包含伪 RESP 文本/CRLF/NUL/0xFF 的二进制值逐字节往返", () -> {
                c.set(0, kbytes, raw);
                org.junit.Assert.assertArrayEquals("二进制值逐字节一致", raw, c.get(0, kbytes));
                eq("OK", c.set(0, k, "plain"), "字符串 set 正常");
                eq("plain", c.get(0, k), "字符串 get 正常");
            });
        } finally {
            c.del(0, k);
            c.close();
        }
    }

    @Test
    public void garnetWrongtype() throws Throwable {
        if (!garnetOk) return;
        ShellGarnetClient c = openGarnet();
        String k = gkey("wrongtype");
        try {
            check(GARNET, MATRIX, "garnet.wrongtype", "string 键执行 HGET 精确返回 WRONGTYPE", () -> {
                c.set(0, k, "plain-string");
                ShellGarnetQueryResult r = queryGarnet(c, "HGET " + k + " field");
                org.junit.Assert.assertFalse("HGET 类型错误应失败", r.isSuccess());
                org.junit.Assert.assertTrue("错误应含 WRONGTYPE: " + r.getMessage(),
                        str(r.getMessage()).toUpperCase().contains("WRONGTYPE"));
            });
        } finally {
            c.del(0, k);
            c.close();
        }
    }

    @Test
    public void garnetUnknownCommand() throws Throwable {
        if (!garnetOk) return;
        ShellGarnetClient c = openGarnet();
        String k = gkey("move");
        try {
            check(GARNET, MATRIX, "garnet.unknown-command", "Garnet 不支持的 MOVE 经 query 透传服务端 unknown command 错误", () -> {
                c.set(0, k, "v");
                ShellGarnetQueryResult r = queryGarnet(c, "MOVE " + k + " 1");
                org.junit.Assert.assertFalse("服务端不支持的命令应失败", r.isSuccess());
                org.junit.Assert.assertTrue("错误应含 unknown command: " + r.getMessage(),
                        str(r.getMessage()).toLowerCase().contains("unknown command"));
                eq("v", c.get(0, k), "失败后源键保持不变");
            });
        } finally {
            c.del(0, k);
            c.close();
        }
    }

    private static ShellGarnetQueryResult queryGarnet(ShellGarnetClient c, String cmd) {
        ShellGarnetQueryParam p = new ShellGarnetQueryParam();
        p.setDbIndex(0);
        p.setContent(cmd);
        return c.query(p);
    }

    // ==================== KVRocks 经典案例（Redis 协议兼容） ====================

    @Test
    public void kvrocksEmptyVsNil() throws Throwable {
        if (!kvrocksOk) return;
        ShellKVRocksClient c = openKVRocks();
        String k = kkey("empty");
        String missing = kkey("missing");
        try {
            check(KVROCKS, MATRIX, "kvrocks.empty-vs-nil", "SET 空串 GET 回读空串（≠null），缺失键 GET=null", () -> {
                eq("OK", c.set(0, k, ""), "SET 空串");
                String got = c.get(0, k);
                org.junit.Assert.assertNotNull("空串不应为 null", got);
                eq("", got, "空串值");
                org.junit.Assert.assertNull("缺失键应为 null", c.get(0, missing));
            });
        } finally {
            c.del(0, k, missing);
            c.close();
        }
    }

    @Test
    public void kvrocksSetnx() throws Throwable {
        if (!kvrocksOk) return;
        ShellKVRocksClient c = openKVRocks();
        String k = kkey("setnx");
        try {
            check(KVROCKS, MATRIX, "kvrocks.setnx", "query SETNX 不存在返回 1、已存在返回 0 且不覆盖", () -> {
                eq(1L, ((Number) queryKVRocks(c, "SETNX " + k + " first").getResult()).longValue(), "首次 SETNX=1");
                eq(0L, ((Number) queryKVRocks(c, "SETNX " + k + " second").getResult()).longValue(), "重复 SETNX=0");
                eq("first", c.get(0, k), "SETNX 不覆盖已有值");
            });
        } finally {
            c.del(0, k);
            c.close();
        }
    }

    @Test
    public void kvrocksBinarySafe() throws Throwable {
        if (!kvrocksOk) return;
        ShellKVRocksClient c = openKVRocks();
        String k = kkey("binary");
        byte[] kbytes = k.getBytes(StandardCharsets.UTF_8);
        byte[] raw = new byte[]{'*', '2', '\r', '\n', '$', '3', '\r', '\n', 'S', 'E', 'T', 0, (byte) 0xFF, '\r', '\n'};
        try {
            check(KVROCKS, MATRIX, "kvrocks.binary-safe", "包含伪 RESP 文本/CRLF/NUL/0xFF 的二进制值逐字节往返", () -> {
                c.set(0, kbytes, raw);
                org.junit.Assert.assertArrayEquals("二进制值逐字节一致", raw, c.get(0, kbytes));
                eq("OK", c.set(0, k, "plain"), "字符串 set 正常");
                eq("plain", c.get(0, k), "字符串 get 正常");
            });
        } finally {
            c.del(0, k);
            c.close();
        }
    }

    @Test
    public void kvrocksWrongtype() throws Throwable {
        if (!kvrocksOk) return;
        ShellKVRocksClient c = openKVRocks();
        String k = kkey("wrongtype");
        try {
            check(KVROCKS, MATRIX, "kvrocks.wrongtype", "string 键执行 HGET 精确返回 WRONGTYPE", () -> {
                c.set(0, k, "plain-string");
                ShellKVRocksQueryResult r = queryKVRocks(c, "HGET " + k + " field");
                org.junit.Assert.assertFalse("HGET 类型错误应失败", r.isSuccess());
                org.junit.Assert.assertTrue("错误应含 WRONGTYPE: " + r.getMessage(),
                        str(r.getMessage()).toUpperCase().contains("WRONGTYPE"));
            });
        } finally {
            c.del(0, k);
            c.close();
        }
    }

    @Test
    public void kvrocksUnknownCommand() throws Throwable {
        if (!kvrocksOk) return;
        ShellKVRocksClient c = openKVRocks();
        String k = kkey("acl");
        try {
            check(KVROCKS, MATRIX, "kvrocks.unknown-command", "KVRocks 不支持的 ACL 经 query 透传服务端 unknown command 错误", () -> {
                c.set(0, k, "v");
                ShellKVRocksQueryResult r = queryKVRocks(c, "ACL LIST");
                org.junit.Assert.assertFalse("服务端不支持的命令应失败", r.isSuccess());
                org.junit.Assert.assertTrue("错误应含 unknown command: " + r.getMessage(),
                        str(r.getMessage()).toLowerCase().contains("unknown command"));
                eq("v", c.get(0, k), "失败后源键保持不变");
            });
        } finally {
            c.del(0, k);
            c.close();
        }
    }

    private static ShellKVRocksQueryResult queryKVRocks(ShellKVRocksClient c, String cmd) {
        ShellKVRocksQueryParam p = new ShellKVRocksQueryParam();
        p.setDbIndex(0);
        p.setContent(cmd);
        return c.query(p);
    }

    // ==================== ZK 经典案例（官方 ZooKeeperTestClient） ====================

    private static String zroot(ShellZKClient c) throws Exception {
        String path = "/qa-classic-" + suffix();
        c.createIncludeParents(path, new byte[0], CreateMode.PERSISTENT);
        return path;
    }

    private static void zdelete(ShellZKClient c, String path) {
        try {
            if (c.exists(path)) c.delete(path, null, true);
        } catch (Exception ignored) {
        }
    }

    /** 重复创建应精确抛 NodeExistsException。 */
    @Test
    public void zkNodeExists() throws Throwable {
        if (!zkOk) return;
        ShellZKClient c = openZk();
        String root = zroot(c);
        String node = root + "/dup";
        try {
            check(ZK, MATRIX, "zk.node-exists", "重复 create 精确抛 NodeExistsException", () -> {
                c.create(node, "v", ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.PERSISTENT, false);
                try {
                    c.create(node, "v2", ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.PERSISTENT, false);
                    throw new AssertionError("重复创建应抛 NodeExistsException");
                } catch (KeeperException.NodeExistsException expected) {
                    // 预期：精确错误码
                }
                eq("v", c.getDataString(node), "失败创建不应改数据");
            });
        } finally {
            zdelete(c, root);
            c.close();
        }
    }

    /** 删除非空节点应精确抛 NotEmptyException。 */
    @Test
    public void zkNotEmpty() throws Throwable {
        if (!zkOk) return;
        ShellZKClient c = openZk();
        String root = zroot(c);
        String child = root + "/child";
        try {
            check(ZK, MATRIX, "zk.not-empty", "删非空父节点精确抛 NotEmptyException", () -> {
                c.create(child, "v", ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.PERSISTENT, false);
                try {
                    c.delete(root);
                    throw new AssertionError("删除非空节点应抛 NotEmptyException");
                } catch (KeeperException.NotEmptyException expected) {
                    // 预期：精确错误码
                }
                org.junit.Assert.assertTrue("父节点仍在", c.exists(root));
            });
        } finally {
            zdelete(c, root);
            c.close();
        }
    }

    /** 临时节点不能有子节点（官方 NOCHILDRENFOREPHEMERALS）。 */
    @Test
    public void zkEphemeralNoChildren() throws Throwable {
        if (!zkOk) return;
        ShellZKClient c = openZk();
        String root = zroot(c);
        String eph = root + "/eph";
        try {
            check(ZK, MATRIX, "zk.ephemeral-no-children", "临时节点建子节点精确抛 NoChildrenForEphemerals", () -> {
                c.create(eph, "e", ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.EPHEMERAL, false);
                org.junit.Assert.assertTrue("临时节点 owner 非 0", c.checkExists(eph).getEphemeralOwner() != 0);
                try {
                    c.create(eph + "/kid", "k", ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.PERSISTENT, false);
                    throw new AssertionError("临时节点不应有子节点");
                } catch (KeeperException.NoChildrenForEphemeralsException expected) {
                    // 预期：精确错误码
                }
            });
        } finally {
            zdelete(c, root);
            c.close();
        }
    }

    /** null 数据与空字节数据读回均应为零长度（官方 NullDataTest）。 */
    @Test
    public void zkNullData() throws Throwable {
        if (!zkOk) return;
        ShellZKClient c = openZk();
        String root = zroot(c);
        try {
            check(ZK, MATRIX, "zk.null-data", "create(null)/create(empty) 读回零长度不 NPE", () -> {
                String n1 = c.create(root + "/n1", (byte[]) null, ZooDefs.Ids.OPEN_ACL_UNSAFE, null, CreateMode.PERSISTENT, false);
                String n2 = c.create(root + "/n2", new byte[0], ZooDefs.Ids.OPEN_ACL_UNSAFE, null, CreateMode.PERSISTENT, false);
                eq(0, c.getData(n1).length, "null 数据零长度");
                eq(0, c.getData(n2).length, "空字节零长度");
            });
        } finally {
            zdelete(c, root);
            c.close();
        }
    }

    /** getChildren 重复调用一致（官方 getChildren/getChildren2 一致性）。 */
    @Test
    public void zkGetChildrenConsistency() throws Throwable {
        if (!zkOk) return;
        ShellZKClient c = openZk();
        String root = zroot(c);
        try {
            check(ZK, MATRIX, "zk.getchildren-consistency", "多次 getChildren 列表一致且 Stat 版本稳定", () -> {
                c.create(root + "/a", "1", ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.PERSISTENT, false);
                c.create(root + "/b", "2", ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.PERSISTENT, false);
                List<String> first = c.getChildren(root);
                List<String> second = c.getChildren(root);
                eq(first, second, "两次子节点列表一致");
                org.junit.Assert.assertTrue("含 a", first.contains("a"));
                org.junit.Assert.assertTrue("含 b", first.contains("b"));
                eq(first.size(), c.checkExists(root).getCversion(), "cversion 等于创建子节点数");
            });
        } finally {
            zdelete(c, root);
            c.close();
        }
    }

    // ==================== Mongo 经典案例（CRUD spec prose tests） ====================

    @Test
    public void mongoAutoId() throws Throwable {
        if (!mongoOk) return;
        ShellMongoClient c = openMongo();
        String db = "qa_classic_" + suffix();
        String coll = "docs";
        try {
            c.createCollection(db, coll);
            check(MONGO, MATRIX, "mongo.auto-id", "insert 未指定 _id 时自动生成 _id", () -> {
                String ref = "db.getCollection('" + coll + "')";
                org.junit.Assert.assertTrue("插入成功",
                        c.executeSingleScript(db, ref + ".insertOne({name:'auto'})").isSuccess());
                Object id = c.eval(db, ref + ".findOne({name:'auto'})._id");
                org.junit.Assert.assertNotNull("_id 应自动生成", id);
                org.junit.Assert.assertTrue("_id 应为 ObjectId/字符串: " + id, str(id).length() >= 12);
            });
        } finally {
            try { c.dropDatabase(db); } catch (Exception ignored) { }
            c.close();
        }
    }

    @Test
    public void mongoDuplicateKey() throws Throwable {
        if (!mongoOk) return;
        ShellMongoClient c = openMongo();
        String db = "qa_classic_" + suffix();
        String coll = "dup";
        try {
            c.createCollection(db, coll);
            check(MONGO, MATRIX, "mongo.duplicate-key", "重复 _id 插入失败且不新增文档", () -> {
                String ref = "db.getCollection('" + coll + "')";
                org.junit.Assert.assertTrue("首次插入成功",
                        c.executeSingleScript(db, ref + ".insertOne({_id:'same',v:1})").isSuccess());
                ShellMongoExecuteResult second = c.executeSingleScript(db, ref + ".insertOne({_id:'same',v:2})");
                org.junit.Assert.assertFalse("重复 _id 应失败", second.isSuccess());
                eq(1L, c.collectionCount(db, coll), "重复键失败后仍 1 条");
            });
        } finally {
            try { c.dropDatabase(db); } catch (Exception ignored) { }
            c.close();
        }
    }

    @Test
    public void mongoUnicode4Byte() throws Throwable {
        if (!mongoOk) return;
        ShellMongoClient c = openMongo();
        String db = "qa_classic_" + suffix();
        String coll = "uni";
        String text = "😀 𠀀 שלום \u200B 中文";
        try {
            c.createCollection(db, coll);
            check(MONGO, MATRIX, "mongo.unicode-4byte", "四字节 emoji/CJK扩展B/RTL/零宽字符往返", () -> {
                String ref = "db.getCollection('" + coll + "')";
                String escaped = text.replace("\\", "\\\\").replace("'", "\\'")
                        .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
                org.junit.Assert.assertTrue("插入成功",
                        c.executeSingleScript(db, ref + ".insertOne({_id:'u4',v:'" + escaped + "'})").isSuccess());
                Object v = c.eval(db, ref + ".findOne({_id:'u4'}).v");
                org.junit.Assert.assertNotNull("回读非空", v);
                eq(text, str(v), "四字节/RTL/零宽字符逐字符一致");
            });
        } finally {
            try { c.dropDatabase(db); } catch (Exception ignored) { }
            c.close();
        }
    }

    /** 库名含 NUL 必须报错或拒绝，不能静默截断为短名（CRUD spec test 17）。 */
    @Test
    public void mongoNulDbName() throws Throwable {
        if (!mongoOk) return;
        ShellMongoClient c = openMongo();
        String bad = "qa_nul_" + suffix() + "\u0000tail";
        String truncated = bad.substring(0, bad.indexOf('\u0000'));
        try {
            check(MONGO, MATRIX, "mongo.nul-dbname", "含 NUL 库名不得静默创建为截断名", () -> {
                try {
                    c.createDatabase(bad);
                } catch (Exception expected) {
                    return; // 报错即符合预期
                }
                org.junit.Assert.assertFalse("不得静默创建截断后的库名", c.existDatabase(truncated));
            });
        } finally {
            try { c.dropDatabase(truncated); } catch (Exception ignored) { }
            try { c.dropDatabase(bad); } catch (Exception ignored) { }
            c.close();
        }
    }

    // ==================== etcdv3 经典案例（KV v3 API 语义） ====================

    /** 空值键存在但内容为空，与不存在的键语义区分。 */
    @Test
    public void etcdv3EmptyValueVsMissing() throws Throwable {
        if (!etcdv3Ok) return;
        ShellEtcdV3Client c = openEtcdV3();
        String prefix = eprefix();
        String key = prefix + "empty";
        try {
            check(ETCDV3, MATRIX, "etcd.empty-value-vs-missing", "空值键应存在且长度为0，缺失键返回null", () -> {
                c.put(key, new byte[0], null);
                ShellEtcdKV kv = c.get(key);
                org.junit.Assert.assertNotNull("空值键应存在", kv);
                org.junit.Assert.assertEquals("空值长度应为 0", 0, kv.valueSize());
                org.junit.Assert.assertNull("缺失键应返回 null", c.get(prefix + "missing"));
            });
        } finally {
            eclean(c, prefix);
            c.close();
        }
    }

    /** 值按原始字节保存与回读，二进制内容不得被 UTF-8 编解码破坏。 */
    @Test
    public void etcdv3BinarySafe() throws Throwable {
        if (!etcdv3Ok) return;
        ShellEtcdV3Client c = openEtcdV3();
        String prefix = eprefix();
        String key = prefix + "bin";
        byte[] raw = new byte[]{0x00, 0x0d, 0x0a, 0x7f, (byte) 0x80, (byte) 0xff, (byte) 0xfe, 0x01};
        try {
            check(ETCDV3, MATRIX, "etcd.binary-safe", "含\0/CRLF/非UTF-8字节的值应原样往返", () -> {
                c.put(key, raw, null);
                ShellEtcdKV kv = c.get(key);
                org.junit.Assert.assertNotNull("二进制键应存在", kv);
                org.junit.Assert.assertArrayEquals("二进制值应逐字节一致", raw, kv.getValue());
                eq(ShellEtcdUtil.encode(raw), ShellEtcdUtil.encode(kv.getValue()), "base64 编码应一致");
            });
        } finally {
            eclean(c, prefix);
            c.close();
        }
    }

    /** 创建/修改 revision 与 version 语义：更新递增 version，删除重建重置 version 且 createRevision 前进。 */
    @Test
    public void etcdv3RevisionMonotonic() throws Throwable {
        if (!etcdv3Ok) return;
        ShellEtcdV3Client c = openEtcdV3();
        String prefix = eprefix();
        String key = prefix + "rev";
        try {
            check(ETCDV3, MATRIX, "etcd.revision-monotonic", "创建/修改版本单调性与重建语义", () -> {
                c.put(key, "v0".getBytes(StandardCharsets.UTF_8), null);
                ShellEtcdKV first = c.get(key);
                org.junit.Assert.assertNotNull("首次写入应可回读", first);
                eq(1, first.getVersion(), "首次写入 version 应为 1");
                eq(first.getCreateRevision(), first.getModRevision(), "首次 createRevision 与 modRevision 应相等");
                c.put(key, "v1".getBytes(StandardCharsets.UTF_8), null);
                ShellEtcdKV second = c.get(key);
                org.junit.Assert.assertNotNull("更新后应可回读", second);
                eq(2, second.getVersion(), "更新后 version 应递增为 2");
                org.junit.Assert.assertTrue("更新后 modRevision 应前进", second.getModRevision() > first.getModRevision());
                eq(first.getCreateRevision(), second.getCreateRevision(), "更新不应改变 createRevision");
                eq(1, c.delete(key), "删除应返回 1");
                c.put(key, "v2".getBytes(StandardCharsets.UTF_8), null);
                ShellEtcdKV recreated = c.get(key);
                org.junit.Assert.assertNotNull("重建后应可回读", recreated);
                org.junit.Assert.assertTrue("重建后 createRevision 应大于旧 modRevision",
                        recreated.getCreateRevision() > second.getModRevision());
                eq(1, recreated.getVersion(), "重建后 version 应重置为 1");
            });
        } finally {
            eclean(c, prefix);
            c.close();
        }
    }
}
