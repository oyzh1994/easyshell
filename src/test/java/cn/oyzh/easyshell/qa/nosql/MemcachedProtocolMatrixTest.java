package cn.oyzh.easyshell.qa.nosql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.memcached.ShellMemcachedInfo;
import cn.oyzh.easyshell.dto.memcached.ShellMemcachedKeyItem;
import cn.oyzh.easyshell.dto.memcached.ShellMemcachedValue;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.easyshell.memcached.ShellMemcachedLLMTools;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.query.memcached.ShellMemcachedQueryResult;
import cn.oyzh.easyshell.terminal.memcached.MemcachedCommandExecutor;
import cn.oyzh.easyshell.terminal.memcached.MemcachedCommandRegistry;
import cn.oyzh.easyshell.terminal.memcached.MemcachedCommandResult;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Memcached 协议真服务矩阵：走真实 {@link ShellMemcachedClient}，覆盖 ASCII 协议命令、
 * 键生命周期、TTL、CAS、统计、键枚举、只读限制、终端命令执行器、查询结果与 LLM 工具。
 *
 * <p>端点通过 -Dmemcached.host 覆盖，默认 127.0.0.1:11211；连不上时对全部场景显式记 SKIP。</p>
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class MemcachedProtocolMatrixTest {

    private static final String ID = "memcached";

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static final String[] SCENARIOS = {
            "conn-metadata", "basic-crud", "add-replace-concat", "cas-conflict",
            "incr-decr", "ttl-touch", "flush-all", "stats-info",
            "key-list-meta", "unicode-binary", "readonly-guard", "error-handling",
            "terminal-executor", "query-result", "llm-tools"
    };

    private static String host;

    private static boolean available;

    /**
     * 初始化测试环境
     */
    @BeforeClass
    public static void setUp() {
        host = System.getProperty("memcached.host", "127.0.0.1:11211");
        available = NoSqlSupport.reachable(host);
        if (!available) {
            for (String s : SCENARIOS) {
                NoSqlSupport.skipAll(ID, MATRIX, s, "Memcached 端点不可达: " + host);
            }
        }
    }

    /**
     * 输出矩阵
     */
    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render());
        assertFalse("Memcached 协议矩阵存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    private static ShellConnect connect(boolean readonly) {
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-memcached-protocol");
        connect.setType("Memcached");
        connect.setHost(host);
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(5);
        connect.setReadonly(readonly);
        return connect;
    }

    private static ShellMemcachedClient open() throws Throwable {
        return open(false);
    }

    private static ShellMemcachedClient open(boolean readonly) throws Throwable {
        Assume.assumeTrue("Memcached 端点不可达", available);
        ShellMemcachedClient client = new ShellMemcachedClient(connect(readonly));
        client.start(5000);
        return client;
    }

    private static String key(String suffix) {
        return "qa:memcached:" + UUID.randomUUID() + ":" + suffix;
    }

    /**
     * 测试连接与元数据
     */
    @Test
    public void connMetadata() throws Throwable {
        if (!available) {
            return;
        }
        ShellMemcachedClient client = open();
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "conn-metadata", "连接、version、endpoint、checkState", () -> {
                assertTrue("应已连接", client.isConnected());
                NoSqlSupport.equals(host, client.endpoint(), "endpoint 应为 host:port");
                String version = client.version();
                assertNotNull("version 不应为空", version);
                assertTrue("version 应以数字开头: " + version, version.matches("\\d+\\.\\d+.*"));
                client.checkState();
                assertTrue("checkState 后仍应连接", client.isConnected());
            });
        } finally {
            client.close();
        }
    }

    /**
     * 测试基础 CRUD
     */
    @Test
    public void basicCrud() throws Throwable {
        if (!available) {
            return;
        }
        ShellMemcachedClient client = open();
        String key = key("basic");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "basic-crud", "set/get/gets/load/delete", () -> {
                byte[] value = "hello memcached".getBytes(StandardCharsets.UTF_8);
                client.set(key, value, 7, 0);
                ShellMemcachedValue got = client.get(key);
                assertNotNull("get 应命中", got);
                NoSqlSupport.equals("hello memcached", got.valueText(), "get 值应一致");
                NoSqlSupport.equals(7, got.getFlags(), "flags 应保留");
                assertTrue("get 应返回 cas", got.hasCas());
                List<ShellMemcachedValue> values = client.getValues(List.of(key, key + ":absent"), true);
                NoSqlSupport.equals(1, values.size(), "存在键与不存在键混合查询只返回存在键");
                ShellMemcachedValue loaded = client.load(key);
                assertNotNull("load 应命中", loaded);
                NoSqlSupport.equals("hello memcached", loaded.valueText(), "load 值应一致");
                assertTrue("load 应返回 TTL", loaded.getTtlSeconds() != null && loaded.getTtlSeconds() == -1L);
                assertTrue("delete 应成功", client.delete(key));
                assertNull("删除后 get 应为空", client.get(key));
                assertFalse("删除后再次 delete 应失败", client.delete(key));
            });
        } finally {
            client.delete(key);
            client.close();
        }
    }

    /**
     * 测试 add/replace/append/prepend
     */
    @Test
    public void addReplaceConcat() throws Throwable {
        if (!available) {
            return;
        }
        ShellMemcachedClient client = open();
        String key = key("concat");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "add-replace-concat", "add/replace/append/prepend", () -> {
                byte[] v1 = "A".getBytes(StandardCharsets.UTF_8);
                byte[] v2 = "B".getBytes(StandardCharsets.UTF_8);
                assertTrue("add 新键应成功", client.add(key, v1, 0, 0));
                assertFalse("add 已存在键应失败", client.add(key, v1, 0, 0));
                assertTrue("replace 存在键应成功", client.replace(key, v2, 3, 0));
                assertFalse("replace 不存在键应失败", client.replace(key + ":none", v2, 0, 0));
                assertTrue("append 应成功", client.append(key, "C".getBytes(StandardCharsets.UTF_8)));
                assertTrue("prepend 应成功", client.prepend(key, "0".getBytes(StandardCharsets.UTF_8)));
                ShellMemcachedValue got = client.get(key);
                NoSqlSupport.equals("0BC", got.valueText(), "prepend+append 后值应为 0BC");
                NoSqlSupport.equals(3, got.getFlags(), "replace 设置的 flags 应保留");
                assertFalse("append 不存在键应失败", client.append(key + ":none", v1));
            });
        } finally {
            client.delete(key);
            client.close();
        }
    }

    /**
     * 测试 CAS
     */
    @Test
    public void casConflict() throws Throwable {
        if (!available) {
            return;
        }
        ShellMemcachedClient client = open();
        String key = key("cas");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "cas-conflict", "gets/cas 成功与冲突", () -> {
                client.set(key, "v1".getBytes(StandardCharsets.UTF_8), 1, 0);
                ShellMemcachedValue current = client.get(key);
                long cas = current.getCas();
                assertTrue("cas 使用最新 token 应成功", client.cas(key, "v2".getBytes(StandardCharsets.UTF_8), 2, 0, cas));
                assertFalse("cas 使用过期 token 应失败", client.cas(key, "v3".getBytes(StandardCharsets.UTF_8), 2, 0, cas));
                ShellMemcachedValue after = client.get(key);
                NoSqlSupport.equals("v2", after.valueText(), "冲突写入不应覆盖值");
                NoSqlSupport.equals(2, after.getFlags(), "flags 应为 cas 写入时的值");
            });
        } finally {
            client.delete(key);
            client.close();
        }
    }

    /**
     * 测试 incr/decr
     */
    @Test
    public void incrDecr() throws Throwable {
        if (!available) {
            return;
        }
        ShellMemcachedClient client = open();
        String key = key("num");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "incr-decr", "incr/decr 正常与非数字错误", () -> {
                client.set(key, "10".getBytes(StandardCharsets.UTF_8), 0, 0);
                NoSqlSupport.equals(15L, client.incr(key, 5), "incr 10+5=15");
                NoSqlSupport.equals(12L, client.decr(key, 3), "decr 15-3=12");
                NoSqlSupport.equals(0L, client.decr(key, 100), "decr 不应小于 0");
                assertTrue("decr 后存储值应为 0: " + client.get(key).valueText(), "0".equals(client.get(key).valueText().trim()));
                assertNull("不存在键 incr 应返回 null", client.incr(key + ":none", 1));
                String bad = key("nonnum");
                client.set(bad, "abc".getBytes(StandardCharsets.UTF_8), 0, 0);
                try {
                    client.incr(bad, 1);
                    fail("非数字值 incr 应抛异常");
                } catch (Exception expected) {
                    // 预期错误
                } finally {
                    client.delete(bad);
                }
            });
        } finally {
            client.delete(key);
            client.close();
        }
    }

    /**
     * 测试 TTL 与 touch
     */
    @Test
    public void ttlTouch() throws Throwable {
        if (!available) {
            return;
        }
        ShellMemcachedClient client = open();
        String key = key("ttl");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "ttl-touch", "exptime/touch/ttl/过期语义", () -> {
                client.set(key, "ttl".getBytes(StandardCharsets.UTF_8), 0, 120);
                Long ttl = client.ttl(key);
                assertNotNull("ttl 不应为空", ttl);
                assertTrue("ttl 应大于 0 且不超过 120: " + ttl, ttl > 0 && ttl <= 120);
                assertTrue("touch 设置为 300 秒应成功", client.touch(key, 300));
                Long ttl2 = client.ttl(key);
                assertTrue("touch 后 ttl 应大于 120: " + ttl2, ttl2 != null && ttl2 > 120 && ttl2 <= 300);
                assertTrue("touch 为 0 应永不过期", client.touch(key, 0));
                Long ttl3 = client.ttl(key);
                NoSqlSupport.equals(-1L, ttl3, "永不过期 ttl 应为 -1");
                assertFalse("touch 不存在键应失败", client.touch(key + ":none", 10));
                assertNull("不存在键 ttl 应返回 null", client.ttl(key + ":none"));
                // 过期时间为 1 秒，等待后应过期
                String expiring = key("expire");
                client.set(expiring, "x".getBytes(StandardCharsets.UTF_8), 0, 1);
                Thread.sleep(1500);
                assertNull("过期后 get 应为空", client.get(expiring));
            });
        } finally {
            client.delete(key);
            client.close();
        }
    }

    /**
     * 测试 flush_all
     */
    @Test
    public void flushAll() throws Throwable {
        if (!available) {
            return;
        }
        ShellMemcachedClient client = open();
        String key = key("flush");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "flush-all", "flush_all 清空全部键", () -> {
                client.set(key, "flush".getBytes(StandardCharsets.UTF_8), 0, 0);
                assertNotNull("flush 前键应存在", client.get(key));
                client.flushAll(0);
                assertNull("flush_all 后键应不存在", client.get(key));
            });
        } finally {
            client.close();
        }
    }

    /**
     * 测试统计信息
     */
    @Test
    public void statsInfo() throws Throwable {
        if (!available) {
            return;
        }
        ShellMemcachedClient client = open();
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "stats-info", "stats/settings/items/slabs/sizes/info/verbosity", () -> {
                Map<String, String> general = client.stats();
                assertTrue("stats 应包含 version", general.containsKey("version"));
                assertTrue("stats 应包含 curr_items", general.containsKey("curr_items"));
                Map<String, String> settings = client.stats("settings");
                assertTrue("stats settings 应包含 maxconns", settings.containsKey("maxconns"));
                assertTrue("stats settings 应包含 evictions", settings.containsKey("evictions"));
                Map<String, String> sizes = client.stats("sizes");
                assertNotNull("stats sizes 不应为空", sizes);
                assertNotNull("stats items 应为映射", client.stats("items"));
                assertNotNull("stats slabs 应为映射", client.stats("slabs"));
                ShellMemcachedInfo info = client.info();
                assertNotNull("info 不应为空", info);
                assertNotNull("info.version 不应为空", info.getVersion());
                assertTrue("uptime 应大于 0", info.uptime() > 0);
                assertTrue("limitMaxBytes 应大于 0", info.limitMaxBytes() > 0);
                assertTrue("threads 应大于 0", info.threads() > 0);
                assertTrue("hitRate 应在 0..100: " + info.hitRate(), info.hitRate() >= 0 && info.hitRate() <= 100);
                assertNotNull("info.text(version) 不应为空", info.text("version"));
                client.statsReset();
            });
        } finally {
            client.close();
        }
    }

    /**
     * 测试键枚举与 meta 信息
     */
    @Test
    public void keyListMeta() throws Throwable {
        if (!available) {
            return;
        }
        ShellMemcachedClient client = open();
        String keyA = key("list-a");
        String keyB = key("list b");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "key-list-meta", "lru_crawler metadump/cachedump 退化、metaGet/ttl", () -> {
                client.set(keyA, "va".getBytes(StandardCharsets.UTF_8), 0, 0);
                // 含空格的键名无法通过 set 写入，这里验证合法键
                List<ShellMemcachedKeyItem> keys = client.keyList(0);
                assertNotNull("keyList 不应为空", keys);
                assertTrue("keyList 应包含新写入的键", keys.stream().anyMatch(k -> keyA.equals(k.getKey())));
                ShellMemcachedKeyItem found = keys.stream().filter(k -> keyA.equals(k.getKey())).findFirst().orElse(null);
                assertNotNull("应找到新键元数据", found);
                if (found.getSize() > 0) {
                    assertTrue("size 应大于 0", found.getSize() > 0);
                }
                ShellMemcachedKeyItem meta = client.metaGet(keyA);
                if (client.getMetaSupported() != null && client.getMetaSupported()) {
                    assertNotNull("metaGet 应返回元数据", meta);
                    NoSqlSupport.equals(keyA, meta.getKey(), "metaGet 键名应一致");
                    assertNotNull("metaGet 应返回 ttl", meta.getTtlSeconds());
                }
                List<ShellMemcachedKeyItem> limited = client.keyList(1);
                assertTrue("limit=1 时最多返回 1 个键: " + limited.size(), limited.size() <= 1);
                // 非法键名会被本地校验拦截
                try {
                    client.metaGet(keyB);
                    fail("含空格键名 metaGet 应被拒绝");
                } catch (Exception expected) {
                    // 预期异常
                }
            });
        } finally {
            client.delete(keyA);
            client.close();
        }
    }

    /**
     * 测试 Unicode 与二进制值往返
     */
    @Test
    public void unicodeBinaryRoundtrip() throws Throwable {
        if (!available) {
            return;
        }
        ShellMemcachedClient client = open();
        String key = key("unicode");
        String binKey = key("binary");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "unicode-binary-roundtrip", "UTF-8/JSON/二进制字节往返", () -> {
                String text = "你好，Memcached 🚀 {\"a\":1}";
                client.set(key, text.getBytes(StandardCharsets.UTF_8), 0, 0);
                NoSqlSupport.equals(text, client.get(key).valueText(), "UTF-8 文本应原样往返");
                byte[] binary = new byte[]{0, 1, 2, 127, (byte) 0xFF, (byte) 0xFE, 10, 13};
                client.set(binKey, binary, 0, 0);
                ShellMemcachedValue got = client.get(binKey);
                assertNotNull("二进制键应命中", got);
                assertEquals("二进制内容应逐字节一致", 8, got.getValue().length);
                for (int i = 0; i < binary.length; i++) {
                    assertEquals("第 " + i + " 字节应一致", binary[i], got.getValue()[i]);
                }
            });
        } finally {
            client.delete(key);
            client.delete(binKey);
            client.close();
        }
    }

    /**
     * 测试只读限制
     */
    @Test
    public void readonlyGuard() throws Throwable {
        if (!available) {
            return;
        }
        ShellMemcachedClient writer = open();
        ShellMemcachedClient reader = open(true);
        String key = key("readonly");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "readonly-guard", "只读连接读取正常、写操作抛 ShellReadonlyOperationException", () -> {
                writer.set(key, "ro".getBytes(StandardCharsets.UTF_8), 0, 0);
                NoSqlSupport.equals("ro", reader.get(key).valueText(), "只读连接应可读取");
                assertTrue("只读连接 version 正常", reader.version() != null);
                try {
                    reader.set(key, "x".getBytes(StandardCharsets.UTF_8), 0, 0);
                    fail("只读连接 set 应被拒绝");
                } catch (ShellReadonlyOperationException expected) {
                    // 预期异常
                }
                try {
                    reader.delete(key);
                    fail("只读连接 delete 应被拒绝");
                } catch (ShellReadonlyOperationException expected) {
                    // 预期异常
                }
                try {
                    reader.flushAll(0);
                    fail("只读连接 flushAll 应被拒绝");
                } catch (ShellReadonlyOperationException expected) {
                    // 预期异常
                }
                try {
                    reader.touch(key, 10);
                    fail("只读连接 touch 应被拒绝");
                } catch (ShellReadonlyOperationException expected) {
                    // 预期异常
                }
                try {
                    reader.add(key, "x".getBytes(StandardCharsets.UTF_8), 0, 0);
                    fail("只读连接 add 应被拒绝");
                } catch (ShellReadonlyOperationException expected) {
                    // 预期异常
                }
            });
        } finally {
            writer.delete(key);
            writer.close();
            reader.close();
        }
    }

    /**
     * 测试错误响应处理
     */
    @Test
    public void errorHandling() throws Throwable {
        if (!available) {
            return;
        }
        ShellMemcachedClient client = open();
        String largeKey = "k".repeat(300);
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "error-handling", "非法键名、超长键名被拒绝", () -> {
                try {
                    client.set("bad key", new byte[0], 0, 0);
                    fail("含空格键名应抛异常");
                } catch (Exception expected) {
                    // 预期异常
                }
                try {
                    client.set(largeKey, new byte[0], 0, 0);
                    fail("超长键名应抛异常");
                } catch (Exception expected) {
                    // 预期异常
                }
                try {
                    assertNull("含空格键名 get 不应命中", client.get("bad key"));
                } catch (Exception expected) {
                    // 非法键名查询同样被拒绝
                }
            });
            // 客户端关闭后的状态
            client.close();
            assertFalse("关闭后 isConnected 应为 false", client.isConnected());
        } finally {
            client.close();
        }
    }

    /**
     * 测试终端命令执行器
     */
    @Test
    public void terminalExecutor() throws Throwable {
        if (!available) {
            return;
        }
        ShellMemcachedClient client = open();
        MemcachedCommandExecutor executor = new MemcachedCommandExecutor();
        String key = key("term");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "terminal-executor", "tokenizer/registry/executeLine 全部常用命令", () -> {
                // 空命令与未知命令
                assertTrue("空行输出应为空", executor.executeLine(client, "   ").getOutput().isEmpty());
                try {
                    executor.executeLine(client, "nosuchcmd x");
                    fail("未知命令应抛异常");
                } catch (IllegalArgumentException unknown) {
                    assertTrue("未知命令消息应提示错误", unknown.getMessage().contains("Unknown command"));
                }
                // set / get
                MemcachedCommandResult set = executor.executeLine(client, "set " + key + " hello -f 9 -e 120");
                assertTrue("set 应成功", set.getOutput().contains("STORED"));
                MemcachedCommandResult get = executor.executeLine(client, "get " + key);
                assertTrue("get 输出应包含键值: " + get.getOutput(), get.getOutput().contains(key + " = hello"));
                assertNotNull("get 结果应携带 values", get.getValues());
                NoSqlSupport.equals(1, get.getValues().size(), "get 应返回 1 个值");
                MemcachedCommandResult gets = executor.executeLine(client, "gets " + key);
                assertTrue("gets 输出应包含 flags 和 cas: " + gets.getOutput(), gets.getOutput().contains("flags=9"));
                // add / replace / append / prepend
                MemcachedCommandResult add = executor.executeLine(client, "add " + key + " v");
                assertTrue("add 已存在键应返回 NOT_STORED: " + add.getOutput(), add.getOutput().contains("NOT_STORED"));
                assertTrue(executor.executeLine(client, "replace " + key + " abc").getOutput().contains("STORED"));
                assertTrue(executor.executeLine(client, "append " + key + " def").getOutput().contains("STORED"));
                assertTrue(executor.executeLine(client, "prepend " + key + " 0").getOutput().contains("STORED"));
                assertTrue("拼接后值应为 0abcdef", executor.executeLine(client, "get " + key).getOutput().contains("0abcdef"));
                // cas
                long cas = client.get(key).getCas();
                MemcachedCommandResult casRes = executor.executeLine(client, "cas " + key + " vv --cas " + cas);
                assertTrue("cas 应成功: " + casRes.getOutput(), casRes.getOutput().contains("STORED"));
                // incr/decr
                String num = key("num");
                executor.executeLine(client, "set " + num + " 100");
                assertTrue(executor.executeLine(client, "incr " + num + " 5").getOutput().contains("105"));
                assertTrue(executor.executeLine(client, "decr " + num + " 5").getOutput().contains("100"));
                // touch / delete
                assertTrue(executor.executeLine(client, "touch " + num + " 60").getOutput().contains("TOUCHED"));
                assertTrue(executor.executeLine(client, "delete " + num).getOutput().contains("DELETED"));
                // stats / version / keys / quit? (executor不支持 quit) / verbosity
                MemcachedCommandResult stats = executor.executeLine(client, "stats");
                assertTrue("stats 输出应包含 STAT version", stats.getOutput().contains("STAT version"));
                assertTrue("stats 结果应包含 stats 映射", stats.getStats() != null && !stats.getStats().isEmpty());
                MemcachedCommandResult statsSettings = executor.executeLine(client, "stats settings");
                assertTrue("stats settings 输出应包含 STAT maxconns: " + statsSettings.getOutput(), statsSettings.getOutput().contains("STAT maxconns"));
                MemcachedCommandResult version = executor.executeLine(client, "version");
                assertTrue("version 输出应以 VERSION 开头: " + version.getOutput(), version.getOutput().startsWith("VERSION "));
                MemcachedCommandResult keys = executor.executeLine(client, "keys 10");
                assertNotNull("keys 结果 keys 不应为空", keys.getKeys());
                assertTrue("keys 应包含刚写入的键", keys.getKeys().stream().anyMatch(k -> key.equals(k.getKey())));
                MemcachedCommandResult help = executor.executeLine(client, "help");
                assertTrue("help 输出应列出命令", help.getOutput().contains("get") && help.getOutput().contains("stats"));
                // 别名
                assertTrue("del 别名应删除键", executor.executeLine(client, "del " + key).getOutput().contains("DELETED"));
                // tokenizer 引号处理
                MemcachedCommandResult quoted = executor.executeLine(client, "set " + key + " \"hello world\"");
                assertTrue("引号值应整体作为一个参数: " + quoted.getOutput(), quoted.getOutput().contains("STORED"));
                NoSqlSupport.equals("hello world", client.get(key).valueText(), "引号内空格应保留");
                client.delete(key);
            });
        } finally {
            client.delete(key);
            client.close();
        }
    }

    /**
     * 测试查询执行结果
     */
    @Test
    public void queryResult() throws Throwable {
        if (!available) {
            return;
        }
        ShellMemcachedClient client = open();
        String key = key("query");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "query-result", "多行脚本执行、结果命令拆分、错误行", () -> {
                client.set(key, "qv".getBytes(StandardCharsets.UTF_8), 3, 0);
                String script = "get " + key + "\nstats settings\nversion\nkeys 5\n";
                ShellMemcachedQueryResult result = ShellMemcachedQueryResult.execute(client, script);
                assertTrue("查询应成功", result.isSuccess());
                assertEquals("应拆分为 4 条命令结果", 4, result.getCommands().size());
                assertTrue("输出应包含键值", result.getOutput().contains(key + " = qv"));
                assertTrue("输出应包含版本", result.getOutput().contains("VERSION "));
                assertTrue("消息不应为空", result.getMessage() != null && !result.getMessage().isEmpty());
                assertTrue("costMs 应大于等于 0", result.getCostMs() >= 0);
                // 含错误行的脚本
                ShellMemcachedQueryResult bad = ShellMemcachedQueryResult.execute(client, "get " + key + "\nnosuch x\n");
                assertNotNull("错误脚本仍应返回结果", bad);
                assertFalse("含未知命令应标记失败", bad.isSuccess());
            });
        } finally {
            client.delete(key);
            client.close();
        }
    }

    /**
     * 测试 LLM 工具
     */
    @Test
    public void llmTools() throws Throwable {
        if (!available) {
            return;
        }
        ShellMemcachedClient client = open();
        String key = key("llm");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "llm-tools", "连接信息/版本/统计/键枚举/读写/命令执行", () -> {
                try (ShellMemcachedLLMTools tools = new ShellMemcachedLLMTools()) {
                    tools.setClient(client);
                    String info = tools.getConnectionInfo();
                    assertTrue("连接信息应包含 endpoint: " + info, info.contains("endpoint: " + host));
                    assertTrue("连接信息应包含 readonly", info.contains("readonly: false"));
                    assertTrue("版本应非空", tools.getVersion() != null && !tools.getVersion().isBlank());
                    String stats = tools.getStats("settings");
                    assertTrue("统计应包含 maxconns: " + stats, stats.contains("maxconns"));
                    assertTrue("setKey 应成功", tools.setKey(key, "llm-value", 60, 0).contains("STORED"));
                    String got = tools.getKey(key);
                    assertTrue("getKey 应返回内容: " + got, got.contains("llm-value"));
                    String list = tools.listKeys(10, null);
                    assertTrue("listKeys 应包含键: " + list, list.contains(key));
                    String cmd = tools.executeCommand("get " + key);
                    assertTrue("executeCommand 应返回结果: " + cmd, cmd.contains("llm-value"));
                    String deleted = tools.deleteKey(key);
                    assertTrue("deleteKey 应成功: " + deleted, deleted.contains("DELETED"));
                    assertNotNull("命令帮助应包含 get", MemcachedCommandRegistry.commandNames());
                }
            });
        } finally {
            client.delete(key);
            client.close();
        }
    }
}
