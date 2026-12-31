package cn.oyzh.easyshell.cratedb;

import cn.oyzh.easyshell.cratedb.object.CrateDBColumn;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.CrateDBDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.cratedb.ShellCrateDBColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.data.handler.DataExportHandler;
import cn.oyzh.fx.db.data.handler.DataImportHandler;
import cn.oyzh.fx.db.data.handler.DataTransportHandler;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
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
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * CrateDB 数据导入导出、转储恢复、跨模式传输与 SQL 文件执行真库集成测试。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class CrateDbDataWorkflowIntegrationTest {

    private static final String SRC = "easyshell_cratedb_data";

    private static final String TARGET = "easyshell_cratedb_data_target";

    private static final String TABLE = "t_data_book";

    private static final String VIEW = "v_data_book";

    private static ShellCrateDBClient client;

    private static ShellDataAdapter adapter;

    private static Path workDirectory;

    @BeforeClass
    public static void setUpClass() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        ShellCrateDBColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setId("cratedb-data-" + UUID.randomUUID());
        connect.setType(ShellPrototype.CRATEDB);
        connect.setOsType(ShellPrototype.CRATEDB);
        connect.setHost("127.0.0.1:15436");
        connect.setUser("crate");
        connect.setPassword("");
        connect.setConnectTimeOut(15);
        ShellDBProviderConfig.select(connect, "cratedb-jdbc", "2.9.0", JdbcDriverVersion.SOURCE_REMOTE);
        client = new ShellCrateDBClient(connect);
        client.start(15000);
        client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SRC + "\" CASCADE");
        client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + TARGET + "\" CASCADE");
        client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + SRC + "\"");
        client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + TARGET + "\"");
        client.executeSqlSimple(null, SRC, "CREATE TABLE \"" + SRC + "\".\"" + TABLE
                + "\" (\"id\" INTEGER PRIMARY KEY, \"name\" TEXT NOT NULL, \"amount\" NUMERIC(10, 2), \"flag\" BOOLEAN)");
        client.executeSqlSimple(null, SRC, "INSERT INTO \"" + SRC + "\".\"" + TABLE
                + "\" (\"id\", \"name\", \"amount\", \"flag\") VALUES "
                + "(1, 'alpha-value', 12.50, true), (2, 'beta value', 3.25, false)");
        client.executeSqlSimple(null, SRC, "REFRESH TABLE \"" + SRC + "\".\"" + TABLE + "\"");
        client.executeSqlSimple(null, SRC, "CREATE VIEW \"" + SRC + "\".\"" + VIEW + "\" AS SELECT \"id\", \"name\" FROM \""
                + SRC + "\".\"" + TABLE + "\"");
        adapter = ShellDataAdapters.of(client);
        workDirectory = Files.createTempDirectory("cratedb-data-it");
    }

    @AfterClass
    public static void tearDownClass() {
        if (client != null) {
            try {
                client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SRC + "\" CASCADE");
                client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + TARGET + "\" CASCADE");
            } catch (Exception ignored) {
            }
            try {
                client.close();
            } catch (Exception ignored) {
            }
        }
    }

    @Test
    public void d01AdapterCapabilitiesScopesAndObjects() {
        assertTrue(adapter instanceof CrateDBDataAdapter);
        assertEquals(DBDialect.CRATEDB, adapter.getDialect());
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
            client.executeSqlSimple(null, SRC, "DROP TABLE IF EXISTS \"" + SRC + "\".\"" + targetTable + "\"");
            client.executeSqlSimple(null, SRC, "CREATE TABLE \"" + SRC + "\".\"" + targetTable
                    + "\" (\"id\" INTEGER PRIMARY KEY, \"name\" TEXT, \"amount\" NUMERIC(10, 2), \"flag\" BOOLEAN)");

            DataImportHandler importHandler = adapter.createImportHandler(client, SRC);
            ShellDataImportFile importFile = new ShellDataImportFile();
            importFile.setFile(file.toFile());
            importFile.setTargetTableName(targetTable);
            adapter.applyImportHandler(importHandler, List.of(importFile), importOptions(format));
            importHandler.doAction();
            assertEquals(format + " import row count", "2",
                    client.queryString(SRC, null,
                            "SELECT COUNT(*) FROM \"" + SRC + "\".\"" + targetTable + "\""));
            assertEquals(format + " import first name", "alpha-value",
                    client.queryString(SRC, null,
                            "SELECT \"name\" FROM \"" + SRC + "\".\"" + targetTable + "\" WHERE \"id\" = 1"));
            assertEquals(format + " import second name", "beta value",
                    client.queryString(SRC, null,
                            "SELECT \"name\" FROM \"" + SRC + "\".\"" + targetTable + "\" WHERE \"id\" = 2"));
            client.executeSqlSimple(null, SRC, "DROP TABLE \"" + SRC + "\".\"" + targetTable + "\"");
        }
    }
    @Test
    public void d03DumpAndRestoreByRunningSqlFile() throws Throwable {
        Path dump = workDirectory.resolve("cratedb-full.sql");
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

        client.executeSqlSimple(null, SRC, "DROP VIEW IF EXISTS \"" + SRC + "\".\"" + VIEW + "\"");
        client.executeSqlSimple(null, SRC, "DROP TABLE IF EXISTS \"" + SRC + "\".\"" + TABLE + "\"");

        DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, SRC);
        runHandler.file(dump.toFile());
        runHandler.doAction();

        assertNotNull(client.selectTable(client.tableParam(null, SRC, TABLE)));
        assertNotNull(client.selectView(new DBViewSelectParam(null, SRC, VIEW)));
        assertEquals("2", client.queryString(SRC, null,
                "SELECT COUNT(*) FROM \"" + SRC + "\".\"" + TABLE + "\""));
        assertEquals("alpha-value", client.queryString(SRC, null,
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

        assertNotNull("table must be transported", client.selectTable(client.tableParam(null, TARGET, TABLE)));
        assertNotNull("view must be transported", client.selectView(new DBViewSelectParam(SRC, null, VIEW)));
        assertEquals("2", client.queryString(TARGET, null,
                "SELECT COUNT(*) FROM \"" + TARGET + "\".\"" + TABLE + "\""));
        assertEquals("alpha-value", client.queryString(TARGET, null,
                "SELECT \"name\" FROM \"" + TARGET + "\".\"" + TABLE + "\" WHERE \"id\" = 1"));
    }

    @Test
    public void d05RunSqlFileExecutesDdlAndBatchInsert() throws Exception {
        Path sqlFile = workDirectory.resolve("run-sql-file.sql");
        Files.writeString(sqlFile, "CREATE TABLE \"" + SRC + "\".\"t_run_file\" (\"id\" INTEGER PRIMARY KEY, \"name\" TEXT);\n"
                + "INSERT INTO \"" + SRC + "\".\"t_run_file\" (\"id\", \"name\") VALUES (1, 'one'), (2, 'two');\n"
                + "CREATE VIEW \"" + SRC + "\".\"v_run_file\" AS SELECT \"id\", \"name\" FROM \"" + SRC + "\".\"t_run_file\";\n");
        DBDataRunFileHandler handler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, SRC);
        handler.file(sqlFile.toFile());
        handler.doAction();
        assertEquals("2", client.queryString(SRC, null,
                "SELECT COUNT(*) FROM \"" + SRC + "\".\"t_run_file\""));
        assertNotNull(client.selectView(new DBViewSelectParam(null, SRC, "v_run_file")));
    }

    @Test
    public void d06DumpAndRestoreComplexValuesAndViewWithWrongScope() throws Throwable {
        String schema = "easyshell_cratedb_dump_complex";
        client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
        client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + schema + "\"");
        client.executeSqlSimple(null, schema, "CREATE TABLE \"" + schema + "\".\"complex_types\" ("
                + "\"id\" INTEGER PRIMARY KEY, \"gp\" GEO_POINT, \"gs\" GEO_SHAPE, \"obj\" OBJECT(DYNAMIC))");
        client.executeSqlSimple(null, schema, "INSERT INTO \"" + schema + "\".\"complex_types\" "
                + "(\"id\", \"gp\", \"gs\", \"obj\") VALUES "
                + "(1, 'POINT (1.0 2.0)', {type = 'Point', coordinates = [1.0, 2.0]}, {k = 'v', n = 1})");
        client.executeSqlSimple(null, schema, "REFRESH TABLE \"" + schema + "\".\"complex_types\"");
        client.executeSqlSimple(null, schema, "CREATE VIEW \"" + schema + "\".\"v_complex\" AS SELECT * FROM \"complex_types\"");

        Path dump = workDirectory.resolve("cratedb-complex.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, schema);
        dumpHandler.dumpFile(dump.toFile());
        dumpHandler.setDumpType((byte) 1);
        dumpHandler.setDataType((byte) 0);
        dumpHandler.setQueryLimit(10);
        dumpHandler.doAction();

        String content = Files.readString(dump);
        assertTrue(content, content.contains("DROP TABLE IF EXISTS \"" + schema + "\".\"complex_types\";"));
        assertTrue(content, content.contains("FROM \"" + schema + "\".\"complex_types\";"));
        assertTrue(content, content.contains("\"gp\", \"gs\", \"obj\") VALUES (1, 'POINT (1.0 2.0)', "
                + "{\"type\" = 'Point', \"coordinates\" = [1.0, 2.0]}, {"));
        assertTrue(content, content.contains("\"n\" = 1") && content.contains("\"k\" = 'v'"));
        assertFalse(content, content.contains(";;"));

        client.executeSqlSimple(null, null, "DROP SCHEMA \"" + schema + "\" CASCADE");
        client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + schema + "\"");
        // 以错误的当前模式(doc)执行转储文件，验证所有对象与视图引用均已显式限定模式
        DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, "doc");
        runHandler.file(dump.toFile());
        runHandler.doAction();

        assertNotNull(client.selectTable(client.tableParam(null, schema, "complex_types")));
        assertNotNull(client.selectView(new DBViewSelectParam(null, schema, "v_complex")));
        assertEquals("1", client.queryString(schema, null,
                "SELECT COUNT(*) FROM \"" + schema + "\".\"complex_types\""));
        assertEquals("(1.0,2.0)", client.queryString(schema, null,
                "SELECT \"gp\" FROM \"" + schema + "\".\"complex_types\" WHERE \"id\" = 1"));
        String geoShape = client.queryString(schema, null,
                "SELECT \"gs\" FROM \"" + schema + "\".\"complex_types\" WHERE \"id\" = 1");
        assertTrue(geoShape, geoShape.contains("Point"));
        String objectValue = client.queryString(schema, null,
                "SELECT \"obj\" FROM \"" + schema + "\".\"complex_types\" WHERE \"id\" = 1");
        assertTrue(objectValue, objectValue.contains("v"));
        assertEquals("1", client.queryString(schema, null, "SELECT COUNT(*) FROM \"" + schema + "\".\"v_complex\""));
        client.executeSqlSimple(null, null, "DROP SCHEMA \"" + schema + "\" CASCADE");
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
