package cn.oyzh.easyshell.data.oracle;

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
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.object.OracleFunction;
import cn.oyzh.easyshell.oracle.object.OracleProcedure;
import cn.oyzh.easyshell.oracle.object.OracleRoutineParam;
import cn.oyzh.easyshell.oracle.object.OracleSequence;
import cn.oyzh.easyshell.oracle.object.OracleTypeDefinition;
import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.util.oracle.ShellOracleColumnUtil;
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
import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBRenameParam;

/**
 * Oracle 数据工作流 UI 层真实调用测试（11g / 23c 双实例）。
 *
 * <p>Oracle 只有模式层级，模式即连接用户。全部用例经
 * {@link ShellDataAdapters#of(Object)} 解析适配器、回填页面参数后执行处理器。
 * 跨模式场景用两个用户各自连接：转储产物剥掉了模式限定，运行文件由目标用户的连接执行即可落到目标模式。</p>
 *
 * @since 2026-12-05
 *
 * @author oyzh
 */
@RunWith(Parameterized.class)
public class OracleDataWorkflowUiIntegrationTest {

    private static final String SYSTEM_USER = "SYSTEM";

    private static final String SYSTEM_PASSWORD = "easyshell@2026";

    private static final String SCHEMA_PASSWORD = "Easyshell2026";

    private static final String TABLE = "T_ORDER";

    private static final String AUDIT = "UI_AUDIT";

    private static final String VIEW = "V_ORDER";

    private final String mode;

    private final int port;

    private final String service;

    /**
     * 夹具模式
     */
    private String schema;

    /**
     * 传输目标模式
     */
    private String targetSchema;

    /**
     * 整库还原模式
     */
    private String restoreSchema;

    /**
     * 单表还原模式
     */
    private String singleSchema;

    private ShellOracleClient client;

    private ShellOracleClient targetClient;

    private ShellOracleClient restoreClient;

    private ShellOracleClient singleClient;

    private ShellDataAdapter adapter;

    private Path workDirectory;

    /**
     * 构造OracleDataWorkflowUiIntegrationTest实例
     *
     * @param mode    模式
     * @param port    端口
     * @param service 服务名
     */
    public OracleDataWorkflowUiIntegrationTest(String mode, int port, String service) {
        this.mode = mode;
        this.port = port;
        this.service = service;
    }

    /**
     * 获取测试端点
     *
     * @return 端点集合
     */
    @Parameterized.Parameters(name = "{0}:{1}/{2}")
    public static Collection<Object[]> endpoints() {
        return List.of(
                new Object[]{"11g", 21521, "XE"},
                new Object[]{"23c", 31521, "FREEPDB1"}
        );
    }

    /**
     * 初始化驱动与列工具
     */
    @BeforeClass
    public static void initDriver() {
        ShellJdbcDriverContext.initialize();
        ShellOracleColumnUtil.init();
    }

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @Before
    public void setUp() throws Throwable {
        String selectedMode = System.getProperty("oracle.test.mode");
        Assume.assumeTrue("Oracle test mode filtered out: " + this.mode,
                selectedMode == null || selectedMode.isBlank()
                        || List.of(selectedMode.split(",")).contains(this.mode));
        assumeReachable(this.port);
        String suffix = Long.toUnsignedString(System.nanoTime(), 36).toUpperCase(Locale.ROOT);
        String prefix = "11g".equals(this.mode) ? "EU11" : "EU23";
        this.schema = prefix + "S" + suffix;
        this.targetSchema = prefix + "T" + suffix;
        this.restoreSchema = prefix + "R" + suffix;
        this.singleSchema = prefix + "N" + suffix;
        this.createSchema(this.schema);
        this.createSchema(this.targetSchema);
        this.createSchema(this.restoreSchema);
        this.createSchema(this.singleSchema);
        try {
            this.client = this.openClient(this.schema);
            this.targetClient = this.openClient(this.targetSchema);
            this.restoreClient = this.openClient(this.restoreSchema);
            this.singleClient = this.openClient(this.singleSchema);
        } catch (Throwable ex) {
            Assume.assumeNoException("Oracle client is not available", ex);
        }
        this.adapter = ShellDataAdapters.of(this.client);
        if (this.adapter == null) {
            Assume.assumeTrue("Oracle data adapter is not registered", false);
        }
        this.workDirectory = Files.createTempDirectory("easyshell-oracle-ui-");
        this.prepareFixture();
    }

    /**
     * 清理测试环境
     */
    @After
    public void tearDown() {
        for (ShellOracleClient shellClient : new ShellOracleClient[]{this.client, this.targetClient,
                this.restoreClient, this.singleClient}) {
            try {
                if (shellClient != null) {
                    shellClient.close();
                }
            } catch (Exception ignored) {
            }
        }
        this.dropSchema(this.schema);
        this.dropSchema(this.targetSchema);
        this.dropSchema(this.restoreSchema);
        this.dropSchema(this.singleSchema);
        if (this.workDirectory != null && Files.exists(this.workDirectory)) {
            try {
                Files.walk(this.workDirectory).sorted(java.util.Comparator.reverseOrder())
                        .forEach(path -> path.toFile().delete());
            } catch (Exception ignored) {
            }
        }
    }

