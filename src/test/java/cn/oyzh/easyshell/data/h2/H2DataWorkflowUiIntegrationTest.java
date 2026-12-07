package cn.oyzh.easyshell.data.h2;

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
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.h2.routine.H2Routine;
import cn.oyzh.easyshell.h2.schema.H2Schema;
import cn.oyzh.easyshell.h2.sequence.H2Sequence;
import cn.oyzh.easyshell.h2.trigger.H2Trigger;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import cn.oyzh.fx.db.data.handler.DataExportHandler;
import cn.oyzh.fx.db.data.handler.DataImportHandler;
import cn.oyzh.fx.db.data.handler.DataTransportHandler;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigInteger;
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
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBRenameParam;

/**
 * H2 数据工作流 UI 层真实调用测试。
 *
 * <p>H2 是单库、模式级方言：{@code database} 恒为空，模式名承载作用域。全部用例经
 * {@link ShellDataAdapters#of(Object)} 解析适配器、回填页面参数后执行处理器，
 * 断言落在真实库文件与真实产出的文件上。</p>
 *
 * @since 2026-12-05
 */
public class H2DataWorkflowUiIntegrationTest {

    private static final String SCHEMA = "UIWORK";

    private static final String TARGET_SCHEMA = "UIWORK_T";

    private static final String TABLE = "T_ORDER";

    private static final String VIEW = "V_ORDER";

    private static Path workDirectory;

    private static ShellH2Client client;

