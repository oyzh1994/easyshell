package cn.oyzh.easyshell.qa.nosql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyClient;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyKeyUtil;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyLLMTools;
import cn.oyzh.easyshell.dragonfly.key.ShellDragonflyKey;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.store.ShellConnectStore;
import cn.oyzh.easyshell.terminal.dragonfly.DragonflyCommandDescriptor;
import cn.oyzh.easyshell.terminal.dragonfly.DragonflyCommandRegistry;
import cn.oyzh.easyshell.terminal.dragonfly.DragonflyHelpCommandHandler;
import dev.langchain4j.agent.tool.Tool;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.io.InputStream;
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
 * Dragonfly UI 业务与接线矩阵：8 语言国际化键、FXML 引用键、连接/引导页接线、
 * 驱动声明、LLM 提示词覆盖工具、终端帮助一致性，以及真实服务端上的键元数据容错与服务端页签数据解析。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class DragonflyUiBusinessMatrixTest {

    private static final String ID = "dragonfly-ui";

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static final String[] SCENARIOS = {
            "i18n-all-locales", "fxml-percent-keys", "connect-wiring", "driver-declaration",
            "llm-prompt-covers-tools", "terminal-help-consistency",
            "live-key-metadata-tolerance", "live-server-sections"
    };

    private static final List<String> LOCALES = List.of(
            "i18n_en.properties", "i18n_zh_CN.properties", "i18n_zh_TW.properties",
            "i18n_de.properties", "i18n_fr_FR.properties", "i18n_it_IT.properties",
            "i18n_ja_JP.properties", "i18n_ko_KR.properties");

    private static final List<String> FXML_DIRS = List.of(
            "tabs/dragonfly", "fxml/dragonfly", "popups/dragonfly", "fxml/connect/dragonfly");

    private static String host;

    private static String user;

    private static String password;

    private static boolean available;

    @BeforeClass
    public static void setUp() {
        host = System.getProperty("dragonfly.host", "127.0.0.1:16381");
        user = System.getProperty("dragonfly.user", "default");
        password = System.getProperty("dragonfly.password", "123456");
        available = NoSqlSupport.reachable(host);
        if (!available) {
            NoSqlSupport.skipAll(ID, MATRIX, "terminal-help-consistency", "Dragonfly 端点不可达: " + host);
            NoSqlSupport.skipAll(ID, MATRIX, "live-key-metadata-tolerance", "Dragonfly 端点不可达: " + host);
            NoSqlSupport.skipAll(ID, MATRIX, "live-server-sections", "Dragonfly 端点不可达: " + host);
        }
    }

    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render());
        assertFalse("Dragonfly UI 业务矩阵存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    private static Properties loadProps(String resource) throws Exception {
        Properties properties = new Properties();
        try (InputStream in = DragonflyUiBusinessMatrixTest.class.getClassLoader().getResourceAsStream(resource)) {
            assertNotNull("缺少资源: " + resource, in);
            properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        return properties;
    }

    private static ShellDragonflyClient open() {
        Assume.assumeTrue("Dragonfly 端点不可达", available);
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-dragonfly-ui");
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

    @Test
    public void i18nAllLocales() {
        NoSqlSupport.checkThrows(ID, MATRIX, "i18n-all-locales", "8 语言均包含完整的 shell.dragonfly.* 键且非空", () -> {
            Properties en = loadProps("i18n_en.properties");
            List<String> enKeys = en.stringPropertyNames().stream()
                    .filter(k -> k.startsWith("shell.dragonfly.")).sorted().toList();
            assertEquals("en 应包含 150 个 dragonfly 键", 150, enKeys.size());
            for (String locale : LOCALES) {
                Properties props = loadProps(locale);
                List<String> keys = props.stringPropertyNames().stream()
                        .filter(k -> k.startsWith("shell.dragonfly.")).sorted().toList();
                assertEquals(locale + " dragonfly 键集合应与 en 一致", enKeys, keys);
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
        NoSqlSupport.checkThrows(ID, MATRIX, "fxml-percent-keys", "Dragonfly 相关 FXML 引用的 %key 均存在于 8 语言资源", () -> {
            List<Properties> all = new ArrayList<>();
            List<String> locales = new ArrayList<>();
            for (String locale : LOCALES) {
                all.add(loadProps(locale));
                locales.add(locale);
            }
            Pattern pattern = Pattern.compile("%([A-Za-z][A-Za-z0-9_.]*)");
            List<Path> files = new ArrayList<>();
            for (String dir : FXML_DIRS) {
                Path path = Path.of("src/main/resources", dir);
                assertTrue("FXML 目录不存在: " + path, Files.isDirectory(path));
                try (Stream<Path> stream = Files.walk(path)) {
                    stream.filter(p -> p.toString().endsWith(".fxml")).forEach(files::add);
                }
            }
            assertTrue("应扫描到 Dragonfly FXML 文件: " + files.size(), files.size() >= 35);
            for (Path file : files) {
                String content = Files.readString(file, StandardCharsets.UTF_8);
                Matcher matcher = pattern.matcher(content);
                while (matcher.find()) {
                    String key = matcher.group(1);
                    if (key.startsWith("base.")) {
                        continue;
                    }
                    for (int i = 0; i < all.size(); i++) {
                        assertTrue(file + " 引用的键在 " + locales.get(i) + " 缺失: " + key,
                                all.get(i).containsKey(key));
                    }
                }
            }
        });
    }

    @Test
    public void connectWiring() {
        NoSqlSupport.checkThrows(ID, MATRIX, "connect-wiring", "类型判定、LLM 支持、外部类型映射与引导页接线", () -> {
            ShellConnect connect = new ShellConnect();
            connect.setType(ShellPrototype.DRAGONFLY);
            assertTrue("isDragonflyType 应为 true", connect.isDragonflyType());
            assertEquals(ShellPrototype.DRAGONFLY, connect.getType());
            assertTrue("dragonfly 应支持 LLM", ShellConnectStore.isLLMSupported(connect));

            ShellConnect other = new ShellConnect();
            other.setType("Redis");
            assertFalse("redis 不应判定为 dragonfly", other.isDragonflyType());
            connect.setType("dragonfly");
            assertTrue("类型判定按大小写不敏感处理", connect.isDragonflyType());

            Class<?> mapper = Class.forName("cn.oyzh.easyshell.data.internal.ShellExternalTypeMapper");
            Method resolve = mapper.getDeclaredMethod("resolveDbxType", String.class, String.class);
            resolve.setAccessible(true);
            Object spec = resolve.invoke(null, "dragonfly", null);
            assertNotNull("DBX 类型 dragonfly 应可映射", spec);
            Method prototype = spec.getClass().getDeclaredMethod("prototype");
            prototype.setAccessible(true);
            Method defaultPort = spec.getClass().getDeclaredMethod("defaultPort");
            defaultPort.setAccessible(true);
            assertEquals(ShellPrototype.DRAGONFLY, prototype.invoke(spec));
            assertEquals(6379, defaultPort.invoke(spec));

            String guide = Files.readString(Path.of("src/main/resources/fxml/connect/shellAddConnectGuid.fxml"),
                    StandardCharsets.UTF_8);
            assertTrue("引导页应包含 dragonfly 卡片", guide.contains("userData=\"dragonfly\""));
            assertTrue("引导页应引入 DragonflySVGGlyph", guide.contains("DragonflySVGGlyph"));
            String controller = Files.readString(Path.of("src/main/java/cn/oyzh/easyshell/controller/connect/ShellAddConnectGuidController.java"),
                    StandardCharsets.UTF_8);
            assertTrue("引导页控制器应处理 DRAGONFLY", controller.contains("ShellPrototype.DRAGONFLY"));
            assertTrue("引导页控制器应调用 addDragonflyConnect", controller.contains("addDragonflyConnect"));
        });
    }

    @Test
    public void driverDeclaration() {
        NoSqlSupport.checkThrows(ID, MATRIX, "driver-declaration", "drivers.json 声明 dragonfly 且复用 jedis 依赖", () -> {
            String drivers = Files.readString(Path.of("src/main/resources/driver/drivers.json"), StandardCharsets.UTF_8);
            assertTrue("drivers.json 应声明 dragonfly", drivers.contains("\"dragonfly\""));
            assertTrue("drivers.json 应含 Dragonfly 驱动类", drivers.contains("redis.clients.jedis.RedisClient"));
            String about = Files.readString(Path.of("src/main/resources/fxml/about.fxml"), StandardCharsets.UTF_8);
            assertTrue("about.fxml 应包含 jedis 依赖链接", about.contains("redis.clients") || about.contains("jedis"));
            String protocols = Files.readString(Path.of("src/main/resources/llm/internal_protocols.txt"), StandardCharsets.UTF_8);
            assertTrue("内部协议说明应包含 Dragonfly", protocols.contains("Dragonfly"));
        });
    }

    @Test
    public void llmPromptCoversTools() {
        NoSqlSupport.checkThrows(ID, MATRIX, "llm-prompt-covers-tools", "LLM 提示词中提及全部 @Tool 工具名", () -> {
            String prompt;
            try (InputStream in = DragonflyUiBusinessMatrixTest.class.getClassLoader().getResourceAsStream("llm/dragonfly_tool.txt")) {
                assertNotNull("缺少 llm/dragonfly_tool.txt", in);
                prompt = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
            int count = 0;
            for (Method method : ShellDragonflyLLMTools.class.getDeclaredMethods()) {
                Tool tool = method.getAnnotation(Tool.class);
                if (tool != null) {
                    count++;
                    assertTrue("提示词未提及工具: " + tool.name(), prompt.contains(tool.name()));
                }
            }
            assertEquals("应有 8 个 dragonfly LLM 工具", 8, count);
            assertTrue(prompt.contains("只读辅助工具"));
            assertTrue(prompt.contains("Dragonfly"));
        });
    }

    @Test
    public void terminalHelpConsistency() {
        if (!available) {
            return;
        }
        ShellDragonflyClient client = open();
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "terminal-help-consistency", "单命令 help 输出的 usage 与真实命令注册表一致", () -> {
                DragonflyCommandRegistry registry = DragonflyCommandRegistry.load(client);
                assertTrue("真实注册表应有命令", registry.commands().size() > 100);
                assertTrue("命令列表应包含 PFMERGE", registry.commandNames().stream()
                        .anyMatch(name -> "PFMERGE".equalsIgnoreCase(name)));
                for (DragonflyCommandDescriptor descriptor : registry.commands()) {
                    if (descriptor.usage() == null || descriptor.usage().isBlank()) {
                        continue;
                    }
                    String single = DragonflyHelpCommandHandler.render("help " + descriptor.name(), registry, "\n");
                    assertTrue("单命令帮助应以 usage 开头: " + descriptor.name() + " -> " + single,
                            single.startsWith(descriptor.usage()));
                }
            });
        } finally {
            client.close();
        }
    }

    @Test
    public void liveKeyMetadataTolerance() throws Throwable {
        if (!available) {
            return;
        }
        ShellDragonflyClient client = open();
        String key = "qa:dragonfly:ui:" + UUID.randomUUID();
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "live-key-metadata-tolerance",
                    "真实键 OBJECT/MEMORY 容错：idletime/encoding/refcount 降级 N/A，TTL 正常读取", () -> {
                        client.set(0, key, "v");
                        client.expire(0, key, 120, null);
                        ShellDragonflyKey dk = new ShellDragonflyKey();
                        dk.setKey(key);
                        dk.setTtl(client.ttl(0, key));
                        ShellDragonflyKeyUtil.keyObject(dk, 0, key, client);
                        assertEquals("key", key, dk.getKey());
                        assertTrue("ttl 应大于 0", dk.getTtl() != null && dk.getTtl() > 0);
                        assertEquals("idletime 应降级 N/A", "N/A", dk.objectIdletimeString());
                        assertEquals("encoding 应降级 N/A", "N/A", dk.objectedEncodingString());
                        assertEquals("refcount 应降级 N/A", "N/A", dk.objectRefcountString());
                        assertNull("objectIdletime 原始值应为 null", dk.getObjectIdletime());
                        assertNull("objectRefcount 原始值应为 null", dk.getObjectRefcount());
                    });
        } finally {
            client.del(0, key);
            client.close();
        }
    }

    @Test
    public void liveServerSections() throws Throwable {
        if (!available) {
            return;
        }
        ShellDragonflyClient client = open();
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "live-server-sections", "INFO 各分区与 CLIENT LIST 均可解析且非空", () -> {
                for (String section : List.of("server", "clients", "memory", "persistence",
                        "stats", "replication", "cpu", "keyspace", "commandstats")) {
                    String info = client.info(section);
                    assertTrue("INFO " + section + " 不应为空", info != null && !info.isBlank());
                }
                String server = client.info("server");
                assertTrue("INFO server 应含 dragonfly_version", server.contains("dragonfly_version"));
                assertTrue("INFO server 应含 redis_version", server.contains("redis_version"));
                assertTrue("dragonflyVersion 应非空", client.getDragonflyVersion() != null
                        && !client.getDragonflyVersion().isBlank());
                assertTrue("兼容版本应至少三段", client.getServerVersion().matches("\\d+\\.\\d+\\.\\d+.*"));
                String clientList = client.clientList();
                assertTrue("CLIENT LIST 不应为空", clientList != null && !clientList.isBlank());
                assertTrue("CLIENT LIST 应包含 addr= 字段", clientList.contains("addr="));
                assertNotNull("SLOWLOG 可读取", client.slowlogGet());
            });
        } finally {
            client.close();
        }
    }
}
