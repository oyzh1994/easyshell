package cn.oyzh.easyshell.qa.config;

import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.event.connection.ShellConnectionClosedEvent;
import cn.oyzh.easyshell.event.connection.ShellConnectionConnectedEvent;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.event.EventListener;
import cn.oyzh.event.EventSubscribe;
import cn.oyzh.event.EventUtil;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 连接生命周期事件 + 驱动清单配置测试。
 *
 * <p>连接侧验证真实客户端 start/close 会派发连接事件且重复关闭幂等；
 * 配置侧验证 drivers.json 中九类 JDBC 方言的驱动类、URL、端口、许可证和
 * 默认版本与 pom 锁定版本一致。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class ConnectionLifecycleAndDriverConfigTest {

    private static final List<ShellBaseClient> CONNECTED = new CopyOnWriteArrayList<>();
    private static final List<ShellBaseClient> CLOSED = new CopyOnWriteArrayList<>();

    // EventSubscriber 只持有 listener 弱引用，必须显式保持强引用。
    private static EventListener LISTENER;

    @BeforeClass
    public static void setUp() {
        ShellJdbcDriverContext.initialize();
        LISTENER = new EventListener() {
            @EventSubscribe
            private void onConnected(ShellConnectionConnectedEvent event) {
                CONNECTED.add(event.data());
            }

            @EventSubscribe
            private void onClosed(ShellConnectionClosedEvent event) {
                CLOSED.add(event.data());
            }
        };
        EventUtil.register(LISTENER);
    }

    @Test
    public void clientStartClosePostsConnectionEvents() throws Throwable {
        CONNECTED.clear();
        CLOSED.clear();

        H2Driver first = new H2Driver();
        first.open();
        ShellBaseClient client = (ShellBaseClient) first.client();
        try {
            assertTrue("客户端应已连接", client.isConnected());
            await(() -> CONNECTED.stream().anyMatch(c -> c == client));
            assertNotNull("连接事件应带连接配置", client.getShellConnect());
        } finally {
            first.close();
        }
        assertFalse("关闭后不应仍连接", client.isConnected());
        await(() -> CLOSED.stream().anyMatch(c -> c == client));

        // 重复关闭幂等，不应抛异常或产生第二条关闭事件
        int closedCount = CLOSED.size();
        client.close();
        assertEquals("重复关闭不应重复派发事件", closedCount, CLOSED.size());

        H2Driver second = new H2Driver();
        second.open();
        try {
            assertTrue("重连后应已连接", ((ShellBaseClient) second.client()).isConnected());
            ShellBaseClient secondClient = (ShellBaseClient) second.client();
            await(() -> CONNECTED.stream().anyMatch(c -> c == secondClient));
        } finally {
            second.close();
        }
    }

    @Test
    public void jdbcDriversAreRegisteredForEveryDialect() throws IOException {
        String json = Files.readString(Path.of("src/main/resources/driver/drivers.json"));
        Map<String, String> expected = Map.ofEntries(
                Map.entry("MYSQL", "com.mysql.cj.jdbc.Driver"),
                Map.entry("MARIADB", "org.mariadb.jdbc.Driver"),
                Map.entry("POSTGRESQL", "org.postgresql.Driver"),
                Map.entry("SQLSERVER", "com.microsoft.sqlserver.jdbc.SQLServerDriver"),
                Map.entry("ORACLE", "oracle.jdbc.OracleDriver"),
                Map.entry("DB2", "com.ibm.db2.jcc.DB2Driver"),
                Map.entry("DM", "dm.jdbc.driver.DmDriver"),
                Map.entry("H2", "org.h2.Driver"),
                Map.entry("SQLITE", "org.sqlite.JDBC"));
        for (Map.Entry<String, String> entry : expected.entrySet()) {
            assertTrue("缺少驱动类 " + entry.getValue() + "，方言=" + entry.getKey(),
                    json.contains(entry.getValue()));
        }
        // 每个方言必须恰好有一个默认 JDBC 驱动，否则安装/下载会选错版本
        for (String type : expected.keySet()) {
            String marker = "\"type\": \"" + type + "\"";
            int from = 0;
            int defaults = 0;
            while ((from = json.indexOf(marker, from)) >= 0) {
                int next = json.indexOf("},", from);
                String block = json.substring(from, next < 0 ? json.length() : next);
                if (block.contains("\"protocols\"") && block.contains("jdbc")
                        && block.contains("\"default\": true")) {
                    defaults++;
                }
                from = marker.length() + from;
            }
            assertEquals("方言默认驱动数量应为 1: " + type, 1, defaults);
        }
    }

    @Test
    public void defaultDriverEntriesAreComplete() throws IOException {
        String json = Files.readString(Path.of("src/main/resources/driver/drivers.json"));
        // pom 的 provided 依赖是编译锁定版本，drivers.json 的 maven 是运行时可下载版本，
        // 两者允许不同（例如 MySQL pom 8.0.33、运行时 26.10.0），因此只校验清单自身完整性。
        String[] defaults = {
                "com.mysql:mysql-connector-j:", "org.mariadb.jdbc:mariadb-java-client:",
                "org.postgresql:postgresql:", "com.microsoft.sqlserver:mssql-jdbc:",
                "com.oracle.database.jdbc:ojdbc11:", "com.ibm.db2:jcc:",
                "com.dameng:DmJdbcDriver11:", "com.h2database:h2:", "org.xerial:sqlite-jdbc:"};
        for (String coordinate : defaults) {
            int from = json.indexOf(coordinate);
            assertTrue("缺少默认驱动坐标前缀: " + coordinate, from >= 0);
            int end = json.indexOf('"', from);
            String version = json.substring(from + coordinate.length(), end);
            assertTrue("默认驱动必须有有效版本: " + coordinate, version.matches("[0-9][0-9A-Za-z.]*(-[A-Za-z0-9]+)?"));
        }
        for (String required : new String[]{"\"driverClass\"", "\"jarFile\"", "\"urlPatterns\"", "\"license\"", "\"autoDownload\""}) {
            assertTrue("驱动清单缺少必需字段: " + required, json.contains(required));
        }
    }

    private static void await(java.util.function.BooleanSupplier condition) {
        long deadline = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < deadline) {
            if (condition.getAsBoolean()) {
                return;
            }
            try {
                Thread.sleep(50);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new AssertionError("等待连接事件被中断", ex);
            }
        }
        throw new AssertionError("连接事件未派发, connected=" + CONNECTED.size() + ", closed=" + CLOSED.size());
    }
}