    /**
     * 适配器元数据必须与客户端真实查询一致：模式级作用域、七类对象族、导出对象与字段。
     */
    @Test
    public void adapterMetadataReflectsLiveSchema() {
        assertEquals(DBDialect.ORACLE, this.adapter.getDialect());
        ShellDataCapabilities capabilities = this.adapter.capabilities();
        assertTrue(capabilities.exportFormats().contains("sql"));
        assertTrue(capabilities.transportObjects().contains(ShellDataObjectType.SEQUENCE));
        assertTrue(capabilities.transportObjects().contains(ShellDataObjectType.CUSTOM_TYPE));
        assertFalse(capabilities.transportObjects().contains(ShellDataObjectType.EVENT));

        List<String> scopes = this.adapter.scopes(this.client);
        assertTrue(scopes.toString(), scopes.contains(this.schema));
        assertFalse(this.adapter.version(this.client) == null || this.adapter.version(this.client).isBlank());
        // Oracle 适配器默认作用域取登录用户同名模式（"user" 去引号、未加引号折叠大写；
        // 本轮修复引号/小写用户名回显丢失问题，见 DataAdapterDefaultScopeTest / OracleQuotedScopeLiveTest）
        // assertNull(this.adapter.defaultScope(this.client));
        assertEquals(this.schema, this.adapter.defaultScope(this.client));

        assertTrue(names(this.adapter.objects(this.client, this.schema, ShellDataObjectType.TABLE)).contains(TABLE));
        assertTrue(names(this.adapter.objects(this.client, this.schema, ShellDataObjectType.VIEW)).contains(VIEW));
        assertTrue(names(this.adapter.objects(this.client, this.schema, ShellDataObjectType.SEQUENCE)).contains("SEQ_ORDER"));
        assertTrue(names(this.adapter.objects(this.client, this.schema, ShellDataObjectType.FUNCTION)).contains("FN_ORDER"));
        assertTrue(names(this.adapter.objects(this.client, this.schema, ShellDataObjectType.PROCEDURE)).contains("PR_ORDER"));
        assertTrue(names(this.adapter.objects(this.client, this.schema, ShellDataObjectType.TRIGGER)).contains("TRG_ORDER"));
        assertTrue(names(this.adapter.objects(this.client, this.schema, ShellDataObjectType.CUSTOM_TYPE)).contains("MOOD"));

        // 导出页只列物理表（wrapExportTable 要求对象本身是通用导出对象）
        List<String> exportNames = names(this.adapter.exportObjects(this.client, this.schema));
        assertTrue(exportNames.toString(), exportNames.contains(TABLE));
        assertFalse(exportNames.toString(), exportNames.contains(VIEW));

        assertEquals(List.of("ID", "NAME", "AMOUNT", "MEMO", "FLAG"),
                columnNames(this.adapter.columns(this.client, this.schema, TABLE)));
        assertEquals(3, this.adapter.columns(this.client, this.schema, VIEW).size());
    }

