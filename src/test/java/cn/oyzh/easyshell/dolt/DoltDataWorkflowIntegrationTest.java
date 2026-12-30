package cn.oyzh.easyshell.dolt;

import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.DoltDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.easyshell.dolt.object.DoltColumn;
import cn.oyzh.easyshell.dolt.object.DoltDatabase;
import cn.oyzh.easyshell.dolt.object.DoltRecord;
import cn.oyzh.easyshell.dolt.object.DoltRecordPrimaryKey;
import cn.oyzh.easyshell.dolt.object.DoltTable;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.util.dolt.ShellDoltColumnUtil;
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
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigDecimal;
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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Dolt 数据工作流真库集成测试。
 *
 * <p>经 {@link ShellDataAdapters#of(Object)} 解析 Dolt 专用适配器并回填页面参数，
 * 覆盖 8 种导出、5 种导入、整库转储/运行文件恢复、
 * 表/视图传输与页面式选择语义，以及记录的新增/修改/删除。</p>
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class DoltDataWorkflowIntegrationTest {

    private static final String HOST = property("dolt.host", "DOLT_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("dolt.port", "DOLT_PORT", "13309"));
    private static final String USER = property("dolt.user", "DOLT_USER", "root");
    private static final String PASSWORD = property("dolt.password", "DOLT_PASSWORD", "Dolt@2026");

    private static final String DATABASE = "easyshell_dolt_data_it";
    private static final String TARGET_DATABASE = "easyshell_dolt_data_it_t";
    private static final String TABLE = "t_order";
    private static final String VIEW = "v_order";

    private static Path workDirectory;
    private static ShellDoltClient client;
    private static ShellDataAdapter adapter;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("Dolt endpoint is not reachable", isReachable(HOST, PORT));
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        ShellDoltColumnUtil.init();
        workDirectory = Files.createTempDirectory("easyshell-dolt-data-");
        client = openClient();
        adapter = ShellDataAdapters.of(client);
        assertTrue("Dolt data adapter is not registered", adapter instanceof DoltDataAdapter);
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
     * 适配器元数据：库列表、支持对象族、导出对象与字段。
     */
    @Test
    public void adapterMetadataReflectsLiveDatabase() {
        assertEquals(DBDialect.DOLT, adapter.getDialect());
        ShellDataCapabilities capabilities = adapter.capabilities();
        assertEquals(List.of(ShellDataObjectType.TABLE, ShellDataObjectType.VIEW, ShellDataObjectType.FUNCTION,
                        ShellDataObjectType.PROCEDURE, ShellDataObjectType.TRIGGER, ShellDataObjectType.EVENT),
                capabilities.transportObjects());
        assertTrue(adapter.scopes(client).contains(DATABASE));
        assertNotNull(adapter.version(client));
        assertTrue(adapter.version(client), adapter.version(client).contains("8.0.31"));

        assertEquals(List.of(TABLE), names(adapter.exportObjects(client, DATABASE)));
        assertTrue(names(adapter.objects(client, DATABASE, ShellDataObjectType.VIEW)).contains(VIEW));
        assertTrue(names(adapter.objects(client, DATABASE, ShellDataObjectType.FUNCTION)).contains("fn_order_label"));
        assertTrue(names(adapter.objects(client, DATABASE, ShellDataObjectType.EVENT)).contains("ev_order_heartbeat"));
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
                // Dolt 的 JSON 列按紧凑形式返回，不保留 MySQL 输出中的空格
                assertEquals(format + " import JSON payload",
                        normalizeJson("{\"a\": 1, \"text\": \"中文\"}"),
                        normalizeJson(client.queryString(DATABASE, null,
                                "SELECT `payload` FROM `" + target + "` WHERE `id` = 1")));
            }
            client.executeSqlSimple(DATABASE, null, "DROP TABLE `" + target + "`");
        }
    }

    /**
     * 整库转储后在目标库运行文件：表、视图、函数、事件和数据全部恢复。
     *
     * @throws Throwable 异常
     */
    @Test
    public void dumpsWholeDatabaseAndRestoresByRunningFile() throws Throwable {
        Path dump = workDirectory.resolve("dolt-database-full.sql");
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
        assertTrue("dump misses function", content.contains("fn_order_label"));
        assertTrue("dump misses procedure", content.contains("sp_order_noop"));
        assertTrue("dump must remove source database qualifier from function DDL: " + content,
                !content.contains("FUNCTION `" + DATABASE + "`.`fn_order_label`"));
        assertTrue("dump must remove source database qualifier from procedure DDL: " + content,
                !content.contains("PROCEDURE `" + DATABASE + "`.`sp_order_noop`"));
        assertTrue("dump misses event", content.contains("ev_order_heartbeat"));

        recreateDatabase(TARGET_DATABASE);
        try {
            DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, TARGET_DATABASE);
            runHandler.file(dump.toFile());
            runHandler.doAction();

            assertNotNull(client.selectTable(client.tableParam(TARGET_DATABASE, null, TABLE)));
            assertNotNull(client.selectView(new DBViewSelectParam(TARGET_DATABASE, null, VIEW)));
            assertNotNull(client.selectFunction(client.functionParam(TARGET_DATABASE, null, "fn_order_label")));
            assertNotNull(client.selectProcedure(client.procedureParam(TARGET_DATABASE, null, "sp_order_noop")));
            assertNotNull(client.selectEvent(client.eventParam(TARGET_DATABASE, null, "ev_order_heartbeat")));
            assertEquals("2", client.queryString(TARGET_DATABASE, null,
                    "SELECT COUNT(*) FROM `" + TABLE + "`"));
            assertEquals("alpha-value", client.queryString(TARGET_DATABASE, null,
                    "SELECT `name` FROM `" + TABLE + "` WHERE `id` = 1"));
            assertEquals("view should be queryable", "2",
                    client.queryString(TARGET_DATABASE, null, "SELECT COUNT(*) FROM `" + VIEW + "`"));
            assertEquals("restored function should evaluate", "ALPHA-VALUE",
                    client.queryString(TARGET_DATABASE, null, "SELECT `fn_order_label`('alpha-value')"));
        } finally {
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + TARGET_DATABASE + "`");
        }
    }

    /**
     * 通过适配器把表/视图/函数/事件传输到另一库，分页搬运所有行。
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
            objects.put(ShellDataObjectType.FUNCTION, List.of(transportObject("fn_order_label")));
            objects.put(ShellDataObjectType.PROCEDURE, List.of(transportObject("sp_order_noop")));
            objects.put(ShellDataObjectType.EVENT, List.of(transportObject("ev_order_heartbeat")));

            DataTransportHandler handler = adapter.createTransportHandler();
            adapter.applyTransportHandler(handler, client, client, DATABASE, TARGET_DATABASE, 0, objects);
            handler.doAction();

            assertNotNull(client.selectTable(client.tableParam(TARGET_DATABASE, null, TABLE)));
            assertNotNull(client.selectView(new DBViewSelectParam(TARGET_DATABASE, null, VIEW)));
            assertNotNull(client.selectFunction(client.functionParam(TARGET_DATABASE, null, "fn_order_label")));
            assertNotNull(client.selectProcedure(client.procedureParam(TARGET_DATABASE, null, "sp_order_noop")));
            assertNotNull(client.selectEvent(client.eventParam(TARGET_DATABASE, null, "ev_order_heartbeat")));
            assertEquals("2", client.queryString(TARGET_DATABASE, null,
                    "SELECT COUNT(*) FROM `" + TABLE + "`"));
            assertEquals("alpha-value", client.queryString(TARGET_DATABASE, null,
                    "SELECT `name` FROM `" + TABLE + "` WHERE `id` = 1"));
            assertEquals(normalizeJson("{\"a\": 1, \"text\": \"中文\"}"), normalizeJson(client.queryString(TARGET_DATABASE, null,
                    "SELECT `payload` FROM `" + TABLE + "` WHERE `id` = 1")));
            assertEquals("view should be queryable", "2",
                    client.queryString(TARGET_DATABASE, null, "SELECT COUNT(*) FROM `" + VIEW + "`"));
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
            objects.put(ShellDataObjectType.FUNCTION, List.of(transportObject("fn_order_label")));

            DataTransportHandler handler = adapter.createTransportHandler();
            adapter.applyTransportHandler(handler, client, client, DATABASE, TARGET_DATABASE, 0, objects);
            handler.doAction();

            assertNotNull("selected function must be transported",
                    client.selectFunction(client.functionParam(TARGET_DATABASE, null, "fn_order_label")));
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
            assertNull("unselected event must not be transported",
                    client.selectEvent(client.eventParam(TARGET_DATABASE, null, "ev_order_heartbeat")));
        } finally {
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + TARGET_DATABASE + "`");
        }
    }

    /**
     * 记录新增/查询/修改/删除走 Dolt 专用客户端入口。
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
            List<DoltColumn> columns = client.selectColumns(new DBColumnSelectParam(DATABASE, DATABASE, table));
            DoltRecord record = new DoltRecord(DBColumns.of(columns));
            record.putValue("name", "录入 O'Reilly 中文");
            record.putValue("amount", new BigDecimal("123.4500"));
            record.putValue("memo", "line1\nline2");
            record.putValue("flag", true);
            DoltRecordPrimaryKey primaryKey = new DoltRecordPrimaryKey();
            primaryKey.init(record.getColumns().column("id"), record);
            DBRecordInsertParam<DoltRecordPrimaryKey> insertParam = new DBRecordInsertParam<>(DATABASE, null);
            insertParam.setDbName(DATABASE);
            insertParam.setTableName(table);
            insertParam.setRecord(record.getRecordData());
            insertParam.setPrimaryKey(primaryKey);
            assertEquals(1, client.insertRecord(insertParam));

            long id = ((Number) primaryKey.getReturnData()).longValue();
            DoltRecord loaded = loadRecord(table, id);
            assertNotNull(loaded);
            assertEquals("录入 O'Reilly 中文", loaded.getValue("name"));
            assertEquals("line1\nline2", loaded.getValue("memo"));

            DoltRecord editable = loadRecord(table, id);
            editable.putValue("name", "更新后的值");
            editable.putValue("amount", new BigDecimal("456.7800"));
            editable.getProperty("name").setChanged(true);
            editable.getProperty("amount").setChanged(true);
            DoltRecordPrimaryKey updateKey = new DoltRecordPrimaryKey();
            updateKey.init(editable.getColumns().column("id"), editable);
            DBRecordUpdateParam<DoltRecordPrimaryKey> updateParam = new DBRecordUpdateParam<>(DATABASE, null);
            updateParam.setDbName(DATABASE);
            updateParam.setTableName(table);
            updateParam.setRecord(editable.getOriginalRecordData());
            updateParam.setUpdateRecord(editable.getChangedRecordData());
            updateParam.setPrimaryKey(updateKey);
            assertEquals(1, client.updateRecord(updateParam));

            DoltRecord updated = loadRecord(table, id);
            assertNotNull(updated);
            assertEquals("更新后的值", updated.getValue("name"));
            assertEquals("456.7800", client.queryString(DATABASE, null,
                    "SELECT `amount` FROM `" + table + "` WHERE `id` = " + id));

            DoltRecordPrimaryKey deleteKey = new DoltRecordPrimaryKey();
            deleteKey.init(updated.getColumns().column("id"), updated);
            DBRecordDeleteParam<DoltRecordPrimaryKey> deleteParam = new DBRecordDeleteParam<>(DATABASE, null);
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

    private static DoltRecord loadRecord(String table, long id) {
        List<DoltColumn> columns = client.selectColumns(new DBColumnSelectParam(DATABASE, DATABASE, table));
        DBRecordSelectParam<DoltColumn, DoltRecordPrimaryKey> selectParam =
                new DBRecordSelectParam<>(DATABASE, null);
        selectParam.setDbName(DATABASE);
        selectParam.setTableName(table);
        selectParam.setColumns(columns);
        selectParam.setStart(0L);
        selectParam.setLimit(100L);
        List<DoltRecord> records = client.selectRecords(selectParam);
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
        DoltDatabase database = new DoltDatabase();
        database.setName(databaseName);
        database.setCharset("utf8mb4");
        client.createDatabase(database);
    }

    private static void prepareSourceFixture() {
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        DoltDatabase database = new DoltDatabase();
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
        // 带库限定名的例程创建语句会原样保存在 Dolt 元数据中，用于覆盖转储/传输去限定回归
        client.executeSqlSimple(DATABASE, null, "CREATE FUNCTION `" + DATABASE + "`.`fn_order_label`(a VARCHAR(64)) "
                + "RETURNS VARCHAR(64) DETERMINISTIC RETURN UPPER(a)");
        client.executeSqlSimple(DATABASE, null, "CREATE PROCEDURE `" + DATABASE + "`.`sp_order_noop`() SELECT 1");
        client.executeSqlSimple(DATABASE, null, "CREATE EVENT `ev_order_heartbeat` "
                + "ON SCHEDULE EVERY 1 DAY ON COMPLETION PRESERVE "
                + "DO UPDATE `" + TABLE + "` SET `name` = `name` WHERE `id` = -1");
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

    private static ShellDoltClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setName("dolt-data-it");
        connect.setType(ShellPrototype.DOLT);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellDoltClient shellClient = new ShellDoltClient(connect);
        shellClient.start(5000);
        assertTrue(shellClient.isConnected());
        return shellClient;
    }

    private static String property(String key, String environment, String defaultValue) {
        return System.getProperty(key, System.getenv().getOrDefault(environment, defaultValue));
    }

    private static String normalizeJson(String value) {
        return value == null ? null : value.replaceAll("\\s+", "");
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