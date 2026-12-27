package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.object.DamengSchema;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.easyshell.util.dameng.ShellDamengUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.handler.DataHandler;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 达梦转储表顺序回归测试。
 *
 * <p>复现用户日志中的故障：转储 SQL 把外键子表写在父表之前（如 object_test 引用 t1、
 * orders 引用 users），运行转储 SQL 时因「被引用表不存在」建表失败，随后依赖该表的
 * 注释/索引/视图/触发器/批量插入全部级联失败。根因是 {@link ShellDamengUtil#sortTablesInHandler}
 * 调 {@code selectForeignKeyTables(database, schema)} 时把模式名传给了 database、schema 传 null，
 * 导致查不到外键表、拓扑排序失效。</p>
 *
 * <p>本用例建一对「子表名字母序在前、父表在后」的外键表，验证：
 * ① 正确参数 {@code (null, schema)} 能查到外键表，旧参数 {@code (schema, null)} 查不到（反向验证）；
 * ② 排序后父表排在子表之前。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class DamengDumpTableOrderTest {

    private static final String HOST = property("dameng.host", "DAMENG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("dameng.port", "DAMENG_PORT", "15237"));
    private static final String USER = property("dameng.user", "DAMENG_USER", "SYSDBA");
    private static final String PASSWORD = property("dameng.password", "DAMENG_PASSWORD", "SYSDBA");
    private static final String SCHEMA = "ESDM_DUMP_ORDER";

    private static ShellDamengClient client;

    /** 子表，字母序在父表之前，外键引用父表 */
    private static final String CHILD = "A_CHILD";
    /** 父表，字母序在子表之后 */
    private static final String PARENT = "Z_PARENT";

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("Dameng endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellDamengColumnUtil.init();
        client = openClient();
        recreateSchema();
        // 建父表与子表：子表外键引用父表。使用完全限定名，避免落到连接默认模式。
        client.executeSqlSimple(null, SCHEMA,
                "CREATE TABLE " + qualified(PARENT) + " (\n"
                        + quoted("ID") + " INT NOT NULL,\n"
                        + "CONSTRAINT " + quoted("PK_PARENT") + " PRIMARY KEY (" + quoted("ID") + "))");
        client.executeSqlSimple(null, SCHEMA,
                "CREATE TABLE " + qualified(CHILD) + " (\n"
                        + quoted("ID") + " INT NOT NULL,\n"
                        + quoted("PARENT_ID") + " INT,\n"
                        + "CONSTRAINT " + quoted("FK_CHILD_PARENT") + " FOREIGN KEY ("
                        + quoted("PARENT_ID") + ") REFERENCES " + qualified(PARENT) + "(" + quoted("ID") + "))");
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null && client.existSchema(SCHEMA)) {
                client.dropSchema(null, SCHEMA);
            }
        } catch (Exception ignored) {
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    /**
     * 反向验证：修复后的参数能查到外键表，旧参数（传反）查不到。
     */
    @Test
    public void foreignKeyTableQueryUsesSchemaAsSecondArgument() {
        List<String> fixed = client.selectForeignKeyTables(null, SCHEMA);
        assertTrue("(null, schema) must find FK child table, got " + fixed,
                fixed.stream().anyMatch(t -> CHILD.equalsIgnoreCase(t)));
        List<String> broken = client.selectForeignKeyTables(SCHEMA, null);
        assertFalse("(schema, null) must find nothing (old broken call), got " + broken,
                broken.stream().anyMatch(t -> CHILD.equalsIgnoreCase(t)));
    }

    /**
     * 排序后父表必须排在子表之前；否则转储 SQL 运行会因被引用表不存在而失败。
     */
    @Test
    public void sortPutsParentTableBeforeChild() throws Exception {
        DBTableSelectParam param = new DBTableSelectParam(null, SCHEMA);
        param.setFull(true);
        param.setSchema(SCHEMA);
        List<DamengTable> tables = client.selectTables(param);
        assertTrue(tables.stream().anyMatch(t -> CHILD.equalsIgnoreCase(t.getName())));
        assertTrue(tables.stream().anyMatch(t -> PARENT.equalsIgnoreCase(t.getName())));

        ShellDamengUtil.sortTablesInHandler(tables, client, new NoopDataHandler());

        int childIdx = -1;
        int parentIdx = -1;
        for (int i = 0; i < tables.size(); i++) {
            String name = tables.get(i).getName();
            if (CHILD.equalsIgnoreCase(name)) {
                childIdx = i;
            }
            if (PARENT.equalsIgnoreCase(name)) {
                parentIdx = i;
            }
        }
        assertTrue("parent table must be sorted before child table, childIdx=" + childIdx
                        + " parentIdx=" + parentIdx,
                parentIdx >= 0 && childIdx >= 0 && parentIdx < childIdx);
    }

    /** 仅实现排序所需的中断/进度钩子，不做实际数据搬运。 */
    private static class NoopDataHandler extends DataHandler {
        NoopDataHandler() {
            super(DBDialect.DAMENG);
        }

        @Override
        protected void doActionInternal() throws Exception {
        }
    }

    private static void recreateSchema() {
        if (client.existSchema(SCHEMA)) {
            client.dropSchema(null, SCHEMA);
        }
        DamengSchema schema = new DamengSchema();
        schema.setName(SCHEMA);
        client.createSchema(schema);
    }

    private static ShellDamengClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DAMENG);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(5);
        ShellDamengClient c = new ShellDamengClient(connect);
        c.start(5000);
        assertTrue(c.isConnected());
        return c;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static String quoted(String name) {
        return "\"" + name + "\"";
    }

    private static String qualified(String name) {
        return quoted(SCHEMA) + "." + quoted(name);
    }

    private static String property(String key, String envKey, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(envKey);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
