package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.object.DamengCheck;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBCloneParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 达梦克隆带命名 CHECK 约束的表。
 *
 * <p>达梦 {@code DBMS_METADATA.GET_DDL('TABLE', ...)} 会把 CHECK 约束连同原始名字
 * 内嵌进建表语句，克隆时若只替换表名，CREATE TABLE 会撞「数据库对象[check_xxx]已存在」。</p>
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class DamengCloneTableCheckIntegrationTest {

    private static final String HOST = property("dameng.host", "DAMENG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("dameng.port", "DAMENG_PORT", "15237"));
    private static final String USER = property("dameng.user", "DAMENG_USER", "SYSDBA");
    private static final String PASSWORD = property("dameng.password", "DAMENG_PASSWORD", "SYSDBA");
    private static final String SCHEMA = "EASYSHELL_DAMENG_CLONE_CHECK_IT";
    private static final String SOURCE = "t1";
    private static final String CLONE = "t1_clone_check_it";

    private static ShellDamengClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("Dameng endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellDamengColumnUtil.init();
        client = openClient();
        client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
        client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + SCHEMA + "\"");
        client.executeSqlSimple(null, SCHEMA, """
                CREATE TABLE "%s"."%s" (
                  "id" INT IDENTITY(1, 1) NOT NULL,
                  "name2" VARCHAR(255) DEFAULT 'aaa',
                  "age1" INT,
                  NOT CLUSTER PRIMARY KEY("id"),
                  CONSTRAINT "check_src_1" CHECK(age1 > 1),
                  CONSTRAINT "check_src_2" CHECK(age1 > 11)
                ) STORAGE(ON "MAIN", CLUSTERBTR)""".formatted(SCHEMA, SOURCE));
        client.executeSqlSimple(null, SCHEMA,
                "INSERT INTO \"" + SCHEMA + "\".\"" + SOURCE + "\" (name2, age1) VALUES ('aaa', 12)");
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
     * 克隆成功：新表建成、检查约束去重名、数据按主键复制、源表检查约束不变
     */
    @Test
    public void cloneRenamesEmbeddedCheckConstraints() {
        List<DamengCheck> sourceChecks = client.selectChecks(
                new DBCheckSelectParam(null, SCHEMA, SOURCE));
        assertEquals(2, sourceChecks.size());
        assertTrue(sourceChecks.stream().anyMatch(c -> "check_src_1".equalsIgnoreCase(c.getName())));

        String cloneName = client.cloneTable(new DBCloneParam(null, SCHEMA, SOURCE, CLONE, true));

        assertEquals(CLONE, cloneName);
        assertTrue("clone table missing", client.existTable(client.table(null, SCHEMA, CLONE)));
        assertEquals("clone data mismatch", 1L,
                client.queryLong(null, SCHEMA, "SELECT COUNT(*) FROM \"" + SCHEMA + "\".\"" + CLONE + "\""));

        List<DamengCheck> cloneChecks = client.selectChecks(
                new DBCheckSelectParam(null, SCHEMA, CLONE));
        assertEquals("clone must keep both checks", 2, cloneChecks.size());
        assertFalse("clone check kept source name",
                cloneChecks.stream().anyMatch(c -> "check_src_1".equalsIgnoreCase(c.getName())
                        || "check_src_2".equalsIgnoreCase(c.getName())));
        assertNotNull(cloneChecks.stream().filter(c -> c.getClause().contains("age1 > 1")).findFirst().orElse(null));

        List<DamengCheck> sourceAfter = client.selectChecks(
                new DBCheckSelectParam(null, SCHEMA, SOURCE));
        assertEquals(2, sourceAfter.size());
        assertTrue("source check must not be renamed",
                sourceAfter.stream().anyMatch(c -> "check_src_1".equalsIgnoreCase(c.getName())));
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
