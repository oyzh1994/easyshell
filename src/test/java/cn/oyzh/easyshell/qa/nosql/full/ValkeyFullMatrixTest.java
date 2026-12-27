package cn.oyzh.easyshell.qa.nosql.full;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.query.valkey.ShellValkeyQueryParam;
import cn.oyzh.easyshell.query.valkey.ShellValkeyQueryResult;
import cn.oyzh.easyshell.terminal.valkey.ValkeyTerminalPane;
import cn.oyzh.easyshell.valkey.ShellValkeyClient;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static cn.oyzh.easyshell.qa.nosql.full.NoSqlFullSupport.*;

/**
 * Valkey 完整矩阵：终端 → 数据 → 查询 → 业务 四维覆盖真实 valkey 服务。
 *
 * @author oyzh
 *
 * @since 2026-12-13
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class ValkeyFullMatrixTest {

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static List<ShellConnect> CONNECTS;

    private static boolean available;

    private static final String[] SCENARIOS = {
            "terminal.eval-crud", "terminal.eval-metadata", "terminal.pane-name",
            "data.string", "data.hash", "data.list", "data.set", "data.zset",
            "data.bitmap", "data.hll-geo", "data.stream", "data.json", "data.unicode-binary",
            "query.get-set", "query.numeric", "query.malformed",
            "biz.conn-metadata", "biz.echo-random", "biz.expire-ttl"
    };

    @BeforeClass
    public static void setUp() throws Exception {
        ensureFx();
        CONNECTS = loadExports();
        available = reachable(System.getProperty("valkey.host", "127.0.0.1:16380"));
        if (!available) {
            for (String s : SCENARIOS) {
                skip(VALKEY, MATRIX, s, "connection", "Valkey 端点不可达");
            }
        }
    }

    @AfterClass
    public static void finish() {
        finishMatrix("Valkey 完整矩阵", MATRIX);
    }

    private static ShellValkeyClient open() {
        Assume.assumeTrue("Valkey 不可达", available);
        ShellValkeyClient client = new ShellValkeyClient(valkey(CONNECTS));
        client.startDatabase(0);
        return client;
    }

    private static String key(String tag) {
        return "qa:full:valkey:" + suffix() + ":" + tag;
    }

    // ==================== 终端维度 ====================

    @Test
    public void terminalEvalCrud() throws Throwable {
        if (!available) return;
        ShellValkeyClient client = open();
        String k = key("term");
        try {
            String out = eval(() -> {
                ValkeyTerminalPane pane = new ValkeyTerminalPane();
                pane.init(client, 0);
                TerminalExecuteResult set = pane.eval("SET " + k + " vk-value");
                if (set == null || set.getException() != null) {
                    throw new AssertionError("SET 失败", set == null ? null : set.getException());
                }
                return pane.eval("GET " + k);
            });
            check(VALKEY, MATRIX, "terminal.eval-crud", "终端 eval SET/GET 回读真值",
                    () -> org.junit.Assert.assertTrue("终端应回读 vk-value: " + out, out.contains("vk-value")));
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void terminalEvalMetadata() throws Throwable {
        if (!available) return;
        ShellValkeyClient client = open();
        try {
            String out = eval(() -> {
                ValkeyTerminalPane pane = new ValkeyTerminalPane();
                pane.init(client, 0);
                return pane.eval("PING");
            });
            check(VALKEY, MATRIX, "terminal.eval-metadata", "终端 eval PING 回读 PONG",
                    () -> org.junit.Assert.assertTrue("终端 PING 应含 PONG: " + out, out.toUpperCase().contains("PONG")));
        } finally {
            client.close();
        }
    }

    @Test
    public void terminalPaneName() throws Throwable {
        if (!available) return;
        ShellValkeyClient client = open();
        try {
            String name = runOnFx(() -> new ValkeyTerminalPane().terminalName());
            check(VALKEY, MATRIX, "terminal.pane-name", "终端面板可构造且有名称",
                    () -> org.junit.Assert.assertTrue("终端名不应为空", name != null && !name.isBlank()));
        } finally {
            client.close();
        }
    }

    // ==================== 数据维度 ====================

    @Test
    public void dataString() throws Throwable {
        if (!available) return;
        ShellValkeyClient client = open();
        String k = key("str");
        try {
            check(VALKEY, MATRIX, "data.string", "set/get/incr/append/strlen/getrange/getSet", () -> {
                eq("OK", client.set(0, k, "10"), "set");
                eq(11L, client.incr(0, k), "incr");
                eq(5L, client.append(0, k, "abc"), "append 新长度");
                eq("11abc", client.get(0, k), "append 后回读");
                eq(5L, client.strlen(0, k), "strlen");
                eq("11", client.getrange(0, k, 0, 1), "getrange");
                eq("11abc", client.getSet(0, k, "new"), "getSet 返回旧值");
                eq("new", client.get(0, k), "getSet 后回读");
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void dataHash() throws Throwable {
        if (!available) return;
        ShellValkeyClient client = open();
        String k = key("hash");
        try {
            check(VALKEY, MATRIX, "data.hash", "hset/hget/hgetAll/hmget/hincrBy/hkeys/hvals/hlen", () -> {
                eq(2L, client.hset(0, k, Map.of("a", "1", "b", "2")), "hset");
                eq("1", client.hget(0, k, "a"), "hget");
                eq(2, client.hgetAll(0, k).size(), "hgetAll");
                eq(2, client.hmget(0, k, "a", "b").size(), "hmget");
                eq(4L, client.hincrBy(0, k, "a", 3), "hincrBy");
                eq(2, client.hkeys(0, k).size(), "hkeys");
                eq(2, client.hvals(0, k).size(), "hvals");
                eq(2L, client.hlen(0, k), "hlen");
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void dataList() throws Throwable {
        if (!available) return;
        ShellValkeyClient client = open();
        String k = key("list");
        try {
            check(VALKEY, MATRIX, "data.list", "lpush/rpush/lrange/lindex/linsert/llen/ltrim", () -> {
                client.rpush(0, k, "a", "c");
                eq(3L, client.linsert(0, k, io.valkey.args.ListPosition.BEFORE, "c", "b"), "linsert");
                eq(3, client.lrange(0, k).size(), "lrange 元素数");
                eq("b", client.lindex(0, k, 1), "lindex");
                eq(3L, client.llen(0, k), "llen");
                eq("OK", client.ltrim(0, k, 0, 1), "ltrim");
                eq(2, client.lrange(0, k).size(), "ltrim 后 2 个");
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void dataSet() throws Throwable {
        if (!available) return;
        ShellValkeyClient client = open();
        String k1 = key("set1");
        String k2 = key("set2");
        try {
            check(VALKEY, MATRIX, "data.set", "sadd/smembers/sismember/scard/sdiff/sunion/sinter", () -> {
                client.sadd(0, k1, "a", "b", "c");
                client.sadd(0, k2, "b", "c", "d");
                eq(3L, client.scard(0, k1), "scard");
                org.junit.Assert.assertTrue("sismember", client.sismember(0, k1, "a"));
                Set<String> diff = client.sdiff(0, k1, k2);
                org.junit.Assert.assertTrue("sdiff 含 a", diff.contains("a"));
                Set<String> union = client.sunion(0, k1, k2);
                eq(4, union.size(), "sunion 4 个");
                Set<String> inter = client.sinter(0, k1, k2);
                eq(2, inter.size(), "sinter 2 个");
            });
        } finally {
            client.del(0, k1, k2);
            client.close();
        }
    }

    @Test
    public void dataZset() throws Throwable {
        if (!available) return;
        ShellValkeyClient client = open();
        String k = key("zset");
        try {
            check(VALKEY, MATRIX, "data.zset", "zadd/zrange/zrank/zrevrank/zscore/zcard/zcount/zincrby", () -> {
                client.zadd(0, k, Map.of("low", -2D, "high", 1.5D));
                eq("low", client.zrange(0, k).getFirst(), "zrange 升序");
                eq(2L, client.zcard(0, k), "zcard");
                org.junit.Assert.assertNotNull("zrank", client.zrank(0, k, "low"));
                org.junit.Assert.assertNotNull("zrevrank", client.zrevrank(0, k, "low"));
                eq(1.5D, client.zscore(0, k, "high"), "zscore");
                eq(1L, client.zcount(0, k, 0, 2), "zcount");
                eq(2.5D, client.zincrby(0, k, 1.0D, "high"), "zincrby");
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void dataBitmap() throws Throwable {
        if (!available) return;
        ShellValkeyClient client = open();
        String k = key("bits");
        try {
            check(VALKEY, MATRIX, "data.bitmap", "setbit/getbit/bitcount/bitpos", () -> {
                eq(false, client.getbit(0, k, 3), "初始位为假");
                eq(false, client.setbit(0, k, 3, true), "setbit 返回旧值");
                eq(true, client.getbit(0, k, 3), "setbit 后为真");
                org.junit.Assert.assertTrue("bitcount>0", client.bitcount(0, k, null, null, null) > 0);
                org.junit.Assert.assertNotNull("bitpos 有返回", client.bitpos(0, k, true, null));
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void dataHllGeo() throws Throwable {
        if (!available) return;
        ShellValkeyClient client = open();
        String hll = key("hll");
        String geo = key("geo");
        try {
            check(VALKEY, MATRIX, "data.hll-geo", "pfadd/pfcount 与 geoadd/geopos/geodist/geohash", () -> {
                eq(1L, client.pfadd(0, hll, "u1", "u2", "u3"), "pfadd");
                eq(3L, client.pfcount(0, hll), "pfcount");
                eq(1L, client.geoadd(0, geo, 116.40, 39.90, "beijing"), "geoadd 北京");
                client.geoadd(0, geo, 121.47, 31.23, "shanghai");
                org.junit.Assert.assertNotNull("geopos", client.geopos(0, geo, "beijing"));
                org.junit.Assert.assertTrue("geodist>0", client.geodist(0, geo, "beijing", "shanghai",
                        io.valkey.args.GeoUnit.KM) > 0);
                org.junit.Assert.assertTrue("geohash 非空", !client.geohash(0, geo, "beijing").isEmpty());
            });
        } finally {
            client.del(0, hll, geo);
            client.close();
        }
    }

    @Test
    public void dataStream() throws Throwable {
        if (!available) return;
        ShellValkeyClient client = open();
        String k = key("stream");
        try {
            check(VALKEY, MATRIX, "data.stream", "xadd/xrange/xdel", () -> {
                org.junit.Assert.assertNotNull("xadd", client.xadd(0, k, Map.of("f", "v"), new io.valkey.params.XAddParams()));
                org.junit.Assert.assertTrue("xrange 有条目", !client.xrange(0, k).isEmpty());
                org.junit.Assert.assertNotNull("xinfoStream", client.xinfoStream(0, k));
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void dataJson() throws Throwable {
        if (!available) return;
        ShellValkeyClient client = open();
        String k = key("json");
        try {
            // RedisJSON 模块非 Valkey 默认能力，服务端未加载时显式 SKIP，不误判为缺陷
            boolean jsonSupported;
            try {
                jsonSupported = "OK".equalsIgnoreCase(client.jsonSet(0, k, "{\"a\":1}"));
            } catch (Exception ex) {
                jsonSupported = false;
            }
            if (!jsonSupported) {
                skip(VALKEY, MATRIX, "data.json", "capability",
                        "服务端未加载 RedisJSON 模块（JSON.SET 不可用），属环境能力差异");
                return;
            }
            check(VALKEY, MATRIX, "data.json", "jsonSet/jsonGet 往返", () -> {
                String got = client.jsonGet(0, k);
                org.junit.Assert.assertTrue("jsonGet 含 a: " + got, got != null && got.contains("a"));
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void dataUnicodeBinary() throws Throwable {
        if (!available) return;
        ShellValkeyClient client = open();
        String k = key("uni");
        byte[] bk = key("bin").getBytes(StandardCharsets.UTF_8);
        byte[] raw = new byte[]{0, 1, 2, (byte) 0xFF, (byte) 0x80, 10, 13, 9, 0};
        String text = "中文 😀 <tag>&\"'\n第二行\tTab  ";
        try {
            check(VALKEY, MATRIX, "data.unicode-binary", "Unicode 文本与裸二进制逐字节往返", () -> {
                client.set(0, k, text);
                eq(text, client.get(0, k), "Unicode 文本逐字符一致");
                client.set(0, bk, raw);
                org.junit.Assert.assertArrayEquals("二进制逐字节一致", raw, client.get(0, bk));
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
        ShellValkeyClient client = open();
        String k = key("q");
        try {
            check(VALKEY, MATRIX, "query.get-set", "query() 执行 SET/GET 并回读结果", () -> {
                ShellValkeyQueryParam set = new ShellValkeyQueryParam();
                set.setDbIndex(0);
                set.setContent("SET " + k + " vq-value");
                org.junit.Assert.assertTrue("SET 查询应成功", client.query(set).isSuccess());
                ShellValkeyQueryParam get = new ShellValkeyQueryParam();
                get.setDbIndex(0);
                get.setContent("GET " + k);
                ShellValkeyQueryResult r = client.query(get);
                org.junit.Assert.assertTrue("GET 查询应成功", r.isSuccess());
                String val = r.getResult() instanceof byte[] bytes ? new String(bytes, StandardCharsets.UTF_8) : str(r.getResult());
                org.junit.Assert.assertTrue("结果应为 vq-value: " + val, val.contains("vq-value"));
                eq("OK", r.getMessage(), "message");
                org.junit.Assert.assertTrue("cost 非负", r.getCost() >= 0);
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void queryNumeric() throws Throwable {
        if (!available) return;
        ShellValkeyClient client = open();
        String k = key("qn");
        try {
            check(VALKEY, MATRIX, "query.numeric", "query() 执行 SET/INCR 返回数值", () -> {
                ShellValkeyQueryParam set = new ShellValkeyQueryParam();
                set.setDbIndex(0);
                set.setContent("SET " + k + " 5");
                org.junit.Assert.assertTrue("SET 应成功", client.query(set).isSuccess());
                ShellValkeyQueryParam incr = new ShellValkeyQueryParam();
                incr.setDbIndex(0);
                incr.setContent("INCR " + k);
                ShellValkeyQueryResult r = client.query(incr);
                org.junit.Assert.assertTrue("INCR 应成功", r.isSuccess());
                eq("6", str(r.getResult()).replaceAll("[^0-9-]", ""), "INCR 结果 6");
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void queryMalformed() throws Throwable {
        if (!available) return;
        ShellValkeyClient client = open();
        try {
            check(VALKEY, MATRIX, "query.malformed", "非法命令 query 返回 success=false", () -> {
                ShellValkeyQueryParam p = new ShellValkeyQueryParam();
                p.setDbIndex(0);
                p.setContent("NOT_A_REAL_VALKEY_CMD x");
                ShellValkeyQueryResult r = client.query(p);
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
        ShellValkeyClient client = open();
        try {
            check(VALKEY, MATRIX, "biz.conn-metadata", "ping/role/isStandaloneMode/isConnected", () -> {
                eq("PONG", client.ping(), "ping");
                org.junit.Assert.assertTrue("已连接", client.isConnected());
                org.junit.Assert.assertTrue("role 非空", client.getRole() != null || client.isStandaloneMode());
            });
        } finally {
            client.close();
        }
    }

    @Test
    public void bizEchoRandom() throws Throwable {
        if (!available) return;
        ShellValkeyClient client = open();
        String k = key("rand");
        try {
            check(VALKEY, MATRIX, "biz.echo-random", "echo/randomKey 真实回读", () -> {
                eq("hello-valkey", client.echo("hello-valkey"), "echo");
                client.set(0, k, "v");
                String rk = client.randomKey(0);
                org.junit.Assert.assertTrue("randomKey 非空", rk != null && !rk.isBlank());
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void bizExpireTtl() throws Throwable {
        if (!available) return;
        ShellValkeyClient client = open();
        String k = key("ttl");
        try {
            check(VALKEY, MATRIX, "biz.expire-ttl", "expire/ttl/persist 生命周期", () -> {
                client.set(0, k, "v");
                org.junit.Assert.assertTrue("expire 成功", client.expire(0, k, 100, null) >= 0);
                org.junit.Assert.assertTrue("ttl>0", client.ttl(0, k) > 0);
                org.junit.Assert.assertTrue("persist 成功", client.persist(0, k) >= 0);
                eq(-1L, client.ttl(0, k), "persist 后 -1");
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }
}
