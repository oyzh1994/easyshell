package cn.oyzh.easyshell.postgresql;

import cn.oyzh.easyshell.db.record.ShellRecordUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecord;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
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
 * PostgreSQL 新建行默认值写入集成测试。
 * <p>
 * pg_get_expr 返回 {@code 'NEW'::character varying} 这类带类型转换的默认表达式，
 * 新建行填入单元格后必须剥离类型转换再绑定，否则 varchar(16) 会报 value too long；
 * now()/gen_random_uuid()/jsonb 等无法客户端求值的默认值应省略列交由数据库计算。</p>
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class PostgresqlDefaultValueIntegrationTest {

    private static final String HOST = property("pg.host", "PG_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("pg.port", "PG_PORT", "15432"));

    private static final String USER = property("pg.user", "PG_USER", "postgres");

    private static final String PASSWORD = property("pg.password", "PG_PASSWORD", "postgres@2026");

    private static final String SCHEMA = "easyshell_pg_default_it";

    private static final String TABLE = "default_record";

    private static ShellPostgresqlClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(HOST, PORT));
        Assume.assumeFalse("PostgreSQL password was not provided", PASSWORD.isBlank());
        ShellJdbcDriverContext.initialize();
        ShellPostgresqlColumnUtil.init();
        client = openClient();
        client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
        client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + SCHEMA + "\"");
        client.executeSqlSimple(null, null, "CREATE TABLE \"" + SCHEMA + "\".\"" + TABLE + "\" ("
                + "id serial PRIMARY KEY, "
                + "code varchar(16) NOT NULL DEFAULT 'NEW', "
                + "note varchar(32) DEFAULT 'O''Brien', "
                + "qty integer NOT NULL DEFAULT -1, "
                + "amount numeric(10,2) DEFAULT 12.50, "
                + "flag boolean NOT NULL DEFAULT true, "
                + "d date DEFAULT '2020-01-01', "
                + "ts timestamp NOT NULL DEFAULT now(), "
                + "created timestamptz DEFAULT CURRENT_TIMESTAMP, "
                + "raw bytea DEFAULT '\\x0102'::bytea, "
                + "meta jsonb DEFAULT '{}'::jsonb)");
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
     * 模拟记录页“添加记录”把所有字段默认值归一化填入单元格后插入
     */
    @Test
    public void addRecordWithPgDefaultsInsertsSuccessfully() throws Exception {
        List<PostgresqlColumn> columnList = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, TABLE));
        DBColumns<PostgresqlColumn> columns = new DBColumns<>(columnList);
        PostgresqlColumn codeColumn = columns.column("code");
        assertNotNull("列元数据缺少 code 列", codeColumn);
        // 数据字典原始默认值应保持 pg_get_expr 原文，归一化发生在新建行填入时
        assertTrue("code 默认值应包含类型转换: " + codeColumn.getDefaultValue(),
                String.valueOf(codeColumn.getDefaultValue()).contains("::character varying"));

        PostgresqlRecord record = new PostgresqlRecord(columns);
        for (PostgresqlColumn column : columnList) {
            Object value = column.supportDefaultValue()
                    ? ShellRecordUtil.normalizeNewRecordDefault(column.getDefaultValue(), DBDialect.POSTGRESQL)
                    : null;
            record.putValue(column, value);
        }
        assertEquals("NEW", record.getValue("code"));
        assertEquals(-1L, record.getValue("qty"));

        DBRecordInsertParam<?> insertParam = new DBRecordInsertParam<>(null, SCHEMA);
        insertParam.setTableName(TABLE);
        insertParam.setRecord(record.getRecordData());
        assertEquals(1, client.insertRecord(insertParam));

        try (Connection connection = client.connection(null, null);
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(
                     "SELECT code, note, qty, amount, flag, d, "
                             + "ts IS NOT NULL AS ts_not_null, "
                             + "created IS NOT NULL AS created_not_null, "
                             + "encode(raw, 'hex') AS raw_hex, meta::text AS meta_text "
                             + "FROM \"" + SCHEMA + "\".\"" + TABLE + "\" WHERE id = 1")) {
            assertTrue("插入后未查询到记录", resultSet.next());
            assertEquals("NEW", resultSet.getString("code"));
            assertEquals("O'Brien", resultSet.getString("note"));
            assertEquals(-1, resultSet.getInt("qty"));
            assertEquals("12.50", resultSet.getString("amount"));
            assertTrue(resultSet.getBoolean("flag"));
            assertEquals("2020-01-01", resultSet.getString("d"));
            assertTrue("timestamp 默认值应由数据库计算", resultSet.getBoolean("ts_not_null"));
            assertTrue("timestamptz 默认值应由数据库计算", resultSet.getBoolean("created_not_null"));
            assertEquals("0102", resultSet.getString("raw_hex"));
            assertEquals("{}", resultSet.getString("meta_text"));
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
