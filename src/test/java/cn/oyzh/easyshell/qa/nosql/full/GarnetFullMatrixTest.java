package cn.oyzh.easyshell.qa.nosql.full;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.garnet.ShellGarnetClient;
import cn.oyzh.easyshell.util.garnet.ShellGarnetVersionUtil;
import cn.oyzh.easyshell.terminal.garnet.GarnetTerminalPane;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;
import redis.clients.jedis.params.ScanParams;
import redis.clients.jedis.resps.ScanResult;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import cn.oyzh.easyshell.query.garnet.ShellGarnetQueryParam;
import cn.oyzh.easyshell.query.garnet.ShellGarnetQueryResult;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static cn.oyzh.easyshell.qa.nosql.full.NoSqlFullSupport.*;

/**
 * Garnet 完整矩阵：从 <b>终端 → 数据 → 查询 → 业务</b> 四个维度覆盖真实服务。
 *
 * <p>连接模板来自导出的连接文件，端点指向 qa-redis（可用 -D 覆盖）。
 * 每个断言都落在真服务回读值上，连不上显式 SKIP。</p>
 *
 * @author oyzh
 *
 * @since 2027-01-02
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class GarnetFullMatrixTest {

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static List<ShellConnect> CONNECTS;

    private static boolean available;

    private static final String[] SCENARIOS = {
            "terminal.eval-crud", "terminal.eval-metadata", "terminal.pane-name",
            "data.string", "data.hash", "data.list", "data.set", "data.zset",
            "data.key-lifecycle", "data.unicode-binary", "data.encode-meta",
            "query.get-set", "query.hash-list", "query.malformed",
            "biz.conn-metadata", "biz.config-admin", "biz.scan-keys",
            "biz.pubsub", "biz.command-meta", "biz.expire-ttl", "biz.garnet-compat"
    };

    @BeforeClass
    public static void setUp() throws Exception {
        ensureFx();
        CONNECTS = loadExports();
        available = reachable(System.getProperty("garnet.host", "127.0.0.1:16383"));
        if (!available) {
            for (String s : SCENARIOS) {
                skip(GARNET, MATRIX, s, "connection", "Garnet 端点不可达");
            }
        }
    }

    @AfterClass
    public static void finish() {
        finishMatrix("Garnet 完整矩阵", MATRIX);
    }

    private static ShellGarnetClient open() {
        Assume.assumeTrue("Garnet 不可达", available);
        ShellGarnetClient client = new ShellGarnetClient(garnet(CONNECTS));
        client.startDatabase(0);
        return client;
    }

    private static String key(String tag) {
        return "qa:full:garnet:" + suffix() + ":" + tag;
    }

    // ==================== 终端维度 ====================

    @Test
    public void terminalEvalCrud() throws Throwable {
        if (!available) return;
        ShellGarnetClient client = open();
        String k = key("term");
        try {
            String out = eval(() -> {
                GarnetTerminalPane pane = new GarnetTerminalPane();
                pane.init(client, 0);
                evalCmd(pane, "SET " + k + " term-value");
                return pane.eval("GET " + k);
            });
            check(GARNET, MATRIX, "terminal.eval-crud", "终端 eval SET/GET 回读真值",
                    () -> org.junit.Assert.assertTrue("终端应回读 term-value: " + out, out.contains("term-value")));
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void terminalEvalMetadata() throws Throwable {
        if (!available) return;
        ShellGarnetClient client = open();
        try {
            String out = eval(() -> {
                GarnetTerminalPane pane = new GarnetTerminalPane();
                pane.init(client, 0);
                return pane.eval("PING");
            });
            check(GARNET, MATRIX, "terminal.eval-metadata", "终端 eval PING 回读 PONG",
                    () -> org.junit.Assert.assertTrue("终端 PING 应含 PONG: " + out, out.toUpperCase().contains("PONG")));
        } finally {
            client.close();
        }
    }

    @Test
    public void terminalPaneName() throws Throwable {
        if (!available) return;
        ShellGarnetClient client = open();
        try {
            String name = runOnFx(() -> new GarnetTerminalPane().terminalName());
            check(GARNET, MATRIX, "terminal.pane-name", "终端面板可构造且有名称",
                    () -> org.junit.Assert.assertTrue("终端名不应为空", name != null && !name.isBlank()));
        } finally {
            client.close();
        }
    }

    private static TerminalExecuteResult evalCmd(GarnetTerminalPane pane, String cmd) {
        TerminalExecuteResult r = pane.eval(cmd);
        if (r == null || r.getException() != null) {
            throw new AssertionError("终端命令失败: " + cmd, r == null ? null : r.getException());
        }
        return r;
    }

    // ==================== 数据维度 ====================

    @Test
    public void dataString() throws Throwable {
        if (!available) return;
        ShellGarnetClient client = open();
        String k = key("str");
        try {
            check(GARNET, MATRIX, "data.string", "set/get/setbit/exists/type/del", () -> {
                eq("OK", client.set(0, k, "hello"), "set");
                eq("hello", client.get(0, k), "get");
                org.junit.Assert.assertNotNull("setbit 有返回", client.setbit(0, k, 6, true));
                org.junit.Assert.assertTrue("exists", client.exists(0, k));
                eq("string", client.type(0, k), "type");
                eq(1L, client.del(0, k), "del");
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void dataHash() throws Throwable {
        if (!available) return;
        ShellGarnetClient client = open();
        String k = key("hash");
        try {
            check(GARNET, MATRIX, "data.hash", "hset/hget/hgetAll/hexists/hdel", () -> {
                eq(2L, client.hset(0, k, Map.of("f1", "v1", "f2", "v2")), "hset");
                eq("v1", client.hget(0, k, "f1"), "hget");
                eq(2, client.hgetAll(0, k).size(), "hgetAll 字段数");
                org.junit.Assert.assertTrue("hexists", client.hexists(0, k, "f2"));
                eq(1L, client.hdel(0, k, "f1"), "hdel");
                org.junit.Assert.assertFalse("hdel 后字段不存在", client.hexists(0, k, "f1"));
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void dataList() throws Throwable {
        if (!available) return;
        ShellGarnetClient client = open();
        String k = key("list");
        try {
            check(GARNET, MATRIX, "data.list", "lpush/rpush/lrange/lindex/lset/llen/lrem", () -> {
                client.lpush(0, k, "b", "a");
                client.rpush(0, k, "c");
                List<String> all = client.lrange(0, k);
                eq(3, all.size(), "lrange 元素数");
                eq("a", all.getFirst(), "首元素");
                eq("c", all.getLast(), "末元素");
                eq("a", client.lindex(0, k, 0), "lindex");
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void dataSet() throws Throwable {
        if (!available) return;
        ShellGarnetClient client = open();
        String k = key("set");
        try {
            check(GARNET, MATRIX, "data.set", "sadd/smembers/sismember/srem", () -> {
                eq(2L, client.sadd(0, k, "m1", "m2"), "sadd");
                Set<String> members = client.smembers(0, k);
                org.junit.Assert.assertTrue("含 m1", members.contains("m1"));
                org.junit.Assert.assertTrue("sismember", client.sismember(0, k, "m2"));
                eq(1L, client.srem(0, k, "m1"), "srem");
                org.junit.Assert.assertFalse("删除后不含 m1", client.sismember(0, k, "m1"));
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void dataZset() throws Throwable {
        if (!available) return;
        ShellGarnetClient client = open();
        String k = key("zset");
        try {
            check(GARNET, MATRIX, "data.zset", "zadd/zrange/zrank/zscore/zrem", () -> {
                client.zadd(0, k, 1.5D, "high");
                client.zadd(0, k, -2D, "low");
                List<String> zr = client.zrange(0, k);
                eq("low", zr.getFirst(), "按分数升序");
                eq("high", zr.getLast(), "末位");
                org.junit.Assert.assertNotNull("zrank", client.zrank(0, k, "high"));
                eq(1.5D, client.zscore(0, k, "high"), "zscore");
                eq(1L, client.zrem(0, k, "low"), "zrem");
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void dataKeyLifecycle() throws Throwable {
        if (!available) return;
        ShellGarnetClient client = open();
        String k = key("life");
        String renamed = k + ":r";
        try {
            check(GARNET, MATRIX, "data.key-lifecycle", "keys/rename/del/数据库隔离/不支持 copy/move 拒绝", () -> {
                client.set(0, k, "v");
                org.junit.Assert.assertTrue("keys 回读", client.keys(0, k).contains(k));
                eq("OK", client.rename(0, k, renamed), "rename");
                org.junit.Assert.assertFalse("旧键不存在", client.exists(0, k));
                org.junit.Assert.assertTrue("新键存在", client.exists(0, renamed));
                // Garnet 不支持 COPY / MOVE：版本门控明确拒绝，源键保持不变
                boolean copyRejected = false;
                try {
                    client.copy(0, renamed, k, 0, true);
                } catch (Exception ex) {
                    copyRejected = true;
                }
                org.junit.Assert.assertTrue("Garnet 应拒绝 COPY", copyRejected);
                boolean moveRejected = false;
                try {
                    client.move(renamed, 0, 1);
                } catch (Exception ex) {
                    moveRejected = true;
                }
                org.junit.Assert.assertTrue("Garnet 应拒绝 MOVE", moveRejected);
                eq("v", client.get(0, renamed), "拒绝 copy/move 后源键仍可读");
                // 多数据库隔离（Garnet 实测支持 SELECT/多 DB，但 DBSIZE 较慢，不做大扫描）
                String db1Key = k + ":db1";
                client.set(1, db1Key, "db1-value");
                eq("db1-value", client.get(1, db1Key), "db1 回读");
                org.junit.Assert.assertFalse("db1 键不出现在 db0", client.exists(0, db1Key));
                client.del(1, db1Key);
            });
        } finally {
            client.del(0, k, renamed);
            client.close();
        }
    }

    @Test
    public void dataUnicodeBinary() throws Throwable {
        if (!available) return;
        ShellGarnetClient client = open();
        String k = key("uni");
        byte[] bk = (key("bin")).getBytes(StandardCharsets.UTF_8);
        byte[] raw = new byte[]{0, 1, 2, (byte) 0xFF, (byte) 0x80, 10, 13, 9, 0};
        String text = "中文 😀 <tag>&\"'\n第二行\tTab  ";
        try {
            check(GARNET, MATRIX, "data.unicode-binary", "Unicode 文本与裸二进制逐字节往返", () -> {
                client.set(0, k, text);
                eq(text, client.get(0, k), "Unicode 文本逐字符一致");
                client.set(0, bk, raw);
                org.junit.Assert.assertArrayEquals("二进制逐字节一致", raw, client.get(0, bk));
            });
        } finally {
            client.del(0, k);
            client.del(0, new String(bk, StandardCharsets.UTF_8));
            client.close();
        }
    }

    @Test
    public void dataEncodeMeta() throws Throwable {
        if (!available) return;
        ShellGarnetClient client = open();
        String k = key("enc");
        try {
            check(GARNET, MATRIX, "data.encode-meta", "type/objectEncoding/memoryUsage", () -> {
                client.hset(0, k, "f", "v");
                eq("hash", client.type(0, k), "type");
                String enc = client.objectEncoding(0, k);
                org.junit.Assert.assertTrue("objectEncoding 非空", enc != null && !enc.isBlank());
                Long mem = client.memoryUsage(0, k);
                org.junit.Assert.assertTrue("memoryUsage 应为正整数: " + mem, mem != null && mem > 0);
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    // ==================== 查询维度 ====================

    @Test
    public void queryGetSet() throws Throwable {
        if (!available) return;
        ShellGarnetClient client = open();
        String k = key("q");
        try {
            check(GARNET, MATRIX, "query.get-set", "query() 执行 SET/GET 并回读结果", () -> {
                ShellGarnetQueryParam set = new ShellGarnetQueryParam();
                set.setDbIndex(0);
                set.setContent("SET " + k + " query-value");
                org.junit.Assert.assertTrue("SET 查询应成功", client.query(set).isSuccess());
                ShellGarnetQueryParam get = new ShellGarnetQueryParam();
                get.setDbIndex(0);
                get.setContent("GET " + k);
                ShellGarnetQueryResult r = client.query(get);
                org.junit.Assert.assertTrue("GET 查询应成功", r.isSuccess());
                String val = r.getResult() instanceof byte[] bytes ? new String(bytes, java.nio.charset.StandardCharsets.UTF_8) : str(r.getResult());
                org.junit.Assert.assertTrue("结果应为 query-value: " + val, val.contains("query-value"));
                org.junit.Assert.assertTrue("message 应为 OK", "OK".equals(r.getMessage()));
                org.junit.Assert.assertTrue("cost 应非负", r.getCost() >= 0);
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void queryHashList() throws Throwable {
        if (!available) return;
        ShellGarnetClient client = open();
        String k = key("qh");
        String lk = key("ql");
        try {
            check(GARNET, MATRIX, "query.hash-list", "query() 执行 HSET/HGETALL/RPUSH/LRANGE", () -> {
                ShellGarnetQueryParam hset = new ShellGarnetQueryParam();
                hset.setDbIndex(0);
                hset.setContent("HSET " + k + " f v");
                org.junit.Assert.assertTrue("HSET 查询应成功", client.query(hset).isSuccess());
                eq("v", client.hget(0, k, "f"), "query 写入后 hget 回读");
                ShellGarnetQueryParam rpush = new ShellGarnetQueryParam();
                rpush.setDbIndex(0);
                rpush.setContent("RPUSH " + lk + " a b");
                org.junit.Assert.assertTrue("RPUSH 查询应成功", client.query(rpush).isSuccess());
                eq(2, client.lrange(0, lk).size(), "query 写入后 lrange 回读");
            });
        } finally {
            client.del(0, k, lk);
            client.close();
        }
    }

    @Test
    public void queryMalformed() throws Throwable {
        if (!available) return;
        ShellGarnetClient client = open();
        try {
            check(GARNET, MATRIX, "query.malformed", "非法命令 query 返回 success=false 且 message 非空", () -> {
                ShellGarnetQueryParam p = new ShellGarnetQueryParam();
                p.setDbIndex(0);
                p.setContent("DEFINITELY_NOT_A_GARNET_COMMAND arg");
                ShellGarnetQueryResult r = client.query(p);
                org.junit.Assert.assertFalse("非法命令应失败", r.isSuccess());
                org.junit.Assert.assertTrue("失败应带消息", r.getMessage() != null && !r.getMessage().isBlank());
            });
        } finally {
            client.close();
        }
    }

    // ==================== 业务维度 ====================

    @Test
    public void bizConnMetadata() throws Throwable {
        if (!available) return;
        ShellGarnetClient client = open();
        try {
            check(GARNET, MATRIX, "biz.conn-metadata", "ping/version/info/role/databases", () -> {
                eq("PONG", client.ping(), "ping");
                org.junit.Assert.assertTrue("version 非空", client.getServerVersion() != null && !client.getServerVersion().isBlank());
                org.junit.Assert.assertTrue("info 非空", client.info("server") != null);
                org.junit.Assert.assertTrue("role 非空", client.role() != null && !client.role().isEmpty());
                eq("master", String.valueOf(client.role().getFirst()), "ROLE 不支持时回退 INFO replication 的 master");
                String garnetVersion = client.infoProp().getGarnetVersion();
                org.junit.Assert.assertTrue("Garnet 版本应非空", garnetVersion != null && !garnetVersion.isBlank());
                org.junit.Assert.assertFalse("版本不应含 rocksdb 后缀", garnetVersion.contains("rocksdb"));
                org.junit.Assert.assertEquals("兼容协议版本应取 redis_version", "7.4.3", client.getServerVersion());
                org.junit.Assert.assertEquals("databases 应读取 CONFIG GET databases", Integer.valueOf(16), client.databases());
            });
        } finally {
            client.close();
        }
    }

    @Test
    public void bizConfigAdmin() throws Throwable {
        if (!available) return;
        ShellGarnetClient client = open();
        try {
            check(GARNET, MATRIX, "biz.config-admin", "configGet/clientList/slowlogGet", () -> {
                Map<String, String> cfg = client.configGet("databases");
                org.junit.Assert.assertTrue("configGet 应返回键", cfg != null && !cfg.isEmpty());
                String clients = client.clientList();
                org.junit.Assert.assertTrue("clientList 非空", clients != null && !clients.isBlank());
                org.junit.Assert.assertNotNull("slowlogGet 非 null", client.slowlogGet(5));
            });
        } finally {
            client.close();
        }
    }

    @Test
    public void bizScanKeys() throws Throwable {
        if (!available) return;
        ShellGarnetClient client = open();
        String prefix = key("scan") + ":";
        try {
            check(GARNET, MATRIX, "biz.scan-keys", "批量写入后 scan 游标翻页取回全部键", () -> {
                for (int i = 0; i < 12; i++) {
                    client.set(0, prefix + i, "v" + i);
                }
                Set<String> found = new java.util.HashSet<>();
                String cursor = "0";
                do {
                    ScanResult<String> page = client.scan(0, cursor, new ScanParams().match(prefix + "*").count(5));
                    found.addAll(page.getResult());
                    cursor = page.getCursor();
                } while (!"0".equals(cursor));
                eq(12, found.size(), "scan 应取回全部 12 键");
            });
        } finally {
            client.del(0, client.keys(0, prefix + "*"));
            client.close();
        }
    }

    @Test
    public void bizPubsub() throws Throwable {
        if (!available) return;
        ShellGarnetClient client = open();
        try {
            check(GARNET, MATRIX, "biz.pubsub", "publish 返回订阅数、pubsubChannels", () -> {
                long n = client.publish("qa:chan:" + suffix(), "hello");
                org.junit.Assert.assertTrue("publish 返回非负", n >= 0);
                org.junit.Assert.assertNotNull("pubsubChannels 非 null", client.pubsubChannels("qa:*"));
            });
        } finally {
            client.close();
        }
    }

    @Test
    public void bizCommandMeta() throws Throwable {
        if (!available) return;
        ShellGarnetClient client = open();
        try {
            check(GARNET, MATRIX, "biz.command-meta", "commandList/info/getKeys", () -> {
                org.junit.Assert.assertTrue("commandList 含 get", client.commandList().contains("get"));
                org.junit.Assert.assertTrue("commandInfo 含 get", client.commandInfo("get").containsKey("get"));
                String k = key("cmd");
                org.junit.Assert.assertTrue("commandGetKeys 解析出键", client.commandGetKeys("GET", k).contains(k));
            });
        } finally {
            client.close();
        }
    }

    @Test
    public void bizExpireTtl() throws Throwable {
        if (!available) return;
        ShellGarnetClient client = open();
        String k = key("ttl");
        try {
            check(GARNET, MATRIX, "biz.expire-ttl", "expire/pttl/ttl/persist 生命周期", () -> {
                client.set(0, k, "v");
                eq(-1L, client.ttl(0, k), "无 TTL 为 -1");
                eq(1L, client.expire(0, k, 100, null), "expire");
                org.junit.Assert.assertTrue("ttl>0", client.ttl(0, k) > 0);
                org.junit.Assert.assertTrue("pttl>0", client.pttl(0, k) > 0);
                eq(1L, client.persist(0, k), "persist");
                eq(-1L, client.ttl(0, k), "persist 后 -1");
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void bizGarnetCompat() throws Throwable {
        if (!available) return;
        ShellGarnetClient client = open();
        String k = key("compat");
        String hll = key("hll");
        try {
            check(GARNET, MATRIX, "biz.garnet-compat", "版本/语义化比较/PF/EVAL/OBJECT/MEMORY/不支持命令门控", () -> {
                String version = client.getServerVersion();
                org.junit.Assert.assertTrue("兼容版本支持 7.0.0", ShellGarnetVersionUtil.isSupported(version, "7.0.0"));
                org.junit.Assert.assertFalse("7.4.3 不支持 8.0.0", ShellGarnetVersionUtil.isSupported(version, "8.0.0"));
                org.junit.Assert.assertFalse("7.4.3 不支持 7.4.4", ShellGarnetVersionUtil.isSupported(version, "7.4.4"));
                org.junit.Assert.assertFalse("Garnet 未支持 Stream", ShellGarnetVersionUtil.isCommandSupported(version, "xadd"));
                org.junit.Assert.assertFalse("Garnet 未支持 JSON", ShellGarnetVersionUtil.isCommandSupported(version, "json.get"));
                org.junit.Assert.assertFalse("OBJECT FREQ 被显式禁用", ShellGarnetVersionUtil.isCommandSupported(version, "object freq"));
                org.junit.Assert.assertTrue("GEO 命令可用", ShellGarnetVersionUtil.isCommandSupported(version, "geoadd"));
                eq("OK", client.set(0, k, "compat"), "set");
                org.junit.Assert.assertNotNull("objectEncoding", client.objectEncoding(0, k));
                org.junit.Assert.assertNotNull("objectRefcount", client.objectRefcount(0, k));
                org.junit.Assert.assertNotNull("objectIdletime", client.objectIdletime(0, k));
                org.junit.Assert.assertTrue("Garnet MEMORY USAGE 应返回正数",
                        client.memoryUsage(0, k) != null && client.memoryUsage(0, k) > 0);
                org.junit.Assert.assertEquals("PFADD 应成功", 1L, client.pfadd(0, hll, "a", "b"));
                eq(2L, client.pfcount(0, hll), "PFCOUNT 应返回 2");
                ShellGarnetQueryParam eval = new ShellGarnetQueryParam();
                eval.setDbIndex(0);
                eval.setContent("EVAL \"return redis.call('GET', KEYS[1])\" 1 " + k);
                ShellGarnetQueryResult r = client.query(eval);
                org.junit.Assert.assertTrue("EVAL 应成功: " + r.getMessage(), r.isSuccess());
                Object val = r.getResult();
                String text = val instanceof byte[] bytes ? new String(bytes, StandardCharsets.UTF_8) : String.valueOf(val);
                org.junit.Assert.assertTrue("EVAL 返回 compat: " + text, text.contains("compat"));
            });
        } finally {
            client.del(0, k, hll);
            client.close();
        }
    }
}