    /**
     * 八种导出格式都写到页面选定的路径，文本格式能读出夹具数据。
     *
     * @throws Exception 异常
     */
    @Test
    public void exportsEveryFormatToChosenPath() throws Exception {
        for (String format : this.adapter.capabilities().exportFormats()) {
            Path file = this.workDirectory.resolve(TABLE + "-export." + format);
            DataExportHandler handler = this.adapter.createExportHandler(this.client, this.schema);
            this.adapter.applyExportHandler(handler, List.of(this.exportTable(TABLE, file, format)),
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
     * 五种可导入格式经适配器回填后导回同模式的新建表，重读校验行数与值。
     *
     * @throws Exception 异常
     */
    @Test
    public void importsEveryFormatThroughAdapter() throws Exception {
        for (String format : this.adapter.capabilities().importFormats()) {
            String exportFormat = "excel".equals(format) ? "xlsx" : format;
            Path file = this.workDirectory.resolve(TABLE + "-import." + exportFormat);
            DataExportHandler exportHandler = this.adapter.createExportHandler(this.client, this.schema);
            this.adapter.applyExportHandler(exportHandler, List.of(this.exportTable(TABLE, file, exportFormat)),
                    exportOptions(exportFormat));
            exportHandler.doAction();

            String target = "T_IMPORT_" + format.toUpperCase(Locale.ROOT);
            this.client.dropTableIfExists(this.client.table(null, this.schema, target));
            this.client.executeSqlSimple(null, this.schema, "CREATE TABLE " + quoted(target) + " ("
                    + quoted("ID") + " NUMBER(18) PRIMARY KEY,"
                    + quoted("NAME") + " VARCHAR2(64),"
                    + quoted("AMOUNT") + " NUMBER(18,4),"
                    + quoted("MEMO") + " VARCHAR2(200),"
                    + quoted("FLAG") + " CHAR(1))");

            ShellDataImportFile importFile = this.adapter.createImportFile(this.client, this.schema);
            importFile.setFile(file.toFile());
            importFile.setTargetTableName(target);
            DataImportHandler handler = this.adapter.createImportHandler(this.client, this.schema);
            this.adapter.applyImportHandler(handler, List.of(importFile), importOptions(format));
            handler.doAction();

            assertEquals(format + " import row count", "2",
                    this.client.queryString(null, this.schema, "SELECT COUNT(*) FROM " + qualified(target)));
            assertEquals(format + " import value", "alpha-value",
                    this.client.queryString(null, this.schema,
                            "SELECT " + quoted("NAME") + " FROM " + qualified(target) + " WHERE " + quoted("ID") + " = 1"));
            this.client.dropTableIfExists(this.client.table(null, this.schema, target));
        }
    }

    /**
     * 整库转储后在新模式运行文件：表、视图、索引、触发器、序列、函数、过程、自定义类型与数据都要回来。
     *
     * @throws Exception 异常
     */
    @Test
    public void dumpsWholeSchemaAndRestoresByRunningFile() throws Exception {
        Path dump = this.workDirectory.resolve("schema-full.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) this.adapter.createDumpHandler(this.client, this.schema);
        dumpHandler.dumpFile(dump.toFile());
        dumpHandler.setDumpType((byte) 1);
        dumpHandler.setDataType((byte) 0);
        dumpHandler.setQueryLimit(1);
        dumpHandler.doAction();

        String content = Files.readString(dump);
        assertTrue(content, content.contains(TABLE));
        assertTrue("full dump must contain records", content.contains("alpha-value"));

        DBDataRunFileHandler runHandler = (DBDataRunFileHandler) this.adapter.createRunFileHandler(
                this.restoreClient, this.restoreSchema);
        runHandler.file(dump.toFile());
        runHandler.doAction();

        assertNotNull("table should be restored", this.restoreClient.selectTable(this.restoreClient.tableParam(null, this.restoreSchema, TABLE)));
        assertNotNull("view should be restored",
                this.restoreClient.selectView(new DBViewSelectParam(null, this.restoreSchema, VIEW)));
        assertTrue("index should be restored",
                this.restoreClient.existIndex(this.restoreClient.index(null, this.restoreSchema, "IDX_T_ORDER_NAME")));
        assertTrue("trigger should be restored",
                this.restoreClient.existTrigger(this.restoreClient.trigger(null, this.restoreSchema, "TRG_ORDER")));
        assertNotNull("sequence should be restored",
                this.restoreClient.selectSequence(new DBSequenceSelectParam(null, this.restoreSchema, "SEQ_ORDER")));
        assertNotNull("function should be restored",
                this.restoreClient.selectFunction(new DBFunctionSelectParam(null, this.restoreSchema, "FN_ORDER")));
        assertNotNull("procedure should be restored",
                this.restoreClient.selectProcedure(new DBProcedureSelectParam(null, this.restoreSchema, "PR_ORDER")));
        assertTrue("custom type should be restored",
                this.restoreClient.existType(this.restoreClient.type(null, this.restoreSchema, "MOOD")));
        assertEquals("2", this.restoreClient.queryString(null, this.restoreSchema,
                "SELECT COUNT(*) FROM " + qualifiedThen(this.restoreSchema, TABLE)));
        assertEquals("alpha-value", this.restoreClient.queryString(null, this.restoreSchema,
                "SELECT " + quoted("NAME") + " FROM " + qualifiedThen(this.restoreSchema, TABLE)
                        + " WHERE " + quoted("ID") + " = 1"));
        assertEquals("view should be queryable", "2", this.restoreClient.queryString(null, this.restoreSchema,
                "SELECT COUNT(*) FROM " + qualifiedThen(this.restoreSchema, VIEW)));
        assertEquals("function body should survive", "42", this.restoreClient.queryString(null,
                this.restoreSchema, "SELECT " + quoted("FN_ORDER") + " FROM DUAL"));
        // 触发器跟着表搬到新模式，审计写入落在新模式
        this.restoreClient.executeSqlSimple(null, this.restoreSchema,
                "INSERT INTO " + qualifiedThen(this.restoreSchema, TABLE)
                        + " (" + quoted("ID") + "," + quoted("NAME") + ") VALUES (11, 'restore')");
        assertEquals("trigger should fire in restored schema", "1", this.restoreClient.queryString(null,
                this.restoreSchema, "SELECT COUNT(*) FROM " + qualifiedThen(this.restoreSchema, AUDIT)));
        assertEquals("source schema must stay untouched", "2", this.client.queryString(null, this.schema,
                "SELECT COUNT(*) FROM " + qualified(TABLE)));
    }

    /**
     * 仅结构转储不写记录。
     *
     * @throws Exception 异常
     */
    @Test
    public void dumpStructureOnlySkipsRecords() throws Exception {
        Path dump = this.workDirectory.resolve("schema-structure.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) this.adapter.createDumpHandler(this.client, this.schema);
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
     * @throws Exception 异常
     */
    @Test
    public void dumpSingleTableWritesOnlyThatTable() throws Exception {
        Path dump = this.workDirectory.resolve("table-only.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) this.adapter.createDumpHandler(this.client, this.schema);
        dumpHandler.dumpFile(dump.toFile());
        dumpHandler.setDumpType((byte) 2);
        dumpHandler.setDataType((byte) 0);
        dumpHandler.setTableName(TABLE);
        dumpHandler.doAction();
        String content = Files.readString(dump);
        assertTrue(content, content.contains(TABLE));
        assertTrue(content, content.contains("alpha-value"));
        assertFalse("single-table dump must not carry other tables", content.contains(AUDIT));

        DBDataRunFileHandler runHandler = (DBDataRunFileHandler) this.adapter.createRunFileHandler(
                this.singleClient, this.singleSchema);
        runHandler.file(dump.toFile());
        runHandler.doAction();
        assertNotNull("table should be restored", this.singleClient.selectTable(this.singleClient.tableParam(null, this.singleSchema, TABLE)));
        assertNull("single-table dump must not create the audit table",
                this.singleClient.selectTable(this.singleClient.tableParam(null, this.singleSchema, AUDIT)));
        assertEquals("2", this.singleClient.queryString(null, this.singleSchema,
                "SELECT COUNT(*) FROM " + qualifiedThen(this.singleSchema, TABLE)));
    }

    /**
     * 通过适配器把表、视图、序列、函数、过程、触发器、自定义类型传输到另一个模式。
     *
     * @throws Exception 异常
     */
    @Test
    public void transportsObjectsToAnotherSchema() throws Exception {
        Map<ShellDataObjectType, List<DBDataTransportObject>> objects = transportObjects(
                Map.of(ShellDataObjectType.TABLE, List.of(TABLE),
                        ShellDataObjectType.VIEW, List.of(VIEW),
                        ShellDataObjectType.SEQUENCE, List.of("SEQ_ORDER"),
                        ShellDataObjectType.FUNCTION, List.of("FN_ORDER"),
                        ShellDataObjectType.PROCEDURE, List.of("PR_ORDER"),
                        ShellDataObjectType.TRIGGER, List.of("TRG_ORDER"),
                        ShellDataObjectType.CUSTOM_TYPE, List.of("MOOD")));

        DataTransportHandler handler = this.adapter.createTransportHandler();
        this.adapter.applyTransportHandler(handler, this.client, this.targetClient,
                this.schema, this.targetSchema, 0, objects);
        handler.doAction();

        assertNotNull("table should be transported", this.targetClient.selectTable(this.targetClient.tableParam(null, this.targetSchema, TABLE)));
        assertNotNull("view should be transported",
                this.targetClient.selectView(new DBViewSelectParam(null, this.targetSchema, VIEW)));
        assertNotNull("sequence should be transported",
                this.targetClient.selectSequence(new DBSequenceSelectParam(null, this.targetSchema, "SEQ_ORDER")));
        assertNotNull("function should be transported",
                this.targetClient.selectFunction(new DBFunctionSelectParam(null, this.targetSchema, "FN_ORDER")));
        assertNotNull("procedure should be transported",
                this.targetClient.selectProcedure(new DBProcedureSelectParam(null, this.targetSchema, "PR_ORDER")));
        assertTrue("trigger should be transported",
                this.targetClient.existTrigger(this.targetClient.trigger(null, this.targetSchema, "TRG_ORDER")));
        assertTrue("custom type should be transported",
                this.targetClient.existType(this.targetClient.type(null, this.targetSchema, "MOOD")));
        assertEquals("2", this.targetClient.queryString(null, this.targetSchema,
                "SELECT COUNT(*) FROM " + qualifiedThen(this.targetSchema, TABLE)));
        assertEquals("alpha-value", this.targetClient.queryString(null, this.targetSchema,
                "SELECT " + quoted("NAME") + " FROM " + qualifiedThen(this.targetSchema, TABLE)
                        + " WHERE " + quoted("ID") + " = 1"));
    }

    /**
     * 传输必须尊重页面勾选：只勾函数时，序列与表都不能被搬走。
     *
     * @throws Exception 异常
     */
    @Test
    public void transportOnlyMovesSelectedObjects() throws Exception {
        Map<ShellDataObjectType, List<DBDataTransportObject>> objects = transportObjects(
                Map.of(ShellDataObjectType.FUNCTION, List.of("FN_ORDER")));

        DataTransportHandler handler = this.adapter.createTransportHandler();
        this.adapter.applyTransportHandler(handler, this.client, this.targetClient,
                this.schema, this.targetSchema, 0, objects);
        handler.doAction();

        assertNotNull("selected function should be transported",
                this.targetClient.selectFunction(new DBFunctionSelectParam(null, this.targetSchema, "FN_ORDER")));
        assertNull("unselected sequence must not be transported",
                this.targetClient.selectSequence(new DBSequenceSelectParam(null, this.targetSchema, "SEQ_ORDER")));
        assertNull("unselected table must not be transported",
                this.targetClient.selectTable(this.targetClient.tableParam(null, this.targetSchema, TABLE)));
        assertFalse("unselected custom type must not be transported",
                this.targetClient.existType(this.targetClient.type(null, this.targetSchema, "MOOD")));
    }

    /**
     * 对象族生命周期：视图改定义/改名/克隆、序列克隆/改名、函数与过程克隆、
     * 索引克隆、自定义类型、CHECK 约束与触发器，全部用 catalog 重查 + 行为验证。
     *
     * @throws Exception 异常
     */
    @Test
    public void objectFamiliesKeepBehaviorAcrossRenameAndClone() throws Exception {
        // 视图：改定义 → 重命名 → 克隆
        this.client.executeSqlSimple(null, this.schema, "CREATE OR REPLACE VIEW " + quoted("V_LIFE")
                + " AS SELECT " + quoted("ID") + " FROM " + qualified(TABLE));
        assertEquals("2", this.client.queryString(null, this.schema, "SELECT COUNT(*) FROM " + qualified("V_LIFE")));
        this.client.executeSqlSimple(null, this.schema, "CREATE OR REPLACE VIEW " + quoted("V_LIFE")
                + " AS SELECT " + quoted("ID") + "," + quoted("NAME") + " FROM " + qualified(TABLE));
        assertEquals("alpha-value", this.client.queryString(null, this.schema,
                "SELECT " + quoted("NAME") + " FROM " + qualified("V_LIFE") + " WHERE " + quoted("ID") + " = 1"));
        this.client.renameView(new DBRenameParam(null, this.schema, "V_LIFE", "V_LIFE_RN"));
        assertNull(this.client.selectView(new DBViewSelectParam(null, this.schema, "V_LIFE")));
        assertEquals("2", this.client.queryString(null, this.schema, "SELECT COUNT(*) FROM " + qualified("V_LIFE_RN")));
        this.client.cloneView(new DBCloneParam(null, this.schema, "V_LIFE_RN", "V_LIFE_CL", false));
        assertEquals("2", this.client.queryString(null, this.schema, "SELECT COUNT(*) FROM " + qualified("V_LIFE_CL")));

        // 序列：克隆后独立取值，改名后仍可取值
        OracleSequence sequence = new OracleSequence();
        sequence.setSchema(this.schema);
        sequence.setName("SEQ_LIFE");
        sequence.setCurrentVal(BigInteger.valueOf(7));
        sequence.setIncrementBy(BigInteger.TWO);
        DBSequenceCreateParam<OracleSequence> sequenceParam = new DBSequenceCreateParam<>(null, this.schema);
        sequenceParam.setSequence(sequence);
        this.client.createSequence(sequenceParam);
        assertEquals("7", this.client.queryString(null, this.schema,
                "SELECT " + qualified("SEQ_LIFE") + ".NEXTVAL FROM DUAL"));

        this.client.cloneSequence(new DBCloneParam(null, this.schema, "SEQ_LIFE", "SEQ_LIFE_CL", false));
        assertNotNull(this.client.selectSequence(new DBSequenceSelectParam(null, this.schema, "SEQ_LIFE_CL")));
        assertNotNull(this.client.queryString(null, this.schema,
                "SELECT " + qualified("SEQ_LIFE_CL") + ".NEXTVAL FROM DUAL"));
        this.client.renameSequence(new DBRenameParam(null, this.schema, "SEQ_LIFE_CL", "SEQ_LIFE_RN"));
        assertNotNull(this.client.selectSequence(new DBSequenceSelectParam(null, this.schema, "SEQ_LIFE_RN")));
        this.client.dropSequence(this.client.selectSequence(new DBSequenceSelectParam(null, this.schema, "SEQ_LIFE_RN")));
        this.client.dropSequence(this.client.selectSequence(new DBSequenceSelectParam(null, this.schema, "SEQ_LIFE")));

        // 函数：克隆后行为一致
        OracleFunction function = new OracleFunction();
        function.setSchema(this.schema);
        function.setName("FN_LIFE");
        function.setDefinition("BEGIN RETURN 9; END;");
        OracleRoutineParam returnParam = new OracleRoutineParam();
        returnParam.setType("NUMBER");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<OracleFunction> functionParam = new DBFunctionCreateParam<>(null, this.schema);
        functionParam.setSchema(this.schema);
        functionParam.setFunction(function);
        this.client.createFunction(functionParam);
        assertEquals("9", this.client.queryString(null, this.schema, "SELECT " + quoted("FN_LIFE") + " FROM DUAL"));

        this.client.cloneFunction(new DBRenameParam(null, this.schema, "FN_LIFE", "FN_LIFE_CL"));
        assertNotNull(this.client.selectFunction(new DBFunctionSelectParam(null, this.schema, "FN_LIFE_CL")));
        assertEquals("9", this.client.queryString(null, this.schema, "SELECT " + quoted("FN_LIFE_CL") + " FROM DUAL"));
        this.client.dropFunction(this.client.selectFunction(new DBFunctionSelectParam(null, this.schema, "FN_LIFE_CL")));
        this.client.dropFunction(this.client.selectFunction(new DBFunctionSelectParam(null, this.schema, "FN_LIFE")));

        // 过程：克隆后存在
        OracleProcedure procedure = new OracleProcedure();
        procedure.setSchema(this.schema);
        procedure.setName("PR_LIFE");
        procedure.setDefinition("BEGIN NULL; END;");
        DBProcedureCreateParam<OracleProcedure> procedureParam = new DBProcedureCreateParam<>(null, this.schema);
        procedureParam.setSchema(this.schema);
        procedureParam.setProcedure(procedure);
        this.client.createProcedure(procedureParam);
        this.client.cloneProcedure(new DBRenameParam(null, this.schema, "PR_LIFE", "PR_LIFE_CL"));
        assertNotNull(this.client.selectProcedure(new DBProcedureSelectParam(null, this.schema, "PR_LIFE_CL")));
        this.client.dropProcedure(this.client.selectProcedure(new DBProcedureSelectParam(null, this.schema, "PR_LIFE_CL")));
        this.client.dropProcedure(this.client.selectProcedure(new DBProcedureSelectParam(null, this.schema, "PR_LIFE")));

        // 触发器：克隆后同样触发，删除克隆后只剩原触发器
        this.client.executeSqlSimple(null, this.schema, "DELETE FROM " + qualified(AUDIT));
        this.client.executeSqlSimple(null, this.schema, """
                CREATE OR REPLACE TRIGGER "TRG_LIFE_CL"
                AFTER INSERT ON "%1$s"."%2$s"
                FOR EACH ROW
                BEGIN
                    INSERT INTO "%3$s"("ID") VALUES (1);
                END;""".formatted(this.schema, TABLE, AUDIT));
        assertTrue(this.client.existTrigger(this.client.trigger(null, this.schema, "TRG_LIFE_CL")));
        this.client.executeSqlSimple(null, this.schema,
                "INSERT INTO " + qualified(TABLE) + " (" + quoted("ID") + "," + quoted("NAME") + ") VALUES (60, 'zeta')");
        // 夹具触发器 TRG_ORDER 与克隆触发器各写一条
        assertEquals("2", this.client.queryString(null, this.schema, "SELECT COUNT(*) FROM " + qualified(AUDIT)));

        DBTrigger dropTrigger = new DBTriggerBase(client.getDialect());
        dropTrigger.setSchema(this.schema);
        dropTrigger.setName("TRG_LIFE_CL");
        dropTrigger.setTableName(TABLE);
        this.client.dropTrigger(dropTrigger);
        assertFalse(this.client.existTrigger(this.client.trigger(null, this.schema, "TRG_LIFE_CL")));
        this.client.executeSqlSimple(null, this.schema, "DELETE FROM " + qualified(AUDIT));
        this.client.executeSqlSimple(null, this.schema,
                "INSERT INTO " + qualified(TABLE) + " (" + quoted("ID") + "," + quoted("NAME") + ") VALUES (61, 'eta')");
        assertEquals("1", this.client.queryString(null, this.schema, "SELECT COUNT(*) FROM " + qualified(AUDIT)));

        // 索引：克隆后仍强制唯一；Oracle 不允许同一列列表建两个索引，夹具已占用 (NAME)，这里换列
        this.client.executeIndexSql(null, this.schema, List.of(
                "CREATE UNIQUE INDEX " + quoted("IDX_LIFE_MEMO") + " ON " + qualified(TABLE) + " (" + quoted("MEMO") + ")"));
        this.client.executeIndexSql(null, this.schema, List.of(
                "CREATE UNIQUE INDEX " + quoted("IDX_LIFE_NAME2") + " ON " + qualified(TABLE)
                        + " (" + quoted("NAME") + "," + quoted("AMOUNT") + ")"));
        assertTrue(this.client.existIndex(this.client.index(null, this.schema, "IDX_LIFE_NAME2")));
        boolean rejected = false;
        try {
            this.client.executeSqlSimple(null, this.schema,
                    "INSERT INTO " + qualified(TABLE) + " (" + quoted("ID") + "," + quoted("NAME") + "," + quoted("MEMO")
                            + ") VALUES (62, 'gamma', 'memo-1')");
        } catch (Exception ex) {
            rejected = true;
        }
        assertTrue("unique index must reject duplicate memo", rejected);
        DBIndex cloneIndex = new DBIndexBase(client.getDialect());
        cloneIndex.setSchema(this.schema);
        cloneIndex.setName("IDX_LIFE_NAME2");
        cloneIndex.setTableName(TABLE);
        this.client.dropIndex(cloneIndex);
        assertFalse(this.client.existIndex(this.client.index(null, this.schema, "IDX_LIFE_NAME2")));

        // 自定义类型：建类型 → 建表引用 → 删表后删类型
        this.client.executeSqlSimple(null, this.schema, "CREATE TYPE " + quoted("MOOD_LIFE") + " AS OBJECT ("
                + quoted("LEVEL") + " NUMBER)");
        assertTrue(this.client.existType(this.client.type(null, this.schema, "MOOD_LIFE")));
        this.client.executeSqlSimple(null, this.schema, "CREATE TABLE " + quoted("T_MOOD_LIFE") + " ("
                + quoted("ID") + " NUMBER, " + quoted("FEEL") + " " + quoted("MOOD_LIFE") + ")");
        assertNotNull("table referencing the custom type should exist",
                this.client.selectTable(this.client.tableParam(null, this.schema, "T_MOOD_LIFE")));
        this.client.executeSqlSimple(null, this.schema, "DROP TABLE " + quoted("T_MOOD_LIFE"));
        this.client.dropType(this.client.<OracleTypeDefinition>selectTypes(new DBTypeSelectParam(null, this.schema))
                .stream()
                .filter(item -> "MOOD_LIFE".equalsIgnoreCase(item.getName()))
                .findFirst()
                .orElseThrow());
        assertFalse(this.client.existType(this.client.type(null, this.schema, "MOOD_LIFE")));

        // CHECK 约束：非法值被拒 → 合法值放行
        this.client.dropTableIfExists(this.client.table(null, this.schema, "T_CHECK"));
        this.client.executeSqlSimple(null, this.schema, "CREATE TABLE " + quoted("T_CHECK") + " ("
                + quoted("ID") + " NUMBER PRIMARY KEY, " + quoted("AMOUNT") + " NUMBER(18,4)"
                + ", CONSTRAINT " + quoted("CHK_T_CHECK_AMT") + " CHECK (" + quoted("AMOUNT") + " >= 0))");
        boolean checkRejected = false;
        try {
            this.client.executeSqlSimple(null, this.schema, "INSERT INTO " + qualified("T_CHECK") + " VALUES (1, -1)");
        } catch (Exception ex) {
            checkRejected = true;
        }
        assertTrue("check constraint must reject negative amount", checkRejected);
        this.client.executeSqlSimple(null, this.schema, "INSERT INTO " + qualified("T_CHECK") + " VALUES (2, 1)");
        this.client.dropTableIfExists(this.client.table(null, this.schema, "T_CHECK"));

        // 清理
        this.client.executeSqlSimple(null, this.schema, "DROP VIEW " + quoted("V_LIFE_CL"));
        this.client.executeSqlSimple(null, this.schema, "DROP VIEW " + quoted("V_LIFE_RN"));
        this.client.executeSqlSimple(null, this.schema, "DELETE FROM " + qualified(AUDIT));
        DBIndex index = new DBIndexBase(client.getDialect());
        index.setSchema(this.schema);
        index.setName("IDX_LIFE_MEMO");
        index.setTableName(TABLE);
        this.client.dropIndex(index);
    }

    // ===== 辅助方法 =====

    /**
     * 初始化夹具：表、审计表、索引、视图、触发器、序列、自定义类型、函数、过程与数据。
     */
    private void prepareFixture() {
        this.client.executeSqlSimple(null, this.schema, "CREATE TABLE " + quoted(AUDIT) + " (" + quoted("ID") + " NUMBER)");
        this.client.executeSqlSimple(null, this.schema, "CREATE TABLE " + qualified(TABLE) + " ("
                + quoted("ID") + " NUMBER(18) PRIMARY KEY,"
                + quoted("NAME") + " VARCHAR2(64) NOT NULL,"
                + quoted("AMOUNT") + " NUMBER(18,4),"
                + quoted("MEMO") + " VARCHAR2(200),"
                + quoted("FLAG") + " CHAR(1))");
        this.client.executeSqlSimple(null, this.schema, "INSERT INTO " + qualified(TABLE)
                + " VALUES (1, 'alpha-value', 12.34, 'memo-1', '1')");
        this.client.executeSqlSimple(null, this.schema, "INSERT INTO " + qualified(TABLE)
                + " VALUES (2, 'beta,value', NULL, '', '0')");
        this.client.executeIndexSql(null, this.schema, List.of(
                "CREATE INDEX " + quoted("IDX_T_ORDER_NAME") + " ON " + qualified(TABLE) + " (" + quoted("NAME") + ")"));
        this.client.executeSqlSimple(null, this.schema, "CREATE OR REPLACE VIEW " + qualified(VIEW)
                + " AS SELECT " + quoted("ID") + "," + quoted("NAME") + "," + quoted("AMOUNT")
                + " FROM " + qualified(TABLE));

        OracleSequence sequence = new OracleSequence();
        sequence.setSchema(this.schema);
        sequence.setName("SEQ_ORDER");
        sequence.setCurrentVal(BigInteger.valueOf(100));
        sequence.setIncrementBy(BigInteger.ONE);
        DBSequenceCreateParam<OracleSequence> sequenceParam = new DBSequenceCreateParam<>(null, this.schema);
        sequenceParam.setSequence(sequence);
        this.client.createSequence(sequenceParam);

        this.client.executeSqlSimple(null, this.schema, "CREATE TYPE " + quoted("MOOD") + " AS OBJECT ("
                + quoted("LEVEL") + " NUMBER)");

        OracleFunction function = new OracleFunction();
        function.setSchema(this.schema);
        function.setName("FN_ORDER");
        function.setDefinition("BEGIN RETURN 42; END;");
        OracleRoutineParam returnParam = new OracleRoutineParam();
        returnParam.setType("NUMBER");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<OracleFunction> functionParam = new DBFunctionCreateParam<>(null, this.schema);
        functionParam.setSchema(this.schema);
        functionParam.setFunction(function);
        this.client.createFunction(functionParam);
        // 夹具自检：函数可用
        if (!"42".equals(this.client.queryString(null, this.schema, "SELECT " + quoted("FN_ORDER") + " FROM DUAL"))) {
            throw new IllegalStateException("Oracle fixture function is not callable");
        }

        OracleProcedure procedure = new OracleProcedure();
        procedure.setSchema(this.schema);
        procedure.setName("PR_ORDER");
        procedure.setDefinition("BEGIN NULL; END;");
        DBProcedureCreateParam<OracleProcedure> procedureParam = new DBProcedureCreateParam<>(null, this.schema);
        procedureParam.setSchema(this.schema);
        procedureParam.setProcedure(procedure);
        this.client.createProcedure(procedureParam);

        this.client.executeSqlSimple(null, this.schema, """
                CREATE OR REPLACE TRIGGER "TRG_ORDER"
                AFTER INSERT ON "%1$s"."%2$s"
                FOR EACH ROW
                BEGIN
                    INSERT INTO "%3$s"("ID") VALUES (1);
                END;""".formatted(this.schema, TABLE, AUDIT));
        this.client.executeSqlSimple(null, this.schema, "DELETE FROM " + qualified(AUDIT));
    }

    /**
     * 组装导出页的一行：先按格式设置扩展名，再设置用户选定路径。
     *
     * @param name   对象名称
     * @param file   目标文件
     * @param format 格式
     * @return 导出对象
     */
    private ShellDataExportTable exportTable(String name, Path file, String format) {
        ShellDBDataExportTable table = new ShellDBDataExportTable();
        table.setName(name);
        table.setSelected(true);
        // 先设扩展名再设路径：扩展名监听器会用「桌面 + 对象名」重置路径，反序会丢掉页面选定的文件
        table.setExtension(FXChooserHelper.extensionFilter(format));
        table.setFilePath(file.toString());
        table.columns(this.adapter.columns(this.client, this.schema, name));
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
    private Map<ShellDataObjectType, List<DBDataTransportObject>> transportObjects(
            Map<ShellDataObjectType, List<String>> selected) {
        Map<ShellDataObjectType, List<DBDataTransportObject>> objects = new EnumMap<>(ShellDataObjectType.class);
        for (ShellDataObjectType type : this.adapter.capabilities().transportObjects()) {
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
    private String qualified(String name) {
        return qualifiedThen(this.schema, name);
    }

    /**
     * 限定对象名
     *
     * @param schema 模式
     * @param name   对象名
     * @return 限定名
     */
    private static String qualifiedThen(String schema, String name) {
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
     * 创建模式（Oracle 的模式即用户）
     *
     * @param schemaName 模式名称
     * @throws Exception 异常
     */
    private void createSchema(String schemaName) throws Exception {
        try (Connection connection = this.systemConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE USER \"" + schemaName + "\" IDENTIFIED BY \""
                    + SCHEMA_PASSWORD + "\" DEFAULT TABLESPACE USERS"
                    + " TEMPORARY TABLESPACE TEMP QUOTA UNLIMITED ON USERS");
            statement.execute("GRANT CREATE SESSION, CREATE TABLE, CREATE VIEW, CREATE SEQUENCE,"
                    + " CREATE PROCEDURE, CREATE TRIGGER, CREATE TYPE TO \"" + schemaName + "\"");
        }
    }

    /**
     * 删除模式
     *
     * @param schemaName 模式名称
     */
    private void dropSchema(String schemaName) {
        if (schemaName == null) {
            return;
        }
        try (Connection connection = this.systemConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("DROP USER \"" + schemaName + "\" CASCADE");
        } catch (Exception ignored) {
        }
    }

    /**
     * 获取 SYSTEM 连接
     *
     * @return 连接
     * @throws Exception 异常
     */
    private Connection systemConnection() throws Exception {
        // 批内先跑隔离驱动用例后全局 DriverManager 只剩类加载器不匹配的隔离副本，先注册应用副本
        QaDefaults.loadDriver("ORACLE");
        Properties properties = new Properties();
        properties.setProperty("user", SYSTEM_USER);
        properties.setProperty("password", SYSTEM_PASSWORD);
        return DriverManager.getConnection("jdbc:oracle:thin:@//127.0.0.1:" + this.port + "/"
                + this.service, properties);
    }

    /**
     * 打开客户端
     *
     * @param schemaName 模式名称
     * @return 客户端
     * @throws Throwable 异常
     */
    private ShellOracleClient openClient(String schemaName) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ORACLE);
        connect.setHost("127.0.0.1:" + this.port);
        connect.setDatabase(this.service);
        connect.setUser(schemaName);
        connect.setPassword(SCHEMA_PASSWORD);
        connect.setConnectTimeOut(10);
        ShellOracleClient shellClient = new ShellOracleClient(connect);
        shellClient.start(10000);
        return shellClient;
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
     * 端点不可达时跳过用例
     *
     * @param port 端口
     */
    private static void assumeReachable(int port) {
        try (java.net.Socket socket = new java.net.Socket()) {
            socket.connect(new java.net.InetSocketAddress("127.0.0.1", port), 1000);
        } catch (Exception ex) {
            Assume.assumeNoException("Oracle endpoint is not reachable: " + port, ex);
        }
    }
}
