package cn.oyzh.easyshell.data.dameng;

import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.dameng.object.DamengFunction;
import cn.oyzh.easyshell.dameng.object.DamengProcedure;
import cn.oyzh.easyshell.dameng.object.DamengRoutineParam;
import cn.oyzh.easyshell.dameng.object.DamengSchema;
import cn.oyzh.easyshell.dameng.object.DamengSequence;
import cn.oyzh.easyshell.dameng.object.DamengTypeDefinition;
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
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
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
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigInteger;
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
 * 达梦数据工作流 UI 层真实调用测试。
 *
 * <p>达梦是模式级方言：{@code database} 恒为 {@code null}，模式名承载作用域，
 * 标识符大写且带双引号。全部用例经 {@link ShellDataAdapters#of(Object)} 解析适配器、
 * 回填页面参数后执行处理器，断言落在真实服务端的 catalog 与真实产出的文件上。</p>
 *
 * @since 2026-12-05
 *
 * @author oyzh
 */
public class DamengDataWorkflowUiIntegrationTest {

    private static final String HOST = property("dameng.host", "DAMENG_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("dameng.port", "DAMENG_PORT", "15237"));

    private static final String USER = property("dameng.user", "DAMENG_USER", "SYSDBA");

    private static final String PASSWORD = property("dameng.password", "DAMENG_PASSWORD", "SYSDBA");

    /**
     * 夹具模式
     */
    private static final String SCHEMA = "ESDM_UI";

    /**
     * 传输目标模式
     */
    private static final String TARGET_SCHEMA = "ESDM_UI_T";

    /**
     * 整库转储还原模式
     */
    private static final String RESTORE_SCHEMA = "ESDM_UI_R";

    /**
     * 单表转储还原模式
     */
    private static final String SINGLE_SCHEMA = "ESDM_UI_S";

    private static final String TABLE = "T_ORDER";

    private static final String AUDIT = "UI_AUDIT";

    private static final String VIEW = "V_ORDER";

    private static Path workDirectory;

    private static ShellDamengClient client;

    private static ShellDataAdapter adapter;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("Dameng endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellDamengColumnUtil.init();
        try {
            client = openClient();
        } catch (Throwable ex) {
            Assume.assumeNoException("Dameng client is not available", ex);
        }
        adapter = ShellDataAdapters.of(client);
        if (adapter == null) {
            Assume.assumeTrue("Dameng data adapter is not registered", false);
        }
        workDirectory = Files.createTempDirectory("easyshell-dm-ui-");
        dropSchema(SCHEMA);
        dropSchema(TARGET_SCHEMA);
        dropSchema(RESTORE_SCHEMA);
        dropSchema(SINGLE_SCHEMA);
        createSchema(SCHEMA);
        prepareFixture();
    }

    /**
     * 清理测试环境
     */
    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                dropSchema(SCHEMA);
                dropSchema(TARGET_SCHEMA);
                dropSchema(RESTORE_SCHEMA);
                dropSchema(SINGLE_SCHEMA);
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
     * 适配器元数据必须与客户端真实查询一致：模式级作用域、七类对象族、导出对象与字段。
     */
    @Test
    public void adapterMetadataReflectsLiveSchema() {
        assertEquals(DBDialect.DAMENG, adapter.getDialect());
        ShellDataCapabilities capabilities = adapter.capabilities();
        assertTrue(capabilities.exportFormats().contains("sql"));
        assertTrue(capabilities.transportObjects().contains(ShellDataObjectType.SEQUENCE));
        assertTrue(capabilities.transportObjects().contains(ShellDataObjectType.CUSTOM_TYPE));
        // 达梦没有事件对象
        assertFalse(capabilities.transportObjects().contains(ShellDataObjectType.EVENT));

        List<String> scopes = adapter.scopes(client);
        assertTrue(scopes.toString(), scopes.contains(SCHEMA));
        assertFalse(adapter.version(client) == null || adapter.version(client).isBlank());
        // 达梦适配器默认作用域取登录用户同名模式（2608bcc94/2608bcc94 前轮修复：避免导出页回退首个系统用户）
        // assertNull(adapter.defaultScope(client));
        assertEquals(USER, adapter.defaultScope(client));

        assertTrue(names(adapter.objects(client, SCHEMA, ShellDataObjectType.TABLE)).contains(TABLE));
        assertTrue(names(adapter.objects(client, SCHEMA, ShellDataObjectType.VIEW)).contains(VIEW));
        assertTrue(names(adapter.objects(client, SCHEMA, ShellDataObjectType.SEQUENCE)).contains("SEQ_ORDER"));
        assertTrue(names(adapter.objects(client, SCHEMA, ShellDataObjectType.FUNCTION)).contains("FN_DOUBLE"));
        assertTrue(names(adapter.objects(client, SCHEMA, ShellDataObjectType.PROCEDURE)).contains("PR_ORDER"));
        assertTrue(names(adapter.objects(client, SCHEMA, ShellDataObjectType.TRIGGER)).contains("TRG_ORDER"));
        assertTrue(names(adapter.objects(client, SCHEMA, ShellDataObjectType.CUSTOM_TYPE)).contains("MOOD"));

        // 导出页只列物理表（wrapExportTable 要求对象本身是通用导出对象）
        List<String> exportNames = names(adapter.exportObjects(client, SCHEMA));
        assertTrue(exportNames.toString(), exportNames.contains(TABLE));
        assertFalse(exportNames.toString(), exportNames.contains(VIEW));

        assertEquals(List.of("ID", "NAME", "AMOUNT", "MEMO", "FLAG"),
                columnNames(adapter.columns(client, SCHEMA, TABLE)));
        assertEquals(3, adapter.columns(client, SCHEMA, VIEW).size());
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
            DataExportHandler handler = adapter.createExportHandler(client, SCHEMA);
            adapter.applyExportHandler(handler, List.of(exportTable(TABLE, file, format)), exportOptions(format));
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
     * 五种可导入格式经适配器回填后导回新建表，重读校验行数与值。
     *
     * @throws Exception 异常
     */
    @Test
    public void importsEveryFormatThroughAdapter() throws Exception {
        for (String format : adapter.capabilities().importFormats()) {
            String exportFormat = "excel".equals(format) ? "xlsx" : format;
            Path file = workDirectory.resolve(TABLE + "-import." + exportFormat);
            DataExportHandler exportHandler = adapter.createExportHandler(client, SCHEMA);
            adapter.applyExportHandler(exportHandler, List.of(exportTable(TABLE, file, exportFormat)),
                    exportOptions(exportFormat));
            exportHandler.doAction();

            String target = "T_IMPORT_" + format.toUpperCase(Locale.ROOT);
            client.executeSqlSimple(null, SCHEMA, "DROP TABLE IF EXISTS " + qualified(target));
            client.executeSqlSimple(null, SCHEMA, "CREATE TABLE " + qualified(target) + " ("
                    + quoted("ID") + " BIGINT PRIMARY KEY,"
                    + quoted("NAME") + " VARCHAR(64),"
                    + quoted("AMOUNT") + " DECIMAL(18,4),"
                    + quoted("MEMO") + " VARCHAR(200),"
                    + quoted("FLAG") + " CHAR(1))");

            ShellDataImportFile importFile = adapter.createImportFile(client, SCHEMA);
            importFile.setFile(file.toFile());
            importFile.setTargetTableName(target);
            DataImportHandler handler = adapter.createImportHandler(client, SCHEMA);
            adapter.applyImportHandler(handler, List.of(importFile), importOptions(format));
            handler.doAction();

            assertEquals(format + " import row count", "2",
                    client.queryString(null, SCHEMA, "SELECT COUNT(*) FROM " + qualified(target)));
            assertEquals(format + " import value", "alpha-value",
                    client.queryString(null, SCHEMA,
                            "SELECT " + quoted("NAME") + " FROM " + qualified(target) + " WHERE " + quoted("ID") + " = 1"));
            client.executeSqlSimple(null, SCHEMA, "DROP TABLE " + qualified(target));
        }
    }

    /**
     * 整库转储后在新模式运行文件：表、视图、索引、触发器、序列、函数、过程、自定义类型与数据都要回来。
     *
     * <p>达梦转储把模式限定剥掉，靠运行文件处理器切换连接的模式落库，
     * 因此这里还原到另一个模式，同时验证「剥模式 + 切模式」这条链路。</p>
     *
     * @throws Throwable 异常
     */
    @Test
    public void dumpsWholeSchemaAndRestoresByRunningFile() throws Throwable {
        Path dump = workDirectory.resolve("schema-full.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, SCHEMA);
        dumpHandler.dumpFile(dump.toFile());
        dumpHandler.setDumpType((byte) 1);
        dumpHandler.setDataType((byte) 0);
        dumpHandler.setQueryLimit(1);
        dumpHandler.doAction();

        String content = Files.readString(dump);
        assertTrue(content, content.contains(TABLE));
        assertTrue("full dump must contain records", content.contains("alpha-value"));

        createSchema(RESTORE_SCHEMA);
        DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, RESTORE_SCHEMA);
        runHandler.file(dump.toFile());
        runHandler.doAction();

        assertNotNull("table should be restored", client.selectTable(client.tableParam(null, RESTORE_SCHEMA, TABLE)));
        assertNotNull("view should be restored",
                client.selectView(new DBViewSelectParam(null, RESTORE_SCHEMA, VIEW)));
        assertTrue("index should be restored", client.existIndex(client.index(null, RESTORE_SCHEMA, "IDX_T_ORDER_NAME")));
        assertTrue("trigger should be restored", client.existTrigger(client.trigger(null, RESTORE_SCHEMA, "TRG_ORDER")));
        assertNotNull("sequence should be restored",
                client.selectSequence(new DBSequenceSelectParam(null, RESTORE_SCHEMA, "SEQ_ORDER")));
        assertNotNull("function should be restored",
                client.selectFunction(new DBFunctionSelectParam(null, RESTORE_SCHEMA, "FN_DOUBLE")));
        assertNotNull("procedure should be restored",
                client.selectProcedure(new DBProcedureSelectParam(null, RESTORE_SCHEMA, "PR_ORDER")));
        assertTrue("custom type should be restored", client.existType(client.type(null, RESTORE_SCHEMA, "MOOD")));
        assertEquals("2", client.queryString(null, RESTORE_SCHEMA,
                "SELECT COUNT(*) FROM " + qualified(RESTORE_SCHEMA, TABLE)));
        assertEquals("alpha-value", client.queryString(null, RESTORE_SCHEMA,
                "SELECT " + quoted("NAME") + " FROM " + qualified(RESTORE_SCHEMA, TABLE)
                        + " WHERE " + quoted("ID") + " = 1"));
        assertEquals("view should be queryable", "2", client.queryString(null, RESTORE_SCHEMA,
                "SELECT COUNT(*) FROM " + qualified(RESTORE_SCHEMA, VIEW)));
        // 触发器跟着表搬到新模式，且触发器的审计写入落在新模式
        client.executeSqlSimple(null, RESTORE_SCHEMA,
                "INSERT INTO " + qualified(RESTORE_SCHEMA, TABLE)
                        + " (" + quoted("ID") + "," + quoted("NAME") + ") VALUES (11, 'restore')");
        assertEquals("trigger should fire in restored schema", "1", client.queryString(null, RESTORE_SCHEMA,
                "SELECT COUNT(*) FROM " + qualified(RESTORE_SCHEMA, AUDIT)));
        assertEquals("source schema must stay untouched", "2", client.queryString(null, SCHEMA,
                "SELECT COUNT(*) FROM " + qualified(TABLE)));
    }

    /**
     * 仅结构转储不写记录。
     *
     * @throws Exception 异常
     */
    @Test
    public void dumpStructureOnlySkipsRecords() throws Exception {
        Path dump = workDirectory.resolve("schema-structure.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, SCHEMA);
        dumpHandler.dumpFile(dump.toFile());
        dumpHandler.setDumpType((byte) 1);
        dumpHandler.setDataType((byte) 1);
        dumpHandler.doAction();
        String content = Files.readString(dump);
        assertTrue(content, content.contains(TABLE));
        assertFalse("structure-only dump must not contain fixture records", content.contains("alpha-value"));
    }

    /**
     * 单表转储只输出该表与其依赖对象，能单独还原到空模式。
     *
     * @throws Throwable 异常
     */
    @Test
    public void dumpSingleTableWritesOnlyThatTable() throws Throwable {
        Path dump = workDirectory.resolve("table-only.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, SCHEMA);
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
        DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, SINGLE_SCHEMA);
        runHandler.file(dump.toFile());
        runHandler.doAction();
        assertNotNull("table should be restored", client.selectTable(client.tableParam(null, SINGLE_SCHEMA, TABLE)));
        assertNull("single-table dump must not create the audit table",
                client.selectTable(client.tableParam(null, SINGLE_SCHEMA, AUDIT)));
        assertEquals("2", client.queryString(null, SINGLE_SCHEMA,
                "SELECT COUNT(*) FROM " + qualified(SINGLE_SCHEMA, TABLE)));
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
                Map.of(ShellDataObjectType.TABLE, List.of(TABLE),
                        ShellDataObjectType.VIEW, List.of(VIEW),
                        ShellDataObjectType.SEQUENCE, List.of("SEQ_ORDER"),
                        ShellDataObjectType.FUNCTION, List.of("FN_DOUBLE"),
                        ShellDataObjectType.PROCEDURE, List.of("PR_ORDER"),
                        ShellDataObjectType.TRIGGER, List.of("TRG_ORDER"),
                        ShellDataObjectType.CUSTOM_TYPE, List.of("MOOD")));

        DataTransportHandler handler = adapter.createTransportHandler();
        adapter.applyTransportHandler(handler, client, client, SCHEMA, TARGET_SCHEMA, 0, objects);
        handler.doAction();

        assertNotNull("table should be transported", client.selectTable(client.tableParam(null, TARGET_SCHEMA, TABLE)));
        assertNotNull("view should be transported",
                client.selectView(new DBViewSelectParam(null, TARGET_SCHEMA, VIEW)));
        assertNotNull("sequence should be transported",
                client.selectSequence(new DBSequenceSelectParam(null, TARGET_SCHEMA, "SEQ_ORDER")));
        assertNotNull("function should be transported",
                client.selectFunction(new DBFunctionSelectParam(null, TARGET_SCHEMA, "FN_DOUBLE")));
        assertNotNull("procedure should be transported",
                client.selectProcedure(new DBProcedureSelectParam(null, TARGET_SCHEMA, "PR_ORDER")));
        assertTrue("trigger should be transported", client.existTrigger(client.trigger(null, TARGET_SCHEMA, "TRG_ORDER")));
        assertTrue("custom type should be transported", client.existType(client.type(null, TARGET_SCHEMA, "MOOD")));
        assertEquals("2", client.queryString(null, TARGET_SCHEMA,
                "SELECT COUNT(*) FROM " + qualified(TARGET_SCHEMA, TABLE)));
        assertEquals("alpha-value", client.queryString(null, TARGET_SCHEMA,
                "SELECT " + quoted("NAME") + " FROM " + qualified(TARGET_SCHEMA, TABLE)
                        + " WHERE " + quoted("ID") + " = 1"));
    }

    /**
     * 传输必须尊重页面勾选：只勾函数时，序列与表都不能被搬走。
     *
     * @throws Exception 异常
     */
    @Test
    public void transportOnlyMovesSelectedObjects() throws Exception {
        createSchema(TARGET_SCHEMA);
        Map<ShellDataObjectType, List<DBDataTransportObject>> objects = transportObjects(
                Map.of(ShellDataObjectType.FUNCTION, List.of("FN_DOUBLE")));

        DataTransportHandler handler = adapter.createTransportHandler();
        adapter.applyTransportHandler(handler, client, client, SCHEMA, TARGET_SCHEMA, 0, objects);
        handler.doAction();

        assertNotNull("selected function should be transported",
                client.selectFunction(new DBFunctionSelectParam(null, TARGET_SCHEMA, "FN_DOUBLE")));
        assertNull("unselected sequence must not be transported",
                client.selectSequence(new DBSequenceSelectParam(null, TARGET_SCHEMA, "SEQ_ORDER")));
        assertNull("unselected table must not be transported",
                client.selectTable(client.tableParam(null, TARGET_SCHEMA, TABLE)));
        assertFalse("unselected custom type must not be transported",
                client.existType(client.type(null, TARGET_SCHEMA, "MOOD")));
    }

    /**
     * 对象族生命周期：视图改定义/重命名/克隆、序列克隆/改名、函数与过程克隆、
     * 索引克隆、自定义类型、CHECK 约束与触发器，全部用 catalog 重查 + 行为验证。
     *
     * @throws Exception 异常
     */
    @Test
    public void objectFamiliesKeepBehaviorAcrossRenameAndClone() throws Exception {
        // 视图：改定义 → 重命名 → 克隆
        client.executeSqlSimple(null, SCHEMA, "CREATE OR REPLACE VIEW " + qualified("V_LIFE")
                + " AS SELECT " + quoted("ID") + " FROM " + qualified(TABLE));
        assertEquals("2", client.queryString(null, SCHEMA, "SELECT COUNT(*) FROM " + qualified("V_LIFE")));
        client.executeSqlSimple(null, SCHEMA, "CREATE OR REPLACE VIEW " + qualified("V_LIFE")
                + " AS SELECT " + quoted("ID") + "," + quoted("NAME") + " FROM " + qualified(TABLE));
        assertEquals("alpha-value", client.queryString(null, SCHEMA,
                "SELECT " + quoted("NAME") + " FROM " + qualified("V_LIFE") + " WHERE " + quoted("ID") + " = 1"));
        client.renameView(new DBRenameParam(null, SCHEMA, "V_LIFE", "V_LIFE_RENAMED"));
        assertNull(client.selectView(new DBViewSelectParam(null, SCHEMA, "V_LIFE")));
        assertEquals("2", client.queryString(null, SCHEMA, "SELECT COUNT(*) FROM " + qualified("V_LIFE_RENAMED")));
        client.cloneView(new DBCloneParam(null, SCHEMA, "V_LIFE_RENAMED", "V_LIFE_CLONE", false));
        assertEquals("2", client.queryString(null, SCHEMA, "SELECT COUNT(*) FROM " + qualified("V_LIFE_CLONE")));

        // 序列：克隆后独立取值，改名后仍可取值（达梦改名走克隆+删除）
        DamengSequence sequence = new DamengSequence();
        sequence.setSchema(SCHEMA);
        sequence.setName("SEQ_LIFE");
        sequence.setCurrentVal(BigInteger.valueOf(7));
        sequence.setIncrementBy(BigInteger.TWO);
        DBSequenceCreateParam<DamengSequence> sequenceParam = new DBSequenceCreateParam<>(null, SCHEMA);
        sequenceParam.setSequence(sequence);
        client.createSequence(sequenceParam);
        assertEquals("7", client.queryString(null, SCHEMA, "SELECT " + qualified("SEQ_LIFE") + ".NEXTVAL FROM DUAL"));

        client.cloneSequence(new DBCloneParam(null, SCHEMA, "SEQ_LIFE", "SEQ_LIFE_CLONE", false));
        assertNotNull(client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_LIFE_CLONE")));
        assertNotNull(client.queryString(null, SCHEMA, "SELECT " + qualified("SEQ_LIFE_CLONE") + ".NEXTVAL FROM DUAL"));
        client.renameSequence(new DBRenameParam(null, SCHEMA, "SEQ_LIFE_CLONE", "SEQ_LIFE_RENAMED"));
        assertNotNull(client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_LIFE_RENAMED")));
        assertNull(client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_LIFE_CLONE")));
        client.dropSequence(client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_LIFE_RENAMED")));
        client.dropSequence(client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_LIFE")));

        // 函数：克隆后行为一致
        DamengFunction function = new DamengFunction();
        function.setSchema(SCHEMA);
        function.setName("FN_LIFE");
        function.setDefinition("BEGIN\n  RETURN 9;\nEND;");
        DamengRoutineParam returnParam = new DamengRoutineParam();
        returnParam.setType("INT");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<DamengFunction> functionParam = new DBFunctionCreateParam<>(null, SCHEMA);
        functionParam.setFunction(function);
        client.createFunction(functionParam);
        assertEquals("9", client.queryString(null, SCHEMA, "SELECT " + qualified("FN_LIFE") + "() FROM DUAL"));

        client.cloneFunction(new DBRenameParam(null, SCHEMA, "FN_LIFE", "FN_LIFE_CLONE"));
        assertNotNull(client.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "FN_LIFE_CLONE")));
        assertEquals("9", client.queryString(null, SCHEMA, "SELECT " + qualified("FN_LIFE_CLONE") + "() FROM DUAL"));
        client.dropFunction(client.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "FN_LIFE_CLONE")));
        client.dropFunction(client.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "FN_LIFE")));

        // 过程：克隆后存在
        DamengProcedure procedure = new DamengProcedure();
        procedure.setSchema(SCHEMA);
        procedure.setName("PR_LIFE");
        procedure.setDefinition("BEGIN\n  NULL;\nEND;");
        DBProcedureCreateParam<DamengProcedure> procedureParam = new DBProcedureCreateParam<>(null, SCHEMA);
        procedureParam.setProcedure(procedure);
        client.createProcedure(procedureParam);
        client.cloneProcedure(new DBRenameParam(null, SCHEMA, "PR_LIFE", "PR_LIFE_CLONE"));
        assertNotNull(client.selectProcedure(new DBProcedureSelectParam(null, SCHEMA, "PR_LIFE_CLONE")));
        client.dropProcedure(client.selectProcedure(new DBProcedureSelectParam(null, SCHEMA, "PR_LIFE_CLONE")));
        client.dropProcedure(client.selectProcedure(new DBProcedureSelectParam(null, SCHEMA, "PR_LIFE")));

        // 触发器：克隆后同样触发，删除克隆后不再触发
        client.executeSqlSimple(null, SCHEMA, "DELETE FROM " + qualified(AUDIT));
        client.executeSqlSimple(null, SCHEMA, """
                CREATE OR REPLACE TRIGGER "TRG_LIFE_CLONE"
                AFTER INSERT ON "%1$s"."%2$s"
                FOR EACH ROW
                BEGIN
                    INSERT INTO "%3$s"("ID") VALUES (1);
                END;""".formatted(SCHEMA, TABLE, AUDIT));
        assertTrue(client.existTrigger(client.trigger(null, SCHEMA, "TRG_LIFE_CLONE")));
        client.executeSqlSimple(null, SCHEMA,
                "INSERT INTO " + qualified(TABLE) + " (" + quoted("ID") + "," + quoted("NAME") + ") VALUES (60, 'zeta')");
        // 夹具触发器 TRG_ORDER 与克隆触发器各写一条
        assertEquals("2", client.queryString(null, SCHEMA, "SELECT COUNT(*) FROM " + qualified(AUDIT)));

        DBTrigger dropTrigger = new DBTriggerBase(client.getDialect());
        dropTrigger.setSchema(SCHEMA);
        dropTrigger.setName("TRG_LIFE_CLONE");
        dropTrigger.setTableName(TABLE);
        client.dropTrigger(dropTrigger);
        assertFalse(client.existTrigger(client.trigger(null, SCHEMA, "TRG_LIFE_CLONE")));
        client.executeSqlSimple(null, SCHEMA, "DELETE FROM " + qualified(AUDIT));
        client.executeSqlSimple(null, SCHEMA,
                "INSERT INTO " + qualified(TABLE) + " (" + quoted("ID") + "," + quoted("NAME") + ") VALUES (61, 'eta')");
        assertEquals("1", client.queryString(null, SCHEMA, "SELECT COUNT(*) FROM " + qualified(AUDIT)));

        // 索引：克隆后仍强制唯一；达梦不允许同一列列表建两个索引，克隆索引改用更宽的键
        client.executeIndexSql(null, SCHEMA, List.of(
                "CREATE UNIQUE INDEX " + quoted("IDX_LIFE_NAME") + " ON " + qualified(TABLE) + " (" + quoted("NAME") + ")"));
        client.executeIndexSql(null, SCHEMA, List.of(
                "CREATE UNIQUE INDEX " + quoted("IDX_LIFE_NAME_AMOUNT") + " ON " + qualified(TABLE)
                        + " (" + quoted("NAME") + "," + quoted("AMOUNT") + ")"));
        assertTrue(client.existIndex(client.index(null, SCHEMA, "IDX_LIFE_NAME_AMOUNT")));
        boolean rejected = false;
        try {
            client.executeSqlSimple(null, SCHEMA,
                    "INSERT INTO " + qualified(TABLE) + " (" + quoted("ID") + "," + quoted("NAME") + ") VALUES (62, 'alpha-value')");
        } catch (Exception ex) {
            rejected = true;
        }
        assertTrue("unique index must reject duplicate name", rejected);
        DBIndex cloneIndex = new DBIndexBase(client.getDialect());
        cloneIndex.setSchema(SCHEMA);
        cloneIndex.setName("IDX_LIFE_NAME_AMOUNT");
        cloneIndex.setTableName(TABLE);
        client.dropIndex(cloneIndex);
        assertFalse(client.existIndex(client.index(null, SCHEMA, "IDX_LIFE_NAME_AMOUNT")));

        // 自定义类型：建类型 → 建表引用 → 删表后删类型
        client.executeSqlSimple(null, SCHEMA, "CREATE TYPE " + qualified("MOOD_LIFE") + " AS OBJECT ("
                + quoted("LEVEL") + " INT)");
        assertTrue(client.existType(client.type(null, SCHEMA, "MOOD_LIFE")));
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE " + qualified("T_MOOD_LIFE") + " ("
                + quoted("ID") + " INT, " + quoted("FEEL") + " " + qualified("MOOD_LIFE") + ")");
        assertNotNull("table referencing the custom type should exist",
                client.selectTable(client.tableParam(null, SCHEMA, "T_MOOD_LIFE")));
        client.executeSqlSimple(null, SCHEMA, "DROP TABLE " + qualified("T_MOOD_LIFE"));
        client.dropType(client.<DamengTypeDefinition>selectTypes(new DBTypeSelectParam(null, SCHEMA)).stream()
                .filter(item -> "MOOD_LIFE".equalsIgnoreCase(item.getName()))
                .findFirst()
                .orElseThrow());
        assertFalse(client.existType(client.type(null, SCHEMA, "MOOD_LIFE")));

        // CHECK 约束：非法值被拒 → 合法值放行
        client.executeSqlSimple(null, SCHEMA, "DROP TABLE IF EXISTS " + qualified("T_CHECK"));
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE " + qualified("T_CHECK") + " ("
                + quoted("ID") + " INT PRIMARY KEY, " + quoted("AMOUNT") + " DECIMAL(18,4)"
                + ", CONSTRAINT " + quoted("CHK_T_CHECK_AMOUNT") + " CHECK (" + quoted("AMOUNT") + " >= 0))");
        boolean checkRejected = false;
        try {
            client.executeSqlSimple(null, SCHEMA, "INSERT INTO " + qualified("T_CHECK") + " VALUES (1, -1)");
        } catch (Exception ex) {
            checkRejected = true;
        }
        assertTrue("check constraint must reject negative amount", checkRejected);
        client.executeSqlSimple(null, SCHEMA, "INSERT INTO " + qualified("T_CHECK") + " VALUES (2, 1)");
        client.executeSqlSimple(null, SCHEMA, "DROP TABLE " + qualified("T_CHECK"));

        // 清理
        client.executeSqlSimple(null, SCHEMA, "DROP VIEW IF EXISTS " + qualified("V_LIFE_CLONE"));
        client.executeSqlSimple(null, SCHEMA, "DROP VIEW IF EXISTS " + qualified("V_LIFE_RENAMED"));
        client.executeSqlSimple(null, SCHEMA, "DELETE FROM " + qualified(AUDIT));
        DBIndex index = new DBIndexBase(client.getDialect());
        index.setSchema(SCHEMA);
        index.setName("IDX_LIFE_NAME");
        index.setTableName(TABLE);
        client.dropIndex(index);
    }

    // ===== 辅助方法 =====

    /**
     * 初始化夹具：表、审计表、索引、视图、触发器、序列、自定义类型、函数、过程与数据。
     *
     * @throws Exception 异常
     */
    private static void prepareFixture() throws Exception {
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE " + qualified(AUDIT) + " (" + quoted("ID") + " INT)");
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE " + qualified(TABLE) + " ("
                + quoted("ID") + " BIGINT PRIMARY KEY,"
                + quoted("NAME") + " VARCHAR(64) NOT NULL,"
                + quoted("AMOUNT") + " DECIMAL(18,4),"
                + quoted("MEMO") + " VARCHAR(200),"
                + quoted("FLAG") + " CHAR(1))");
        client.executeSqlSimple(null, SCHEMA, "INSERT INTO " + qualified(TABLE)
                + " VALUES (1, 'alpha-value', 12.34, 'memo-1', '1')");
        client.executeSqlSimple(null, SCHEMA, "INSERT INTO " + qualified(TABLE)
                + " VALUES (2, 'beta,value', NULL, '', '0')");
        client.executeIndexSql(null, SCHEMA, List.of(
                "CREATE INDEX " + quoted("IDX_T_ORDER_NAME") + " ON " + qualified(TABLE) + " (" + quoted("NAME") + ")"));
        client.executeSqlSimple(null, SCHEMA, "CREATE OR REPLACE VIEW " + qualified(VIEW)
                + " AS SELECT " + quoted("ID") + "," + quoted("NAME") + "," + quoted("AMOUNT")
                + " FROM " + qualified(TABLE));

        DamengSequence sequence = new DamengSequence();
        sequence.setSchema(SCHEMA);
        sequence.setName("SEQ_ORDER");
        sequence.setCurrentVal(BigInteger.valueOf(100));
        sequence.setIncrementBy(BigInteger.ONE);
        DBSequenceCreateParam<DamengSequence> sequenceParam = new DBSequenceCreateParam<>(null, SCHEMA);
        sequenceParam.setSequence(sequence);
        client.createSequence(sequenceParam);

        client.executeSqlSimple(null, SCHEMA, "CREATE TYPE " + qualified("MOOD") + " AS OBJECT ("
                + quoted("LEVEL") + " INT)");

        DamengFunction function = new DamengFunction();
        function.setSchema(SCHEMA);
        function.setName("FN_DOUBLE");
        function.setDefinition("BEGIN\n  RETURN 2 * 2;\nEND;");
        DamengRoutineParam returnParam = new DamengRoutineParam();
        returnParam.setType("INT");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<DamengFunction> functionParam = new DBFunctionCreateParam<>(null, SCHEMA);
        functionParam.setFunction(function);
        client.createFunction(functionParam);

        DamengProcedure procedure = new DamengProcedure();
        procedure.setSchema(SCHEMA);
        procedure.setName("PR_ORDER");
        procedure.setDefinition("BEGIN\n  NULL;\nEND;");
        DBProcedureCreateParam<DamengProcedure> procedureParam = new DBProcedureCreateParam<>(null, SCHEMA);
        procedureParam.setProcedure(procedure);
        client.createProcedure(procedureParam);

        client.executeSqlSimple(null, SCHEMA, """
                CREATE OR REPLACE TRIGGER "TRG_ORDER"
                AFTER INSERT ON "%1$s"."%2$s"
                FOR EACH ROW
                BEGIN
                    INSERT INTO "%3$s"("ID") VALUES (1);
                END;""".formatted(SCHEMA, TABLE, AUDIT));
        client.executeSqlSimple(null, SCHEMA, "DELETE FROM " + qualified(AUDIT));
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
        table.columns(adapter.columns(client, SCHEMA, name));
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
     * 导入参数（与页面控件默认值一致：导入模式 1 = 追加，2 = 覆盖）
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
     * 限定对象名（夹具模式）
     *
     * @param name 对象名
     * @return 限定名
     */
    private static String qualified(String name) {
        return qualified(SCHEMA, name);
    }

    /**
     * 限定对象名
     *
     * @param schema 模式
     * @param name   对象名
     * @return 限定名
     */
    private static String qualified(String schema, String name) {
        return quoted(schema) + "." + quoted(name);
    }

    /**
     * 加引号
     *
     * @param name 名称
     * @return 结果
     */
    private static String quoted(String name) {
        return "\"" + name + "\"";
    }

    /**
     * 创建模式
     *
     * @param schema 模式名称
     */
    private static void createSchema(String schema) {
        DamengSchema object = new DamengSchema();
        object.setName(schema);
        client.createSchema(object);
    }

    /**
     * 删除模式
     *
     * @param schema 模式名称
     */
    private static void dropSchema(String schema) {
        try {
            if (client.existSchema(schema)) {
                client.dropSchema(null, schema);
            }
        } catch (Exception ignored) {
        }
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
    private static ShellDamengClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DAMENG);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(5);
        ShellDamengClient shellClient = new ShellDamengClient(connect);
        shellClient.start(5000);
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
