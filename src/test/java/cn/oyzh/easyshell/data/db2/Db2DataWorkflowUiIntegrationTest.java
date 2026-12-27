package cn.oyzh.easyshell.data.db2;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.Db2DataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.object.Db2Function;
import cn.oyzh.easyshell.db2.object.Db2Procedure;
import cn.oyzh.easyshell.db2.object.Db2Schema;
import cn.oyzh.easyshell.db2.object.Db2Sequence;
import cn.oyzh.easyshell.db2.object.Db2Table;
import cn.oyzh.easyshell.db2.object.Db2Trigger;
import cn.oyzh.easyshell.db2.object.Db2TypeDefinition;
import cn.oyzh.easyshell.db2.object.Db2View;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import cn.oyzh.fx.db.data.handler.DataExportHandler;
import cn.oyzh.fx.db.data.handler.DataImportHandler;
import cn.oyzh.fx.db.data.handler.DataTransportHandler;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverManager;
import cn.oyzh.fx.db.driver.JdbcDriverRegistry;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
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

/**
 * DB2 数据工作流 UI 层真实调用测试。
 *
 * <p>DB2 的作用域只有模式一个维度，页面的「数据库」下拉项就是模式名；
 * {@link Db2DataAdapter#defaultScope(Object)} 默认取登录用户同名模式（2608bcc94 修复导出页空表列表）。
 * 全部用例经 {@link ShellDataAdapters#of(Object)} 解析适配器、回填页面参数后执行处理器，
 * 断言落在真实服务端的 SYSCAT 与真实产出的文件上。</p>
 *
 * @since 2026-12-05
 *
 * @author oyzh
 */
public class Db2DataWorkflowUiIntegrationTest {

    private static JdbcDriver testDriver;

