package cn.oyzh.easyshell.postgresql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecord;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecordPrimaryKey;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * PostgreSQL 枚举字段编辑集成测试。
 * <p>
 * 查询结果页使用非 schema 作用域连接执行 UPDATE，类型名 ?::mood 必须能在
 * 结果所属模式的 search_path 下解析，否则报 type "mood" does not exist。
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class PostgresqlEnumRecordIntegrationTest {

    private static final String HOST = property("pg.host", "PG_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("pg.port", "PG_PORT", "15432"));

    private static final String USER = property("pg.user", "PG_USER", "postgres");

    private static final String PASSWORD = property("pg.password", "PG_PASSWORD", "postgres@2026");

    private static final String SCHEMA = "easyshell_pg_enum_it";

    private static final String TABLE = "enum_record";

    private static ShellPostgresqlClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(HOST, PORT));
        Assume.assumeFalse("PostgreSQL password was not provided", PASSWORD.isBlank());
        ShellJdbcDriverContext.initialize();
        client = openClient();
        client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
        client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + SCHEMA + "\"");
        client.executeSqlSimple(null, null, "CREATE TYPE \"" + SCHEMA + "\".mood AS ENUM ('happy', 'sad')");
        client.executeSqlSimple(null, null, "CREATE TABLE \"" + SCHEMA + "\".\"" + TABLE
                + "\" (id integer PRIMARY KEY, c_enum \"" + SCHEMA + "\".mood)");
        client.executeSqlSimple(null, null, "INSERT INTO \"" + SCHEMA + "\".\"" + TABLE
                + "\" VALUES (1, 'happy')");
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
     * 查询结果编辑枚举字段能保存
     */
    @Test
    public void updateEnumColumnUsesSchemaScope() throws Exception {
        List<PostgresqlColumn> columnList = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, TABLE));
        DBColumns<PostgresqlColumn> columns = new DBColumns<>(columnList);
        assertNotNull(columns.column("c_enum"));

        PostgresqlRecord record = new PostgresqlRecord(columns);
        record.putValue("id", 1);
        record.putValue("c_enum", "sad");
        record.getProperty("c_enum").setChanged(true);
        PostgresqlRecordPrimaryKey primaryKey = new PostgresqlRecordPrimaryKey();
        primaryKey.init(columns.column("id"), record);
        primaryKey.setData(1);
        primaryKey.setOriginalData(1);
        DBRecordUpdateParam<PostgresqlRecordPrimaryKey> param = new DBRecordUpdateParam<>(null, SCHEMA);
        param.setTableName(TABLE);
        param.setRecord(record.getOriginalRecordData());
        param.setUpdateRecord(record.getChangedRecordData());
        param.setPrimaryKey(primaryKey);
        assertEquals(1, client.updateRecord(param));
        assertEquals("sad", selectEnum());
    }

    private static String selectEnum() throws Exception {
        try (Connection connection = client.connection(null, null);
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT c_enum::text FROM \""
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
