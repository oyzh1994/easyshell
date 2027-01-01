package cn.oyzh.easyshell.phoenix;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.PhoenixDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.phoenix.ShellPhoenixClient;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.phoenix.ShellPhoenixColumnUtil;
import cn.oyzh.easyshell.util.phoenix.ShellPhoenixConditionUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import cn.oyzh.fx.db.data.handler.DataExportHandler;
import cn.oyzh.fx.db.data.handler.DataImportHandler;
import cn.oyzh.fx.db.data.handler.DataTransportHandler;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Phoenix 数据导入导出、转储恢复、跨模式传输与 SQL 文件执行真库集成测试。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class PhoenixDataWorkflowIntegrationTest {

    private static final String SRC = "PHX_DATA_SRC";

    private static final String TARGET = "PHX_DATA_DST";

    private static final String COMPLEX = "PHX_DATA_COMPLEX";

    private static final String TABLE = "t_data_book";

    private static final String VIEW = "v_data_book";

    private static ShellPhoenixClient client;

    private static ShellDataAdapter adapter;

    private static Path workDirectory;

    @BeforeClass
    public static void setUpClass() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        ShellPhoenixColumnUtil.init();
        ShellPhoenixConditionUtil.ensureRegistered();
        ShellConnect connect = new ShellConnect();
        connect.setId("phoenix-data-" + UUID.randomUUID());
        connect.setType(ShellPrototype.PHOENIX);
        connect.setOsType(ShellPrototype.PHOENIX);
        connect.setHost("127.0.0.1:18765");
        connect.setUser("phoenix");
        connect.setPassword("");
        connect.setConnectTimeOut(15);
        ShellDBProviderConfig.select(connect, "phoenix-jdbc", "6.0.0", "remote");
        client = new ShellPhoenixClient(connect);
        client.start(15000);
        cleanupScope(SRC, TABLE, VIEW);
        cleanupScope(TARGET, TABLE, VIEW);
        cleanupComplex(COMPLEX);
        execute("CREATE SCHEMA \"" + SRC + "\"");
        execute("CREATE SCHEMA \"" + TARGET + "\"");
        execute("CREATE TABLE \"" + SRC + "\".\"" + TABLE
                + "\" (\"id\" INTEGER PRIMARY KEY, \"name\" VARCHAR(128), \"amount\" DECIMAL(10, 2), \"flag\" BOOLEAN)");
        execute("UPSERT INTO \"" + SRC + "\".\"" + TABLE
                + "\" (\"id\", \"name\", \"amount\", \"flag\") VALUES (1, 'alpha-value', 12.50, true)");
        execute("UPSERT INTO \"" + SRC + "\".\"" + TABLE
                + "\" (\"id\", \"name\", \"amount\", \"flag\") VALUES (2, 'beta value', 3.25, false)");
        execute("CREATE VIEW \"" + SRC + "\".\"" + VIEW + "\" AS SELECT * FROM \""
                + SRC + "\".\"" + TABLE + "\"");
        adapter = ShellDataAdapters.of(client);
        workDirectory = Files.createTempDirectory("phoenix-data-it");
    }

    @AfterClass
    public static void tearDownClass() {
        if (client != null) {
            try {
                cleanupScope(SRC, TABLE, VIEW);
                cleanupScope(TARGET, TABLE, VIEW);
                cleanupComplex(COMPLEX);
            } catch (Exception ignored) {
            }
            try {
                client.close();
            } catch (Exception ignored) {
            }
        }
    }

    private static void execute(String sql) {
        client.executeSqlSimple(null, null, sql);
    }

    private static void cleanupScope(String schema, String table, String view) {
        try {
            execute("DROP VIEW IF EXISTS \"" + schema + "\".\"" + view + "\"");
        } catch (Exception ignored) {
        }
        try {
            execute("DROP TABLE IF EXISTS \"" + schema + "\".\"" + table + "\"");
        } catch (Exception ignored) {
        }
        for (String name : new String[]{"t_import_csv", "t_import_json", "t_import_xml", "t_import_txt",
                "t_import_excel", "t_import_xlsx", "t_run_file", "v_run_file"}) {
            try {
                execute("DROP TABLE IF EXISTS \"" + schema + "\".\"" + name + "\"");
            } catch (Exception ignored) {
            }
            try {
                execute("DROP VIEW IF EXISTS \"" + schema + "\".\"" + name + "\"");
            } catch (Exception ignored) {
            }
        }
        try {
            execute("DROP SCHEMA IF EXISTS \"" + schema + "\"");
        } catch (Exception ignored) {
        }
    }

    private static void cleanupComplex(String schema) {
        try {
            execute("DROP VIEW IF EXISTS \"" + schema + "\".\"v_complex\"");
        } catch (Exception ignored) {
        }
        try {
            execute("DROP TABLE IF EXISTS \"" + schema + "\".\"complex_types\"");
        } catch (Exception ignored) {
        }
        try {
            execute("DROP SCHEMA IF EXISTS \"" + schema + "\"");
        } catch (Exception ignored) {
        }
    }

    private static String queryString(String schema, String sql) {
        DBQueryResults<? extends DBQueryResult> results = client.executeSql(null, schema, sql);
        assertTrue("query failed: " + results.getErrMsg(), results.isSuccess());
        DBQueryResult result = results.getResults().getLast();
        assertNotNull(result.getRecords());
        assertTrue("no rows: " + sql, !result.getRecords().isEmpty());
        Object value = result.getRecords().getFirst().getValue(result.getColumns().iterator().next().getName());
        return value == null ? null : String.valueOf(value);
    }

    private static DBTableSelectParam tableParam(String schema, String name) {
        DBTableSelectParam param = new DBTableSelectParam(null, schema);
        param.setTableName(name);
        return param;
    }

    private static DBViewSelectParam viewParam(String schema, String name) {
        return new DBViewSelectParam(null, schema, name);
    }

    @Test
    public void d01AdapterCapabilitiesScopesAndObjects() {
        assertTrue(adapter instanceof PhoenixDataAdapter);
        assertEquals(DBDialect.PHOENIX, adapter.getDialect());
        List<String> scopes = adapter.scopes(client);
        assertTrue(scopes.contains(SRC));
        assertTrue(adapter.capabilities().exportFormats().contains("sql"));
        assertTrue(adapter.capabilities().importFormats().contains("csv"));
        assertTrue(!adapter.capabilities().importFormats().contains("sql"));
        assertTrue(adapter.objects(client, SRC, ShellDataObjectType.TABLE).stream()
                .anyMatch(o -> TABLE.equals(o.getName())));
        assertTrue(adapter.objects(client, SRC, ShellDataObjectType.VIEW).stream()
                .anyMatch(o -> VIEW.equals(o.getName())));
        assertEquals(4, adapter.columns(client, SRC, TABLE).size());
        assertEquals(SRC, adapter.defaultScope(client));
    }

    @Test
    public void d02ExportAndImportRoundTripFormats() throws Exception {
        for (String format : adapter.capabilities().exportFormats()) {
            Path file = workDirectory.resolve(TABLE + "-export." + format);
            ShellDBDataExportTable exportTable = exportTable(TABLE, file, format);
            DataExportHandler exportHandler = adapter.createExportHandler(client, SRC);
            adapter.applyExportHandler(exportHandler, List.of(exportTable), exportOptions(format));
            exportHandler.doAction();
            assertTrue(format + " export file missing", Files.exists(file));
            assertTrue(format + " export file empty", Files.size(file) > 0);
            if (List.of("sql", "csv", "json", "xml", "txt", "html").contains(format)) {
                String content = Files.readString(file);
                if ("sql".equals(format)) {
                    assertTrue(content, content.contains(TABLE));
                } else {
                    assertTrue(format + " export misses fixture value: " + content, content.contains("alpha-value"));
                }
            }
        }
        for (String format : adapter.capabilities().importFormats()) {
            String exportFormat = "excel".equals(format) ? "xlsx" : format;
            Path file = workDirectory.resolve(TABLE + "-import." + exportFormat);
            ShellDBDataExportTable exportTable = exportTable(TABLE, file, exportFormat);
            DataExportHandler exportHandler = adapter.createExportHandler(client, SRC);
            adapter.applyExportHandler(exportHandler, List.of(exportTable), exportOptions(exportFormat));
            exportHandler.doAction();

            String targetTable = "t_import_" + format;
            execute("DROP TABLE IF EXISTS \"" + SRC + "\".\"" + targetTable + "\"");
            execute("CREATE TABLE \"" + SRC + "\".\"" + targetTable
                    + "\" (\"id\" INTEGER PRIMARY KEY, \"name\" VARCHAR(128), \"amount\" DECIMAL(10, 2), \"flag\" BOOLEAN)");

            DataImportHandler importHandler = adapter.createImportHandler(client, SRC);
            ShellDataImportFile importFile = new ShellDataImportFile();
            importFile.setFile(file.toFile());
            importFile.setTargetTableName(targetTable);
            adapter.applyImportHandler(importHandler, List.of(importFile), importOptions(format));
            importHandler.doAction();
            assertEquals(format + " import row count", "2",
                    queryString(SRC, "SELECT COUNT(*) FROM \"" + SRC + "\".\"" + targetTable + "\""));
            assertEquals(format + " import first name", "alpha-value",
                    queryString(SRC, "SELECT \"name\" FROM \"" + SRC + "\".\"" + targetTable + "\" WHERE \"id\" = 1"));
            assertEquals(format + " import second name", "beta value",
                    queryString(SRC, "SELECT \"name\" FROM \"" + SRC + "\".\"" + targetTable + "\" WHERE \"id\" = 2"));
            execute("DROP TABLE \"" + SRC + "\".\"" + targetTable + "\"");
        }
    }

    @Test
    public void d03DumpAndRestoreByRunningSqlFile() throws Throwable {
        Path dump = workDirectory.resolve("phoenix-full.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, SRC);
        dumpHandler.dumpFile(dump.toFile());
        dumpHandler.setDumpType((byte) 1);
        dumpHandler.setDataType((byte) 0);
        dumpHandler.setQueryLimit(10);
        dumpHandler.doAction();

        String content = Files.readString(dump);
        assertTrue("dump misses table: " + content, content.contains(TABLE));
        assertTrue("dump misses data: " + content, content.contains("alpha-value"));
        assertTrue("dump misses view: " + content, content.contains(VIEW));
        assertTrue("dump misses table options/indexes", content.toUpperCase().contains("CREATE TABLE"));

        execute("DROP VIEW IF EXISTS \"" + SRC + "\".\"" + VIEW + "\"");
        execute("DROP TABLE IF EXISTS \"" + SRC + "\".\"" + TABLE + "\"");

        DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, SRC);
        runHandler.file(dump.toFile());
        runHandler.doAction();

        assertNotNull(client.selectTable(tableParam(SRC, TABLE)));
        assertNotNull(client.selectView(viewParam(SRC, VIEW)));
        assertEquals("2", queryString(SRC, "SELECT COUNT(*) FROM \"" + SRC + "\".\"" + TABLE + "\""));
        assertEquals("alpha-value", queryString(SRC,
                "SELECT \"name\" FROM \"" + SRC + "\".\"" + TABLE + "\" WHERE \"id\" = 1"));
    }

    @Test
    public void d04TransportTableAndViewAcrossSchemas() throws Throwable {
        Map<ShellDataObjectType, List<DBDataTransportObject>> objects = new EnumMap<>(ShellDataObjectType.class);
        for (ShellDataObjectType type : adapter.capabilities().transportObjects()) {
            objects.put(type, List.of());
        }
        objects.put(ShellDataObjectType.TABLE, List.of(transportObject(TABLE)));
        objects.put(ShellDataObjectType.VIEW, List.of(transportObject(VIEW)));

        DataTransportHandler handler = adapter.createTransportHandler();
        adapter.applyTransportHandler(handler, client, client, SRC, TARGET, 0, objects);
        handler.doAction();

        assertNotNull("table must be transported", client.selectTable(tableParam(TARGET, TABLE)));
        assertNotNull("view must be transported", client.selectView(viewParam(TARGET, VIEW)));
        assertEquals("2", queryString(TARGET, "SELECT COUNT(*) FROM \"" + TARGET + "\".\"" + TABLE + "\""));
        assertEquals("alpha-value", queryString(TARGET,
                "SELECT \"name\" FROM \"" + TARGET + "\".\"" + TABLE + "\" WHERE \"id\" = 1"));
    }

    @Test
    public void d05RunSqlFileExecutesDdlAndUpsert() throws Exception {
        Path sqlFile = workDirectory.resolve("run-sql-file.sql");
        Files.writeString(sqlFile, "CREATE TABLE \"" + SRC + "\".\"t_run_file\" (\"id\" INTEGER PRIMARY KEY, \"name\" VARCHAR(64));\n"
                + "UPSERT INTO \"" + SRC + "\".\"t_run_file\" (\"id\", \"name\") VALUES (1, 'one');\n"
                + "UPSERT INTO \"" + SRC + "\".\"t_run_file\" (\"id\", \"name\") VALUES (2, 'two');\n"
                + "CREATE VIEW \"" + SRC + "\".\"v_run_file\" AS SELECT * FROM \"" + SRC + "\".\"t_run_file\";\n");
        DBDataRunFileHandler handler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, SRC);
        handler.file(sqlFile.toFile());
        handler.doAction();
        assertEquals("2", queryString(SRC, "SELECT COUNT(*) FROM \"" + SRC + "\".\"t_run_file\""));
        assertNotNull(client.selectView(viewParam(SRC, "v_run_file")));
    }

    @Test
    public void d06DumpAndRestoreComplexValues() throws Throwable {
        execute("CREATE SCHEMA \"" + COMPLEX + "\"");
        execute("CREATE TABLE \"" + COMPLEX + "\".\"complex_types\" ("
                + "\"id\" INTEGER PRIMARY KEY, \"tags\" INTEGER ARRAY, \"payload\" VARBINARY, "
                + "\"born\" DATE, \"created\" TIMESTAMP, \"amount\" DECIMAL(12, 2))");
        execute("UPSERT INTO \"" + COMPLEX + "\".\"complex_types\" (\"id\", \"tags\", \"payload\", \"born\", \"created\", \"amount\") VALUES "
                + "(1, ARRAY[1,2], X'0AFF', DATE '2024-02-03', TIMESTAMP '2024-02-03 04:05:06', 123.45)");
        execute("CREATE VIEW \"" + COMPLEX + "\".\"v_complex\" AS SELECT * FROM \"" + COMPLEX + "\".\"complex_types\"");

        Path dump = workDirectory.resolve("phoenix-complex.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, COMPLEX);
        dumpHandler.dumpFile(dump.toFile());
        dumpHandler.setDumpType((byte) 1);
        dumpHandler.setDataType((byte) 0);
        dumpHandler.setQueryLimit(10);
        dumpHandler.doAction();

        String content = Files.readString(dump);
        assertTrue(content, content.contains("DROP TABLE IF EXISTS \"" + COMPLEX + "\".\"complex_types\";"));
        assertTrue(content, content.contains("FROM \"" + COMPLEX + "\".\"complex_types\";"));
        assertTrue(content, content.contains("ARRAY[1, 2]"));
        assertFalse(content, content.contains(";;"));

        execute("DROP VIEW \"" + COMPLEX + "\".\"v_complex\"");
        execute("DROP TABLE \"" + COMPLEX + "\".\"complex_types\"");
        DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, "DEFAULT");
        runHandler.file(dump.toFile());
        runHandler.doAction();

        assertNotNull(client.selectTable(tableParam(COMPLEX, "complex_types")));
        assertNotNull(client.selectView(viewParam(COMPLEX, "v_complex")));
        assertEquals("1", queryString(COMPLEX, "SELECT COUNT(*) FROM \"" + COMPLEX + "\".\"complex_types\""));
        assertEquals("123.45", queryString(COMPLEX, "SELECT \"amount\" FROM \"" + COMPLEX + "\".\"complex_types\" WHERE \"id\" = 1"));
        assertEquals("1", queryString(COMPLEX, "SELECT COUNT(*) FROM \"" + COMPLEX + "\".\"v_complex\""));
    }

    private static ShellDBDataExportTable exportTable(String name, Path file, String format) {
        ShellDBDataExportTable table = new ShellDBDataExportTable();
        table.setName(name);
        table.setSelected(true);
        table.setExtension(FXChooserHelper.extensionFilter(format));
        table.setFilePath(file.toString());
        table.columns(adapter.columns(client, SRC, name));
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
}