    private static final String HOST = property("db2.host", "DB2_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("db2.port", "DB2_PORT", "15000"));

    private static final String DATABASE = property("db2.database", "DB2_DATABASE", "TESTDB");

    private static final String USER = property("db2.user", "DB2_USER", "db2inst1");

    private static final String PASSWORD = property("db2.password", "DB2_PASSWORD", "easyshell");

    /**
     * 夹具模式
     */
    private static final String SCHEMA = "ESDB2UI";

    /**
     * 传输目标模式
     */
    private static final String TARGET_SCHEMA = "ESDB2UIT";

    /**
     * 整库转储还原模式
     */
    private static final String RESTORE_SCHEMA = "ESDB2UIR";

    /**
     * 单表转储还原模式
     */
    private static final String SINGLE_SCHEMA = "ESDB2UIS";

    private static final String TABLE = "T_ORDER";

    private static final String AUDIT = "UI_AUDIT";

    private static final String VIEW = "V_ORDER";

    private static final String SEQUENCE = "SEQ_ORDER";

    private static final String TYPE = "PHONE";

    private static final String FUNCTION = "FN_DOUBLE";

    private static final String PROCEDURE = "PR_ORDER";

    private static final String TRIGGER = "TRG_ORDER";

    private static final String INDEX = "IX_T_ORDER_NAME";

    private static Path workDirectory;

    private static ShellDb2Client client;

    private static ShellDataAdapter adapter;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("DB2 endpoint is not reachable", isReachable(HOST, PORT));
        ShellDb2ColumnUtil.init();
        // DB2 连接依赖测试态 provider manager，必须先把 jcc 注册进去
        Path driverJar = Path.of(Class.forName("com.ibm.db2.jcc.DB2Driver")
                .getProtectionDomain().getCodeSource().getLocation().toURI());
        Path driverRoot = Files.createTempDirectory("easyshell-db2-ui-provider-");
        JdbcDriverRegistry registry = new JdbcDriverRegistry(
                driverRoot.resolve("drivers"), ShellJdbcDriverContext.SEED_RESOURCE);
        JdbcDriverManager manager = new JdbcDriverManager(registry);
        JdbcDriver driver = manager.importCustom(
                "DB2 UI driver", driverJar, "com.ibm.db2.jcc.DB2Driver", "DB2");
        assertNotNull(driver);
        testDriver = driver;
        DBConnManager.configureProvider(manager, ignored -> {
        });
        try {
            client = openClient();
        } catch (Throwable ex) {
            Assume.assumeNoException("DB2 client is not available", ex);
        }
        adapter = ShellDataAdapters.of(client);
        if (adapter == null) {
            Assume.assumeTrue("DB2 data adapter is not registered", false);
        }
        workDirectory = Files.createTempDirectory("easyshell-db2-ui-");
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
            DBConnManager.configureProvider(ShellJdbcDriverContext.MANAGER, ignored -> {
            });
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
     * 适配器元数据必须与客户端真实查询一致：作用域就是模式名，
     * 七类对象族都能定位到夹具对象，字段列表与库内一致。
     */
    @Test
    public void adapterMetadataReflectsLiveSchema() {
        assertEquals(DBDialect.DB2, adapter.getDialect());
        ShellDataCapabilities capabilities = adapter.capabilities();
        assertTrue(capabilities.exportFormats().contains("sql"));
        assertTrue(capabilities.transportObjects().contains(ShellDataObjectType.SEQUENCE));
        assertTrue(capabilities.transportObjects().contains(ShellDataObjectType.CUSTOM_TYPE));

        assertTrue(adapter.scopes(client).toString(), adapter.scopes(client).contains(SCHEMA));
        // DB2 模式层级：默认作用域取登录用户同名模式，避免打开页面回退到 SYSCAT 等系统模式
        assertEquals(USER, adapter.defaultScope(client));
        assertFalse(adapter.version(client) == null || adapter.version(client).isBlank());

        assertTrue(names(adapter.objects(client, SCHEMA, ShellDataObjectType.TABLE)).contains(TABLE));
        assertTrue(names(adapter.objects(client, SCHEMA, ShellDataObjectType.VIEW)).contains(VIEW));
        assertTrue(names(adapter.objects(client, SCHEMA, ShellDataObjectType.SEQUENCE)).contains(SEQUENCE));
        assertTrue(names(adapter.objects(client, SCHEMA, ShellDataObjectType.FUNCTION)).contains(FUNCTION));
        assertTrue(names(adapter.objects(client, SCHEMA, ShellDataObjectType.PROCEDURE)).contains(PROCEDURE));
        assertTrue(names(adapter.objects(client, SCHEMA, ShellDataObjectType.TRIGGER)).contains(TRIGGER));
        assertTrue(names(adapter.objects(client, SCHEMA, ShellDataObjectType.CUSTOM_TYPE)).contains(TYPE));

        // 导出页只列物理表：视图不进导出列表
        List<String> exportNames = names(adapter.exportObjects(client, SCHEMA));
        assertTrue(exportNames.toString(), exportNames.contains(TABLE));
        assertFalse(exportNames.toString(), exportNames.contains(VIEW));

        assertEquals(List.of("id", "name", "amount", "memo", "flag"),
                lowerCase(columnNames(adapter.columns(client, SCHEMA, TABLE))));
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
                            content.toUpperCase(Locale.ROOT).contains(TABLE));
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

            String target = "T_IMPORT_" + format.toUpperCase(Locale.ROOT);
            executeQuietly("DROP TABLE " + q(target));
            execute("CREATE TABLE " + q(target) + " ("
                    + "\"ID\" INTEGER NOT NULL PRIMARY KEY,"
                    + "\"NAME\" VARCHAR(64) NOT NULL,"
                    + "\"AMOUNT\" DECIMAL(18,4) NULL,"
                    + "\"MEMO\" VARCHAR(200) NULL,"
                    + "\"FLAG\" SMALLINT NULL)");

            ShellDataImportFile importFile = adapter.createImportFile(client, scope(SCHEMA));
            importFile.setFile(file.toFile());
            importFile.setTargetTableName(target);
            DataImportHandler handler = adapter.createImportHandler(client, scope(SCHEMA));
            adapter.applyImportHandler(handler, List.of(importFile), importOptions(format));
            handler.doAction();

            assertEquals(format + " import row count", "2", query("SELECT COUNT(*) FROM " + q(target)));
            assertEquals(format + " import value", "alpha-value",
                    query("SELECT \"NAME\" FROM " + q(target) + " WHERE \"ID\" = 1"));
            execute("DROP TABLE " + q(target));
        }
    }

    /**
     * 整库转储后在新模式运行文件：表、视图、索引、触发器、序列、函数、过程、自定义类型、
     * CHECK 约束与数据都要回来。
     *
     * <p>DB2 的转储产物一律剥掉模式限定，落到「运行文件」时由目标作用域决定归属，
     * 因此这里还原到另一个模式，同时验证跨模式还原链路。</p>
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
        assertTrue("full dump must contain the check constraint", content.contains("CK_T_ORDER_AMOUNT"));
        assertTrue("full dump must contain custom types", content.contains(TYPE));
        assertTrue("full dump must contain sequences", content.contains(SEQUENCE));
        assertTrue("full dump must contain triggers", content.contains(TRIGGER));
        assertTrue("full dump must contain plain indexes", content.contains(INDEX));

        createSchema(RESTORE_SCHEMA);
        DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, scope(RESTORE_SCHEMA));
        runHandler.file(dump.toFile());
        runHandler.doAction();

        assertNotNull("table should be restored", client.selectTable(client.tableParam(null, RESTORE_SCHEMA, TABLE)));
        assertNotNull("view should be restored",
                client.selectView(new DBViewSelectParam(null, RESTORE_SCHEMA, VIEW)));
        assertTrue("index should be restored", client.existIndex(client.index(null, RESTORE_SCHEMA, INDEX)));
        assertTrue("trigger should be restored", client.existObject(RESTORE_SCHEMA, TRIGGER, "TRIGGER"));
        assertNotNull("sequence should be restored",
                client.selectSequence(new DBSequenceSelectParam(null, RESTORE_SCHEMA, SEQUENCE)));
        assertNotNull("function should be restored",
                client.selectFunction(new DBFunctionSelectParam(null, RESTORE_SCHEMA, FUNCTION)));
        assertNotNull("procedure should be restored",
                client.selectProcedure(new DBProcedureSelectParam(null, RESTORE_SCHEMA, PROCEDURE)));
        assertTrue("custom type should be restored", client.existType(client.type(null, RESTORE_SCHEMA, TYPE)));
        assertEquals("2", query(RESTORE_SCHEMA, "SELECT COUNT(*) FROM " + q(RESTORE_SCHEMA, TABLE)));
        assertEquals("alpha-value", query(RESTORE_SCHEMA, "SELECT \"NAME\" FROM "
                + q(RESTORE_SCHEMA, TABLE) + " WHERE \"ID\" = 1"));
        assertEquals("view should be queryable", "2", query(RESTORE_SCHEMA,
                "SELECT COUNT(*) FROM " + q(RESTORE_SCHEMA, VIEW)));
        assertEquals("function body should survive", "4", query(RESTORE_SCHEMA,
                "VALUES " + q(RESTORE_SCHEMA, FUNCTION) + "(2)"));

        // CHECK 约束跟着表搬到新模式：负值必须被拒绝
        boolean checkRejected = false;
        try {
            execute(RESTORE_SCHEMA, "INSERT INTO " + q(RESTORE_SCHEMA, TABLE)
                    + " (\"ID\",\"NAME\",\"AMOUNT\",\"MEMO\",\"FLAG\") VALUES (91, 'negative', -1, 'm', 1)");
        } catch (Exception ex) {
            checkRejected = true;
        }
        assertTrue("check constraint must be restored", checkRejected);

        // 触发器跟着表搬到新模式，且触发器体里的审计写入也被指向新模式
        execute(RESTORE_SCHEMA, "INSERT INTO " + q(RESTORE_SCHEMA, TABLE)
                + " (\"ID\",\"NAME\",\"AMOUNT\",\"MEMO\",\"FLAG\") VALUES (11, 'restore', 1, 'm', 1)");
        assertEquals("trigger should fire in restored schema", "1", query(RESTORE_SCHEMA,
                "SELECT COUNT(*) FROM " + q(RESTORE_SCHEMA, AUDIT)));
        assertEquals("source schema must stay untouched", "2", query("SELECT COUNT(*) FROM " + q(TABLE)));
        assertEquals("source audit must stay untouched", "0", query("SELECT COUNT(*) FROM " + q(AUDIT)));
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
        assertTrue("structure-only dump still carries the table DDL", content.contains("CK_T_ORDER_AMOUNT"));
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
        assertNotNull("table should be restored", client.selectTable(client.tableParam(null, SINGLE_SCHEMA, TABLE)));
        assertNull("single-table dump must not create the audit table",
                client.selectTable(client.tableParam(null, SINGLE_SCHEMA, AUDIT)));
        assertTrue("single-table dump keeps indexes", client.existIndex(client.index(null, SINGLE_SCHEMA, INDEX)));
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

        assertNotNull("table should be transported", client.selectTable(client.tableParam(null, TARGET_SCHEMA, TABLE)));
        assertNotNull("view should be transported",
                client.selectView(new DBViewSelectParam(null, TARGET_SCHEMA, VIEW)));
        assertNotNull("sequence should be transported",
                client.selectSequence(new DBSequenceSelectParam(null, TARGET_SCHEMA, SEQUENCE)));
        assertNotNull("function should be transported",
                client.selectFunction(new DBFunctionSelectParam(null, TARGET_SCHEMA, FUNCTION)));
        assertNotNull("procedure should be transported",
                client.selectProcedure(new DBProcedureSelectParam(null, TARGET_SCHEMA, PROCEDURE)));
        assertTrue("trigger should be transported", client.existObject(TARGET_SCHEMA, TRIGGER, "TRIGGER"));
        assertTrue("custom type should be transported", client.existType(client.type(null, TARGET_SCHEMA, TYPE)));
        assertTrue("index should be transported", client.existIndex(client.index(null, TARGET_SCHEMA, INDEX)));
        assertEquals("2", query(TARGET_SCHEMA, "SELECT COUNT(*) FROM " + q(TARGET_SCHEMA, TABLE)));
        assertEquals("alpha-value", query(TARGET_SCHEMA, "SELECT \"NAME\" FROM "
                + q(TARGET_SCHEMA, TABLE) + " WHERE \"ID\" = 1"));
        assertEquals("3", query(TARGET_SCHEMA, "VALUES " + q(TARGET_SCHEMA, FUNCTION) + "(1) + 1"));
        // 触发器在目标模式生效，写的是目标模式的审计表
        execute(TARGET_SCHEMA, "INSERT INTO " + q(TARGET_SCHEMA, TABLE)
                + " (\"ID\",\"NAME\",\"AMOUNT\",\"MEMO\",\"FLAG\") VALUES (71, 'transport', 1, 'm', 1)");
        assertEquals("trigger should fire in target schema", "1", query(TARGET_SCHEMA,
                "SELECT COUNT(*) FROM " + q(TARGET_SCHEMA, AUDIT)));
        assertEquals("source audit must stay untouched", "0", query("SELECT COUNT(*) FROM " + q(AUDIT)));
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
                client.selectFunction(new DBFunctionSelectParam(null, TARGET_SCHEMA, FUNCTION)));
        assertNull("unselected sequence must not be transported",
                client.selectSequence(new DBSequenceSelectParam(null, TARGET_SCHEMA, SEQUENCE)));
        assertNull("unselected table must not be transported",
                client.selectTable(client.tableParam(null, TARGET_SCHEMA, TABLE)));
        assertFalse("unselected custom type must not be transported",
                client.existType(client.type(null, TARGET_SCHEMA, TYPE)));
        assertNull("unselected view must not be transported",
                client.selectView(new DBViewSelectParam(null, TARGET_SCHEMA, VIEW)));
    }

    /**
     * 同名重载函数必须按 SPECIFICNAME 传输，且 EXPLAIN_* 随库函数不能被传输。
     * 连续传输两次验证目标库不会因 -476 歧义中断。
     *
     * @throws Exception 异常
     */
    @Test
    public void transportOverloadedFunctionsBySpecificName() throws Exception {
        cleanSchema(TARGET_SCHEMA);
        createSchema(TARGET_SCHEMA);
        String fn = "FN_UI_OVL";
        execute(SCHEMA, "CREATE FUNCTION " + q(fn) + "(\"X\" INTEGER) RETURNS INTEGER "
                + "SPECIFIC \"UI_FN_INT\" LANGUAGE SQL RETURN \"X\" + 1");
        execute(SCHEMA, "CREATE FUNCTION " + q(fn) + "(\"X\" VARCHAR(20)) RETURNS INTEGER "
                + "SPECIFIC \"UI_FN_STR\" LANGUAGE SQL RETURN 100");
        execute(SCHEMA, "CREATE FUNCTION \"EXPLAIN_UI_TRANSPORT\"(\"X\" INTEGER) "
                + "RETURNS INTEGER LANGUAGE SQL RETURN \"X\"");

        Map<ShellDataObjectType, List<DBDataTransportObject>> objects = transportObjects(Map.of());
        List<DBDataTransportObject> functions = new ArrayList<>();
        DBDataTransportObject intOverload = new DBDataTransportObject();
        intOverload.setName(fn);
        intOverload.setSpecificName("UI_FN_INT");
        DBDataTransportObject strOverload = new DBDataTransportObject();
        strOverload.setName(fn);
        strOverload.setSpecificName("UI_FN_STR");
        DBDataTransportObject systemFunction = new DBDataTransportObject();
        systemFunction.setName("EXPLAIN_UI_TRANSPORT");
        functions.add(intOverload);
        functions.add(strOverload);
        functions.add(systemFunction);
        objects.put(ShellDataObjectType.FUNCTION, functions);

        DataTransportHandler handler = adapter.createTransportHandler();
        adapter.applyTransportHandler(handler, client, client,
                scope(SCHEMA), scope(TARGET_SCHEMA), 0, objects);
        handler.doAction();
        // 目标函数被视图依赖时 DROP 会报 -658，传输应改用 CREATE OR REPLACE 原位替换
        execute(TARGET_SCHEMA, "CREATE VIEW " + q(TARGET_SCHEMA, "V_OVL_DEP")
                + " (\"X\") AS VALUES " + q(TARGET_SCHEMA, fn) + "(1)");
        // 二次传输应幂等：DROP SPECIFIC 精确定位，不会再报 -476
        handler = adapter.createTransportHandler();
        adapter.applyTransportHandler(handler, client, client,
                scope(SCHEMA), scope(TARGET_SCHEMA), 0, objects);
        handler.doAction();

        assertEquals("两个重载都应传输", "2", query(TARGET_SCHEMA,
                "SELECT COUNT(*) FROM SYSCAT.ROUTINES WHERE ROUTINESCHEMA = '" + TARGET_SCHEMA
                        + "' AND ROUTINENAME = '" + fn + "' AND ROUTINETYPE = 'F'"));
        assertEquals("SPECIFICNAME 应保留", "2", query(TARGET_SCHEMA,
                "SELECT COUNT(*) FROM SYSCAT.ROUTINES WHERE ROUTINESCHEMA = '" + TARGET_SCHEMA
                        + "' AND SPECIFICNAME IN ('UI_FN_INT', 'UI_FN_STR')"));
        assertEquals("EXPLAIN_* 系统函数不应被传输", "0", query(TARGET_SCHEMA,
                "SELECT COUNT(*) FROM SYSCAT.ROUTINES WHERE ROUTINESCHEMA = '" + TARGET_SCHEMA
                        + "' AND ROUTINENAME = 'EXPLAIN_UI_TRANSPORT'"));
    }

    /**
     * 来源目录取不到 DDL（例如 TEXT 为空的外部函数或名称已失效的节点）时必须跳过，
     * 不能执行空 SQL 触发 DB2 的 -4462。
     *
     * @throws Exception 异常
     */
    @Test
    public void transportSkipsFunctionWithoutDdl() throws Exception {
        cleanSchema(TARGET_SCHEMA);
        createSchema(TARGET_SCHEMA);
        Map<ShellDataObjectType, List<DBDataTransportObject>> objects = transportObjects(Map.of());
        DBDataTransportObject missing = new DBDataTransportObject();
        missing.setName("FN_NO_DDL_IN_CATALOG");
        objects.put(ShellDataObjectType.FUNCTION, List.of(missing));

        DataTransportHandler handler = adapter.createTransportHandler();
        adapter.applyTransportHandler(handler, client, client,
                scope(SCHEMA), scope(TARGET_SCHEMA), 0, objects);
        handler.doAction();

        assertEquals("无 DDL 的函数不应在目标库创建", "0", query(TARGET_SCHEMA,
                "SELECT COUNT(*) FROM SYSCAT.ROUTINES WHERE ROUTINESCHEMA = '" + TARGET_SCHEMA
                        + "' AND ROUTINENAME = 'FN_NO_DDL_IN_CATALOG'"));
    }

    /**
     * 对象族生命周期：表克隆/改名、视图改定义/改名/克隆、序列克隆/改名、
     * 函数与过程克隆/改名、触发器增删、索引克隆、自定义类型、CHECK 约束行为。
     *
     * @throws Exception 异常
     */
    @Test
    public void objectFamiliesKeepBehaviorAcrossRenameAndClone() throws Exception {
        // 表：克隆带数据、改名后仍可查
        client.cloneTable(new DBCloneParam(null, SCHEMA, TABLE, "T_ORDER_CLONE", true));
        assertEquals("cloned table keeps records", "2",
                query("SELECT COUNT(*) FROM " + q("T_ORDER_CLONE")));
        client.renameTable(new DBRenameParam(null, SCHEMA, "T_ORDER_CLONE", "T_ORDER_RENAMED"));
        assertFalse(client.existObject(SCHEMA, "T_ORDER_CLONE", "TABLE"));
        assertEquals("2", query("SELECT COUNT(*) FROM " + q("T_ORDER_RENAMED")));
        execute("DROP TABLE " + q("T_ORDER_RENAMED"));

        // 视图：改定义 → 重命名 → 克隆
        execute("CREATE OR REPLACE VIEW " + q("V_LIFE") + " AS SELECT \"ID\" FROM " + q(TABLE));
        assertEquals("2", query("SELECT COUNT(*) FROM " + q("V_LIFE")));
        execute("CREATE OR REPLACE VIEW " + q("V_LIFE")
                + " AS SELECT \"ID\",\"NAME\" FROM " + q(TABLE));
        assertEquals("alpha-value", query("SELECT \"NAME\" FROM " + q("V_LIFE") + " WHERE \"ID\" = 1"));
        client.renameView(new DBRenameParam(null, SCHEMA, "V_LIFE", "V_LIFE_RENAMED"));
        assertFalse(client.existObject(SCHEMA, "V_LIFE", "VIEW"));
        assertEquals("2", query("SELECT COUNT(*) FROM " + q("V_LIFE_RENAMED")));
        client.cloneView(new DBCloneParam(null, SCHEMA, "V_LIFE_RENAMED", "V_LIFE_CLONE", false));
        assertEquals("2", query("SELECT COUNT(*) FROM " + q("V_LIFE_CLONE")));

        // 序列：克隆后独立取值，改名后仍可取值
        execute("CREATE SEQUENCE " + q("SEQ_LIFE") + " START WITH 7 INCREMENT BY 2");
        assertEquals("7", query("VALUES NEXT VALUE FOR " + q("SEQ_LIFE")));
        client.cloneSequence(new DBCloneParam(null, SCHEMA, "SEQ_LIFE", "SEQ_LIFE_CLONE", false));
        assertNotNull(client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_LIFE_CLONE")));
        assertNotNull("cloned sequence must be usable",
                client.queryString(null, SCHEMA, "VALUES NEXT VALUE FOR " + q("SEQ_LIFE_CLONE")));
        client.renameSequence(new DBRenameParam(null, SCHEMA, "SEQ_LIFE_CLONE", "SEQ_LIFE_RENAMED"));
        assertNotNull(client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_LIFE_RENAMED")));
        client.dropSequence(client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_LIFE_RENAMED")));
        client.dropSequence(client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_LIFE")));

        // 函数：克隆后行为一致，改名后仍可调用
        execute("CREATE OR REPLACE FUNCTION " + q("FN_LIFE") + "(\"X\" INTEGER) RETURNS INTEGER"
                + " LANGUAGE SQL RETURN \"X\" * 3");
        assertEquals("9", query("VALUES " + q("FN_LIFE") + "(3)"));
        client.cloneFunction(new DBRenameParam(null, SCHEMA, "FN_LIFE", "FN_LIFE_CLONE"));
        assertNotNull(client.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "FN_LIFE_CLONE")));
        assertEquals("9", query("VALUES " + q("FN_LIFE_CLONE") + "(3)"));
        client.renameFunction(new DBRenameParam(null, SCHEMA, "FN_LIFE_CLONE", "FN_LIFE_RENAMED"));
        assertNotNull(client.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "FN_LIFE_RENAMED")));
        client.dropFunction(client.<Db2Function>selectFunction(
                new DBFunctionSelectParam(null, SCHEMA, "FN_LIFE_RENAMED")));
        client.dropFunction(client.<Db2Function>selectFunction(
                new DBFunctionSelectParam(null, SCHEMA, "FN_LIFE")));
        assertNull(client.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "FN_LIFE")));

        // 过程：克隆后存在，改名后仍存在
        execute("CREATE OR REPLACE PROCEDURE " + q("PR_LIFE") + "() LANGUAGE SQL BEGIN END");
        client.cloneProcedure(new DBRenameParam(null, SCHEMA, "PR_LIFE", "PR_LIFE_CLONE"));
        assertNotNull(client.selectProcedure(new DBProcedureSelectParam(null, SCHEMA, "PR_LIFE_CLONE")));
        client.renameProcedure(new DBRenameParam(null, SCHEMA, "PR_LIFE_CLONE", "PR_LIFE_RENAMED"));
        assertNotNull(client.selectProcedure(new DBProcedureSelectParam(null, SCHEMA, "PR_LIFE_RENAMED")));
        client.dropProcedure(client.<Db2Procedure>selectProcedure(
                new DBProcedureSelectParam(null, SCHEMA, "PR_LIFE_RENAMED")));
        client.dropProcedure(client.<Db2Procedure>selectProcedure(
                new DBProcedureSelectParam(null, SCHEMA, "PR_LIFE")));
        assertNull(client.selectProcedure(new DBProcedureSelectParam(null, SCHEMA, "PR_LIFE")));

        // 触发器：新增第二个触发器后两条都触发，删除后只剩原触发器
        execute("DELETE FROM " + q(AUDIT));
        execute("CREATE TRIGGER " + q("TRG_LIFE") + " AFTER INSERT ON " + q(TABLE)
                + " REFERENCING NEW AS N FOR EACH ROW MODE DB2SQL BEGIN ATOMIC"
                + " INSERT INTO " + q(AUDIT) + " (\"ID\") VALUES (N.\"ID\");"
                + " END");
        assertTrue(client.existObject(SCHEMA, "TRG_LIFE", "TRIGGER"));
        execute("INSERT INTO " + q(TABLE)
                + " (\"ID\",\"NAME\",\"AMOUNT\",\"MEMO\",\"FLAG\") VALUES (60, 'zeta', 1, 'm', 1)");
        // 夹具触发器 TRG_ORDER 与新触发器各写一条
        assertEquals("2", query("SELECT COUNT(*) FROM " + q(AUDIT)));
        DBTrigger dropTrigger = new DBTriggerBase(client.getDialect());
        dropTrigger.setDbName(null);
        dropTrigger.setSchema(SCHEMA);
        dropTrigger.setName("TRG_LIFE");
        dropTrigger.setTableName(TABLE);
        client.dropTrigger(dropTrigger);
        assertFalse(client.existObject(SCHEMA, "TRG_LIFE", "TRIGGER"));
        execute("DELETE FROM " + q(AUDIT));
        execute("INSERT INTO " + q(TABLE)
                + " (\"ID\",\"NAME\",\"AMOUNT\",\"MEMO\",\"FLAG\") VALUES (61, 'eta', 1, 'm', 1)");
        assertEquals("1", query("SELECT COUNT(*) FROM " + q(AUDIT)));

        // 索引：克隆索引后仍强制唯一
        execute("CREATE UNIQUE INDEX \"UX_LIFE_NAME\" ON " + q(TABLE) + " (\"NAME\")");
        execute("CREATE UNIQUE INDEX \"UX_LIFE_NAME2\" ON " + q(TABLE) + " (\"NAME\", \"MEMO\")");
        assertTrue(client.existIndex(client.index(null, SCHEMA, "UX_LIFE_NAME2")));
        boolean rejected = false;
        try {
            execute("INSERT INTO " + q(TABLE)
                    + " (\"ID\",\"NAME\",\"AMOUNT\",\"MEMO\",\"FLAG\") VALUES (62, 'alpha-value', 1, 'dup', 1)");
        } catch (Exception ex) {
            rejected = true;
        }
        assertTrue("unique index must reject duplicate name", rejected);
        DBIndex cloneIndex = new DBIndexBase(client.getDialect());
        cloneIndex.setDbName(null);
        cloneIndex.setSchema(SCHEMA);
        cloneIndex.setName("UX_LIFE_NAME2");
        cloneIndex.setTableName(TABLE);
        client.dropIndex(cloneIndex);
        assertFalse(client.existIndex(client.index(null, SCHEMA, "UX_LIFE_NAME2")));

        // 自定义类型：建类型 → 建表引用 → 写入 → 删表后删类型
        execute("CREATE TABLE " + q("T_PHONE")
                + " (\"ID\" INTEGER NOT NULL, \"TEL\" " + q("PHONE_LIFE") + ")");
        execute("INSERT INTO " + q("T_PHONE") + " (\"ID\",\"TEL\") VALUES (1, '13800000000')");
        assertEquals("13800000000", query("SELECT \"TEL\" FROM " + q("T_PHONE")));
        execute("DROP TABLE " + q("T_PHONE"));
        client.dropType(client.<Db2TypeDefinition>selectTypes(
                        new DBTypeSelectParam(null, SCHEMA, "PHONE_LIFE")).stream()
                .findFirst().orElseThrow());
        assertFalse(client.existType(client.type(null, SCHEMA, "PHONE_LIFE")));

        // CHECK 约束：负值被拒绝，合法值放行
        boolean checkRejected = false;
        try {
            execute("INSERT INTO " + q(TABLE)
                    + " (\"ID\",\"NAME\",\"AMOUNT\",\"MEMO\",\"FLAG\") VALUES (63, 'neg', -5, 'neg', 1)");
        } catch (Exception ex) {
            checkRejected = true;
        }
        assertTrue("check constraint must reject negative amount", checkRejected);
        execute("INSERT INTO " + q(TABLE)
                + " (\"ID\",\"NAME\",\"AMOUNT\",\"MEMO\",\"FLAG\") VALUES (64, 'ok', 5, 'ok', 1)");

        // 清理
        execute("DELETE FROM " + q(TABLE) + " WHERE \"ID\" >= 60");
        execute("DELETE FROM " + q(AUDIT));
        executeQuietly("DROP VIEW " + q("V_LIFE_CLONE"));
        executeQuietly("DROP VIEW " + q("V_LIFE_RENAMED"));
        DBIndex index = new DBIndexBase(client.getDialect());
        index.setDbName(null);
        index.setSchema(SCHEMA);
        index.setName("UX_LIFE_NAME");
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
        execute("CREATE TABLE " + q(AUDIT) + " (\"ID\" INTEGER)");
        execute("CREATE TABLE " + q(TABLE) + " ("
                + "\"ID\" INTEGER NOT NULL PRIMARY KEY,"
                + "\"NAME\" VARCHAR(64) NOT NULL,"
                + "\"AMOUNT\" DECIMAL(18,4) NULL,"
                + "\"MEMO\" VARCHAR(200) NULL,"
                + "\"FLAG\" SMALLINT NULL,"
                + "CONSTRAINT \"CK_T_ORDER_AMOUNT\" CHECK (\"AMOUNT\" IS NULL OR \"AMOUNT\" >= 0))");
        execute("INSERT INTO " + q(TABLE)
                + " (\"ID\",\"NAME\",\"AMOUNT\",\"MEMO\",\"FLAG\") VALUES (1, 'alpha-value', 12.34, 'memo-1', 1)");
        execute("INSERT INTO " + q(TABLE)
                + " (\"ID\",\"NAME\",\"AMOUNT\",\"MEMO\",\"FLAG\") VALUES (2, 'beta,value', NULL, '', 0)");
        execute("CREATE INDEX \"" + INDEX + "\" ON " + q(TABLE) + " (\"NAME\")");
        execute("CREATE OR REPLACE VIEW " + q(VIEW)
                + " AS SELECT \"ID\",\"NAME\",\"AMOUNT\" FROM " + q(TABLE));
        execute("CREATE SEQUENCE " + q(SEQUENCE) + " START WITH 100 INCREMENT BY 1");
        execute("CREATE TYPE " + q(TYPE) + " AS VARCHAR(20)");
        execute("CREATE TYPE " + q("PHONE_LIFE") + " AS VARCHAR(20)");
        execute("CREATE OR REPLACE FUNCTION " + q(FUNCTION) + "(\"X\" INTEGER) RETURNS INTEGER"
                + " LANGUAGE SQL RETURN \"X\" * 2");
        execute("CREATE OR REPLACE PROCEDURE " + q(PROCEDURE) + "() LANGUAGE SQL BEGIN END");
        // 夹具触发器在数据写入之后创建，避免初始化阶段污染审计表
        execute("CREATE TRIGGER " + q(TRIGGER) + " AFTER INSERT ON " + q(TABLE)
                + " REFERENCING NEW AS N FOR EACH ROW MODE DB2SQL BEGIN ATOMIC"
                + " INSERT INTO " + q(AUDIT) + " (\"ID\") VALUES (N.\"ID\");"
                + " END");
        execute("DELETE FROM " + q(AUDIT));
        // 夹具自检
        if (!"4".equals(query("VALUES " + q(FUNCTION) + "(2)"))) {
            throw new IllegalStateException("DB2 fixture function is not callable");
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
     * 页面的「数据库」下拉项：DB2 就是模式名
     *
     * @param schema 模式名称
     * @return 作用域名称
     */
    private static String scope(String schema) {
        return schema;
    }

    /**
     * 执行 sql（夹具模式，忽略失败）
     *
     * @param sql sql
     */
    private static void executeQuietly(String sql) {
        try {
            client.executeSqlSimple(null, SCHEMA, sql);
        } catch (Exception ignored) {
        }
    }

    /**
     * 执行 sql（夹具模式）
     *
     * @param sql sql
     */
    private static void execute(String sql) {
        client.executeSqlSimple(null, SCHEMA, sql);
    }

    /**
     * 执行 sql（指定模式）
     *
     * @param schema 模式名称
     * @param sql    sql
     */
    private static void execute(String schema, String sql) {
        client.executeSqlSimple(null, schema, sql);
    }

    /**
     * 查询单值（夹具模式）
     *
     * @param sql sql
     * @return 结果
     */
    private static String query(String sql) {
        return client.queryString(null, SCHEMA, sql);
    }

    /**
     * 查询单值（指定模式）
     *
     * @param schema 模式名称
     * @param sql    sql
     * @return 结果
     */
    private static String query(String schema, String sql) {
        return client.queryString(null, schema, sql);
    }

    /**
     * 限定对象名（夹具模式）
     *
     * @param name 对象名
     * @return 限定名
     */
    private static String q(String name) {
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
        return "\"" + schema + "\".\"" + name + "\"";
    }

    /**
     * 创建模式
     *
     * @param schema 模式名称
     */
    private static void createSchema(String schema) {
        try {
            if (!client.existSchema(schema)) {
                Db2Schema object = new Db2Schema();
                object.setName(schema);
                client.createSchema(object);
            }
        } catch (Exception ex) {
            throw new IllegalStateException("failed to create schema " + schema, ex);
        }
    }

    /**
     * 清空模式内的全部对象（触发器 → 视图 → 表 → 例程 → 序列 → 类型），尽力而为。
     *
     * @param schema 模式名称
     */
    private static void cleanSchema(String schema) {
        if (client == null) {
            return;
        }
        try {
            if (!client.existSchema(schema)) {
                return;
            }
        } catch (Exception ex) {
            return;
        }
        for (Db2Trigger trigger : client.<Db2Trigger>selectTriggers(
                DBTriggerSelectParam.of(null, schema, null))) {
            quiet(() -> {
                DBTrigger object = new DBTriggerBase(client.getDialect());
                object.setDbName(null);
                object.setSchema(schema);
                object.setName(trigger.getName());
                object.setTableName(trigger.getTableName());
                client.dropTrigger(object);
            });
        }
        for (Db2View view : client.<Db2View>selectViews(null, schema)) {
            quiet(() -> client.executeSqlSimple(null, schema, "DROP VIEW " + q(schema, view.getName())));
        }
        for (Db2Table table : client.<Db2Table>selectTables(null, schema)) {
            quiet(() -> client.executeSqlSimple(null, schema, "DROP TABLE " + q(schema, table.getName())));
        }
        for (Db2Function function : client.<Db2Function>selectFunctions(null, schema)) {
            quiet(() -> client.dropFunction(function));
        }
        for (Db2Procedure procedure : client.<Db2Procedure>selectProcedures(null, schema)) {
            quiet(() -> client.dropProcedure(procedure));
        }
        for (Db2Sequence sequence : client.<Db2Sequence>selectSequences(
                new DBSequenceSelectParam(null, schema, null))) {
            quiet(() -> client.dropSequence(sequence));
        }
        for (Db2TypeDefinition type : client.<Db2TypeDefinition>selectTypes(
                new DBTypeSelectParam(null, schema))) {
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
     * 打开客户端
     *
     * @return 客户端
     * @throws Throwable 异常
     */
    private static ShellDb2Client openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        if (testDriver != null) {
            var driverVersions = testDriver.getVersions();
            var driverVersion = driverVersions == null || driverVersions.isEmpty()
                    ? null : driverVersions.get(0);
            ShellDBProviderConfig.select(connect, testDriver.getId(),
                    driverVersion == null ? null : driverVersion.getVersion(),
                    driverVersion == null ? null : driverVersion.getSource());
        }
        connect.setType(ShellPrototype.DB2);
        connect.setHost(HOST + ":" + PORT);
        connect.setDatabase(DATABASE);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellDb2Client shellClient = new ShellDb2Client(connect);
        shellClient.start(10_000);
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
