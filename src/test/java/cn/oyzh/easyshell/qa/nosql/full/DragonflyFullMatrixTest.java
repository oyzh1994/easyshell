package cn.oyzh.easyshell.qa.nosql.full;

import cn.oyzh.easyshell.data.dragonfly.handler.ShellDragonflyDataExportHandler;
import cn.oyzh.easyshell.data.dragonfly.handler.ShellDragonflyDataImportHandler;
import cn.oyzh.easyshell.data.dragonfly.handler.ShellDragonflyDataTransportHandler;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyClient;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyKeyUtil;
import cn.oyzh.easyshell.dragonfly.key.ShellDragonflyKey;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.query.dragonfly.ShellDragonflyQueryParam;
import cn.oyzh.easyshell.query.dragonfly.ShellDragonflyQueryResult;
import cn.oyzh.easyshell.terminal.dragonfly.DragonflyTerminalPane;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;
import redis.clients.jedis.params.XAddParams;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Dragonfly 完整矩阵：终端 → 数据 → 查询 → 业务 四维覆盖真实 Dragonfly 服务。
 *
 * @author oyzh
 * @since 2027-01-01
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class DragonflyFullMatrixTest {

    private static final String ID = "dragonfly";

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static String host;

    private static String user;

    private static String password;

    private static boolean available;

    private static final String[] SCENARIOS = {
            "terminal.eval-crud", "terminal.eval-metadata", "terminal.pane-name",
            "terminal.registry", "terminal.multi-db",
            "data.string", "data.hash", "data.list", "data.set", "data.zset",
            "data.bitmap", "data.hll-geo", "data.stream", "data.json",
            "data.unicode-binary", "data.copy-move",
            "query.get-set", "query.numeric", "query.malformed",
            "dataflow.export-import.json", "dataflow.export-import.csv", "dataflow.export-import.xml",
            "dataflow.transport",
            "biz.conn-metadata", "biz.echo-random", "biz.expire-ttl", "biz.key-object-tolerance"
    };

    @BeforeClass
    public static void setUp() {
        host = System.getProperty("dragonfly.host", "127.0.0.1:16381");
        user = System.getProperty("dragonfly.user", "default");
        password = System.getProperty("dragonfly.password", "123456");
        available = NoSqlFullSupport.reachable(host);
        if (!available) {
            for (String s : SCENARIOS) {
                NoSqlFullSupport.skip(ID, MATRIX, s, "connection", "Dragonfly 端点不可达");
            }
            return;
        }
        NoSqlFullSupport.ensureFx();
    }

    @AfterClass
    public static void finish() {
        NoSqlFullSupport.finishMatrix("Dragonfly 完整矩阵", MATRIX);
    }

    private static ShellConnect connect() {
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-full-dragonfly");
        connect.setType(ShellPrototype.DRAGONFLY);
        connect.setHost(host);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(5);
        connect.setReadonly(false);
        return connect;
    }

    private static ShellDragonflyClient open() {
        Assume.assumeTrue("Dragonfly 不可达", available);
        ShellDragonflyClient client = new ShellDragonflyClient(connect());
        client.startDatabase(0);
        return client;
    }

    private static String key(String tag) {
        return "qa:full:dragonfly:" + NoSqlFullSupport.suffix() + ":" + tag;
    }

    private static String evalTerminal(DragonflyTerminalPane pane, String command) {
        TerminalExecuteResult result = pane.eval(command);
        if (result == null) {
            throw new AssertionError("终端 eval 返回 null");
        }
        if (result.getException() != null) {
            throw new AssertionError("终端命令异常: " + command, result.getException());
        }
        return NoSqlFullSupport.str(result.getResult());
    }

    private static Object query(ShellDragonflyClient client, int db, String command) {
        ShellDragonflyQueryParam param = new ShellDragonflyQueryParam();
        param.setDbIndex(db);
        param.setContent(command);
        ShellDragonflyQueryResult result = client.query(param);
        assertTrue("查询应成功: " + command + " -> " + result.getMessage(), result.isSuccess());
        return result.getResult();
    }

    private static String queryText(ShellDragonflyClient client, int db, String command) {
        return text(query(client, db, command));
    }

    private static String text(Object result) {
        if (result instanceof byte[] bytes) {
            return new String(bytes, StandardCharsets.UTF_8);
        }
        if (result instanceof Iterable<?> iterable) {
            StringBuilder builder = new StringBuilder();
            for (Object item : iterable) {
                if (!builder.isEmpty()) {
                    builder.append(' ');
                }
                builder.append(text(item));
            }
            return builder.toString();
        }
        return NoSqlFullSupport.str(result);
    }

    // ==================== 终端维度 ====================

    @Test
    public void terminalEvalCrud() throws Throwable {
        if (!available) return;
        ShellDragonflyClient client = open();
        String k = key("term");
        try {
            String out = runOnFx(() -> {
                DragonflyTerminalPane pane = new DragonflyTerminalPane();
                pane.init(client, 0);
                evalTerminal(pane, "SET " + k + " df-value");
                return evalTerminal(pane, "GET " + k);
            });
            NoSqlFullSupport.check(ID, MATRIX, "terminal.eval-crud", "终端 eval SET/GET 回读真值",
                    () -> assertTrue("终端应回读 df-value: " + out, out.contains("df-value")));
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void terminalEvalMetadata() throws Throwable {
        if (!available) return;
        ShellDragonflyClient client = open();
        try {
            String out = runOnFx(() -> {
                DragonflyTerminalPane pane = new DragonflyTerminalPane();
                pane.init(client, 0);
                return evalTerminal(pane, "PING");
            });
            NoSqlFullSupport.check(ID, MATRIX, "terminal.eval-metadata", "终端 eval PING 回读 PONG",
                    () -> assertTrue("终端 PING 应含 PONG: " + out, out.toUpperCase().contains("PONG")));
        } finally {
            client.close();
        }
    }

    @Test
    public void terminalPaneName() throws Throwable {
        if (!available) return;
        ShellDragonflyClient client = open();
        try {
            String name = runOnFx(() -> new DragonflyTerminalPane().terminalName());
            NoSqlFullSupport.check(ID, MATRIX, "terminal.pane-name", "终端面板可构造且有终端名",
                    () -> assertEquals("dragonfly", name));
        } finally {
            client.close();
        }
    }

    @Test
    public void terminalRegistry() throws Throwable {
        if (!available) return;
        ShellDragonflyClient client = open();
        try {
            List<String> names = runOnFx(() -> {
                DragonflyTerminalPane pane = new DragonflyTerminalPane();
                pane.init(client, 0);
                return pane.registry().commandNames();
            });
            NoSqlFullSupport.check(ID, MATRIX, "terminal.registry", "终端加载真实命令注册表并支持补全",
                    () -> {
                        assertTrue("注册表命令数应大于 100", names.size() > 100);
                        assertTrue("注册表应包含 GET", names.stream().anyMatch(n -> "GET".equalsIgnoreCase(n)));
                    });
        } finally {
            client.close();
        }
    }

    @Test
    public void terminalMultiDb() throws Throwable {
        if (!available) return;
        ShellDragonflyClient client = open();
        String k = key("termdb");
        try {
            String out = runOnFx(() -> {
                DragonflyTerminalPane pane = new DragonflyTerminalPane();
                pane.init(client, 0);
                evalTerminal(pane, "SELECT 1");
                evalTerminal(pane, "SET " + k + " db1-term");
                return evalTerminal(pane, "GET " + k);
            });
            NoSqlFullSupport.check(ID, MATRIX, "terminal.multi-db", "终端 SELECT 1 后读写隔离",
                    () -> {
                        assertTrue("db1 终端应回读 db1-term: " + out, out.contains("db1-term"));
                        assertFalse("db0 不应有该键", client.exists(0, k));
                        assertTrue("db1 应有该键", client.exists(1, k));
                    });
        } finally {
            client.del(0, k);
            client.del(1, k);
            client.close();
        }
    }

    // ==================== 数据维度 ====================

    @Test
    public void dataString() throws Throwable {
        if (!available) return;
        ShellDragonflyClient client = open();
        String k = key("str");
        try {
            NoSqlFullSupport.check(ID, MATRIX, "data.string", "set/get/incr/append/strlen/getrange/getSet", () -> {
                NoSqlFullSupport.eq("OK", client.set(0, k, "10"), "set");
                NoSqlFullSupport.eq("11", queryText(client, 0, "INCR " + k), "incr");
                NoSqlFullSupport.eq("5", queryText(client, 0, "APPEND " + k + " abc"), "append 返回新长度 5");
                NoSqlFullSupport.eq("11abc", client.get(0, k), "append 后回读");
                NoSqlFullSupport.eq("5", queryText(client, 0, "STRLEN " + k), "strlen");
                NoSqlFullSupport.eq("11", queryText(client, 0, "GETRANGE " + k + " 0 1"), "getrange");
                NoSqlFullSupport.eq("11abc", queryText(client, 0, "GETSET " + k + " new"), "getSet 返回旧值");
                NoSqlFullSupport.eq("new", client.get(0, k), "getSet 后回读");
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void dataHash() throws Throwable {
        if (!available) return;
        ShellDragonflyClient client = open();
        String k = key("hash");
        try {
            NoSqlFullSupport.check(ID, MATRIX, "data.hash", "hset/hget/hgetAll/hmget/hincrBy/hkeys/hvals/hlen", () -> {
                NoSqlFullSupport.eq(2L, client.hset(0, k, Map.of("a", "1", "b", "2")), "hset");
                NoSqlFullSupport.eq("1", client.hget(0, k, "a"), "hget");
                NoSqlFullSupport.eq(2, client.hgetAll(0, k).size(), "hgetAll");
                NoSqlFullSupport.eq("4", queryText(client, 0, "HINCRBY " + k + " a 3"), "hincrBy");
                assertTrue("hkeys 应有 2 字段", queryText(client, 0, "HKEYS " + k).contains("a"));
                assertTrue("hvals 应含 4", queryText(client, 0, "HVALS " + k).contains("4"));
                NoSqlFullSupport.eq("2", queryText(client, 0, "HLEN " + k), "hlen");
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void dataList() throws Throwable {
        if (!available) return;
        ShellDragonflyClient client = open();
        String k = key("list");
        try {
            NoSqlFullSupport.check(ID, MATRIX, "data.list", "lpush/rpush/lrange/lindex/linsert/llen/ltrim", () -> {
                client.rpush(0, k, "a", "c");
                NoSqlFullSupport.eq("3", queryText(client, 0, "LINSERT " + k + " BEFORE c b"), "linsert");
                NoSqlFullSupport.eq(3, client.lrange(0, k).size(), "lrange 元素数");
                NoSqlFullSupport.eq("b", client.lindex(0, k, 1), "lindex");
                NoSqlFullSupport.eq("3", queryText(client, 0, "LLEN " + k), "llen");
                NoSqlFullSupport.eq("OK", queryText(client, 0, "LTRIM " + k + " 0 1"), "ltrim");
                NoSqlFullSupport.eq(2, client.lrange(0, k).size(), "ltrim 后 2 个");
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void dataSet() throws Throwable {
        if (!available) return;
        ShellDragonflyClient client = open();
        String k1 = key("set1");
        String k2 = key("set2");
        try {
            NoSqlFullSupport.check(ID, MATRIX, "data.set", "sadd/smembers/sismember/scard/sdiff/sunion/sinter", () -> {
                client.sadd(0, k1, "a", "b", "c");
                client.sadd(0, k2, "b", "c", "d");
                NoSqlFullSupport.eq("3", queryText(client, 0, "SCARD " + k1), "scard");
                assertTrue("sismember", client.sismember(0, k1, "a"));
                assertTrue("sdiff 含 a", queryText(client, 0, "SDIFF " + k1 + " " + k2).contains("a"));
                String union = queryText(client, 0, "SUNION " + k1 + " " + k2);
                assertTrue("sunion 含 a d: " + union, union.contains("a") && union.contains("d"));
                String inter = queryText(client, 0, "SINTER " + k1 + " " + k2);
                assertTrue("sinter 含 b c: " + inter, inter.contains("b") && inter.contains("c"));
            });
        } finally {
            client.del(0, k1, k2);
            client.close();
        }
    }

    @Test
    public void dataZset() throws Throwable {
        if (!available) return;
        ShellDragonflyClient client = open();
        String k = key("zset");
        try {
            NoSqlFullSupport.check(ID, MATRIX, "data.zset", "zadd/zrange/zrank/zrevrank/zscore/zcard/zcount/zincrby", () -> {
                client.zadd(0, k, Map.of("low", -2D, "high", 1.5D));
                NoSqlFullSupport.eq("low", client.zrange(0, k).getFirst(), "zrange 升序");
                NoSqlFullSupport.eq("2", queryText(client, 0, "ZCARD " + k), "zcard");
                assertNotNull("zrank", client.zrank(0, k, "low"));
                assertTrue("zrevrank", queryText(client, 0, "ZREVRANK " + k + " low").contains("1"));
                NoSqlFullSupport.eq(1.5D, client.zscore(0, k, "high"), "zscore");
                NoSqlFullSupport.eq("1", queryText(client, 0, "ZCOUNT " + k + " 0 2"), "zcount");
                NoSqlFullSupport.eq("2.5", queryText(client, 0, "ZINCRBY " + k + " 1.0 high"), "zincrby");
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void dataBitmap() throws Throwable {
        if (!available) return;
        ShellDragonflyClient client = open();
        String k = key("bits");
        try {
            NoSqlFullSupport.check(ID, MATRIX, "data.bitmap", "setbit/getbit/bitcount/bitpos", () -> {
                assertFalse("初始位为假", client.setbit(0, k, 3, true));
                assertTrue("setbit 返回旧值真", client.setbit(0, k, 3, false));
                assertFalse("重新置位返回旧值 false", client.setbit(0, k, 3, true));
                assertTrue("bitcount>0", Integer.parseInt(queryText(client, 0, "BITCOUNT " + k)) > 0);
                assertNotNull("bitpos 有返回", queryText(client, 0, "BITPOS " + k + " 1"));
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void dataHllGeo() throws Throwable {
        if (!available) return;
        ShellDragonflyClient client = open();
        String hll = key("hll");
        String geo = key("geo");
        try {
            NoSqlFullSupport.check(ID, MATRIX, "data.hll-geo", "pfadd/pfcount 与 geoadd/geopos/geodist/geohash", () -> {
                NoSqlFullSupport.eq(1L, client.pfadd(0, hll, "u1", "u2", "u3"), "pfadd");
                NoSqlFullSupport.eq(3L, client.pfcount(0, hll), "pfcount");
                NoSqlFullSupport.eq(1L, client.geoadd(0, geo, 116.40, 39.90, "beijing"), "geoadd 北京");
                client.geoadd(0, geo, 121.47, 31.23, "shanghai");
                assertNotNull("geopos", client.geopos(0, geo, "beijing"));
                assertTrue("geodist>0", Double.parseDouble(queryText(client, 0,
                        "GEODIST " + geo + " beijing shanghai")) > 0);
                assertTrue("geohash 非空", !queryText(client, 0, "GEOHASH " + geo + " beijing").isBlank());
            });
        } finally {
            client.del(0, hll, geo);
            client.close();
        }
    }

    @Test
    public void dataStream() throws Throwable {
        if (!available) return;
        ShellDragonflyClient client = open();
        String k = key("stream");
        try {
            NoSqlFullSupport.check(ID, MATRIX, "data.stream", "xadd/xrange/xlen/xdel", () -> {
                assertNotNull("xadd", client.xadd(0, k, Map.of("f", "v"), new XAddParams()));
                assertTrue("xrange 有条目", !client.xrange(0, k).isEmpty());
                NoSqlFullSupport.eq("1", queryText(client, 0, "XLEN " + k), "xlen");
                assertNotNull("xinfoStream", queryText(client, 0, "XINFO STREAM " + k));
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void dataJson() throws Throwable {
        if (!available) return;
        ShellDragonflyClient client = open();
        String k = key("json");
        try {
            boolean jsonSupported;
            try {
                jsonSupported = "OK".equalsIgnoreCase(client.jsonSet(0, k, "{\"a\":1}"));
            } catch (Exception ex) {
                jsonSupported = false;
            }
            if (!jsonSupported) {
                NoSqlFullSupport.skip(ID, MATRIX, "data.json", "capability",
                        "服务端未加载 JSON 模块（JSON.SET 不可用），属环境能力差异");
                return;
            }
            NoSqlFullSupport.check(ID, MATRIX, "data.json", "jsonSet/jsonGet 往返", () -> {
                String got = client.jsonGet(0, k);
                assertTrue("jsonGet 含 a: " + got, got != null && got.contains("a"));
                assertEquals("JSON 键类型应映射为 ReJSON-RL", "ReJSON-RL", client.type(0, k));
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void dataUnicodeBinary() throws Throwable {
        if (!available) return;
        ShellDragonflyClient client = open();
        String k = key("uni");
        String bk = key("bin");
        byte[] raw = new byte[]{0, 1, 2, (byte) 0xFF, (byte) 0x80, 10, 13, 9, 0};
        String text = "中文 😀 <tag>&\"'\n第二行\tTab  ";
        try {
            NoSqlFullSupport.check(ID, MATRIX, "data.unicode-binary", "Unicode 文本与裸二进制逐字节往返", () -> {
                client.set(0, k, text);
                NoSqlFullSupport.eq(text, client.get(0, k), "Unicode 文本逐字符一致");
                client.set(0, bk.getBytes(StandardCharsets.UTF_8), raw);
                org.junit.Assert.assertArrayEquals("二进制逐字节一致", raw, client.get(0, bk.getBytes(StandardCharsets.UTF_8)));
            });
        } finally {
            client.del(0, k, bk);
            client.close();
        }
    }

    @Test
    public void dataCopyMove() throws Throwable {
        if (!available) return;
        ShellDragonflyClient client = open();
        String src = key("copy-src");
        String dst = key("copy-dst");
        String moved = key("move");
        try {
            NoSqlFullSupport.check(ID, MATRIX, "data.copy-move", "COPY(DUMP+RESTORE) 同库/跨库、MOVE", () -> {
                client.set(0, src, "v1");
                assertTrue("同库复制", client.copy(0, src, dst, 0, false));
                NoSqlFullSupport.eq("v1", client.get(0, dst), "复制值一致");
                assertTrue("跨库复制", client.copy(0, src, moved, 1, true));
                NoSqlFullSupport.eq("v1", client.get(1, moved), "跨库复制值一致");
                client.del(1, moved);
                client.set(0, src, "v2");
                assertTrue("move 成功", client.move(src, 0, 1) > 0);
                NoSqlFullSupport.eq("v2", client.get(1, src), "move 后目标库可读");
            });
        } finally {
            client.del(0, src, dst);
            client.del(1, src, moved);
            client.close();
        }
    }

    // ==================== 查询维度 ====================

    @Test
    public void queryGetSet() throws Throwable {
        if (!available) return;
        ShellDragonflyClient client = open();
        String k = key("q");
        try {
            NoSqlFullSupport.check(ID, MATRIX, "query.get-set", "query() 执行 SET/GET 并回读结果", () -> {
                ShellDragonflyQueryParam set = new ShellDragonflyQueryParam();
                set.setDbIndex(0);
                set.setContent("SET " + k + " vq-value");
                assertTrue("SET 查询应成功", client.query(set).isSuccess());
                ShellDragonflyQueryParam get = new ShellDragonflyQueryParam();
                get.setDbIndex(0);
                get.setContent("GET " + k);
                ShellDragonflyQueryResult r = client.query(get);
                assertTrue("GET 查询应成功", r.isSuccess());
                String val = r.getResult() instanceof byte[] bytes
                        ? new String(bytes, StandardCharsets.UTF_8) : NoSqlFullSupport.str(r.getResult());
                assertTrue("结果应为 vq-value: " + val, val.contains("vq-value"));
                NoSqlFullSupport.eq("OK", r.getMessage(), "message");
                assertTrue("cost 非负", r.getCost() >= 0);
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void queryNumeric() throws Throwable {
        if (!available) return;
        ShellDragonflyClient client = open();
        String k = key("qn");
        try {
            NoSqlFullSupport.check(ID, MATRIX, "query.numeric", "query() 执行 SET/INCR 返回数值", () -> {
                ShellDragonflyQueryParam set = new ShellDragonflyQueryParam();
                set.setDbIndex(0);
                set.setContent("SET " + k + " 5");
                assertTrue("SET 应成功", client.query(set).isSuccess());
                ShellDragonflyQueryParam incr = new ShellDragonflyQueryParam();
                incr.setDbIndex(0);
                incr.setContent("INCR " + k);
                ShellDragonflyQueryResult r = client.query(incr);
                assertTrue("INCR 应成功", r.isSuccess());
                NoSqlFullSupport.eq("6", NoSqlFullSupport.str(r.getResult()).replaceAll("[^0-9-]", ""), "INCR 结果 6");
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void queryMalformed() throws Throwable {
        if (!available) return;
        ShellDragonflyClient client = open();
        try {
            NoSqlFullSupport.check(ID, MATRIX, "query.malformed", "非法命令 query 返回 success=false", () -> {
                ShellDragonflyQueryParam p = new ShellDragonflyQueryParam();
                p.setDbIndex(0);
                p.setContent("NOT_A_REAL_DRAGONFLY_CMD x");
                ShellDragonflyQueryResult r = client.query(p);
                assertFalse("非法命令应失败", r.isSuccess());
                assertTrue("失败应带消息", r.getMessage() != null && !r.getMessage().isBlank());
            });
        } finally {
            client.close();
        }
    }

    // ==================== 业务维度 ====================

    @Test
    public void bizConnMetadata() throws Throwable {
        if (!available) return;
        ShellDragonflyClient client = open();
        try {
            NoSqlFullSupport.check(ID, MATRIX, "biz.conn-metadata", "ping/dragonflyVersion/standalone/isConnected", () -> {
                NoSqlFullSupport.eq("PONG", client.ping(), "ping");
                assertTrue("已连接", client.isConnected());
                assertTrue("dragonflyVersion 非空", client.getDragonflyVersion() != null
                        && !client.getDragonflyVersion().isBlank());
                assertFalse("应为单机模式", client.isClusterMode());
            });
        } finally {
            client.close();
        }
    }

    @Test
    public void bizEchoRandom() throws Throwable {
        if (!available) return;
        ShellDragonflyClient client = open();
        String k = key("rand");
        try {
            NoSqlFullSupport.check(ID, MATRIX, "biz.echo-random", "ECHO/RANDOMKEY 真实回读", () -> {
                NoSqlFullSupport.eq("hello-dragonfly", queryText(client, 0, "ECHO hello-dragonfly"), "echo");
                client.set(0, k, "v");
                String rk = queryText(client, 0, "RANDOMKEY");
                assertTrue("randomKey 非空", rk != null && !rk.isBlank());
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void bizExpireTtl() throws Throwable {
        if (!available) return;
        ShellDragonflyClient client = open();
        String k = key("ttl");
        try {
            NoSqlFullSupport.check(ID, MATRIX, "biz.expire-ttl", "expire/ttl/persist 生命周期", () -> {
                client.set(0, k, "v");
                assertTrue("expire 成功", client.expire(0, k, 100, null) >= 0);
                assertTrue("ttl>0", client.ttl(0, k) > 0);
                assertTrue("persist 成功", client.persist(0, k) >= 0);
                NoSqlFullSupport.eq(-1L, client.ttl(0, k), "persist 后 -1");
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    @Test
    public void bizKeyObjectTolerance() throws Throwable {
        if (!available) return;
        ShellDragonflyClient client = open();
        String k = key("obj");
        try {
            NoSqlFullSupport.check(ID, MATRIX, "biz.key-object-tolerance", "OBJECT/MEMORY 缺失时键信息安全降级为 N/A", () -> {
                client.set(0, k, "v");
                ShellDragonflyKey dragonflyKey = new ShellDragonflyKey();
                ShellDragonflyKeyUtil.keyObject(dragonflyKey, 0, k, client);
                NoSqlFullSupport.eq("N/A", dragonflyKey.objectIdletimeString(), "idletime 降级 N/A");
                NoSqlFullSupport.eq("N/A", dragonflyKey.objectedEncodingString(), "encoding 降级 N/A");
                NoSqlFullSupport.eq("N/A", dragonflyKey.objectRefcountString(), "refcount 降级 N/A");
            });
        } finally {
            client.del(0, k);
            client.close();
        }
    }

    // ==================== 数据流转维度 ====================

    private static Map<String, String> seedDataflow(ShellDragonflyClient client, String prefix) {
        Map<String, String> before = new LinkedHashMap<>();
        client.set(0, prefix + "str", "中文 😀 <tag>&\"'\n第二行\tTab  ");
        before.put("str", "string|" + client.get(0, prefix + "str"));
        client.set(0, prefix + "json_as_str", "{\"中文\":\"值\"}");
        before.put("json_as_str", "string|" + client.get(0, prefix + "json_as_str"));
        client.lpush(0, prefix + "list", "a", "中文,逗号", "");
        before.put("list", "list");
        client.sadd(0, prefix + "set", "s1", "中文", "a,b");
        before.put("set", "set");
        Map<String, String> hash = new LinkedHashMap<>();
        hash.put("字段", "值<>&\"'");
        client.hmset(0, prefix + "hash", hash);
        before.put("hash", "hash|" + client.hget(0, prefix + "hash", "字段"));
        client.set(0, prefix + "ttl", "with-ttl");
        client.expire(0, prefix + "ttl", 120, null);
        before.put("ttl", "string|" + client.get(0, prefix + "ttl"));
        return before;
    }

    private static String snapshotDataflow(ShellDragonflyClient client, String prefix, String name) {
        String key = prefix + name;
        String type = client.type(0, key);
        if (type == null) {
            return null;
        }
        if ("string".equalsIgnoreCase(type)) {
            return "string|" + client.get(0, key);
        }
        if ("hash".equalsIgnoreCase(type)) {
            return "hash|" + client.hget(0, key, "字段");
        }
        return type;
    }

    private static void cleanPrefix(ShellDragonflyClient client, int db, String prefix) {
        Set<String> keys = client.allKeys(db, prefix + "*");
        if (keys != null && !keys.isEmpty()) {
            client.del(db, keys);
        }
    }

    private static void deleteQuietly(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException ex) {
            // 临时文件清理失败不影响测试结果
        }
    }

    @Test
    public void dataflowExportImportAndFormats() throws Throwable {
        if (!available) {
            return;
        }
        ShellDragonflyClient client = open();
        String prefix = "qa:full:dragonfly:flow:" + NoSqlFullSupport.suffix() + ":";
        Path tempDir = Files.createTempDirectory("dragonfly-dataflow-");
        try {
            Map<String, String> before = seedDataflow(client, prefix);
            for (String fmt : new String[]{"json", "csv", "xml"}) {
                Path file = tempDir.resolve("dragonfly_" + fmt + "." + fmt);
                ShellDragonflyDataExportHandler export = new ShellDragonflyDataExportHandler();
                export.setClient(client);
                export.setDatabase(0);
                export.setPattern(prefix + "*");
                export.setKeyTypes(Arrays.asList("string", "list", "set", "hash"));
                export.setRetainTTL(true);
                export.setFileType(fmt);
                export.charset(StandardCharsets.UTF_8.name());
                export.includeTitle(true);
                export.setBatchSize(3);
                export.filePath(file.toString());
                String scenario = "dataflow.export-import." + fmt;
                NoSqlFullSupport.check(ID, MATRIX, scenario, fmt + " 导出无异常且文件非空", () -> {
                    export.doAction();
                    assertTrue(fmt + " 导出文件应非空", Files.exists(file) && Files.size(file) > 0);
                });
                cleanPrefix(client, 0, prefix);
                ShellDragonflyDataImportHandler importHandler = new ShellDragonflyDataImportHandler();
                importHandler.setClient(client);
                importHandler.setFileType(fmt);
                importHandler.charset(StandardCharsets.UTF_8.name());
                importHandler.setRetainTTL(true);
                if ("csv".equals(fmt)) {
                    importHandler.dataRowStarts(2);
                }
                importHandler.filePath(file.toString());
                NoSqlFullSupport.check(ID, MATRIX, scenario, fmt + " 导入无异常", importHandler::doAction);
                NoSqlFullSupport.check(ID, MATRIX, scenario, fmt + " 往返：全类型键重建且内容一致", () -> {
                    for (Map.Entry<String, String> entry : before.entrySet()) {
                        assertTrue(fmt + " 键应重建: " + entry.getKey(),
                                client.exists(0, prefix + entry.getKey()));
                        assertEquals(fmt + " 内容往返不一致: " + entry.getKey(), entry.getValue(),
                                snapshotDataflow(client, prefix, entry.getKey()));
                    }
                    Long ttl = client.ttl(0, prefix + "ttl");
                    assertTrue(fmt + " TTL 应保留: " + ttl, ttl != null && ttl > 0);
                });
                cleanPrefix(client, 0, prefix);
                seedDataflow(client, prefix);
            }
        } finally {
            cleanPrefix(client, 0, prefix);
            try (Stream<Path> stream = Files.walk(tempDir)) {
                stream.sorted(Comparator.reverseOrder()).forEach(DragonflyFullMatrixTest::deleteQuietly);
            } catch (IOException ex) {
                // 临时目录清理失败不影响测试结果
            }
            client.close();
        }
    }

    @Test
    public void dataflowTransport() throws Throwable {
        if (!available) {
            return;
        }
        ShellDragonflyClient client = open();
        String prefix = "qa:full:dragonfly:transport:" + NoSqlFullSupport.suffix() + ":";
        try {
            client.set(0, prefix + "tkey", "transport-value");
            ShellDragonflyDataTransportHandler transport = new ShellDragonflyDataTransportHandler();
            transport.setSourceClient(client);
            transport.setTargetClient(client);
            transport.setSourceDatabase(0);
            transport.setTargetDatabase(1);
            transport.setKeyTypes(Arrays.asList("string"));
            transport.setPattern(prefix + "*");
            transport.setExistsPolicy("overwrite");
            NoSqlFullSupport.check(ID, MATRIX, "dataflow.transport", "跨库传输无异常", transport::doAction);
            NoSqlFullSupport.check(ID, MATRIX, "dataflow.transport", "跨库传输后目标库键可读", () -> {
                assertTrue("目标库应存在传输键", client.exists(1, prefix + "tkey"));
                assertEquals("目标库键值", "transport-value", client.get(1, prefix + "tkey"));
            });
        } finally {
            cleanPrefix(client, 0, prefix);
            cleanPrefix(client, 1, prefix);
            client.close();
        }
    }
}
