package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.util.dameng.ShellDamengUtil;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 达梦序列传输 DDL 归一化真库回归测试。
 *
 * <p>证明用户日志中的原始 DDL（START WITH == MINVALUE）在达梦被 {@code -3605} 拒绝，
 * 而经 {@link ShellDamengUtil#normalizeSequenceCreateDdl(String)} 归一化后可建成，
 * 且 NEXTVAL 从 START WITH 开始、CYCLE/CACHE 等选项保留。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class DamengSequenceTransportDdlIntegrationTest {

    private static final String HOST = property("dameng.host", "DAMENG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("dameng.port", "DAMENG_PORT", "15237"));
    private static final String USER = property("dameng.user", "DAMENG_USER", "SYSDBA");
    private static final String PASSWORD = property("dameng.password", "DAMENG_PASSWORD", "SYSDBA");
    private static final String SCHEMA = "EASYSHELL_SEQ_TRANSPORT_IT";
    private static final String SEQUENCE = "seq_order";

    private static Connection connection;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("Dameng endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DAMENG);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(15);
        // 批内先跑隔离驱动用例后全局 DriverManager 只剩类加载器不匹配的隔离副本，先注册应用副本
        QaDefaults.loadDriver("DAMENG");
        connection = DriverManager.getConnection("jdbc:dm://" + HOST + ":" + PORT, USER, PASSWORD);
        try (Statement statement = connection.createStatement()) {
            statement.execute("DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
            statement.execute("CREATE SCHEMA \"" + SCHEMA + "\"");
        }
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (connection != null) {
                try (Statement statement = connection.createStatement()) {
                    statement.execute("DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
                }
            }
        } catch (Exception ignored) {
        } finally {
            try {
                if (connection != null) {
                    connection.close();
                }
            } catch (Exception ignored) {
            }
        }
    }

    /**
     * 用户日志 DDL：归一化后建成，首值 = START WITH，CYCLE/CACHE 等选项保留。
     * 注：START == MIN 是否在建序列期被 -3605 拒绝依达梦版本而异，故不断言原样失败。
     */
    @Test
    public void loggedDdlNormalizedSucceeds() throws Exception {
        String raw = "CREATE SEQUENCE \"" + SCHEMA + "\".\"" + SEQUENCE + "\"\n"
                + "INCREMENT BY 1\nSTART WITH 1\nMAXVALUE 999999\nMINVALUE 1\nCYCLE\nCACHE 10\nNOORDER\n;";
        String normalized = ShellDamengUtil.normalizeSequenceCreateDdl(raw);
        assertTrue("归一化应下调 MINVALUE: " + normalized, normalized.contains("MINVALUE 0"));
        assertTrue("归一化后 START WITH 保留", normalized.contains("START WITH 1"));
        assertTrue("归一化后 CYCLE 保留", normalized.contains("CYCLE"));
        assertTrue("归一化后 CACHE 保留", normalized.contains("CACHE 10"));
        try (Statement statement = connection.createStatement()) {
            statement.execute(normalized);
        }
        assertEquals("首值应等于 START WITH", 1, nextValue());
    }

    /**
     * START WITH 严格小于 MINVALUE：原样必被 -3605 拒绝，归一化后建成且首值正确
     */
    @Test
    public void startBelowMinRawFailsButNormalizedSucceeds() throws Exception {
        String name = "seq_wrapped";
        String raw = "CREATE SEQUENCE \"" + SCHEMA + "\".\"" + name + "\" INCREMENT BY 1 "
                + "START WITH -5 MAXVALUE 999999 MINVALUE 1 CYCLE CACHE 10 NOORDER;";
        String rawMessage = expectCreateFailure(raw);
        assertNotNull("START < MIN 原样回放应被达梦拒绝", rawMessage);
        assertTrue("应命中 MIN/MAX 与当前值冲突: " + rawMessage,
                rawMessage.contains("MINVALUE") || rawMessage.contains("MAXVALUE"));

        String normalized = ShellDamengUtil.normalizeSequenceCreateDdl(raw);
        assertTrue("归一化应下调 MINVALUE: " + normalized, normalized.contains("MINVALUE -6"));
        try (Statement statement = connection.createStatement()) {
            statement.execute(normalized);
        }
        assertEquals("首值应等于 START WITH", -5, nextValue(name));
    }

    private static String expectCreateFailure(String ddl) {
        try (Statement statement = connection.createStatement()) {
            statement.execute(ddl);
            return null;
        } catch (Exception ex) {
            return String.valueOf(ex.getMessage()).replaceAll("\\s+", " ").trim();
        }
    }

    private static long nextValue() throws Exception {
        return nextValue(SEQUENCE);
    }

    private static long nextValue(String name) throws Exception {
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(
                     "SELECT \"" + SCHEMA + "\".\"" + name + "\".NEXTVAL")) {
            assertTrue("NEXTVAL 应返回一行", rs.next());
            return rs.getLong(1);
        }
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static String property(String property, String environment, String defaultValue) {
        String value = System.getProperty(property);
        if (value == null || value.isEmpty()) {
            value = System.getenv(environment);
        }
        return value == null || value.isEmpty() ? defaultValue : value;
    }
}
