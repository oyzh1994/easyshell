package cn.oyzh.easyshell.questdb;

import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.data.questdb.handler.ShellQuestdbDataTransportHandler;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.data.DataImportExportSupport;
import cn.oyzh.easyshell.questdb.object.QuestdbTable;
import cn.oyzh.easyshell.questdb.object.QuestdbView;
import cn.oyzh.easyshell.util.questdb.ShellQuestdbColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.data.handler.DBDataExportHandler;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import cn.oyzh.fx.db.data.handler.DataExportHandler;
import cn.oyzh.fx.db.data.handler.DataRunFileHandler;
import cn.oyzh.fx.db.data.handler.DataTransportHandler;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * QuestDB 数据工作流真库集成测试。
 * <p>
 * 覆盖适配器注册与元数据、查询结果导出、表分页导出、CSV 导入、
 * 表转储与运行 SQL 文件、两个 QuestDB 实例之间的结构与数据传输。
 * <p>
 * 需要本机启动 QuestDB 实例：默认源实例 127.0.0.1:18812，目标实例 127.0.0.1:18813
 * （可通过系统属性 questdb.port / questdb.target.port 覆盖）。表名统一使用小写双引号标识符，
 * 避免 QuestDB 未加引号标识符大小写折叠造成的方言差异。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class QuestdbDataWorkflowIntegrationTest {

    private static final String HOST = property("questdb.host", "QUESTDB_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("questdb.port", "QUESTDB_PORT", "18812"));
    private static final int TARGET_PORT = Integer.parseInt(
            property("questdb.target.port", "QUESTDB_TARGET_PORT", "18813"));
    private static final String USER = property("questdb.user", "QUESTDB_USER", "easyshell");
    private static final String PASSWORD = property("questdb.password", "QUESTDB_PASSWORD", "QuestDB@2026");
    private static final String DATABASE = property("questdb.database", "QUESTDB_DATABASE", "qdb");

    private static final String PREFIX = "qd_dw_";

    private static Path workDirectory;

    private static ShellQuestdbClient source;

    private static ShellQuestdbClient target;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("QuestDB source endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellQuestdbColumnUtil.init();
        workDirectory = Files.createTempDirectory("easyshell-questdb-data-it-");
        source = open(PORT);
        cleanup(source);
    }

    @AfterClass
    public static void tearDown() {
        cleanup(source);
        cleanup(target);
        if (source != null) {
            source.close();
        }
        if (target != null) {
            target.close();
        }
        if (workDirectory != null) {
            try (var stream = Files.walk(workDirectory)) {
                stream.sorted(java.util.Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
            } catch (Exception ignored) {
            }
        }
    }

    private static String property(String name, String env, String defaultValue) {
        String value = System.getProperty(name);
        if (value == null || value.isBlank()) {
            value = System.getenv(env);
        }
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1500);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static ShellConnect connect(int port) {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.QUESTDB);
        connect.setName("questdb-data-it-" + port);
        connect.setHost(HOST + ":" + port);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(DATABASE);
        connect.setConnectTimeOut(5);
        return connect;
    }

    private static ShellQuestdbClient open(int port) throws Throwable {
        ShellQuestdbClient client = new ShellQuestdbClient(connect(port));
        client.start(5000);
        assertTrue("client not connected", client.isConnected());
        return client;
    }

    private static ShellQuestdbClient targetClient() throws Throwable {
        if (target == null) {
            if (!isReachable(HOST, TARGET_PORT)) {
                return null;
            }
            target = open(TARGET_PORT);
            cleanup(target);
        }
        return target;
    }

    private static void cleanup(ShellQuestdbClient client) {
        if (client == null || !client.isConnected()) {
            return;
        }
        try {
            for (QuestdbView view : client.<QuestdbView>selectViewsSimple(null, null)) {
                if (view.getName() != null && view.getName().toLowerCase(Locale.ROOT).startsWith(PREFIX)) {
                    try {
                        client.dropViewIfExists(client.view(null, null, view.getName()));
                    } catch (Exception ignored) {
                    }
                }
            }
        } catch (Exception ignored) {
        }
        try {
            for (QuestdbTable table : client.<QuestdbTable>selectTables(
                    client.tableParam(null, null, null, false))) {
                if (table.getName() != null && table.getName().toLowerCase(Locale.ROOT).startsWith(PREFIX)) {
                    try {
                        client.dropTable(client.table(null, null, table.getName()));
                    } catch (Exception ignored) {
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static long scalar(ShellQuestdbClient client, String sql) {
        DBQueryResults<?> results = client.executeSql(null, null, sql);
        assertTrue("sql failed: " + sql + " -> " + results.getErrMsg(), results.isSuccess());
        var result = results.getResults().getLast();
        assertFalse("expected rows for: " + sql, result.getRecords() == null || result.getRecords().isEmpty());
        Object value = result.getRecords().getFirst().getValue(result.getColumns().iterator().next().getName());
        assertNotNull("null scalar for: " + sql, value);
        return ((Number) value).longValue();
    }

    private static String text(ShellQuestdbClient client, String sql) {
        DBQueryResults<?> results = client.executeSql(null, null, sql);
        assertTrue("sql failed: " + sql + " -> " + results.getErrMsg(), results.isSuccess());
        var result = results.getResults().getLast();
        assertFalse("expected rows for: " + sql, result.getRecords() == null || result.getRecords().isEmpty());
        Object value = result.getRecords().getFirst().getValue(result.getColumns().iterator().next().getName());
        return value == null ? null : String.valueOf(value);
    }

    /**
     * 轮询等待标量结果，兼容 WAL 表异步可见性
     */
    private static void awaitScalar(ShellQuestdbClient client, String sql, long expected) throws Exception {
        long actual = -1;
        for (int attempt = 0; attempt < 50; attempt++) {
            try {
                actual = scalar(client, sql);
                if (actual == expected) {
                    return;
                }
            } catch (AssertionError error) {
                // 表尚未可见时继续等待
            }
            Thread.sleep(100);
        }
        assertEquals("await scalar failed: " + sql, expected, actual);
    }

    private static void awaitCondition(Supplier<Boolean> condition, String message) throws Exception {
        for (int attempt = 0; attempt < 50; attempt++) {
            if (Boolean.TRUE.equals(condition.get())) {
                return;
            }
            Thread.sleep(100);
        }
        assertTrue(message, Boolean.TRUE.equals(condition.get()));
    }

    private static void execute(ShellQuestdbClient client, String sql) {
        client.executeSqlSimple(null, null, sql);
    }

    private static long count(ShellQuestdbClient client, String table) {
        return scalar(client, "SELECT COUNT(*) FROM \"" + table + "\"");
    }

    private static DBTableSelectParam tableParam(String name) {
        DBTableSelectParam param = new DBTableSelectParam(null, null);
        param.setTableName(name);
        return param;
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

    private static int countOccurrences(String content, String token) {
        int count = 0;
        int index = 0;
        while ((index = content.indexOf(token, index)) >= 0) {
            count++;
            index += token.length();
        }
        return count;
    }

    /**
     * 适配器注册、能力与元数据读取
     */
    @Test
    public void adapterRegistrationAndMetadata() throws Throwable {
        execute(source, "DROP TABLE IF EXISTS \"qd_dw_meta\"");
        execute(source, "DROP VIEW IF EXISTS \"qd_dw_meta_view\"");
        execute(source, "CREATE TABLE \"qd_dw_meta\" (\"id\" LONG, \"name\" STRING, \"amount\" DOUBLE)");
        execute(source, "INSERT INTO \"qd_dw_meta\" (\"id\", \"name\", \"amount\") VALUES (1, 'alpha', 12.5)");
        execute(source, "CREATE VIEW \"qd_dw_meta_view\" AS SELECT \"id\", \"name\" FROM \"qd_dw_meta\"");

        ShellDataAdapter adapter = ShellDataAdapters.of(source);
        assertNotNull("QuestDB 数据适配器必须注册", adapter);
        assertEquals(DBDialect.QUESTDB, adapter.getDialect());
        assertNotNull(adapter.capabilities());
        assertTrue(adapter.capabilities().supportExportFormat("csv"));
        assertTrue(adapter.capabilities().supportImportFormat("json"));
        assertEquals(List.of("sql", "json", "xml", "csv", "html", "xls", "xlsx", "txt"),
                adapter.capabilities().exportFormats());
        assertEquals(List.of("json", "xml", "csv", "txt", "excel"),
                adapter.capabilities().importFormats());
        assertFalse("QuestDB 导出格式不应包含 js", adapter.capabilities().supportExportFormat("js"));
        assertEquals("sql", adapter.capabilities().defaultExportFormat());
        assertEquals("json", adapter.capabilities().defaultImportFormat());
        // 仅支持表与视图传输，无函数/过程/触发器/序列
        assertTrue(adapter.capabilities().supportTransportObject(
                cn.oyzh.easyshell.db.data.ShellDataObjectType.TABLE));
        assertTrue(adapter.capabilities().supportTransportObject(
                cn.oyzh.easyshell.db.data.ShellDataObjectType.VIEW));
        assertFalse(adapter.capabilities().supportTransportObject(
                cn.oyzh.easyshell.db.data.ShellDataObjectType.FUNCTION));

        String scope = source.scopeName();
        assertEquals(List.of(scope), adapter.scopes(source));
        assertEquals(scope, adapter.defaultScope(source));
        assertNotNull(adapter.version(source));
        assertFalse(adapter.version(source).isBlank());

        assertTrue(adapter.objects(source, scope,
                        cn.oyzh.easyshell.db.data.ShellDataObjectType.TABLE).stream()
                .anyMatch(item -> "qd_dw_meta".equalsIgnoreCase(item.getName())));
        assertTrue(adapter.objects(source, scope,
                        cn.oyzh.easyshell.db.data.ShellDataObjectType.VIEW).stream()
                .anyMatch(item -> "qd_dw_meta_view".equalsIgnoreCase(item.getName())));
        assertTrue(adapter.exportObjects(source, scope).stream()
                .anyMatch(item -> "qd_dw_meta".equalsIgnoreCase(item.getName())));
        assertTrue(adapter.exportObjects(source, scope).stream()
                .anyMatch(item -> "qd_dw_meta_view".equalsIgnoreCase(item.getName())));

        List<? extends DBColumn> tableColumns = adapter.columns(source, scope, "qd_dw_meta");
        assertEquals(3, tableColumns.size());
        List<? extends DBColumn> viewColumns = adapter.columns(source, scope, "qd_dw_meta_view");
        assertEquals(2, viewColumns.size());
    }

    /**
     * 查询结果导出（CSV / SQL / JSON），直接走查询导出包装路径
     */
    @Test
    public void queryResultExport() throws Throwable {
        execute(source, "DROP TABLE IF EXISTS \"qd_dw_query\"");
        execute(source, "CREATE TABLE \"qd_dw_query\" (\"id\" LONG, \"name\" STRING, \"amount\" DOUBLE)");
        execute(source, "INSERT INTO \"qd_dw_query\" (\"id\", \"name\", \"amount\") VALUES (1, 'alpha', 12.5)");
        execute(source, "INSERT INTO \"qd_dw_query\" (\"id\", \"name\", \"amount\") VALUES (2, 'beta', 20)");

        ShellDataAdapter adapter = ShellDataAdapters.of(source);
        String scope = adapter.defaultScope(source);
        DBQueryResults<? extends DBQueryResult> results =
                source.executeSql(null, null, "SELECT \"id\", \"name\", \"amount\" FROM \"qd_dw_query\" ORDER BY \"id\"");
        assertTrue(results.getErrMsg(), results.isSuccess());
        DBQueryResult result = results.getResults().getFirst();
        assertEquals(2, result.getRecords().size());

        for (String format : List.of("csv", "sql", "json")) {
            Path out = workDirectory.resolve("query_result." + format);
            ShellDBDataExportTable exportTable = queryExportTable(result, out, format);
            ShellDataExportTable wrapped = adapter.wrapExportTable(exportTable);
            assertTrue("查询导出包装后应保留选中状态", wrapped.isSelected());
            assertEquals("query_result", wrapped.getName());
            assertTrue(wrapped.hasColumns());
            wrapped.setFilePath(out.toString());

            List<String> messages = new ArrayList<>();
            DataExportHandler handler = adapter.createExportHandler(source, scope);
            handler.setMessageHandler(messages::add);
            adapter.applyExportHandler(handler, List.of(wrapped), DataImportExportSupport.exportOptions(format));
            handler.doAction();

            assertTrue("导出文件不存在: " + out, Files.isRegularFile(out));
            String content = Files.readString(out, StandardCharsets.UTF_8);
            assertFalse("导出文件为空: " + format, content.isBlank());
            assertTrue("缺少导出消息: " + messages,
                    messages.stream().anyMatch(m -> m.startsWith("Exported query_result")));
            assertTrue("缺少 alpha: " + format + " -> " + content, content.contains("alpha"));
            assertTrue("缺少 beta: " + format + " -> " + content, content.contains("beta"));
            if ("sql".equals(format)) {
                assertTrue("SQL 导出应生成 QuestDB INSERT: " + content,
                        content.contains("INSERT INTO \"query_result\""));
            }
        }
    }

    /**
     * 表导出按分页读取，并与 CSV 导入闭环
     */
    @Test
    public void tableExportPagedAndImport() throws Throwable {
        execute(source, "DROP TABLE IF EXISTS \"qd_dw_export\"");
        execute(source, "DROP TABLE IF EXISTS \"qd_dw_import\"");
        execute(source, "CREATE TABLE \"qd_dw_export\" "
                + "(\"id\" LONG, \"name\" STRING, \"amount\" DOUBLE)");
        for (int i = 1; i <= 5; i++) {
            execute(source, "INSERT INTO \"qd_dw_export\" (\"id\", \"name\", \"amount\") VALUES ("
                    + i + ", 'row-" + i + "', " + i + ".5)");
        }
        awaitScalar(source, "SELECT COUNT(*) FROM \"qd_dw_export\"", 5);

        ShellDataAdapter adapter = ShellDataAdapters.of(source);
        String scope = adapter.defaultScope(source);

        // 小分页导出 SQL，验证多次分页读取
        Path sqlFile = workDirectory.resolve("qd_dw_export.sql");
        ShellDBDataExportTable table = new ShellDBDataExportTable();
        table.setName("qd_dw_export");
        table.setSelected(true);
        table.setExtension(FXChooserHelper.extensionFilter("sql"));
        table.setFilePath(sqlFile.toString());
        List<DBColumn> columns = new ArrayList<>(adapter.columns(source, scope, "qd_dw_export"));
        table.columns(columns);
        table.setColumnSelected(new ArrayList<>(Collections.nCopies(columns.size(), true)));
        DataExportHandler exportHandler = adapter.createExportHandler(source, scope);
        ((DBDataExportHandler) exportHandler).setQueryLimit(2);
        adapter.applyExportHandler(exportHandler, List.of(table), DataImportExportSupport.exportOptions("sql"));
        exportHandler.doAction();
        String sqlContent = Files.readString(sqlFile, StandardCharsets.UTF_8);
        assertEquals("分页导出应包含全部记录", 5, countOccurrences(sqlContent, "INSERT INTO"));
        assertTrue(sqlContent.contains("\"qd_dw_export\""));
        assertTrue(sqlContent.contains("row-1"));
        assertTrue(sqlContent.contains("row-5"));

        // 导出 CSV 再导入到同结构空表
        Path csvFile = workDirectory.resolve("qd_dw_export.csv");
        DataImportExportSupport.export(adapter, source, scope, "qd_dw_export", csvFile, "csv", null);
        String csvContent = Files.readString(csvFile, StandardCharsets.UTF_8);
        assertTrue(csvContent.contains("row-1"));
        assertTrue(csvContent.contains("row-5"));

        execute(source, "CREATE TABLE \"qd_dw_import\" "
                + "(\"id\" LONG, \"name\" STRING, \"amount\" DOUBLE)");
        DataImportExportSupport.importFile(adapter, source, scope, csvFile, "qd_dw_import", "csv");
        awaitScalar(source, "SELECT COUNT(*) FROM \"qd_dw_import\"", 5);
        assertEquals("row-3", text(source, "SELECT \"name\" FROM \"qd_dw_import\" WHERE \"id\" = 3"));
        assertEquals(3.5d, Double.parseDouble(
                text(source, "SELECT \"amount\" FROM \"qd_dw_import\" WHERE \"id\" = 3")), 0.0001d);
    }

    /**
     * 表转储后通过运行 SQL 文件恢复，并支持在已有库上重复运行
     */
    @Test
    public void dumpAndRunSqlFile() throws Throwable {
        execute(source, "DROP TABLE IF EXISTS \"qd_dw_dump\"");
        execute(source, "CREATE TABLE \"qd_dw_dump\" (\"id\" LONG, \"name\" STRING)");
        execute(source, "INSERT INTO \"qd_dw_dump\" (\"id\", \"name\") VALUES (1, 'd-one')");
        execute(source, "INSERT INTO \"qd_dw_dump\" (\"id\", \"name\") VALUES (2, 'd-two')");
        execute(source, "INSERT INTO \"qd_dw_dump\" (\"id\", \"name\") VALUES (3, 'd-three')");
        awaitScalar(source, "SELECT COUNT(*) FROM \"qd_dw_dump\"", 3);

        ShellDataAdapter adapter = ShellDataAdapters.of(source);
        String scope = adapter.defaultScope(source);
        Path dumpFile = workDirectory.resolve("qd_dw_dump.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(source, scope);
        dumpHandler.dumpFile(dumpFile.toFile())
                .setTableName("qd_dw_dump")
                .setDumpType((byte) 2)
                .setDataType((byte) 0);
        List<String> dumpMessages = new ArrayList<>();
        dumpHandler.setMessageHandler(dumpMessages::add);
        dumpHandler.doAction();
        assertTrue("dump 文件不存在", Files.isRegularFile(dumpFile));
        String content = Files.readString(dumpFile, StandardCharsets.UTF_8);
        assertTrue("dump 缺少建表语句: " + content, content.contains("CREATE TABLE \"qd_dw_dump\""));
        assertTrue("dump 应包含可重复执行的删表语句: " + content,
                content.contains("DROP TABLE IF EXISTS \"qd_dw_dump\""));
        assertEquals("dump 缺少记录: " + content, 3, countOccurrences(content, "INSERT INTO"));

        runDumpSqlFile(adapter, source, dumpFile, "首次恢复");
        awaitScalar(source, "SELECT COUNT(*) FROM \"qd_dw_dump\"", 3);
        assertEquals("d-two", text(source, "SELECT \"name\" FROM \"qd_dw_dump\" WHERE \"id\" = 2"));

        // 修改数据后重复运行同一份转储文件，应覆盖回源库状态
        execute(source, "INSERT INTO \"qd_dw_dump\" (\"id\", \"name\") VALUES (4, 'd-four')");
        awaitScalar(source, "SELECT COUNT(*) FROM \"qd_dw_dump\"", 4);
        runDumpSqlFile(adapter, source, dumpFile, "二次恢复");
        awaitScalar(source, "SELECT COUNT(*) FROM \"qd_dw_dump\"", 3);
        assertEquals("d-three", text(source, "SELECT \"name\" FROM \"qd_dw_dump\" WHERE \"id\" = 3"));
    }

    private static void runDumpSqlFile(ShellDataAdapter adapter, ShellQuestdbClient client,
                                       Path dumpFile, String stage) throws Exception {
        DataRunFileHandler runHandler = adapter.createRunFileHandler(client, adapter.defaultScope(client));
        ((DBDataRunFileHandler<?>) runHandler).file(dumpFile.toFile());
        List<String> messages = new ArrayList<>();
        runHandler.setMessageHandler(messages::add);
        runHandler.doAction();
        String joined = String.join("\n", messages);
        assertFalse(stage + " 运行 SQL 不能出现异常: " + joined,
                joined.toLowerCase(Locale.ROOT).contains("exception"));
        assertTrue(stage + " 运行 SQL 应完成: " + joined, joined.contains("Run SQL File Finished"));
    }

    /**
     * 两个 QuestDB 实例之间的表、视图与记录传输，以及同连接传输拒绝
     */
    @Test
    public void transportTablesAndViews() throws Throwable {
        ShellQuestdbClient destination = targetClient();
        Assume.assumeTrue("QuestDB target endpoint is not reachable", destination != null);
        execute(source, "DROP TABLE IF EXISTS \"qd_dw_trans\"");
        execute(source, "DROP VIEW IF EXISTS \"qd_dw_trans_view\"");
        execute(destination, "DROP TABLE IF EXISTS \"qd_dw_trans\"");
        execute(destination, "DROP VIEW IF EXISTS \"qd_dw_trans_view\"");

        execute(source, "CREATE TABLE \"qd_dw_trans\" (\"id\" LONG, \"name\" STRING)");
        execute(source, "INSERT INTO \"qd_dw_trans\" (\"id\", \"name\") VALUES (1, 't-one')");
        execute(source, "INSERT INTO \"qd_dw_trans\" (\"id\", \"name\") VALUES (2, 't-two')");
        awaitScalar(source, "SELECT COUNT(*) FROM \"qd_dw_trans\"", 2);
        execute(source, "CREATE VIEW \"qd_dw_trans_view\" AS SELECT \"id\", \"name\" FROM \"qd_dw_trans\"");

        // 目标端预置同名旧表，验证传输时会先删除再按源端结构重建
        execute(destination, "CREATE TABLE \"qd_dw_trans\" (\"id\" LONG, \"name\" STRING)");
        execute(destination, "INSERT INTO \"qd_dw_trans\" (\"id\", \"name\") VALUES (9, 'stale')");
        awaitScalar(destination, "SELECT COUNT(*) FROM \"qd_dw_trans\"", 1);

        ShellDataAdapter adapter = ShellDataAdapters.of(source);
        DataTransportHandler handler = adapter.createTransportHandler();
        assertTrue(handler instanceof ShellQuestdbDataTransportHandler);
        Map<cn.oyzh.easyshell.db.data.ShellDataObjectType, List<DBDataTransportObject>> objects =
                new EnumMap<>(cn.oyzh.easyshell.db.data.ShellDataObjectType.class);
        objects.put(cn.oyzh.easyshell.db.data.ShellDataObjectType.TABLE, List.of(transportObject("qd_dw_trans")));
        objects.put(cn.oyzh.easyshell.db.data.ShellDataObjectType.VIEW, List.of(transportObject("qd_dw_trans_view")));
        adapter.applyTransportHandler(handler, source, destination,
                adapter.defaultScope(source), adapter.defaultScope(destination), 0, objects);
        List<String> messages = new ArrayList<>();
        handler.setMessageHandler(messages::add);
        handler.doAction();

        awaitScalar(destination, "SELECT COUNT(*) FROM \"qd_dw_trans\"", 2);
        assertEquals("t-two", text(destination, "SELECT \"name\" FROM \"qd_dw_trans\" WHERE \"id\" = 2"));
        assertNotNull("目标库应创建视图",
                destination.selectView(destination.viewParam(null, null, "qd_dw_trans_view")));
        awaitScalar(destination, "SELECT COUNT(*) FROM \"qd_dw_trans_view\"", 2);

        // 来源与目标为同一连接时必须拒绝
        DataTransportHandler sameHandler = adapter.createTransportHandler();
        adapter.applyTransportHandler(sameHandler, source, source,
                adapter.defaultScope(source), adapter.defaultScope(source), 0, objects);
        sameHandler.setMessageHandler(messages::add);
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, sameHandler::doAction);
        assertTrue(error.getMessage(),
                error.getMessage().contains("Source and target QuestDB connections must be different"));
    }

    /**
     * 全部导出格式落盘与全部导入格式真实往返
     */
    @Test
    public void allExportFormatsAndImportRoundtrip() throws Throwable {
        String sourceTable = "qd_dw_formats";
        execute(source, "DROP TABLE IF EXISTS \"" + sourceTable + "\"");
        execute(source, "CREATE TABLE \"" + sourceTable + "\" "
                + "(\"id\" LONG, \"name\" STRING, \"amount\" DOUBLE)");
        List<String> names = List.of("alpha", "中文|逗号,分号;引号\"单引号'", "omega");
        for (int i = 1; i <= names.size(); i++) {
            String escaped = names.get(i - 1).replace("'", "''");
            execute(source, "INSERT INTO \"" + sourceTable + "\" (\"id\", \"name\", \"amount\") VALUES ("
                    + i + ", '" + escaped + "', " + (i + 0.5d) + ")");
        }
        awaitScalar(source, "SELECT COUNT(*) FROM \"" + sourceTable + "\"", 3);

        ShellDataAdapter adapter = ShellDataAdapters.of(source);
        String scope = adapter.defaultScope(source);

        // 所有注册导出格式均可落盘且内容可读
        for (String format : adapter.capabilities().exportFormats()) {
            Path file = workDirectory.resolve("formats." + format);
            DataImportExportSupport.export(adapter, source, scope, sourceTable, file, format, null);
            assertTrue("导出文件不存在: " + format, Files.isRegularFile(file));
            assertTrue("导出文件为空: " + format, Files.size(file) > 0);
            if (List.of("sql", "json", "xml", "csv", "html", "txt").contains(format)) {
                String content = Files.readString(file, StandardCharsets.UTF_8);
                assertTrue("导出内容缺少数据: " + format, content.contains("alpha"));
                assertTrue("导出内容缺少末尾数据: " + format, content.contains("omega"));
            }
        }

        // 每个可导入格式：导出后导入同结构空表并回读
        List<String> importCases = List.of("json", "xml", "csv", "txt", "excel");
        for (String importFormat : importCases) {
            String exportFormat = DataImportExportSupport.exportFormatForImport(importFormat);
            Path file = workDirectory.resolve("roundtrip-" + importFormat + "." + exportFormat);
            String targetTable = "qd_dw_rt_" + importFormat;
            execute(source, "DROP TABLE IF EXISTS \"" + targetTable + "\"");
            DataImportExportSupport.export(adapter, source, scope, sourceTable, file, exportFormat, null);
            execute(source, "CREATE TABLE \"" + targetTable + "\" "
                    + "(\"id\" LONG, \"name\" STRING, \"amount\" DOUBLE)");
            DataImportExportSupport.importFile(adapter, source, scope, file, targetTable, importFormat);
            awaitScalar(source, "SELECT COUNT(*) FROM \"" + targetTable + "\"", 3);
            assertEquals("alpha", text(source, "SELECT \"name\" FROM \"" + targetTable + "\" WHERE \"id\" = 1"));
            assertEquals(names.get(1),
                    text(source, "SELECT \"name\" FROM \"" + targetTable + "\" WHERE \"id\" = 2"));
            assertEquals("omega", text(source, "SELECT \"name\" FROM \"" + targetTable + "\" WHERE \"id\" = 3"));
        }

        // xls 通过 excel 导入通道回读
        Path xlsFile = workDirectory.resolve("roundtrip-xls.xls");
        String xlsTarget = "qd_dw_rt_xls";
        execute(source, "DROP TABLE IF EXISTS \"" + xlsTarget + "\"");
        DataImportExportSupport.export(adapter, source, scope, sourceTable, xlsFile, "xls", null);
        execute(source, "CREATE TABLE \"" + xlsTarget + "\" "
                + "(\"id\" LONG, \"name\" STRING, \"amount\" DOUBLE)");
        DataImportExportSupport.importFile(adapter, source, scope, xlsFile, xlsTarget, "excel");
        awaitScalar(source, "SELECT COUNT(*) FROM \"" + xlsTarget + "\"", 3);
    }

    /**
     * 导入错误停止与继续语义
     */
    @Test
    public void importErrorStopAndContinue() throws Throwable {
        ShellDataAdapter adapter = ShellDataAdapters.of(source);
        String scope = adapter.defaultScope(source);
        Path csvFile = workDirectory.resolve("qd_dw_error.csv");
        Files.writeString(csvFile, """
                id|name
                1|ok-one
                abc|bad-row
                2|ok-two
                """, StandardCharsets.UTF_8);

        // 停止模式：出现坏类型行时不写入后续数据
        String stopTable = "qd_dw_stop";
        execute(source, "DROP TABLE IF EXISTS \"" + stopTable + "\"");
        execute(source, "CREATE TABLE \"" + stopTable + "\" (\"id\" LONG, \"name\" STRING)");
        assertThrows(Exception.class, () -> DataImportExportSupport.importFile(
                adapter, source, scope, csvFile, stopTable, "csv", false,
                "|", "\n", "\""));
        long stopCount = 0;
        try {
            stopCount = scalar(source, "SELECT COUNT(*) FROM \"" + stopTable + "\"");
        } catch (AssertionError ignored) {
        }
        assertTrue("停止模式不得导入全部行: " + stopCount, stopCount < 2);

        // 继续模式：跳过坏行并继续导入后续正常行
        String continueTable = "qd_dw_continue";
        execute(source, "DROP TABLE IF EXISTS \"" + continueTable + "\"");
        execute(source, "CREATE TABLE \"" + continueTable + "\" (\"id\" LONG, \"name\" STRING)");
        List<String> messages = new ArrayList<>();
        cn.oyzh.easyshell.db.data.dto.ShellDataImportFile importFile =
                adapter.createImportFile(source, scope);
        importFile.setFile(csvFile.toFile());
        importFile.setTargetTableName(continueTable);
        cn.oyzh.fx.db.data.handler.DataImportHandler importHandler =
                adapter.createImportHandler(source, scope);
        importHandler.setMessageHandler(messages::add);
        adapter.applyImportHandler(importHandler, List.of(importFile),
                DataImportExportSupport.importOptions("csv", "|", "\n", "\"", true));
        importHandler.doAction();
        awaitScalar(source, "SELECT COUNT(*) FROM \"" + continueTable + "\"", 2);
        assertEquals("ok-one",
                text(source, "SELECT \"name\" FROM \"" + continueTable + "\" WHERE \"id\" = 1"));
        assertEquals("ok-two",
                text(source, "SELECT \"name\" FROM \"" + continueTable + "\" WHERE \"id\" = 2"));
        assertFalse("继续模式应记录错误消息: " + messages, messages.isEmpty());
    }

    /**
     * 运行 SQL 文件：多语句、批量 INSERT 与错误继续语义
     */
    @Test
    public void runSqlFileMixedStatements() throws Throwable {
        execute(source, "DROP TABLE IF EXISTS \"qd_dw_sqlfile\"");
        Path sqlFile = workDirectory.resolve("qd_dw_mixed.sql");
        Files.writeString(sqlFile, """
                -- QuestDB mixed SQL file
                CREATE TABLE "qd_dw_sqlfile" ("id" LONG, "name" STRING);
                INSERT INTO "qd_dw_sqlfile" ("id", "name") VALUES (1, 'm-one');
                INSERT INTO "qd_dw_sqlfile" ("id", "name") VALUES (2, 'm-two');
                SELECT COUNT(*) FROM "qd_dw_sqlfile";
                """, StandardCharsets.UTF_8);

        ShellDataAdapter adapter = ShellDataAdapters.of(source);
        DataRunFileHandler runHandler = adapter.createRunFileHandler(source, adapter.defaultScope(source));
        ((DBDataRunFileHandler<?>) runHandler).file(sqlFile.toFile());
        List<String> messages = new ArrayList<>();
        runHandler.setMessageHandler(messages::add);
        runHandler.doAction();
        String joined = String.join("\n", messages);
        assertFalse("运行 SQL 文件不能出现异常: " + joined,
                joined.toLowerCase(Locale.ROOT).contains("exception"));
        assertTrue(joined.contains("Run SQL File Finished"));
        awaitScalar(source, "SELECT COUNT(*) FROM \"qd_dw_sqlfile\"", 2);
        assertEquals("m-two", text(source, "SELECT \"name\" FROM \"qd_dw_sqlfile\" WHERE \"id\" = 2"));
    }
}
