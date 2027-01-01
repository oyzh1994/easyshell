package cn.oyzh.easyshell.qa.nosql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.memcached.ShellMemcachedValue;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.easyshell.memcached.ShellMemcachedLLMTools;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.store.ShellConnectStore;
import cn.oyzh.easyshell.terminal.memcached.MemcachedCommandRegistry;
import cn.oyzh.easyshell.terminal.memcached.MemcachedHelpCommandHandler;
import dev.langchain4j.agent.tool.Tool;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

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
import static org.junit.Assert.assertTrue;

/**
 * Memcached UI 业务与接线矩阵：覆盖界面资源引用的国际化键、FXML 中引用的文案键、
 * 连接接线（类型判定/LLM 支持/外部类型映射）、LLM 提示词与工具匹配、终端帮助一致性，
 * 以及真实服务端上键编辑保存时 flags/TTL 保留等界面背后的业务逻辑。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class MemcachedUiBusinessMatrixTest {

    private static final String ID = "memcached-ui";

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static final String[] SCENARIOS = {
            "i18n-all-locales", "fxml-percent-keys", "connect-wiring",
            "llm-prompt-covers-tools", "terminal-help-consistency",
            "live-key-edit-preserves-flags-ttl", "live-server-sections"
    };

    private static final List<String> LOCALES = List.of(
            "i18n_en.properties", "i18n_zh_CN.properties", "i18n_zh_TW.properties",
            "i18n_de.properties", "i18n_fr_FR.properties", "i18n_it_IT.properties",
            "i18n_ja_JP.properties", "i18n_ko_KR.properties");

    private static final List<String> FXML_DIRS = List.of(
            "tabs/memcached", "fxml/memcached", "fxml/connect/memcached");

    private static String host;

    private static boolean available;

    @BeforeClass
    public static void setUp() {
        host = System.getProperty("memcached.host", "127.0.0.1:11211");
        available = NoSqlSupport.reachable(host);
        if (!available) {
            NoSqlSupport.skipAll(ID, MATRIX, "live-key-edit-preserves-flags-ttl", "Memcached 端点不可达: " + host);
            NoSqlSupport.skipAll(ID, MATRIX, "live-server-sections", "Memcached 端点不可达: " + host);
        }
    }

    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render());
        assertFalse("Memcached UI 业务矩阵存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    private static Properties loadProps(String resource) throws Exception {
        Properties properties = new Properties();
        try (var in = MemcachedUiBusinessMatrixTest.class.getClassLoader().getResourceAsStream(resource)) {
            assertNotNull("缺少资源: " + resource, in);
            properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        return properties;
    }

    @Test
    public void i18nAllLocales() {
        NoSqlSupport.checkThrows(ID, MATRIX, "i18n-all-locales", "8 语言均包含完整的 shell.memcached.* 键且非空", () -> {
            Properties en = loadProps("i18n_en.properties");
            List<String> enKeys = en.stringPropertyNames().stream()
                    .filter(k -> k.startsWith("shell.memcached.")).sorted().toList();
            assertEquals("en 应包含 67 个 memcached 键", 67, enKeys.size());
            for (String locale : LOCALES) {
                Properties props = loadProps(locale);
                List<String> keys = props.stringPropertyNames().stream()
                        .filter(k -> k.startsWith("shell.memcached.")).sorted().toList();
                assertEquals(locale + " 缺少或多出 memcached 键", enKeys, keys);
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
        NoSqlSupport.checkThrows(ID, MATRIX, "fxml-percent-keys", "memcached 相关 FXML 引用的 %key 均存在于 8 语言资源", () -> {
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
            assertTrue("应扫描到 memcached FXML 文件", files.size() >= 16);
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
        NoSqlSupport.checkThrows(ID, MATRIX, "connect-wiring", "类型判定、LLM 支持与外部类型映射接线", () -> {
            ShellConnect connect = new ShellConnect();
            connect.setType(ShellPrototype.MEMCACHED);
            assertTrue("isMemcachedType 应为 true", connect.isMemcachedType());
            assertEquals(ShellPrototype.MEMCACHED, connect.getType());
            assertTrue("memcached 应支持 LLM", ShellConnectStore.isLLMSupported(connect));

            ShellConnect other = new ShellConnect();
            other.setType("Redis");
            assertFalse("redis 不应判定为 memcached", other.isMemcachedType());
            connect.setType("redis");
            assertFalse("小写类型判定不应误伤", connect.isMemcachedType());

            // 外部类型映射（DBX）应识别 memcached -> Memcached/11211
            Class<?> mapper = Class.forName("cn.oyzh.easyshell.data.internal.ShellExternalTypeMapper");
            Method resolve = mapper.getDeclaredMethod("resolveDbxType", String.class, String.class);
            resolve.setAccessible(true);
            Object spec = resolve.invoke(null, "memcached", null);
            assertNotNull("DBX 类型 memcached 应可映射", spec);
            Method prototype = spec.getClass().getDeclaredMethod("prototype");
            prototype.setAccessible(true);
            Method defaultPort = spec.getClass().getDeclaredMethod("defaultPort");
            defaultPort.setAccessible(true);
            assertEquals(ShellPrototype.MEMCACHED, prototype.invoke(spec));
            assertEquals(11211, defaultPort.invoke(spec));
        });
    }

    @Test
    public void llmPromptCoversTools() {
        NoSqlSupport.checkThrows(ID, MATRIX, "llm-prompt-covers-tools", "LLM 提示词中提及全部 @Tool 工具名", () -> {
            String prompt;
            try (var in = MemcachedUiBusinessMatrixTest.class.getClassLoader().getResourceAsStream("llm/memcached_tool.txt")) {
                assertNotNull("缺少 llm/memcached_tool.txt", in);
                prompt = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
            int count = 0;
            for (Method method : ShellMemcachedLLMTools.class.getDeclaredMethods()) {
                Tool tool = method.getAnnotation(Tool.class);
                if (tool != null) {
                    count++;
                    assertTrue("提示词未提及工具: " + tool.name(), prompt.contains(tool.name()));
                }
            }
            assertEquals("应有 8 个 memcached LLM 工具", 8, count);
            assertTrue(prompt.contains("只读"));
            assertTrue(prompt.contains("lru_crawler metadump"));
        });
    }

    @Test
    public void terminalHelpConsistency() {
        NoSqlSupport.checkThrows(ID, MATRIX, "terminal-help-consistency", "help 输出的 usage 与命令注册表一致", () -> {
            String all = MemcachedHelpCommandHandler.render("help");
            for (var descriptor : MemcachedCommandRegistry.commands()) {
                assertTrue("help 缺少命令 usage: " + descriptor.name() + " -> " + descriptor.usage(),
                        all.contains(descriptor.usage()));
                String single = MemcachedHelpCommandHandler.render("help " + descriptor.name());
                assertTrue("单命令帮助应以 usage 开头: " + descriptor.name(),
                        single.startsWith(descriptor.usage()));
            }
        });
    }

    private static ShellMemcachedClient open() throws Throwable {
        Assume.assumeTrue("Memcached 端点不可达", available);
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-memcached-ui");
        connect.setType("Memcached");
        connect.setHost(host);
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(5);
        ShellMemcachedClient client = new ShellMemcachedClient(connect);
        client.start(5000);
        return client;
    }

    @Test
    public void liveKeyEditPreservesFlagsAndTtl() throws Throwable {
        if (!available) {
            return;
        }
        ShellMemcachedClient client = open();
        String key = "qa:memcached:ui:" + UUID.randomUUID();
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "live-key-edit-preserves-flags-ttl",
                    "模拟界面键编辑保存：保留 flags 与剩余 TTL", () -> {
                        client.set(key, "old".getBytes(StandardCharsets.UTF_8), 9, 120);
                        ShellMemcachedValue first = client.load(key);
                        assertNotNull("加载旧值", first);
                        assertEquals(9, first.getFlags());
                        Long ttl = first.getTtlSeconds();
                        assertNotNull("应返回 TTL", ttl);
                        assertTrue("TTL 应在 (0,120]: " + ttl, ttl > 0 && ttl <= 120);
                        client.set(key, "new-value".getBytes(StandardCharsets.UTF_8), first.getFlags(), (int) Math.max(1, ttl));
                        ShellMemcachedValue second = client.load(key);
                        assertNotNull("加载新值", second);
                        assertEquals("new-value", second.valueText());
                        assertEquals("保存后 flags 应保留", 9, second.getFlags());
                        assertNotNull("保存后 TTL 仍存在", second.getTtlSeconds());
                        assertTrue("保存后 TTL 应为正数", second.getTtlSeconds() > 0);
                        assertTrue("保存后 CAS 应变化", second.getCas() != first.getCas());
                        assertTrue("清理键", client.delete(key));
                    });
        } finally {
            client.close();
        }
    }

    @Test
    public void liveServerSections() throws Throwable {
        if (!available) {
            return;
        }
        ShellMemcachedClient client = open();
        String key = "qa:memcached:ui:" + UUID.randomUUID();
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "live-server-sections", "服务端页签 5 类统计均可解析", () -> {
                client.set(key, "v".getBytes(StandardCharsets.UTF_8), 0, 60);
                assertTrue(client.stats().containsKey("version"));
                assertTrue(client.stats("settings").containsKey("maxconns"));
                assertNotNull(client.stats("items"));
                assertNotNull(client.stats("slabs"));
                assertNotNull(client.stats("sizes"));
                assertTrue(client.version().startsWith("1."));
                client.delete(key);
            });
        } finally {
            client.close();
        }
    }
}
