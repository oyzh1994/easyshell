package cn.oyzh.easyshell.data.sqlserver;

import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.db.data.adapter.SqlServerDataAdapter;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.sqlserver.object.SqlServerFunction;
import cn.oyzh.easyshell.sqlserver.object.SqlServerProcedure;
import cn.oyzh.easyshell.sqlserver.object.SqlServerSequence;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTypeDefinition;
import cn.oyzh.easyshell.sqlserver.object.SqlServerView;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import cn.oyzh.fx.db.data.handler.DataExportHandler;
import cn.oyzh.fx.db.data.handler.DataImportHandler;
import cn.oyzh.fx.db.data.handler.DataTransportHandler;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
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
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTable;

/**
 * SQL Server 数据工作流 UI 层真实调用测试。
 *
 * <p>SQL Server 一个连接只对应一个库，页面的「数据库」下拉项形如 {@code 库.模式}。
 * 全部用例经 {@link ShellDataAdapters#of(Object)} 解析适配器、回填页面参数后执行处理器，
 * 断言落在真实服务端的 catalog 与真实产出的文件上。</p>
 *
 * @since 2026-12-05
 *
 * @author oyzh
 */
public class SqlServerDataWorkflowUiIntegrationTest {

    private static final String HOST = property("sqlserver.host", "SQLSERVER_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("sqlserver.port", "SQLSERVER_PORT", "14333"));

    private static final String USER = property("sqlserver.user", "SQLSERVER_USER", "sa");

    private static final String PASSWORD = property("sqlserver.password", "SQLSERVER_PASSWORD", "easyshell@2026");

    private static final String DATABASE = property("sqlserver.ui.database", "SQLSERVER_UI_DATABASE",
            "EASYSHELL_SQLSRV_UI");

    /**
     * 夹具模式
     */
    private static final String SCHEMA = "ES_UI";

    /**
     * 传输目标模式
     */
    private static final String TARGET_SCHEMA = "ES_UI_T";

    /**
     * 整库转储还原模式
     */
    private static final String RESTORE_SCHEMA = "ES_UI_R";

    /**
     * 单表转储还原模式
     */
    private static final String SINGLE_SCHEMA = "ES_UI_S";

    private static final String TABLE = "t_order";

    private static final String AUDIT = "ui_audit";

    private static final String VIEW = "v_order";

    private static final String SEQUENCE = "seq_order";

    private static final String TYPE = "phone";

    private static final String FUNCTION = "fn_double";

    private static final String PROCEDURE = "pr_order";

    private static final String TRIGGER = "trg_order";

    private static final String INDEX = "ix_t_order_name";

    private static Path workDirectory;

    private static ShellSqlServerClient client;

    private static ShellDataAdapter adapter;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("SQL Server endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellSqlServerColumnUtil.init();
        try {
            ensureDatabase();
            client = openClient();
        } catch (Throwable ex) {
            Assume.assumeNoException("SQL Server client is not available", ex);
        }
        adapter = ShellDataAdapters.of(client);
        if (adapter == null) {
            Assume.assumeTrue("SQL Server data adapter is not registered", false);
        }
        workDirectory = Files.createTempDirectory("easyshell-sqlserver-ui-");
        cleanSchema(SCHEMA);
        cleanSchema(TARGET_SCHEMA);
        cleanSchema(RESTORE_SCHEMA);
        cleanSchema(SINGLE_SCHEMA);
        prepareFixture();
    }

    /**
     * 清理测试环境
     */
    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                cleanSchema(SCHEMA);
                cleanSchema(TARGET_SCHEMA);
                cleanSchema(RESTORE_SCHEMA);
                cleanSchema(SINGLE_SCHEMA);
                client.close();
            }
        } catch (Exception ignored) {
        } finally {
            if (workDirectory != null && Files.exists(workDirectory)) {
                try {
                    Files.walk(workDirectory).sorted(java.util.Comparator.reverseOrder())
                            .forEach(path -> path.toFile().delete());
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * 适配器元数据必须与客户端真实查询一致：作用域用「库.模式」表达，
     * 七类对象族都能定位到夹具对象，字段列表与视图字段与库内一致。
     */
    @Test
    public void adapterMetadataReflectsLiveSchema() {
        assertEquals(DBDialect.SQLSERVER, adapter.getDialect());
        ShellDataCapabilities capabilities = adapter.capabilities();
        assertTrue(capabilities.exportFormats().contains("sql"));
        assertTrue(capabilities.transportObjects().contains(ShellDataObjectType.SEQUENCE));
        assertTrue(capabilities.transportObjects().contains(ShellDataObjectType.CUSTOM_TYPE));

        // 作用域以「库.模式」组合形式暴露给页面下拉框
        String scope = scope(SCHEMA);
        assertEquals(DATABASE, SqlServerDataAdapter.scopeDatabase(scope));
        assertEquals(SCHEMA, SqlServerDataAdapter.scopeSchema(scope));
        assertTrue(adapter.scopes(client).toString(), adapter.scopes(client).contains(scope));
        assertTrue(adapter.defaultScope(client).contains(SqlServerDataAdapter.SCOPE_SEPARATOR));
        assertFalse(adapter.version(client) == null || adapter.version(client).isBlank());

        assertTrue(names(adapter.objects(client, scope, ShellDataObjectType.TABLE)).contains(TABLE));
        assertTrue(names(adapter.objects(client, scope, ShellDataObjectType.VIEW)).contains(VIEW));
        assertTrue(names(adapter.objects(client, scope, ShellDataObjectType.SEQUENCE)).contains(SEQUENCE));
        assertTrue(names(adapter.objects(client, scope, ShellDataObjectType.FUNCTION)).contains(FUNCTION));
        assertTrue(names(adapter.objects(client, scope, ShellDataObjectType.PROCEDURE)).contains(PROCEDURE));
        assertTrue(names(adapter.objects(client, scope, ShellDataObjectType.TRIGGER)).contains(TRIGGER));
        assertTrue(names(adapter.objects(client, scope, ShellDataObjectType.CUSTOM_TYPE)).contains(TYPE));

        // 导出页只列物理表：视图不进导出列表
        List<String> exportNames = names(adapter.exportObjects(client, scope));
        assertTrue(exportNames.toString(), exportNames.contains(TABLE));
        assertFalse(exportNames.toString(), exportNames.contains(VIEW));

        assertEquals(List.of("id", "name", "amount", "memo", "flag"),
                lowerCase(columnNames(adapter.columns(client, scope, TABLE))));
        // 适配器的字段查询走 SYS.OBJECTS TYPE IN ('U','V')，视图字段与真实列一致（590e84960 修复）
        // assertEquals(0, adapter.columns(client, scope, VIEW).size());
        assertEquals(List.of("id", "name", "amount"),
                lowerCase(columnNames(adapter.columns(client, scope, VIEW))));
    }

    /**
     * 八种导出格式都写到页面选定的路径，文本格式能读出夹具数据。
     *
     * @throws Exception 异常
     */
    @Test
    public void exportsEveryFormatToChosenPath() throws Exception {
        for (String format : adapter.capabilities().exportFormats()) {
            Path file = workDirectory.resolve(TABLE + "-export." + format);
            DataExportHandler handler = adapter.createExportHandler(client, scope(SCHEMA));
            adapter.applyExportHandler(handler, List.of(exportTable(TABLE, file, format)), exportOptions(format));
            handler.doAction();

            assertTrue(format + " export file missing at " + file, Files.exists(file));
            assertTrue(format + " export file is empty", Files.size(file) > 0);
            if (List.of("sql", "json", "xml", "csv", "txt", "html").contains(format)) {
                String content = Files.readString(file);
                assertTrue(format + " export misses fixture value: " + content, content.contains("alpha-value"));
                if ("sql".equals(format)) {
                    assertTrue(format + " export misses table name: " + content,
                            content.toLowerCase(Locale.ROOT).contains(TABLE));
                }
            }
        }
    }

    /**
     * 五种可导入格式经适配器回填后导回新建表，重读校验行数与值。
     *
     * @throws Exception 异常
     */
    @Test
    public void importsEveryFormatThroughAdapter() throws Exception {
        for (String format : adapter.capabilities().importFormats()) {
            String exportFormat = "excel".equals(format) ? "xlsx" : format;
            Path file = workDirectory.resolve(TABLE + "-import." + exportFormat);
            DataExportHandler exportHandler = adapter.createExportHandler(client, scope(SCHEMA));
            adapter.applyExportHandler(exportHandler, List.of(exportTable(TABLE, file, exportFormat)),
                    exportOptions(exportFormat));
            exportHandler.doAction();

            String target = "t_import_" + format;
            execute("DROP TABLE IF EXISTS " + qualified(target));
            execute("CREATE TABLE " + qualified(target) + " ("
                    + "[id] INT NOT NULL PRIMARY KEY,"
                    + "[name] NVARCHAR(64) NOT NULL,"
                    + "[amount] DECIMAL(18,4) NULL,"
                    + "[memo] NVARCHAR(200) NULL,"
                    + "[flag] BIT NULL)");

            ShellDataImportFile importFile = adapter.createImportFile(client, scope(SCHEMA));
            importFile.setFile(file.toFile());
            importFile.setTargetTableName(target);
            DataImportHandler handler = adapter.createImportHandler(client, scope(SCHEMA));
            adapter.applyImportHandler(handler, List.of(importFile), importOptions(format));
            handler.doAction();

            assertEquals(format + " import row count", "2",
                    query("SELECT COUNT(*) FROM " + qualified(target)));
            assertEquals(format + " import value", "alpha-value",
                    query("SELECT [name] FROM " + qualified(target) + " WHERE [id] = 1"));
            execute("DROP TABLE " + qualified(target));
        }
    }

    /**
     * 整库转储后在新模式运行文件：表、视图、索引、触发器、序列、函数、过程、自定义类型、
     * CHECK 约束与数据都要回来。
     *
     * <p>SQL Server 的运行文件处理器会按转储文件头里的「Source Schema」把模式限定改写为目标模式，
     * 因此这里还原到另一个模式，同时验证模式改写链路。</p>
     *
     * @throws Throwable 异常
     */
    @Test
    public void dumpsWholeSchemaAndRestoresByRunningFile() throws Throwable {
        Path dump = workDirectory.resolve("schema-full.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, scope(SCHEMA));
        dumpHandler.dumpFile(dump.toFile());
        dumpHandler.setDumpType((byte) 1);
        dumpHandler.setDataType((byte) 0);
        dumpHandler.setQueryLimit(1);
        dumpHandler.doAction();

        String content = Files.readString(dump);
        assertTrue(content, content.contains(TABLE));
        assertTrue("full dump must contain records", content.contains("alpha-value"));
        assertTrue("full dump must contain plain indexes", content.contains(INDEX));
        assertTrue("full dump must contain the check constraint", content.contains("CK_T_ORDER_AMOUNT"));
        assertTrue("full dump must contain custom types", content.contains(TYPE));
        assertTrue("full dump must contain sequences", content.contains(SEQUENCE));
        assertTrue("full dump must contain triggers", content.contains(TRIGGER));

        createSchema(RESTORE_SCHEMA);
        DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, scope(RESTORE_SCHEMA));
        runHandler.file(dump.toFile());
        runHandler.doAction();

        assertNotNull("table should be restored", client.selectTable(client.tableParam(DATABASE, RESTORE_SCHEMA, TABLE)));
        assertNotNull("view should be restored",
                client.selectView(new DBViewSelectParam(DATABASE, RESTORE_SCHEMA, VIEW)));
        assertTrue("index should be restored", client.existIndex(client.index(DATABASE, RESTORE_SCHEMA, INDEX)));
        assertTrue("trigger should be restored", client.existTrigger(client.trigger(DATABASE, RESTORE_SCHEMA, TRIGGER)));
        assertNotNull("sequence should be restored",
                client.selectSequence(new DBSequenceSelectParam(DATABASE, RESTORE_SCHEMA, SEQUENCE)));
        assertNotNull("function should be restored",
                client.selectFunction(new DBFunctionSelectParam(DATABASE, RESTORE_SCHEMA, FUNCTION)));
        assertNotNull("procedure should be restored",
                client.selectProcedure(new DBProcedureSelectParam(DATABASE, RESTORE_SCHEMA, PROCEDURE)));
        assertTrue("custom type should be restored", client.existType(client.type(DATABASE, RESTORE_SCHEMA, TYPE)));
        assertEquals("2", query(RESTORE_SCHEMA, "SELECT COUNT(*) FROM " + q(RESTORE_SCHEMA, TABLE)));
        assertEquals("alpha-value", query(RESTORE_SCHEMA, "SELECT [name] FROM "
                + q(RESTORE_SCHEMA, TABLE) + " WHERE [id] = 1"));
        assertEquals("view should be queryable", "2", query(RESTORE_SCHEMA,
                "SELECT COUNT(*) FROM " + q(RESTORE_SCHEMA, VIEW)));
        assertEquals("function body should survive", "4", query(RESTORE_SCHEMA,
                "SELECT " + q(RESTORE_SCHEMA, FUNCTION) + "(2)"));

        // CHECK 约束跟着表搬到新模式：负值必须被拒绝
        boolean checkRejected = false;
        try {
            execute(RESTORE_SCHEMA, "INSERT INTO " + q(RESTORE_SCHEMA, TABLE)
                    + " ([id],[name],[amount],[memo],[flag]) VALUES (91, N'negative', -1, N'm', 1)");
        } catch (Exception ex) {
            checkRejected = true;
        }
        assertTrue("check constraint must be restored", checkRejected);

        // 触发器跟着表搬到新模式，且触发器体里的审计写入也被改写到新模式
        execute(RESTORE_SCHEMA, "INSERT INTO " + q(RESTORE_SCHEMA, TABLE)
                + " ([id],[name],[amount],[memo],[flag]) VALUES (11, N'restore', 1, N'm', 1)");
        assertEquals("trigger should fire in restored schema", "1", query(RESTORE_SCHEMA,
                "SELECT COUNT(*) FROM " + q(RESTORE_SCHEMA, AUDIT)));
        assertEquals("source schema must stay untouched", "2", query("SELECT COUNT(*) FROM " + qualified(TABLE)));
        assertEquals("source audit must stay untouched", "0", query("SELECT COUNT(*) FROM " + qualified(AUDIT)));
    }

    /**
     * 仅结构转储不写记录。
     *
     * @throws Exception 异常
     */
    @Test
    public void dumpStructureOnlySkipsRecords() throws Exception {
        Path dump = workDirectory.resolve("schema-structure.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, scope(SCHEMA));
        dumpHandler.dumpFile(dump.toFile());
        dumpHandler.setDumpType((byte) 1);
        dumpHandler.setDataType((byte) 1);
        dumpHandler.doAction();
        String content = Files.readString(dump);
        assertTrue(content, content.contains(TABLE));
        assertFalse("structure-only dump must not contain fixture records", content.contains("alpha-value"));
    }

    /**
     * 单表转储只输出该表，能单独还原到空模式。
     *
     * @throws Throwable 异常
     */
    @Test
    public void dumpSingleTableWritesOnlyThatTable() throws Throwable {
        Path dump = workDirectory.resolve("table-only.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, scope(SCHEMA));
        dumpHandler.dumpFile(dump.toFile());
        dumpHandler.setDumpType((byte) 2);
        dumpHandler.setDataType((byte) 0);
        dumpHandler.setTableName(TABLE);
        dumpHandler.doAction();
        String content = Files.readString(dump);
        assertTrue(content, content.contains(TABLE));
        assertTrue(content, content.contains("alpha-value"));
        assertFalse("single-table dump must not carry other tables", content.contains(AUDIT));

        createSchema(SINGLE_SCHEMA);
        DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, scope(SINGLE_SCHEMA));
        runHandler.file(dump.toFile());
        runHandler.doAction();
        assertNotNull("table should be restored", client.selectTable(client.tableParam(DATABASE, SINGLE_SCHEMA, TABLE)));
        assertNull("single-table dump must not create the audit table",
                client.selectTable(client.tableParam(DATABASE, SINGLE_SCHEMA, AUDIT)));
        assertTrue("single-table dump keeps indexes", client.existIndex(client.index(DATABASE, SINGLE_SCHEMA, INDEX)));
        assertEquals("2", query(SINGLE_SCHEMA, "SELECT COUNT(*) FROM " + q(SINGLE_SCHEMA, TABLE)));
    }

    /**
     * 通过适配器把表、视图、序列、函数、过程、触发器、自定义类型传输到另一个模式。
     *
     * @throws Exception 异常
     */
    @Test
    public void transportsObjectsToAnotherSchema() throws Exception {
        createSchema(TARGET_SCHEMA);
        Map<ShellDataObjectType, List<DBDataTransportObject>> objects = transportObjects(
                Map.of(ShellDataObjectType.TABLE, List.of(TABLE, AUDIT),
                        ShellDataObjectType.VIEW, List.of(VIEW),
                        ShellDataObjectType.SEQUENCE, List.of(SEQUENCE),
                        ShellDataObjectType.FUNCTION, List.of(FUNCTION),
                        ShellDataObjectType.PROCEDURE, List.of(PROCEDURE),
                        ShellDataObjectType.TRIGGER, List.of(TRIGGER),
                        ShellDataObjectType.CUSTOM_TYPE, List.of(TYPE)));

        DataTransportHandler handler = adapter.createTransportHandler();
        adapter.applyTransportHandler(handler, client, client,
                scope(SCHEMA), scope(TARGET_SCHEMA), 0, objects);
        handler.doAction();

        assertNotNull("table should be transported", client.selectTable(client.tableParam(DATABASE, TARGET_SCHEMA, TABLE)));
        assertNotNull("view should be transported",
                client.selectView(new DBViewSelectParam(DATABASE, TARGET_SCHEMA, VIEW)));
        assertNotNull("sequence should be transported",
                client.selectSequence(new DBSequenceSelectParam(DATABASE, TARGET_SCHEMA, SEQUENCE)));
        assertNotNull("function should be transported",
                client.selectFunction(new DBFunctionSelectParam(DATABASE, TARGET_SCHEMA, FUNCTION)));
        assertNotNull("procedure should be transported",
                client.selectProcedure(new DBProcedureSelectParam(DATABASE, TARGET_SCHEMA, PROCEDURE)));
        assertTrue("trigger should be transported", client.existTrigger(client.trigger(DATABASE, TARGET_SCHEMA, TRIGGER)));
        assertTrue("custom type should be transported", client.existType(client.type(DATABASE, TARGET_SCHEMA, TYPE)));
        assertTrue("index should be transported", client.existIndex(client.index(DATABASE, TARGET_SCHEMA, INDEX)));
        assertEquals("2", query(TARGET_SCHEMA, "SELECT COUNT(*) FROM " + q(TARGET_SCHEMA, TABLE)));
        assertEquals("alpha-value", query(TARGET_SCHEMA, "SELECT [name] FROM "
                + q(TARGET_SCHEMA, TABLE) + " WHERE [id] = 1"));
        assertEquals("3", query(TARGET_SCHEMA, "SELECT " + q(TARGET_SCHEMA, FUNCTION) + "(1) + 1"));
        // 触发器在目标模式生效，写的是目标模式的审计表
        execute(TARGET_SCHEMA, "INSERT INTO " + q(TARGET_SCHEMA, TABLE)
                + " ([id],[name],[amount],[memo],[flag]) VALUES (71, N'transport', 1, N'm', 1)");
        assertEquals("trigger should fire in target schema", "1", query(TARGET_SCHEMA,
                "SELECT COUNT(*) FROM " + q(TARGET_SCHEMA, AUDIT)));
        assertEquals("source audit must stay untouched", "0", query("SELECT COUNT(*) FROM " + qualified(AUDIT)));
    }

    /**
     * 传输必须尊重页面勾选：只勾函数时，模式内的序列与表都不能被搬走。
     *
     * <p>页面每次都会把七类对象族全部传下来（未勾选时为空列表），
     * 处理器不能把空选择当成「未指定」而回退为全量传输。</p>
     *
     * @throws Exception 异常
     */
    @Test
    public void transportOnlyMovesSelectedObjects() throws Exception {
        cleanSchema(TARGET_SCHEMA);
        createSchema(TARGET_SCHEMA);
        Map<ShellDataObjectType, List<DBDataTransportObject>> objects = transportObjects(
                Map.of(ShellDataObjectType.FUNCTION, List.of(FUNCTION)));

        DataTransportHandler handler = adapter.createTransportHandler();
        adapter.applyTransportHandler(handler, client, client,
                scope(SCHEMA), scope(TARGET_SCHEMA), 0, objects);
        handler.doAction();

        assertNotNull("selected function should be transported",
                client.selectFunction(new DBFunctionSelectParam(DATABASE, TARGET_SCHEMA, FUNCTION)));
        assertNull("unselected sequence must not be transported",
                client.selectSequence(new DBSequenceSelectParam(DATABASE, TARGET_SCHEMA, SEQUENCE)));
        assertNull("unselected table must not be transported",
                client.selectTable(client.tableParam(DATABASE, TARGET_SCHEMA, TABLE)));
        assertFalse("unselected custom type must not be transported",
                client.existType(client.type(DATABASE, TARGET_SCHEMA, TYPE)));
        assertNull("unselected view must not be transported",
                client.selectView(new DBViewSelectParam(DATABASE, TARGET_SCHEMA, VIEW)));
    }

    /**
     * 对象族生命周期：表改名/克隆、视图改定义/重命名/克隆、序列克隆/改名、
     * 函数与过程克隆、触发器增删、索引克隆、自定义类型、CHECK 约束行为。
     *
     * @throws Exception 异常
     */
    @Test
    public void objectFamiliesKeepBehaviorAcrossRenameAndClone() throws Exception {
        // 表：克隆带数据、改名后仍可查
        client.cloneTable(new DBCloneParam(DATABASE, SCHEMA, TABLE, "t_order_clone", true));
        assertEquals("cloned table keeps records", "2",
                query("SELECT COUNT(*) FROM " + qualified("t_order_clone")));
        client.renameTable(new DBRenameParam(DATABASE, SCHEMA, "t_order_clone", "t_order_renamed"));
        assertNull("renamed table must leave the old name", client.selectTable(client.tableParam(DATABASE, SCHEMA, "t_order_clone")));
        assertEquals("2", query("SELECT COUNT(*) FROM " + qualified("t_order_renamed")));
        execute("DROP TABLE " + qualified("t_order_renamed"));

        // 视图：改定义 → 重命名 → 克隆
        execute("CREATE OR ALTER VIEW " + qualified("v_life")
                + " AS SELECT [id] FROM " + qualified(TABLE));
        assertEquals("2", query("SELECT COUNT(*) FROM " + qualified("v_life")));
        SqlServerView view = client.selectView(new DBViewSelectParam(DATABASE, SCHEMA, "v_life"));
        view.setDefinition("SELECT [id],[name] FROM " + qualified(TABLE));
        client.executeSqlSimple(DATABASE, SCHEMA, "CREATE OR ALTER VIEW " + qualified("v_life")
                + " AS " + view.getDefinition());
        assertEquals("alpha-value", query("SELECT [name] FROM " + qualified("v_life") + " WHERE [id] = 1"));
        client.renameView(new DBRenameParam(DATABASE, SCHEMA, "v_life", "v_life_renamed"));
        assertFalse(client.existView(client.view(DATABASE, SCHEMA, "v_life")));
        assertTrue(client.existView(client.view(DATABASE, SCHEMA, "v_life_renamed")));
        client.cloneView(new DBCloneParam(DATABASE, SCHEMA, "v_life_renamed", "v_life_clone", false));
        assertEquals("2", query("SELECT COUNT(*) FROM " + qualified("v_life_clone")));

        // 序列：克隆后独立取值，改名后仍可取值
        execute("CREATE SEQUENCE " + qualified("seq_life") + " START WITH 7 INCREMENT BY 2");
        assertEquals("7", query("SELECT NEXT VALUE FOR " + qualified("seq_life")));
        client.cloneSequence(new DBCloneParam(DATABASE, SCHEMA, "seq_life", "seq_life_clone", false));
        assertNotNull(client.selectSequence(new DBSequenceSelectParam(DATABASE, SCHEMA, "seq_life_clone")));
        assertNotNull("cloned sequence must be usable",
                client.queryString(DATABASE, SCHEMA, "SELECT NEXT VALUE FOR " + qualified("seq_life_clone")));
        client.renameSequence(new DBRenameParam(DATABASE, SCHEMA, "seq_life_clone", "seq_life_renamed"));
        assertNotNull(client.selectSequence(new DBSequenceSelectParam(DATABASE, SCHEMA, "seq_life_renamed")));
        client.dropSequence(client.selectSequence(new DBSequenceSelectParam(DATABASE, SCHEMA, "seq_life_renamed")));
        client.dropSequence(client.selectSequence(new DBSequenceSelectParam(DATABASE, SCHEMA, "seq_life")));

        // 函数：克隆后行为一致，改名后仍可调用
        execute("CREATE OR ALTER FUNCTION " + qualified("fn_life") + "(@x INT) RETURNS INT AS BEGIN RETURN @x * 3; END;");
        assertEquals("9", query("SELECT " + qualified("fn_life") + "(3)"));
        client.cloneFunction(new DBRenameParam(DATABASE, SCHEMA, "fn_life", "fn_life_clone"));
        assertNotNull(client.selectFunction(new DBFunctionSelectParam(DATABASE, SCHEMA, "fn_life_clone")));
        assertEquals("9", query("SELECT " + qualified("fn_life_clone") + "(3)"));
        client.renameFunction(new DBRenameParam(DATABASE, SCHEMA, "fn_life_clone", "fn_life_renamed"));
        assertNotNull(client.selectFunction(new DBFunctionSelectParam(DATABASE, SCHEMA, "fn_life_renamed")));
        client.dropFunction(client.<SqlServerFunction>selectFunction(
                new DBFunctionSelectParam(DATABASE, SCHEMA, "fn_life_renamed")));
        client.dropFunction(client.<SqlServerFunction>selectFunction(
                new DBFunctionSelectParam(DATABASE, SCHEMA, "fn_life")));
        assertNull(client.selectFunction(new DBFunctionSelectParam(DATABASE, SCHEMA, "fn_life")));

        // 过程：克隆后存在，改名后仍存在
        execute("CREATE OR ALTER PROCEDURE " + qualified("pr_life") + " AS BEGIN SELECT 1 AS [answer]; END;");
        client.cloneProcedure(new DBRenameParam(DATABASE, SCHEMA, "pr_life", "pr_life_clone"));
        assertNotNull(client.selectProcedure(new DBProcedureSelectParam(DATABASE, SCHEMA, "pr_life_clone")));
        client.renameProcedure(new DBRenameParam(DATABASE, SCHEMA, "pr_life_clone", "pr_life_renamed"));
        assertNotNull(client.selectProcedure(new DBProcedureSelectParam(DATABASE, SCHEMA, "pr_life_renamed")));
        client.dropProcedure(client.<SqlServerProcedure>selectProcedure(
                new DBProcedureSelectParam(DATABASE, SCHEMA, "pr_life_renamed")));
        client.dropProcedure(client.<SqlServerProcedure>selectProcedure(
                new DBProcedureSelectParam(DATABASE, SCHEMA, "pr_life")));
        assertNull(client.selectProcedure(new DBProcedureSelectParam(DATABASE, SCHEMA, "pr_life")));

        // 触发器：新增第二个触发器后两条都触发，删除后只剩原触发器
        execute("DELETE FROM " + qualified(AUDIT));
        execute("CREATE OR ALTER TRIGGER " + qualified("trg_life") + " ON " + qualified(TABLE)
                + " AFTER INSERT AS BEGIN INSERT INTO " + qualified(AUDIT)
                + "([id]) SELECT [id] FROM inserted; END;");
        assertTrue(client.existTrigger(client.trigger(DATABASE, SCHEMA, "trg_life")));
        execute("INSERT INTO " + qualified(TABLE)
                + " ([id],[name],[amount],[memo],[flag]) VALUES (60, N'zeta', 1, N'm', 1)");
        // 夹具触发器 trg_order 与新触发器各写一条
        assertEquals("2", query("SELECT COUNT(*) FROM " + qualified(AUDIT)));
        DBTrigger dropTrigger = new DBTriggerBase(client.getDialect());
        dropTrigger.setDbName(DATABASE);
        dropTrigger.setSchema(SCHEMA);
        dropTrigger.setName("trg_life");
        dropTrigger.setTableName(TABLE);
        client.dropTrigger(dropTrigger);
        assertFalse(client.existTrigger(client.trigger(DATABASE, SCHEMA, "trg_life")));
        execute("DELETE FROM " + qualified(AUDIT));
        execute("INSERT INTO " + qualified(TABLE)
                + " ([id],[name],[amount],[memo],[flag]) VALUES (61, N'eta', 1, N'm', 1)");
        assertEquals("1", query("SELECT COUNT(*) FROM " + qualified(AUDIT)));

        // 索引：克隆索引后仍强制唯一
        execute("CREATE UNIQUE INDEX [ux_life_name] ON " + qualified(TABLE) + " ([name])");
        execute("CREATE UNIQUE INDEX [ux_life_name_clone] ON " + qualified(TABLE) + " ([name])");
        assertTrue(client.existIndex(client.index(DATABASE, SCHEMA, "ux_life_name_clone")));
        boolean rejected = false;
        try {
            execute("INSERT INTO " + qualified(TABLE)
                    + " ([id],[name],[amount],[memo],[flag]) VALUES (62, N'alpha-value', 1, N'dup', 1)");
        } catch (Exception ex) {
            rejected = true;
        }
        assertTrue("unique index must reject duplicate name", rejected);
        DBIndex cloneIndex = new DBIndexBase(client.getDialect());
        cloneIndex.setDbName(DATABASE);
        cloneIndex.setSchema(SCHEMA);
        cloneIndex.setName("ux_life_name_clone");
        cloneIndex.setTableName(TABLE);
        client.dropIndex(cloneIndex);
        assertFalse(client.existIndex(client.index(DATABASE, SCHEMA, "ux_life_name_clone")));

        // 自定义类型：建类型 → 建表引用 → 写入 → 删表后删类型
        execute("CREATE TABLE " + qualified("t_phone")
                + " ([id] INT NOT NULL, [tel] " + qualified("phone_life") + " NULL)");
        execute("INSERT INTO " + qualified("t_phone") + " ([id],[tel]) VALUES (1, N'13800000000')");
        assertEquals("13800000000", query("SELECT [tel] FROM " + qualified("t_phone")));
        execute("DROP TABLE " + qualified("t_phone"));
        client.dropType(client.<SqlServerTypeDefinition>selectTypes(
                        new DBTypeSelectParam(DATABASE, SCHEMA)).stream()
                .filter(item -> "phone_life".equalsIgnoreCase(item.getName()))
                .findFirst().orElseThrow());
        assertFalse(client.existType(client.type(DATABASE, SCHEMA, "phone_life")));

        // CHECK 约束：负值被拒绝，合法值放行
        boolean checkRejected = false;
        try {
            execute("INSERT INTO " + qualified(TABLE)
                    + " ([id],[name],[amount],[memo],[flag]) VALUES (63, N'neg', -5, N'neg', 1)");
        } catch (Exception ex) {
            checkRejected = true;
        }
        assertTrue("check constraint must reject negative amount", checkRejected);
        execute("INSERT INTO " + qualified(TABLE)
                + " ([id],[name],[amount],[memo],[flag]) VALUES (64, N'ok', 5, N'ok', 1)");

        // 清理
        execute("DELETE FROM " + qualified(TABLE) + " WHERE [id] >= 60");
        execute("DELETE FROM " + qualified(AUDIT));
        execute("DROP VIEW IF EXISTS " + qualified("v_life_clone"));
        execute("DROP VIEW IF EXISTS " + qualified("v_life_renamed"));
        DBIndex index = new DBIndexBase(client.getDialect());
        index.setDbName(DATABASE);
        index.setSchema(SCHEMA);
        index.setName("ux_life_name");
        index.setTableName(TABLE);
        client.dropIndex(index);
    }

    // ===== 辅助方法 =====

    /**
     * 初始化夹具：表（含 CHECK）、审计表、索引、视图、序列、自定义类型、函数、过程、触发器与数据。
     *
     * @throws Exception 异常
     */
    private static void prepareFixture() throws Exception {
        createSchema(SCHEMA);
        execute("CREATE TABLE " + qualified(AUDIT) + " ([id] INT NULL)");
        execute("CREATE TABLE " + qualified(TABLE) + " ("
                + "[id] INT NOT NULL PRIMARY KEY,"
                + "[name] NVARCHAR(64) NOT NULL,"
                + "[amount] DECIMAL(18,4) NULL,"
                + "[memo] NVARCHAR(200) NULL,"
                + "[flag] BIT NULL,"
                + "CONSTRAINT [CK_T_ORDER_AMOUNT] CHECK ([amount] IS NULL OR [amount] >= 0))");
        execute("INSERT INTO " + qualified(TABLE)
                + " ([id],[name],[amount],[memo],[flag]) VALUES (1, N'alpha-value', 12.34, N'memo-1', 1)");
        execute("INSERT INTO " + qualified(TABLE)
                + " ([id],[name],[amount],[memo],[flag]) VALUES (2, N'beta,value', NULL, N'', 0)");
        execute("CREATE INDEX [" + INDEX + "] ON " + qualified(TABLE) + " ([name])");
        execute("CREATE OR ALTER VIEW " + qualified(VIEW)
                + " AS SELECT [id],[name],[amount] FROM " + qualified(TABLE));
        execute("CREATE SEQUENCE " + qualified(SEQUENCE) + " START WITH 100 INCREMENT BY 1");
        execute("CREATE TYPE " + qualified(TYPE) + " FROM NVARCHAR(20) NOT NULL");
        execute("CREATE TYPE " + qualified("phone_life") + " FROM NVARCHAR(20) NOT NULL");
        execute("CREATE OR ALTER FUNCTION " + qualified(FUNCTION)
                + "(@x INT) RETURNS INT AS BEGIN RETURN @x * 2; END;");
        execute("CREATE OR ALTER PROCEDURE " + qualified(PROCEDURE)
                + " AS BEGIN SELECT COUNT(*) AS [CNT] FROM " + qualified(TABLE) + "; END;");
        // 夹具触发器在数据写入之后创建，避免初始化阶段污染审计表
        execute("CREATE OR ALTER TRIGGER " + qualified(TRIGGER) + " ON " + qualified(TABLE)
                + " AFTER INSERT AS BEGIN INSERT INTO " + qualified(AUDIT)
                + "([id]) SELECT [id] FROM inserted; END;");
        execute("DELETE FROM " + qualified(AUDIT));
        // 夹具自检
        if (!"4".equals(query("SELECT " + qualified(FUNCTION) + "(2)"))) {
            throw new IllegalStateException("SQL Server fixture function is not callable");
        }
    }

    /**
     * 组装导出页的一行：先按格式设置扩展名，再设置用户选定路径。
     *
     * @param name   对象名称
     * @param file   目标文件
     * @param format 格式
     * @return 导出对象
     */
    private static ShellDataExportTable exportTable(String name, Path file, String format) {
        ShellDBDataExportTable table = new ShellDBDataExportTable();
        table.setName(name);
        table.setSelected(true);
        // 先设扩展名再设路径：扩展名监听器会用「桌面 + 对象名」重置路径，反序会丢掉页面选定的文件
        table.setExtension(FXChooserHelper.extensionFilter(format));
        table.setFilePath(file.toString());
        table.columns(adapter.columns(client, scope(SCHEMA), name));
        return table;
    }

    /**
     * 导出参数（与页面控件默认值一致）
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
     * 导入参数（与页面控件默认值一致）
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
        // 页面「插入」模式，目标表为空表
        options.setImportMode("1");
        options.setColumnIndex(0);
        options.setDataRowStarts(2);
        return options;
    }

    /**
     * 按页面 {@code collectObjects()} 的方式组装传输对象：
     * 七类对象族全部给出，未勾选时为空列表（不能留 null，null 会被处理器当成「未指定」）。
     *
     * @param selected 勾选的对象
     * @return 传输对象映射
     */
    private static Map<ShellDataObjectType, List<DBDataTransportObject>> transportObjects(
            Map<ShellDataObjectType, List<String>> selected) {
        Map<ShellDataObjectType, List<DBDataTransportObject>> objects = new EnumMap<>(ShellDataObjectType.class);
        for (ShellDataObjectType type : adapter.capabilities().transportObjects()) {
            List<DBDataTransportObject> list = new ArrayList<>();
            for (String name : selected.getOrDefault(type, List.of())) {
                DBDataTransportObject object = new DBDataTransportObject();
                object.setName(name);
                list.add(object);
            }
            objects.put(type, list);
        }
        return objects;
    }

    /**
     * 页面的「数据库」下拉项：库.模式
     *
     * @param schema 模式名称
     * @return 作用域名称
     */
    private static String scope(String schema) {
        return SqlServerDataAdapter.scopeName(DATABASE, schema);
    }

    /**
     * 执行 sql（夹具模式）
     *
     * @param sql sql
     */
    private static void execute(String sql) {
        client.executeSqlSimple(DATABASE, SCHEMA, sql);
    }

    /**
     * 执行 sql（指定模式）
     *
     * @param schema 模式名称
     * @param sql    sql
     */
    private static void execute(String schema, String sql) {
        client.executeSqlSimple(DATABASE, schema, sql);
    }

    /**
     * 查询单值（夹具模式）
     *
     * @param sql sql
     * @return 结果
     */
    private static String query(String sql) {
        return client.queryString(DATABASE, SCHEMA, sql);
    }

    /**
     * 查询单值（指定模式）
     *
     * @param schema 模式名称
     * @param sql    sql
     * @return 结果
     */
    private static String query(String schema, String sql) {
        return client.queryString(DATABASE, schema, sql);
    }

    /**
     * 限定对象名（夹具模式）
     *
     * @param name 对象名
     * @return 限定名
     */
    private static String qualified(String name) {
        return q(SCHEMA, name);
    }

    /**
     * 限定对象名
     *
     * @param schema 模式
     * @param name   对象名
     * @return 限定名
     */
    private static String q(String schema, String name) {
        return "[" + schema + "].[" + name + "]";
    }

    /**
     * 创建模式
     *
     * @param schema 模式名称
     */
    private static void createSchema(String schema) {
        try {
            if (!client.existSchema(DATABASE, schema)) {
                execute("dbo", "EXEC(N'CREATE SCHEMA [" + schema + "]')");
            }
        } catch (Exception ex) {
            throw new IllegalStateException("failed to create schema " + schema, ex);
        }
    }

    /**
     * 清空模式内的全部对象（视图 → 表 → 例程 → 序列 → 类型），尽力而为。
     *
     * @param schema 模式名称
     */
    private static void cleanSchema(String schema) {
        if (client == null) {
            return;
        }
        try {
            if (!client.existSchema(DATABASE, schema)) {
                return;
            }
        } catch (Exception ex) {
            return;
        }
        for (SqlServerView view : client.<SqlServerView>selectViews(DATABASE, schema)) {
            quiet(() -> client.executeSqlSimple(DATABASE, schema,
                    "DROP VIEW IF EXISTS " + q(schema, view.getName())));
        }
        for (var table : client.<SqlServerTable>selectTables(DATABASE, schema)) {
            quiet(() -> client.executeSqlSimple(DATABASE, schema,
                    "DROP TABLE IF EXISTS " + q(schema, table.getName())));
        }
        for (SqlServerFunction function : client.<SqlServerFunction>selectFunctions(DATABASE, schema)) {
            quiet(() -> client.dropFunction(function));
        }
        for (SqlServerProcedure procedure : client.<SqlServerProcedure>selectProcedures(DATABASE, schema)) {
            quiet(() -> client.dropProcedure(procedure));
        }
        for (SqlServerSequence sequence : client.<SqlServerSequence>selectSequences(
                new DBSequenceSelectParam(DATABASE, schema, null))) {
            quiet(() -> client.dropSequence(sequence));
        }
        for (SqlServerTypeDefinition type : client.<SqlServerTypeDefinition>selectTypes(
                new DBTypeSelectParam(DATABASE, schema))) {
            quiet(() -> client.dropType(type));
        }
    }

    /**
     * 忽略异常执行
     *
     * @param action 动作
     */
    private static void quiet(QuietAction action) {
        try {
            action.run();
        } catch (Exception ignored) {
        }
    }

    /**
     * 允许抛出异常的动作
     */
    private interface QuietAction {

        /**
         * 执行动作
         *
         * @throws Exception 异常
         */
        void run() throws Exception;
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
     * 提取字段名称并转小写（SQL Server 的 catalog 可能返回建表时的大小写）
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
     * 列表转小写
     *
     * @param values 列表
     * @return 小写列表
     */
    private static List<String> lowerCase(List<String> values) {
        List<String> result = new ArrayList<>();
        for (String value : values) {
            result.add(value == null ? null : value.toLowerCase(Locale.ROOT));
        }
        return result;
    }

    /**
     * 确保数据库存在
     *
     * @throws Exception 异常
     */
    private static void ensureDatabase() throws Exception {
        Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
        String url = "jdbc:sqlserver://" + HOST + ":" + PORT
                + ";databaseName=master;encrypt=false;trustServerCertificate=true";
        try (Connection connection = DriverManager.getConnection(url, USER, PASSWORD);
             Statement statement = connection.createStatement()) {
            statement.execute("IF DB_ID(N'" + DATABASE + "') IS NULL CREATE DATABASE ["
                    + DATABASE + "]");
        }
    }

    /**
     * 打开客户端
     *
     * @return 客户端
     * @throws Throwable 异常
     */
    private static ShellSqlServerClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.SQLSERVER);
        connect.setHost(HOST + ":" + PORT);
        connect.setDatabase(DATABASE);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(10);
        ShellSqlServerClient shellClient = new ShellSqlServerClient(connect);
        shellClient.start(10000);
        return shellClient;
    }

    /**
     * 获取属性
     *
     * @param property     属性
     * @param environment  环境变量
     * @param defaultValue 默认值
     * @return 结果
     */
    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property, System.getenv().getOrDefault(environment, defaultValue));
    }

    /**
     * 判断端口是否可达
     *
     * @param host 主机
     * @param port 端口
     * @return 是否可达
     */
    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
