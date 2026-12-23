package cn.oyzh.easyshell.tidb;

import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.easyshell.db.data.adapter.TidbDataAdapter;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.tidb.ShellTidbClient;
import cn.oyzh.easyshell.tidb.object.TidbColumn;
import cn.oyzh.easyshell.tidb.object.TidbDatabase;
import cn.oyzh.easyshell.tidb.object.TidbRecord;
import cn.oyzh.easyshell.tidb.object.TidbRecordPrimaryKey;
import cn.oyzh.easyshell.tidb.object.TidbSequence;
import cn.oyzh.easyshell.tidb.object.TidbTable;
import cn.oyzh.easyshell.tidb.object.TidbView;
import cn.oyzh.easyshell.util.tidb.ShellTidbColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import cn.oyzh.fx.db.data.handler.DataExportHandler;
import cn.oyzh.fx.db.data.handler.DataImportHandler;
import cn.oyzh.fx.db.data.handler.DataTransportHandler;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * TiDB 数据工作流真库集成测试。
 *
 * <p>经 {@link ShellDataAdapters#of(Object)} 解析 TiDB 专用适配器并回填页面参数，
 * 覆盖 8 种导出、5 种导入、整库转储/运行文件恢复（含序列）、
 * 表/视图/序列传输与页面式选择语义，以及记录的新增/修改/删除。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class TidbDataWorkflowIntegrationTest {

    private static final String HOST = property("tidb.host", "TIDB_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("tidb.port", "TIDB_PORT", "14000"));
    private static final String USER = property("tidb.user", "TIDB_USER", "root");
    private static final String PASSWORD = property("tidb.password", "TIDB_PASSWORD", "TiDB@2026");

    private static final String DATABASE = "easyshell_tidb_data_it";
    private static final String TARGET_DATABASE = "easyshell_tidb_data_it_t";
    private static final String TABLE = "t_order";
    private static final String VIEW = "v_order";
    private static final String SEQUENCE = "seq_order";

    private static Path workDirectory;
    private static ShellTidbClient client;
    private static ShellDataAdapter adapter;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("TiDB endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellTidbColumnUtil.init();
        workDirectory = Files.createTempDirectory("easyshell-tidb-data-");
        client = openClient();
        adapter = ShellDataAdapters.of(client);
        assertTrue("TiDB data adapter is not registered", adapter instanceof TidbDataAdapter);
        prepareDatabases();
        prepareSourceFixture();
    }

    /**
     * 清理测试环境
     */
    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
                client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + TARGET_DATABASE + "`");
            }
        } catch (Exception ignored) {
        } finally {
            try {
                if (client != null) {
                    client.close();
                }
            } catch (Exception ignored) {
            }
            if (workDirectory != null && Files.exists(workDirectory)) {
                try {
                    Files.walk(workDirectory).sorted(Comparator.reverseOrder())
                            .forEach(path -> path.toFile().delete());
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * 适配器元数据：库列表、三类对象族、导出对象与字段。
     */
    @Test
    public void adapterMetadataReflectsLiveDatabase() {
        assertEquals(DBDialect.TIDB, adapter.getDialect());
        ShellDataCapabilities capabilities = adapter.capabilities();
        assertEquals(List.of(ShellDataObjectType.TABLE, ShellDataObjectType.VIEW, ShellDataObjectType.SEQUENCE),
                capabilities.transportObjects());
        assertTrue(adapter.scopes(client).contains(DATABASE));
        assertNotNull(adapter.version(client));
        assertTrue(adapter.version(client), adapter.version(client).contains("TiDB"));

        assertEquals(List.of(TABLE), names(adapter.exportObjects(client, DATABASE)));
        assertTrue(names(adapter.objects(client, DATABASE, ShellDataObjectType.VIEW)).contains(VIEW));
        assertTrue(names(adapter.objects(client, DATABASE, ShellDataObjectType.SEQUENCE)).contains(SEQUENCE));
        List<? extends DBColumn> columns = adapter.columns(client, DATABASE, TABLE);
        assertEquals(List.of("id", "name", "amount", "memo", "payload", "flag"), columnNames(columns));
    }

    /**
     * 八种导出格式都写到页面选定路径。
     *
     * @throws Exception 异常
     */
    @Test
    public void exportsEveryFormatToChosenPath() throws Exception {
        for (String format : adapter.capabilities().exportFormats()) {
            Path file = workDirectory.resolve(TABLE + "-export." + format);
            DataExportHandler handler = adapter.createExportHandler(client, DATABASE);
            adapter.applyExportHandler(handler, List.of(exportTable(TABLE, file, format)),
                    exportOptions(format));
            handler.doAction();
            assertTrue(format + " export file missing at " + file, Files.exists(file));
            assertTrue(format + " export file is empty", Files.size(file) > 0);
            if (List.of("sql", "json", "xml", "csv", "txt", "html").contains(format)) {
                String content = Files.readString(file);
                if ("sql".equals(format)) {
                    assertTrue(content, content.contains(TABLE));
                }
                assertTrue(format + " export misses fixture value", content.contains("alpha-value"));
            }
        }
    }

    /**
     * 五种可导入格式经适配器回填后导回，并回读所有列。
     *
     * @throws Exception 异常
     */
    @Test
    public void importsEveryFormatThroughAdapter() throws Exception {
        for (String format : adapter.capabilities().importFormats()) {
            String exportFormat = "excel".equals(format) ? "xlsx" : format;
            Path file = workDirectory.resolve(TABLE + "-import." + exportFormat);
            DataExportHandler exportHandler = adapter.createExportHandler(client, DATABASE);
            adapter.applyExportHandler(exportHandler, List.of(exportTable(TABLE, file, exportFormat)),
                    exportOptions(exportFormat));
            exportHandler.doAction();

            String target = "t_import_" + format;
            client.executeSqlSimple(DATABASE, null, "DROP TABLE IF EXISTS `" + target + "`");
            client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + target + "` ("
                    + "`id` INT NOT NULL AUTO_INCREMENT PRIMARY KEY,"
                    + "`name` VARCHAR(64) NOT NULL,"
                    + "`amount` DECIMAL(18,4) NULL,"
                    + "`memo` TEXT NULL,"
                    + "`payload` JSON NULL,"
                    + "`flag` TINYINT(1) NULL)");

            DataImportHandler handler = adapter.createImportHandler(client, DATABASE);
            ShellDataImportFile importFile = new ShellDataImportFile();
            importFile.setFile(file.toFile());
            importFile.setTargetTableName(target);
            adapter.applyImportHandler(handler, List.of(importFile), importOptions(format));
            handler.doAction();

            assertEquals(format + " import row count", "2",
                    client.queryString(DATABASE, null, "SELECT COUNT(*) FROM `" + target + "`"));
            assertEquals(format + " import name", "alpha-value",
                    client.queryString(DATABASE, null,
                            "SELECT `name` FROM `" + target + "` WHERE `id` = 1"));
            if (List.of("json", "xml", "excel").contains(format)) {
                assertEquals(format + " import JSON payload",
                        "{\"a\": 1, \"text\": \"中文\"}",
                        client.queryString(DATABASE, null,
                                "SELECT `payload` FROM `" + target + "` WHERE `id` = 1"));
            }
            client.executeSqlSimple(DATABASE, null, "DROP TABLE `" + target + "`");
        }
    }

    /**
     * 整库转储后在目标库运行文件：表、视图、序列和数据全部恢复。
     *
     * @throws Throwable 异常
     */
    @Test
    public void dumpsWholeDatabaseAndRestoresByRunningFile() throws Throwable {
        Path dump = workDirectory.resolve("tidb-database-full.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, DATABASE);
        dumpHandler.dumpFile(dump.toFile());
        dumpHandler.setDumpType((byte) 1);
        dumpHandler.setDataType((byte) 0);
        dumpHandler.setQueryLimit(10);
        dumpHandler.doAction();

        String content = Files.readString(dump);
        assertTrue("dump misses table: " + content, content.contains(TABLE));
        assertTrue("dump misses records", content.contains("alpha-value"));
        assertTrue("dump misses view", content.contains(VIEW));
        assertTrue("dump misses sequence", content.contains(SEQUENCE));

        recreateDatabase(TARGET_DATABASE);
        try {
            DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, TARGET_DATABASE);
            runHandler.file(dump.toFile());
            runHandler.doAction();

            assertNotNull(client.selectTable(client.tableParam(TARGET_DATABASE, null, TABLE)));
            assertNotNull(client.selectView(new DBViewSelectParam(TARGET_DATABASE, null, VIEW)));
            assertNotNull(client.selectSequence(new DBSequenceSelectParam(TARGET_DATABASE, null, SEQUENCE)));
            assertEquals("2", client.queryString(TARGET_DATABASE, null,
                    "SELECT COUNT(*) FROM `" + TABLE + "`"));
            assertEquals("alpha-value", client.queryString(TARGET_DATABASE, null,
                    "SELECT `name` FROM `" + TABLE + "` WHERE `id` = 1"));
            assertEquals("view should be queryable", "2",
                    client.queryString(TARGET_DATABASE, null, "SELECT COUNT(*) FROM `" + VIEW + "`"));
            assertEquals("restored sequence next value", "7",
                    client.queryString(TARGET_DATABASE, null, "SELECT NEXT VALUE FOR `" + SEQUENCE + "`"));
        } finally {
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + TARGET_DATABASE + "`");
        }
    }

    /**
     * 通过适配器把表、视图、序列全部传输到另一库，分页搬运所有行。
     *
     * @throws Throwable 异常
     */
    @Test
    public void transportsEverySupportedObjectType() throws Throwable {
        recreateDatabase(TARGET_DATABASE);
        try {
            Map<ShellDataObjectType, List<DBDataTransportObject>> objects =
                    new EnumMap<>(ShellDataObjectType.class);
            for (ShellDataObjectType type : adapter.capabilities().transportObjects()) {
                objects.put(type, List.of());
            }
            objects.put(ShellDataObjectType.TABLE, List.of(transportObject(TABLE)));
            objects.put(ShellDataObjectType.VIEW, List.of(transportObject(VIEW)));
            objects.put(ShellDataObjectType.SEQUENCE, List.of(transportObject(SEQUENCE)));

            DataTransportHandler handler = adapter.createTransportHandler();
            adapter.applyTransportHandler(handler, client, client, DATABASE, TARGET_DATABASE, 0, objects);
            handler.doAction();

            assertNotNull(client.selectTable(client.tableParam(TARGET_DATABASE, null, TABLE)));
            assertNotNull(client.selectView(new DBViewSelectParam(TARGET_DATABASE, null, VIEW)));
            assertNotNull(client.selectSequence(new DBSequenceSelectParam(TARGET_DATABASE, null, SEQUENCE)));
            assertEquals("2", client.queryString(TARGET_DATABASE, null,
                    "SELECT COUNT(*) FROM `" + TABLE + "`"));
            assertEquals("alpha-value", client.queryString(TARGET_DATABASE, null,
                    "SELECT `name` FROM `" + TABLE + "` WHERE `id` = 1"));
            assertEquals("{\"a\": 1, \"text\": \"中文\"}", client.queryString(TARGET_DATABASE, null,
                    "SELECT `payload` FROM `" + TABLE + "` WHERE `id` = 1"));
            assertEquals("view should be queryable", "2",
                    client.queryString(TARGET_DATABASE, null, "SELECT COUNT(*) FROM `" + VIEW + "`"));
            assertEquals("transported sequence next value", "7",
                    client.queryString(TARGET_DATABASE, null, "SELECT NEXT VALUE FOR `" + SEQUENCE + "`"));
        } finally {
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + TARGET_DATABASE + "`");
        }
    }

    /**
     * 传输选择必须遵循页面语义：空列表表示未勾选，只传勾选对象。
     *
     * @throws Throwable 异常
     */
    @Test
    public void transportSelectionHonorsEmptyLists() throws Throwable {
        recreateDatabase(TARGET_DATABASE);
        try {
            Map<ShellDataObjectType, List<DBDataTransportObject>> objects =
                    new EnumMap<>(ShellDataObjectType.class);
            for (ShellDataObjectType type : adapter.capabilities().transportObjects()) {
                objects.put(type, List.of());
            }
            objects.put(ShellDataObjectType.SEQUENCE, List.of(transportObject(SEQUENCE)));

            DataTransportHandler handler = adapter.createTransportHandler();
            adapter.applyTransportHandler(handler, client, client, DATABASE, TARGET_DATABASE, 0, objects);
            handler.doAction();

            assertNotNull("selected sequence must be transported",
                    client.selectSequence(new DBSequenceSelectParam(TARGET_DATABASE, null, SEQUENCE)));
            assertNull("unselected table must not be transported",
                    client.selectTable(client.tableParam(TARGET_DATABASE, null, TABLE)));
            assertNull("unselected view must not be transported",
                    client.selectView(new DBViewSelectParam(TARGET_DATABASE, null, VIEW)));
        } finally {
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + TARGET_DATABASE + "`");
        }

        recreateDatabase(TARGET_DATABASE);
        try {
            Map<ShellDataObjectType, List<DBDataTransportObject>> objects =
                    new EnumMap<>(ShellDataObjectType.class);
            for (ShellDataObjectType type : adapter.capabilities().transportObjects()) {
                objects.put(type, List.of());
            }
            objects.put(ShellDataObjectType.TABLE, List.of(transportObject(TABLE)));

            DataTransportHandler handler = adapter.createTransportHandler();
            adapter.applyTransportHandler(handler, client, client, DATABASE, TARGET_DATABASE, 0, objects);
            handler.doAction();

            assertNotNull("selected table must be transported",
                    client.selectTable(client.tableParam(TARGET_DATABASE, null, TABLE)));
            assertNull("unselected view must not be transported",
                    client.selectView(new DBViewSelectParam(TARGET_DATABASE, null, VIEW)));
            assertNull("unselected sequence must not be transported",
                    client.selectSequence(new DBSequenceSelectParam(TARGET_DATABASE, null, SEQUENCE)));
        } finally {
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + TARGET_DATABASE + "`");
        }
    }

    /**
     * 记录新增/查询/修改/删除走 TiDB 专用客户端入口。
     */
    @Test
    public void recordCrudThroughClientEntry() {
        String table = "t_record_crud";
        client.executeSqlSimple(DATABASE, null, "DROP TABLE IF EXISTS `" + table + "`");
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + table + "` ("
                + "`id` BIGINT NOT NULL AUTO_INCREMENT,"
                + "`name` VARCHAR(100) NOT NULL,"
                + "`amount` DECIMAL(18,4) NULL,"
                + "`memo` TEXT NULL,"
                + "`flag` TINYINT(1) NULL,"
                + "PRIMARY KEY (`id`))");
        try {
            List<TidbColumn> columns = client.selectColumns(new DBColumnSelectParam(DATABASE, DATABASE, table));
            TidbRecord record = new TidbRecord(DBColumns.of(columns));
            record.putValue("name", "录入 O'Reilly 中文");
            record.putValue("amount", new BigDecimal("123.4500"));
            record.putValue("memo", "line1\nline2");
            record.putValue("flag", true);
            TidbRecordPrimaryKey primaryKey = new TidbRecordPrimaryKey();
            primaryKey.init(record.getColumns().column("id"), record);
            DBRecordInsertParam<TidbRecordPrimaryKey> insertParam = new DBRecordInsertParam<>(DATABASE, null);
            insertParam.setDbName(DATABASE);
            insertParam.setTableName(table);
            insertParam.setRecord(record.getRecordData());
            insertParam.setPrimaryKey(primaryKey);
            assertEquals(1, client.insertRecord(insertParam));

            long id = ((Number) primaryKey.getReturnData()).longValue();
            TidbRecord loaded = loadRecord(table, id);
            assertNotNull(loaded);
            assertEquals("录入 O'Reilly 中文", loaded.getValue("name"));
            assertEquals("line1\nline2", loaded.getValue("memo"));

            TidbRecord editable = loadRecord(table, id);
            editable.putValue("name", "更新后的值");
            editable.putValue("amount", new BigDecimal("456.7800"));
            editable.getProperty("name").setChanged(true);
            editable.getProperty("amount").setChanged(true);
            TidbRecordPrimaryKey updateKey = new TidbRecordPrimaryKey();
            updateKey.init(editable.getColumns().column("id"), editable);
            DBRecordUpdateParam<TidbRecordPrimaryKey> updateParam = new DBRecordUpdateParam<>(DATABASE, null);
            updateParam.setDbName(DATABASE);
            updateParam.setTableName(table);
            updateParam.setRecord(editable.getOriginalRecordData());
            updateParam.setUpdateRecord(editable.getChangedRecordData());
            updateParam.setPrimaryKey(updateKey);
            assertEquals(1, client.updateRecord(updateParam));

            TidbRecord updated = loadRecord(table, id);
            assertNotNull(updated);
            assertEquals("更新后的值", updated.getValue("name"));
            assertEquals("456.7800", client.queryString(DATABASE, null,
                    "SELECT `amount` FROM `" + table + "` WHERE `id` = " + id));

            TidbRecordPrimaryKey deleteKey = new TidbRecordPrimaryKey();
            deleteKey.init(updated.getColumns().column("id"), updated);
            DBRecordDeleteParam<TidbRecordPrimaryKey> deleteParam = new DBRecordDeleteParam<>(DATABASE, null);
            deleteParam.setDbName(DATABASE);
            deleteParam.setTableName(table);
            deleteParam.setRecord(updated.getOriginalRecordData());
            deleteParam.setPrimaryKey(deleteKey);
            assertEquals(1, client.deleteRecord(deleteParam));

            assertEquals("0", client.queryString(DATABASE, null,
                    "SELECT COUNT(*) FROM `" + table + "` WHERE `id` = " + id));
        } finally {
            client.executeSqlSimple(DATABASE, null, "DROP TABLE IF EXISTS `" + table + "`");
        }
    }

    private static TidbRecord loadRecord(String table, long id) {
        List<TidbColumn> columns = client.selectColumns(new DBColumnSelectParam(DATABASE, DATABASE, table));
        DBRecordSelectParam<TidbColumn, TidbRecordPrimaryKey> selectParam =
                new DBRecordSelectParam<>(DATABASE, null);
        selectParam.setDbName(DATABASE);
        selectParam.setTableName(table);
        selectParam.setColumns(columns);
        selectParam.setStart(0L);
        selectParam.setLimit(100L);
        List<TidbRecord> records = client.selectRecords(selectParam);
        return records.stream()
                .filter(record -> record.getValue("id") != null
                        && ((Number) record.getValue("id")).longValue() == id)
                .findFirst().orElse(null);
    }

    private static void prepareDatabases() throws Exception {
        recreateDatabase(DATABASE);
        recreateDatabase(TARGET_DATABASE);
    }

    private static void recreateDatabase(String databaseName) throws Exception {
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + databaseName + "`");
        TidbDatabase database = new TidbDatabase();
        database.setName(databaseName);
        database.setCharset("utf8mb4");
        client.createDatabase(database);
    }

    private static void prepareSourceFixture() {
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        TidbDatabase database = new TidbDatabase();
        database.setName(DATABASE);
        database.setCharset("utf8mb4");
        client.createDatabase(database);

        client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + TABLE + "` ("
                + "`id` INT NOT NULL AUTO_INCREMENT,"
                + "`name` VARCHAR(64) NOT NULL,"
                + "`amount` DECIMAL(18,4) NULL,"
                + "`memo` TEXT NULL,"
                + "`payload` JSON NULL,"
                + "`flag` TINYINT(1) NULL,"
                + "PRIMARY KEY (`id`))");
        client.executeSqlSimple(DATABASE, null, "INSERT INTO `" + TABLE
                + "` (`name`, `amount`, `memo`, `payload`, `flag`) VALUES "
                + "('alpha-value', 12.3400, 'memo-1', '{\"a\":1,\"text\":\"中文\"}', 1)");
        client.executeSqlSimple(DATABASE, null, "INSERT INTO `" + TABLE
                + "` (`name`, `amount`, `memo`, `payload`, `flag`) VALUES "
                + "('beta,value', NULL, '', NULL, 0)");
        client.executeSqlSimple(DATABASE, null, "CREATE OR REPLACE VIEW `" + VIEW + "` AS "
                + "SELECT `id`, `name`, `amount` FROM `" + TABLE + "`");
        client.executeSqlSimple(DATABASE, null, "CREATE SEQUENCE `" + SEQUENCE + "` "
                + "START WITH 7 INCREMENT BY 3 MINVALUE 1 MAXVALUE 1000 CACHE 100 CYCLE");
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

    private static ShellTidbClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setName("tidb-data-it");
        connect.setType(ShellPrototype.TIDB);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellTidbClient shellClient = new ShellTidbClient(connect);
        shellClient.start(5000);
        assertTrue(shellClient.isConnected());
        return shellClient;
    }

    private static String property(String key, String environment, String defaultValue) {
        return System.getProperty(key, System.getenv().getOrDefault(environment, defaultValue));
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1500);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}