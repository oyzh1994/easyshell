package cn.oyzh.easyshell.iris;

import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.IrisDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.iris.condition.IrisConditionUtil;
import cn.oyzh.easyshell.iris.generator.table.IrisTableAlertSqlGenerator;
import cn.oyzh.easyshell.iris.object.IrisColumn;
import cn.oyzh.easyshell.iris.object.IrisFunction;
import cn.oyzh.easyshell.iris.object.IrisIndex;
import cn.oyzh.easyshell.iris.object.IrisRecord;
import cn.oyzh.easyshell.iris.object.IrisRecordPrimaryKey;
import cn.oyzh.easyshell.iris.object.IrisSchema;
import cn.oyzh.easyshell.iris.object.IrisTable;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.query.iris.ShellIrisExecuteResult;
import cn.oyzh.easyshell.util.iris.ShellIrisColumnUtil;
import cn.oyzh.easyshell.util.iris.ShellIrisUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import cn.oyzh.fx.db.data.handler.DBDataTransportHandler;
import cn.oyzh.fx.db.data.handler.DataExportHandler;
import cn.oyzh.fx.db.data.handler.DataImportHandler;
import cn.oyzh.fx.db.data.handler.DataTransportHandler;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverRegistry;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.Date;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * InterSystems IRIS 数据工作流真库集成测试（Docker 容器 easyshell-iris）。
 * <p>全部经 {@link ShellDataAdapters#of(Object)} 解析 IRIS 专用适配器并回填页面参数，覆盖：
 * 8 种导出、部分列与自定义分隔符、5 种导入（含 xls/xlsx 双 excel 通道）与多文件导入、
 * 整 schema 转储/运行文件恢复（含表/视图/函数/过程/触发器/BTREE+BITMAP 索引/外键/复杂值）、
 * 结构转储与运行文件错误回调语义、跨 schema 传输选择负向断言与只传结构、触发器副作用隔离、
 * 自引用外键识别及容错不卡死同一分页 offset。</p>
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisDataWorkflowIntegrationTest {

    private static final String NS = "USER";
    private static final String SRC = "IRS_D";
    private static final String DST = "IRS_D_T";
    private static final String SRC_SCOPE = "USER." + SRC;
    private static final String DST_SCOPE = "USER." + DST;
    private static final String ITEM = "T_ITEM";
    private static final String PARENT = "T_P";
    private static final String CHILD = "T_CHILD";
    private static final String VIEW = "V_ITEM";
    private static final String FUNC = "F_LBL";
    private static final String PROC = "P_TOUCH";
    private static final String TRIG = "TR_ITEM";
    private static final String TR_SIDE = "TR_SIDE";
    private static final String PROC_SIDE = "PROC_SIDE";
    private static final String SIMPLE = "T_SIMPLE";
    private static final String TEMPORAL = "T_TEMPORAL";

    private static ShellIrisClient client;
    private static ShellDataAdapter adapter;
    private static Path workDirectory;

    /**
     * 初始化 JavaFX/驱动/列模型并创建源 schema 完整对象 fixture
     *
     * @throws Exception 异常
     */
    @BeforeClass
    public static void setUpClass() throws Exception {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        ensureIrisDriverInstalled();
        ShellIrisColumnUtil.init();
        IrisConditionUtil.ensureRegistered();
        client = openClient();
        adapter = ShellDataAdapters.of(client);
        assertTrue("IRIS data adapter must be registered: " + adapter, adapter instanceof IrisDataAdapter);
        workDirectory = Files.createTempDirectory("easyshell-iris-data-");
        recreateSchema(SRC);
        recreateSchema(DST);
        prepareSourceFixture();
    }

    /**
     * 清理测试 schema、临时文件并关闭客户端
     */
    @AfterClass
    public static void tearDownClass() {
        if (client != null) {
            dropSchemaQuietly(SRC);
            dropSchemaQuietly(DST);
            try {
                client.close();
            } catch (Exception ignored) {
            }
        }
        if (workDirectory != null && Files.exists(workDirectory)) {
            try {
                Files.walk(workDirectory).sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
            } catch (Exception ignored) {
            }
        }
    }

    @Test
    public void w01AdapterCapabilitiesScopesAndObjects() {
        assertEquals(DBDialect.IRIS, adapter.getDialect());
        ShellDataCapabilities cap = adapter.capabilities();
        List<ShellDataObjectType> expectedTypes = List.of(ShellDataObjectType.TABLE, ShellDataObjectType.VIEW,
                ShellDataObjectType.FUNCTION, ShellDataObjectType.PROCEDURE, ShellDataObjectType.TRIGGER);
        assertEquals(expectedTypes, cap.transportObjects());
        for (String format : List.of("sql", "json", "xml", "csv", "html", "xls", "xlsx", "txt")) {
            assertTrue("export format must include " + format, cap.exportFormats().contains(format));
            assertTrue(cap.supportExportFormat(format));
        }
        for (String format : List.of("json", "xml", "csv", "txt", "excel")) {
            assertTrue("import format must include " + format, cap.importFormats().contains(format));
            assertTrue(cap.supportImportFormat(format));
        }
        assertFalse(cap.supportExportFormat("unsupported_ext"));
        assertFalse(cap.supportImportFormat("unsupported_ext"));

        assertTrue("scopes must list namespace.schema style scope",
                adapter.scopes(client).contains(SRC_SCOPE));
        assertNotNull(adapter.version(client));
        assertTrue(names(adapter.objects(client, SRC_SCOPE, ShellDataObjectType.TABLE))
                .containsAll(List.of(ITEM, PARENT, CHILD, SIMPLE)));
        assertTrue(names(adapter.objects(client, SRC_SCOPE, ShellDataObjectType.VIEW)).contains(VIEW));
        assertTrue(names(adapter.objects(client, SRC_SCOPE, ShellDataObjectType.FUNCTION)).contains(FUNC));
        assertTrue(names(adapter.objects(client, SRC_SCOPE, ShellDataObjectType.PROCEDURE)).contains(PROC));
        assertTrue(names(adapter.objects(client, SRC_SCOPE, ShellDataObjectType.TRIGGER)).contains(TRIG));
        List<String> exportObjectNames = names(adapter.exportObjects(client, SRC_SCOPE));
        assertTrue(exportObjectNames.contains(ITEM) && !exportObjectNames.contains(VIEW));
        assertEquals(4, adapter.columns(client, SRC_SCOPE, SIMPLE).size());
        assertNotNull(adapter.wrapExportTable(new ShellDBDataExportTable()));
    }

    @Test
    public void w02ExportAllEightFormatsPartialColumnsAndCustomSeparators() throws Exception {
        for (String format : List.of("sql", "json", "xml", "csv", "html", "xls", "xlsx", "txt")) {
            Path file = workDirectory.resolve("full_" + format + "." + format);
            DataExportHandler handler = adapter.createExportHandler(client, SRC_SCOPE);
            adapter.applyExportHandler(handler, List.of(exportTable(ITEM, SRC_SCOPE, file, format, null)),
                    exportOptions(format, ";"));
            handler.doAction();
            assertTrue(format + " export file must exist at chosen path " + file, Files.exists(file));
            assertTrue(format + " export file must be non-empty", Files.size(file) > 0);
            if (!List.of("xls", "xlsx").contains(format)) {
                String content = Files.readString(file);
                assertTrue(format + " export must contain fixture marker alpha-中文",
                        content.contains("alpha-中文"));
            }
        }

        // Partial column selection: only ID and TXT selected, decimal value must not leak
        Path partialCsv = workDirectory.resolve("partial_item.csv");
        Path partialJson = workDirectory.resolve("partial_item.json");
        for (Path pf : List.of(partialCsv, partialJson)) {
            String format = pf.toString().endsWith("json") ? "json" : "csv";
            DataExportHandler handler = adapter.createExportHandler(client, SRC_SCOPE);
            adapter.applyExportHandler(handler,
                    List.of(exportTable(ITEM, SRC_SCOPE, pf, format, List.of("ID", "TXT"))),
                    exportOptions(format, ";"));
            handler.doAction();
            String content = Files.readString(pf);
            assertTrue(content.contains("TXT"));
            assertTrue(content.contains("alpha-中文"));
            assertFalse("unselected DEC column value must not be exported", content.contains("123456789012"));
        }

        // Custom field separator '|' and multi-table batch export in one call
        Path csvA = workDirectory.resolve("batch_a.csv");
        Path csvB = workDirectory.resolve("batch_b.csv");
        DataExportHandler batchExport = adapter.createExportHandler(client, SRC_SCOPE);
        adapter.applyExportHandler(batchExport,
                List.of(exportTable(SIMPLE, SRC_SCOPE, csvA, "csv", null),
                        exportTable(PARENT, SRC_SCOPE, csvB, "csv", null)),
                exportOptions("csv", "|"));
        batchExport.doAction();
        assertTrue(Files.size(csvA) > 0 && Files.size(csvB) > 0);
        String csvAContent = Files.readString(csvA);
        String[] csvALines = csvAContent.split("\n");
        assertTrue("csv must have header and data rows, actual: " + csvAContent, csvALines.length >= 2);
        long pipesInRow = csvALines[1].replace("\r", "").chars().filter(c -> c == '|').count();
        assertEquals("custom separator '|' must be used in exported csv, actual: " + csvAContent, 3L, pipesInRow);
    }

    @Test
    public void w03ImportFiveFormatsAndExcelDualChannelRoundtrip() throws Exception {
        for (String format : List.of("json", "xml", "csv", "txt")) {
            roundtripSimpleFormat(format, format, "T_IMP_" + format);
        }
        // excel import must accept BOTH xlsx and xls export outputs
        roundtripSimpleFormat("excel", "xlsx", "T_IMP_xlsx");
        roundtripSimpleFormat("excel", "xls", "T_IMP_xls");

        // Multi-file import batch: two files imported into two target tables in one handler run
        Path f1 = workDirectory.resolve("multi_1.csv");
        Path f2 = workDirectory.resolve("multi_2.csv");
        for (Path pf : List.of(f1, f2)) {
            DataExportHandler eh = adapter.createExportHandler(client, SRC_SCOPE);
            adapter.applyExportHandler(eh, List.of(exportTable(SIMPLE, SRC_SCOPE, pf, "csv", null)),
                    exportOptions("csv", ";"));
            eh.doAction();
        }
        String t1 = "T_IMP_BATCH_1";
        String t2 = "T_IMP_BATCH_2";
        createSimpleImportTable(SRC, t1);
        createSimpleImportTable(SRC, t2);
        DataImportHandler handler = adapter.createImportHandler(client, SRC_SCOPE);
        adapter.applyImportHandler(handler, List.of(importFile(f1, t1), importFile(f2, t2)), importOptions("csv", ";"));
        handler.doAction();
        assertEquals(3L, countRows(SRC, t1));
        assertEquals(3L, countRows(SRC, t2));
        assertEquals("alpha-simple",
                queryScalar("SELECT \"NAME\" FROM \"" + SRC + "\".\"" + t1 + "\" WHERE \"ID\" = 1"));
    }

    @Test
    public void w04ImportContinueWithErrorsOnDuplicatePrimaryKey() throws Exception {
        String target = "T_IMP_ERR_POLICY";
        createSimpleImportTable(DST, target);
        String csv = "\"ID\";\"NAME\";\"AMT\";\"NOTE\"\n"
                + "1;\"alpha-simple\";\"12.3400\";\"n1\"\n"
                + "1;\"dup-key-row\";\"99.0000\";\"dup\"\n"
                + "5;\"after-error-row\";\"5.0000\";\"n5\"\n";
        Path badCsv = workDirectory.resolve("dup_key.csv");
        Files.writeString(badCsv, csv);

        DataImportHandler strict = adapter.createImportHandler(client, DST_SCOPE);
        adapter.applyImportHandler(strict, List.of(importFile(badCsv, target)), importOptions("csv", ";"));
        strict.setContinueWithErrors(false);
        boolean strictFailed = false;
        try {
            strict.doAction();
        } catch (Exception ex) {
            strictFailed = true;
        }
        assertTrue("continueWithErrors=false must not silently succeed on duplicate PK", strictFailed);

        createSimpleImportTable(DST, target);
        DataImportHandler lenient = adapter.createImportHandler(client, DST_SCOPE);
        adapter.applyImportHandler(lenient, List.of(importFile(badCsv, target)), importOptions("csv", ";"));
        lenient.setContinueWithErrors(true);
        List<String> errors = new CopyOnWriteArrayList<>();
        lenient.setMessageHandler(errors::add);
        runWithTimeout(lenient::doAction, 30, "lenient import must terminate within 30s without spinning");
        assertFalse("lenient import must report duplicate-key error via messageHandler", errors.isEmpty());
    }

    @Test
    public void w05DumpWholeSchemaAndRunFileRestoreAllObjects() throws Throwable {
        Path dumpFile = workDirectory.resolve("iris_schema_full.sql");
        DBDataDumpHandler dump = (DBDataDumpHandler) adapter.createDumpHandler(client, SRC_SCOPE);
        dump.dumpFile(dumpFile.toFile());
        dump.setDumpType((byte) 1);
        dump.setDataType((byte) 0);
        dump.setQueryLimit(2);
        dump.setContinueWithErrors(false);
        List<String> dumpMessages = new CopyOnWriteArrayList<>();
        dump.setMessageHandler(dumpMessages::add);
        runWithTimeout(dump::doAction, 60, "dump must finish within 60s");

        String content = Files.readString(dumpFile);
        assertTrue("dump must contain Source Schema header", content.contains("Source Schema : " + SRC));
        for (String obj : List.of(ITEM, PARENT, CHILD, VIEW, FUNC, PROC, TRIG, "IX_ITEM_TXT", "IX_ITEM_BM", "alpha-中文")) {
            assertTrue("dump missing " + obj, content.contains(obj));
        }
        int createTableCount = countOccurrences(content.toUpperCase(), "CREATE TABLE");
        assertEquals("each table structure emitted exactly once",
                client.selectTables(new DBTableSelectParam(NS, SRC)).size(), createTableCount);
        assertTrue("dump must emit TIME as time-only literal, content snippet should contain '09:30:15'",
                content.contains("'09:30:15'"));
        assertFalse("dump must not emit java.sql.Time date part 1970-01-01", content.contains("'1970-01-01"));
        assertTrue("dump must emit DATE as date-only literal",
                content.contains("'2026-11-29', '09:30:15'"));

        cleanTargetSchema();
        assertEquals("target schema starts empty", 0, client.selectTables(NS, DST).size());
        DBDataRunFileHandler run = (DBDataRunFileHandler) adapter.createRunFileHandler(client, DST_SCOPE);
        run.file(dumpFile.toFile());
        run.setContinueWithErrors(false);
        List<String> runMessages = new CopyOnWriteArrayList<>();
        run.setMessageHandler(runMessages::add);
        runWithTimeout(run::doAction, 60, "run sql file restore must finish within 60s");
        assertFalse("run-file restore with continueWithErrors=false must have zero SQL errors: " + runMessages,
                runMessages.stream().anyMatch(m -> m.contains("SQLCODE") || m.startsWith("java.sql.SQLException")));
        List<String> restoredFns = new ArrayList<>();
        for (IrisFunction f : client.selectFunctions(NS, DST)) {
            restoredFns.add(f.getName());
        }
        assertTrue("restored functions must include F_LBL, got " + restoredFns, restoredFns.contains(FUNC));

        assertEquals(countRows(SRC, ITEM), countRows(DST, ITEM));
        assertEquals(countRows(SRC, PARENT), countRows(DST, PARENT));
        assertEquals(countRows(SRC, CHILD), countRows(DST, CHILD));
        assertEquals("123456789012.3400",
                queryScalar("SELECT \"DEC\" FROM \"" + DST + "\".\"" + ITEM + "\" WHERE \"ID\" = 1").toString());
        assertEquals("alpha-中文",
                queryScalar("SELECT \"TXT\" FROM \"" + DST + "\".\"" + ITEM + "\" WHERE \"ID\" = 1"));
        assertEquals(countRows(SRC, TEMPORAL), countRows(DST, TEMPORAL));
        String restoredTime = String.valueOf(queryScalar("SELECT \"TM\" FROM \"" + DST + "\".\"" + TEMPORAL
                + "\" WHERE \"ID\" = 1"));
        assertTrue("restored TIME value should contain 09:30:15, actual: " + restoredTime,
                restoredTime.contains("09:30:15"));

        // View restored and bound to TARGET table (write target-only row and verify view counts change accordingly)
        long srcViewBefore = countRows(SRC, VIEW);
        long dstViewBefore = countRows(DST, VIEW);
        client.executeSqlSimple(NS, DST, "INSERT INTO \"" + DST + "\".\"" + ITEM
                + "\" (\"ID\", \"TXT\") VALUES (9001, 'target-only')");
        assertEquals(dstViewBefore + 1, countRows(DST, VIEW));
        assertEquals("source view/table must not see target insert", srcViewBefore, countRows(SRC, VIEW));

        assertEquals("ABC", queryScalar("SELECT \"" + DST + "\".\"" + FUNC + "\"('abc')"));
        assertNotNull(client.selectProcedure(client.procedureParam(NS, DST, PROC)));
        client.executeSqlSimple(NS, DST, "CALL \"" + DST + "\".\"" + PROC + "\"(77)");
        assertEquals(1L, ((Number) queryScalar("SELECT COUNT(*) FROM \"" + DST + "\".\"" + PROC_SIDE
                + "\" WHERE \"V\" = 77")).longValue());

        // Trigger side effect on target only
        long srcSideBefore = countRows(SRC, TR_SIDE);
        long dstSideBefore = countRows(DST, TR_SIDE);
        client.executeSqlSimple(NS, DST, "INSERT INTO \"" + DST + "\".\"" + ITEM
                + "\" (\"ID\", \"TXT\") VALUES (9002, 'trig-check')");
        assertEquals(dstSideBefore + 1, countRows(DST, TR_SIDE));
        assertEquals(srcSideBefore, countRows(SRC, TR_SIDE));

        List<String> targetIdx = new ArrayList<>();
        for (IrisIndex idx : client.selectIndexes(indexByTable(DST, ITEM))) {
            targetIdx.add(idx.getName());
        }
        assertTrue("target must have BTREE index restored: " + targetIdx, targetIdx.contains("IX_ITEM_TXT"));
        assertTrue("target must have BITMAP index restored: " + targetIdx, targetIdx.contains("IX_ITEM_BM"));

        assertFalse("target trigger TR_ITEM must exist after run-file restore",
                client.selectTriggers(new DBTriggerSelectParam(NS, DST, TRIG)).isEmpty());
        assertEquals("run-file DROP TRIGGER IF EXISTS into target must NOT drop prefix source schema trigger", 1,
                client.selectTriggers(new DBTriggerSelectParam(NS, SRC, TRIG)).size());

        // Structure-only dump (dataType=1) produces DDL without INSERT rows
        Path structDump = workDirectory.resolve("iris_schema_struct.sql");
        DBDataDumpHandler dumpStruct = (DBDataDumpHandler) adapter.createDumpHandler(client, SRC_SCOPE);
        dumpStruct.dumpFile(structDump.toFile());
        dumpStruct.setDumpType((byte) 1);
        dumpStruct.setDataType((byte) 1);
        dumpStruct.setQueryLimit(5);
        dumpStruct.setContinueWithErrors(false);
        dumpStruct.doAction();
        String structSql = Files.readString(structDump);
        assertTrue(structSql.contains("CREATE TABLE"));
        assertFalse("dataType=1 structure-only dump must not write table data INSERT rows",
                structSql.contains("INSERT INTO \"" + SRC + "\".\"" + ITEM + "\""));
        assertFalse("dataType=1 structure-only dump must not write data values", structSql.contains("alpha-中文"));

        cleanTargetSchema();
        DBDataRunFileHandler runStruct = (DBDataRunFileHandler) adapter.createRunFileHandler(client, DST_SCOPE);
        runStruct.file(structDump.toFile());
        runStruct.setContinueWithErrors(false);
        runStruct.doAction();
        assertTrue(client.existTable(client.table(NS, DST, ITEM)));
        assertEquals(0L, countRows(DST, ITEM));
    }

    @Test
    public void w06RunSqlFileErrorReportedViaMessageAndHonorsContinueFlag() throws Exception {
        cleanTargetSchema();
        String header = "/*\n Source Schema : " + SRC + "\n*/\n";
        String ok1 = "CREATE TABLE \"" + DST + "\".\"RUN_OK_1\" (\"ID\" INTEGER PRIMARY KEY, \"V\" VARCHAR(20))";
        String bad = "CREATE TABLE \"" + DST + "\".\"RUN_BAD\" (\"ID\" INVALID_TYPE_ZZ)";
        String ok2 = "CREATE TABLE \"" + DST + "\".\"RUN_OK_2\" (\"ID\" INTEGER PRIMARY KEY)";
        String ins = "INSERT INTO \"" + DST + "\".\"RUN_OK_1\" (\"ID\", \"V\") VALUES (1, 'from-run-file')";

        Path stopFile = workDirectory.resolve("run_stop.sql");
        Files.writeString(stopFile, header + ok1 + ";\n" + bad + ";\n" + ok2 + ";\n", StandardCharsets.UTF_8);
        List<String> stopMsgs = new ArrayList<>();
        DBDataRunFileHandler stopH = (DBDataRunFileHandler) adapter.createRunFileHandler(client, DST_SCOPE);
        stopH.file(stopFile.toFile());
        stopH.setContinueWithErrors(false);
        stopH.setMessageHandler(stopMsgs::add);
        stopH.doAction();
        assertTrue("first statement before failure executed", tableExistsIn(DST, "RUN_OK_1"));
        assertFalse("statement after failure must NOT execute when continueWithErrors=false", tableExistsIn(DST, "RUN_OK_2"));
        assertFalse("run-file error reported via messageHandler (not thrown)", stopMsgs.isEmpty());

        client.executeSqlSimple(NS, DST, "DROP TABLE IF EXISTS \"" + DST + "\".\"RUN_OK_1\"");
        client.executeSqlSimple(NS, DST, "DROP TABLE IF EXISTS \"" + DST + "\".\"RUN_OK_2\"");
        Path contFile = workDirectory.resolve("run_continue.sql");
        Files.writeString(contFile, header + ok1 + ";\n" + bad + ";\n" + ok2 + ";\n" + ins + ";\n", StandardCharsets.UTF_8);
        List<String> contMsgs = new ArrayList<>();
        DBDataRunFileHandler contH = (DBDataRunFileHandler) adapter.createRunFileHandler(client, DST_SCOPE);
        contH.file(contFile.toFile());
        contH.setContinueWithErrors(true);
        contH.setMessageHandler(contMsgs::add);
        contH.doAction();
        assertTrue(contMsgs.size() > 0);
        assertTrue("statement after failure executes when continueWithErrors=true", tableExistsIn(DST, "RUN_OK_2"));
        assertEquals("batched INSERT executed via insertBatch, messages=" + contMsgs, 1L, countRows(DST, "RUN_OK_1"));
    }

    @Test
    public void w11RunSqlFileBatchFailureDoesNotSkipFollowingDdl() throws Exception {
        cleanTargetSchema();
        String header = "/*\n Source Schema : " + SRC + "\n*/\n";
        String createBad = "CREATE TABLE \"" + DST + "\".\"RUN_TIME_BAD\" (\"ID\" INTEGER PRIMARY KEY, \"TM\" TIME)";
        String badInsert = "INSERT INTO \"" + DST + "\".\"RUN_TIME_BAD\" (\"ID\", \"TM\") "
                + "VALUES (1, '1970-01-01 09:30:15')";
        String createNext = "CREATE TABLE \"" + DST + "\".\"RUN_TIME_NEXT\" (\"ID\" INTEGER PRIMARY KEY)";
        String insertNext = "INSERT INTO \"" + DST + "\".\"RUN_TIME_NEXT\" (\"ID\") VALUES (1)";
        Path file = workDirectory.resolve("run_batch_failure_then_ddl.sql");
        Files.writeString(file, header + createBad + ";\n" + badInsert + ";\n" + createNext + ";\n"
                + insertNext + ";\n", StandardCharsets.UTF_8);
        List<String> messages = new CopyOnWriteArrayList<>();
        DBDataRunFileHandler run = (DBDataRunFileHandler) adapter.createRunFileHandler(client, DST_SCOPE);
        run.file(file.toFile());
        run.setContinueWithErrors(true);
        run.setMessageHandler(messages::add);
        run.doAction();
        assertTrue("table before failed batch must exist", tableExistsIn(DST, "RUN_TIME_BAD"));
        assertFalse("failed TIME insert must be reported", messages.isEmpty());
        assertTrue("DDL after failed batch must still execute", tableExistsIn(DST, "RUN_TIME_NEXT"));
        assertEquals("INSERT after DDL must be restored", 1L, countRows(DST, "RUN_TIME_NEXT"));
    }

    @Test
    public void w07TransportAllObjectTypesWithSmallPageSizeAndTriggerIsolation() throws Throwable {
        cleanTargetSchema();
        Map<ShellDataObjectType, List<DBDataTransportObject>> objects = emptySelectionMap();
        objects.put(ShellDataObjectType.TABLE, List.of(transportObject(ITEM), transportObject(PARENT),
                transportObject(CHILD), transportObject(TR_SIDE), transportObject(PROC_SIDE)));
        objects.put(ShellDataObjectType.VIEW, List.of(transportObject(VIEW)));
        objects.put(ShellDataObjectType.FUNCTION, List.of(transportObject(FUNC)));
        objects.put(ShellDataObjectType.PROCEDURE, List.of(transportObject(PROC)));
        objects.put(ShellDataObjectType.TRIGGER, List.of(transportObject(TRIG)));

        DataTransportHandler handler = adapter.createTransportHandler();
        DBDataTransportHandler pageHandler = (DBDataTransportHandler) handler;
        pageHandler.setSelectLimit(2);
        pageHandler.setInsertLimit(2);
        pageHandler.setBatchLimit(5);
        adapter.applyTransportHandler(handler, client, client, SRC_SCOPE, DST_SCOPE, 0, objects);
        handler.setContinueWithErrors(false);
        List<String> messages = new CopyOnWriteArrayList<>();
        handler.setMessageHandler(messages::add);
        runWithTimeout(handler::doAction, 60, "full transport with selectLimit=2 must terminate and not spin");

        assertEquals(5L, countRows(DST, ITEM));
        assertEquals(3L, countRows(DST, PARENT));
        assertEquals(countRows(SRC, CHILD), countRows(DST, CHILD));
        assertEquals("123456789012.3400",
                queryScalar("SELECT \"DEC\" FROM \"" + DST + "\".\"" + ITEM + "\" WHERE \"ID\" = 1").toString());
        assertEquals("alpha-中文",
                queryScalar("SELECT \"TXT\" FROM \"" + DST + "\".\"" + ITEM + "\" WHERE \"ID\" = 1"));

        client.executeSqlSimple(NS, DST, "INSERT INTO \"" + DST + "\".\"" + ITEM
                + "\" (\"ID\", \"TXT\") VALUES (9501, 'v-dst')");
        assertEquals("target view sees target insert", 6L, countRows(DST, VIEW));
        assertEquals("source table not changed by target insert", 5L, countRows(SRC, ITEM));

        assertEquals("XYZ", queryScalar("SELECT \"" + DST + "\".\"" + FUNC + "\"('xyz')"));
        assertNotNull(client.selectProcedure(client.procedureParam(NS, DST, PROC)));

        long srcSide = countRows(SRC, TR_SIDE);
        long dstSide = countRows(DST, TR_SIDE);
        client.executeSqlSimple(NS, DST, "INSERT INTO \"" + DST + "\".\"" + ITEM
                + "\" (\"ID\", \"TXT\") VALUES (9502, 'iso')");
        assertEquals(dstSide + 1, countRows(DST, TR_SIDE));
        assertEquals(srcSide, countRows(SRC, TR_SIDE));

        List<String> idxNames = new ArrayList<>();
        for (IrisIndex idx : client.selectIndexes(indexByTable(DST, ITEM))) {
            idxNames.add(idx.getName());
        }
        assertTrue("transported table must include indexes: " + idxNames,
                idxNames.contains("IX_ITEM_TXT") && idxNames.contains("IX_ITEM_BM"));
    }

    @Test
    public void w08TransportSelectionEmptyListAndDataTypeStructureOnly() throws Throwable {
        cleanTargetSchema();
        Map<ShellDataObjectType, List<DBDataTransportObject>> onlyFn = emptySelectionMap();
        onlyFn.put(ShellDataObjectType.FUNCTION, List.of(transportObject(FUNC)));
        runTransport(onlyFn, 0, 5000);
        assertNotNull(client.selectFunction(client.functionParam(NS, DST, FUNC)));
        assertEquals(0, client.selectTables(NS, DST).size());
        assertEquals(0, client.selectViews(NS, DST).size());
        assertEquals(0, client.selectProcedures(NS, DST).size());
        assertTrue(client.selectTriggers(new DBTriggerSelectParam(NS, DST, null)).isEmpty());

        cleanTargetSchema();
        Map<ShellDataObjectType, List<DBDataTransportObject>> onlyTable = emptySelectionMap();
        onlyTable.put(ShellDataObjectType.TABLE, List.of(transportObject(PARENT)));
        runTransport(onlyTable, 0, 5000);
        assertEquals(3L, countRows(DST, PARENT));
        assertFalse(client.existTable(client.table(NS, DST, ITEM)));
        assertFalse(client.existTable(client.table(NS, DST, CHILD)));
        assertNull(client.selectFunction(client.functionParam(NS, DST, FUNC)));
        assertNull(client.selectView(new DBViewSelectParam(NS, DST, VIEW)));

        cleanTargetSchema();
        Map<ShellDataObjectType, List<DBDataTransportObject>> structOnly = emptySelectionMap();
        structOnly.put(ShellDataObjectType.TABLE, List.of(transportObject(PARENT), transportObject(ITEM)));
        runTransport(structOnly, 1, 2);
        assertTrue(client.existTable(client.table(NS, DST, PARENT)));
        assertTrue(client.existTable(client.table(NS, DST, ITEM)));
        assertEquals(0L, countRows(DST, PARENT));
        assertEquals(0L, countRows(DST, ITEM));
    }

    @Test
    public void w09TransportContinueWithErrorsOuterTableFailureDoesNotKillLaterTables() throws Throwable {
        String orphanChild = "T_Z_ORPHAN_FK";
        String refParent = "T_Z_REF_P";
        try {
            client.executeSqlSimple(NS, SRC, "DROP TABLE IF EXISTS \"" + SRC + "\".\"" + orphanChild + "\"");
            client.executeSqlSimple(NS, SRC, "DROP TABLE IF EXISTS \"" + SRC + "\".\"" + refParent + "\"");
            client.executeSqlSimple(NS, SRC, "CREATE TABLE \"" + SRC + "\".\"" + refParent + "\" (\"ID\" INTEGER PRIMARY KEY)");
            client.executeSqlSimple(NS, SRC, "INSERT INTO \"" + SRC + "\".\"" + refParent + "\" (\"ID\") VALUES (1)");
            client.executeSqlSimple(NS, SRC, "CREATE TABLE \"" + SRC + "\".\"" + orphanChild
                    + "\" (\"ID\" INTEGER PRIMARY KEY, \"PID\" INTEGER, CONSTRAINT \"FK_Z_ORPHAN\" FOREIGN KEY (\"PID\") REFERENCES \""
                    + SRC + "\".\"" + refParent + "\" (\"ID\"))");

            cleanTargetSchema();
            Map<ShellDataObjectType, List<DBDataTransportObject>> objects = emptySelectionMap();
            objects.put(ShellDataObjectType.TABLE, List.of(transportObject(orphanChild), transportObject(PARENT)));
            DataTransportHandler lenient = adapter.createTransportHandler();
            adapter.applyTransportHandler(lenient, client, client, SRC_SCOPE, DST_SCOPE, 0, objects);
            lenient.setContinueWithErrors(true);
            List<String> msgs = new CopyOnWriteArrayList<>();
            lenient.setMessageHandler(msgs::add);
            final boolean[] ran = {false};
            runWithTimeout(() -> {
                lenient.doAction();
                ran[0] = true;
            }, 45, "continueWithErrors=true transport with failing FK table must finish without hanging");
            assertTrue(ran[0]);
            assertEquals(3L, countRows(DST, PARENT));
            assertFalse(client.existTable(client.table(NS, DST, orphanChild)));
            assertFalse("failure must be reported via messageHandler", msgs.isEmpty());

            cleanTargetSchema();
            DataTransportHandler strict = adapter.createTransportHandler();
            adapter.applyTransportHandler(strict, client, client, SRC_SCOPE, DST_SCOPE, 0, objects);
            strict.setContinueWithErrors(false);
            boolean threw = false;
            try {
                strict.doAction();
            } catch (Exception ex) {
                threw = true;
            }
            assertTrue("continueWithErrors=false must propagate transport error", threw);
        } finally {
            client.executeSqlSimple(NS, SRC, "DROP TABLE IF EXISTS \"" + SRC + "\".\"" + orphanChild + "\"");
            client.executeSqlSimple(NS, SRC, "DROP TABLE IF EXISTS \"" + SRC + "\".\"" + refParent + "\"");
        }
    }

    @Test
    public void w10SelfReferenceConstraintNamesAndSelfRefTableTransport() throws Throwable {
        String selfTbl = "T_SELF_REF";
        try {
            client.executeSqlSimple(NS, SRC, "DROP TABLE IF EXISTS \"" + SRC + "\".\"" + selfTbl + "\"");
            client.executeSqlSimple(NS, SRC, "CREATE TABLE \"" + SRC + "\".\"" + selfTbl
                    + "\" (\"ID\" INTEGER PRIMARY KEY, \"PID\" INTEGER, CONSTRAINT \"FK_SELF_PID\" FOREIGN KEY (\"PID\") REFERENCES \""
                    + SRC + "\".\"" + selfTbl + "\" (\"ID\"))");
            client.executeSqlSimple(NS, SRC, "INSERT INTO \"" + SRC + "\".\"" + selfTbl + "\" (\"ID\", \"PID\") VALUES (1, NULL)");
            client.executeSqlSimple(NS, SRC, "INSERT INTO \"" + SRC + "\".\"" + selfTbl + "\" (\"ID\", \"PID\") VALUES (2, 1)");

            List<String> names = ShellIrisUtil.selectSelfReferenceConstraintNames(client, NS, SRC, selfTbl);
            assertTrue("self-referencing constraint must be detected: " + names, names.contains("FK_SELF_PID"));
            assertTrue(ShellIrisUtil.selectSelfReferenceConstraintNames(client, NS, SRC, CHILD).isEmpty());
            assertNotNull(ShellIrisUtil.constraintDdl(SRC, selfTbl, names, false));

            cleanTargetSchema();
            Map<ShellDataObjectType, List<DBDataTransportObject>> objects = emptySelectionMap();
            objects.put(ShellDataObjectType.TABLE, List.of(transportObject(selfTbl)));
            runTransport(objects, 0, 1);
            assertEquals(2L, countRows(DST, selfTbl));
            assertEquals("1", queryScalar("SELECT \"PID\" FROM \"" + DST + "\".\"" + selfTbl + "\" WHERE \"ID\" = 2").toString());
        assertEquals("self-ref table row count", 2L, countRows(DST, selfTbl));
        } finally {
            client.executeSqlSimple(NS, SRC, "DROP TABLE IF EXISTS \"" + SRC + "\".\"" + selfTbl + "\"");
        }
    }

    private static void roundtripSimpleFormat(String importFormat, String exportFormat, String targetTable) throws Exception {
        Path file = workDirectory.resolve("src_" + exportFormat + "." + exportFormat);
        DataExportHandler eh = adapter.createExportHandler(client, SRC_SCOPE);
        adapter.applyExportHandler(eh, List.of(exportTable(SIMPLE, SRC_SCOPE, file, exportFormat, null)),
                exportOptions(exportFormat, ";"));
        eh.doAction();
        assertTrue(file + " must be non-empty", Files.size(file) > 0);

        createSimpleImportTable(SRC, targetTable);
        DataImportHandler ih = adapter.createImportHandler(client, SRC_SCOPE);
        adapter.applyImportHandler(ih, List.of(importFile(file, targetTable)), importOptions(importFormat, ";"));
        ih.setContinueWithErrors(false);
        ih.doAction();

        assertEquals(importFormat + " import row count", 3L, countRows(SRC, targetTable));
        assertEquals(importFormat + " name row 1", "alpha-simple",
                queryScalar("SELECT \"NAME\" FROM \"" + SRC + "\".\"" + targetTable + "\" WHERE \"ID\" = 1"));
        Object amt = queryScalar("SELECT \"AMT\" FROM \"" + SRC + "\".\"" + targetTable + "\" WHERE \"ID\" = 1");
        assertEquals(importFormat + " decimal precision", 0,
                new BigDecimal("12.3400").compareTo(new BigDecimal(amt.toString())));
        assertEquals(importFormat + " note row 3", "中文note",
                queryScalar("SELECT \"NOTE\" FROM \"" + SRC + "\".\"" + targetTable + "\" WHERE \"ID\" = 3"));
        client.executeSqlSimple(NS, SRC, "DROP TABLE IF EXISTS \"" + SRC + "\".\"" + targetTable + "\"");
    }

    private static void runTransport(Map<ShellDataObjectType, List<DBDataTransportObject>> objects, int dataType, int selectLimit) throws Exception {
        DataTransportHandler handler = adapter.createTransportHandler();
        ((DBDataTransportHandler) handler).setSelectLimit(selectLimit);
        adapter.applyTransportHandler(handler, client, client, SRC_SCOPE, DST_SCOPE, dataType, objects);
        handler.setContinueWithErrors(false);
        handler.doAction();
    }

    private static Map<ShellDataObjectType, List<DBDataTransportObject>> emptySelectionMap() {
        Map<ShellDataObjectType, List<DBDataTransportObject>> map = new EnumMap<>(ShellDataObjectType.class);
        for (ShellDataObjectType type : adapter.capabilities().transportObjects()) {
            map.put(type, List.of());
        }
        map.put(ShellDataObjectType.SEQUENCE, List.of());
        map.put(ShellDataObjectType.CUSTOM_TYPE, List.of());
        return map;
    }

    private static DBDataTransportObject transportObject(String name) {
        DBDataTransportObject object = new DBDataTransportObject();
        object.setName(name);
        return object;
    }

    private static ShellDataExportTable exportTable(String name, String scope, Path file, String format,
                                                    List<String> onlyColumns) {
        ShellDBDataExportTable table = new ShellDBDataExportTable();
        table.setName(name);
        table.setSelected(true);
        table.setExtension(FXChooserHelper.extensionFilter(format));
        table.setFilePath(file.toString());
        table.columns(adapter.columns(client, scope, name));
        List<Boolean> selected = new ArrayList<>();
        for (DBColumn col : table.getColumns()) {
            selected.add(onlyColumns == null || onlyColumns.contains(col.getName()));
        }
        table.setColumnSelected(selected);
        return table;
    }

    private static ShellDataExportOptions exportOptions(String format, String separator) {
        ShellDataExportOptions options = new ShellDataExportOptions();
        options.setFileType(format);
        options.setDateFormat("yyyy-MM-dd HH:mm:ss");
        options.setFieldSeparator(separator);
        options.setRecordSeparator("\n");
        options.setIncludeTitle(true);
        options.setTxtIdentifier("\"");
        return options;
    }

    private static ShellDataImportFile importFile(Path file, String targetTable) {
        ShellDataImportFile fileDto = new ShellDataImportFile();
        fileDto.setFile(file.toFile());
        fileDto.setTargetTableName(targetTable);
        return fileDto;
    }

    private static ShellDataImportOptions importOptions(String format, String separator) {
        ShellDataImportOptions options = new ShellDataImportOptions();
        options.setFileType(format);
        options.setDateFormat("yyyy-MM-dd HH:mm:ss");
        options.setFieldSeparator(separator);
        options.setRecordSeparator("\n");
        options.setTxtIdentifier("\"");
        options.setImportMode("insert");
        options.setColumnIndex(0);
        options.setDataRowStarts(2);
        return options;
    }

    private static DBIndexSelectParam indexByTable(String schema, String table) {
        DBIndexSelectParam p = new DBIndexSelectParam(NS, schema, null);
        p.setTableName(table);
        return p;
    }

    private static void prepareSourceFixture() throws Exception {
        client.executeSqlSimple(NS, SRC, "CREATE TABLE \"" + SRC + "\".\"" + PARENT
                + "\" (\"ID\" INTEGER NOT NULL PRIMARY KEY, \"PNAME\" VARCHAR(40))");
        for (int i = 1; i <= 3; i++) {
            client.executeSqlSimple(NS, SRC, "INSERT INTO \"" + SRC + "\".\"" + PARENT
                    + "\" (\"ID\", \"PNAME\") VALUES (" + i + ", 'parent-" + i + "')");
        }

        client.executeSqlSimple(NS, SRC, "CREATE TABLE \"" + SRC + "\".\"" + CHILD
                + "\" (\"ID\" INTEGER NOT NULL PRIMARY KEY, \"P_ID\" INTEGER, CONSTRAINT \"FK_ITEM_P\" FOREIGN KEY (\"P_ID\") REFERENCES \""
                + SRC + "\".\"" + PARENT + "\" (\"ID\") ON DELETE NO ACTION ON UPDATE CASCADE)");
        client.executeSqlSimple(NS, SRC, "INSERT INTO \"" + SRC + "\".\"" + CHILD + "\" (\"ID\", \"P_ID\") VALUES (10, 1)");
        client.executeSqlSimple(NS, SRC, "INSERT INTO \"" + SRC + "\".\"" + CHILD + "\" (\"ID\", \"P_ID\") VALUES (11, 2)");

        IrisColumn id = modelCol("ID", "INTEGER", null, null);
        id.setPrimaryKey(true);
        id.setNullable(false);
        List<IrisColumn> itemCols = new ArrayList<>();
        itemCols.add(id);
        itemCols.add(modelCol("DEC", "NUMERIC", 18, 4));
        itemCols.add(modelCol("TXT", "VARCHAR", 120, null));
        itemCols.add(modelCol("BIN", "VARBINARY", 64, null));
        itemCols.add(modelCol("FLAG", "BIT", null, null));
        itemCols.add(modelCol("D", "DATE", null, null));
        createModelTable(SRC, ITEM, itemCols);

        byte[] bin = new byte[]{0, 1, 2, 13, 10, 34, 39, 127, -1, -128};
        for (int i = 1; i <= 5; i++) {
            IrisRecord rec = new IrisRecord(DBColumns.of(itemCols));
            rec.putValue("ID", i);
            rec.putValue("DEC", new BigDecimal(i == 1 ? "123456789012.3400" : (i * 10) + ".2500"));
            rec.putValue("TXT", i == 1 ? "alpha-中文" : (i == 2 ? "beta'quote" : "row-" + i));
            rec.putValue("BIN", bin);
            rec.putValue("FLAG", i % 2 == 1);
            rec.putValue("D", Date.valueOf("2026-12-30"));
            DBRecordInsertParam<IrisRecordPrimaryKey> p = new DBRecordInsertParam<>(NS, SRC);
            p.setTableName(ITEM);
            p.setRecord(rec.getRecordData());
            client.insertRecord(p);
        }

        IrisIndex btree = new IrisIndex("IX_ITEM_TXT");
        btree.setMethod("BTREE");
        btree.setType("INDEX");
        btree.setUnique(false);
        btree.addColumn("TXT");
        client.executeSqlSimple(NS, SRC,
                IrisTableAlertSqlGenerator.createIndexSql(btree, "\"" + SRC + "\".\"" + ITEM + "\""));
        IrisIndex bitmap = new IrisIndex("IX_ITEM_BM");
        bitmap.setMethod("BITMAP");
        bitmap.setType("INDEX");
        bitmap.setUnique(false);
        bitmap.addColumn("FLAG");
        client.executeSqlSimple(NS, SRC,
                IrisTableAlertSqlGenerator.createIndexSql(bitmap, "\"" + SRC + "\".\"" + ITEM + "\""));

        client.executeSqlSimple(NS, SRC, "CREATE VIEW \"" + SRC + "\".\"" + VIEW
                + "\" AS SELECT \"ID\", \"TXT\" FROM \"" + SRC + "\".\"" + ITEM + "\"");

        client.executeSqlSimple(NS, SRC, "CREATE FUNCTION \"" + SRC + "\".\"" + FUNC + "\"(a VARCHAR(64)) RETURNS VARCHAR(64) "
                + "BEGIN SELECT UPPER(:a) INTO :r; RETURN :r; END");
        assertEquals("ABC", queryScalar("SELECT \"" + SRC + "\".\"" + FUNC + "\"('abc')"));

        client.executeSqlSimple(NS, SRC, "CREATE TABLE \"" + SRC + "\".\"" + PROC_SIDE + "\" (\"V\" INTEGER)");
        client.executeSqlSimple(NS, SRC, "CREATE PROCEDURE \"" + SRC + "\".\"" + PROC + "\"(IN x INTEGER) "
                + "BEGIN INSERT INTO \"" + SRC + "\".\"" + PROC_SIDE + "\" (\"V\") VALUES (:x); END");
        client.executeSqlSimple(NS, SRC, "CALL \"" + SRC + "\".\"" + PROC + "\"(5)");
        assertEquals(1L, countRows(SRC, PROC_SIDE));

        client.executeSqlSimple(NS, SRC, "CREATE TABLE \"" + SRC + "\".\"" + TR_SIDE + "\" (\"V\" INTEGER)");
        String body = "INSERT INTO \"" + SRC + "\".\"" + TR_SIDE + "\" (\"V\") VALUES (1);";
        String triggerDdl = ShellIrisHelper.buildTriggerCreateSql(SRC, TRIG, ITEM, "AFTER", "INSERT", body);
        client.executeTriggerSql(NS, SRC, List.of(ShellTriggerHelper.stripTerminator(triggerDdl)));
        assertFalse(client.selectTriggers(new DBTriggerSelectParam(NS, SRC, TRIG)).isEmpty());

        createSimpleImportTable(SRC, SIMPLE);
        client.executeSqlSimple(NS, SRC, "INSERT INTO \"" + SRC + "\".\"" + SIMPLE
                + "\" (\"ID\", \"NAME\", \"AMT\", \"NOTE\") VALUES (1, 'alpha-simple', 12.3400, 'n1')");
        client.executeSqlSimple(NS, SRC, "INSERT INTO \"" + SRC + "\".\"" + SIMPLE
                + "\" (\"ID\", \"NAME\", \"AMT\", \"NOTE\") VALUES (2, 'beta', 0.5000, '')");
        client.executeSqlSimple(NS, SRC, "INSERT INTO \"" + SRC + "\".\"" + SIMPLE
                + "\" (\"ID\", \"NAME\", \"AMT\", \"NOTE\") VALUES (3, 'gamma', 7.1250, '中文note')");

        client.executeSqlSimple(NS, SRC, "CREATE TABLE \"" + SRC + "\".\"" + TEMPORAL
                + "\" (\"ID\" INTEGER NOT NULL PRIMARY KEY, \"D\" DATE, \"TM\" TIME, \"TS\" TIMESTAMP)");
        client.executeSqlSimple(NS, SRC, "INSERT INTO \"" + SRC + "\".\"" + TEMPORAL
                + "\" (\"ID\", \"D\", \"TM\", \"TS\") VALUES (1, '2026-11-29', '09:30:15', '2026-11-29 09:30:15')");
    }

    private static void createSimpleImportTable(String schema, String name) {
        client.executeSqlSimple(NS, schema, "DROP TABLE IF EXISTS \"" + schema + "\".\"" + name + "\"");
        client.executeSqlSimple(NS, schema, "CREATE TABLE \"" + schema + "\".\"" + name
                + "\" (\"ID\" INTEGER NOT NULL PRIMARY KEY, \"NAME\" VARCHAR(64), \"AMT\" NUMERIC(18,4), \"NOTE\" VARCHAR(200))");
    }

    private static void createModelTable(String schema, String name, List<IrisColumn> cols) {
        IrisTable table = new IrisTable();
        table.setDbName(NS);
        table.setSchema(schema);
        table.setName(name);
        DBTableCreateParam<IrisTable> param = new DBTableCreateParam<>(table);
        param.setDbName(NS);
        param.setSchema(schema);
        param.setTableName(name);
        param.setTable(table);
        param.setColumns(DBColumns.of(cols));
        client.createTable(param);
    }

    private static IrisColumn modelCol(String name, String type, Integer size, Integer digits) {
        IrisColumn c = new IrisColumn();
        c.setDbName(NS);
        c.setName(name);
        c.setType(type);
        c.setSize(size);
        c.setDigits(digits);
        c.setNullable(true);
        c.setPosition(1);
        c.initStatus();
        return c;
    }

    private static void cleanTargetSchema() {
        dropSchemaQuietly(DST);
        recreateSchema(DST);
    }

    private static void recreateSchema(String schema) {
        dropSchemaQuietly(schema);
        IrisSchema model = new IrisSchema();
        model.setName(schema);
        model.setDbName(NS);
        client.createSchema(model);
    }

    private static void dropSchemaQuietly(String schema) {
        try {
            client.executeSqlSimple(NS, schema, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
        } catch (Exception ignored) {
        }
    }

    private static boolean tableExistsIn(String schema, String table) throws Exception {
        return client.existTable(client.table(NS, schema, table));
    }

    private static long countRows(String schema, String table) {
        return ((Number) queryScalar("SELECT COUNT(*) FROM \"" + schema + "\".\"" + table + "\"")).longValue();
    }

    private static Object queryScalar(String sql) {
        DBQueryResults<ShellIrisExecuteResult> results = client.executeSql(NS, SRC, sql);
        assertTrue("query must succeed: " + sql + " -> " + results.getErrMsg(), results.isSuccess());
        assertFalse(results.getResults().isEmpty());
        ShellIrisExecuteResult first = results.getResults().get(0);
        assertTrue(first.getMsg(), first.isSuccess());
        assertNotNull(first.getRecords());
        assertFalse(first.getRecords().isEmpty());
        IrisRecord row = first.getRecords().get(0);
        return row.getValue(first.columnList().get(0).getName());
    }

    private static int countOccurrences(String text, String token) {
        int count = 0;
        int idx = 0;
        while ((idx = text.indexOf(token, idx)) >= 0) {
            count++;
            idx += token.length();
        }
        return count;
    }

    private static List<String> names(List<? extends DBName> objects) {
        List<String> list = new ArrayList<>();
        for (DBName o : objects) {
            list.add(o.getName());
        }
        return list;
    }

    private interface CheckedAction {
        void run() throws Exception;
    }

    private static void runWithTimeout(CheckedAction action, int timeoutSeconds, String message) throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        Thread worker = new Thread(() -> {
            try {
                action.run();
            } catch (Throwable t) {
                error.set(t);
            }
        }, "iris-workflow-test-worker");
        worker.setDaemon(true);
        worker.start();
        worker.join(TimeUnit.SECONDS.toMillis(timeoutSeconds));
        assertTrue(message, !worker.isAlive());
        if (error.get() != null) {
            if (error.get() instanceof Exception e) {
                throw e;
            }
            throw new AssertionError(error.get());
        }
    }

    private static ShellIrisClient openClient() throws Exception {
        ShellConnect connect = new ShellConnect();
        connect.setName("iris-data-it");
        connect.setType(ShellPrototype.IRIS);
        connect.setOsType(ShellPrototype.IRIS);
        connect.setHost("127.0.0.1:11972");
        connect.setDatabase(NS);
        connect.setUser("_SYSTEM");
        connect.setPassword("Iris#Pass2026");
        connect.setConnectTimeOut(15);
        ShellDBProviderConfig.select(connect, "iris-jdbc", "3.11.1", JdbcDriverVersion.SOURCE_REMOTE);
        ShellIrisClient cl = new ShellIrisClient(connect);
        try {
            cl.start(30000);
        } catch (Throwable th) {
            throw new IllegalStateException("IRIS client start failed", th);
        }
        assertTrue("IRIS real connection required", cl.isConnected());
        return cl;
    }

    private static void ensureIrisDriverInstalled() throws Exception {
        JdbcDriver driver = JdbcDriverRegistry.findById(ShellJdbcDriverContext.MANAGER.list(), "iris-jdbc");
        assertNotNull("iris-jdbc missing in drivers.json", driver);
        JdbcDriverVersion installed = driver.findVersion("3.11.1");
        if (installed == null || !installed.isInstalled()) {
            Path jarSource = Paths.get(System.getProperty("user.home"), ".m2", "repository", "com", "intersystems",
                    "intersystems-jdbc", "3.11.1", "intersystems-jdbc-3.11.1.jar");
            assertTrue("IRIS JDBC jar not found locally", Files.isRegularFile(jarSource));
            Path versionDir = ShellJdbcDriverContext.REGISTRY.versionDir(driver, JdbcDriverVersion.SOURCE_REMOTE, "3.11.1");
            Files.createDirectories(versionDir);
            Files.copy(jarSource, versionDir.resolve("intersystems-jdbc-3.11.1.jar"), StandardCopyOption.REPLACE_EXISTING);
            JdbcDriverVersion version = new JdbcDriverVersion();
            version.setVersion("3.11.1");
            version.setCoordinate("com.intersystems:intersystems-jdbc:3.11.1");
            version.setJarFile("intersystems-jdbc-3.11.1.jar");
            version.setDriverClass("com.intersystems.jdbc.IRISDriver");
            version.setSource(JdbcDriverVersion.SOURCE_REMOTE);
            version.setDepFiles(List.of());
            ShellJdbcDriverContext.REGISTRY.writeMetadata(versionDir, driver, version);
        }
    }
}
