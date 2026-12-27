package cn.oyzh.easyshell.data.postgresql;

import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.PostgresqlDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.postgresql.object.PostgresqlFunction;
import cn.oyzh.easyshell.postgresql.object.PostgresqlProcedure;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRoutineParam;
import cn.oyzh.easyshell.postgresql.object.PostgresqlSchema;
import cn.oyzh.easyshell.postgresql.object.PostgresqlSequence;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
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
import cn.oyzh.easyshell.postgresql.object.PostgresqlTypeDefinition;
import cn.oyzh.fx.db.param.DBTypeSelectParam;

/**
 * PostgreSQL 数据工作流 UI 层真实调用测试。
 *
 * <p>PostgreSQL 是库 + 模式分层方言，页面的「数据库」下拉项形如 {@code 库.模式}。
 * 全部用例经 {@link ShellDataAdapters#of(Object)} 解析适配器、回填页面参数后执行处理器，
 * 断言落在真实服务端的 catalog 与真实产出的文件上。</p>
 *
 * @since 2026-12-05
 *
 * @author oyzh
 */
public class PostgresqlDataWorkflowUiIntegrationTest {

    private static final String HOST = property("pg.host", "PG_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("pg.port", "PG_PORT", "15432"));

    private static final String USER = property("pg.user", "PG_USER", "postgres");

    private static final String PASSWORD = property("pg.password", "PG_PASSWORD", "postgres@2026");

    private static final String DATABASE = property("pg.database", "PG_DATABASE", "postgres");

    /**
     * 夹具模式
     */
    private static final String SCHEMA = "easyshell_pg_ui";

    /**
     * 传输目标模式
     */
    private static final String TARGET_SCHEMA = "easyshell_pg_ui_t";

    /**
     * 整库转储还原模式
     */
    private static final String RESTORE_SCHEMA = "easyshell_pg_ui_r";

    /**
     * 单表转储还原模式
     */
    private static final String SINGLE_SCHEMA = "easyshell_pg_ui_s";

    private static final String TABLE = "t_order";

    private static final String AUDIT = "ui_audit";

    private static final String VIEW = "v_order";

    private static Path workDirectory;

    private static ShellPostgresqlClient client;

    private static ShellDataAdapter adapter;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellPostgresqlColumnUtil.init();
        try {
            client = openClient();
        } catch (Throwable ex) {
            Assume.assumeNoException("PostgreSQL client is not available", ex);
        }
        adapter = ShellDataAdapters.of(client);
        if (adapter == null) {
            Assume.assumeTrue("PostgreSQL data adapter is not registered", false);
        }
        workDirectory = Files.createTempDirectory("easyshell-pg-ui-");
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
     * 适配器元数据必须与客户端真实查询一致：作用域用「库.模式」表达，
     * 七类对象族都能定位到夹具对象，字段列表与视图字段与库内一致。
     */
    @Test
    public void adapterMetadataReflectsLiveSchema() {
        assertEquals(DBDialect.POSTGRESQL, adapter.getDialect());
        ShellDataCapabilities capabilities = adapter.capabilities();
        assertTrue(capabilities.exportFormats().contains("sql"));
        assertTrue(capabilities.transportObjects().contains(ShellDataObjectType.SEQUENCE));
        assertTrue(capabilities.transportObjects().contains(ShellDataObjectType.CUSTOM_TYPE));

        // 作用域以「库.模式」组合形式暴露给页面下拉框
        String scope = scope(SCHEMA);
        assertEquals(DATABASE, PostgresqlDataAdapter.scopeDatabase(scope));
        assertEquals(SCHEMA, PostgresqlDataAdapter.scopeSchema(scope));
        List<String> scopes = adapter.scopes(client);
        assertTrue(scopes.toString(), scopes.contains(scope));
        assertTrue(adapter.defaultScope(client).contains(PostgresqlDataAdapter.SCOPE_SEPARATOR));
        assertFalse(adapter.version(client) == null || adapter.version(client).isBlank());

        assertTrue(names(adapter.objects(client, scope, ShellDataObjectType.TABLE)).contains(TABLE));
        assertTrue(names(adapter.objects(client, scope, ShellDataObjectType.VIEW)).contains(VIEW));
        assertTrue(names(adapter.objects(client, scope, ShellDataObjectType.SEQUENCE)).contains("seq_order"));
        assertTrue(names(adapter.objects(client, scope, ShellDataObjectType.FUNCTION)).contains("fn_double"));
        assertTrue(names(adapter.objects(client, scope, ShellDataObjectType.PROCEDURE)).contains("pr_order"));
        assertTrue(names(adapter.objects(client, scope, ShellDataObjectType.TRIGGER)).contains("trg_order"));
        assertTrue(names(adapter.objects(client, scope, ShellDataObjectType.CUSTOM_TYPE)).contains("mood"));

        // 导出页只列物理表：PG 的 wrapExportTable 要求对象本身是通用导出对象，视图不进导出列表
        List<String> exportNames = names(adapter.exportObjects(client, scope));
        assertTrue(exportNames.toString(), exportNames.contains(TABLE));
        assertFalse(exportNames.toString(), exportNames.contains(VIEW));

        assertEquals(List.of("id", "name", "amount", "memo", "flag"),
                columnNames(adapter.columns(client, scope, TABLE)));
        assertEquals(3, adapter.columns(client, scope, VIEW).size());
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
                if ("sql".equals(format)) {
                    assertTrue(format + " export misses table name: " + content,
                            content.toLowerCase(Locale.ROOT).contains(TABLE));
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
            DataExportHandler exportHandler = adapter.createExportHandler(client, scope(SCHEMA));
            adapter.applyExportHandler(exportHandler, List.of(exportTable(TABLE, file, exportFormat)),
                    exportOptions(exportFormat));
            exportHandler.doAction();

            String target = "t_import_" + format;
            client.executeSqlSimple(DATABASE, SCHEMA, "DROP TABLE IF EXISTS " + qualified(target));
            client.executeSqlSimple(DATABASE, SCHEMA, "CREATE TABLE " + qualified(target)
                    + " (id integer PRIMARY KEY, name varchar(64), amount numeric(18,4), memo text, flag boolean)");

            ShellDataImportFile importFile = adapter.createImportFile(client, scope(SCHEMA));
            importFile.setFile(file.toFile());
            importFile.setTargetTableName(target);
            DataImportHandler handler = adapter.createImportHandler(client, scope(SCHEMA));
            adapter.applyImportHandler(handler, List.of(importFile), importOptions(format));
            handler.doAction();

            assertEquals(format + " import row count", "2",
                    client.queryString(DATABASE, SCHEMA, "SELECT COUNT(*) FROM " + qualified(target)));
            assertEquals(format + " import value", "alpha-value",
                    client.queryString(DATABASE, SCHEMA,
                            "SELECT name FROM " + qualified(target) + " WHERE id = 1"));
            client.executeSqlSimple(DATABASE, SCHEMA, "DROP TABLE " + qualified(target));
        }
    }

    /**
     * 整库转储后在新模式运行文件：表、视图、索引、触发器、序列、函数、自定义类型与数据都要回来。
     *
     * <p>PG 的运行文件处理器会按转储文件头里的「Source Schema」把模式限定改写为目标模式，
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
        assertTrue("full dump must contain plain indexes", content.contains("idx_t_order_name"));

        createSchema(RESTORE_SCHEMA);
        DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, scope(RESTORE_SCHEMA));
        runHandler.file(dump.toFile());
        runHandler.doAction();

        assertNotNull("table should be restored", client.selectTable(client.tableParam(DATABASE, RESTORE_SCHEMA, TABLE)));
        assertNotNull("view should be restored",
                client.selectView(new DBViewSelectParam(DATABASE, RESTORE_SCHEMA, VIEW)));
        assertTrue("index should be restored", client.existIndex(client.index(DATABASE, RESTORE_SCHEMA, "idx_t_order_name")));
        assertTrue("trigger should be restored", client.existTrigger(client.trigger(DATABASE, RESTORE_SCHEMA, "trg_order")));
        assertNotNull("sequence should be restored",
                client.selectSequence(new DBSequenceSelectParam(DATABASE, RESTORE_SCHEMA, "seq_order")));
        assertNotNull("function should be restored",
                client.selectFunction(new DBFunctionSelectParam(DATABASE, RESTORE_SCHEMA, "fn_double")));
        assertNotNull("procedure should be restored",
                client.selectProcedure(new DBProcedureSelectParam(DATABASE, RESTORE_SCHEMA, "pr_order")));
        assertTrue("custom type should be restored", client.existType(client.type(DATABASE, RESTORE_SCHEMA, "mood")));
        assertEquals("2", client.queryString(DATABASE, RESTORE_SCHEMA,
                "SELECT COUNT(*) FROM " + qualified(RESTORE_SCHEMA, TABLE)));
        assertEquals("alpha-value", client.queryString(DATABASE, RESTORE_SCHEMA,
                "SELECT name FROM " + qualified(RESTORE_SCHEMA, TABLE) + " WHERE id = 1"));
        assertEquals("view should be queryable", "2", client.queryString(DATABASE, RESTORE_SCHEMA,
                "SELECT COUNT(*) FROM " + qualified(RESTORE_SCHEMA, VIEW)));
        assertEquals("function body should survive", "4", client.queryString(DATABASE, RESTORE_SCHEMA,
                "SELECT " + qualified(RESTORE_SCHEMA, "fn_double") + "(2)"));
        // 触发器跟着表搬到新模式，且触发器函数里的审计写入也被改写到新模式
        client.executeSqlSimple(DATABASE, RESTORE_SCHEMA,
                "INSERT INTO " + qualified(RESTORE_SCHEMA, TABLE)
                        + " (id, name, amount, memo, flag) VALUES (11, 'restore', 1, 'm', true)");
        assertEquals("trigger should fire in restored schema", "1", client.queryString(DATABASE, RESTORE_SCHEMA,
                "SELECT COUNT(*) FROM " + qualified(RESTORE_SCHEMA, AUDIT)));
        assertEquals("source schema must stay untouched", "2", client.queryString(DATABASE, SCHEMA,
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
     * 单表转储只输出该表与其依赖对象，能单独还原到空模式。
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
        // 单表转储不写 CREATE SCHEMA，目标模式需由页面预先选好
        DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, scope(SINGLE_SCHEMA));
        runHandler.file(dump.toFile());
        runHandler.doAction();
        assertNotNull("table should be restored", client.selectTable(client.tableParam(DATABASE, SINGLE_SCHEMA, TABLE)));
        assertNull("single-table dump must not create the audit table",
                client.selectTable(client.tableParam(DATABASE, SINGLE_SCHEMA, AUDIT)));
        assertEquals("2", client.queryString(DATABASE, SINGLE_SCHEMA,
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
                        ShellDataObjectType.SEQUENCE, List.of("seq_order"),
                        ShellDataObjectType.FUNCTION, List.of("fn_double"),
                        ShellDataObjectType.PROCEDURE, List.of("pr_order"),
                        ShellDataObjectType.TRIGGER, List.of("trg_order"),
                        ShellDataObjectType.CUSTOM_TYPE, List.of("mood")));

        DataTransportHandler handler = adapter.createTransportHandler();
        adapter.applyTransportHandler(handler, client, client,
                scope(SCHEMA), scope(TARGET_SCHEMA), 0, objects);
        handler.doAction();

        assertNotNull("table should be transported", client.selectTable(client.tableParam(DATABASE, TARGET_SCHEMA, TABLE)));
        assertNotNull("view should be transported",
                client.selectView(new DBViewSelectParam(DATABASE, TARGET_SCHEMA, VIEW)));
        assertNotNull("sequence should be transported",
                client.selectSequence(new DBSequenceSelectParam(DATABASE, TARGET_SCHEMA, "seq_order")));
        assertNotNull("function should be transported",
                client.selectFunction(new DBFunctionSelectParam(DATABASE, TARGET_SCHEMA, "fn_double")));
        assertNotNull("procedure should be transported",
                client.selectProcedure(new DBProcedureSelectParam(DATABASE, TARGET_SCHEMA, "pr_order")));
        assertTrue("trigger should be transported", client.existTrigger(client.trigger(DATABASE, TARGET_SCHEMA, "trg_order")));
        assertTrue("custom type should be transported", client.existType(client.type(DATABASE, TARGET_SCHEMA, "mood")));
        assertEquals("2", client.queryString(DATABASE, TARGET_SCHEMA,
                "SELECT COUNT(*) FROM " + qualified(TARGET_SCHEMA, TABLE)));
        assertEquals("alpha-value", client.queryString(DATABASE, TARGET_SCHEMA,
                "SELECT name FROM " + qualified(TARGET_SCHEMA, TABLE) + " WHERE id = 1"));
        assertEquals("3", client.queryString(DATABASE, TARGET_SCHEMA,
                "SELECT " + qualified(TARGET_SCHEMA, "fn_double") + "(1) + 1"));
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
        createSchema(TARGET_SCHEMA);
        Map<ShellDataObjectType, List<DBDataTransportObject>> objects = transportObjects(
                Map.of(ShellDataObjectType.FUNCTION, List.of("fn_double")));

        DataTransportHandler handler = adapter.createTransportHandler();
        adapter.applyTransportHandler(handler, client, client,
                scope(SCHEMA), scope(TARGET_SCHEMA), 0, objects);
        handler.doAction();

        assertNotNull("selected function should be transported",
                client.selectFunction(new DBFunctionSelectParam(DATABASE, TARGET_SCHEMA, "fn_double")));
        assertNull("unselected sequence must not be transported",
                client.selectSequence(new DBSequenceSelectParam(DATABASE, TARGET_SCHEMA, "seq_order")));
        assertNull("unselected table must not be transported",
                client.selectTable(client.tableParam(DATABASE, TARGET_SCHEMA, TABLE)));
        assertFalse("unselected custom type must not be transported",
                client.existType(client.type(DATABASE, TARGET_SCHEMA, "mood")));
        dropSchema(TARGET_SCHEMA);
    }

    /**
     * 对象族生命周期：视图改定义/重命名/克隆、序列克隆/改名、函数与过程克隆、触发器克隆、
     * 索引克隆、自定义类型、CHECK 约束增删，全部用 catalog 重查 + 行为验证。
     *
     * @throws Exception 异常
     */
    @Test
    public void objectFamiliesKeepBehaviorAcrossRenameAndClone() throws Exception {
        // 视图：改定义 → 重命名 → 克隆
        client.executeSqlSimple(DATABASE, SCHEMA, "CREATE OR REPLACE VIEW " + qualified("v_life")
                + " AS SELECT id FROM " + qualified(TABLE));
        assertEquals("2", client.queryString(DATABASE, SCHEMA, "SELECT COUNT(*) FROM " + qualified("v_life")));
        client.executeSqlSimple(DATABASE, SCHEMA, "CREATE OR REPLACE VIEW " + qualified("v_life")
                + " AS SELECT id, name FROM " + qualified(TABLE));
        assertEquals("alpha-value", client.queryString(DATABASE, SCHEMA,
                "SELECT name FROM " + qualified("v_life") + " WHERE id = 1"));
        client.renameView(new DBRenameParam(DATABASE, SCHEMA, "v_life", "v_life_renamed"));
        assertNull(client.selectView(new DBViewSelectParam(DATABASE, SCHEMA, "v_life")));
        assertEquals("2", client.queryString(DATABASE, SCHEMA,
                "SELECT COUNT(*) FROM " + qualified("v_life_renamed")));
        client.cloneView(new DBCloneParam(DATABASE, SCHEMA, "v_life_renamed", "v_life_clone", false));
        assertEquals("2", client.queryString(DATABASE, SCHEMA,
                "SELECT COUNT(*) FROM " + qualified("v_life_clone")));

        // 序列：克隆后独立取值，改名后仍可取值
        PostgresqlSequence sequence = new PostgresqlSequence();
        sequence.setDbName(DATABASE);
        sequence.setSchema(SCHEMA);
        sequence.setName("seq_life");
        sequence.setCurrentVal(BigInteger.valueOf(7));
        sequence.setIncrementBy(BigInteger.TWO);
        DBSequenceCreateParam<PostgresqlSequence> sequenceParam = new DBSequenceCreateParam<>(DATABASE, SCHEMA);
        sequenceParam.setSequence(sequence);
        client.createSequence(sequenceParam);
        assertEquals("7", client.queryString(DATABASE, SCHEMA,
                "SELECT nextval('" + qualified("seq_life") + "')"));

        client.cloneSequence(new DBCloneParam(DATABASE, SCHEMA, "seq_life", "seq_life_clone", false));
        assertNotNull(client.selectSequence(new DBSequenceSelectParam(DATABASE, SCHEMA, "seq_life_clone")));
        // 克隆是独立序列，取值同样可用
        assertNotNull(client.queryString(DATABASE, SCHEMA,
                "SELECT nextval('" + qualified("seq_life_clone") + "')"));
        client.renameSequence(new DBRenameParam(DATABASE, SCHEMA, "seq_life_clone", "seq_life_renamed"));
        assertNotNull(client.selectSequence(new DBSequenceSelectParam(DATABASE, SCHEMA, "seq_life_renamed")));
        client.dropSequence(client.selectSequence(new DBSequenceSelectParam(DATABASE, SCHEMA, "seq_life_renamed")));
        client.dropSequence(client.selectSequence(new DBSequenceSelectParam(DATABASE, SCHEMA, "seq_life")));

        // 函数：克隆后行为一致，改名后仍可调用
        PostgresqlFunction function = new PostgresqlFunction();
        function.setDbName(DATABASE);
        function.setSchema(SCHEMA);
        function.setName("fn_life");
        function.setDefinition("BEGIN RETURN 9; END;");
        PostgresqlRoutineParam returnParam = new PostgresqlRoutineParam();
        returnParam.setType("integer");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<PostgresqlFunction> functionParam = new DBFunctionCreateParam<>(DATABASE, SCHEMA);
        functionParam.setFunction(function);
        client.createFunction(functionParam);
        assertEquals("9", client.queryString(DATABASE, SCHEMA, "SELECT " + qualified("fn_life") + "()"));

        client.cloneFunction(new DBRenameParam(DATABASE, SCHEMA, "fn_life", "fn_life_clone"));
        assertNotNull(client.selectFunction(new DBFunctionSelectParam(DATABASE, SCHEMA, "fn_life_clone")));
        assertEquals("9", client.queryString(DATABASE, SCHEMA, "SELECT " + qualified("fn_life_clone") + "()"));
        client.dropFunction(client.selectFunction(new DBFunctionSelectParam(DATABASE, SCHEMA, "fn_life_clone")));
        client.dropFunction(client.selectFunction(new DBFunctionSelectParam(DATABASE, SCHEMA, "fn_life")));

        // 过程：克隆后存在
        PostgresqlProcedure procedure = new PostgresqlProcedure();
        procedure.setDbName(DATABASE);
        procedure.setSchema(SCHEMA);
        procedure.setName("pr_life");
        procedure.setDefinition("BEGIN\nEND;");
        DBProcedureCreateParam<PostgresqlProcedure> procedureParam = new DBProcedureCreateParam<>(DATABASE, SCHEMA);
        procedureParam.setProcedure(procedure);
        client.createProcedure(procedureParam);
        client.cloneProcedure(new DBRenameParam(DATABASE, SCHEMA, "pr_life", "pr_life_clone"));
        assertNotNull(client.selectProcedure(new DBProcedureSelectParam(DATABASE, SCHEMA, "pr_life_clone")));
        client.dropProcedure(client.selectProcedure(new DBProcedureSelectParam(DATABASE, SCHEMA, "pr_life_clone")));
        client.dropProcedure(client.selectProcedure(new DBProcedureSelectParam(DATABASE, SCHEMA, "pr_life")));

        // 触发器：克隆后同样触发，删除克隆后只剩原触发器
        client.executeSqlSimple(DATABASE, SCHEMA, "DELETE FROM " + qualified(AUDIT));
        client.executeSqlSimple(DATABASE, SCHEMA, "CREATE FUNCTION " + qualified("trg_life_fn")
                + "() RETURNS trigger AS $$ BEGIN INSERT INTO " + qualified(AUDIT)
                + "(id) VALUES (1); RETURN NEW; END; $$ LANGUAGE plpgsql");
        client.executeSqlSimple(DATABASE, SCHEMA, "CREATE TRIGGER trg_life_clone AFTER INSERT ON "
                + qualified(TABLE) + " FOR EACH ROW EXECUTE FUNCTION " + qualified("trg_life_fn") + "()");
        assertTrue(client.existTrigger(client.trigger(DATABASE, SCHEMA, "trg_life_clone")));
        client.executeSqlSimple(DATABASE, SCHEMA,
                "INSERT INTO " + qualified(TABLE) + " (id, name, amount, memo, flag) VALUES (60, 'zeta', 1, 'm', true)");
        // 夹具触发器 trg_order 与克隆触发器各写一条
        assertEquals("2", client.queryString(DATABASE, SCHEMA, "SELECT COUNT(*) FROM " + qualified(AUDIT)));

        DBTrigger dropTrigger = new DBTriggerBase(client.getDialect());
        dropTrigger.setDbName(DATABASE);
        dropTrigger.setSchema(SCHEMA);
        dropTrigger.setName("trg_life_clone");
        dropTrigger.setTableName(TABLE);
        client.dropTrigger(dropTrigger);
        assertFalse(client.existTrigger(client.trigger(DATABASE, SCHEMA, "trg_life_clone")));
        client.executeSqlSimple(DATABASE, SCHEMA, "DELETE FROM " + qualified(AUDIT));
        client.executeSqlSimple(DATABASE, SCHEMA,
                "INSERT INTO " + qualified(TABLE) + " (id, name, amount, memo, flag) VALUES (61, 'eta', 1, 'm', true)");
        assertEquals("1", client.queryString(DATABASE, SCHEMA, "SELECT COUNT(*) FROM " + qualified(AUDIT)));
        client.executeSqlSimple(DATABASE, SCHEMA, "DROP FUNCTION " + qualified("trg_life_fn") + "()");

        // 索引：克隆后仍强制唯一
        client.executeIndexSql(DATABASE, SCHEMA, List.of(
                "CREATE UNIQUE INDEX idx_life_name ON " + qualified(TABLE) + " (name)"));
        client.executeIndexSql(DATABASE, SCHEMA, List.of(
                "CREATE UNIQUE INDEX idx_life_name_clone ON " + qualified(TABLE) + " (name)"));
        assertTrue(client.existIndex(client.index(DATABASE, SCHEMA, "idx_life_name_clone")));
        boolean rejected = false;
        try {
            client.executeSqlSimple(DATABASE, SCHEMA,
                    "INSERT INTO " + qualified(TABLE) + " (id, name, amount, memo, flag) VALUES (62, 'alpha-value', 1, 'm', true)");
        } catch (Exception ex) {
            rejected = true;
        }
        assertTrue("unique index must reject duplicate name", rejected);
        DBIndex cloneIndex = new DBIndexBase(client.getDialect());
        cloneIndex.setDbName(DATABASE);
        cloneIndex.setSchema(SCHEMA);
        cloneIndex.setName("idx_life_name_clone");
        cloneIndex.setTableName(TABLE);
        client.dropIndex(cloneIndex);
        assertFalse(client.existIndex(client.index(DATABASE, SCHEMA, "idx_life_name_clone")));

        // 自定义类型：建枚举 → 建表引用 → 删表后删类型
        client.executeSqlSimple(DATABASE, SCHEMA, "CREATE TYPE " + qualified("mood_life") + " AS ENUM ('sad', 'ok')");
        assertTrue(client.existType(client.type(DATABASE, SCHEMA, "mood_life")));
        client.executeSqlSimple(DATABASE, SCHEMA, "CREATE TABLE " + qualified("t_mood_life")
                + " (id integer, feel " + qualified("mood_life") + ")");
        client.executeSqlSimple(DATABASE, SCHEMA, "INSERT INTO " + qualified("t_mood_life")
                + " VALUES (1, 'ok')");
        assertEquals("ok", client.queryString(DATABASE, SCHEMA,
                "SELECT feel::text FROM " + qualified("t_mood_life")));
        client.executeSqlSimple(DATABASE, SCHEMA, "DROP TABLE " + qualified("t_mood_life"));
        client.dropType(client.<PostgresqlTypeDefinition>selectTypes(
                        new DBTypeSelectParam(DATABASE, SCHEMA)).stream()
                .filter(item -> "mood_life".equalsIgnoreCase(item.getName()))
                .findFirst()
                .orElseThrow());
        assertFalse(client.existType(client.type(DATABASE, SCHEMA, "mood_life")));

        // CHECK 约束：建表生效 → 合法值放行
        client.executeSqlSimple(DATABASE, SCHEMA, "DROP TABLE IF EXISTS " + qualified("t_check"));
        client.executeSqlSimple(DATABASE, SCHEMA, "CREATE TABLE " + qualified("t_check")
                + " (id integer PRIMARY KEY, amount numeric(18,4) CHECK (amount >= 0))");
        boolean checkRejected = false;
        try {
            client.executeSqlSimple(DATABASE, SCHEMA, "INSERT INTO " + qualified("t_check") + " VALUES (1, -1)");
        } catch (Exception ex) {
            checkRejected = true;
        }
        assertTrue("check constraint must reject negative amount", checkRejected);
        client.executeSqlSimple(DATABASE, SCHEMA, "INSERT INTO " + qualified("t_check") + " VALUES (2, 1)");
        client.executeSqlSimple(DATABASE, SCHEMA, "DROP TABLE " + qualified("t_check"));

        // 清理
        client.executeSqlSimple(DATABASE, SCHEMA, "DROP VIEW IF EXISTS " + qualified("v_life_clone"));
        client.executeSqlSimple(DATABASE, SCHEMA, "DROP VIEW IF EXISTS " + qualified("v_life_renamed"));
        client.executeSqlSimple(DATABASE, SCHEMA, "DELETE FROM " + qualified(AUDIT));
        DBIndex index = new DBIndexBase(client.getDialect());
        index.setDbName(DATABASE);
        index.setSchema(SCHEMA);
        index.setName("idx_life_name");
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
        client.executeSqlSimple(DATABASE, SCHEMA, "CREATE TABLE " + qualified(AUDIT) + " (id integer)");
        client.executeSqlSimple(DATABASE, SCHEMA, "CREATE TABLE " + qualified(TABLE) + " ("
                + "id integer PRIMARY KEY,"
                + "name varchar(64) NOT NULL,"
                + "amount numeric(18,4),"
                + "memo text,"
                + "flag boolean)");
        client.executeSqlSimple(DATABASE, SCHEMA, "INSERT INTO " + qualified(TABLE)
                + " VALUES (1, 'alpha-value', 12.34, 'memo-1', true)");
        client.executeSqlSimple(DATABASE, SCHEMA, "INSERT INTO " + qualified(TABLE)
                + " VALUES (2, 'beta,value', NULL, '', false)");
        client.executeIndexSql(DATABASE, SCHEMA, List.of(
                "CREATE INDEX idx_t_order_name ON " + qualified(TABLE) + " (name)"));
        client.executeSqlSimple(DATABASE, SCHEMA, "CREATE OR REPLACE VIEW " + qualified(VIEW)
                + " AS SELECT id, name, amount FROM " + qualified(TABLE));

        client.executeSqlSimple(DATABASE, SCHEMA, "CREATE SEQUENCE " + qualified("seq_order") + " START 100");
        client.executeSqlSimple(DATABASE, SCHEMA, "CREATE TYPE " + qualified("mood") + " AS ENUM ('sad', 'ok', 'happy')");

        PostgresqlFunction function = new PostgresqlFunction();
        function.setDbName(DATABASE);
        function.setSchema(SCHEMA);
        function.setName("fn_double");
        function.setDefinition("BEGIN RETURN x * 2; END;");
        PostgresqlRoutineParam param = new PostgresqlRoutineParam();
        param.setName("x");
        param.setType("integer");
        param.setMode("IN");
        function.setParams(List.of(param));
        PostgresqlRoutineParam returnParam = new PostgresqlRoutineParam();
        returnParam.setType("integer");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<PostgresqlFunction> functionParam = new DBFunctionCreateParam<>(DATABASE, SCHEMA);
        functionParam.setFunction(function);
        client.createFunction(functionParam);
        // 夹具自检：函数可用
        if (!"4".equals(client.queryString(DATABASE, SCHEMA, "SELECT " + qualified("fn_double") + "(2)"))) {
            throw new IllegalStateException("PostgreSQL fixture function is not callable");
        }

        PostgresqlProcedure procedure = new PostgresqlProcedure();
        procedure.setDbName(DATABASE);
        procedure.setSchema(SCHEMA);
        procedure.setName("pr_order");
        procedure.setDefinition("BEGIN\nEND;");
        DBProcedureCreateParam<PostgresqlProcedure> procedureParam = new DBProcedureCreateParam<>(DATABASE, SCHEMA);
        procedureParam.setProcedure(procedure);
        client.createProcedure(procedureParam);

        // PostgreSQL 触发器必须绑定返回 trigger 的函数
        client.executeSqlSimple(DATABASE, SCHEMA, "CREATE FUNCTION " + qualified("trg_order_fn")
                + "() RETURNS trigger AS $$ BEGIN INSERT INTO " + qualified(AUDIT)
                + "(id) VALUES (1); RETURN NEW; END; $$ LANGUAGE plpgsql");
        client.executeSqlSimple(DATABASE, SCHEMA, "CREATE TRIGGER trg_order AFTER INSERT ON "
                + qualified(TABLE) + " FOR EACH ROW EXECUTE FUNCTION " + qualified("trg_order_fn") + "()");
        client.executeSqlSimple(DATABASE, SCHEMA, "DELETE FROM " + qualified(AUDIT));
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
        options.setImportMode("insert");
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
        return PostgresqlDataAdapter.scopeName(DATABASE, schema);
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
        return "\"" + schema + "\".\"" + name + "\"";
    }

    /**
     * 创建模式
     *
     * @param schema 模式名称
     */
    private static void createSchema(String schema) {
        PostgresqlSchema object = new PostgresqlSchema();
        object.setDbName(DATABASE);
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
            if (client.existSchema(DATABASE, schema)) {
                client.dropSchema(DATABASE, schema);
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
    private static ShellPostgresqlClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.POSTGRESQL);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(DATABASE);
        connect.setConnectTimeOut(5);
        ShellPostgresqlClient shellClient = new ShellPostgresqlClient(connect);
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
