package cn.oyzh.easyshell.influxdb;

import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.data.influxdb.handler.ShellInfluxdbDataTransportHandler;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.influxdb.object.InfluxdbColumn;
import cn.oyzh.easyshell.influxdb.object.InfluxdbDatabase;
import cn.oyzh.easyshell.influxdb.object.InfluxdbRecordPrimaryKey;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.data.DataImportExportSupport;
import cn.oyzh.easyshell.util.influxdb.ShellInfluxdbColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.data.handler.DBDataExportHandler;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import cn.oyzh.fx.db.data.handler.DataExportHandler;
import cn.oyzh.fx.db.data.handler.DataImportHandler;
import cn.oyzh.fx.db.data.handler.DataRunFileHandler;
import cn.oyzh.fx.db.data.handler.DataTransportHandler;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * InfluxDB 数据工作流真库集成测试。
 * <p>
 * 覆盖适配器元数据、查询/表导出（SQL 导出为行协议）、CSV 等格式导入往返、
 * 转储与运行 SQL 文件恢复、跨数据库传输以及 LLM 工具集。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class InfluxdbDataWorkflowIntegrationTest {

    private static final String HOST = property("influxdb.host", "INFLUXDB_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("influxdb.port", "INFLUXDB_PORT", "18086"));
    private static final String USER = property("influxdb.user", "INFLUXDB_USER", "admin");
    private static final String PASSWORD = property("influxdb.password", "INFLUXDB_PASSWORD", "");
    private static final String MAIN_DB = property("influxdb.database", "INFLUXDB_DATABASE", "infl_dw_db");
    private static final String SOURCE_DB = "infl_dw_src";
    private static final String TARGET_DB = "infl_dw_tgt";

    private static Path workDirectory;

    private static ShellInfluxdbClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("InfluxDB endpoint is not reachable", isReachable(HOST, PORT));
        ShellInfluxdbColumnUtil.init();
        workDirectory = Files.createTempDirectory("easyshell-influxdb-data-it-");
        client = open(MAIN_DB);
        for (String db : List.of(MAIN_DB, SOURCE_DB, TARGET_DB)) {
            if (client.existDatabase(db)) {
                client.dropDatabase(db);
            }
            client.createDatabase(new InfluxdbDatabase(db));
        }
    }

    @AfterClass
    public static void tearDown() {
        if (client != null) {
            for (String db : List.of(TARGET_DB, SOURCE_DB, MAIN_DB)) {
                try {
                    if (client.existDatabase(db)) {
                        client.dropDatabase(db);
                    }
                } catch (Exception ignored) {
                }
            }
            client.close();
        }
        if (workDirectory != null) {
            try (Stream<Path> stream = Files.walk(workDirectory)) {
                stream.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
            } catch (Exception ignored) {
            }
        }
    }

    @Before
    public void cleanMeasurements() {
        for (String db : List.of(MAIN_DB, SOURCE_DB, TARGET_DB)) {
            for (String table : List.of("infl_dw_meta", "infl_dw_query", "infl_dw_export", "infl_dw_import",
                    "infl_dw_dump", "infl_dw_rt_csv", "infl_dw_rt_json", "infl_dw_rt_txt", "infl_dw_tx",
                    "infl_dw_llm")) {
                try {
                    client.dropTable(client.table(db, null, table));
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static ShellInfluxdbClient open(String database) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.INFLUXDB);
        connect.setName("influxdb-dw-it-" + database);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(database);
        connect.setConnectTimeOut(5);
        ShellInfluxdbClient result = new ShellInfluxdbClient(connect);
        result.start(5000);
        assertTrue("client not connected", result.isConnected());
        return result;
    }

    private static void seed(String db, String measurement, int rows) throws Exception {
        List<String> lines = new ArrayList<>();
        long base = 1700000000000000000L;
        for (int i = 1; i <= rows; i++) {
            lines.add(measurement + ",host=srv" + i + ",region=cn usage=" + (i * 10.5d)
                    + ",cores=" + i + "i " + (base + i * 1_000_000_000L));
        }
        client.insertBatch(db, null, lines, false);
    }

    private static long count(String db, String measurement) {
        DBRecordSelectParam<InfluxdbColumn, InfluxdbRecordPrimaryKey> param =
                new DBRecordSelectParam<>(db, null, measurement);
        return client.selectRecordCount(param);
    }

    private static String text(String db, String measurement, String host, String column) {
        DBQueryResults<? extends DBQueryResult> results = client.executeSql(db, null,
                "SELECT \"" + column + "\" FROM \"" + measurement + "\" WHERE \"host\" = '" + host + "'");
        assertTrue(results.getErrMsg(), results.isSuccess());
        Object value = results.getResults().getFirst().getRecords().getFirst().getValue(column);
        return value == null ? null : String.valueOf(value);
    }

    private static ShellDBDataExportTable queryExportTable(DBQueryResult result, Path file, String format) {
        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
        exportTable.setName("query_result");
        exportTable.setSelected(true);
        exportTable.columns(result.columnList());
        exportTable.setRecords(result.getRecords());
        exportTable.setExtension(FXChooserHelper.extensionFilter(format));
        exportTable.setFilePath(file.toString());
        return exportTable;
    }

    private static DBDataTransportObject transportObject(String name) {
        DBDataTransportObject object = new DBDataTransportObject();
        object.setName(name);
        object.setSelected(true);
        return object;
    }

    @Test
    public void adapterRegistrationAndMetadata() throws Exception {
        seed(MAIN_DB, "infl_dw_meta", 2);
        ShellDataAdapter adapter = ShellDataAdapters.of(client);
        assertNotNull("InfluxDB 数据适配器必须注册", adapter);
        assertEquals(DBDialect.INFLUXDB, adapter.getDialect());
        assertTrue(adapter.capabilities().supportExportFormat("sql"));
        assertTrue(adapter.capabilities().supportExportFormat("csv"));
        assertTrue(adapter.capabilities().supportImportFormat("csv"));
        assertFalse(adapter.capabilities().supportExportFormat("js"));
        assertEquals("sql", adapter.capabilities().defaultExportFormat());
        assertTrue(adapter.capabilities().supportTransportObject(ShellDataObjectType.TABLE));
        assertFalse(adapter.capabilities().supportTransportObject(ShellDataObjectType.VIEW));
        assertFalse(adapter.capabilities().supportTransportObject(ShellDataObjectType.FUNCTION));

        List<String> scopes = adapter.scopes(client);
        assertTrue(scopes.contains(MAIN_DB));
        assertTrue(scopes.contains(SOURCE_DB));
        assertFalse(scopes.contains("_internal"));
        assertEquals(MAIN_DB, adapter.defaultScope(client));
        assertFalse(adapter.version(client).isBlank());
        assertTrue(adapter.objects(client, MAIN_DB, ShellDataObjectType.TABLE).stream()
                .anyMatch(item -> "infl_dw_meta".equals(item.getName())));
        assertTrue(adapter.objects(client, MAIN_DB, ShellDataObjectType.VIEW).isEmpty());
        assertTrue(adapter.exportObjects(client, MAIN_DB).stream()
                .anyMatch(item -> "infl_dw_meta".equals(item.getName())));
        assertEquals(5, adapter.columns(client, MAIN_DB, "infl_dw_meta").size());
    }

    @Test
    public void queryResultExport() throws Exception {
        seed(MAIN_DB, "infl_dw_query", 2);
        ShellDataAdapter adapter = ShellDataAdapters.of(client);
        DBQueryResults<? extends DBQueryResult> results = client.executeSql(MAIN_DB, null,
                "SELECT * FROM \"infl_dw_query\" ORDER BY time ASC");
        assertTrue(results.getErrMsg(), results.isSuccess());
        DBQueryResult result = results.getResults().getFirst();
        assertEquals(2, result.getRecords().size());
        for (String format : List.of("csv", "sql", "json")) {
            Path out = workDirectory.resolve("query_result." + format);
            ShellDBDataExportTable exportTable = queryExportTable(result, out, format);
            ShellDataExportTable wrapped = adapter.wrapExportTable(exportTable);
            assertTrue(wrapped.isSelected());
            List<String> messages = new ArrayList<>();
            DataExportHandler handler = adapter.createExportHandler(client, MAIN_DB);
            handler.setMessageHandler(messages::add);
            adapter.applyExportHandler(handler, List.of(wrapped), DataImportExportSupport.exportOptions(format));
            handler.doAction();
            assertTrue("导出文件不存在: " + format, Files.isRegularFile(out));
            String content = Files.readString(out, StandardCharsets.UTF_8);
            assertFalse("导出文件为空: " + format, content.isBlank());
            assertTrue("缺少 srv1: " + format, content.contains("srv1"));
            assertTrue("缺少 srv2: " + format, content.contains("srv2"));
            if ("sql".equals(format)) {
                assertTrue("InfluxDB SQL 导出应为行协议而不是 INSERT: " + content,
                        content.contains("query_result,host=srv1,region=cn "));
                assertTrue("行协议字段顺序应按 key 排序: " + content,
                        content.contains("cores=1i,usage=10.5"));
                assertFalse("InfluxDB 不支持 INSERT INTO: " + content, content.contains("INSERT INTO"));
            }
        }
    }

    @Test
    public void tableExportPagedAndImportRoundtrip() throws Exception {
        seed(MAIN_DB, "infl_dw_export", 5);
        ShellDataAdapter adapter = ShellDataAdapters.of(client);

        // 小分页导出 SQL（行协议），验证多次分页与全量数据
        Path sqlFile = workDirectory.resolve("infl_dw_export.sql");
        ShellDBDataExportTable table = new ShellDBDataExportTable();
        table.setName("infl_dw_export");
        table.setSelected(true);
        table.setExtension(FXChooserHelper.extensionFilter("sql"));
        table.setFilePath(sqlFile.toString());
        List<DBColumn> columns = new ArrayList<>(adapter.columns(client, MAIN_DB, "infl_dw_export"));
        table.columns(columns);
        table.setColumnSelected(new ArrayList<>(Collections.nCopies(columns.size(), true)));
        DataExportHandler exportHandler = adapter.createExportHandler(client, MAIN_DB);
        ((DBDataExportHandler) exportHandler).setQueryLimit(2);
        adapter.applyExportHandler(exportHandler, List.of(table), DataImportExportSupport.exportOptions("sql"));
        exportHandler.doAction();
        String sqlContent = Files.readString(sqlFile, StandardCharsets.UTF_8);
        assertEquals(5, sqlContent.lines().filter(line -> line.startsWith("infl_dw_export,")).count());
        assertFalse(sqlContent.contains("INSERT INTO"));
        assertTrue(sqlContent.contains("srv5"));

        // 分行协议导出结果可通过运行 SQL 文件写回已有 measurement
        client.dropTable(client.table(MAIN_DB, null, "infl_dw_export"));
        seedWithSchema(MAIN_DB, "infl_dw_export");
        client.executeSqlSimple(MAIN_DB, null, "DELETE FROM \"infl_dw_export\"");
        runFile(adapter, MAIN_DB, sqlFile);
        assertEquals(5, count(MAIN_DB, "infl_dw_export"));
        assertEquals("52.5", text(MAIN_DB, "infl_dw_export", "srv5", "usage"));

        // CSV 导出再导入到已存在同结构 measurement
        seed(MAIN_DB, "infl_dw_export", 5);
        Path csvFile = workDirectory.resolve("infl_dw_export.csv");
        DataImportExportSupport.export(adapter, client, MAIN_DB, "infl_dw_export", csvFile, "csv", null);
        String csv = Files.readString(csvFile, StandardCharsets.UTF_8);
        assertTrue(csv.contains("srv1"));
        assertTrue(csv.contains("srv5"));
        seedWithSchema(MAIN_DB, "infl_dw_import");
        DataImportExportSupport.importFile(adapter, client, MAIN_DB, csvFile, "infl_dw_import", "csv");
        assertEquals(6, count(MAIN_DB, "infl_dw_import"));
        assertEquals("52.5", text(MAIN_DB, "infl_dw_import", "srv5", "usage"));
        assertEquals("31.5", text(MAIN_DB, "infl_dw_import", "srv3", "usage"));
    }

    private static void seedWithSchema(String db, String measurement) throws Exception {
        client.insertBatch(db, null, List.of(measurement
                + ",host=schema,region=cn usage=1.0,cores=1i 1699999999000000000"), false);
    }

    @Test
    public void dumpAndRunSqlFile() throws Exception {
        seed(MAIN_DB, "infl_dw_dump", 3);
        ShellDataAdapter adapter = ShellDataAdapters.of(client);
        Path dumpFile = workDirectory.resolve("infl_dw_dump.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, MAIN_DB);
        dumpHandler.dumpFile(dumpFile.toFile())
                .setTableName("infl_dw_dump")
                .setDumpType((byte) 2)
                .setDataType((byte) 0);
        List<String> dumpMessages = new ArrayList<>();
        dumpHandler.setMessageHandler(dumpMessages::add);
        dumpHandler.doAction();
        assertTrue(Files.isRegularFile(dumpFile));
        String content = Files.readString(dumpFile, StandardCharsets.UTF_8);
        assertTrue(content.contains("DROP MEASUREMENT \"infl_dw_dump\";"));
        assertTrue(content.contains("-- InfluxDB dump: " + MAIN_DB));
        assertEquals(3, content.lines().filter(line -> line.startsWith("infl_dw_dump,")).count());

        runFile(adapter, MAIN_DB, dumpFile);
        assertEquals(3, count(MAIN_DB, "infl_dw_dump"));
        assertEquals("10.5", text(MAIN_DB, "infl_dw_dump", "srv1", "usage"));

        // 追加新数据后重复运行转储文件，应恢复为原 3 条
        seed(MAIN_DB, "infl_dw_dump", 4);
        assertEquals(4, count(MAIN_DB, "infl_dw_dump"));
        runFile(adapter, MAIN_DB, dumpFile);
        assertEquals(3, count(MAIN_DB, "infl_dw_dump"));
    }

    private static void runFile(ShellDataAdapter adapter, String db, Path file) throws Exception {
        DataRunFileHandler runHandler = adapter.createRunFileHandler(client, db);
        ((DBDataRunFileHandler<?>) runHandler).file(file.toFile());
        List<String> messages = new ArrayList<>();
        runHandler.setMessageHandler(messages::add);
        runHandler.doAction();
        String joined = String.join("\n", messages);
        assertFalse("运行 SQL 文件不能出现异常: " + joined,
                joined.toLowerCase(Locale.ROOT).contains("exception"));
        assertTrue(joined, joined.contains("Run SQL File Finished"));
    }

    @Test
    public void transportBetweenDatabases() throws Exception {
        seed(SOURCE_DB, "infl_dw_tx", 3);
        client.insertBatch(TARGET_DB, null, List.of(
                "infl_dw_tx,host=stale usage=999.0,cores=1i 1700000000000000000"), false);
        assertEquals(1, count(TARGET_DB, "infl_dw_tx"));

        ShellDataAdapter adapter = ShellDataAdapters.of(client);
        DataTransportHandler handler = adapter.createTransportHandler();
        assertTrue(handler instanceof ShellInfluxdbDataTransportHandler);
        Map<ShellDataObjectType, List<DBDataTransportObject>> objects =
                new EnumMap<>(ShellDataObjectType.class);
        objects.put(ShellDataObjectType.TABLE, List.of(transportObject("infl_dw_tx")));
        adapter.applyTransportHandler(handler, client, client, SOURCE_DB, TARGET_DB, 0, objects);
        List<String> messages = new ArrayList<>();
        handler.setMessageHandler(messages::add);
        handler.doAction();
        assertEquals(3, count(TARGET_DB, "infl_dw_tx"));
        assertEquals("31.5", text(TARGET_DB, "infl_dw_tx", "srv3", "usage"));

        // 同库传输必须拒绝
        DataTransportHandler sameHandler = adapter.createTransportHandler();
        adapter.applyTransportHandler(sameHandler, client, client, SOURCE_DB, SOURCE_DB, 0, objects);
        sameHandler.setMessageHandler(messages::add);
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, sameHandler::doAction);
        assertTrue(error.getMessage(), error.getMessage().contains("must be different"));
    }

    @Test
    public void llmTools() throws Exception {
        seed(MAIN_DB, "infl_dw_llm", 2);
        assertNotNull("InfluxDB LLM 提示词资源必须存在",
                ShellInfluxdbLLMTools.class.getResourceAsStream("/llm/influxdb_tool.txt"));
        ShellInfluxdbLLMTools tools = new ShellInfluxdbLLMTools();
        tools.setClient(client);
        assertFalse(tools.getServerVersion().isBlank());
        assertTrue(tools.getCurrentScope().contains(MAIN_DB));
        assertTrue(tools.listDatabases(null, 50).contains(MAIN_DB));
        assertFalse(tools.listDatabases(null, 50).contains("_internal"));
        assertTrue(tools.listTables(MAIN_DB, null, 50).contains("infl_dw_llm"));
        assertTrue(tools.describeMeasurement(MAIN_DB, "infl_dw_llm").contains("host: TAG (tag)"));
        assertTrue(tools.describeMeasurement(MAIN_DB, "infl_dw_llm").contains("usage: FLOAT"));
        assertTrue(tools.describeMeasurement(MAIN_DB, "nope_xyz").contains("not found"));
        assertTrue(tools.executeSql("SELECT COUNT(*) FROM \"infl_dw_llm\"").contains("2"));
        assertFalse(tools.explainSql("SELECT * FROM \"infl_dw_llm\"").isBlank());
        String write = tools.writeLineProtocol(MAIN_DB,
                "infl_dw_llm,host=llm usage=77.5,cores=8i 1700000099000000000");
        assertTrue(write, write.contains("Wrote 1"));
        assertEquals("77.5", text(MAIN_DB, "infl_dw_llm", "llm", "usage"));
        assertFalse(ShellInfluxdbLLMTools.class.getDeclaredMethods().length == 0);
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1500);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static String property(String key, String env, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(env);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
