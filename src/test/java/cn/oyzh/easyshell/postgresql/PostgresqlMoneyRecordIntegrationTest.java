package cn.oyzh.easyshell.postgresql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecord;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecordPrimaryKey;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * PostgreSQL money 字段记录写入集成测试。
 * <p>
 * PostgreSQL 没有 double precision -> money 的 cast，界面输入的数值必须按
 * money 的文本输入格式绑定，否则新增/编辑保存会报 cannot cast type double precision to money。
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class PostgresqlMoneyRecordIntegrationTest {

    private static final String HOST = property("pg.host", "PG_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("pg.port", "PG_PORT", "15432"));

    private static final String USER = property("pg.user", "PG_USER", "postgres");

    private static final String PASSWORD = property("pg.password", "PG_PASSWORD", "postgres@2026");

    private static final String SCHEMA = "easyshell_pg_money_it";

    private static final String TABLE = "money_record";

    private static ShellPostgresqlClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(HOST, PORT));
        Assume.assumeFalse("PostgreSQL password was not provided", PASSWORD.isBlank());
        ShellJdbcDriverContext.initialize();
        client = openClient();
        client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
        client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + SCHEMA + "\"");
        client.executeSqlSimple(null, null, "CREATE TABLE \"" + SCHEMA + "\".\"" + TABLE
                + "\" (id integer PRIMARY KEY, c_money money)");
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
                client.close();
            }
        } finally {
            client = null;
        }
    }

    /**
     * 新增与编辑 money 字段时，数值参数必须能写入
     */
    @Test
    public void moneyColumnAcceptsNumericParameter() throws Exception {
        List<PostgresqlColumn> columnList = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, TABLE));
        DBColumns<PostgresqlColumn> columns = new DBColumns<>(columnList);
        assertTrue("列元数据缺少 money 列", columns.column("c_money") != null);

        PostgresqlRecord insert = new PostgresqlRecord(columns);
        insert.putValue("id", 1);
        insert.putValue("c_money", 1.2d);
        DBRecordInsertParam<?> insertParam = new DBRecordInsertParam<>(null, SCHEMA);
        insertParam.setTableName(TABLE);
        insertParam.setRecord(insert.getRecordData());
        assertEquals(1, client.insertRecord(insertParam));
        assertEquals("1.20", selectMoney());

        PostgresqlRecord update = new PostgresqlRecord(columns);
        update.putValue("id", 1);
        update.putValue("c_money", 2.3d);
        update.getProperty("c_money").setChanged(true);
        PostgresqlRecordPrimaryKey primaryKey = new PostgresqlRecordPrimaryKey();
        primaryKey.init(columns.column("id"), update);
        primaryKey.setData(1);
        primaryKey.setOriginalData(1);
        DBRecordUpdateParam<PostgresqlRecordPrimaryKey> updateParam = new DBRecordUpdateParam<>(null, SCHEMA);
        updateParam.setTableName(TABLE);
        updateParam.setRecord(update.getOriginalRecordData());
        updateParam.setUpdateRecord(update.getChangedRecordData());
        updateParam.setPrimaryKey(primaryKey);
        assertEquals(1, client.updateRecord(updateParam));
        assertEquals("2.30", selectMoney());
    }

    /**
     * 读取当前 money 值，转成 numeric 文本避免依赖 lc_monetary
     */
    private static String selectMoney() throws Exception {
        try (Connection connection = client.connection(null, null);
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT c_money::numeric::text FROM \""
                     + SCHEMA + "\".\"" + TABLE + "\" WHERE id = 1")) {
            assertTrue(resultSet.next());
            return resultSet.getString(1);
        }
    }

    private static ShellPostgresqlClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.POSTGRESQL);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(5);
        ShellPostgresqlClient postgresqlClient = new ShellPostgresqlClient(connect);
        postgresqlClient.start(5000);
        return postgresqlClient;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static String property(String key, String env, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(env);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
