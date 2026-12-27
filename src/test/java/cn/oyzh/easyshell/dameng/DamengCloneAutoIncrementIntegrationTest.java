package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.fx.db.param.DBCloneParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 达梦克隆带自增列的表：IDENTITY 与 AUTO_INCREMENT 两种自增机制。
 *
 * <p>用户日志：{@code complex_types} 的 id 为 MySQL 兼容的 {@code AUTO_INCREMENT}，
 * 克隆时执行 {@code SET IDENTITY_INSERT "DEMO"."xxx" ON} 报
 * 「表不存在IDENTITY列」。该开关只对原生 {@code IDENTITY} 列有效。</p>
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class DamengCloneAutoIncrementIntegrationTest {

    private static final String HOST = property("dameng.host", "DAMENG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("dameng.port", "DAMENG_PORT", "15237"));
    private static final String USER = property("dameng.user", "DAMENG_USER", "SYSDBA");
    private static final String PASSWORD = property("dameng.password", "DAMENG_PASSWORD", "SYSDBA");
    private static final String SCHEMA = "EASYSHELL_DAMENG_CLONE_AUTO_INC_IT";

    private static ShellDamengClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("Dameng endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellDamengColumnUtil.init();
        client = openClient();
        client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
        client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + SCHEMA + "\"");
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
            }
        } catch (Exception ignored) {
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    /**
     * AUTO_INCREMENT 表克隆：不得执行 SET IDENTITY_INSERT，显式 id 要原样复制
     */
    @Test
    public void cloneAutoIncrementTableCopiesExplicitIds() {
        String source = "t_auto_inc";
        String clone = "t_auto_inc_clone";
        client.executeSqlSimple(null, SCHEMA,
                "CREATE TABLE \"" + SCHEMA + "\".\"" + source
                        + "\" (\"id\" BIGINT AUTO_INCREMENT NOT NULL, \"name\" VARCHAR(64),"
                        + " NOT CLUSTER PRIMARY KEY(\"id\"))");
        client.executeSqlSimple(null, SCHEMA,
                "INSERT INTO \"" + SCHEMA + "\".\"" + source + "\" (\"id\", \"name\") VALUES (3, 'a')");
        client.executeSqlSimple(null, SCHEMA,
                "INSERT INTO \"" + SCHEMA + "\".\"" + source + "\" (\"id\", \"name\") VALUES (7, 'b')");

        // 修复前这里会发 SET IDENTITY_INSERT ... ON，报「表不存在IDENTITY列」
        String cloned = client.cloneTable(new DBCloneParam(null, SCHEMA, source, clone, true));

        assertEquals(clone, cloned);
        assertTrue("克隆表未建成", client.existTable(client.table(null, SCHEMA, clone)));
        assertEquals("克隆数据行数不符", 2L,
                client.queryLong(null, SCHEMA, "SELECT COUNT(*) FROM \"" + SCHEMA + "\".\"" + clone + "\""));
        assertEquals("显式自增值未保留", 7L,
                client.queryLong(null, SCHEMA, "SELECT MAX(\"id\") FROM \"" + SCHEMA + "\".\"" + clone + "\""));
    }

    /**
     * 原生 IDENTITY 表克隆：SET IDENTITY_INSERT 仍需执行，数据照常复制
     */
    @Test
    public void cloneIdentityTableStillCopiesRows() {
        String source = "t_identity";
        String clone = "t_identity_clone";
        client.executeSqlSimple(null, SCHEMA,
                "CREATE TABLE \"" + SCHEMA + "\".\"" + source
                        + "\" (\"id\" INT IDENTITY(1, 1) NOT NULL, \"name\" VARCHAR(64),"
                        + " NOT CLUSTER PRIMARY KEY(\"id\"))");
        client.executeSqlSimple(null, SCHEMA,
                "INSERT INTO \"" + SCHEMA + "\".\"" + source + "\" (\"name\") VALUES ('a')");
        client.executeSqlSimple(null, SCHEMA,
                "INSERT INTO \"" + SCHEMA + "\".\"" + source + "\" (\"name\") VALUES ('b')");

        String cloned = client.cloneTable(new DBCloneParam(null, SCHEMA, source, clone, true));

        assertEquals(clone, cloned);
        assertEquals("克隆数据行数不符", 2L,
                client.queryLong(null, SCHEMA, "SELECT COUNT(*) FROM \"" + SCHEMA + "\".\"" + clone + "\""));
    }

    private static ShellDamengClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DAMENG);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(5);
        ShellDamengClient client = new ShellDamengClient(connect);
        client.start(5000);
        assertTrue(client.isConnected());
        return client;
    }

    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property,
                System.getenv().getOrDefault(environment, defaultValue));
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
