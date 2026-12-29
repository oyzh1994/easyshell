package cn.oyzh.easyshell.clickhouse;

import cn.oyzh.easyshell.clickhouse.object.ClickhouseRecord;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseTable;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.util.clickhouse.ShellClickhouseDataUtil;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import cn.oyzh.fx.db.data.handler.DataExportHandler;
import cn.oyzh.fx.db.data.handler.DataImportHandler;
import cn.oyzh.fx.db.data.handler.DataTransportHandler;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * ClickHouse 数据工作流真实库测试。
 *
 * <p>覆盖适配器元数据、八种导出格式、五种导入格式、整库转储/仅结构转储/单表转储、
 * 运行 SQL 文件恢复以及跨数据库传输表与视图。</p>
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ClickhouseDataWorkflowIntegrationTest {

    private static final String HOST = property("clickhouse.host", "CLICKHOUSE_HOST", QaDefaults.host("CLICKHOUSE"));
    private static final int PORT = Integer.parseInt(property("clickhouse.port", "CLICKHOUSE_PORT", QaDefaults.port("CLICKHOUSE")));
    private static final String USER = property("clickhouse.user", "CLICKHOUSE_USER", QaDefaults.user("CLICKHOUSE"));
    private static final String PASSWORD = property("clickhouse.password", "CLICKHOUSE_PASSWORD", QaDefaults.password("CLICKHOUSE"));
    private static final String DATABASE = "easyshell_clickhouse_data_it";
    private static final String TARGET_DATABASE = "easyshell_clickhouse_data_it_target";
    private static final String TABLE = "t_order";
    private static final String AUDIT_TABLE = "t_audit";
    private static final String VIEW = "v_order";

    private static Path workDirectory;
    private static ShellClickhouseClient client;
    private static ShellDataAdapter adapter;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("ClickHouse endpoint is not reachable", isReachable(HOST, PORT));
        workDirectory = Files.createTempDirectory("easyshell-clickhouse-data-");
        ShellJdbcDriverContext.initialize();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.CLICKHOUSE);
        connect.setName("clickhouse-data-it");
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellDBProviderConfig.select(connect, "clickhouse-jdbc", "0.11.3", "remote");
        client = new ShellClickhouseClient(connect);
        client.start(10000);
        assertTrue("ClickHouse client should connect", client.isConnected());
        adapter = ShellDataAdapters.of(client);
        assertNotNull("ClickHouse data adapter should be registered", adapter);
    }

    @Before
    public void resetFixture() {
        cleanup();
        prepareFixture();
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                cleanup();
                client.close();
            }
        } catch (Exception ignored) {
        } finally {
            if (workDirectory != null && Files.exists(workDirectory)) {
                try {
                    Files.walk(workDirectory).sorted(Comparator.reverseOrder())
                            .forEach(path -> path.toFile().delete());
                } catch (Exception ignored) {
                }
            }
        }
    }

    @Test
    public void adapterMetadataAndCapabilities() {
        assertEquals(DBDialect.CLICKHOUSE, adapter.getDialect());
        ShellDataCapabilities capabilities = adapter.capabilities();
        assertEquals(8, capabilities.exportFormats().size());
        assertEquals(5, capabilities.importFormats().size());
        assertFalse(capabilities.transportObjects().contains(ShellDataObjectType.FUNCTION));
        assertFalse(capabilities.transportObjects().contains(ShellDataObjectType.PROCEDURE));
        assertFalse(capabilities.transportObjects().contains(ShellDataObjectType.SEQUENCE));
        assertFalse(capabilities.transportObjects().contains(ShellDataObjectType.TRIGGER));
        assertTrue(capabilities.transportObjects().contains(ShellDataObjectType.TABLE));
        assertTrue(capabilities.transportObjects().contains(ShellDataObjectType.VIEW));

        List<String> scopes = adapter.scopes(client);
        assertTrue(scopes.toString(), scopes.contains(DATABASE));
        assertFalse("system database should not be listed as a data scope", scopes.contains("system"));
        assertNotNull(adapter.version(client));
        assertFalse(adapter.version(client).isBlank());

        List<String> tables = names(adapter.objects(client, DATABASE, ShellDataObjectType.TABLE));
        assertTrue(tables.toString(), tables.contains(TABLE));
        assertFalse("views must not appear in table object list", tables.contains(VIEW));
        List<String> views = names(adapter.objects(client, DATABASE, ShellDataObjectType.VIEW));
        assertTrue(views.toString(), views.contains(VIEW));
        assertTrue(adapter.objects(client, DATABASE, ShellDataObjectType.FUNCTION).isEmpty());
        assertTrue(adapter.objects(client, DATABASE, ShellDataObjectType.PROCEDURE).isEmpty());
        assertTrue(adapter.objects(client, DATABASE, ShellDataObjectType.SEQUENCE).isEmpty());

        List<String> exportNames = names(adapter.exportObjects(client, DATABASE));
        assertTrue(exportNames.toString(), exportNames.contains(TABLE));
        List<String> exportViews = names(adapter.exportViewObjects(client, DATABASE));
        assertTrue(exportViews.toString(), exportViews.contains(VIEW));

        List<? extends DBColumn> columns = adapter.columns(client, DATABASE, TABLE);
        assertEquals(List.of("id", "name", "amount", "memo", "flag"), columnNames(columns));
        assertFalse(adapter.columns(client, DATABASE, VIEW).isEmpty());
    }

    @Test
    public void exportsEveryFormatToChosenPath() throws Exception {
        for (String format : adapter.capabilities().exportFormats()) {
            Path file = workDirectory.resolve(TABLE + "-export." + format);
            ShellDataExportOptions options = exportOptions(format);
            DataExportHandler handler = adapter.createExportHandler(client, DATABASE);
            adapter.applyExportHandler(handler, List.of(exportTable(TABLE, file, format)), options);
            handler.doAction();

            assertTrue(format + " export file missing at " + file, Files.exists(file));
            assertTrue(format + " export file is empty", Files.size(file) > 0);
            if (List.of("sql", "json", "xml", "csv", "txt", "html").contains(format)) {
                String content = Files.readString(file);
                if ("sql".equals(format)) {
                    assertTrue(content, content.contains(TABLE));
                }
                assertTrue(format + " export misses fixture value: " + content, content.contains("alpha-value"));
            }
        }
    }

    @Test
    public void importsEveryFormatThroughAdapter() throws Exception {
        for (String format : adapter.capabilities().importFormats()) {
            String exportFormat = "excel".equals(format) ? "xlsx" : format;
            Path file = workDirectory.resolve(TABLE + "-import." + exportFormat);
            DataExportHandler exportHandler = adapter.createExportHandler(client, DATABASE);
            adapter.applyExportHandler(exportHandler, List.of(exportTable(TABLE, file, exportFormat)),
                    exportOptions(exportFormat));
            exportHandler.doAction();

            String target = "t_import_" + format.toLowerCase(Locale.ROOT);
            client.executeSqlSimple(DATABASE, null, "DROP TABLE IF EXISTS `" + DATABASE + "`.`" + target + "`");
            client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + DATABASE + "`.`" + target
                    + "` (`id` UInt64, `name` String, `amount` Decimal(18,4), `memo` Nullable(String), `flag` Bool) "
                    + "ENGINE = MergeTree ORDER BY id");

            ShellDataImportFile importFile = adapter.createImportFile(client, DATABASE);
            importFile.setFile(file.toFile());
            importFile.setTargetTableName(target);
            DataImportHandler handler = adapter.createImportHandler(client, DATABASE);
            adapter.applyImportHandler(handler, List.of(importFile), importOptions(format));
            handler.doAction();

            assertEquals(format + " import row count", "2",
                    client.queryString(DATABASE, null, "SELECT count() FROM `" + DATABASE + "`.`" + target + "`"));
            assertEquals(format + " import value", "alpha-value",
                    client.queryString(DATABASE, null,
                            "SELECT name FROM `" + DATABASE + "`.`" + target + "` WHERE id = 1"));
            client.executeSqlSimple(DATABASE, null, "DROP TABLE IF EXISTS `" + DATABASE + "`.`" + target + "`");
        }
    }

    @Test
    public void dumpStructureAndRestoreByRunningFile() throws Exception {
        Path structure = workDirectory.resolve("structure.sql");
        DBDataDumpHandler structureDump = (DBDataDumpHandler) adapter.createDumpHandler(client, DATABASE);
        structureDump.dumpFile(structure.toFile());
        structureDump.setDumpType((byte) 1);
        structureDump.setDataType((byte) 1);
        structureDump.doAction();
        String structureContent = Files.readString(structure);
        assertTrue(structureContent, structureContent.contains(TABLE));
        assertFalse("structure-only dump must not contain fixture records", structureContent.contains("alpha-value"));

        Path full = workDirectory.resolve("full.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, DATABASE);
        dumpHandler.dumpFile(full.toFile());
        dumpHandler.setDumpType((byte) 1);
        dumpHandler.setDataType((byte) 0);
        dumpHandler.setQueryLimit(1);
        dumpHandler.doAction();
        String content = Files.readString(full);
        assertTrue(content, content.contains(TABLE));
        assertTrue("full dump must contain records", content.contains("alpha-value"));
        assertTrue("full dump must contain view definition", content.contains(VIEW));

        client.executeSqlSimple(DATABASE, null, "DROP VIEW IF EXISTS `" + DATABASE + "`.`" + VIEW + "`");
        client.executeSqlSimple(DATABASE, null, "DROP TABLE IF EXISTS `" + DATABASE + "`.`" + TABLE + "`");
        DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, DATABASE);
        runHandler.file(full.toFile());
        runHandler.doAction();

        assertNotNull(client.selectTable(tableSelect(DATABASE, TABLE)));
        assertNotNull(client.selectView(new DBViewSelectParam(DATABASE, null, VIEW)));
        assertEquals("2", client.queryString(DATABASE, null,
                "SELECT count() FROM `" + DATABASE + "`.`" + TABLE + "`"));
        assertEquals("alpha-value", client.queryString(DATABASE, null,
                "SELECT name FROM `" + DATABASE + "`.`" + TABLE + "` WHERE id = 1"));
        assertEquals("2", client.queryString(DATABASE, null,
                "SELECT count() FROM `" + DATABASE + "`.`" + VIEW + "`"));
    }

    @Test
    public void dumpFileRestoresOverExistingObjectsWithoutManualDrop() throws Exception {
        Path full = workDirectory.resolve("rerun.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, DATABASE);
        dumpHandler.dumpFile(full.toFile());
        dumpHandler.setDumpType((byte) 1);
        dumpHandler.setDataType((byte) 0);
        dumpHandler.doAction();
        String content = Files.readString(full);
        assertFalse("dump script must not hard-code source database",
                content.contains("CREATE TABLE " + DATABASE + "."));
        assertFalse("view definition must not hard-code source database",
                content.contains("FROM " + DATABASE + "."));
        assertFalse("insert statement must not hard-code source database",
                content.contains("INSERT INTO `" + DATABASE + "`."));

        // 破坏当前数据但保留表、视图对象，验证脚本可自行删除并重建已有对象
        client.executeSqlSimple(DATABASE, null, "TRUNCATE TABLE `" + DATABASE + "`.`" + TABLE + "`");
        client.executeSqlSimple(DATABASE, null, "INSERT INTO `" + DATABASE + "`.`" + TABLE
                + "` (id, name, amount, memo, flag) VALUES (99, 'stale-value', 0, NULL, false)");
        List<String> messages = new ArrayList<>();
        DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, DATABASE);
        runHandler.setMessageHandler(messages::add);
        runHandler.file(full.toFile());
        runHandler.doAction();

        assertTrue("run sql messages: " + messages, messages.stream()
                .allMatch(message -> "Run Sql File Starting".equals(message) || "Run Sql File Finished".equals(message)));
        assertEquals("2", client.queryString(DATABASE, null,
                "SELECT count() FROM `" + DATABASE + "`.`" + TABLE + "`"));
        assertEquals("alpha-value", client.queryString(DATABASE, null,
                "SELECT name FROM `" + DATABASE + "`.`" + TABLE + "` WHERE id = 1"));
        assertNotNull(client.selectView(new DBViewSelectParam(DATABASE, null, VIEW)));
        assertEquals("2", client.queryString(DATABASE, null,
                "SELECT count() FROM `" + DATABASE + "`.`" + VIEW + "`"));
    }

    @Test
    public void dumpFileRestoresIntoAnotherDatabase() throws Exception {
        Path full = workDirectory.resolve("cross-database.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, DATABASE);
        dumpHandler.dumpFile(full.toFile());
        dumpHandler.setDumpType((byte) 1);
        dumpHandler.setDataType((byte) 0);
        dumpHandler.doAction();

        List<String> messages = new ArrayList<>();
        DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, TARGET_DATABASE);
        runHandler.setMessageHandler(messages::add);
        runHandler.file(full.toFile());
        runHandler.doAction();

        assertTrue("run sql messages: " + messages, messages.stream()
                .allMatch(message -> "Run Sql File Starting".equals(message) || "Run Sql File Finished".equals(message)));
        assertNotNull("source table must stay intact", client.selectTable(tableSelect(DATABASE, TABLE)));
        assertNotNull("source view must stay intact",
                client.selectView(new DBViewSelectParam(DATABASE, null, VIEW)));
        assertNotNull("table should be restored into target database",
                client.selectTable(tableSelect(TARGET_DATABASE, TABLE)));
        assertNotNull("view should be restored into target database",
                client.selectView(new DBViewSelectParam(TARGET_DATABASE, null, VIEW)));
        assertEquals("2", client.queryString(TARGET_DATABASE, null,
                "SELECT count() FROM `" + TARGET_DATABASE + "`.`" + TABLE + "`"));
        assertEquals("alpha-value", client.queryString(TARGET_DATABASE, null,
                "SELECT name FROM `" + TARGET_DATABASE + "`.`" + TABLE + "` WHERE id = 1"));
        assertEquals("2", client.queryString(TARGET_DATABASE, null,
                "SELECT count() FROM `" + TARGET_DATABASE + "`.`" + VIEW + "`"));
        assertEquals("source table records must not be modified", "2", client.queryString(DATABASE, null,
                "SELECT count() FROM `" + DATABASE + "`.`" + TABLE + "`"));
    }

    @Test
    public void singleTableDumpRestoresOnlyThatTable() throws Exception {
        Path dump = workDirectory.resolve("table-only.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, DATABASE);
        dumpHandler.dumpFile(dump.toFile());
        dumpHandler.setDumpType((byte) 2);
        dumpHandler.setDataType((byte) 0);
        dumpHandler.setTableName(TABLE);
        dumpHandler.doAction();
        String content = Files.readString(dump);
        assertTrue(content, content.contains(TABLE));
        assertTrue(content, content.contains("alpha-value"));

        client.executeSqlSimple(DATABASE, null, "DROP TABLE IF EXISTS `" + DATABASE + "`.`" + AUDIT_TABLE + "`");
        DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, DATABASE);
        runHandler.file(dump.toFile());
        runHandler.doAction();
        assertNotNull(client.selectTable(tableSelect(DATABASE, TABLE)));
        assertTrue("single table dump must not create audit table",
                client.selectTables(tableSelect(DATABASE, AUDIT_TABLE)).isEmpty());
        prepareAuditTable();
    }

    @Test
    public void transportsTableAndViewToAnotherDatabase() throws Exception {
        Map<ShellDataObjectType, List<DBDataTransportObject>> objects =
                new EnumMap<>(ShellDataObjectType.class);
        objects.put(ShellDataObjectType.TABLE, List.of(transportObject(TABLE)));
        objects.put(ShellDataObjectType.VIEW, List.of(transportObject(VIEW)));

        DataTransportHandler handler = adapter.createTransportHandler();
        adapter.applyTransportHandler(handler, client, client, DATABASE, TARGET_DATABASE, 0, objects);
        handler.doAction();

        assertNotNull("table should be transported", client.selectTable(tableSelect(TARGET_DATABASE, TABLE)));
        assertNotNull("view should be transported",
                client.selectView(new DBViewSelectParam(TARGET_DATABASE, null, VIEW)));
        assertEquals("2", client.queryString(TARGET_DATABASE, null,
                "SELECT count() FROM `" + TARGET_DATABASE + "`.`" + TABLE + "`"));
        assertEquals("alpha-value", client.queryString(TARGET_DATABASE, null,
                "SELECT name FROM `" + TARGET_DATABASE + "`.`" + TABLE + "` WHERE id = 1"));
        assertEquals("2", client.queryString(TARGET_DATABASE, null,
                "SELECT count() FROM `" + TARGET_DATABASE + "`.`" + VIEW + "`"));
        assertNotNull("source database must remain intact", client.selectTable(tableSelect(DATABASE, TABLE)));
    }

    @Test
    public void normalizesComplexJdbcValuesForRecordsAndSql() {
        String table = "t_complex_values";
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + DATABASE + "`.`" + table + "` ("
                + "`id` UInt64, `tags` Array(String), `nums` Array(Int32), `nested` Array(Array(Int32)), "
                + "`attrs` Map(String, Int32), `pair` Tuple(Int32, String)) "
                + "ENGINE = MergeTree ORDER BY id");
        client.executeSqlSimple(DATABASE, null, "INSERT INTO `" + DATABASE + "`.`" + table + "` VALUES "
                + "(1, ['a', 'b'], [1, 2, 3], [[1, 2], [3]], map('k', 7), (1, 'x'))");

        DBRecordSelectParam<DBColumn, ?> param = new DBRecordSelectParam<>(DATABASE, null, table);
        List<ClickhouseRecord> records = client.selectRecords(param);
        assertEquals(1, records.size());
        ClickhouseRecord record = records.getFirst();
        assertEquals(List.of("a", "b"), record.getValue("tags"));
        assertEquals(List.of(1, 2, 3), record.getValue("nums"));
        assertEquals(List.of(List.of(1, 2), List.of(3)), record.getValue("nested"));
        assertEquals(Map.of("k", 7), record.getValue("attrs"));
        assertEquals(List.of(1, "x"), record.getValue("pair"));

        String insertSql = ShellClickhouseDataUtil.toInsertSql(record.getColumns(), record, true);
        assertTrue(insertSql, insertSql.contains("['a', 'b']"));
        assertTrue(insertSql, insertSql.contains("[1, 2, 3]"));
        assertTrue(insertSql, insertSql.contains("[[1, 2], [3]]"));
        assertTrue(insertSql, insertSql.contains("map('k', 7)"));
        assertFalse(insertSql, insertSql.contains("com.clickhouse"));
        assertFalse(insertSql, insertSql.contains("@"));

        Object queryValue = client.executeSql(DATABASE, null,
                        "SELECT tags, nested FROM `" + DATABASE + "`.`" + table + "` WHERE id = 1")
                .getResults().getFirst().getRecords().getFirst().getValue("tags");
        assertEquals(List.of("a", "b"), queryValue);
        client.executeSqlSimple(DATABASE, null, "DROP TABLE IF EXISTS `" + DATABASE + "`.`" + table + "`");
    }

    private static void prepareFixture() {
        client.executeSqlSimple(null, null, "CREATE DATABASE `" + DATABASE + "`");
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + DATABASE + "`.`" + TABLE + "` ("
                + "`id` UInt64, `name` String, `amount` Decimal(18,4), `memo` Nullable(String), `flag` Bool) "
                + "ENGINE = MergeTree ORDER BY id COMMENT 'ui workflow fixture'");
        client.executeSqlSimple(DATABASE, null, "ALTER TABLE `" + DATABASE + "`.`" + TABLE
                + "` ADD INDEX `idx_ui_name` name TYPE minmax GRANULARITY 4");
        client.executeSqlSimple(DATABASE, null, "INSERT INTO `" + DATABASE + "`.`" + TABLE + "` VALUES "
                + "(1, 'alpha-value', 12.3400, 'memo-1', true), (2, 'beta,value', 56.7800, NULL, false)");
        client.executeSqlSimple(DATABASE, null, "CREATE VIEW `" + DATABASE + "`.`" + VIEW
                + "` AS SELECT id, name, amount FROM `" + DATABASE + "`.`" + TABLE + "`");
        prepareAuditTable();
    }

    private static void prepareAuditTable() {
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE IF NOT EXISTS `" + DATABASE + "`.`" + AUDIT_TABLE
                + "` (`id` UInt64) ENGINE = MergeTree ORDER BY id");
        client.executeSqlSimple(DATABASE, null, "INSERT INTO `" + DATABASE + "`.`" + AUDIT_TABLE + "` VALUES (1)");
    }

    private static void cleanup() {
        client.dropDatabase(DATABASE);
        client.dropDatabase(TARGET_DATABASE);
        client.executeSqlSimple("default", null, "CREATE DATABASE `" + TARGET_DATABASE + "`");
    }

    private static DBTableSelectParam tableSelect(String database, String tableName) {
        DBTableSelectParam param = new DBTableSelectParam(database, null);
        param.setTableName(tableName);
        return param;
    }

    private static ShellDataExportTable exportTable(String name, Path file, String format) {
        ShellDBDataExportTable table = new ShellDBDataExportTable();
        table.setName(name);
        table.setSelected(true);
        table.setExtension(FXChooserHelper.extensionFilter(format));
        table.setFilePath(file.toString());
        table.columns(adapter.columns(client, DATABASE, name));
        List<Boolean> selected = new ArrayList<>();
        for (int i = 0; i < table.getColumns().size(); i++) {
            selected.add(true);
        }
        table.setColumnSelected(selected);
        return table;
    }

    private static ShellDataExportOptions exportOptions(String format) {
        ShellDataExportOptions options = new ShellDataExportOptions();
        options.setFileType(format);
        options.setDateFormat("yyyy-MM-dd HH:mm:ss");
        options.setFieldSeparator(";");
        options.setRecordSeparator("\n");
        options.setIncludeTitle(true);
        options.setTxtIdentifier("\"");
        return options;
    }

    private static ShellDataImportOptions importOptions(String format) {
        ShellDataImportOptions options = new ShellDataImportOptions();
        options.setFileType(format);
        options.setDateFormat("yyyy-MM-dd HH:mm:ss");
        options.setFieldSeparator(";");
        options.setRecordSeparator("\n");
        options.setTxtIdentifier("\"");
        options.setImportMode("insert");
        options.setColumnIndex(0);
        options.setDataRowStarts(2);
        return options;
    }

    private static DBDataTransportObject transportObject(String name) {
        DBDataTransportObject object = new DBDataTransportObject();
        object.setName(name);
        return object;
    }

    private static List<String> names(List<? extends DBName> objects) {
        List<String> names = new ArrayList<>();
        for (DBName object : objects) {
            names.add(object.getName());
        }
        return names;
    }

    private static List<String> columnNames(List<? extends DBColumn> columns) {
        List<String> names = new ArrayList<>();
        for (DBColumn column : columns) {
            names.add(column.getName());
        }
        return names;
    }

    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property, System.getenv().getOrDefault(environment, defaultValue));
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