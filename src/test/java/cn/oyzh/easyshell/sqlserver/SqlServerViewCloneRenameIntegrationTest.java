package cn.oyzh.easyshell.sqlserver;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.sqlserver.object.SqlServerView;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerColumnUtil;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Locale;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * SQL Server 视图克隆「无反应」与重命名失败回归测试。
 *
 * <p>对应用户报告：SQLServer 上克隆视图点了没反应（无成功/失败、也不出现新视图），重命名视图失败。
 * 根因是 SQLServer 为库+模式分层方言、连接按库划分，但
 * {@code ShellSqlServerClient.moduleDefinition}（读视图定义）与 {@code renameObject}（sp_rename）
 * 用无参 {@code connection()} 取到的是服务器默认库（master）：连接不指定 database、浏览其他库时，
 * 查不到目标 schema 的对象——定义读出空串使 cloneView 执行空 SQL 静默成功（克隆无反应），
 * sp_rename 在 master 里找不到对象报「@objname ambiguous」（重命名失败）。</p>
 *
 * <p>本类刻意用<b>不指定 database 的连接</b>（默认库），在另一个库建视图，精确复现用户场景；
 * 修复后按对象 dbName 切库，定义可读、克隆与重命名均成功。</p>
 *
 * <p>反向验证：把 moduleDefinition 的 {@code connection(database, null)} 改回 {@code connection()}，
 * 定义读空，{@link #cloneViewCreatesReadableView()} 精确失败；把 renameObject 的改回无参连接，
 * sp_rename 报 ambiguous，{@link #renameViewSucceedsInTargetDatabase()} 精确失败。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class SqlServerViewCloneRenameIntegrationTest {

    private static final String HOST = property("sqlserver.host", "SQLSERVER_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("sqlserver.port", "SQLSERVER_PORT", "14333"));
    private static final String USER = property("sqlserver.user", "SQLSERVER_USER", "sa");
    private static final String PASSWORD = property("sqlserver.password", "SQLSERVER_PASSWORD", "easyshell@2026");
    private static final String DATABASE = property("sqlserver.database", "SQLSERVER_DATABASE", "EASYSHELL_SQLSERVER");
    private static final String SCHEMA = "EASYSHELL_VIEW_CR";

    private static final String BASE = "v_cr_base";
    private static final String SRC = "v_cr_src";          // 供定义读取 / 克隆用例
    private static final String CLONE = "v_cr_clone";
    private static final String RENAME_SRC = "v_cr_rename_src"; // 供重命名用例（独立，避免顺序耦合）
    private static final String RENAMED = "v_cr_renamed";

    /** 不指定 database 的连接：模拟用户连到服务器默认库后浏览其他库的场景。 */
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
        prepareFixture();
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                for (String view : new String[]{SRC, CLONE, RENAME_SRC, RENAMED, "v_cr_no_such_clone"}) {
                    client.executeSqlSimple(DATABASE, SCHEMA,
                            "IF OBJECT_ID('" + qualified(view) + "','V') IS NOT NULL DROP VIEW " + qualified(view));
                }
                client.executeSqlSimple(DATABASE, SCHEMA,
                        "IF OBJECT_ID('" + qualified(BASE) + "','U') IS NOT NULL DROP TABLE " + qualified(BASE));
                client.close();
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * 定义读取必须按对象 dbName 切库，不能落到默认库（master）。
     * <p>反向验证：moduleDefinition 改回无参 connection，此处因定义为空而失败。</p>
     */
    @Test
    public void showCreateViewReadsDefinitionFromTargetDatabase() {
        String ddl = client.showCreateView(client.view(DATABASE, SCHEMA, SRC));
        assertTrue("目标库视图定义不应为空: " + ddl, ddl != null && !ddl.isBlank());
        assertTrue("定义应包含视图名: " + ddl, ddl.toUpperCase(Locale.ROOT).contains(SRC.toUpperCase(Locale.ROOT)));
    }

    /**
     * 克隆视图必须真正建出新对象、且可回读；定义头指向新视图名。
     * <p>反向验证：定义读空时 cloneView 执行空 SQL 静默成功，此处回读为 null 而失败。</p>
     */
    @Test
    public void cloneViewCreatesReadableView() {
        client.cloneView(new DBCloneParam(DATABASE, SCHEMA, SRC, CLONE, false));
        assertNotNull("克隆视图应可回读", client.selectView(new DBViewSelectParam(DATABASE, SCHEMA, CLONE)));
        String ddl = client.showCreateView(client.view(DATABASE, SCHEMA, CLONE));
        assertTrue("克隆定义应指向新视图名: " + ddl,
                ddl.toUpperCase(Locale.ROOT).contains(CLONE.toUpperCase(Locale.ROOT)));
    }

    /**
     * 重命名视图必须在目标库执行：旧名消失、新名可读。
     * <p>反向验证：renameObject 改回无参 connection，sp_rename 报 @objname ambiguous 精确失败。</p>
     */
    @Test
    public void renameViewSucceedsInTargetDatabase() {
        client.renameView(new DBRenameParam(DATABASE, SCHEMA, RENAME_SRC, RENAMED));
        assertNull("旧名应不复存在", client.selectView(new DBViewSelectParam(DATABASE, SCHEMA, RENAME_SRC)));
        assertNotNull("新名应可回读", client.selectView(new DBViewSelectParam(DATABASE, SCHEMA, RENAMED)));
    }

    /**
     * 防御：源视图定义为空时克隆必须明确报错，不能静默"成功"制造无反应。
     */
    @Test
    public void cloneViewRejectsEmptyDefinition() {
        try {
            client.cloneView(new DBCloneParam(DATABASE, SCHEMA, "v_cr_no_such_view", "v_cr_no_such_clone", false));
            fail("源视图不存在时应抛异常，不得静默成功");
        } catch (Exception expected) {
            assertTrue("应提示定义为空: " + expected.getMessage(),
                    String.valueOf(expected.getMessage()).toLowerCase(Locale.ROOT).contains("empty"));
        }
    }

    // ===== 辅助方法 =====

    private static void prepareFixture() throws Exception {
        client.executeSqlSimple(DATABASE, SCHEMA,
                "IF OBJECT_ID('" + qualified(BASE) + "','U') IS NOT NULL DROP TABLE " + qualified(BASE));
        client.executeSqlSimple(DATABASE, SCHEMA,
                "CREATE TABLE " + qualified(BASE) + "([id] INT, [name] NVARCHAR(50))");
        client.executeSqlSimple(DATABASE, SCHEMA,
                "INSERT INTO " + qualified(BASE) + " VALUES (1,'a'),(2,'b')");
        createView(SRC);
        createView(RENAME_SRC);
    }

    private static void createView(String name) {
        SqlServerView view = new SqlServerView();
        view.setDbName(DATABASE);
        view.setSchema(SCHEMA);
        view.setName(name);
        view.setDefinition("SELECT [id],[name] FROM " + qualified(BASE));
        client.createView(new DBViewCreateParam<>(view));
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    /** 不设置 database，模拟默认库连接。 */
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
