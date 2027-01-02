package cn.oyzh.easyshell.trino;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.trino.object.TrinoColumn;
import cn.oyzh.easyshell.trino.object.TrinoTable;
import cn.oyzh.easyshell.util.trino.ShellTrinoColumnUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * Trino 表结构加字段真库验证：使用支持 {@code ALTER TABLE ADD COLUMN} 的 postgresql catalog。
 * <p>同时确认 EasyShell 的行级更新/删除仍保持 append-only 现状不变。</p>
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class TrinoAlterTableIntegrationTest {

    private static final String HOST = property("trino.host", "TRINO_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("trino.port", "TRINO_PORT", "18081"));

    private static final String USER = property("trino.user", "TRINO_USER", "trino");

    private static final String PASSWORD = property("trino.password", "TRINO_PASSWORD", "");

    private static final String CATALOG = "postgresql";

    private static final String SCHEMA = "public";

    private static final String TABLE = "pg_alter_it";

    private static ShellTrinoClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("Trino endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellTrinoColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.TRINO);
        connect.setName("trino-alter-it");
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(CATALOG + "/" + SCHEMA);
        connect.setConnectTimeOut(5);
        client = new ShellTrinoClient(connect);
        client.start(10000);
        assertTrue(client.isConnected());
        client.executeSqlSimple(CATALOG, SCHEMA, "DROP TABLE IF EXISTS \"" + CATALOG + "\".\"" + SCHEMA + "\".\"" + TABLE + "\"");
        client.executeSqlSimple(CATALOG, SCHEMA, "CREATE TABLE \"" + CATALOG + "\".\"" + SCHEMA + "\".\"" + TABLE + "\" (id bigint, name varchar(100), amount decimal(12,2))");
        client.executeSqlSimple(CATALOG, SCHEMA, "INSERT INTO \"" + CATALOG + "\".\"" + SCHEMA + "\".\"" + TABLE + "\" VALUES (1, 'one', 10.50), (2, 'two', 20.00)");
    }

    @AfterClass
    public static void tearDown() {
        if (client != null) {
            try {
                client.executeSqlSimple(CATALOG, SCHEMA, "DROP TABLE IF EXISTS \"" + CATALOG + "\".\"" + SCHEMA + "\".\"" + TABLE + "\"");
            } catch (Exception ignored) {
            }
            client.close();
        }
    }

    @Test
    public void addColumnSucceedsOnPostgresqlCatalogAndUpdateDeleteStayUnsupported() throws Exception {
        DBTableSelectParam select = new DBTableSelectParam(CATALOG, SCHEMA);
        select.setTableName(TABLE);
        select.setFull(true);
        TrinoTable loaded = client.selectTable(select);
        assertNotNull(loaded);
        List<String> before = loaded.getColumns().stream().map(DBColumn::getName).toList();
        assertEquals("加字段前列列表: " + before, List.of("id", "name", "amount"), before);

        TrinoTable edited = new TrinoTable(TABLE);
        edited.setDbName(CATALOG);
        edited.setSchema(SCHEMA);
        edited.setOriginalName(TABLE);
        edited.setColumns(DBColumns.of(new ArrayList<>(loaded.getColumns())));
        TrinoColumn extra = new TrinoColumn("extra_note");
        extra.setType("VARCHAR");
        extra.setCreated(true);
        List<DBColumn> columns = new ArrayList<>(loaded.getColumns());
        columns.add(extra);
        DBTableAlertParam<TrinoTable> alert = new DBTableAlertParam<>(edited);
        alert.setDbName(CATALOG);
        alert.setSchema(SCHEMA);
        alert.setTableName(TABLE);
        alert.setColumns(DBColumns.of(columns));
        client.alertTable(alert);

        TrinoTable reloaded = client.selectTable(select);
        assertNotNull(reloaded);
        List<String> after = reloaded.getColumns().stream().map(DBColumn::getName).toList();
        assertTrue("加字段后应回读到 extra_note: " + after, after.contains("extra_note"));
        assertEquals("加字段后列列表: " + after, 4, after.size());
        assertEquals(2L, count("SELECT COUNT(*) FROM \"" + CATALOG + "\".\"" + SCHEMA + "\".\"" + TABLE + "\""));
        client.executeSqlSimple(CATALOG, SCHEMA,
                "INSERT INTO \"" + CATALOG + "\".\"" + SCHEMA + "\".\"" + TABLE + "\" VALUES (3, 'three', 30.00, 'note')");
        DBQueryResults<? extends DBQueryResult> note = client.executeSql(CATALOG, SCHEMA,
                "SELECT extra_note FROM \"" + CATALOG + "\".\"" + SCHEMA + "\".\"" + TABLE + "\" WHERE id = 3");
        assertTrue(String.valueOf(note.getErrMsg()), note.isSuccess());
        assertEquals("note", note.getResults().getLast().getRecords().getFirst().getValue("extra_note"));

        // 更新、删除记录保持现状：即使底层 connector 支持 SQL UPDATE/DELETE，客户端仍保持 append-only 拒绝
        assertThrows(ShellException.class, () -> client.updateRecord(new DBRecordUpdateParam<>(CATALOG, SCHEMA)));
        assertThrows(ShellException.class, () -> client.deleteRecord(new DBRecordDeleteParam<>(CATALOG, SCHEMA)));
    }

    private static long count(String sql) {
        DBQueryResults<? extends DBQueryResult> results = client.executeSql(CATALOG, SCHEMA, sql);
        assertTrue(String.valueOf(results.getErrMsg()), results.isSuccess());
        return ((Number) results.getResults().getLast().getRecords().getFirst().getValue("_col0")).longValue();
    }

    private static String property(String key, String env, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(env);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
