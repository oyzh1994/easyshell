package cn.oyzh.easyshell.sqlserver;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTrigger;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerColumnUtil;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.trigger.DBTrigger;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * SQL Server 触发器改名/克隆「Trigger definition not found」回归测试。
 *
 * <p>用户报告：在库 {@code EASYSHELL_SQLSERVER} / 模式 {@code EASYSHELL_SRC} 下，
 * 重命名与克隆触发器 {@code TRG_OBJECT_TEST_UPDATE} 均失败，日志为
 * {@code ShellException: Trigger definition not found}。根因是 SQL Server 为
 * {@code connectByDatabase()} 方言，{@code showCreateTrigger}/{@code dropTrigger}/
 * {@code rebuildTrigger} 都用 {@code trigger.getDbName()} 建连接；而
 * {@code selectTriggers} 回读触发器时只设置了 schema、没回填 dbName，导致读定义时
 * {@code connection(null)} 落到 master，查不到目标库模式下的触发器，定义为空。</p>
 *
 * <p>本类刻意用<b>不指定 database 的连接</b>复现用户场景；修复后 {@code selectTriggers}
 * 回填 dbName，定义可读，改名/克隆得以继续。</p>
 *
 * <p>反向验证：把 {@code selectTriggers} 的 {@code trigger.setDbName(database)} 去掉，
 * 回读对象库名为空，{@link #selectedTriggerCanReadDefinitionForRename()} 与
 * {@link #selectedTriggerCanReadDefinitionForClone()} 精确失败。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class SqlServerTriggerScopeIntegrationTest {

    private static final String HOST = property("sqlserver.host", "SQLSERVER_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("sqlserver.port", "SQLSERVER_PORT", "14333"));
    private static final String USER = property("sqlserver.user", "SQLSERVER_USER", "sa");
    private static final String PASSWORD = property("sqlserver.password", "SQLSERVER_PASSWORD", "easyshell@2026");
    private static final String DATABASE = property("sqlserver.database", "SQLSERVER_DATABASE", "EASYSHELL_SQLSERVER");
    private static final String SCHEMA = "EASYSHELL_TRG_SCOPE_IT";

    private static final String TABLE = "t_scope";
    private static final String TRIGGER = "trg_scope";

    /** 不指定 database 的连接：模拟用户连到默认库后浏览其他库的场景。 */
    private static ShellSqlServerClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellSqlServerColumnUtil.init();
        client = openClient();
        client.executeSqlSimple(DATABASE, null,
                "IF DB_ID('" + DATABASE + "') IS NULL CREATE DATABASE " + wrap(DATABASE));
        client.executeSqlSimple(DATABASE, null,
                "IF SCHEMA_ID('" + SCHEMA + "') IS NULL EXEC('CREATE SCHEMA " + wrap(SCHEMA) + "')");
        client.executeSqlSimple(DATABASE, SCHEMA,
                "IF OBJECT_ID('" + qualified(TABLE) + "','U') IS NULL CREATE TABLE " + qualified(TABLE) + " (id INT)");
        executeTriggerSql("CREATE TRIGGER " + wrap(TRIGGER) + " ON " + qualified(TABLE)
                + " AFTER UPDATE AS BEGIN SELECT 1; END");
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                client.executeSqlSimple(DATABASE, SCHEMA,
                        "IF OBJECT_ID('" + qualified(TRIGGER) + "','TR') IS NOT NULL DROP TRIGGER " + qualified(TRIGGER));
                client.executeSqlSimple(DATABASE, SCHEMA,
                        "IF OBJECT_ID('" + qualified(TABLE) + "','U') IS NOT NULL DROP TABLE " + qualified(TABLE));
                client.executeSqlSimple(DATABASE, null,
                        "IF SCHEMA_ID('" + SCHEMA + "') IS NOT NULL DROP SCHEMA " + wrap(SCHEMA));
                client.close();
            }
        } catch (Exception ignored) {
            // 清理失败不影响测试结论
        }
    }

    /**
     * renameTrigger 第一步：selectTriggers 回读的触发器必须带所属库名，
     * 否则 showCreateTrigger 连到 master 读不到定义，抛 Trigger definition not found。
     */
    @Test
    public void selectedTriggerCanReadDefinitionForRename() {
        SqlServerTrigger trigger = selectTrigger();
        assertNotNull("selectTriggers 未返回目标触发器", trigger);
        assertEquals("回读触发器缺失库名（会连到 master）", DATABASE, trigger.getDbName());
        assertEquals("回读触发器模式名不正确", SCHEMA, trigger.getSchema());
        String definition = client.showCreateTrigger(trigger);
        assertTrue("renameTrigger 读不到触发器定义: " + definition,
                definition != null && definition.contains(TRIGGER));
    }

    /**
     * cloneTrigger 第一步与 rename 相同：读定义必须命中目标库。
     */
    @Test
    public void selectedTriggerCanReadDefinitionForClone() {
        SqlServerTrigger trigger = selectTrigger();
        assertNotNull("selectTriggers 未返回目标触发器", trigger);
        assertEquals("回读触发器缺失库名（会连到 master）", DATABASE, trigger.getDbName());
        String definition = client.showCreateTrigger(trigger);
        assertTrue("cloneTrigger 读不到触发器定义: " + definition,
                definition != null && !definition.isBlank());
    }

    private static SqlServerTrigger selectTrigger() {
        List<? extends DBTrigger> list = client.selectTriggers(new DBTriggerSelectParam(DATABASE, SCHEMA, TRIGGER));
        return list.isEmpty() ? null : (SqlServerTrigger) list.get(0);
    }

    private static void executeTriggerSql(String sql) {
        client.executeSqlSimple(DATABASE, SCHEMA, sql);
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static ShellSqlServerClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.SQLSERVER);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(10);
        ShellSqlServerClient c = new ShellSqlServerClient(connect);
        c.start(10000);
        Assume.assumeTrue("client not connected", c.isConnected());
        return c;
    }

    private static String qualified(String name) {
        return wrap(SCHEMA) + "." + wrap(name);
    }

    private static String wrap(String name) {
        return "[" + name + "]";
    }

    private static String property(String key, String envKey, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(envKey);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
