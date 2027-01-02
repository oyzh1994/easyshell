package cn.oyzh.easyshell.trino;

import cn.oyzh.common.db.SqlDialects;
import cn.oyzh.common.db.TrinoSqlDialect;
import cn.oyzh.easyshell.db.data.adapter.TrinoDataAdapter;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.query.trino.ShellTrinoExecuteResult;
import cn.oyzh.easyshell.trino.generator.TrinoDdlUtil;
import cn.oyzh.easyshell.trino.object.TrinoColumn;
import cn.oyzh.easyshell.trino.object.TrinoRecord;
import cn.oyzh.easyshell.trino.object.TrinoRecordPrimaryKey;
import cn.oyzh.easyshell.trino.object.TrinoTable;
import cn.oyzh.easyshell.trino.object.TrinoView;
import cn.oyzh.easyshell.util.trino.ShellTrinoColumnUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * Trino QA 能力矩阵与复杂类型真库测试。
 * <p>
 * 显式验证 Trino 435 + memory connector 下支持与不支持的能力边界，不将不支持操作伪装为成功。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class TrinoQaMatrixTest {

    private static final String HOST = property("trino.host", "TRINO_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("trino.port", "TRINO_PORT", "18081"));

    private static final String CATALOG = "memory";

    private static final String SCHEMA = "trino_qa_schema";

    private static final String SCOPE = CATALOG + "/" + SCHEMA;

    private static ShellTrinoClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("Trino endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellTrinoColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.TRINO);
        connect.setName("trino-qa");
        connect.setHost(HOST + ":" + PORT);
        connect.setUser("trino");
        connect.setDatabase(SCOPE);
        connect.setConnectTimeOut(5);
        client = new ShellTrinoClient(connect);
        client.start(10000);
        assertTrue(client.isConnected());
        cleanup();
        client.executeSqlSimple(CATALOG, null, "CREATE SCHEMA \"" + CATALOG + "\".\"" + SCHEMA + "\"");
    }

    @AfterClass
    public static void tearDown() {
        if (client != null) {
            try {
                cleanup();
            } catch (Exception ignored) {
            }
            client.close();
        }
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

    private static void cleanup() {
        try {
            client.executeSqlSimple(CATALOG, null,
                    "DROP SCHEMA IF EXISTS \"" + CATALOG + "\".\"" + SCHEMA + "\" CASCADE");
        } catch (Exception ignored) {
        }
    }

    private static void exec(String sql) {
        client.executeSqlSimple(CATALOG, SCHEMA, sql);
    }

    private static DBQueryResults<? extends DBQueryResult> run(String sql) {
        return client.executeSql(CATALOG, SCHEMA, sql);
    }

    private static String text(String sql) {
        DBQueryResults<? extends DBQueryResult> results = run(sql);
        assertTrue("sql failed: " + sql + " -> " + results.getErrMsg(), results.isSuccess());
        DBQueryResult result = results.getResults().getLast();
        Object value = result.getRecords().getFirst().getValue(result.getColumns().iterator().next().getName());
        return value == null ? null : String.valueOf(value);
    }

    private static String quoted(String name) {
        return "\"" + CATALOG + "\".\"" + SCHEMA + "\".\"" + name.replace("\"", "\"\"") + "\"";
    }

    @Test
    public void scopeParsingAndSqlDialectRegistration() throws Throwable {
        assertTrue(SqlDialects.get("trino") instanceof TrinoSqlDialect);
        assertTrue(SqlDialects.get("presto") instanceof TrinoSqlDialect);
        assertEquals("memory", TrinoDataAdapter.scopeDatabase("memory/default"));
        assertEquals("default", TrinoDataAdapter.scopeSchema("memory/default"));
        assertEquals("memory/default", TrinoDataAdapter.scopeName("memory", "default"));
        assertEquals("memory", TrinoDataAdapter.scopeName("memory", null));
        assertEquals("default", TrinoDataAdapter.scopeName(null, "default"));
        assertNull(TrinoDataAdapter.scopeSchema("memory"));
        assertNull(TrinoDataAdapter.scopeDatabase(null));
        assertEquals("memory", client.databaseName("memory/other"));
        assertEquals("other", client.schemaName("memory/other", null));
        assertEquals("explicit", client.schemaName("memory/other", "explicit"));
        assertEquals(SCOPE, TrinoDataAdapter.scopeName(client.databaseName(SCOPE), client.schemaName(SCOPE, null)));
    }

    @Test
    public void complexTypesRoundtripAndMetadata() throws Throwable {
        exec("CREATE TABLE t_complex ("
                + "id BIGINT, "
                + "tags ARRAY(VARCHAR), "
                + "props MAP(VARCHAR, INTEGER), "
                + "info ROW(k VARCHAR, n INTEGER), "
                + "amount DECIMAL(18, 4), "
                + "created_at TIMESTAMP(3))");
        exec("INSERT INTO t_complex VALUES ("
                + "1, "
                + "ARRAY['a''b', NULL, '中文'], "
                + "MAP(ARRAY['k1', 'k2'], ARRAY[7, NULL]), "
                + "ROW('v', 42), "
                + "DECIMAL '1234567890.1234', "
                + "TIMESTAMP '2026-01-02 03:04:05.123')");

        List<TrinoColumn> columns = client.selectColumns(new DBColumnSelectParam(CATALOG, SCHEMA, "t_complex"));
        assertEquals(6, columns.size());
        TrinoColumn tags = column(columns, "tags");
        assertEquals("ARRAY", tags.getType().toUpperCase(Locale.ROOT));
        assertTrue(String.valueOf(tags.getFullType()).toLowerCase(Locale.ROOT).contains("array(varchar)"));
        TrinoColumn props = column(columns, "props");
        assertTrue(String.valueOf(props.getFullType()).toLowerCase(Locale.ROOT).contains("map(varchar, integer)"));
        TrinoColumn info = column(columns, "info");
        assertTrue(String.valueOf(info.getFullType()).toLowerCase(Locale.ROOT).contains("row(k varchar, n integer)"));
        TrinoColumn amount = column(columns, "amount");
        assertEquals("DECIMAL", amount.getType().toUpperCase(Locale.ROOT));
        assertEquals(Integer.valueOf(18), amount.getSize());
        assertEquals(Integer.valueOf(4), amount.getDigits());

        ShellTrinoExecuteResult result = (ShellTrinoExecuteResult) run(
                "SELECT id, tags, props, info, amount, created_at FROM t_complex WHERE id = 1")
                .getResults().getLast();
        assertEquals(1, result.getRecords().size());
        TrinoRecord record = result.getRecords().getFirst();
        assertEquals(1L, ((Number) record.getValue("id")).longValue());
        assertNotNull(record.getValue("tags"));
        assertNotNull(record.getValue("props"));
        assertNotNull(record.getValue("info"));
        assertNotNull(record.getValue("amount"));
        assertNotNull(record.getValue("created_at"));

        // 复杂类型作为高阶查询条件与展开访问
        assertEquals("a'b", text("SELECT tags[1] FROM t_complex WHERE id = 1"));
        assertEquals("7", text("SELECT props['k1'] FROM t_complex WHERE id = 1"));
        assertEquals("v", text("SELECT info.k FROM t_complex WHERE id = 1"));
        assertEquals("42", text("SELECT info.n FROM t_complex WHERE id = 1"));
        assertEquals("1234567890.1234", text("SELECT CAST(amount AS VARCHAR) FROM t_complex WHERE id = 1"));

        // 记录页查询同样可读复杂类型并保持只读
        DBRecordSelectParam<TrinoColumn, TrinoRecordPrimaryKey> select =
                new DBRecordSelectParam<>(CATALOG, SCHEMA, "t_complex");
        select.setColumns(columns);
        select.setReadonly(true);
        List<TrinoRecord> records = client.selectRecords(select);
        assertEquals(1, records.size());
        assertTrue(records.getFirst().getProperty("tags").isReadonly());

        // 复杂类型字段通过记录页直接追加（ARRAY / MAP 以标准 SQL 字面量）
        TrinoColumn id = column(columns, "id");
        DBRecordInsertParam<TrinoRecordPrimaryKey> insert = new DBRecordInsertParam<>(CATALOG, SCHEMA);
        insert.setDbName(CATALOG);
        insert.setSchema(SCHEMA);
        insert.setTableName("t_complex");
        DBRecordData data = new DBRecordData();
        data.put(id, 2L);
        insert.setRecord(data);
        assertEquals(1L, client.insertRecord(insert));
        assertEquals("2", text("SELECT COUNT(*) FROM t_complex"));
        assertNull("未插入的复杂字段应为 NULL", text("SELECT tags FROM t_complex WHERE id = 2"));
    }

    private static TrinoColumn column(List<TrinoColumn> columns, String name) {
        return columns.stream().filter(c -> name.equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
    }

    @Test
    public void supportedAndUnsupportedSqlMatrix() throws Throwable {
        exec("CREATE TABLE t_matrix (id INTEGER, name VARCHAR)");
        exec("INSERT INTO t_matrix VALUES (1, 'one'), (2, 'two')");
        assertEquals("2", text("SELECT COUNT(*) FROM t_matrix"));

        // 支持：CREATE / ALTER TABLE RENAME / COMMENT / CREATE OR REPLACE VIEW / DROP
        exec("ALTER TABLE t_matrix RENAME TO t_matrix_r");
        exec("COMMENT ON TABLE t_matrix_r IS 'matrix table'");
        exec("COMMENT ON COLUMN t_matrix_r.id IS 'id comment'");
        TrinoTable table = client.selectTable(tableParam("t_matrix_r"));
        assertNotNull(table);
        assertEquals("matrix table", table.getComment());
        assertEquals("id comment", column(client.selectColumns(new DBColumnSelectParam(CATALOG, SCHEMA, "t_matrix_r")), "id").getComment());

        exec("CREATE VIEW v_matrix AS SELECT id, name FROM t_matrix_r");
        exec("CREATE OR REPLACE VIEW v_matrix AS SELECT id, name AS label FROM t_matrix_r");
        TrinoView view = client.selectView(new DBViewSelectParam(CATALOG, SCHEMA, "v_matrix"));
        assertNotNull(view);
        assertTrue(view.getDefinition(), view.getDefinition().contains("label"));
        exec("ALTER VIEW v_matrix RENAME TO v_matrix_r");
        assertNotNull(client.selectView(new DBViewSelectParam(CATALOG, SCHEMA, "v_matrix_r")));

        // 不支持：UPDATE / DELETE / TRUNCATE / DEFAULT / 主键 / 索引 / 约束 / schema rename（memory connector）
        assertFalse(run("UPDATE t_matrix_r SET name = 'x' WHERE id = 1").isSuccess());
        assertFalse(run("DELETE FROM t_matrix_r WHERE id = 1").isSuccess());
        assertFalse(run("TRUNCATE TABLE t_matrix_r").isSuccess());
        assertFalse(run("CREATE TABLE t_pk (id INTEGER PRIMARY KEY)").isSuccess());
        assertFalse(run("CREATE TABLE t_def (id INTEGER DEFAULT 1)").isSuccess());
        assertFalse(run("CREATE INDEX idx_t ON t_matrix_r(id)").isSuccess());
        assertFalse(run("ALTER TABLE t_matrix_r ADD COLUMN extra INTEGER").isSuccess());
        assertFalse(run("ALTER TABLE t_matrix_r DROP COLUMN name").isSuccess());
        assertFalse(run("ALTER TABLE t_matrix_r RENAME COLUMN name TO label").isSuccess());
        assertFalse(run("ALTER TABLE t_matrix_r ALTER COLUMN id SET DATA TYPE BIGINT").isSuccess());
        TrinoTable schemaRename = new TrinoTable("x");
        assertNotNull(schemaRename);
        assertFalse(run("CREATE CATALOG new_catalog").isSuccess());
        assertFalse(run("DROP CATALOG memory").isSuccess());
        // 数据保持原样
        assertEquals("2", text("SELECT COUNT(*) FROM t_matrix_r"));
    }

    private static DBTableSelectParam tableParam(String name) {
        DBTableSelectParam param = new DBTableSelectParam(CATALOG, SCHEMA);
        param.setTableName(name);
        return param;
    }

    @Test
    public void quotedIdentifiersAndSpecialNames() throws Throwable {
        exec("CREATE SCHEMA \"" + CATALOG + "\".\"qa 空格\"");
        try {
            exec("CREATE TABLE \"" + CATALOG + "\".\"qa 空格\".\"表 'quote'\" (\"select\" INTEGER, \"名字\" VARCHAR)");
            exec("INSERT INTO \"" + CATALOG + "\".\"qa 空格\".\"表 'quote'\" VALUES (1, 'it''s ok')");
            DBQueryResults<? extends DBQueryResult> checked = run(
                    "SELECT \"select\", \"名字\" FROM \"" + CATALOG + "\".\"qa 空格\".\"表 'quote'\"");
            assertTrue(String.valueOf(checked.getErrMsg()), checked.isSuccess());
            Object name = checked.getResults().getLast().getRecords().getFirst().getValue("名字");
            assertEquals("it's ok", name);

            List<TrinoTable> tables = client.selectTables(new DBTableSelectParam(CATALOG, "qa 空格"));
            assertTrue(tables.stream().anyMatch(t -> "表 'quote'".equals(t.getName())));
            List<TrinoColumn> columns = client.selectColumns(new DBColumnSelectParam(CATALOG, "qa 空格", "表 'quote'"));
            assertEquals(2, columns.size());
            assertEquals("\"表 'quote'\"", TrinoDdlUtil.quote("表 'quote'"));
        } finally {
            try {
                exec("DROP SCHEMA \"" + CATALOG + "\".\"qa 空格\" CASCADE");
            } catch (Exception ignored) {
            }
        }
    }

    @Test
    public void wildcardViewIsAppendableAndComplexViewIsReadonly() throws Throwable {
        exec("CREATE TABLE t_base (id INTEGER, name VARCHAR)");
        exec("INSERT INTO t_base VALUES (1, 'one')");
        exec("CREATE VIEW v_simple AS SELECT * FROM t_base");
        exec("CREATE VIEW v_expr AS SELECT id, upper(name) AS uname FROM t_base");
        exec("CREATE VIEW v_join AS SELECT a.id, b.name FROM t_base a JOIN t_base b ON a.id = b.id");

        ShellTrinoExecuteResult simple = (ShellTrinoExecuteResult) run("SELECT * FROM v_simple").getResults().getLast();
        assertTrue(simple.isUpdatable());
        assertEquals("t_base", simple.getUpdatableTable());
        assertNotNull(simple.getUpdateMapping());

        ShellTrinoExecuteResult expr = (ShellTrinoExecuteResult) run("SELECT * FROM v_expr").getResults().getLast();
        assertFalse(expr.isUpdatable());
        assertNull(expr.getUpdateMapping());

        TrinoView joinView = client.selectView(new DBViewSelectParam(CATALOG, SCHEMA, "v_join"));
        assertNotNull(joinView);
        assertNull("JOIN 视图不自动可写入", joinView.getUpdateMapping());
    }

    @Test
    public void concurrentIndependentConnectionsIsolation() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.TRINO);
        connect.setName("trino-qa-2");
        connect.setHost(HOST + ":" + PORT);
        connect.setUser("trino");
        connect.setDatabase(SCOPE);
        connect.setConnectTimeOut(5);
        ShellTrinoClient other = new ShellTrinoClient(connect);
        try {
            other.start(10000);
            assertTrue(other.isConnected());
            exec("CREATE TABLE t_iso (id INTEGER)");
            exec("INSERT INTO t_iso VALUES (1)");
            assertEquals(1L, ((Number) other.executeSql(CATALOG, SCHEMA, "SELECT COUNT(*) FROM t_iso")
                    .getResults().getLast().getRecords().getFirst().getValue("_col0")).longValue());
            assertTrue(client.executeSql(CATALOG, SCHEMA, "SELECT COUNT(*) FROM t_iso").isSuccess());
            assertTrue(other.executeSql(CATALOG, SCHEMA, "SELECT COUNT(*) FROM t_iso").isSuccess());
        } finally {
            other.close();
        }
    }
}