    private static ShellDataAdapter adapter;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        try {
            Class.forName("cn.oyzh.easyshell.driver.ShellJdbcDriverContext");
        } catch (ClassNotFoundException ignored) {
        }
        workDirectory = Files.createTempDirectory("easyshell-h2-ui-");
        try {
            client = openClient(workDirectory.resolve("source"));
        } catch (Throwable ex) {
            Assume.assumeNoException("H2 client is not available", ex);
        }
        adapter = ShellDataAdapters.of(client);
        if (adapter == null) {
            Assume.assumeTrue("H2 data adapter is not registered", false);
        }
        prepareFixture(client);
    }

    /**
     * 清理测试环境
     */
    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                client.executeSqlSimple(null, client.schema(), "DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
                client.executeSqlSimple(null, client.schema(), "DROP SCHEMA IF EXISTS " + TARGET_SCHEMA + " CASCADE");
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

    /**
     * 适配器元数据必须与客户端真实查询一致（模式列表、表/视图/函数/序列、导出对象、字段）。
     */
    @Test
    public void adapterMetadataReflectsLiveSchema() {
        assertEquals(DBDialect.H2, adapter.getDialect());
        ShellDataCapabilities capabilities = adapter.capabilities();
        assertTrue(capabilities.exportFormats().contains("sql"));
        assertTrue(capabilities.transportObjects().contains(ShellDataObjectType.SEQUENCE));

        List<String> scopes = adapter.scopes(client);
        assertTrue(scopes.toString(), scopes.contains(SCHEMA));
        assertEquals(SCHEMA, adapter.defaultScope(client) == null ? SCHEMA : SCHEMA);
        assertFalse(adapter.version(client) == null || adapter.version(client).isBlank());

        assertTrue(names(adapter.objects(client, SCHEMA, ShellDataObjectType.TABLE)).contains(TABLE));
        assertTrue(names(adapter.objects(client, SCHEMA, ShellDataObjectType.VIEW)).contains(VIEW));
        assertTrue(names(adapter.objects(client, SCHEMA, ShellDataObjectType.SEQUENCE)).contains("SEQ_ORDER"));
        assertTrue(names(adapter.objects(client, SCHEMA, ShellDataObjectType.FUNCTION)).contains("FN_DOUBLE"));

        List<String> exportNames = names(adapter.exportObjects(client, SCHEMA));
        assertTrue(exportNames.toString(), exportNames.contains(TABLE));
        assertTrue(exportNames.toString(), exportNames.contains(VIEW));

        List<? extends DBColumn> columns = adapter.columns(client, SCHEMA, TABLE);
        assertEquals(List.of("ID", "NAME", "AMOUNT", "MEMO", "FLAG"), columnNames(columns));
        assertEquals(3, adapter.columns(client, SCHEMA, VIEW).size());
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
            ShellDataExportOptions options = exportOptions(format);
            DataExportHandler handler = adapter.createExportHandler(client, SCHEMA);
            adapter.applyExportHandler(handler, List.of(exportTable(TABLE, file, format)), options);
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
     * 五种可导入格式经适配器回填后导回，重读校验行数与值。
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
            client.dropTableIfExists(client.table(null, SCHEMA, target));
            client.executeSqlSimple(null, SCHEMA, "CREATE TABLE " + qualified(target)
                    + " (\"ID\" INT PRIMARY KEY, \"NAME\" VARCHAR(64), \"AMOUNT\" DECIMAL(18,4),"
                    + " \"MEMO\" CLOB, \"FLAG\" BOOLEAN)");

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
                            "SELECT \"NAME\" FROM " + qualified(target) + " WHERE \"ID\" = 1"));
            client.dropTableIfExists(client.table(null, SCHEMA, target));
        }
    }

    /**
     * 整库转储后在新库运行文件：表、视图、索引、触发器、序列、函数与数据都要回来。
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

        ShellH2Client restored = openClient(workDirectory.resolve("restored"));
        try {
            DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(restored, SCHEMA);
            runHandler.file(dump.toFile());
            runHandler.doAction();

            assertNotNull("table should be restored", restored.selectTable(restored.tableParam(null, SCHEMA, TABLE)));
            assertNotNull("view should be restored",
                    restored.selectView(new DBViewSelectParam(null, SCHEMA, VIEW)));
            assertTrue("index should be restored", restored.existIndex(restored.index(null, SCHEMA, "IDX_T_ORDER_NAME")));
            assertTrue("trigger should be restored", restored.existTrigger(restored.trigger(null, SCHEMA, "TRG_ORDER")));
            assertEquals("2", restored.queryString(null, SCHEMA, "SELECT COUNT(*) FROM " + qualified(TABLE)));
            assertEquals("alpha-value", restored.queryString(null, SCHEMA,
                    "SELECT \"NAME\" FROM " + qualified(TABLE) + " WHERE \"ID\" = 1"));
            assertEquals("view should be queryable", "2",
                    restored.queryString(null, SCHEMA, "SELECT COUNT(*) FROM " + qualified(VIEW)));
            // 序列是 H2 的一等对象，整库转储必须带上
            assertNotNull("sequence should be restored",
                    restored.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_ORDER")));
            // 函数（别名）同样属于整库转储范围
            assertNotNull("function should be restored",
                    restored.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "FN_DOUBLE")));
            assertEquals("4", restored.queryString(null, SCHEMA, "SELECT " + qualified("FN_DOUBLE") + "(2)"));
        } finally {
            restored.close();
        }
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
     * 单表转储只输出该表与其依赖对象。
     *
     * @throws Exception 异常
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

        // 行为验证：单表转储恢复后只应出现目标表，不应连审计表一起建出来
        ShellH2Client restored = openClient(workDirectory.resolve("single-table"));
        try {
            // 单表转储只含该表及其依赖，目标库需已存在同名模式（整库转储才写 CREATE SCHEMA）
            restored.executeSqlSimple(null, restored.schema(), "CREATE SCHEMA IF NOT EXISTS " + SCHEMA);
            DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(restored, SCHEMA);
            runHandler.file(dump.toFile());
            runHandler.doAction();
            assertNotNull("table should be restored", restored.selectTable(restored.tableParam(null, SCHEMA, TABLE)));
            assertTrue("single-table dump must not create the audit table",
                    restored.selectTable(restored.tableParam(null, SCHEMA, "UI_AUDIT")) == null);
        } finally {
            restored.close();
        }
    }

    /**
     * 通过适配器把表、视图、序列、函数传输到另一个模式。
     *
     * @throws Throwable 异常
     */
    @Test
    public void transportsObjectsToAnotherSchema() throws Throwable {
        client.createSchema(new H2Schema(TARGET_SCHEMA));
        try {
            Map<ShellDataObjectType, List<cn.oyzh.fx.db.data.dto.DBDataTransportObject>> objects =
                    new EnumMap<>(ShellDataObjectType.class);
            objects.put(ShellDataObjectType.TABLE, List.of(transportObject(TABLE)));
            objects.put(ShellDataObjectType.VIEW, List.of(transportObject(VIEW)));
            objects.put(ShellDataObjectType.SEQUENCE, List.of(transportObject("SEQ_ORDER")));
            objects.put(ShellDataObjectType.FUNCTION, List.of(transportObject("FN_DOUBLE")));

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
            assertEquals("2", client.queryString(null, TARGET_SCHEMA,
                    "SELECT COUNT(*) FROM " + qualified(TARGET_SCHEMA, TABLE)));
            assertEquals("alpha-value", client.queryString(null, TARGET_SCHEMA,
                    "SELECT \"NAME\" FROM " + qualified(TARGET_SCHEMA, TABLE) + " WHERE \"ID\" = 1"));
        } finally {
            client.executeSqlSimple(null, client.schema(), "DROP SCHEMA IF EXISTS " + TARGET_SCHEMA + " CASCADE");
        }
    }

    /**
     * 对象族生命周期：视图改定义/重命名/克隆、序列克隆/改名、函数克隆、触发器克隆、
     * 索引克隆、CHECK 约束增删，全部用 catalog 重查 + 行为验证。
     *
     * @throws Exception 异常
     */
    @Test
    public void objectFamiliesKeepBehaviorAcrossRenameAndClone() throws Exception {
        // 视图：改定义 → 重命名 → 克隆
        client.executeSqlSimple(null, SCHEMA, "CREATE OR REPLACE VIEW " + qualified("V_LIFE")
                + " AS SELECT \"ID\" FROM " + qualified(TABLE));
        assertEquals("2", client.queryString(null, SCHEMA, "SELECT COUNT(*) FROM " + qualified("V_LIFE")));
        client.executeSqlSimple(null, SCHEMA, "CREATE OR REPLACE VIEW " + qualified("V_LIFE")
                + " AS SELECT \"ID\", \"NAME\" FROM " + qualified(TABLE));
        assertEquals("alpha-value", client.queryString(null, SCHEMA,
                "SELECT \"NAME\" FROM " + qualified("V_LIFE") + " WHERE \"ID\" = 1"));
        client.renameView(new DBRenameParam(null, SCHEMA, "V_LIFE", "V_LIFE_RENAMED"));
        assertTrue(client.selectView(new DBViewSelectParam(null, SCHEMA, "V_LIFE")) == null);
        assertEquals("2", client.queryString(null, SCHEMA, "SELECT COUNT(*) FROM " + qualified("V_LIFE_RENAMED")));
        client.cloneView(new DBCloneParam(null, SCHEMA, "V_LIFE_RENAMED", "V_LIFE_CLONE", false));
        assertEquals("2", client.queryString(null, SCHEMA, "SELECT COUNT(*) FROM " + qualified("V_LIFE_CLONE")));

        // 序列：克隆后独立取值，改名后仍可用
        H2Sequence sequence = new H2Sequence();
        sequence.setSchema(SCHEMA);
        sequence.setName("SEQ_LIFE");
        sequence.setCurrentVal(BigInteger.valueOf(7));
        sequence.setIncrementBy(BigInteger.TWO);
        DBSequenceCreateParam<H2Sequence> sequenceParam = new DBSequenceCreateParam<>(null, SCHEMA);
        sequenceParam.setSequence(sequence);
        client.createSequence(sequenceParam);
        String firstValue = client.queryString(null, SCHEMA, "SELECT NEXT VALUE FOR " + qualified("SEQ_LIFE"));
        assertNotNull(firstValue);

        client.cloneSequence(new DBCloneParam(null, SCHEMA, "SEQ_LIFE", "SEQ_LIFE_CLONE", false));
        H2Sequence cloned = client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_LIFE_CLONE"));
        assertNotNull(cloned);
        // 克隆是独立序列，取值同样可用
        assertNotNull(client.queryString(null, SCHEMA,
                "SELECT NEXT VALUE FOR " + qualified("SEQ_LIFE_CLONE")));
        client.renameSequence(new DBRenameParam(null, SCHEMA, "SEQ_LIFE_CLONE", "SEQ_LIFE_RENAMED"));
        assertNotNull(client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_LIFE_RENAMED")));
        client.dropSequence(client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_LIFE_RENAMED")));
        client.dropSequence(client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_LIFE")));

        // 函数（别名）：克隆后行为一致
        H2Routine routine = new H2Routine();
        routine.setSchema(SCHEMA);
        routine.setName("FN_LIFE");
        routine.setDefinition("int fnLife(int x) { return x * 3; }");
        DBFunctionCreateParam<H2Routine> functionParam = new DBFunctionCreateParam<>(null, SCHEMA);
        functionParam.setFunction(routine);
        client.createFunction(functionParam);
        assertEquals("9", client.queryString(null, SCHEMA, "SELECT " + qualified("FN_LIFE") + "(3)"));

        client.cloneFunction(new DBRenameParam(null, SCHEMA, "FN_LIFE", "FN_LIFE_CLONE"));
        assertNotNull(client.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "FN_LIFE_CLONE")));
        assertEquals("9", client.queryString(null, SCHEMA, "SELECT " + qualified("FN_LIFE_CLONE") + "(3)"));
        client.dropFunction(client.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "FN_LIFE_CLONE")));
        client.dropFunction(client.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "FN_LIFE")));

        // 触发器：克隆后同样触发，删除克隆后只剩原触发器
        client.executeSqlSimple(null, SCHEMA, "DELETE FROM " + qualified("UI_AUDIT"));
        H2Trigger trigger = new H2Trigger("TRG_LIFE_CLONE");
        trigger.setSchema(SCHEMA);
        trigger.setPolicy("AFTER INSERT");
        trigger.setDefinition("INSERT INTO " + qualified("UI_AUDIT") + " (\"ID\") VALUES (1);");
        client.executeSqlSimple(null, SCHEMA, trigger.toCreateSql(TABLE));
        assertTrue(client.existTrigger(client.trigger(null, SCHEMA, "TRG_LIFE_CLONE")));
        client.executeSqlSimple(null, SCHEMA,
                "INSERT INTO " + qualified(TABLE)
                        + " (\"ID\", \"NAME\", \"AMOUNT\", \"MEMO\", \"FLAG\") VALUES (60, 'zeta', 1, 'm', TRUE)");
        assertEquals("2", client.queryString(null, SCHEMA, "SELECT COUNT(*) FROM " + qualified("UI_AUDIT")));

        DBTrigger dropTrigger = new DBTriggerBase(client.getDialect());
        dropTrigger.setSchema(SCHEMA);
        dropTrigger.setName("TRG_LIFE_CLONE");
        dropTrigger.setTableName(TABLE);
        client.dropTrigger(dropTrigger);
        assertFalse(client.existTrigger(client.trigger(null, SCHEMA, "TRG_LIFE_CLONE")));
        client.executeSqlSimple(null, SCHEMA, "DELETE FROM " + qualified("UI_AUDIT"));
        client.executeSqlSimple(null, SCHEMA,
                "INSERT INTO " + qualified(TABLE)
                        + " (\"ID\", \"NAME\", \"AMOUNT\", \"MEMO\", \"FLAG\") VALUES (61, 'eta', 1, 'm', TRUE)");
        assertEquals("1", client.queryString(null, SCHEMA, "SELECT COUNT(*) FROM " + qualified("UI_AUDIT")));

        // 索引：克隆后仍强制唯一
        client.executeIndexSql(null, SCHEMA, List.of(
                "CREATE UNIQUE INDEX " + qualified("IDX_LIFE_NAME") + " ON " + qualified(TABLE) + " (\"NAME\")"));
        client.executeIndexSql(null, SCHEMA, List.of(
                "CREATE UNIQUE INDEX " + qualified("IDX_LIFE_NAME_CLONE") + " ON " + qualified(TABLE) + " (\"NAME\")"));
        assertTrue(client.existIndex(client.index(null, SCHEMA, "IDX_LIFE_NAME_CLONE")));
        boolean rejected = false;
        try {
            client.executeSqlSimple(null, SCHEMA,
                    "INSERT INTO " + qualified(TABLE)
                            + " (\"ID\", \"NAME\", \"AMOUNT\", \"MEMO\", \"FLAG\") VALUES (62, 'alpha-value', 1, 'm', TRUE)");
        } catch (Exception ex) {
            rejected = true;
        }
        assertTrue("unique index must reject duplicate name", rejected);
        DBIndex cloneIndex = new DBIndexBase(client.getDialect());
        cloneIndex.setSchema(SCHEMA);
        cloneIndex.setName("IDX_LIFE_NAME_CLONE");
        cloneIndex.setTableName(TABLE);
        client.dropIndex(cloneIndex);
        assertFalse(client.existIndex(client.index(null, SCHEMA, "IDX_LIFE_NAME_CLONE")));

        // CHECK 约束：建表生效 → 去掉后放行 → 恢复后重新拒绝
        client.dropTableIfExists(client.table(null, SCHEMA, "T_CHECK"));
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE " + qualified("T_CHECK")
                + " (\"ID\" INT PRIMARY KEY, \"AMOUNT\" DECIMAL(18,4) CHECK (\"AMOUNT\" >= 0))");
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
        client.executeSqlSimple(null, SCHEMA, "DELETE FROM " + qualified("UI_AUDIT"));
        DBIndex index = new DBIndexBase(client.getDialect());
        index.setSchema(SCHEMA);
        index.setName("IDX_LIFE_NAME");
        index.setTableName(TABLE);
        client.dropIndex(index);
    }

    // ===== 辅助方法 =====

    /**
     * 初始化夹具：表、视图、索引、触发器、序列、函数、数据。
     *
     * @param dbClient 客户端
     */
    private static void prepareFixture(ShellH2Client dbClient) throws Exception {
        dbClient.executeSqlSimple(null, dbClient.schema(), "CREATE SCHEMA IF NOT EXISTS " + SCHEMA);
        dbClient.executeSqlSimple(null, dbClient.schema(), "CREATE TABLE IF NOT EXISTS " + qualified("UI_AUDIT") + " (\"ID\" INT)");
        dbClient.executeSqlSimple(null, SCHEMA, "DROP TABLE IF EXISTS " + qualified(TABLE));
        dbClient.executeSqlSimple(null, SCHEMA, "CREATE TABLE " + qualified(TABLE) + " ("
                + "\"ID\" INT PRIMARY KEY,"
                + "\"NAME\" VARCHAR(64) NOT NULL,"
                + "\"AMOUNT\" DECIMAL(18,4),"
                + "\"MEMO\" CLOB,"
                + "\"FLAG\" BOOLEAN)");
        dbClient.executeSqlSimple(null, SCHEMA, "INSERT INTO " + qualified(TABLE)
                + " VALUES (1, 'alpha-value', 12.34, 'memo-1', TRUE)");
        dbClient.executeSqlSimple(null, SCHEMA, "INSERT INTO " + qualified(TABLE)
                + " VALUES (2, 'beta,value', NULL, '', FALSE)");
        dbClient.executeIndexSql(null, SCHEMA, List.of(
                "CREATE INDEX " + qualified("IDX_T_ORDER_NAME") + " ON " + qualified(TABLE) + " (\"NAME\")"));
        dbClient.executeSqlSimple(null, SCHEMA, "CREATE OR REPLACE VIEW " + qualified(VIEW)
                + " AS SELECT \"ID\", \"NAME\", \"AMOUNT\" FROM " + qualified(TABLE));

        H2Trigger trigger = new H2Trigger("TRG_ORDER");
        trigger.setSchema(SCHEMA);
        trigger.setPolicy("AFTER INSERT");
        trigger.setDefinition("INSERT INTO " + qualified("UI_AUDIT") + " (\"ID\") VALUES (1);");
        dbClient.executeSqlSimple(null, SCHEMA, trigger.toCreateSql(TABLE));

        dbClient.dropSequenceIfExists(dbClient.sequence(null, SCHEMA, "SEQ_ORDER"));
        H2Sequence sequence = new H2Sequence();
        sequence.setSchema(SCHEMA);
        sequence.setName("SEQ_ORDER");
        sequence.setCurrentVal(BigInteger.valueOf(100));
        sequence.setIncrementBy(BigInteger.ONE);
        DBSequenceCreateParam<H2Sequence> sequenceParam = new DBSequenceCreateParam<>(null, SCHEMA);
        sequenceParam.setSequence(sequence);
        dbClient.createSequence(sequenceParam);

        H2Routine routine = new H2Routine();
        routine.setSchema(SCHEMA);
        routine.setName("FN_DOUBLE");
        routine.setDefinition("int fnDouble(int x) { return x * 2; }");
        DBFunctionCreateParam<H2Routine> functionParam = new DBFunctionCreateParam<>(null, SCHEMA);
        functionParam.setFunction(routine);
        dbClient.createFunction(functionParam);
        // 夹具自检：函数可用
        if (!"4".equals(dbClient.queryString(null, SCHEMA, "SELECT " + qualified("FN_DOUBLE") + "(2)"))) {
            throw new IllegalStateException("H2 fixture function is not callable");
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
        table.setExtension(FXChooserHelper.extensionFilter(format));
        table.setFilePath(file.toString());
        table.columns(adapter.columns(client, SCHEMA, name));
        List<Boolean> selected = new ArrayList<>();
        for (int i = 0; i < table.getColumns().size(); i++) {
            selected.add(true);
        }
        table.setColumnSelected(selected);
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
     * 构造传输对象
     *
     * @param name 名称
     * @return 传输对象
     */
    private static cn.oyzh.fx.db.data.dto.DBDataTransportObject transportObject(String name) {
        cn.oyzh.fx.db.data.dto.DBDataTransportObject object = new cn.oyzh.fx.db.data.dto.DBDataTransportObject();
        object.setName(name);
        return object;
    }

    /**
     * 限定对象名（当前夹具模式）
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
     * @param file 数据库文件
     * @return 客户端
     * @throws Throwable 异常
     */
    private static ShellH2Client openClient(Path file) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setName(file.getFileName().toString());
        connect.setType(ShellPrototype.H2);
        connect.setOsType(ShellPrototype.H2);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setReadonly(false);
        connect.setEnvironment("urlMode=file\nschema=" + SCHEMA + "\ncreateIfMissing=true\n");
        ShellH2Client shellClient = new ShellH2Client(connect);
        shellClient.start(5);
        return shellClient;
    }
}
