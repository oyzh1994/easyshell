package cn.oyzh.easyshell.sqlserver;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.sqlserver.object.SqlServerFunction;
import cn.oyzh.easyshell.sqlserver.object.SqlServerProcedure;
import cn.oyzh.easyshell.sqlserver.object.SqlServerSequence;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTable;
import cn.oyzh.easyshell.sqlserver.object.SqlServerView;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * SQL Server 回读对象作用域回归测试。
 *
 * <p>SQLServer 是 connectByDatabase 方言：showCreateTable/View/Sequence/Function/Procedure
 * 都按对象自带的 dbName 建连接。selectXxx 回读时必须把查询库名回填到对象，否则对象 dbName
 * 为空、连接落到默认库 master，读不到目标库对象的定义。</p>
 *
 * <p>本测试用「不指定 database」的连接（默认库 master）读取另一个库 EASYSHELL_SQLSERVER 的对象。
 * 与 MySQL/PostgreSQL 的 selectXxx 回填 dbName 行为对齐。审计阶段曾实证：修复前这些回读对象
 * dbName=null 且 showCreateView/Function/Procedure/Sequence 定义长度为 0。</p>
 *
 * <p>反向验证：临时移除任一 setDbName 回填后，对应断言「dbName=目标库」精确失败。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class SqlServerReadbackScopeIntegrationTest {

    private static final String HOST = property("sqlserver.host", "SQLSERVER_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("sqlserver.port", "SQLSERVER_PORT", "14333"));
    private static final String USER = property("sqlserver.user", "SQLSERVER_USER", "sa");
    private static final String PASSWORD = property("sqlserver.password", "SQLSERVER_PASSWORD", "easyshell@2026");
    private static final String DATABASE = property("sqlserver.database", "SQLSERVER_DATABASE", "EASYSHELL_SQLSERVER");
    private static final String SCHEMA = "EASYSHELL_READBACK_SCOPE";

    private static ShellSqlServerClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        client = openClient();
        client.executeSqlSimple(DATABASE, null,
                "IF SCHEMA_ID('" + SCHEMA + "') IS NULL EXEC('CREATE SCHEMA ' + '" + wrap(SCHEMA) + "')");
        prepareFixture();
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                // 先删依赖对象，再删表，最后删 schema
                drop("V", "V_READBACK");
                drop("FN", "FN_READBACK");
                drop("P", "P_READBACK");
                drop("SO", "SEQ_READBACK");
                drop("U", "T_READBACK");
                client.executeSqlSimple(DATABASE, null,
                        "IF SCHEMA_ID('" + SCHEMA + "') IS NOT NULL EXEC('DROP SCHEMA ' + '" + wrap(SCHEMA) + "')");
                client.close();
            }
        } catch (Exception ignored) {
        }
    }

    @Test
    public void selectTableCarriesDbNameAndDefinitionReadable() {
        DBTableSelectParam param = new DBTableSelectParam(DATABASE, SCHEMA);
        param.setTableName("T_READBACK");
        SqlServerTable table = client.selectTable(param);
        assertNotNull("表应存在", table);
        assertEquals("表回读必须带目标库名", DATABASE, table.getDbName());
        assertEquals(SCHEMA, table.getSchema());
        String definition = client.showCreateTable(table);
        assertNotNull("表定义不应为空", definition);
        assertTrue("定义应包含表名: " + definition, definition.contains("T_READBACK"));
    }

    @Test
    public void selectViewCarriesDbNameAndDefinitionReadable() {
        DBViewSelectParam param = new DBViewSelectParam(DATABASE, SCHEMA, "V_READBACK");
        SqlServerView view = client.selectView(param);
        assertNotNull("视图应存在", view);
        assertEquals("视图回读必须带目标库名", DATABASE, view.getDbName());
        assertEquals(SCHEMA, view.getSchema());
        String definition = client.showCreateView(view);
        assertNotNull("视图定义不应为空", definition);
        assertTrue("定义应包含视图名: " + definition, definition.contains("V_READBACK"));
    }

    @Test
    public void selectSequenceCarriesDbNameAndDefinitionReadable() {
        DBSequenceSelectParam param = new DBSequenceSelectParam(DATABASE, SCHEMA, "SEQ_READBACK");
        SqlServerSequence sequence = client.selectSequence(param);
        assertNotNull("序列应存在", sequence);
        assertEquals("序列回读必须带目标库名", DATABASE, sequence.getDbName());
        assertEquals(SCHEMA, sequence.getSchema());
        String definition = client.showCreateSequence(sequence);
        assertNotNull("序列定义不应为空", definition);
        assertTrue("定义应包含序列名: " + definition, definition.contains("SEQ_READBACK"));
    }

    @Test
    public void selectFunctionCarriesDbNameAndDefinitionReadable() {
        DBFunctionSelectParam param = new DBFunctionSelectParam(DATABASE, SCHEMA, "FN_READBACK");
        SqlServerFunction function = client.selectFunction(param);
        assertNotNull("函数应存在", function);
        assertEquals("函数回读必须带目标库名", DATABASE, function.getDbName());
        assertEquals(SCHEMA, function.getSchema());
        String definition = client.showCreateFunction(function);
        assertNotNull("函数定义不应为空", definition);
        assertTrue("定义应包含函数名: " + definition, definition.contains("FN_READBACK"));
    }

    @Test
    public void selectProcedureCarriesDbNameAndDefinitionReadable() {
        DBProcedureSelectParam param = new DBProcedureSelectParam(DATABASE, SCHEMA, "P_READBACK");
        SqlServerProcedure procedure = client.selectProcedure(param);
        assertNotNull("过程应存在", procedure);
        assertEquals("过程回读必须带目标库名", DATABASE, procedure.getDbName());
        assertEquals(SCHEMA, procedure.getSchema());
        String definition = client.showCreateProcedure(procedure);
        assertNotNull("过程定义不应为空", definition);
        assertTrue("定义应包含过程名: " + definition, definition.contains("P_READBACK"));
    }

    // ===== 辅助方法 =====

    private static void drop(String objectType, String name) {
        client.executeSqlSimple(DATABASE, null,
                "IF OBJECT_ID('" + qualified(name) + "','" + objectType + "') IS NOT NULL DROP "
                        + dropKeyword(objectType) + " " + qualified(name));
    }

    private static String dropKeyword(String objectType) {
        switch (objectType) {
            case "V": return "VIEW";
            case "FN": return "FUNCTION";
            case "P": return "PROCEDURE";
            case "SO": return "SEQUENCE";
            default: return "TABLE";
        }
    }

    private static void prepareFixture() throws Exception {
        drop("V", "V_READBACK");
        drop("FN", "FN_READBACK");
        drop("P", "P_READBACK");
        drop("SO", "SEQ_READBACK");
        drop("U", "T_READBACK");
        client.executeSqlSimple(DATABASE, SCHEMA,
                "CREATE TABLE " + qualified("T_READBACK") + "([ID] INT, [NAME] NVARCHAR(50))");
        client.executeSqlSimple(DATABASE, SCHEMA,
                "CREATE VIEW " + qualified("V_READBACK") + " AS SELECT ID FROM " + qualified("T_READBACK"));
        client.executeSqlSimple(DATABASE, SCHEMA,
                "CREATE SEQUENCE " + qualified("SEQ_READBACK") + " START WITH 1 INCREMENT BY 1");
        client.executeSqlSimple(DATABASE, SCHEMA,
                "CREATE FUNCTION " + qualified("FN_READBACK") + " (@a INT) RETURNS INT AS BEGIN RETURN @a; END");
        client.executeSqlSimple(DATABASE, SCHEMA,
                "CREATE PROCEDURE " + qualified("P_READBACK") + " AS SELECT 1");
    }

    private static String property(String key, String env, String defaultValue) {
        String value = System.getProperty(key, System.getenv(env));
        return value == null || value.isBlank() ? defaultValue : value;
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
}
