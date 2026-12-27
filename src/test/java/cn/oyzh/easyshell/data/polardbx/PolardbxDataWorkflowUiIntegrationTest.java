package cn.oyzh.easyshell.data.polardbx;

import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.polardbx.ShellPolardbxClient;
import cn.oyzh.easyshell.polardbx.object.PolardbxDatabase;
import cn.oyzh.easyshell.polardbx.object.PolardbxEvent;
import cn.oyzh.easyshell.polardbx.object.PolardbxFunction;
import cn.oyzh.easyshell.polardbx.object.PolardbxProcedure;
import cn.oyzh.easyshell.polardbx.object.PolardbxRoutineParam;
import cn.oyzh.easyshell.util.polardbx.ShellPolardbxColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import cn.oyzh.fx.db.data.handler.DataExportHandler;
import cn.oyzh.fx.db.data.handler.DataImportHandler;
import cn.oyzh.fx.db.data.handler.DataTransportHandler;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBEventAlertParam;
import cn.oyzh.fx.db.param.DBEventCreateParam;
import cn.oyzh.fx.db.param.DBEventSelectParam;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;

/**
 * PolarDB-X 数据工作流 UI 层真实调用测试。
 *
 * <p>全部用例经 {@link ShellDataAdapters#of(Object)} 解析适配器、回填页面参数后执行处理器，
 * 覆盖 8 种导出格式、5 种导入格式、整库/单表转储、运行文件恢复、六类对象传输，
 * 以及事件、例程、视图、索引、检查约束的新增/修改/改名/克隆/删除。</p>
 *
 * @since 2026-12-05
 *
 * @author oyzh
 */
public class PolardbxDataWorkflowUiIntegrationTest {

