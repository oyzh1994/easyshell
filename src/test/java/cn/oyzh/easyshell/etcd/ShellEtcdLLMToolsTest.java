package cn.oyzh.easyshell.etcd;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.llm.tool.LLMTools;
import cn.oyzh.easyshell.tabs.etcd.ShellEtcdTab;
import dev.langchain4j.agent.tool.Tool;
import javafx.beans.property.SimpleObjectProperty;
import org.junit.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * etcd LLM 工具测试。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellEtcdLLMToolsTest {

    /**
     * 校验 etcd 工具名唯一且包含预期工具
     */
    @Test
    public void toolNamesAreUnique() {
        Set<String> names = toolNames(ShellEtcdLLMTools.class);
        for (String expected : List.of(
                "etcd_get_connection_info", "etcd_get_version", "etcd_get_status", "etcd_list_members",
                "etcd_list_alarms", "etcd_list_keys", "etcd_get_key", "etcd_get_entries",
                "etcd_get_key_history", "etcd_list_users", "etcd_get_user", "etcd_list_roles",
                "etcd_get_role", "etcd_put_key", "etcd_delete_key", "etcd_grant_lease",
                "etcd_get_lease", "etcd_keep_alive_lease", "etcd_revoke_lease", "etcd_execute_command")) {
            assertTrue("缺少工具: " + expected, names.contains(expected));
        }
    }

    /**
     * 校验 etcd tab 实现 LLM 能力接口
     */
    @Test
    public void etcdTabImplementsLlmCapability() {
        assertTrue(LLMTabCapability.class.isAssignableFrom(ShellEtcdTab.class));
        assertTrue(LLMTools.class.isAssignableFrom(ShellEtcdLLMTools.class));
    }

    /**
     * 校验 system 消息包含提示词、执行模式且不泄露密码
     */
    @Test
    public void systemMessageContainsPromptAndHidesPassword() {
        ShellConnect connect = this.connect();
        ShellEtcdClient client = this.proxy(connect, new ArrayList<>());
        try (ShellEtcdLLMTools tools = new ShellEtcdLLMTools()) {
            tools.setClient(client);
            String message = tools.systemMessage(LLMExecutionMode.APPROVE);
            assertTrue(message.contains("etcd 工具集"));
            assertTrue(message.contains("etcd_execute_command"));
            assertTrue(message.contains("替我审批"));
            assertFalse("不得泄露密码", message.contains("s3cret"));
            assertFalse("不得泄露连接密码", message.contains("conn-secret"));
        }
    }

    /**
     * 校验连接信息不泄露密码
     */
    @Test
    public void connectionInfoHidesPassword() {
        ShellConnect connect = this.connect();
        ShellEtcdClient client = this.proxy(connect, new ArrayList<>());
        try (ShellEtcdLLMTools tools = new ShellEtcdLLMTools()) {
            tools.setClient(client);
            String info = tools.getConnectionInfo();
            assertTrue(info.contains("name: etcd-test"));
            assertTrue(info.contains("endpoint: http://127.0.0.1:2379"));
            assertTrue(info.contains("protocolVersion: etcd v3"));
            assertTrue(info.contains("readonly: false"));
            assertTrue(info.contains("supportsHistory: true"));
            assertFalse(info.contains("s3cret"));
            assertFalse(info.contains("conn-secret"));
        }
    }

    /**
     * 校验键列表、键值读取与输出截断行为
     */
    @Test
    public void readToolsReturnKeyData() {
        List<ShellEtcdKV> kvs = new ArrayList<>();
        kvs.add(ShellEtcdKV.of("app/a".getBytes(StandardCharsets.UTF_8), "1".getBytes(StandardCharsets.UTF_8), 1, 1, 1, null));
        kvs.add(ShellEtcdKV.of("app/b".getBytes(StandardCharsets.UTF_8), "2".getBytes(StandardCharsets.UTF_8), 2, 2, 2, null));
        ShellEtcdClient client = this.proxy(this.connect(), kvs);
        try (ShellEtcdLLMTools tools = new ShellEtcdLLMTools()) {
            tools.setClient(client);
            String keys = tools.listKeys("app/", "", 10);
            assertTrue(keys.contains("count: 2"));
            assertTrue(keys.contains("key: app/a"));
            assertTrue(keys.contains("key: app/b"));

            String filtered = tools.listKeys("app/", "b", 10);
            assertTrue(filtered.contains("count: 1"));
            assertTrue(filtered.contains("key: app/b"));
            assertFalse(filtered.contains("key: app/a"));

            String entries = tools.getEntries("app/", "", 10);
            assertTrue(entries.contains("key: app/a"));
            assertTrue(entries.contains("value: 1"));
            assertTrue(entries.contains("count: 2"));
        }
    }

    /**
     * 校验 lease 工具输入校验
     */
    @Test
    public void writeToolsValidateInput() {
        ShellEtcdClient client = this.proxy(this.connect(), new ArrayList<>());
        try (ShellEtcdLLMTools tools = new ShellEtcdLLMTools()) {
            tools.setClient(client);
            assertEquals("Key is required.", tools.putKey(" ", "v", 0, ""));
            assertEquals("ttlSeconds must be non-negative.", tools.putKey("k", "v", -1, ""));
            assertEquals("Lease id is required.", tools.getLease(" "));
            assertEquals("Lease id is required.", tools.revokeLease(" "));
        }
    }

    /**
     * 校验代理客户端
     *
     * @param connect 连接
     * @param kvs     键值列表
     * @return 客户端
     */
    private ShellEtcdClient proxy(ShellConnect connect, List<ShellEtcdKV> kvs) {
        SimpleObjectProperty<ShellConnState> state = new SimpleObjectProperty<>(ShellConnState.CONNECTED);
        return (ShellEtcdClient) Proxy.newProxyInstance(
                ShellEtcdClient.class.getClassLoader(),
                new Class[]{ShellEtcdClient.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getShellConnect" -> connect;
                    case "stateProperty" -> state;
                    case "isConnected" -> true;
                    case "supportsHistory" -> true;
                    case "endpoint" -> "http://127.0.0.1:2379";
                    case "keys", "entries" -> kvs;
                    case "toString" -> "ShellEtcdClientProxy";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> defaultValue(method.getReturnType());
                });
    }

    /**
     * 获取默认返回值
     *
     * @param type 类型
     * @return 默认值
     */
    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive()) {
            return null;
        }
        if (type == boolean.class) {
            return false;
        }
        if (type == char.class) {
            return '\0';
        }
        if (type == byte.class) {
            return (byte) 0;
        }
        if (type == short.class) {
            return (short) 0;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == long.class) {
            return 0L;
        }
        if (type == float.class) {
            return 0F;
        }
        if (type == double.class) {
            return 0D;
        }
        return null;
    }

    /**
     * 创建连接
     *
     * @return 连接
     */
    private ShellConnect connect() {
        ShellConnect connect = new ShellConnect();
        connect.setName("etcd-test");
        connect.setType("Etcd");
        connect.setHost("127.0.0.1");
        connect.setUser("root");
        connect.setPassword("conn-secret");
        connect.setReadonly(false);
        return connect;
    }

    /**
     * 获取工具名集合
     *
     * @param type 工具类
     * @return 工具名集合
     */
    private static Set<String> toolNames(Class<?> type) {
        Set<String> names = new HashSet<>();
        for (Method method : type.getDeclaredMethods()) {
            Tool tool = method.getAnnotation(Tool.class);
            if (tool != null) {
                assertTrue("工具名重复: " + tool.name(), names.add(tool.name()));
            }
        }
        return names;
    }
}
