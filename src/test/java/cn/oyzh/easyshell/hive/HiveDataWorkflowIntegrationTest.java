package cn.oyzh.easyshell.hive;

import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.data.hive.handler.ShellHiveDataDumpHandler;
import cn.oyzh.easyshell.data.hive.handler.ShellHiveDataExportHandler;
import cn.oyzh.easyshell.data.hive.handler.ShellHiveDataImportHandler;
import cn.oyzh.easyshell.data.hive.handler.ShellHiveDataRunSqlFileHandler;
import cn.oyzh.easyshell.data.hive.handler.ShellHiveDataTransportHandler;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.HiveDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.hive.object.HiveTable;
import cn.oyzh.easyshell.hive.object.HiveView;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.data.DataImportExportSupport;
import cn.oyzh.easyshell.util.hive.ShellHiveColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBName;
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
import java.util.Comparator;
import java.util.Collections;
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
 * Hive 数据工作流真库集成测试。
 * <p>
 * 覆盖数据适配器与能力、查询结果导出、表分页导出、CSV/JSON 导入、
 * 转储与运行 SQL 文件、同服务跨连接的表/视图/数据传输。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class HiveDataWorkflowIntegrationTest {

    private static final String HOST = property("hive.host", "HIVE_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("hive.port", "HIVE_PORT", "10000"));

    private static final String USER = property("hive.user", "HIVE_USER", "hive");

    private static final String PASSWORD = property("hive.password", "HIVE_PASSWORD", "");

    private static final String DATABASE = property("hive.database", "HIVE_DATABASE", "default");

    private static final String PREFIX = "hn_dw_";

    private static Path workDirectory;

    private static ShellHiveClient source;

    private static ShellHiveClient target;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("Hive endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellHiveColumnUtil.init();
        workDirectory = Files.createTempDirectory("easyshell-hive-data-it-");
        source = open("hive-dw-source", null);
        cleanup(source);
    }

    @AfterClass
    public static void tearDown() {
        cleanup(source);
        cleanup(target);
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

    private static ShellHiveClient open(String name, String env) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.HIVE);
        connect.setName(name);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(DATABASE);
        connect.setEnvironment(env);
        connect.setConnectTimeOut(5);
        ShellHiveClient client = new ShellHiveClient(connect);
        client.start(5000);
        assertTrue("client not connected", client.isConnected());
        return client;
    }

    private static ShellHiveClient targetClient() throws Throwable {
        if (target == null) {
            // 相同服务地址但不同会话参数，用于验证跨连接传输而非同连接拒绝
            target = open("hive-dw-target", "hive.fetch.task.conversion=more");
            cleanup(target);
        }
        return target;
    }

    private static void cleanup(ShellHiveClient client) {
        if (client == null || !client.isConnected()) {
            return;
        }
        try {
            for (HiveView view : client.<HiveView>selectViews(
                    new DBViewSelectParam(DATABASE, null, null))) {
                if (view.getName() != null && view.getName().toLowerCase(Locale.ROOT).startsWith(PREFIX)) {
                    try {
                        client.dropViewIfExists(view);
                    } catch (Exception ignored) {
                    }
                }
            }
        } catch (Exception ignored) {
        }
        try {
            for (HiveTable table : client.<HiveTable>selectTables(
                    new DBTableSelectParam(DATABASE, null))) {
                if (table.getName() != null && table.getName().toLowerCase(Locale.ROOT).startsWith(PREFIX)) {
                    try {
                        client.dropTable(table);
                    } catch (Exception ignored) {
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static void execute(ShellHiveClient client, String sql) {
        execute(client, DATABASE, sql);
    }

    private static void execute(ShellHiveClient client, String dbName, String sql) {
        client.executeSqlSimple(dbName, null, sql);
    }

    private static String text(ShellHiveClient client, String sql) {
        return text(client, DATABASE, sql);
    }

    private static String text(ShellHiveClient client, String dbName, String sql) {
        DBQueryResults<?> results = client.executeSql(dbName, null, sql);
        assertTrue("sql failed: " + sql + " -> " + results.getErrMsg(), results.isSuccess());
        DBQueryResult result = results.getResults().getLast();
        assertFalse("expected rows for: " + sql, result.getRecords() == null || result.getRecords().isEmpty());
        Object value = result.getRecords().getFirst().getValue(result.getColumns().iterator().next().getName());
        return value == null ? null : String.valueOf(value);
    }

    private static long count(ShellHiveClient client, String table) {
        return count(client, DATABASE, table);
    }

    private static long count(ShellHiveClient client, String dbName, String table) {
        return Long.parseLong(text(client, dbName, "SELECT COUNT(*) FROM " + dbName + "." + table));
    }

    private static DBTableSelectParam tableParam(String name) {
        DBTableSelectParam param = new DBTableSelectParam(DATABASE, null);
        param.setTableName(name);
        return param;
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

    @Test
    public void adapterRegistrationAndMetadata() throws Throwable {
        execute(source, "DROP TABLE IF EXISTS " + PREFIX + "meta");
        execute(source, "DROP VIEW IF EXISTS " + PREFIX + "meta_view");
        execute(source, "CREATE TABLE " + PREFIX + "meta (id INT, name STRING, amount DECIMAL(10,2), flag BOOLEAN) STORED AS ORC");
        execute(source, "INSERT INTO " + PREFIX + "meta VALUES (1, 'alpha', CAST('12.50' AS DECIMAL(10,2)), true)");
        execute(source, "CREATE VIEW " + PREFIX + "meta_view AS SELECT id, name FROM " + PREFIX + "meta");

        ShellDataAdapter adapter = ShellDataAdapters.of(source);
        assertNotNull("Hive 数据适配器必须注册", adapter);
        assertTrue(adapter instanceof HiveDataAdapter);
        assertEquals(DBDialect.HIVE, adapter.getDialect());
        assertNotNull(adapter.capabilities());
        assertTrue(adapter.capabilities().supportExportFormat("sql"));
        assertTrue(adapter.capabilities().supportExportFormat("csv"));
        assertTrue(adapter.capabilities().supportImportFormat("csv"));
        assertTrue(adapter.capabilities().supportImportFormat("json"));
        assertFalse(adapter.capabilities().supportTransportObject(ShellDataObjectType.FUNCTION));
        assertTrue(adapter.capabilities().supportTransportObject(ShellDataObjectType.TABLE));
        assertTrue(adapter.capabilities().supportTransportObject(ShellDataObjectType.VIEW));
        assertEquals("sql", adapter.capabilities().defaultExportFormat());
        assertEquals(DATABASE, adapter.defaultScope(source));
        assertTrue(adapter.scopes(source).contains(DATABASE));
        assertTrue(adapter.version(source).startsWith("4.0.1"));

        String scope = adapter.defaultScope(source);
        List<? extends DBName> tables = adapter.objects(source, scope, ShellDataObjectType.TABLE);
        assertTrue(tables.stream().anyMatch(item -> (PREFIX + "meta").equalsIgnoreCase(item.getName())));
        List<? extends DBName> views = adapter.objects(source, scope, ShellDataObjectType.VIEW);
        assertTrue(views.stream().anyMatch(item -> (PREFIX + "meta_view").equalsIgnoreCase(item.getName())));
        assertEquals(4, adapter.columns(source, scope, PREFIX + "meta").size());
        assertTrue(adapter.exportObjects(source, scope).stream()
                .anyMatch(item -> (PREFIX + "meta").equalsIgnoreCase(item.getName())));
        assertTrue(adapter.createDumpHandler(source, scope) instanceof ShellHiveDataDumpHandler);
        assertTrue(adapter.createExportHandler(source, scope) instanceof ShellHiveDataExportHandler);
        assertTrue(adapter.createImportHandler(source, scope) instanceof ShellHiveDataImportHandler);
        assertTrue(adapter.createRunFileHandler(source, scope) instanceof ShellHiveDataRunSqlFileHandler);
        assertTrue(adapter.createTransportHandler() instanceof ShellHiveDataTransportHandler);
    }

    @Test
    public void queryResultExportAndTableImportRoundtrip() throws Throwable {
        execute(source, "DROP TABLE IF EXISTS " + PREFIX + "export");
        execute(source, "DROP TABLE IF EXISTS " + PREFIX + "import");
        execute(source, "DROP TABLE IF EXISTS " + PREFIX + "import_json");
        execute(source, "CREATE TABLE " + PREFIX + "export (id INT, name STRING, amount DOUBLE) STORED AS ORC");
        for (int i = 1; i <= 5; i++) {
            execute(source, "INSERT INTO " + PREFIX + "export VALUES (" + i + ", 'row-" + i + "', " + i + ".5)");
        }
        assertEquals(5L, count(source, PREFIX + "export"));

        ShellDataAdapter adapter = ShellDataAdapters.of(source);
        String scope = adapter.defaultScope(source);

        // 查询结果导出
        DBQueryResult result = source.executeSql(DATABASE, null,
                "SELECT id, name, amount FROM " + PREFIX + "export ORDER BY id").getResults().getFirst();
        assertEquals(5, result.getRecords().size());
        for (String format : List.of("csv", "sql", "json")) {
            Path out = workDirectory.resolve("query_result." + format);
            ShellDBDataExportTable exportTable = queryExportTable(result, out, format);
            ShellDataExportTable wrapped = adapter.wrapExportTable(exportTable);
            assertTrue(wrapped.isSelected());
            assertEquals("query_result", wrapped.getName());
            List<String> messages = new ArrayList<>();
            DataExportHandler handler = adapter.createExportHandler(source, scope);
            handler.setMessageHandler(messages::add);
            adapter.applyExportHandler(handler, List.of(wrapped), DataImportExportSupport.exportOptions(format));
            handler.doAction();
            assertTrue("导出文件不存在: " + out, Files.isRegularFile(out));
            String content = Files.readString(out, StandardCharsets.UTF_8);
            assertFalse("导出文件为空: " + format, content.isBlank());
            assertTrue("缺少 alpha 行: " + format, content.contains("row-1"));
            assertTrue("缺少 omega 行: " + format, content.contains("row-5"));
            if ("sql".equals(format)) {
                assertTrue("SQL 导出应生成 Hive INSERT: " + content, content.contains("INSERT INTO"));
            }
        }

        // 表分页 SQL 导出
        Path sqlFile = workDirectory.resolve("hn_dw_export.sql");
        ShellDBDataExportTable table = new ShellDBDataExportTable();
        table.setName(PREFIX + "export");
        table.setSelected(true);
        table.setExtension(FXChooserHelper.extensionFilter("sql"));
        table.setFilePath(sqlFile.toString());
        List<DBColumn> columns = new ArrayList<>(adapter.columns(source, scope, PREFIX + "export"));
        table.columns(columns);
        table.setColumnSelected(new ArrayList<>(Collections.nCopies(columns.size(), true)));
        DataExportHandler exportHandler = adapter.createExportHandler(source, scope);
        ((DBDataExportHandler) exportHandler).setQueryLimit(2);
        adapter.applyExportHandler(exportHandler, List.of(table), DataImportExportSupport.exportOptions("sql"));
        exportHandler.doAction();
        String sqlContent = Files.readString(sqlFile, StandardCharsets.UTF_8);
        assertEquals("分页导出应包含全部记录: " + sqlContent, 5, countOccurrences(sqlContent, "INSERT INTO"));
        assertTrue(sqlContent, sqlContent.contains("row-1"));
        assertTrue(sqlContent.contains("row-5"));

        // CSV 导出后导入空表
        execute(source, "CREATE TABLE " + PREFIX + "import (id INT, name STRING, amount DOUBLE) STORED AS ORC");
        Path csvFile = workDirectory.resolve("hn_dw_export.csv");
        DataImportExportSupport.export(adapter, source, scope, PREFIX + "export", csvFile, "csv", null);
        assertTrue(Files.readString(csvFile, StandardCharsets.UTF_8).contains("row-1"));
        DataImportExportSupport.importFile(adapter, source, scope, csvFile, PREFIX + "import", "csv");
        assertEquals(5L, count(source, PREFIX + "import"));
        assertEquals("row-3", text(source, "SELECT name FROM " + PREFIX + "import WHERE id = 3"));
        assertEquals(3.5d, Double.parseDouble(text(source, "SELECT amount FROM " + PREFIX + "import WHERE id = 3")), 0.0001d);

        // JSON 导出后导入空表
        execute(source, "CREATE TABLE " + PREFIX + "import_json (id INT, name STRING, amount DOUBLE) STORED AS ORC");
        Path jsonFile = workDirectory.resolve("hn_dw_export.json");
        DataImportExportSupport.export(adapter, source, scope, PREFIX + "export", jsonFile, "json", null);
        DataImportExportSupport.importFile(adapter, source, scope, jsonFile, PREFIX + "import_json", "json");
        assertEquals(5L, count(source, PREFIX + "import_json"));
        assertEquals("row-4", text(source, "SELECT name FROM " + PREFIX + "import_json WHERE id = 4"));
    }

    @Test
    public void importCsvWithEmptyTypedValues() throws Throwable {
        String table = PREFIX + "import_empty";
        execute(source, "DROP TABLE IF EXISTS " + table);
        execute(source, "CREATE TABLE " + table + " (id INT, amount DECIMAL(12,2), "
                + "created_date DATE, created_at TIMESTAMP, note STRING, tags ARRAY<STRING>) STORED AS ORC");
        ShellDataAdapter adapter = ShellDataAdapters.of(source);
        String scope = adapter.defaultScope(source);
        Path csv = workDirectory.resolve("hn_dw_import_empty.csv");
        String sep = DataImportExportSupport.FIELD_SEPARATOR;
        String content = String.join(sep, "id", "amount", "created_date", "created_at", "note", "tags") + "\n"
                + String.join(sep, "1", "", "", "", "note-one", "") + "\n"
                + String.join(sep, "2", "12.50", "2026-01-02", "2026-01-02 03:04:05", "note-two", "") + "\n"
                + String.join(sep, "3", "0.00", "", "", "", "") + "\n";
        Files.writeString(csv, content, StandardCharsets.UTF_8);
        DataImportExportSupport.importFile(adapter, source, scope, csv, table, "csv");
        assertEquals(3L, count(source, table));
        assertEquals("1", text(source, "SELECT COUNT(*) FROM " + table
                + " WHERE id = 1 AND amount IS NULL AND created_date IS NULL AND created_at IS NULL"
                + " AND tags IS NULL AND note = 'note-one'"));
        assertEquals("1", text(source, "SELECT COUNT(*) FROM " + table
                + " WHERE id = 2 AND amount = CAST(12.50 AS DECIMAL(12,2)) AND note = 'note-two'"));
        assertEquals("1", text(source, "SELECT COUNT(*) FROM " + table
                + " WHERE id = 3 AND amount = CAST(0 AS DECIMAL(12,2)) AND created_date IS NULL"
                + " AND created_at IS NULL AND tags IS NULL AND note = ''"));
    }

    @Test
    public void dumpAndRunSqlFile() throws Throwable {
        execute(source, "DROP TABLE IF EXISTS " + PREFIX + "dump");
        execute(source, "CREATE TABLE " + PREFIX + "dump (id INT, name STRING) STORED AS ORC");
        execute(source, "INSERT INTO " + PREFIX + "dump VALUES (1, 'd-one')");
        execute(source, "INSERT INTO " + PREFIX + "dump VALUES (2, 'd-two')");
        execute(source, "INSERT INTO " + PREFIX + "dump VALUES (3, 'd-three')");
        assertEquals(3L, count(source, PREFIX + "dump"));

        ShellDataAdapter adapter = ShellDataAdapters.of(source);
        String scope = adapter.defaultScope(source);
        Path dumpFile = workDirectory.resolve("hn_dw_dump.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(source, scope);
        dumpHandler.dumpFile(dumpFile.toFile())
                .setTableName(PREFIX + "dump")
                .setDumpType((byte) 2)
                .setDataType((byte) 0);
        List<String> messages = new ArrayList<>();
        dumpHandler.setMessageHandler(messages::add);
        dumpHandler.doAction();
        assertTrue("dump 文件不存在", Files.isRegularFile(dumpFile));
        String content = Files.readString(dumpFile, StandardCharsets.UTF_8);
        assertTrue("dump 缺少建表语句: " + content, content.toUpperCase(Locale.ROOT).contains("CREATE"));
        assertTrue("dump 应包含可重复执行的删表语句: " + content,
                content.toUpperCase(Locale.ROOT).contains("DROP TABLE IF EXISTS"));
        assertEquals("dump 缺少记录: " + content, 3, countOccurrences(content, "INSERT INTO"));

        runDumpSqlFile(adapter, source, dumpFile, "首次恢复");
        assertEquals(3L, count(source, PREFIX + "dump"));
        assertEquals("d-two", text(source, "SELECT name FROM " + PREFIX + "dump WHERE id = 2"));

        execute(source, "INSERT INTO " + PREFIX + "dump VALUES (4, 'd-four')");
        assertEquals(4L, count(source, PREFIX + "dump"));
        runDumpSqlFile(adapter, source, dumpFile, "二次恢复");
        assertEquals(3L, count(source, PREFIX + "dump"));
        assertEquals("d-three", text(source, "SELECT name FROM " + PREFIX + "dump WHERE id = 3"));
    }

    @Test
    public void dumpAndRunSqlFileWithComplexTypes() throws Throwable {
        String table = PREFIX + "dump_complex";
        execute(source, "DROP TABLE IF EXISTS " + table);
        execute(source, "CREATE TABLE " + table + " (id INT, tags ARRAY<STRING>, attrs MAP<STRING,INT>, "
                + "info STRUCT<name:STRING, score:DOUBLE>) STORED AS PARQUET");
        execute(source, "INSERT INTO " + table + " VALUES (1, array('root', 'seed'), "
                + "map('level', 1, 'code', 2), named_struct('name', 'alpha', 'score', CAST(1.5 AS DOUBLE)))");
        execute(source, "INSERT INTO " + table + " VALUES (2, CAST(array() AS ARRAY<STRING>), "
                + "CAST(map() AS MAP<STRING,INT>), named_struct('name', 'beta', 'score', CAST(-0.5 AS DOUBLE)))");
        execute(source, "INSERT INTO " + table + " (id) VALUES (3)");
        assertEquals(3L, count(source, table));
        assertEquals("alpha", text(source, "SELECT info.name FROM " + table + " WHERE id = 1"));

        ShellDataAdapter adapter = ShellDataAdapters.of(source);
        String scope = adapter.defaultScope(source);
        Path dumpFile = workDirectory.resolve("hn_dw_complex_dump.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(source, scope);
        dumpHandler.dumpFile(dumpFile.toFile())
                .setTableName(table)
                .setDumpType((byte) 2)
                .setDataType((byte) 0);
        List<String> messages = new ArrayList<>();
        dumpHandler.setMessageHandler(messages::add);
        dumpHandler.doAction();
        assertTrue("dump 文件不存在", Files.isRegularFile(dumpFile));
        String content = Files.readString(dumpFile, StandardCharsets.UTF_8);
        assertTrue("STRUCT 浮点字段应使用 CAST 字面量: " + content,
                content.contains("CAST(1.5 AS DOUBLE)"));
        assertTrue("STRUCT 负浮点字段应使用 CAST 字面量: " + content,
                content.contains("CAST(-0.5 AS DOUBLE)"));
        String upperContent = content.toUpperCase(Locale.ROOT);
        assertTrue("空 MAP 应带类型转换: " + content, upperContent.contains("CAST(MAP() AS MAP<STRING,INT>)"));

        runDumpSqlFile(adapter, source, dumpFile, "复杂类型表恢复");
        assertEquals(3L, count(source, table));
        assertEquals("alpha", text(source, "SELECT info.name FROM " + table + " WHERE id = 1"));
        String structText = text(source, "SELECT info FROM " + table + " WHERE id = 1");
        assertTrue("恢复后的 STRUCT 值: " + structText, structText.contains("\"score\":1.5"));
        assertTrue("恢复后的 ARRAY 值: " + text(source, "SELECT tags FROM " + table + " WHERE id = 1"),
                text(source, "SELECT tags FROM " + table + " WHERE id = 1").contains("\"root\""));
        assertTrue("恢复后的 MAP 值: " + text(source, "SELECT attrs FROM " + table + " WHERE id = 1"),
                text(source, "SELECT attrs FROM " + table + " WHERE id = 1").contains("\"level\":1"));
        assertEquals("beta", text(source, "SELECT info.name FROM " + table + " WHERE id = 2"));
        assertTrue("恢复后的负浮点 STRUCT 值: " + text(source, "SELECT info FROM " + table + " WHERE id = 2"),
                text(source, "SELECT info FROM " + table + " WHERE id = 2").contains("\"score\":-0.5"));
        assertEquals("3", text(source, "SELECT id FROM " + table + " WHERE id = 3"));
    }

    @Test
    public void dumpAndRunSqlFileWithDefaults() throws Throwable {
        String table = PREFIX + "dump_defaults";
        String legacyTable = PREFIX + "legacy_defaults";
        execute(source, "DROP TABLE IF EXISTS " + table);
        execute(source, "DROP TABLE IF EXISTS " + legacyTable);
        execute(source, "CREATE TABLE " + table + " (id INT, status STRING DEFAULT 'NEW' COMMENT '状态', "
                + "amount DECIMAL(12,2) DEFAULT CAST(0 AS DECIMAL(12,2)), tags ARRAY<STRING>, "
                + "meta MAP<STRING,STRING>) STORED AS ORC");
        execute(source, "INSERT INTO " + table + " (id, status, amount) VALUES (1, 'OPEN', CAST(1.50 AS DECIMAL(12,2)))");
        assertEquals(1L, count(source, table));
        assertEquals("OPEN", text(source, "SELECT status FROM " + table + " WHERE id = 1"));
        assertEquals("1.50", String.valueOf(text(source, "SELECT amount FROM " + table + " WHERE id = 1")));

        ShellDataAdapter adapter = ShellDataAdapters.of(source);
        String scope = adapter.defaultScope(source);
        Path dumpFile = workDirectory.resolve("hn_dw_defaults_dump.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(source, scope);
        dumpHandler.dumpFile(dumpFile.toFile())
                .setTableName(table)
                .setDumpType((byte) 2)
                .setDataType((byte) 0);
        List<String> messages = new ArrayList<>();
        dumpHandler.setMessageHandler(messages::add);
        dumpHandler.doAction();
        assertTrue("dump 文件不存在", Files.isRegularFile(dumpFile));
        String content = Files.readString(dumpFile, StandardCharsets.UTF_8);
        String upper = content.toUpperCase(Locale.ROOT);
        assertTrue("dump 建表应还原 CREATE TABLE 且内联默认值: " + content,
                upper.contains("CREATE TABLE") && !upper.contains("CREATE EXTERNAL TABLE"));
        assertTrue(content, content.contains("DEFAULT 'NEW' COMMENT '状态'"));
        assertTrue(content, content.contains("DEFAULT CAST(0 AS DECIMAL(12,2))"));
        assertFalse("dump 不得包含 Hive SHOW CREATE 尾部默认约束 ALTER: " + content,
                upper.contains("ALTER TABLE") || content.contains("CONSTRAINT"));

        runDumpSqlFile(adapter, source, dumpFile, "默认值表恢复");
        assertEquals(1L, count(source, table));
        assertEquals("OPEN", text(source, "SELECT status FROM " + table + " WHERE id = 1"));
        assertEquals("1.50", String.valueOf(text(source, "SELECT amount FROM " + table + " WHERE id = 1")));
        execute(source, "INSERT INTO " + table + " (id) VALUES (2)");
        assertEquals("NEW", text(source, "SELECT status FROM " + table + " WHERE id = 2"));
        assertEquals("0.00", String.valueOf(text(source, "SELECT amount FROM " + table + " WHERE id = 2")));

        // 兼容历史转储：CREATE 与尾部默认约束 ALTER 同行或分散为独立语句时也能正确重放
        Path legacyFile = workDirectory.resolve("hn_dw_legacy_defaults.sql");
        String legacy = "DROP TABLE IF EXISTS `default`.`" + legacyTable + "`;\n"
                + "CREATE EXTERNAL TABLE `default`.`" + legacyTable + "`(\n"
                + "  `id` int,\n"
                + "  `status` string COMMENT '状态',\n"
                + "  `amount` decimal(12,2) COMMENT '金额')\n"
                + "ROW FORMAT SERDE\n"
                + "  'org.apache.hadoop.hive.serde2.lazy.LazySimpleSerDe'\n"
                + "STORED AS INPUTFORMAT\n"
                + "  'org.apache.hadoop.mapred.TextInputFormat'\n"
                + "OUTPUTFORMAT\n"
                + "  'org.apache.hadoop.hive.ql.io.HiveIgnoreKeyTextOutputFormat'\n"
                + "LOCATION\n"
                + "  'file:/opt/hive/data/warehouse/" + legacyTable + "'\n"
                + "TBLPROPERTIES (\n"
                + "  'TRANSLATED_TO_EXTERNAL'='TRUE',\n"
                + "  'external.table.purge'='TRUE')\n"
                + "ALTER TABLE `default`.`" + legacyTable + "` CHANGE COLUMN `amount` `amount` decimal(12,2) "
                + "CONSTRAINT  DEFAULT CAST(0 AS DECIMAL(12,2)) ENABLE NOVALIDATE RELY;\n"
                + "ALTER TABLE `default`.`" + legacyTable + "` CHANGE COLUMN `status` `status` string "
                + "CONSTRAINT  DEFAULT 'NEW' ENABLE NOVALIDATE RELY;\n"
                + "INSERT INTO `default`.`" + legacyTable + "` (`id`, `status`) VALUES (7, 'OLD');\n";
        Files.writeString(legacyFile, legacy, StandardCharsets.UTF_8);
        runDumpSqlFile(adapter, source, legacyFile, "历史转储兼容恢复");
        assertEquals(1L, count(source, legacyTable));
        assertEquals("OLD", text(source, "SELECT status FROM " + legacyTable + " WHERE id = 7"));
        execute(source, "INSERT INTO " + legacyTable + " (id) VALUES (8)");
        assertEquals("NEW", text(source, "SELECT status FROM " + legacyTable + " WHERE id = 8"));
        assertEquals("0.00", String.valueOf(text(source, "SELECT amount FROM " + legacyTable + " WHERE id = 8")));
    }

    private static void runDumpSqlFile(ShellDataAdapter adapter, ShellHiveClient client, Path dumpFile, String stage) throws Exception {
        DataRunFileHandler runHandler = adapter.createRunFileHandler(client, adapter.defaultScope(client));
        ((DBDataRunFileHandler<?>) runHandler).file(dumpFile.toFile());
        List<String> messages = new ArrayList<>();
        runHandler.setMessageHandler(messages::add);
        runHandler.doAction();
        String joined = String.join("\n", messages);
        assertFalse(stage + " 运行 SQL 不能出现异常: " + joined, joined.toLowerCase(Locale.ROOT).contains("exception"));
        assertTrue(stage + " 运行 SQL 应完成: " + joined, joined.contains("Run SQL File Finished"));
    }

    @Test
    public void transportTablesAndViews() throws Throwable {
        ShellHiveClient destination = targetClient();
        String targetDb = PREFIX + "target_db";
        execute(source, "DROP DATABASE IF EXISTS " + targetDb + " CASCADE");
        execute(source, "CREATE DATABASE " + targetDb);
        execute(source, "DROP TABLE IF EXISTS " + PREFIX + "trans");
        execute(source, "DROP VIEW IF EXISTS " + PREFIX + "trans_view");

        execute(source, "CREATE TABLE " + PREFIX + "trans (id INT, name STRING) STORED AS ORC");
        execute(source, "INSERT INTO " + PREFIX + "trans VALUES (1, 't-one')");
        execute(source, "INSERT INTO " + PREFIX + "trans VALUES (2, 't-two')");
        execute(source, "CREATE TABLE " + PREFIX + "trans_default (id BIGINT, "
                + "status STRING DEFAULT 'NEW', amount DECIMAL(12,2) DEFAULT CAST(0 AS DECIMAL(12,2)), "
                + "tags ARRAY<STRING>) STORED AS ORC");
        execute(source, "INSERT INTO " + PREFIX + "trans_default (id) VALUES (1)");
        execute(source, "CREATE VIEW " + PREFIX + "trans_view AS SELECT id, name FROM " + PREFIX + "trans");
        execute(destination, targetDb, "CREATE TABLE " + PREFIX + "trans (id INT, name STRING) STORED AS ORC");
        execute(destination, targetDb, "INSERT INTO " + PREFIX + "trans VALUES (9, 'stale')");

        ShellDataAdapter adapter = ShellDataAdapters.of(source);
        DataTransportHandler handler = adapter.createTransportHandler();
        assertTrue(handler instanceof ShellHiveDataTransportHandler);
        Map<ShellDataObjectType, List<DBDataTransportObject>> objects = new EnumMap<>(ShellDataObjectType.class);
        objects.put(ShellDataObjectType.TABLE, List.of(transportObject(PREFIX + "trans"),
                transportObject(PREFIX + "trans_default")));
        objects.put(ShellDataObjectType.VIEW, List.of(transportObject(PREFIX + "trans_view")));
        adapter.applyTransportHandler(handler, source, destination,
                adapter.defaultScope(source), targetDb, 0, objects);
        List<String> messages = new ArrayList<>();
        handler.setMessageHandler(messages::add);
        handler.doAction();
        String joined = String.join("\n", messages);
        assertFalse("transport 不应报错: " + joined, joined.toLowerCase(Locale.ROOT).contains("exception"));

        assertEquals(2L, count(destination, targetDb, PREFIX + "trans"));
        assertEquals("t-two", text(destination, targetDb, "SELECT name FROM " + PREFIX + "trans WHERE id = 2"));
        assertEquals(1L, count(destination, targetDb, PREFIX + "trans_default"));
        assertEquals("NEW", text(destination, targetDb, "SELECT status FROM " + PREFIX + "trans_default WHERE id = 1"));
        assertEquals("0.00", text(destination, targetDb, "SELECT amount FROM " + PREFIX + "trans_default WHERE id = 1"));
        assertNotNull("目标库应创建视图", destination.selectView(
                new DBViewSelectParam(targetDb, null, PREFIX + "trans_view")));
        assertEquals(2L, Long.parseLong(text(destination, targetDb, "SELECT COUNT(*) FROM " + PREFIX + "trans_view")));
        try {
            execute(source, "DROP DATABASE IF EXISTS " + targetDb + " CASCADE");
        } catch (Exception ignored) {
        }

        // 同一连接同一作用域必须拒绝
        DataTransportHandler sameHandler = adapter.createTransportHandler();
        adapter.applyTransportHandler(sameHandler, source, source,
                adapter.defaultScope(source), adapter.defaultScope(source), 0, objects);
        sameHandler.setMessageHandler(messages::add);
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, sameHandler::doAction);
        assertTrue(error.getMessage(), error.getMessage().contains("Source and target Hive connections must be different"));
    }
}