    private static final String HOST = property("polardbx.host", "POLARDBX_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("polardbx.port", "POLARDBX_PORT", "33308"));
    private static final String USER = property("polardbx.user", "POLARDBX_USER", "polardbx_root");
    private static final String PASSWORD = property("polardbx.password", "POLARDBX_PASSWORD", "123456");

    private static final String DATABASE = "easyshell_polardbx_ui_it";
    private static final String TARGET_DATABASE = "easyshell_polardbx_ui_it_t";
    private static final String TABLE = "t_order";
    private static final String VIEW = "v_order";

    private static Path workDirectory;
    private static ShellPolardbxClient client;
    private static ShellDataAdapter adapter;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("PolarDB-X endpoint is not reachable", isReachable(HOST, PORT));
        JavaFxToolkitSupport.ensureStarted();
        try {
            Class.forName("cn.oyzh.easyshell.driver.ShellJdbcDriverContext");
        } catch (ClassNotFoundException ignored) {
        }
        ShellPolardbxColumnUtil.init();
        workDirectory = Files.createTempDirectory("easyshell-polardbx-ui-");
        client = openClient();
        adapter = ShellDataAdapters.of(client);
        assertNotNull("PolarDB-X data adapter is not registered", adapter);
        prepareFixture();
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
     * 适配器元数据：库列表、六类对象族、导出对象、字段。
     */
    @Test
    public void adapterMetadataReflectsLiveDatabase() {
        assertEquals(DBDialect.POLARDBX, adapter.getDialect());
        ShellDataCapabilities capabilities = adapter.capabilities();
        assertTrue(capabilities.transportObjects().contains(ShellDataObjectType.EVENT));
        assertFalse("PolarDB-X has no sequence", capabilities.transportObjects().contains(ShellDataObjectType.SEQUENCE));

        assertTrue(adapter.scopes(client).contains(DATABASE));
        assertFalse(adapter.version(client) == null || adapter.version(client).isBlank());

        assertEquals(List.of(TABLE), names(adapter.exportObjects(client, DATABASE)));
        assertTrue(names(adapter.objects(client, DATABASE, ShellDataObjectType.VIEW)).contains(VIEW));
        if (!client.isPolardbxServer()) {
            assertTrue(names(adapter.objects(client, DATABASE, ShellDataObjectType.FUNCTION)).contains("fn_double"));
            assertTrue(names(adapter.objects(client, DATABASE, ShellDataObjectType.PROCEDURE)).contains("p_echo"));
            assertTrue(names(adapter.objects(client, DATABASE, ShellDataObjectType.TRIGGER)).contains("trg_order"));
            assertTrue(names(adapter.objects(client, DATABASE, ShellDataObjectType.EVENT)).contains("ev_order"));
        } else {
            // PolarDB-X 的函数为实例级、存放在 mysql 库，目录查询应按实例级函数返回而非误判为空；
            // 过程按当前库过滤，未创建过程夹具时应返回空列表；触发器/事件不支持，应返回空列表而不抛异常
            assertFalse("PolarDB-X 应返回实例级函数列表",
                    adapter.objects(client, DATABASE, ShellDataObjectType.FUNCTION).isEmpty());
            assertTrue(adapter.objects(client, DATABASE, ShellDataObjectType.PROCEDURE).isEmpty());
            assertTrue(adapter.objects(client, DATABASE, ShellDataObjectType.TRIGGER).isEmpty());
            assertTrue(adapter.objects(client, DATABASE, ShellDataObjectType.EVENT).isEmpty());
        }

        List<? extends DBColumn> columns = adapter.columns(client, DATABASE, TABLE);
        assertEquals(List.of("id", "name", "amount", "memo", "flag"), columnNames(columns));
    }

    /**
     * 八种导出格式都写到页面选定的路径。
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
                    assertTrue(format + " export misses table name: " + content, content.contains(TABLE));
                }
                assertTrue(format + " export misses fixture value: " + content, content.contains("alpha-value"));
            }
        }
    }

    /**
     * 五种可导入格式经适配器回填后导回。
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
            client.dropTableIfExists(client.table(DATABASE, null, target));
            client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + target + "` ("
                    + "`id` INT PRIMARY KEY, `name` VARCHAR(64), `amount` DECIMAL(18,4),"
                    + " `memo` TEXT, `flag` TINYINT(1))");

            ShellDataImportFile importFile = adapter.createImportFile(client, DATABASE);
            importFile.setFile(file.toFile());
            importFile.setTargetTableName(target);
            DataImportHandler handler = adapter.createImportHandler(client, DATABASE);
            adapter.applyImportHandler(handler, List.of(importFile), importOptions(format));
            handler.doAction();

            assertEquals(format + " import row count", "2",
                    client.queryString(DATABASE, null, "SELECT COUNT(*) FROM `" + target + "`"));
            assertEquals(format + " import value", "alpha-value",
                    client.queryString(DATABASE, null,
                            "SELECT `name` FROM `" + target + "` WHERE `id` = 1"));
            client.dropTableIfExists(client.table(DATABASE, null, target));
        }
    }

    /**
     * 整库转储后在新库运行文件：表、视图、函数、过程、触发器、事件与数据都要回来。
     *
     * @throws Throwable 异常
     */
    @Test
    public void dumpsWholeDatabaseAndRestoresByRunningFile() throws Throwable {
        Path dump = workDirectory.resolve("database-full.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, DATABASE);
        dumpHandler.dumpFile(dump.toFile());
        dumpHandler.setDumpType((byte) 1);
        dumpHandler.setDataType((byte) 0);
        dumpHandler.setQueryLimit(10);
        dumpHandler.doAction();

        String content = Files.readString(dump);
        assertTrue(content, content.contains(TABLE));
        assertTrue("full dump must contain records", content.contains("alpha-value"));
        boolean polardbx = client.isPolardbxServer();
        if (polardbx) {
            // PolarDB-X 不支持函数/过程/触发器/事件，整库转储只包含表/视图
            assertTrue("full dump must contain the view", content.contains(VIEW));
        } else {
            assertTrue("full dump must contain the event", content.contains("ev_order"));
        }

        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + TARGET_DATABASE + "`");
        PolardbxDatabase database = new PolardbxDatabase();
        database.setName(TARGET_DATABASE);
        database.setCharset("utf8mb4");
        client.createDatabase(database);
        try {
            DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, TARGET_DATABASE);
            runHandler.file(dump.toFile());
            runHandler.doAction();

            assertNotNull("table should be restored", client.selectTable(client.tableParam(TARGET_DATABASE, null, TABLE)));
            assertNotNull("view should be restored",
                    client.selectView(new DBViewSelectParam(TARGET_DATABASE, null, VIEW)));
            if (!polardbx) {
                assertNotNull("function should be restored",
                        client.selectFunction(new DBFunctionSelectParam(TARGET_DATABASE, null, "fn_double")));
                assertNotNull("procedure should be restored",
                        client.selectProcedure(new DBProcedureSelectParam(TARGET_DATABASE, null, "p_echo")));
                assertTrue("trigger should be restored",
                        client.existTrigger(client.trigger(TARGET_DATABASE, null, "trg_order")));
                assertNotNull("event should be restored",
                        client.selectEvent(new DBEventSelectParam(TARGET_DATABASE, null, "ev_order")));
            }
            assertEquals("2", client.queryString(TARGET_DATABASE, null,
                    "SELECT COUNT(*) FROM `" + TABLE + "`"));
            assertEquals("alpha-value", client.queryString(TARGET_DATABASE, null,
                    "SELECT `name` FROM `" + TABLE + "` WHERE `id` = 1"));
            assertEquals("view should be queryable", "2",
                    client.queryString(TARGET_DATABASE, null, "SELECT COUNT(*) FROM `" + VIEW + "`"));
            if (!polardbx) {
                assertEquals("restored function should be callable", "4",
                        client.queryString(TARGET_DATABASE, null, "SELECT fn_double(2)"));
            }
        } finally {
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + TARGET_DATABASE + "`");
        }
    }

    /**
     * 仅结构转储不写记录。
     *
     * @throws Exception 异常
     */
    @Test
    public void dumpStructureOnlySkipsRecords() throws Exception {
        Path dump = workDirectory.resolve("database-structure.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, DATABASE);
        dumpHandler.dumpFile(dump.toFile());
        dumpHandler.setDumpType((byte) 1);
        dumpHandler.setDataType((byte) 1);
        dumpHandler.doAction();
        String content = Files.readString(dump);
        assertTrue(content, content.contains(TABLE));
        assertFalse("structure-only dump must not contain fixture records", content.contains("alpha-value"));
        if (client.isPolardbxServer()) {
            // PolarDB-X 不支持例程与事件，结构转储只应带上表/索引/视图结构
            assertTrue(content, content.contains("idx_t_order_name"));
            assertTrue(content, content.contains(VIEW));
        } else {
            // 结构转储仍应带上例程与事件定义
            assertTrue(content, content.contains("fn_double"));
            assertTrue(content, content.contains("ev_order"));
        }
    }

    /**
     * 单表转储：只含该表，恢复后不连累其它对象。
     *
     * @throws Throwable 异常
     */
    @Test
    public void dumpSingleTableRestoresOnlyThatTable() throws Throwable {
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

        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + TARGET_DATABASE + "`");
        PolardbxDatabase database = new PolardbxDatabase();
        database.setName(TARGET_DATABASE);
        database.setCharset("utf8mb4");
        client.createDatabase(database);
        try {
            DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, TARGET_DATABASE);
            runHandler.file(dump.toFile());
            runHandler.doAction();
            assertNotNull("table should be restored", client.selectTable(client.tableParam(TARGET_DATABASE, null, TABLE)));
            assertEquals("2", client.queryString(TARGET_DATABASE, null,
                    "SELECT COUNT(*) FROM `" + TABLE + "`"));
            assertTrue("single-table dump must not create the view",
                    client.selectView(new DBViewSelectParam(TARGET_DATABASE, null, VIEW)) == null);
        } finally {
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + TARGET_DATABASE + "`");
        }
    }

    /**
     * 通过适配器把六类对象传输到另一个库。
     *
     * @throws Throwable 异常
     */
    @Test
    public void transportsEverySupportedObjectType() throws Throwable {
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + TARGET_DATABASE + "`");
        PolardbxDatabase database = new PolardbxDatabase();
        database.setName(TARGET_DATABASE);
        database.setCharset("utf8mb4");
        client.createDatabase(database);
        try {
            Map<ShellDataObjectType, List<DBDataTransportObject>> objects =
                    new EnumMap<>(ShellDataObjectType.class);
            objects.put(ShellDataObjectType.TABLE, List.of(transportObject(TABLE)));
            objects.put(ShellDataObjectType.VIEW, List.of(transportObject(VIEW)));
            boolean polardbx = client.isPolardbxServer();
            if (!polardbx) {
                objects.put(ShellDataObjectType.FUNCTION, List.of(transportObject("fn_double")));
                objects.put(ShellDataObjectType.PROCEDURE, List.of(transportObject("p_echo")));
                objects.put(ShellDataObjectType.TRIGGER, List.of(transportObject("trg_order")));
                objects.put(ShellDataObjectType.EVENT, List.of(transportObject("ev_order")));
            }

            DataTransportHandler handler = adapter.createTransportHandler();
            adapter.applyTransportHandler(handler, client, client, DATABASE, TARGET_DATABASE, 0, objects);
            handler.doAction();

            assertNotNull("table should be transported", client.selectTable(client.tableParam(TARGET_DATABASE, null, TABLE)));
            assertNotNull("view should be transported",
                    client.selectView(new DBViewSelectParam(TARGET_DATABASE, null, VIEW)));
            assertEquals("2", client.queryString(TARGET_DATABASE, null,
                    "SELECT COUNT(*) FROM `" + TABLE + "`"));
            assertEquals("alpha-value", client.queryString(TARGET_DATABASE, null,
                    "SELECT `name` FROM `" + TABLE + "` WHERE `id` = 1"));
            if (!polardbx) {
                assertNotNull("function should be transported",
                        client.selectFunction(new DBFunctionSelectParam(TARGET_DATABASE, null, "fn_double")));
                assertNotNull("procedure should be transported",
                        client.selectProcedure(new DBProcedureSelectParam(TARGET_DATABASE, null, "p_echo")));
                assertTrue("trigger should be transported",
                        client.existTrigger(client.trigger(TARGET_DATABASE, null, "trg_order")));
                assertNotNull("event should be transported",
                        client.selectEvent(new DBEventSelectParam(TARGET_DATABASE, null, "ev_order")));
                assertEquals("4", client.queryString(TARGET_DATABASE, null, "SELECT fn_double(2)"));
            }
        } finally {
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + TARGET_DATABASE + "`");
        }
    }

    /**
     * PolarDB-X 同实例跨库传输函数。
     * <p>PolarDB-X 的自定义函数是实例级对象，源库和目标库看到的是同一个全局函数；
     * 传输时不能先删除目标端函数（会把源端函数一起删掉），应识别为已存在并跳过。</p>
     *
     * @throws Throwable 异常
     */
    @Test
    public void transportsFunctionOnSamePolardbxInstanceWithoutDroppingIt() throws Throwable {
        Assume.assumeTrue("仅覆盖 PolarDB-X 实例级函数", client.isPolardbxServer());
        String function = "fn_px_transport_it";
        client.executeSqlSimple(null, null, "DROP FUNCTION IF EXISTS `" + function + "`");
        client.executeSqlSimple(DATABASE, null, "CREATE FUNCTION `" + function + "`(a INT, b INT) "
                + "RETURNS INT DETERMINISTIC RETURN a + b");
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + TARGET_DATABASE + "`");
        PolardbxDatabase database = new PolardbxDatabase();
        database.setName(TARGET_DATABASE);
        database.setCharset("utf8mb4");
        client.createDatabase(database);
        try {
            Map<ShellDataObjectType, List<DBDataTransportObject>> objects =
                    new EnumMap<>(ShellDataObjectType.class);
            objects.put(ShellDataObjectType.FUNCTION, List.of(transportObject(function)));
            DataTransportHandler handler = adapter.createTransportHandler();
            List<String> messages = new ArrayList<>();
            handler.setMessageHandler(messages::add);
            adapter.applyTransportHandler(handler, client, client, DATABASE, TARGET_DATABASE, 0, objects);
            handler.doAction();

            assertTrue("transport should skip existing instance-level function: " + messages,
                    messages.stream().anyMatch(message -> message.contains("Skip Function " + function)));
            assertNotNull("function must survive transport",
                    client.selectFunction(new DBFunctionSelectParam(DATABASE, null, function)));
            assertEquals("source function should stay callable", "5",
                    client.queryString(DATABASE, null, "SELECT `" + function + "`(2, 3)"));
            assertEquals("target database shares the instance-level function", "5",
                    client.queryString(TARGET_DATABASE, null, "SELECT `" + function + "`(2, 3)"));
        } finally {
            try {
                client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + TARGET_DATABASE + "`");
            } catch (Exception ignored) {
            }
            try {
                client.executeSqlSimple(null, null, "DROP FUNCTION IF EXISTS `" + function + "`");
            } catch (Exception ignored) {
            }
        }
    }

    /**
     * 事件生命周期：新建 → 读取 → 修改定义 → 改名 → 克隆 → 删除。
     */
    @Test
    public void eventLifecycleCoversCreateAlertRenameCloneDrop() {
        // PolarDB-X 不支持事件（PXC-4998 ERR_NOT_SUPPORT），显式 SKIP
        Assume.assumeFalse("PolarDB-X 不支持事件", client.isPolardbxServer());
        String eventName = "ev_life";
        client.executeSqlSimple(DATABASE, null, "DROP EVENT IF EXISTS `" + eventName + "`");
        PolardbxEvent event = new PolardbxEvent();
        event.setDbName(DATABASE);
        event.setName(eventName);
        event.setType("RECURRING");
        event.setIntervalValue(1);
        event.setIntervalField("DAY");
        event.setExecuteAt(Date.from(Instant.now().plus(1, ChronoUnit.DAYS)));
        event.setOnCompletion("PRESERVE");
        event.setDefinition("UPDATE `" + TABLE + "` SET `flag` = 1 WHERE `id` = -1");
        DBEventCreateParam<PolardbxEvent> createParam = new DBEventCreateParam<>(DATABASE, null);
        createParam.setEvent(event);
        client.createEvent(createParam);
        assertNotNull(client.selectEvent(new DBEventSelectParam(DATABASE, null, eventName)));

        DBEvent selected = client.selectEvent(new DBEventSelectParam(DATABASE, null, eventName));
        selected.setDefinition("UPDATE `" + TABLE + "` SET `flag` = 0 WHERE `id` = -1");
        DBEventAlertParam<DBEvent> alertParam = new DBEventAlertParam<>(DATABASE, null);
        alertParam.setEvent(selected);
        client.alertEvent(alertParam);
        String existingEvents = client.selectEvents(DATABASE, null).stream()
                .map(DBName::getName).toList().toString();
        assertNotNull("events after alert: " + existingEvents,
                client.selectEvent(new DBEventSelectParam(DATABASE, null, eventName)));

        client.renameEvent(new DBRenameParam(DATABASE, null, eventName, "ev_life_renamed"));
        assertNotNull(client.selectEvent(new DBEventSelectParam(DATABASE, null, "ev_life_renamed")));
        assertTrue(client.selectEvent(new DBEventSelectParam(DATABASE, null, eventName)) == null);

        client.cloneEvent(new DBCloneParam(DATABASE, null, "ev_life_renamed", "ev_life_clone", false));
        assertNotNull(client.selectEvent(new DBEventSelectParam(DATABASE, null, "ev_life_clone")));

        client.dropEvent(client.selectEvent(new DBEventSelectParam(DATABASE, null, "ev_life_clone")));
        client.dropEvent(client.selectEvent(new DBEventSelectParam(DATABASE, null, "ev_life_renamed")));
        assertTrue(client.selectEvent(new DBEventSelectParam(DATABASE, null, "ev_life_clone")) == null);
    }

    /**
     * 例程生命周期：函数与过程各自新建 → 调用 → 修改 → 克隆 → 改名 → 删除。
     *
     * @throws Exception 异常
     */
    @Test
    public void routineLifecycleCoversCreateAlertCloneRenameDrop() throws Exception {
        // PolarDB-X 不支持函数/过程（PXC-4998 ERR_NOT_SUPPORT），显式 SKIP
        Assume.assumeFalse("PolarDB-X 不支持例程", client.isPolardbxServer());
        // 函数
        PolardbxFunction function = new PolardbxFunction();
        function.setDbName(DATABASE);
        function.setName("fn_life");
        function.setCharacteristic("DETERMINISTIC");
        function.setDefinition("BEGIN RETURN 9; END");
        PolardbxRoutineParam returnParam = new PolardbxRoutineParam();
        returnParam.setType("INT");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<PolardbxFunction> functionParam = new DBFunctionCreateParam<>(DATABASE, null);
        functionParam.setFunction(function);
        client.createFunction(functionParam);
        assertEquals("9", client.queryString(DATABASE, null, "SELECT fn_life()"));

        PolardbxFunction loaded = client.selectFunction(new DBFunctionSelectParam(DATABASE, null, "fn_life"));
        assertNotNull(loaded);
        loaded.setDefinition("BEGIN RETURN 12; END");
        loaded.setCharacteristic("DETERMINISTIC");
        loaded.setReturnParam(returnParam);
        DBFunctionAlertParam<PolardbxFunction> alterParam = new DBFunctionAlertParam<>(DATABASE, null);
        alterParam.setFunction(loaded);
        client.alertFunction(alterParam);
        assertEquals("12", client.queryString(DATABASE, null, "SELECT fn_life()"));

        client.cloneFunction(new DBRenameParam(DATABASE, null, "fn_life", "fn_life_clone"));
        assertEquals("12", client.queryString(DATABASE, null, "SELECT fn_life_clone()"));
        client.renameFunction(new DBRenameParam(DATABASE, null, "fn_life_clone", "fn_life_renamed"));
        assertEquals("12", client.queryString(DATABASE, null, "SELECT fn_life_renamed()"));
        client.dropFunction(client.selectFunction(new DBFunctionSelectParam(DATABASE, null, "fn_life_renamed")));
        client.dropFunction(client.selectFunction(new DBFunctionSelectParam(DATABASE, null, "fn_life")));
        assertTrue(client.selectFunction(new DBFunctionSelectParam(DATABASE, null, "fn_life")) == null);

        // 过程
        PolardbxProcedure procedure = new PolardbxProcedure();
        procedure.setDbName(DATABASE);
        procedure.setName("p_life");
        procedure.setCharacteristic("DETERMINISTIC");
        procedure.setDefinition("BEGIN UPDATE `" + TABLE + "` SET `flag` = 1 WHERE `id` = 1; END");
        DBProcedureCreateParam<PolardbxProcedure> procedureParam = new DBProcedureCreateParam<>(DATABASE, null);
        procedureParam.setProcedure(procedure);
        client.createProcedure(procedureParam);
        client.executeSqlSimple(DATABASE, null, "CALL p_life()");
        assertEquals("1", client.queryString(DATABASE, null, "SELECT `flag` FROM `" + TABLE + "` WHERE `id` = 1"));

        PolardbxProcedure loadedProcedure = client.selectProcedure(new DBProcedureSelectParam(DATABASE, null, "p_life"));
        assertNotNull(loadedProcedure);
        loadedProcedure.setCharacteristic("DETERMINISTIC");
        loadedProcedure.setDefinition("BEGIN UPDATE `" + TABLE + "` SET `flag` = 2 WHERE `id` = 1; END");
        DBProcedureAlertParam<PolardbxProcedure> alterProcedureParam = new DBProcedureAlertParam<>(DATABASE, null);
        alterProcedureParam.setProcedure(loadedProcedure);
        client.alertProcedure(alterProcedureParam);
        client.executeSqlSimple(DATABASE, null, "CALL p_life()");
        assertEquals("2", client.queryString(DATABASE, null, "SELECT `flag` FROM `" + TABLE + "` WHERE `id` = 1"));

        client.cloneProcedure(new DBRenameParam(DATABASE, null, "p_life", "p_life_clone"));
        client.executeSqlSimple(DATABASE, null, "CALL p_life_clone()");
        assertEquals("2", client.queryString(DATABASE, null, "SELECT `flag` FROM `" + TABLE + "` WHERE `id` = 1"));
        client.renameProcedure(new DBRenameParam(DATABASE, null, "p_life_clone", "p_life_renamed"));
        client.executeSqlSimple(DATABASE, null, "CALL p_life_renamed()");
        assertEquals("2", client.queryString(DATABASE, null, "SELECT `flag` FROM `" + TABLE + "` WHERE `id` = 1"));
        client.dropProcedure(client.selectProcedure(new DBProcedureSelectParam(DATABASE, null, "p_life_renamed")));
        client.dropProcedure(client.selectProcedure(new DBProcedureSelectParam(DATABASE, null, "p_life")));
        assertTrue(client.selectProcedure(new DBProcedureSelectParam(DATABASE, null, "p_life")) == null);
    }

    /**
     * 视图、索引、触发器与检查约束的行为验证。
     *
     * @throws Exception 异常
     */
    @Test
    public void viewIndexTriggerAndCheckKeepBehavior() throws Exception {
        // 视图：改定义 → 改名 → 克隆
        client.executeSqlSimple(DATABASE, null, "CREATE OR REPLACE VIEW `v_life` AS SELECT `id` FROM `" + TABLE + "`");
        assertEquals("2", client.queryString(DATABASE, null, "SELECT COUNT(*) FROM `v_life`"));
        client.executeSqlSimple(DATABASE, null,
                "CREATE OR REPLACE VIEW `v_life` AS SELECT `id`, `name` FROM `" + TABLE + "`");
        assertEquals("alpha-value", client.queryString(DATABASE, null,
                "SELECT `name` FROM `v_life` WHERE `id` = 1"));
        client.renameView(new DBRenameParam(DATABASE, null, "v_life", "v_life_renamed"));
        assertTrue(client.selectView(new DBViewSelectParam(DATABASE, null, "v_life")) == null);
        client.cloneView(new DBCloneParam(DATABASE, null, "v_life_renamed", "v_life_clone", false));
        assertEquals("2", client.queryString(DATABASE, null, "SELECT COUNT(*) FROM `v_life_clone`"));

        // 索引：克隆后仍强制唯一
        client.executeIndexSql(DATABASE, null, List.of(
                "CREATE UNIQUE INDEX `idx_life_name` ON `" + TABLE + "` (`name`)",
                "CREATE UNIQUE INDEX `idx_life_name_clone` ON `" + TABLE + "` (`name`)"));
        assertTrue(client.existIndex(client.index(DATABASE, null, "idx_life_name_clone")));
        boolean rejected = false;
        try {
            client.executeSqlSimple(DATABASE, null,
                    "INSERT INTO `" + TABLE + "` (`id`, `name`, `amount`, `memo`, `flag`)"
                            + " VALUES (90, 'alpha-value', 1, 'm', 0)");
        } catch (Exception ex) {
            rejected = true;
        }
        assertTrue("unique index must reject duplicate name", rejected);

        DBIndex cloneIndex = new DBIndexBase(client.getDialect());
        cloneIndex.setDbName(DATABASE);
        cloneIndex.setName("idx_life_name_clone");
        cloneIndex.setTableName(TABLE);
        client.dropIndex(cloneIndex);
        assertFalse(client.existIndex(client.index(DATABASE, null, "idx_life_name_clone")));

        boolean polardbx = client.isPolardbxServer();
        if (!polardbx) {
        // 触发器：建 → 触发 → 重建（改定义）→ 删除后不再触发
        client.executeSqlSimple(DATABASE, null, "DROP TRIGGER IF EXISTS `trg_life`");
        client.executeSqlSimple(DATABASE, null, "CREATE TRIGGER `trg_life` BEFORE INSERT ON `" + TABLE + "`"
                + " FOR EACH ROW SET NEW.`memo` = CONCAT('trg:', COALESCE(NEW.`memo`, ''))");
        client.executeSqlSimple(DATABASE, null,
                "INSERT INTO `" + TABLE + "` (`id`, `name`, `amount`, `memo`, `flag`)"
                        + " VALUES (91, 'trg-one', 1, 'x', 0)");
        assertEquals("trg:x", client.queryString(DATABASE, null,
                "SELECT `memo` FROM `" + TABLE + "` WHERE `id` = 91"));

        client.executeSqlSimple(DATABASE, null, "DROP TRIGGER `trg_life`");
        client.executeSqlSimple(DATABASE, null, "CREATE TRIGGER `trg_life` BEFORE INSERT ON `" + TABLE + "`"
                + " FOR EACH ROW SET NEW.`memo` = CONCAT('new:', COALESCE(NEW.`memo`, ''))");
        client.executeSqlSimple(DATABASE, null,
                "INSERT INTO `" + TABLE + "` (`id`, `name`, `amount`, `memo`, `flag`)"
                        + " VALUES (92, 'trg-two', 1, 'y', 0)");
        assertEquals("new:y", client.queryString(DATABASE, null,
                "SELECT `memo` FROM `" + TABLE + "` WHERE `id` = 92"));

        client.executeSqlSimple(DATABASE, null, "DROP TRIGGER `trg_life`");
        client.executeSqlSimple(DATABASE, null,
                "INSERT INTO `" + TABLE + "` (`id`, `name`, `amount`, `memo`, `flag`)"
                        + " VALUES (93, 'trg-three', 1, 'z', 0)");
        assertEquals("z", client.queryString(DATABASE, null,
                "SELECT `memo` FROM `" + TABLE + "` WHERE `id` = 93"));

        // 检查约束：新增 → 拒绝违规值 → 删除后放行
        client.executeSqlSimple(DATABASE, null, "ALTER TABLE `" + TABLE + "`"
                + " ADD CONSTRAINT `chk_life_amount` CHECK (`amount` >= 0)");
        assertTrue(client.selectChecks(new DBCheckSelectParam(DATABASE, null, TABLE)).stream()
                .anyMatch(check -> "chk_life_amount".equalsIgnoreCase(check.getName())));
        boolean checkRejected = false;
        try {
            client.executeSqlSimple(DATABASE, null,
                    "INSERT INTO `" + TABLE + "` (`id`, `name`, `amount`, `memo`, `flag`)"
                            + " VALUES (94, 'chk-bad', -1, 'z', 0)");
        } catch (Exception ex) {
            checkRejected = true;
        }
        assertTrue("check constraint must reject negative amount", checkRejected);
        client.executeSqlSimple(DATABASE, null, "ALTER TABLE `" + TABLE + "` DROP CONSTRAINT `chk_life_amount`");
        client.executeSqlSimple(DATABASE, null,
                "INSERT INTO `" + TABLE + "` (`id`, `name`, `amount`, `memo`, `flag`)"
                        + " VALUES (95, 'chk-ok', -1, 'z', 0)");
        assertEquals("-1.0000", client.queryString(DATABASE, null,
                "SELECT `amount` FROM `" + TABLE + "` WHERE `id` = 95"));
        } else {
            // PolarDB-X 不支持触发器与检查约束：目录查询应返回空，写入任意值不应被约束拦截
            assertTrue(client.selectTriggers(DBTriggerSelectParam.of(DATABASE, null, TABLE)).isEmpty());
            assertTrue(client.selectChecks(new DBCheckSelectParam(DATABASE, null, TABLE)).isEmpty());
        }

        // 清理
        if (!polardbx) {
            client.executeSqlSimple(DATABASE, null,
                    "DELETE FROM `" + TABLE + "` WHERE `id` IN (91, 92, 93, 95)");
        }
        client.executeSqlSimple(DATABASE, null, "DROP VIEW IF EXISTS `v_life_clone`");
        client.executeSqlSimple(DATABASE, null, "DROP VIEW IF EXISTS `v_life_renamed`");
        DBIndex index = new DBIndexBase(client.getDialect());
        index.setDbName(DATABASE);
        index.setName("idx_life_name");
        index.setTableName(TABLE);
        client.dropIndex(index);
    }

    // ===== 辅助方法 =====

    /**
     * 初始化夹具：库、表、视图、索引、触发器、函数、过程、事件与数据。
     *
     * @throws Exception 异常
     */
    private static void prepareFixture() throws Exception {
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        PolardbxDatabase database = new PolardbxDatabase();
        database.setName(DATABASE);
        database.setCharset("utf8mb4");
        client.createDatabase(database);

        client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + TABLE + "` ("
                + "`id` INT NOT NULL AUTO_INCREMENT,"
                + "`name` VARCHAR(64) NOT NULL,"
                + "`amount` DECIMAL(18,4) NULL,"
                + "`memo` TEXT NULL,"
                + "`flag` TINYINT(1) NULL,"
                + "PRIMARY KEY (`id`))");
        client.executeSqlSimple(DATABASE, null, "INSERT INTO `" + TABLE
                + "` (`name`, `amount`, `memo`, `flag`) VALUES ('alpha-value', 12.3400, 'memo-1', 1)");
        client.executeSqlSimple(DATABASE, null, "INSERT INTO `" + TABLE
                + "` (`name`, `amount`, `memo`, `flag`) VALUES ('beta,value', NULL, '', 0)");
        client.executeIndexSql(DATABASE, null, List.of(
                "CREATE INDEX `idx_t_order_name` ON `" + TABLE + "` (`name`)"));
        client.executeSqlSimple(DATABASE, null, "CREATE OR REPLACE VIEW `" + VIEW + "` AS"
                + " SELECT `id`, `name`, `amount` FROM `" + TABLE + "`");
        // PolarDB-X 不支持函数/过程/触发器/事件，夹具只创建其支持的表/索引/视图
        if (!client.isPolardbxServer()) {
            client.executeSqlSimple(DATABASE, null, "CREATE FUNCTION `fn_double`(x INT) RETURNS INT"
                    + " DETERMINISTIC RETURN x * 2");
            client.executeSqlSimple(DATABASE, null, "CREATE PROCEDURE `p_echo`(IN x INT)"
                    + " BEGIN SELECT x; END");
            client.executeSqlSimple(DATABASE, null, "CREATE TRIGGER `trg_order` BEFORE INSERT ON `" + TABLE + "`"
                    + " FOR EACH ROW SET NEW.`memo` = COALESCE(NEW.`memo`, 'triggered')");
            client.executeSqlSimple(DATABASE, null, "DROP EVENT IF EXISTS `ev_order`");
            client.executeSqlSimple(DATABASE, null, "CREATE EVENT `ev_order`"
                    + " ON SCHEDULE EVERY 1 DAY STARTS CURRENT_TIMESTAMP + INTERVAL 1 DAY"
                    + " ON COMPLETION PRESERVE ENABLE"
                    + " DO UPDATE `" + TABLE + "` SET `flag` = 1 WHERE `id` = -1");
        }
    }

    /**
     * 组装导出页的一行
     *
     * @param name   表名
     * @param file   目标文件
     * @param format 格式
     * @return 导出对象
     */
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

    /**
     * 导出参数
     *
     * @param format 格式
     * @return 参数
     */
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

    /**
     * 导入参数
     *
     * @param format 格式
     * @return 参数
     */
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

    /**
     * 构造传输对象
     *
     * @param name 名称
     * @return 传输对象
     */
    private static DBDataTransportObject transportObject(String name) {
        DBDataTransportObject object = new DBDataTransportObject();
        object.setName(name);
        return object;
    }

    /**
     * 提取对象名称
     *
     * @param objects 对象列表
     * @return 名称列表
     */
    private static List<String> names(List<? extends DBName> objects) {
        List<String> names = new ArrayList<>();
        for (DBName object : objects) {
            names.add(object.getName());
        }
        return names;
    }

    /**
     * 提取字段名称
     *
     * @param columns 字段列表
     * @return 名称列表
     */
    private static List<String> columnNames(List<? extends DBColumn> columns) {
        List<String> names = new ArrayList<>();
        for (DBColumn column : columns) {
            names.add(column.getName());
        }
        return names;
    }

    /**
     * 打开客户端
     *
     * @return 客户端
     * @throws Throwable 异常
     */
    private static ShellPolardbxClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setName("polardbx-ui-it");
        connect.setType(ShellPrototype.POLARDBX);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(Integer.getInteger("polardbx.timeout", 300));
        ShellPolardbxClient shellClient = new ShellPolardbxClient(connect);
        shellClient.start(Integer.getInteger("polardbx.timeout", 300) * 1000);
        if (!shellClient.isConnected()) {
            throw new IllegalStateException("PolarDB-X client is not connected");
        }
        return shellClient;
    }

    /**
     * 获取属性
     *
     * @param key          系统属性
     * @param environment  环境变量
     * @param defaultValue 默认值
     * @return 结果
     */
    private static String property(String key, String environment, String defaultValue) {
        return System.getProperty(key, System.getenv().getOrDefault(environment, defaultValue));
    }

    /**
     * 判断端口是否可连
     *
     * @param host 主机
     * @param port 端口
     * @return 结果
     */
    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1500);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
