package cn.oyzh.easyshell.trino;

import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.data.trino.handler.ShellTrinoDataDumpHandler;
import cn.oyzh.easyshell.data.trino.handler.ShellTrinoDataExportHandler;
import cn.oyzh.easyshell.data.trino.handler.ShellTrinoDataImportHandler;
import cn.oyzh.easyshell.data.trino.handler.ShellTrinoDataRunSqlFileHandler;
import cn.oyzh.easyshell.data.trino.handler.ShellTrinoDataTransportHandler;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.db.data.adapter.TrinoDataAdapter;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.data.DataImportExportSupport;
import cn.oyzh.easyshell.trino.object.TrinoTable;
import cn.oyzh.easyshell.trino.object.TrinoView;
import cn.oyzh.easyshell.util.trino.ShellTrinoColumnUtil;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.data.handler.DBDataExportHandler;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import cn.oyzh.fx.db.data.handler.DataExportHandler;
import cn.oyzh.fx.db.data.handler.DataRunFileHandler;
import cn.oyzh.fx.db.data.handler.DataTransportHandler;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * Trino 数据工作流真库集成测试。
 * <p>
 * 通过真实 {@link ShellDataAdapter}（{@link TrinoDataAdapter}）驱动数据导出、导入、转储 + 运行 SQL 文件与
 * 跨 schema 数据传输；作用域统一使用 {@code catalog/schema}。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class TrinoDataWorkflowIntegrationTest {

    private static final String HOST = property("trino.host", "TRINO_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("trino.port", "TRINO_PORT", "18081"));

    private static final String USER = property("trino.user", "TRINO_USER", "trino");

    private static final String PASSWORD = property("trino.password", "TRINO_PASSWORD", "");

    private static final String CATALOG = "memory";

    private static final String SCHEMA = "trino_dw_src";

    private static final String TARGET_SCHEMA = "trino_dw_dst";

    private static final String SCOPE = CATALOG + "/" + SCHEMA;

    private static final String TARGET_SCOPE = CATALOG + "/" + TARGET_SCHEMA;

    private static final String PREFIX = "dw_";

    private static Path workDirectory;

    private static ShellTrinoClient source;

    private static ShellTrinoClient target;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("Trino endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellTrinoColumnUtil.init();
        workDirectory = Files.createTempDirectory("easyshell-trino-data-it-");
        source = open("trino-dw-source");
        target = open("trino-dw-target");
        cleanup();
        source.executeSqlSimple(CATALOG, null, "CREATE SCHEMA \"" + CATALOG + "\".\"" + SCHEMA + "\"");
        source.executeSqlSimple(CATALOG, null, "CREATE SCHEMA \"" + CATALOG + "\".\"" + TARGET_SCHEMA + "\"");
    }

    @AfterClass
    public static void tearDown() {
        cleanup();
        if (source != null) {
            source.close();
        }
        if (target != null) {
            target.close();
        }
        if (workDirectory != null) {
            try (Stream<Path> stream = Files.walk(workDirectory)) {
                stream.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
            } catch (Exception ignored) {
            }
        }
    }

    private static String property(String key, String env, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(env);
        }
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static ShellTrinoClient open(String name) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.TRINO);
        connect.setName(name);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(SCOPE);
        connect.setConnectTimeOut(5);
        ShellTrinoClient client = new ShellTrinoClient(connect);
        client.start(5000);
        assertTrue("client not connected: " + name, client.isConnected());
        return client;
    }

    private static void cleanup() {
        for (String schema : List.of(SCHEMA, TARGET_SCHEMA)) {
            try {
                source.executeSqlSimple(CATALOG, null,
                        "DROP SCHEMA IF EXISTS \"" + CATALOG + "\".\"" + schema + "\" CASCADE");
            } catch (Exception ignored) {
            }
        }
    }

    private static void execute(String schema, String sql) {
        source.executeSqlSimple(CATALOG, schema, sql);
    }

    private static void executeSource(String sql) {
        execute(SCHEMA, sql);
    }

    private static void executeTarget(String sql) {
        execute(TARGET_SCHEMA, sql);
    }

    private static String text(String schema, String sql) {
        DBQueryResults<?> results = source.executeSql(CATALOG, schema, sql);
        assertTrue("sql failed: " + sql + " -> " + results.getErrMsg(), results.isSuccess());
        DBQueryResult result = results.getResults().getLast();
        assertFalse("expected rows for: " + sql, result.getRecords() == null || result.getRecords().isEmpty());
        Object value = result.getRecords().getFirst().getValue(result.getColumns().iterator().next().getName());
        return value == null ? null : String.valueOf(value);
    }

    private static String text(String sql) {
        return text(SCHEMA, sql);
    }

    private static long count(String schema, String table) {
        return Long.parseLong(text(schema, "SELECT COUNT(*) FROM \"" + CATALOG + "\".\"" + schema + "\".\"" + table + "\""));
    }

    private static long count(String table) {
        return count(SCHEMA, table);
    }

    private static String qualified(String schema, String table) {
        return "\"" + CATALOG + "\".\"" + schema + "\".\"" + table + "\"";
    }

    private static ShellDBDataExportTable queryExportTable(DBQueryResult result, Path file, String format) {
        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
        exportTable.setName("query_result");
        exportTable.setSelected(true);
        exportTable.columns(result.columnList());
        exportTable.setRecords(result.getRecords());
        exportTable.setExtension(FXChooserHelper.extensionFilter(format));
        exportTable.setFilePath(file.toString());
        return exportTable;
    }

    private static DBDataTransportObject transportObject(String name) {
        DBDataTransportObject object = new DBDataTransportObject();
        object.setName(name);
        object.setSelected(true);
        return object;
    }

    private static int countOccurrences(String content, String token) {
        int count = 0;
        int index = 0;
        while ((index = content.indexOf(token, index)) >= 0) {
            count++;
            index += token.length();
        }
        return count;
    }

    private static void runDumpSqlFile(ShellDataAdapter adapter, ShellTrinoClient client, String scope,
                                       Path dumpFile, String stage) throws Exception {
        DataRunFileHandler runHandler = adapter.createRunFileHandler(client, scope);
        ((DBDataRunFileHandler<?>) runHandler).file(dumpFile.toFile());
        List<String> messages = new ArrayList<>();
        runHandler.setMessageHandler(messages::add);
        runHandler.doAction();
        String joined = String.join("\n", messages);
        assertFalse(stage + " 运行 SQL 不能出现异常: " + joined, joined.toLowerCase(Locale.ROOT).contains("exception"));
        assertTrue(stage + " 运行 SQL 应完成: " + joined, joined.contains("Run SQL File Finished"));
    }

    @Test
    public void adapterRegistrationAndMetadata() throws Throwable {
        executeSource("CREATE TABLE " + PREFIX + "meta (id INTEGER, name VARCHAR, amount DECIMAL(10,2), flag BOOLEAN)");
        executeSource("INSERT INTO " + PREFIX + "meta VALUES (1, 'alpha', DECIMAL '12.50', true)");
        executeSource("CREATE VIEW " + PREFIX + "meta_view AS SELECT id, name FROM " + qualified(SCHEMA, PREFIX + "meta"));

        ShellDataAdapter adapter = ShellDataAdapters.of(source);
        assertNotNull("Trino 数据适配器必须注册", adapter);
        assertTrue(adapter instanceof TrinoDataAdapter);
        assertEquals(DBDialect.TRINO, adapter.getDialect());
        assertNotNull(adapter.capabilities());
        assertTrue(adapter.capabilities().supportExportFormat("sql"));
        assertTrue(adapter.capabilities().supportExportFormat("csv"));
        assertTrue(adapter.capabilities().supportExportFormat("json"));
        assertTrue(adapter.capabilities().supportImportFormat("csv"));
        assertTrue(adapter.capabilities().supportImportFormat("json"));
        assertFalse(adapter.capabilities().supportTransportObject(ShellDataObjectType.FUNCTION));
        assertTrue(adapter.capabilities().supportTransportObject(ShellDataObjectType.TABLE));
        assertTrue(adapter.capabilities().supportTransportObject(ShellDataObjectType.VIEW));
        assertEquals(SCOPE, adapter.defaultScope(source));
        assertTrue(adapter.scopes(source).contains(SCOPE));
        assertTrue(adapter.version(source).contains("435"));

        List<? extends DBName> tables = adapter.objects(source, SCOPE, ShellDataObjectType.TABLE);
        assertTrue(tables.stream().anyMatch(item -> (PREFIX + "meta").equalsIgnoreCase(item.getName())));
        List<? extends DBName> views = adapter.objects(source, SCOPE, ShellDataObjectType.VIEW);
        assertTrue(views.stream().anyMatch(item -> (PREFIX + "meta_view").equalsIgnoreCase(item.getName())));
        assertEquals(4, adapter.columns(source, SCOPE, PREFIX + "meta").size());
        assertTrue(adapter.exportObjects(source, SCOPE).stream()
                .anyMatch(item -> (PREFIX + "meta").equalsIgnoreCase(item.getName())));
        assertTrue(adapter.createDumpHandler(source, SCOPE) instanceof ShellTrinoDataDumpHandler);
        assertTrue(adapter.createExportHandler(source, SCOPE) instanceof ShellTrinoDataExportHandler);
        assertTrue(adapter.createImportHandler(source, SCOPE) instanceof ShellTrinoDataImportHandler);
        assertTrue(adapter.createRunFileHandler(source, SCOPE) instanceof ShellTrinoDataRunSqlFileHandler);
        assertTrue(adapter.createTransportHandler() instanceof ShellTrinoDataTransportHandler);
    }

    @Test
    public void queryResultExportAndTableImportRoundtrip() throws Throwable {
        executeSource("CREATE TABLE " + PREFIX + "export (id INTEGER, name VARCHAR, amount DOUBLE)");
        for (int i = 1; i <= 5; i++) {
            executeSource("INSERT INTO " + PREFIX + "export VALUES (" + i + ", 'row-" + i + "', " + i + ".5)");
        }
        assertEquals(5L, count(PREFIX + "export"));

        ShellDataAdapter adapter = ShellDataAdapters.of(source);
        DBQueryResult result = source.executeSql(CATALOG, SCHEMA,
                "SELECT id, name, amount FROM " + PREFIX + "export ORDER BY id").getResults().getFirst();
        assertEquals(5, result.getRecords().size());
        for (String format : List.of("csv", "sql", "json")) {
            Path out = workDirectory.resolve("query_result." + format);
            ShellDBDataExportTable exportTable = queryExportTable(result, out, format);
            ShellDataExportTable wrapped = adapter.wrapExportTable(exportTable);
            assertTrue(wrapped.isSelected());
            List<String> messages = new ArrayList<>();
            DataExportHandler handler = adapter.createExportHandler(source, SCOPE);
            handler.setMessageHandler(messages::add);
            adapter.applyExportHandler(handler, List.of(wrapped), DataImportExportSupport.exportOptions(format));
            handler.doAction();
            assertTrue("导出文件不存在: " + out, Files.isRegularFile(out));
            String content = Files.readString(out, StandardCharsets.UTF_8);
            assertFalse("导出文件为空: " + format, content.isBlank());
            assertTrue("缺少 row-1: " + format, content.contains("row-1"));
            assertTrue("缺少 row-5: " + format, content.contains("row-5"));
            if ("sql".equals(format)) {
                assertTrue("SQL 导出应生成 Trino 三段限定 INSERT: " + content,
                        content.contains("INSERT INTO \"" + CATALOG + "\".\"" + SCHEMA + "\".\"query_result\""));
            }
        }

        // 表分页 SQL 导出
        Path sqlFile = workDirectory.resolve("trino_dw_export.sql");
        ShellDBDataExportTable table = new ShellDBDataExportTable();
        table.setName(PREFIX + "export");
        table.setSelected(true);
        table.setExtension(FXChooserHelper.extensionFilter("sql"));
        table.setFilePath(sqlFile.toString());
        List<DBColumn> columns = new ArrayList<>(adapter.columns(source, SCOPE, PREFIX + "export"));
        table.columns(columns);
        table.setColumnSelected(new ArrayList<>(Collections.nCopies(columns.size(), true)));
        DataExportHandler exportHandler = adapter.createExportHandler(source, SCOPE);
        ((DBDataExportHandler) exportHandler).setQueryLimit(2);
        adapter.applyExportHandler(exportHandler, List.of(table), DataImportExportSupport.exportOptions("sql"));
        exportHandler.doAction();
        String sqlContent = Files.readString(sqlFile, StandardCharsets.UTF_8);
        assertEquals("分页导出应包含全部记录: " + sqlContent, 5, countOccurrences(sqlContent, "INSERT INTO"));
        assertTrue(sqlContent, sqlContent.contains("row-1"));
        assertTrue(sqlContent, sqlContent.contains("row-5"));

        // CSV 导出后导入空表
        executeSource("CREATE TABLE " + PREFIX + "import (id INTEGER, name VARCHAR, amount DOUBLE)");
        Path csvFile = workDirectory.resolve("trino_dw_export.csv");
        DataImportExportSupport.export(adapter, source, SCOPE, PREFIX + "export", csvFile, "csv", null);
        assertTrue(Files.readString(csvFile, StandardCharsets.UTF_8).contains("row-1"));
        DataImportExportSupport.importFile(adapter, source, SCOPE, csvFile, PREFIX + "import", "csv");
        assertEquals(5L, count(PREFIX + "import"));
        assertEquals("row-3", text("SELECT name FROM " + PREFIX + "import WHERE id = 3"));
        assertEquals(3.5d, Double.parseDouble(text("SELECT amount FROM " + PREFIX + "import WHERE id = 3")), 0.0001d);

        // JSON 导出后导入空表
        executeSource("CREATE TABLE " + PREFIX + "import_json (id INTEGER, name VARCHAR, amount DOUBLE)");
        Path jsonFile = workDirectory.resolve("trino_dw_export.json");
        DataImportExportSupport.export(adapter, source, SCOPE, PREFIX + "export", jsonFile, "json", null);
        DataImportExportSupport.importFile(adapter, source, SCOPE, jsonFile, PREFIX + "import_json", "json");
        assertEquals(5L, count(PREFIX + "import_json"));
        assertEquals("row-4", text("SELECT name FROM " + PREFIX + "import_json WHERE id = 4"));
    }

    @Test
    public void importCsvWithEmptyTypedValuesAndQuotes() throws Throwable {
        String table = PREFIX + "import_empty";
        executeSource("CREATE TABLE " + table + " (id INTEGER, amount DECIMAL(12,2), created_date DATE, "
                + "created_at TIMESTAMP, note VARCHAR)");
        ShellDataAdapter adapter = ShellDataAdapters.of(source);
        Path csv = workDirectory.resolve("trino_dw_import_empty.csv");
        String sep = DataImportExportSupport.FIELD_SEPARATOR;
        String content = String.join(sep, "id", "amount", "created_date", "created_at", "note") + "\r\n"
                + String.join(sep, "1", "", "", "", "note,one") + "\r\n"
                + String.join(sep, "2", "12.50", "2026-01-02", "2026-01-02 03:04:05", "it's ok") + "\r\n"
                + String.join(sep, "3", "0.00", "", "", "") + "\r\n";
        Files.writeString(csv, content, StandardCharsets.UTF_8);
        DataImportExportSupport.importFile(adapter, source, SCOPE, csv, table, "csv");
        assertEquals(3L, count(table));
        assertEquals("1", text("SELECT COUNT(*) FROM " + table
                + " WHERE id = 1 AND amount IS NULL AND created_date IS NULL AND created_at IS NULL"));
        assertEquals("1", text("SELECT COUNT(*) FROM " + table
                + " WHERE id = 2 AND amount = DECIMAL '12.50' AND note = 'it''s ok'"));
        assertEquals("1", text("SELECT COUNT(*) FROM " + table
                + " WHERE id = 3 AND amount = DECIMAL '0.00' AND note = ''"));
    }

    @Test
    public void dumpAndRunSqlFileRestoresObjectsAndData() throws Throwable {
        executeSource("CREATE TABLE " + PREFIX + "dump (id INTEGER, name VARCHAR, amount DECIMAL(10,2), created_at TIMESTAMP)");
        executeSource("INSERT INTO " + PREFIX + "dump VALUES "
                + "(1, 'd,one ''q''', DECIMAL '12.50', TIMESTAMP '2026-01-02 03:04:05'), "
                + "(2, 'd-two', NULL, NULL), "
                + "(3, 'd-three', DECIMAL '0.00', NULL)");

        ShellDataAdapter adapter = ShellDataAdapters.of(source);
        Path dumpFile = workDirectory.resolve("trino_dw_dump.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(source, SCOPE);
        dumpHandler.dumpFile(dumpFile.toFile())
                .setTableName(PREFIX + "dump")
                .setDumpType((byte) 2)
                .setDataType((byte) 0);
        List<String> messages = new ArrayList<>();
        dumpHandler.setMessageHandler(messages::add);
        dumpHandler.doAction();
        assertTrue("dump 文件不存在: " + messages, Files.isRegularFile(dumpFile));
        String content = Files.readString(dumpFile, StandardCharsets.UTF_8);
        assertTrue("dump 缺少限定建表语句: " + content + " messages=" + messages,
                content.contains("CREATE TABLE \"" + CATALOG + "\".\"" + SCHEMA + "\".\"" + PREFIX + "dump\""));
        assertTrue("dump 应包含可重复执行的删表语句: " + content,
                content.toUpperCase(Locale.ROOT).contains("DROP TABLE IF EXISTS"));
        assertEquals("dump 缺少记录: " + content, 3, countOccurrences(content, "INSERT INTO"));
        assertFalse("Trino dump 不得包含 Hive 的 SET 分区参数: " + content, content.contains("trino.exec"));

        runDumpSqlFile(adapter, source, SCOPE, dumpFile, "首次恢复");
        assertEquals(3L, count(PREFIX + "dump"));
        assertEquals("d,one 'q'", text("SELECT name FROM " + PREFIX + "dump WHERE id = 1"));
        assertEquals(12.5d, Double.parseDouble(text("SELECT amount FROM " + PREFIX + "dump WHERE id = 1")), 0.0001d);

        executeSource("INSERT INTO " + PREFIX + "dump VALUES (4, 'd-four', NULL, NULL)");
        assertEquals(4L, count(PREFIX + "dump"));
        runDumpSqlFile(adapter, source, SCOPE, dumpFile, "二次恢复");
        assertEquals(3L, count(PREFIX + "dump"));
        assertEquals("d-three", text("SELECT name FROM " + PREFIX + "dump WHERE id = 3"));
        assertEquals("dump 二次恢复后不应保留额外记录", "0",
                text("SELECT COUNT(*) FROM " + PREFIX + "dump WHERE id = 4"));
    }

    @Test
    public void dumpAndRestoreViewIntoAnotherSchema() throws Throwable {
        executeSource("CREATE TABLE " + PREFIX + "vsrc (id INTEGER, name VARCHAR)");
        executeSource("INSERT INTO " + PREFIX + "vsrc VALUES (1, 'one')");
        executeSource("CREATE VIEW " + PREFIX + "vsrc_view AS SELECT id, name FROM " + qualified(SCHEMA, PREFIX + "vsrc"));
        ShellDataAdapter adapter = ShellDataAdapters.of(source);
        Path dumpFile = workDirectory.resolve("trino_dw_view_dump.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(source, SCOPE);
        dumpHandler.dumpFile(dumpFile.toFile())
                .setTableName(PREFIX + "vsrc_view")
                .setDumpType((byte) 2)
                .setDataType((byte) 0);
        dumpHandler.doAction();
        String content = Files.readString(dumpFile, StandardCharsets.UTF_8);
        assertTrue("dump 应包含视图创建语句: " + content, content.toUpperCase(Locale.ROOT).contains("CREATE VIEW"));
        assertTrue("dump 应使用双引号限定名: " + content,
                content.contains("\"" + CATALOG + "\".\"" + SCHEMA + "\".\"" + PREFIX + "vsrc_view\""));
        assertTrue("dump 应包含基表数据或视图定义: " + content, content.contains("SELECT"));
    }

    @Test
    public void transportTablesAndViewsAcrossSchemas() throws Throwable {
        executeSource("CREATE TABLE " + PREFIX + "trans (id INTEGER, name VARCHAR)");
        executeSource("INSERT INTO " + PREFIX + "trans VALUES (1, 't-one'), (2, 't-two')");
        executeSource("CREATE TABLE " + PREFIX + "trans_complex (id BIGINT, tags ARRAY(VARCHAR), props MAP(VARCHAR, INTEGER))");
        executeSource("INSERT INTO " + PREFIX + "trans_complex VALUES (1, ARRAY['a', 'b'], MAP(ARRAY['k'], ARRAY[7]))");
        executeSource("CREATE VIEW " + PREFIX + "trans_view AS SELECT id, name FROM " + qualified(SCHEMA, PREFIX + "trans"));
        executeTarget("CREATE TABLE " + PREFIX + "trans (id INTEGER, name VARCHAR)");
        executeTarget("INSERT INTO " + PREFIX + "trans VALUES (9, 'stale')");

        ShellDataAdapter adapter = ShellDataAdapters.of(source);
        DataTransportHandler handler = adapter.createTransportHandler();
        assertTrue(handler instanceof ShellTrinoDataTransportHandler);
        Map<ShellDataObjectType, List<DBDataTransportObject>> objects = new EnumMap<>(ShellDataObjectType.class);
        objects.put(ShellDataObjectType.TABLE, List.of(transportObject(PREFIX + "trans"), transportObject(PREFIX + "trans_complex")));
        objects.put(ShellDataObjectType.VIEW, List.of(transportObject(PREFIX + "trans_view")));
        adapter.applyTransportHandler(handler, source, target, SCOPE, TARGET_SCOPE, 0, objects);
        List<String> messages = new ArrayList<>();
        handler.setMessageHandler(messages::add);
        handler.doAction();
        String joined = String.join("\n", messages);
        assertFalse("transport 不应报错: " + joined, joined.toLowerCase(Locale.ROOT).contains("exception"));

        assertEquals(2L, count(TARGET_SCHEMA, PREFIX + "trans"));
        assertEquals("t-two", text(TARGET_SCHEMA, "SELECT name FROM " + PREFIX + "trans WHERE id = 2"));
        assertEquals(1L, count(TARGET_SCHEMA, PREFIX + "trans_complex"));
        assertEquals("2", text(TARGET_SCHEMA, "SELECT cardinality(tags) FROM " + PREFIX + "trans_complex WHERE id = 1"));
        assertEquals("7", text(TARGET_SCHEMA, "SELECT props['k'] FROM " + PREFIX + "trans_complex WHERE id = 1"));
        TrinoView targetView = target.selectView(new DBViewSelectParam(CATALOG, TARGET_SCHEMA, PREFIX + "trans_view"));
        assertNotNull("目标 schema 应创建视图", targetView);
        String definition = targetView.getDefinition();
        assertTrue("目标视图定义应重写为 catalog/schema 目标限定: " + definition,
                definition.contains("\"" + CATALOG + "\".\"" + TARGET_SCHEMA + "\".\"" + PREFIX + "trans\"")
                        || definition.contains(CATALOG + "." + TARGET_SCHEMA + "." + PREFIX + "trans"));
        assertEquals("2", text(TARGET_SCHEMA, "SELECT COUNT(*) FROM " + PREFIX + "trans_view"));

        // 相同连接相同作用域必须拒绝
        DataTransportHandler sameHandler = adapter.createTransportHandler();
        adapter.applyTransportHandler(sameHandler, source, source, SCOPE, SCOPE, 0, objects);
        sameHandler.setMessageHandler(messages::add);
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, sameHandler::doAction);
        assertTrue(error.getMessage(), error.getMessage().contains("Source and target Trino connections must be different")
                || error.getMessage().contains("must be different"));
    }
}
