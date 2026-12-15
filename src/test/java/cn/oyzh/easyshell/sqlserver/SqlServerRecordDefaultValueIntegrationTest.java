package cn.oyzh.easyshell.sqlserver;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.db.record.ShellRecordUtil;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.sqlserver.object.SqlServerColumn;
import cn.oyzh.easyshell.sqlserver.object.SqlServerRecord;
import cn.oyzh.easyshell.sqlserver.object.SqlServerRecordPrimaryKey;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.record.DBRecordData;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * SQL Server 记录页新增行默认值回填后插入的真库回归测试。
 *
 * <p>SQL Server 数据字典的默认值定义是完整 SQL 表达式（{@code ((0))}、
 * {@code (N'NEW')}、{@code (SYSUTCDATETIME())}）。新增行若原样填入单元格并绑定参数，
 * 数值列会把 nvarchar 文本传给 numeric 列，报
 * 「Error converting data type nvarchar to numeric」；函数默认值则必须省略列交由数据库计算。</p>
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class SqlServerRecordDefaultValueIntegrationTest {

    private static final String HOST = property("sqlserver.host", "SQLSERVER_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("sqlserver.port", "SQLSERVER_PORT", "14333"));
    private static final String USER = property("sqlserver.user", "SQLSERVER_USER", "sa");
    private static final String PASSWORD = property("sqlserver.password", "SQLSERVER_PASSWORD", "easyshell@2026");
    private static final String DATABASE = property("sqlserver.database", "SQLSERVER_DATABASE", "EASYSHELL_SQLSERVER");
    private static final String SCHEMA = "EASYSHELL_RECORD_DEFAULT";
    private static final String TABLE = "QA_RECORD_DEFAULT";

    private static ShellSqlServerClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellSqlServerColumnUtil.init();
        client = openClient();
        client.executeSqlSimple(DATABASE, null,
                "IF SCHEMA_ID('" + SCHEMA + "') IS NULL EXEC('CREATE SCHEMA ' + '[" + SCHEMA + "]')");
        client.executeSqlSimple(DATABASE, null,
                "IF OBJECT_ID('" + qualified(TABLE) + "','U') IS NOT NULL DROP TABLE " + qualified(TABLE));
        client.executeSqlSimple(DATABASE, null, """
                CREATE TABLE %s (
                    [ID] BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
                    [STATUS] NVARCHAR(16) NOT NULL DEFAULT (N'NEW'),
                    [AMOUNT] DECIMAL(12,2) NOT NULL DEFAULT (0),
                    [CREATED_AT] DATETIME2(7) NOT NULL DEFAULT (SYSUTCDATETIME())
                )
                """.formatted(qualified(TABLE)));
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                client.executeSqlSimple(DATABASE, null,
                        "IF OBJECT_ID('" + qualified(TABLE) + "','U') IS NOT NULL DROP TABLE " + qualified(TABLE));
                client.executeSqlSimple(DATABASE, null,
                        "IF SCHEMA_ID('" + SCHEMA + "') IS NOT NULL EXEC('DROP SCHEMA [" + SCHEMA + "]')");
                client.close();
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * 模拟记录页新增行：按 addRecord 的默认值归一化逻辑填入全部列后插入，
     * 字面量默认值应还原为真实数据，函数默认值应省略列由数据库计算。
     */
    @Test
    public void newRecordWithDictionaryDefaultsInserts() throws Exception {
        List<SqlServerColumn> columnList = client.selectColumns(
                new DBColumnSelectParam(DATABASE, SCHEMA, TABLE));
        DBColumns<SqlServerColumn> columns = new DBColumns<>(columnList);
        SqlServerRecord record = new SqlServerRecord(columns);
        for (SqlServerColumn column : columns) {
            Object value = column.supportDefaultValue()
                    ? ShellRecordUtil.normalizeNewRecordDefault(
                    column.getDefaultValue(), DBDialect.SQLSERVER) : null;
            record.putValue(column, value);
        }
        // 归一化后：数值是 Number 而不是 "((0))"，表达式默认值为 null
        assertEquals(0L, record.getValue("AMOUNT"));
        assertEquals("NEW", record.getValue("STATUS"));
        assertEquals(null, record.getValue("CREATED_AT"));

        DBRecordData data = record.getRecordData();
        SqlServerRecordPrimaryKey primaryKey = new SqlServerRecordPrimaryKey();
        primaryKey.init(columns.column("ID"), record);
        DBRecordInsertParam<SqlServerRecordPrimaryKey> param =
                new DBRecordInsertParam<>(null, DATABASE);
        param.setSchema(SCHEMA);
        param.setTableName(TABLE);
        param.setRecord(data);
        param.setPrimaryKey(primaryKey);
        assertEquals(1, client.insertRecord(param));

        try (Connection connection = client.connection(DATABASE, null);
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(
                     "SELECT [STATUS], [AMOUNT], [CREATED_AT] FROM " + qualified(TABLE))) {
            assertTrue(resultSet.next());
            assertEquals("NEW", resultSet.getString(1));
            assertEquals(new BigDecimal("0.00"), resultSet.getBigDecimal(2));
            assertNotNull("函数默认值应由数据库计算", resultSet.getTimestamp(3));
        }
    }

    private static String qualified(String name) {
        return "[" + SCHEMA + "].[" + name + "]";
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception ex) {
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
        connect.setDatabase(DATABASE);
        ShellSqlServerClient c = new ShellSqlServerClient(connect);
        c.start(10000);
        Assume.assumeTrue("client not connected", c.isConnected());
        return c;
    }

    private static String property(String key, String envKey, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(envKey);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
