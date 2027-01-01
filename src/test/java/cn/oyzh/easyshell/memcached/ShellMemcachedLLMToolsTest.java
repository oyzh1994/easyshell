package cn.oyzh.easyshell.memcached;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.memcached.ShellMemcachedKeyItem;
import cn.oyzh.easyshell.dto.memcached.ShellMemcachedValue;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.llm.tool.LLMTools;
import cn.oyzh.easyshell.tabs.memcached.ShellMemcachedTab;
import dev.langchain4j.agent.tool.Tool;
import org.junit.Test;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Memcached LLM 工具单元测试
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedLLMToolsTest {

    @Test
    public void toolNamesAreUniqueAndComplete() {
        Set<String> names = new HashSet<>();
        for (Method method : ShellMemcachedLLMTools.class.getDeclaredMethods()) {
            Tool tool = method.getAnnotation(Tool.class);
            if (tool != null) {
                assertTrue("工具名重复: " + tool.name(), names.add(tool.name()));
            }
        }
        for (String expected : List.of("memcached_get_connection_info", "memcached_get_version",
                "memcached_get_stats", "memcached_list_keys", "memcached_get_key",
                "memcached_set_key", "memcached_delete_key", "memcached_execute_command")) {
            assertTrue("缺少工具: " + expected, names.contains(expected));
        }
    }

    @Test
    public void tabImplementsLlmCapability() {
        assertTrue(LLMTabCapability.class.isAssignableFrom(ShellMemcachedTab.class));
        assertTrue(LLMTools.class.isAssignableFrom(ShellMemcachedLLMTools.class));
    }

    @Test
    public void systemMessageContainsPromptAndMode() {
        try (ShellMemcachedLLMTools tools = new ShellMemcachedLLMTools()) {
            String approve = tools.systemMessage(LLMExecutionMode.APPROVE);
            assertTrue(approve.contains("memcached 工具集"));
            assertTrue(approve.contains("memcached_execute_command"));
            assertTrue(approve.contains("替我审批"));
            String auto = tools.systemMessage(LLMExecutionMode.SUGGEST);
            assertFalse(auto.isBlank());
            assertTrue(approve.length() > 100);
        }
    }

    @Test
    public void unboundClientReturnsUnavailable() {
        try (ShellMemcachedLLMTools tools = new ShellMemcachedLLMTools()) {
            assertEquals("memcached client is unavailable.", tools.getConnectionInfo());
            assertEquals("memcached client is unavailable.", tools.getVersion());
            assertEquals("memcached client is unavailable.", tools.getStats(null));
            assertEquals("memcached client is unavailable.", tools.listKeys(10, null));
            assertEquals("memcached client is unavailable.", tools.getKey("k"));
            assertEquals("memcached client is unavailable.", tools.setKey("k", "v", null, null));
            assertEquals("memcached client is unavailable.", tools.deleteKey("k"));
            assertEquals("memcached client is unavailable.", tools.executeCommand("version"));
        }
    }

    @Test
    public void readAndWriteToolsUseClient() {
        FakeClient client = new FakeClient();
        Map<String, String> stats = new LinkedHashMap<>();
        stats.put("uptime", "10");
        stats.put("curr_items", "1");
        client.stats = stats;
        ShellMemcachedKeyItem key = new ShellMemcachedKeyItem();
        key.setKey("app:1");
        key.setSize(3);
        key.setTtlSeconds(30L);
        ShellMemcachedKeyItem key2 = new ShellMemcachedKeyItem();
        key2.setKey("other");
        key2.setSize(1);
        client.keys = new ArrayList<>(List.of(key, key2));
        ShellMemcachedValue value = new ShellMemcachedValue();
        value.setKey("app:1");
        value.setValue("abc".getBytes(StandardCharsets.UTF_8));
        value.setFlags(5);
        value.setCas(9);
        value.setTtlSeconds(30L);
        client.value = value;
        try (ShellMemcachedLLMTools tools = new ShellMemcachedLLMTools()) {
            tools.setClient(client);
            String info = tools.getConnectionInfo();
            assertTrue(info.contains("name: memcached-test"));
            assertTrue(info.contains("endpoint: 127.0.0.1:11211"));
            assertTrue(info.contains("readonly: false"));
            assertTrue(info.contains("ssl: false"));
            assertEquals("version: 1.6.47", tools.getVersion());
            assertEquals("uptime = 10\ncurr_items = 1", tools.getStats(null));
            assertEquals("uptime = 10\ncurr_items = 1", tools.getStats("general"));
            assertEquals("uptime = 10\ncurr_items = 1", tools.getStats("settings"));
            assertTrue(tools.getStats("reset").contains("write operation"));
            assertTrue(tools.getStats("bogus").contains("unsupported stats section"));
            String keys = tools.listKeys(10, null);
            assertTrue(keys.contains("app:1 (size=3, ttl=30)"));
            assertTrue(keys.contains("other (size=1)"));
            assertEquals("other (size=1)", tools.listKeys(10, "oth"));
            assertEquals("No keys found.", tools.listKeys(10, "zzz"));
            String got = tools.getKey("app:1");
            assertTrue(got.contains("key: app:1"));
            assertTrue(got.contains("flags: 5"));
            assertTrue(got.contains("cas: 9"));
            assertTrue(got.contains("bytes: 3"));
            assertTrue(got.contains("ttl: 30"));
            assertTrue(got.contains("value:\nabc"));
            assertEquals("Key is required.", tools.getKey(""));
            assertEquals("Key is required.", tools.setKey("", "v", 0, 0));
            assertEquals("STORED", tools.setKey("k2", "val", null, null));
            assertEquals(0, client.lastExptime);
            assertEquals(0, client.lastFlags);
            assertEquals("k2", client.lastSetKey);
            assertEquals("val", new String(client.lastSetValue, StandardCharsets.UTF_8));
            assertEquals("DELETED", tools.deleteKey("app:1"));
            client.deleteResult = false;
            assertEquals("NOT_FOUND", tools.deleteKey("none"));
            assertEquals("Command is required.", tools.executeCommand("  "));
            String ver = tools.executeCommand("version;");
            assertTrue(ver.contains("1.6.47"));
        }
        client.value = null;
        try (ShellMemcachedLLMTools tools = new ShellMemcachedLLMTools()) {
            tools.setClient(client);
            assertEquals("Key not found: missing", tools.getKey("missing"));
        }
    }

    /**
     * 测试用假客户端
     */
    private static class FakeClient extends ShellMemcachedClient {
        Map<String, String> stats = new LinkedHashMap<>();
        List<ShellMemcachedKeyItem> keys = new ArrayList<>();
        ShellMemcachedValue value;
        boolean deleteResult = true;
        String lastSetKey;
        byte[] lastSetValue;
        int lastExptime = -1;
        int lastFlags = -1;

        FakeClient() {
            super(connect());
        }

        private static ShellConnect connect() {
            ShellConnect connect = new ShellConnect();
            connect.setName("memcached-test");
            connect.setType("Memcached");
            connect.setHost("127.0.0.1:11211");
            connect.setReadonly(false);
            return connect;
        }

        @Override
        public String endpoint() {
            return "127.0.0.1:11211";
        }

        @Override
        public String version() {
            return "1.6.47";
        }

        @Override
        public Map<String, String> stats() {
            return stats;
        }

        @Override
        public Map<String, String> stats(String arg) {
            return stats;
        }

        @Override
        public List<ShellMemcachedKeyItem> keyList(int limit) {
            return keys;
        }

        @Override
        public ShellMemcachedValue load(String key) {
            return value;
        }

        @Override
        public void set(String key, byte[] value, int flags, int exptime) {
            lastSetKey = key;
            lastSetValue = value;
            lastFlags = flags;
            lastExptime = exptime;
        }

        @Override
        public boolean delete(String key) {
            return deleteResult;
        }
    }
}
