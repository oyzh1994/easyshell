package cn.oyzh.easyshell.dameng;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dameng.object.DamengForeignKey;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 达梦外键策略回显回归测试。
 *
 * <p>根因：达梦 ALL_CONSTRAINTS 没有 UPDATE_RULE 列，DELETE_RULE 列还会丢失语义
 * （实测 SET DEFAULT 被报成 CASCADE、RESTRICT 被报成 NO ACTION），导致：
 * <ul>
 *   <li>更新策略设成 CASCADE/SET NULL 等，回显恒为 NO ACTION；</li>
 *   <li>删除策略设成 SET DEFAULT，回显成 CASCADE。</li>
 * </ul>
 * 修复：改为从 DBMS_METADATA.GET_DDL 的建表 DDL 按约束名解析 ON DELETE / ON UPDATE 真实策略。</p>
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class DamengForeignKeyPolicyEchoTest {

    private static final String HOST = prop("dameng.host", "DAMENG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(prop("dameng.port", "DAMENG_PORT", "15237"));
    private static final String USER = prop("dameng.user", "DAMENG_USER", "SYSDBA");
    private static final String PASSWORD = prop("dameng.password", "DAMENG_PASSWORD", "SYSDBA");
    // 默认使用连接用户自身的 schema（SYSDBA 一定存在），避免依赖特定容器预置的 DEMO schema。
    private static final String SCHEMA = prop("dameng.schema", "DAMENG_SCHEMA", USER);

    private static ShellDamengClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("Dameng endpoint is not reachable", reachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellDamengColumnUtil.init();
        client = openClient();
    }

    @AfterClass
    public static void tearDown() {
        if (client != null) {
            client.close();
        }
    }

    /**
     * 纯 DDL 解析：从真实 DDL 样本按约束名解析出删除/更新策略。
     * 覆盖 SET DEFAULT、CASCADE、SET NULL、NO ACTION，以及约束名大小写不敏感。
     */
    @Test
    public void resolvePoliciesFromDdl() throws Exception {
        String ddl = """
                CREATE TABLE "SYSDBA"."FK_ECHO_C" (
                "ID" INT NOT NULL,
                "C1" INT, "C2" INT, "C3" INT, "C4" INT DEFAULT 0, "C5" INT,
                NOT CLUSTER PRIMARY KEY("ID"),
                CONSTRAINT "E_CAS" FOREIGN KEY("C1") REFERENCES "SYSDBA"."FK_ECHO_P"("ID") ON DELETE CASCADE ,
                CONSTRAINT "E_SN" FOREIGN KEY("C2") REFERENCES "SYSDBA"."FK_ECHO_P"("ID") ON DELETE SET NULL ON UPDATE CASCADE ,
                CONSTRAINT "E_SD" FOREIGN KEY("C3") REFERENCES "SYSDBA"."FK_ECHO_P"("ID") ON DELETE SET DEFAULT ON UPDATE SET NULL ,
                CONSTRAINT "E_UPD" FOREIGN KEY("C4") REFERENCES "SYSDBA"."FK_ECHO_P"("ID") ON UPDATE RESTRICT ,
                CONSTRAINT "E_NA" FOREIGN KEY("C5") REFERENCES "SYSDBA"."FK_ECHO_P"("ID")) STORAGE(ON "MAIN", CLUSTERBTR);
                """;
        Method resolve = ShellDamengClient.class.getDeclaredMethod(
                "resolveForeignKeyPolicies", String.class, String.class);
        resolve.setAccessible(true);

        assertArrayEquals("CASCADE / NO ACTION", new String[]{"CASCADE", "NO ACTION"},
                (String[]) resolve.invoke(client, ddl, "E_CAS"));
        assertArrayEquals("SET NULL / CASCADE", new String[]{"SET NULL", "CASCADE"},
                (String[]) resolve.invoke(client, ddl, "E_SN"));
        assertArrayEquals("SET DEFAULT / SET NULL", new String[]{"SET DEFAULT", "SET NULL"},
                (String[]) resolve.invoke(client, ddl, "E_SD"));
        assertArrayEquals("NO ACTION / RESTRICT", new String[]{"NO ACTION", "RESTRICT"},
                (String[]) resolve.invoke(client, ddl, "E_UPD"));
        assertArrayEquals("both default NO ACTION", new String[]{"NO ACTION", "NO ACTION"},
                (String[]) resolve.invoke(client, ddl, "E_NA"));
        // 约束名大小写不敏感
        assertArrayEquals("case insensitive name", new String[]{"CASCADE", "NO ACTION"},
                (String[]) resolve.invoke(client, ddl, "e_cas"));
        // DDL 为空时回退 NO ACTION
        assertArrayEquals("blank ddl fallback", new String[]{"NO ACTION", "NO ACTION"},
                (String[]) resolve.invoke(client, (String) null, "E_CAS"));
    }

    /**
     * 真实库集成：建多策略外键表，验证 selectForeignKeys 回显与 DDL 定义一致。
     * 重点覆盖：更新策略不再恒为 NO ACTION；删除 SET DEFAULT 不再错报 CASCADE。
     */
    @Test
    public void selectForeignKeysEchoRealPolicies() {
        String parent = "FK_ECHO_PARENT";
        String child = "FK_ECHO_CHILD";
        try {
            client.executeSqlSimple(null, SCHEMA, "DROP TABLE IF EXISTS \"" + child + "\"");
            client.executeSqlSimple(null, SCHEMA, "DROP TABLE IF EXISTS \"" + parent + "\"");
            client.executeSqlSimple(null, SCHEMA, "CREATE TABLE \"" + parent + "\" (\"ID\" INT PRIMARY KEY)");
            client.executeSqlSimple(null, SCHEMA, "CREATE TABLE \"" + child + "\" ("
                    + "\"ID\" INT PRIMARY KEY, \"C_UPD\" INT, \"C_DEL\" INT DEFAULT 0, "
                    + "CONSTRAINT \"FK_ECHO_UPD\" FOREIGN KEY (\"C_UPD\") REFERENCES \"" + parent + "\"(\"ID\") ON UPDATE CASCADE, "
                    + "CONSTRAINT \"FK_ECHO_DEL\" FOREIGN KEY (\"C_DEL\") REFERENCES \"" + parent + "\"(\"ID\") ON DELETE SET DEFAULT)");

            List<DamengForeignKey> keys = client.selectForeignKeys(
                    new DBForeignKeySelectParam(null, SCHEMA, child));
            assertFalse("child table should have foreign keys", keys.isEmpty());
            DamengForeignKey upd = findByName(keys, "FK_ECHO_UPD");
            DamengForeignKey del = findByName(keys, "FK_ECHO_DEL");
            assertTrue("FK_ECHO_UPD should be loaded", upd != null);
            assertTrue("FK_ECHO_DEL should be loaded", del != null);
            // 更新策略：CASCADE 应正确回显，而非恒为 NO ACTION
            assertEquals("ON UPDATE CASCADE should echo CASCADE", "CASCADE", upd.getUpdatePolicy());
            // 删除策略：SET DEFAULT 应正确回显，而非被 ALL_CONSTRAINTS 错报成 CASCADE
            assertEquals("ON DELETE SET DEFAULT should echo SET DEFAULT", "SET DEFAULT", del.getDeletePolicy());
            // 加载即为确定值，不应显示已编辑
            assertFalse("loaded foreign key should not be changed", upd.isChanged());
            assertFalse("loaded foreign key should not be changed", del.isChanged());
        } finally {
            client.executeSqlSimple(null, SCHEMA, "DROP TABLE IF EXISTS \"" + child + "\"");
            client.executeSqlSimple(null, SCHEMA, "DROP TABLE IF EXISTS \"" + parent + "\"");
        }
    }

    private static DamengForeignKey findByName(List<DamengForeignKey> keys, String name) {
        for (DamengForeignKey key : keys) {
            if (name.equals(key.getName())) {
                return key;
            }
        }
        return null;
    }

    private static ShellDamengClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DAMENG);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(15);
        ShellDamengClient client = new ShellDamengClient(connect);
        client.start(5000);
        assertTrue(client.isConnected());
        return client;
    }

    private static boolean reachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static String prop(String key, String envKey, String defaultValue) {
        String value = System.getProperty(key);
        if (StringUtil.isBlank(value)) {
            value = System.getenv(envKey);
        }
        return StringUtil.isBlank(value) ? defaultValue : value;
    }
}
