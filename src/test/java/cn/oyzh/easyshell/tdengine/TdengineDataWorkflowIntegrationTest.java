package cn.oyzh.easyshell.tdengine;

import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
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
import cn.oyzh.easyshell.query.tdengine.ShellTdengineExecuteResult;
import cn.oyzh.easyshell.tdengine.object.TdengineColumn;
import cn.oyzh.easyshell.tdengine.object.TdengineTable;
import cn.oyzh.easyshell.util.tdengine.ShellTdengineDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import cn.oyzh.fx.db.data.handler.DataExportHandler;
import cn.oyzh.fx.db.data.handler.DataImportHandler;
import cn.oyzh.fx.db.data.handler.DataTransportHandler;
import cn.oyzh.fx.db.param.DBTableSelectParam;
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
 * TDengine 数据工作流真实库测试。
 *
 * <p>覆盖适配器元数据、八种导出格式、五种导入格式、整库转储/仅结构转储/单表转储、
 * 运行 SQL 文件恢复以及跨数据库传输普通表、超级表与子表。</p>
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class TdengineDataWorkflowIntegrationTest {

    private static final String HOST = property("tdengine.host", "TDENGINE_HOST", QaDefaults.host("TDENGINE"));
    private static final int PORT = Integer.parseInt(property("tdengine.port", "TDENGINE_PORT", QaDefaults.port("TDENGINE")));
    private static final String USER = property("tdengine.user", "TDENGINE_USER", QaDefaults.user("TDENGINE"));
    private static final String PASSWORD = property("tdengine.password", "TDENGINE_PASSWORD", QaDefaults.password("TDENGINE"));
    private static final String DATABASE = "easyshell_tdengine_data_it";
    private static final String TARGET_DATABASE = "easyshell_tdengine_data_it_target";
    private static final String TABLE = "t_order";
    private static final String AUDIT_TABLE = "t_audit";
    private static final String STABLE = "st_order";
    private static final String CHILD = "t_order_child";

    private static Path workDirectory;
    private static ShellTdengineClient client;
    private static ShellDataAdapter adapter;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("TDengine endpoint is not reachable", isReachable(HOST, PORT));
        workDirectory = Files.createTempDirectory("easyshell-tdengine-data-");
        ShellJdbcDriverContext.initialize();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.TDENGINE);
        connect.setName("tdengine-data-it");
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellDBProviderConfig.select(connect, "taos-jdbcdriver", "3.10.1", "remote");
        client = new ShellTdengineClient(connect);
        client.start(10000);
        assertTrue("TDengine client should connect", client.isConnected());
        adapter = ShellDataAdapters.of(client);
        assertNotNull("TDengine data adapter should be registered", adapter);
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + TARGET_DATABASE + "`");
        client.executeSqlSimple(null, null, "CREATE DATABASE `" + DATABASE + "`");
        client.executeSqlSimple(null, null, "CREATE DATABASE `" + TARGET_DATABASE + "`");
    }

    @Before
    public void resetFixture() {
        cleanup(DATABASE);
        cleanup(TARGET_DATABASE);
        prepareFixture();
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                cleanup(DATABASE);
                cleanup(TARGET_DATABASE);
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
        assertEquals(DBDialect.TDENGINE, adapter.getDialect());
        assertEquals(8, adapter.capabilities().exportFormats().size());
        assertEquals(5, adapter.capabilities().importFormats().size());
        assertTrue(adapter.capabilities().transportObjects().contains(
                ShellDataObjectType.TABLE));
        assertFalse(adapter.capabilities().transportObjects().contains(
                ShellDataObjectType.VIEW));
        assertFalse(adapter.capabilities().transportObjects().contains(
                ShellDataObjectType.FUNCTION));
        assertFalse(adapter.capabilities().transportObjects().contains(
                ShellDataObjectType.PROCEDURE));
        assertFalse(adapter.capabilities().transportObjects().contains(
                ShellDataObjectType.SEQUENCE));

        List<String> scopes = adapter.scopes(client);
        assertTrue(scopes.toString(), scopes.contains(DATABASE));
        assertTrue(scopes.toString(), scopes.contains(TARGET_DATABASE));
        assertFalse("information_schema must not be listed as a data scope", scopes.contains("information_schema"));
        assertFalse("performance_schema must not be listed as a data scope", scopes.contains("performance_schema"));
        assertNotNull(adapter.version(client));
        assertFalse(adapter.version(client).isBlank());

        List<String> tables = names(adapter.objects(client, DATABASE,
                ShellDataObjectType.TABLE));
        assertTrue(tables.toString(), tables.contains(TABLE));
        assertTrue(tables.toString(), tables.contains(CHILD));
        assertTrue("超级表也应出现在表对象列表中: " + tables, tables.contains(STABLE));
        assertTrue(adapter.objects(client, DATABASE,
                ShellDataObjectType.VIEW).isEmpty());
        assertTrue(adapter.objects(client, DATABASE,
                ShellDataObjectType.FUNCTION).isEmpty());
        assertTrue(adapter.objects(client, DATABASE,
                ShellDataObjectType.PROCEDURE).isEmpty());
        assertTrue(adapter.objects(client, DATABASE,
                ShellDataObjectType.SEQUENCE).isEmpty());

        List<String> exportNames = names(adapter.exportObjects(client, DATABASE));
        assertTrue(exportNames.toString(), exportNames.contains(TABLE));
        assertTrue(exportNames.toString(), exportNames.contains(STABLE));
        assertTrue(exportNames.toString(), exportNames.contains(CHILD));

        List<? extends DBColumn> columns = adapter.columns(client, DATABASE, TABLE);
        assertEquals(List.of("ts", "name", "amount", "memo"), columnNames(columns));
        assertTrue(columns.getFirst().isPrimaryKey());
        List<? extends DBColumn> stableColumns = adapter.columns(client, DATABASE, STABLE);
        assertTrue(stableColumns.stream().anyMatch(column -> "grp".equals(column.getName())
                && column instanceof TdengineColumn tdengineColumn
                && tdengineColumn.isTag()));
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
                    + "` (`ts` TIMESTAMP, `name` VARCHAR(64), `amount` DOUBLE, `memo` VARCHAR(128))");

            ShellDataImportFile importFile = adapter.createImportFile(client, DATABASE);
            importFile.setFile(file.toFile());
            importFile.setTargetTableName(target);
            DataImportHandler handler = adapter.createImportHandler(client, DATABASE);
            adapter.applyImportHandler(handler, List.of(importFile), importOptions(format));
            handler.doAction();

            assertEquals(format + " import row count", "2",
                    queryString(DATABASE, "SELECT count(*) AS c FROM `" + DATABASE + "`.`" + target + "`"));
            assertEquals(format + " import value", "alpha-value",
                    queryString(DATABASE, "SELECT name FROM `" + DATABASE + "`.`" + target + "` WHERE name = 'alpha-value'"));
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
        assertTrue("structure dump must contain stable definition", structureContent.contains(STABLE));
        assertTrue("structure dump must contain child definition", structureContent.contains(CHILD));
        assertFalse("structure-only dump must not contain fixture records", structureContent.contains("alpha-value"));
        assertFalse("structure-only dump must not contain child fixture records", structureContent.contains("child-value"));

        Path full = workDirectory.resolve("full.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, DATABASE);
        dumpHandler.dumpFile(full.toFile());
        dumpHandler.setDumpType((byte) 1);
        dumpHandler.setDataType((byte) 0);
        dumpHandler.setQueryLimit(1);
        dumpHandler.doAction();
        String content = Files.readString(full);
        assertTrue(content, content.contains(TABLE));
        assertTrue("full dump must contain stable definition", content.contains(STABLE));
        assertTrue("full dump must contain records", content.contains("alpha-value"));
        assertTrue("full dump must contain child records", content.contains("child-value"));
        assertFalse("full dump must not hard-code source database", content.contains("CREATE TABLE `" + DATABASE + "`."));

        cleanup(DATABASE);
        DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, DATABASE);
        runHandler.file(full.toFile());
        runHandler.doAction();

        assertNotNull(client.selectTable(tableSelect(DATABASE, TABLE)));
        assertNotNull("stable should be restored", client.selectStables(stableSelect(DATABASE, STABLE))
                .stream().filter(t -> STABLE.equals(t.getName())).findFirst().orElse(null));
        assertNotNull("child should be restored", client.selectTable(tableSelect(DATABASE, CHILD)));
        assertEquals("2", queryString(DATABASE,
                "SELECT count(*) AS c FROM `" + DATABASE + "`.`" + TABLE + "`"));
        assertEquals("alpha-value", queryString(DATABASE,
                "SELECT name FROM `" + DATABASE + "`.`" + TABLE + "` WHERE name = 'alpha-value'"));
        assertEquals("1", queryString(DATABASE,
                "SELECT count(*) AS c FROM `" + DATABASE + "`.`" + CHILD + "`"));
        assertEquals("child-value", queryString(DATABASE,
                "SELECT name FROM `" + DATABASE + "`.`" + CHILD + "` WHERE name = 'child-value'"));
    }

    @Test
    public void dumpFileRestoresOverExistingObjectsWithoutManualDrop() throws Exception {
        Path full = workDirectory.resolve("rerun.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, DATABASE);
        dumpHandler.dumpFile(full.toFile());
        dumpHandler.setDumpType((byte) 1);
        dumpHandler.setDataType((byte) 0);
        dumpHandler.doAction();

        // 保留表、超级表和子表对象，仅破坏数据后验证脚本可自行删除并重建已有对象
        client.executeSqlSimple(DATABASE, null, "DELETE FROM `" + DATABASE + "`.`" + TABLE
                + "` WHERE ts = '2026-01-01 09:00:00'");
        client.executeSqlSimple(DATABASE, null, "INSERT INTO `" + DATABASE + "`.`" + TABLE
                + "` VALUES ('2026-01-03 09:00:00', 'stale-value', 0, NULL)");
        List<String> messages = new ArrayList<>();
        DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, DATABASE);
        runHandler.setMessageHandler(messages::add);
        runHandler.file(full.toFile());
        runHandler.doAction();

        assertTrue("run sql messages: " + messages, messages.stream()
                .allMatch(message -> "Run Sql File Starting".equals(message) || "Run Sql File Finished".equals(message)));
        assertEquals("2", queryString(DATABASE,
                "SELECT count(*) AS c FROM `" + DATABASE + "`.`" + TABLE + "`"));
        assertEquals("alpha-value", queryString(DATABASE,
                "SELECT name FROM `" + DATABASE + "`.`" + TABLE + "` WHERE name = 'alpha-value'"));
        assertNotNull(client.selectTable(tableSelect(DATABASE, CHILD)));
        assertEquals("1", queryString(DATABASE,
                "SELECT count(*) AS c FROM `" + DATABASE + "`.`" + CHILD + "`"));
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
        assertNotNull("table should be restored into target database",
                client.selectTable(tableSelect(TARGET_DATABASE, TABLE)));
        assertNotNull("stable should be restored into target database",
                client.selectStables(stableSelect(TARGET_DATABASE, STABLE))
                        .stream().filter(t -> STABLE.equals(t.getName())).findFirst().orElse(null));
        assertNotNull("child should be restored into target database",
                client.selectTable(tableSelect(TARGET_DATABASE, CHILD)));
        assertEquals("2", queryString(TARGET_DATABASE,
                "SELECT count(*) AS c FROM `" + TARGET_DATABASE + "`.`" + TABLE + "`"));
        assertEquals("alpha-value", queryString(TARGET_DATABASE,
                "SELECT name FROM `" + TARGET_DATABASE + "`.`" + TABLE + "` WHERE name = 'alpha-value'"));
        assertEquals("1", queryString(TARGET_DATABASE,
                "SELECT count(*) AS c FROM `" + TARGET_DATABASE + "`.`" + CHILD + "`"));
        assertEquals("source table records must not be modified", "2", queryString(DATABASE,
                "SELECT count(*) AS c FROM `" + DATABASE + "`.`" + TABLE + "`"));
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
        assertFalse("single table dump must not contain stable definition", content.contains("CREATE STABLE"));
        assertFalse("single table dump must not contain child table", content.contains(CHILD));

        cleanup(DATABASE);
        DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, DATABASE);
        runHandler.file(dump.toFile());
        runHandler.doAction();
        assertNotNull(client.selectTable(tableSelect(DATABASE, TABLE)));
        assertTrue("single table dump must not create audit table",
                client.selectTables(tableSelect(DATABASE, AUDIT_TABLE)).isEmpty());
        assertTrue("single table dump must not create stable",
                client.selectStables(stableSelect(DATABASE, STABLE)).isEmpty());
    }

    @Test
    public void transportsNormalStableAndChildTablesToAnotherDatabase() throws Exception {
        Map<ShellDataObjectType, List<DBDataTransportObject>> objects =
                new EnumMap<>(ShellDataObjectType.class);
        // 故意打乱顺序：传输处理器需按超级表 -> 普通表 -> 子表排序并先建超级表
        objects.put(ShellDataObjectType.TABLE,
                List.of(transportObject(CHILD), transportObject(TABLE), transportObject(STABLE)));

        DataTransportHandler handler = adapter.createTransportHandler();
        adapter.applyTransportHandler(handler, client, client, DATABASE, TARGET_DATABASE, 0, objects);
        handler.doAction();

        assertNotNull("normal table should be transported", client.selectTable(tableSelect(TARGET_DATABASE, TABLE)));
        assertNotNull("stable should be transported", client.selectStables(stableSelect(TARGET_DATABASE, STABLE))
                .stream().filter(t -> STABLE.equals(t.getName())).findFirst().orElse(null));
        assertNotNull("child should be transported", client.selectTable(tableSelect(TARGET_DATABASE, CHILD)));
        assertEquals("2", queryString(TARGET_DATABASE,
                "SELECT count(*) AS c FROM `" + TARGET_DATABASE + "`.`" + TABLE + "`"));
        assertEquals("alpha-value", queryString(TARGET_DATABASE,
                "SELECT name FROM `" + TARGET_DATABASE + "`.`" + TABLE + "` WHERE name = 'alpha-value'"));
        assertEquals("1", queryString(TARGET_DATABASE,
                "SELECT count(*) AS c FROM `" + TARGET_DATABASE + "`.`" + CHILD + "`"));
        assertEquals("child-value", queryString(TARGET_DATABASE,
                "SELECT name FROM `" + TARGET_DATABASE + "`.`" + CHILD + "` WHERE name = 'child-value'"));
        assertEquals("g1", queryString(TARGET_DATABASE,
                "SELECT grp FROM `" + TARGET_DATABASE + "`.`" + CHILD + "` WHERE name = 'child-value'"));
        assertNotNull("source database must remain intact", client.selectTable(tableSelect(DATABASE, TABLE)));
    }

    private static void prepareFixture() {
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + DATABASE + "`.`" + TABLE
                + "` (`ts` TIMESTAMP, `name` VARCHAR(64), `amount` DOUBLE, `memo` VARCHAR(128))");
        client.executeSqlSimple(DATABASE, null, "INSERT INTO `" + DATABASE + "`.`" + TABLE + "` VALUES "
                + "('2026-01-01 09:00:00', 'alpha-value', 12.5, 'memo-1') "
                + "('2026-01-02 09:00:00', 'beta-value', 20.0, NULL)");
        client.executeSqlSimple(DATABASE, null, "CREATE STABLE `" + DATABASE + "`.`" + STABLE
                + "` (`ts` TIMESTAMP, `val` INT, `name` VARCHAR(64)) TAGS (`grp` VARCHAR(16))");
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + DATABASE + "`.`" + CHILD
                + "` USING `" + DATABASE + "`.`" + STABLE + "` TAGS ('g1')");
        client.executeSqlSimple(DATABASE, null, "INSERT INTO `" + DATABASE + "`.`" + CHILD
                + "` VALUES ('2026-01-01 10:00:00', 7, 'child-value')");
        prepareAuditTable();
    }

    private static void prepareAuditTable() {
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE IF NOT EXISTS `" + DATABASE + "`.`" + AUDIT_TABLE
                + "` (`ts` TIMESTAMP, `note` VARCHAR(64))");
        client.executeSqlSimple(DATABASE, null, "INSERT INTO `" + DATABASE + "`.`" + AUDIT_TABLE
                + "` VALUES ('2026-01-01 00:00:00', 'audit')");
    }

    private static void cleanup(String database) {
        client.executeSqlSimple(database, null, "DROP STABLE IF EXISTS `" + database + "`.`" + STABLE + "`");
        client.executeSqlSimple(database, null, "DROP TABLE IF EXISTS `" + database + "`.`" + CHILD + "`");
        client.executeSqlSimple(database, null, "DROP TABLE IF EXISTS `" + database + "`.`" + TABLE + "`");
        client.executeSqlSimple(database, null, "DROP TABLE IF EXISTS `" + database + "`.`" + AUDIT_TABLE + "`");
        for (String format : List.of("csv", "json", "xml", "excel", "txt", "sql")) {
            String name = "t_import_" + format.toLowerCase(Locale.ROOT);
            client.executeSqlSimple(database, null, "DROP TABLE IF EXISTS `" + database + "`.`" + name + "`");
        }
    }

    private static DBTableSelectParam tableSelect(String database, String tableName) {
        DBTableSelectParam param = new DBTableSelectParam(database, null);
        param.setTableName(tableName);
        return param;
    }

    private static DBTableSelectParam stableSelect(String database, String tableName) {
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

    private static String queryString(String database, String sql) {
        ShellTdengineExecuteResult result = client.executeSingleSql(database, null, sql);
        assertNotNull("query result missing: " + sql, result);
        assertTrue("query failed: " + sql, result.isSuccess());
        assertNotNull(result.getRecords());
        assertFalse("query returned no rows: " + sql, result.getRecords().isEmpty());
        return ShellTdengineDataUtil.formatValue(result.getRecords().getFirst().getValue(result.getColumns().getFirst().getName()),
                result.getColumns().getFirst());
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