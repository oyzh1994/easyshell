package cn.oyzh.easyshell.qa.nosql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.kvrocks.ShellKVRocksInfoProp;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.store.ShellConnectStore;
import cn.oyzh.easyshell.kvrocks.ShellKVRocksClient;
import cn.oyzh.easyshell.kvrocks.key.ShellKVRocksKey;
import cn.oyzh.easyshell.kvrocks.ShellKVRocksKeyType;
import cn.oyzh.easyshell.kvrocks.ShellKVRocksKeyUtil;
import cn.oyzh.easyshell.kvrocks.ShellKVRocksLLMTools;
import cn.oyzh.easyshell.terminal.kvrocks.KVRocksCommandRegistry;
import cn.oyzh.easyshell.terminal.kvrocks.KVRocksHelpCommandHandler;
import cn.oyzh.easyshell.util.kvrocks.ShellKVRocksCommandUtil;
import cn.oyzh.easyshell.util.kvrocks.ShellKVRocksVersionUtil;
import dev.langchain4j.agent.tool.Tool;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * KVRocks UI 业务与接线矩阵：覆盖界面资源引用的国际化键、FXML 文案键、连接接线
 * （类型判定/LLM 支持/外部类型映射/图标协议）、LLM 提示词与工具匹配，
 * 以及真实 KVRocks 服务上终端命令发现、服务器信息解析、键元数据与不支持命令门控。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class KVRocksUiBusinessMatrixTest {

    private static final String ID = "kvrocks-ui";

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static final String[] SCENARIOS = {
            "i18n-all-locales", "fxml-percent-keys", "connect-wiring",
            "llm-prompt-covers-tools",
            "live-terminal-command-discovery", "live-server-info-parse",
            "live-key-metadata", "live-unsupported-command-gating"
    };

    private static final List<String> LOCALES = List.of(
            "i18n_en.properties", "i18n_zh_CN.properties", "i18n_zh_TW.properties",
            "i18n_de.properties", "i18n_fr_FR.properties", "i18n_it_IT.properties",
            "i18n_ja_JP.properties", "i18n_ko_KR.properties");

    private static final List<String> FXML_DIRS = List.of(
            "tabs/kvrocks", "fxml/kvrocks", "fxml/connect/kvrocks", "popups/kvrocks");

    private static String host;

    private static boolean available;

    @BeforeClass
    public static void setUp() {
        host = System.getProperty("kvrocks.host", "127.0.0.1:16382");
        available = NoSqlSupport.reachable(host);
        if (!available) {
            for (String scenario : SCENARIOS) {
                if (scenario.startsWith("live-")) {
                    NoSqlSupport.skipAll(ID, MATRIX, scenario, "KVRocks 端点不可达: " + host);
                }
            }
        }
    }

    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render());
        assertFalse("KVRocks UI 业务矩阵存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    private static Properties loadProps(String resource) throws Exception {
        Properties properties = new Properties();
        try (InputStream in = KVRocksUiBusinessMatrixTest.class.getClassLoader().getResourceAsStream(resource)) {
            assertNotNull("缺少资源: " + resource, in);
            properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        return properties;
    }

    @Test
    public void i18nAllLocales() {
        NoSqlSupport.checkThrows(ID, MATRIX, "i18n-all-locales", "8 语言均包含完整的 shell.kvrocks.* 键且非空", () -> {
            Properties en = loadProps("i18n_en.properties");
            List<String> enKeys = en.stringPropertyNames().stream()
                    .filter(k -> k.startsWith("shell.kvrocks.")).sorted().toList();
            assertEquals("en 应包含 150 个 kvrocks 键", 150, enKeys.size());
            for (String locale : LOCALES) {
                Properties props = loadProps(locale);
                List<String> keys = props.stringPropertyNames().stream()
                        .filter(k -> k.startsWith("shell.kvrocks.")).sorted().toList();
                assertEquals(locale + " 缺少或多出 kvrocks 键", enKeys, keys);
                for (String key : keys) {
                    String value = props.getProperty(key);
                    assertNotNull(locale + " 键值为空: " + key, value);
                    assertFalse(locale + " 键值为空白: " + key, value.isBlank());
                }
            }
        });
    }

    @Test
    public void fxmlPercentKeys() {
        NoSqlSupport.checkThrows(ID, MATRIX, "fxml-percent-keys", "kvrocks 相关 FXML 引用的 %key 均存在于 8 语言资源", () -> {
            Properties en = loadProps("i18n_en.properties");
            Properties zh = loadProps("i18n_zh_CN.properties");
            Pattern pattern = Pattern.compile("%([A-Za-z][A-Za-z0-9_.]*)");
            List<Path> files = new ArrayList<>();
            for (String dir : FXML_DIRS) {
                Path path = Path.of("src/main/resources", dir);
                assertTrue("FXML 目录不存在: " + path, Files.isDirectory(path));
                try (Stream<Path> stream = Files.walk(path)) {
                    stream.filter(p -> p.toString().endsWith(".fxml")).forEach(files::add);
                }
            }
            assertTrue("应扫描到 kvrocks FXML 文件: " + files.size(), files.size() >= 40);
            for (Path file : files) {
                String content = Files.readString(file, StandardCharsets.UTF_8);
                Matcher matcher = pattern.matcher(content);
                while (matcher.find()) {
                    String key = matcher.group(1);
                    if (key.startsWith("base.")) {
                        continue;
                    }
                    assertTrue(file + " 引用的键在 en 缺失: " + key, en.containsKey(key));
                    assertTrue(file + " 引用的键在 zh_CN 缺失: " + key, zh.containsKey(key));
                }
            }
        });
    }

    @Test
    public void connectWiring() {
        NoSqlSupport.checkThrows(ID, MATRIX, "connect-wiring", "类型判定、LLM 支持、外部类型映射与工具注册接线", () -> {
            ShellConnect connect = new ShellConnect();
            connect.setType(ShellPrototype.KVROCKS);
            assertTrue("isKVRocksType 应为 true", connect.isKVRocksType());
            assertFalse("KVRocks 不应判定为 Redis", connect.isRedisType());
            assertFalse("KVRocks 不应判定为 Valkey", connect.isValkeyType());
            assertTrue("kvrocks 应支持 LLM", ShellConnectStore.isLLMSupported(connect));

            ShellConnect other = new ShellConnect();
            other.setType("Redis");
            assertFalse("redis 不应判定为 kvrocks", other.isKVRocksType());
            connect.setType("redis");
            assertFalse("小写 redis 判定不应误伤", connect.isKVRocksType());
            connect.setType("kvrocks");
            assertTrue("小写 kvrocks 应大小写不敏感识别", connect.isKVRocksType());
            connect.setType(ShellPrototype.KVROCKS);

            // 外部类型映射（DBX）应识别 kvrocks -> KVRocks/6666
            Class<?> mapper = Class.forName("cn.oyzh.easyshell.data.internal.ShellExternalTypeMapper");
            Method resolve = mapper.getDeclaredMethod("resolveDbxType", String.class, String.class);
            resolve.setAccessible(true);
            Object spec = resolve.invoke(null, "kvrocks", null);
            assertNotNull("DBX 类型 kvrocks 应可映射", spec);
            Method prototype = spec.getClass().getDeclaredMethod("prototype");
            prototype.setAccessible(true);
            Method defaultPort = spec.getClass().getDeclaredMethod("defaultPort");
            defaultPort.setAccessible(true);
            assertEquals(ShellPrototype.KVROCKS, prototype.invoke(spec));
            assertEquals(6666, defaultPort.invoke(spec));

            // 图标协议：fx-plus KVRocksSVGGlyph 可用且资源存在
            Class<?> glyphClass = Class.forName("cn.oyzh.fx.plus.gui.svg.glyph.protol.KVRocksSVGGlyph");
            assertNotNull("KVRocksSVGGlyph 类应存在", glyphClass);
            try (InputStream svg = KVRocksUiBusinessMatrixTest.class.getClassLoader().getResourceAsStream("fx-svg/protol/kvrocks.svg")) {
                assertNotNull("KVRocks.svg 资源应存在", svg);
                assertTrue("KVRocks.svg 应非空", svg.readAllBytes().length > 0);
            }
        });
    }

    @Test
    public void llmPromptCoversTools() {
        NoSqlSupport.checkThrows(ID, MATRIX, "llm-prompt-covers-tools", "LLM 提示词中提及全部 @Tool 工具名且不含 redis 前缀残留", () -> {
            String prompt;
            try (InputStream in = KVRocksUiBusinessMatrixTest.class.getClassLoader().getResourceAsStream("llm/kvrocks_tool.txt")) {
                assertNotNull("缺少 llm/kvrocks_tool.txt", in);
                prompt = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
            int count = 0;
            for (Method method : ShellKVRocksLLMTools.class.getDeclaredMethods()) {
                Tool tool = method.getAnnotation(Tool.class);
                if (tool != null) {
                    count++;
                    assertTrue("提示词未提及工具: " + tool.name(), prompt.contains(tool.name()));
                }
            }
            assertEquals("应有 8 个 kvrocks LLM 工具", 8, count);
            assertFalse("提示词不应残留 redis_ 工具名", prompt.contains("redis_"));
            try (InputStream in = KVRocksUiBusinessMatrixTest.class.getClassLoader().getResourceAsStream("llm/internal_protocols.txt")) {
                assertNotNull(in);
                String protocols = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                assertTrue("internal_protocols 应包含 KVRocks 说明", protocols.contains("KVRocks"));
            }
        });
    }

    private static ShellKVRocksClient open() {
        Assume.assumeTrue("KVRocks 端点不可达", available);
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-kvrocks-ui");
        connect.setType(ShellPrototype.KVROCKS);
        connect.setHost(host);
        connect.setUser(System.getProperty("kvrocks.user", ""));
        connect.setPassword(System.getProperty("kvrocks.password", "123456"));
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(8);
        connect.setReadonly(false);
        ShellKVRocksClient client = new ShellKVRocksClient(connect);
        client.startDatabase(0);
        return client;
    }

    @Test
    public void liveTerminalCommandDiscovery() throws Throwable {
        if (!available) return;
        ShellKVRocksClient client = open();
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "live-terminal-command-discovery",
                    "COMMAND/COMMAND INFO 动态发现命令注册表并渲染 help", () -> {
                        KVRocksCommandRegistry registry = KVRocksCommandRegistry.load(client);
                        assertFalse("命令注册表不应为空", registry.commands().isEmpty());
                        List<String> names = registry.commandNames();
                        assertTrue("应发现 GET 命令", names.stream().anyMatch(n -> n.equalsIgnoreCase("get")));
                        assertTrue("应发现 SET 命令", names.stream().anyMatch(n -> n.equalsIgnoreCase("set")));
                        String help = KVRocksHelpCommandHandler.render("help GET", registry, "\n");
                        assertTrue("help GET 应包含 usage: " + help,
                                help.toUpperCase().startsWith("GET"));
                        assertTrue("未知命令帮助应有提示",
                                KVRocksHelpCommandHandler.render("help __NO_SUCH__", registry, "\n").contains("Unknown command"));
                    });
        } finally {
            client.close();
        }
    }

    @Test
    public void liveServerInfoParse() throws Throwable {
        if (!available) return;
        ShellKVRocksClient client = open();
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "live-server-info-parse",
                    "首页/服务端页 INFO 解析与 ROLE 回退、命令可用性标记", () -> {
                        ShellKVRocksInfoProp prop = new ShellKVRocksInfoProp();
                        prop.parse(client.info(null));
                        assertNotNull(prop.getKVRocksVersion());
                        assertTrue("展示版本应为 KVRocks 2.17.0: " + prop.getKVRocksVersion(),
                                prop.getKVRocksVersion().contains("2.17.0"));
                        assertEquals("兼容版本应取 redis_version", "7.0.0", prop.getRedisVersion());
                        assertEquals("standalone", prop.getKVRocksMode());
                        assertTrue("connected_clients 应大于 0", prop.getConnectedClients() > 0);
                        assertTrue("uptime 应可解析", prop.getUptimeInSeconds() > 0);
                        assertTrue("total_commands_processed 应为非负数", prop.getTotalCommandsProcessed() >= 0);
                        assertNotNull("used_memory 应回退 used_memory_rss", prop.getUsedMemory());
                        assertNotNull("used_memory_human 应回退 used_memory_rss_human", prop.getUsedMemoryHuman());
                        assertEquals("ROLE 应返回 master", "master",
                                String.valueOf(client.role().getFirst()));
                        assertEquals("数据库数读取 CONFIG GET redis-databases", Integer.valueOf(16), client.databases());
                        assertTrue("PFADD 对 KVRocks 可用", ShellKVRocksVersionUtil.isCommandSupported(
                                client.getServerVersion(), "pfadd"));
                        assertTrue("GEOADD 对 KVRocks 兼容 7.0 可用", ShellKVRocksVersionUtil.isCommandSupported(
                                client.getServerVersion(), "geoadd"));
                        assertTrue("XADD 对 KVRocks 兼容 7.0 可用", ShellKVRocksVersionUtil.isCommandSupported(
                                client.getServerVersion(), "xadd"));
                        assertFalse("ACL 对 KVRocks 不可用", ShellKVRocksVersionUtil.isCommandSupported(
                                client.getServerVersion(), "acl"));
                        assertFalse("OBJECT ENCODING 对 KVRocks 不可用", ShellKVRocksVersionUtil.isCommandSupported(
                                client.getServerVersion(), "object encoding"));
                    });
        } finally {
            client.close();
        }
    }

    @Test
    public void liveKeyMetadata() throws Throwable {
        if (!available) return;
        ShellKVRocksClient client = open();
        String key = "qa:kvrocks:ui:meta:" + UUID.randomUUID();
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "live-key-metadata",
                    "键树元数据加载（类型/TTL/encoding）且编辑后 TTL 保留", () -> {
                        client.hset(0, key, "f1", "v1");
                        client.expire(0, key, 120, null);
                        ShellKVRocksKey kvrocksKey = ShellKVRocksKeyUtil.getKey(0, key, true, true, true, client);
                        assertNotNull("键元数据应加载", kvrocksKey);
                        assertEquals(ShellKVRocksKeyType.HASH, kvrocksKey.getType());
                        assertNotNull("TTL 应可读取", kvrocksKey.getTtl());
                        assertTrue("TTL 应为正数: " + kvrocksKey.getTtl(), kvrocksKey.getTtl() > 0);
                        assertNull("OBJECT ENCODING 不支持时编码应为 null", kvrocksKey.getObjectedEncoding());
                        assertEquals("N/A", kvrocksKey.objectedEncodingString());
                        // 模拟键编辑：修改字段值后原有 TTL 不应丢失
                        client.hset(0, key, "f2", "v2");
                        Long ttl = client.ttl(0, key);
                        assertNotNull(ttl);
                        assertTrue("编辑后 TTL 应保留: " + ttl, ttl > 0);
                        assertEquals("v2", client.hget(0, key, "f2"));
                    });
        } finally {
            client.del(0, key);
            client.close();
        }
    }

    @Test
    public void liveUnsupportedCommandGating() throws Throwable {
        if (!available) return;
        ShellKVRocksClient client = open();
        String key = "qa:kvrocks:ui:gate:" + UUID.randomUUID();
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "live-unsupported-command-gating",
                    "KVRocks MOVE/COPY 真实执行，OBJECT 能力门控与 metadata 容错", () -> {
                        client.set(0, key, "v");
                        long before = client.ttl(0, key);
                        assertTrue("COPY 应成功", client.copy(0, key, key + ":c", 0, true));
                        assertTrue("COPY 后目标键存在", client.exists(0, key + ":c"));
                        assertEquals("COPY 后 TTL 不变", before, client.ttl(0, key));
                        assertTrue("COPY 后源键仍存在", client.exists(0, key));
                        boolean moveRejected = false;
                        try {
                            client.move(key, 0, 1);
                        } catch (Exception ex) {
                            moveRejected = true;
                        }
                        assertTrue("MOVE 应按能力门控拒绝", moveRejected);
                        assertTrue("拒绝 MOVE 后源键仍存在", client.exists(0, key));
                        boolean copyDbRejected = false;
                        try {
                            client.copy(0, key, key + ":cross", 1, true);
                        } catch (Exception ex) {
                            copyDbRejected = true;
                        }
                        assertTrue("跨库 COPY 应按能力门控拒绝", copyDbRejected);
                        client.del(0, key + ":c");
                        Long memory = client.memoryUsage(0, key);
                        assertTrue("memoryUsage 应返回正数", memory != null && memory > 0);
                        assertNull("OBJECT ENCODING 不支持应返回 null", client.objectEncoding(0, key));
                        assertNull("OBJECT IDLETIME 不支持应返回 null", client.objectIdletime(0, key));
                        assertNull("OBJECT REFCOUNT 不支持应返回 null", client.objectRefcount(0, key));
                        assertNotNull("GET 命令在 KVRocks 命令清单存在", ShellKVRocksCommandUtil.getCommand("GET"));
                        assertTrue("GEO 命令面板可用",
                                ShellKVRocksVersionUtil.isCommandSupported(client.getServerVersion(), "geoadd"));
                        assertTrue("Stream 命令面板可用",
                                ShellKVRocksVersionUtil.isCommandSupported(client.getServerVersion(), "xadd"));
                        assertFalse("ACL 命令面板不可用",
                                ShellKVRocksVersionUtil.isCommandSupported(client.getServerVersion(), "acl"));
                        assertFalse("OBJECT ENCODING 面板不可用",
                                ShellKVRocksVersionUtil.isCommandSupported(client.getServerVersion(), "object encoding"));
                    });
        } finally {
            client.del(0, key);
            client.close();
        }
    }
}
