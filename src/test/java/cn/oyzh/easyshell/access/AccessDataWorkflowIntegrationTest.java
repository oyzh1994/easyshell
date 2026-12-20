package cn.oyzh.easyshell.access;

import cn.oyzh.easyshell.access.object.AccessView;
import cn.oyzh.easyshell.data.access.dto.AccessDataExportTable;
import cn.oyzh.easyshell.data.access.handler.AccessDataTransportHandler;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.data.DataImportExportSupport;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.data.handler.DBDataExportHandler;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import cn.oyzh.fx.db.data.handler.DataExportHandler;
import cn.oyzh.fx.db.data.handler.DataRunFileHandler;
import cn.oyzh.fx.db.data.handler.DataTransportHandler;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Access 数据工作流真库集成测试。
 * <p>
 * 覆盖适配器注册与元数据、查询结果导出、表分页导出、CSV 导入、
 * 表转储与运行 SQL 文件、两个 Access 文件之间的结构与数据传输。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class AccessDataWorkflowIntegrationTest {

    private static Path workDirectory;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        workDirectory = Files.createTempDirectory("easyshell-access-data-it-");
    }

    @AfterClass
    public static void tearDown() {
        if (workDirectory != null) {
            try (var stream = Files.walk(workDirectory)) {
                stream.sorted(java.util.Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
            } catch (Exception ignored) {
            }
        }
    }

    private static ShellConnect connect(Path file) {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ACCESS);
        connect.setName("access-data-it-" + file.getFileName());
        connect.setHost(file.toAbsolutePath().normalize().toString());
        connect.setOsType(ShellPrototype.ACCESS);
        connect.setConnectTimeOut(15);
        connect.setEnvironment("createIfMissing=true");
        ShellDBProviderConfig.select(connect, "ucanaccess", "5.4.0", "remote");
        return connect;
    }

    private static ShellAccessClient open(Path file) throws Throwable {
        ShellAccessClient client = new ShellAccessClient(connect(file));
        client.start(15000);
        assertTrue("client not connected", client.isConnected());
        return client;
    }

    private static long scalar(ShellAccessClient client, String sql) {
        var result = client.executeSingleSql(null, null, sql);
        assertNotNull(result);
        assertTrue("sql failed: " + sql, result.isSuccess());
        assertNotNull(result.getRecords());
        assertEquals(1, result.getRecords().size());
        Object value = result.getRecords().getFirst().getValues().values().iterator().next();
        assertNotNull(value);
        return ((Number) value).longValue();
    }

    private static void createView(ShellAccessClient client, String name, String definition) {
        AccessView view = new AccessView();
        view.setName(name);
        view.setDefinition(definition);
        client.createView(new DBViewCreateParam<>(view));
    }

    private static AccessDataExportTable queryExportTable(DBQueryResult result, Path file, String format) {
        AccessDataExportTable exportTable = new AccessDataExportTable();
        exportTable.setName("query_result");
        exportTable.setSelected(true);
        exportTable.columns(result.columnList());
        exportTable.setRecords(result.getRecords().stream().map(record -> {
            Map<String, Object> values = new LinkedHashMap<>();
            for (DBColumn column : result.getColumns()) {
                values.put(column.getName(), record.getValue(column));
            }
            return values;
        }).toList());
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

    /**
     * 适配器注册、能力与元数据读取
     */
    @Test
    public void adapterRegistrationAndMetadata() throws Throwable {
        Path file = workDirectory.resolve("metadata.accdb");
        try (ShellAccessClient client = open(file)) {
            client.executeSqlSimple(null, null,
                    "CREATE TABLE wf_meta (id LONG NOT NULL PRIMARY KEY, name TEXT(20))");
            createView(client, "wf_meta_view", "SELECT id, name FROM wf_meta");

            ShellDataAdapter adapter = ShellDataAdapters.of(client);
            assertNotNull("Access 数据适配器必须注册", adapter);
            assertEquals(DBDialect.ACCESS, adapter.getDialect());
            assertNotNull(adapter.capabilities());
            assertTrue(adapter.capabilities().supportExportFormat("csv"));
            assertTrue(adapter.capabilities().supportImportFormat("json"));
            // 关系型导出格式不含 MongoDB 专用的 js 脚本格式
            assertEquals(List.of("sql", "json", "xml", "csv", "html", "xls", "xlsx", "txt"),
                    adapter.capabilities().exportFormats());
            assertFalse("Access 导出格式不应包含 js", adapter.capabilities().supportExportFormat("js"));
            assertEquals("sql", adapter.capabilities().defaultExportFormat());

            String scope = client.scopeName();
            assertEquals(List.of(scope), adapter.scopes(client));
            assertEquals(scope, adapter.defaultScope(client));
            assertNotNull(adapter.version(client));

            assertTrue(adapter.objects(client, scope, ShellDataObjectType.TABLE).stream()
                    .anyMatch(item -> "wf_meta".equalsIgnoreCase(item.getName())));
            assertTrue(adapter.objects(client, scope, ShellDataObjectType.VIEW).stream()
                    .anyMatch(item -> "wf_meta_view".equalsIgnoreCase(item.getName())));
            assertTrue(adapter.exportObjects(client, scope).stream()
                    .anyMatch(item -> "wf_meta".equalsIgnoreCase(item.getName())));
            assertTrue(adapter.exportObjects(client, scope).stream()
                    .anyMatch(item -> "wf_meta_view".equalsIgnoreCase(item.getName())));

            List<? extends DBColumn> tableColumns = adapter.columns(client, scope, "wf_meta");
            assertEquals(2, tableColumns.size());
            // 视图字段需通过查询结果集元数据回退
            List<? extends DBColumn> viewColumns = adapter.columns(client, scope, "wf_meta_view");
            assertEquals(2, viewColumns.size());
        }
    }

    /**
     * 查询结果导出（CSV / SQL / JSON），直接走查询导出包装路径
     */
    @Test
    public void queryResultExport() throws Throwable {
        Path file = workDirectory.resolve("query-export.accdb");
        try (ShellAccessClient client = open(file)) {
            client.executeSqlSimple(null, null,
                    "CREATE TABLE wf_query (id LONG NOT NULL PRIMARY KEY, name TEXT(20), amount DECIMAL(12,2))");
            client.executeSqlSimple(null, null,
                    "INSERT INTO wf_query (id, name, amount) VALUES (1, 'alpha', 12.5)");
            client.executeSqlSimple(null, null,
                    "INSERT INTO wf_query (id, name, amount) VALUES (2, 'beta', 20)");

            ShellDataAdapter adapter = ShellDataAdapters.of(client);
            String scope = adapter.defaultScope(client);
            DBQueryResults<? extends DBQueryResult> results =
                    client.executeSql(null, null, "SELECT id, name, amount FROM wf_query ORDER BY id");
            assertTrue(results.isSuccess());
            DBQueryResult result = results.getResults().getFirst();
            assertEquals(2, result.getRecords().size());

            for (String format : List.of("csv", "sql", "json")) {
                Path out = workDirectory.resolve("query_result." + format);
                AccessDataExportTable exportTable = queryExportTable(result, out, format);
                ShellDataExportTable wrapped = adapter.wrapExportTable(exportTable);
                assertTrue("查询导出包装后应保留选中状态", wrapped.isSelected());
                assertEquals("query_result", wrapped.getName());
                assertTrue(wrapped.hasColumns());
                // 模拟用户在导出页选定目标文件（包装后的公共对象才是页面写入对象）
                wrapped.setFilePath(out.toString());

                List<String> messages = new ArrayList<>();
                DataExportHandler handler = adapter.createExportHandler(client, scope);
                handler.setMessageHandler(messages::add);
                adapter.applyExportHandler(handler, List.of(wrapped), DataImportExportSupport.exportOptions(format));
                handler.doAction();

                assertTrue("导出文件不存在: " + out, Files.isRegularFile(out));
                String content = Files.readString(out, StandardCharsets.UTF_8);
                assertFalse("导出文件为空: " + format, content.isBlank());
                assertTrue("缺少导出消息: " + messages, messages.stream().anyMatch(m -> m.startsWith("Exported query_result")));
                assertTrue("缺少 alpha: " + format + " -> " + content, content.contains("alpha"));
                assertTrue("缺少 beta: " + format, content.contains("beta"));
                if ("sql".equals(format)) {
                    assertTrue("SQL 导出应生成 Access INSERT: " + content,
                            content.contains("INSERT INTO `query_result`"));
                } else if ("csv".equals(format)) {
                    assertTrue("CSV 导出应包含标题: " + content, content.contains("name"));
                }
            }
        }
    }

    /**
     * 表导出按分页读取，并与导入闭环
     */
    @Test
    public void tableExportPagedAndImport() throws Throwable {
        Path file = workDirectory.resolve("table-export.accdb");
        try (ShellAccessClient client = open(file)) {
            client.executeSqlSimple(null, null,
                    "CREATE TABLE wf_export (id LONG NOT NULL PRIMARY KEY, name TEXT(20), amount DECIMAL(12,2))");
            for (int i = 1; i <= 5; i++) {
                client.executeSqlSimple(null, null,
                        "INSERT INTO wf_export (id, name, amount) VALUES (" + i + ", 'row-" + i + "', " + i + ".5)");
            }
            ShellDataAdapter adapter = ShellDataAdapters.of(client);
            String scope = adapter.defaultScope(client);

            // 小分页导出 SQL，验证多次分页读取
            Path sqlFile = workDirectory.resolve("wf_export.sql");
            ShellDataExportTable table = new cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable();
            table.setName("wf_export");
            table.setSelected(true);
            table.setExtension(FXChooserHelper.extensionFilter("sql"));
            table.setFilePath(sqlFile.toString());
            List<DBColumn> columns = new ArrayList<>(adapter.columns(client, scope, "wf_export"));
            table.columns(columns);
            table.setColumnSelected(new ArrayList<>(java.util.Collections.nCopies(columns.size(), true)));
            DataExportHandler exportHandler = adapter.createExportHandler(client, scope);
            ((DBDataExportHandler) exportHandler).setQueryLimit(2);
            adapter.applyExportHandler(exportHandler, List.of(table), DataImportExportSupport.exportOptions("sql"));
            exportHandler.doAction();
            String sqlContent = Files.readString(sqlFile, StandardCharsets.UTF_8);
            assertEquals("分页导出应包含全部记录", 5, countOccurrences(sqlContent, "INSERT INTO"));
            assertTrue(sqlContent.contains("row-1"));
            assertTrue(sqlContent.contains("row-5"));

            // 导出 CSV 再导入到同结构空表
            Path csvFile = workDirectory.resolve("wf_export.csv");
            DataImportExportSupport.export(adapter, client, scope, "wf_export", csvFile, "csv", null);
            String csvContent = Files.readString(csvFile, StandardCharsets.UTF_8);
            assertTrue(csvContent.contains("row-1"));
            assertTrue(csvContent.contains("row-5"));

            client.executeSqlSimple(null, null,
                    "CREATE TABLE wf_import (id LONG NOT NULL PRIMARY KEY, name TEXT(20), amount DECIMAL(12,2))");
            DataImportExportSupport.importFile(adapter, client, scope, csvFile, "wf_import", "csv");
            assertEquals(5L, scalar(client, "SELECT COUNT(*) FROM wf_import"));
            assertEquals("row-3", String.valueOf(client.executeSingleSql(null, null,
                    "SELECT name FROM wf_import WHERE id = 3").getRecords().getFirst().getValues().values().iterator().next()));
        }
    }

    /**
     * 表转储后通过运行 SQL 文件恢复到新库
     */
    @Test
    public void dumpAndRunSqlFile() throws Throwable {
        Path file = workDirectory.resolve("dump-source.accdb");
        Path dumpFile = workDirectory.resolve("wf_dump.sql");
        ShellDataAdapter adapter;
        try (ShellAccessClient client = open(file)) {
            client.executeSqlSimple(null, null,
                    "CREATE TABLE wf_dump (id LONG NOT NULL PRIMARY KEY, name TEXT(20))");
            client.executeSqlSimple(null, null, "CREATE INDEX idx_wf_dump_name ON wf_dump (name)");
            client.executeSqlSimple(null, null, "INSERT INTO wf_dump (id, name) VALUES (1, 'd-one')");
            client.executeSqlSimple(null, null, "INSERT INTO wf_dump (id, name) VALUES (2, 'd-two')");
            client.executeSqlSimple(null, null, "INSERT INTO wf_dump (id, name) VALUES (3, 'd-three')");
            adapter = ShellDataAdapters.of(client);
            String scope = adapter.defaultScope(client);

            DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, scope);
            dumpHandler.dumpFile(dumpFile.toFile())
                    .setTableName("wf_dump")
                    .setDumpType((byte) 2)
                    .setDataType((byte) 0);
            List<String> dumpMessages = new ArrayList<>();
            dumpHandler.setMessageHandler(dumpMessages::add);
            dumpHandler.doAction();
            assertTrue("dump 文件不存在", Files.isRegularFile(dumpFile));
            String content = Files.readString(dumpFile, StandardCharsets.UTF_8);
            assertTrue("dump 缺少建表语句: " + content, content.contains("CREATE TABLE"));
            assertTrue("dump 缺少索引语句: " + content, content.contains("CREATE INDEX"));
            assertEquals("dump 缺少记录: " + content, 3, countOccurrences(content, "INSERT INTO"));
        }

        Path targetFile = workDirectory.resolve("dump-target.accdb");
        try (ShellAccessClient target = open(targetFile)) {
            DataRunFileHandler runHandler = adapter.createRunFileHandler(target, adapter.defaultScope(target));
            ((DBDataRunFileHandler<?>) runHandler).file(dumpFile.toFile());
            List<String> messages = new ArrayList<>();
            runHandler.setMessageHandler(messages::add);
            runHandler.doAction();
            StringBuilder joined = new StringBuilder();
            for (String message : messages) {
                joined.append(message).append('\n');
            }
            assertFalse("运行 SQL 文件不能出现异常: " + joined,
                    joined.toString().toLowerCase(Locale.ROOT).contains("exception"));
            assertEquals(3L, scalar(target, "SELECT COUNT(*) FROM wf_dump"));
            assertEquals("d-two", String.valueOf(target.executeSingleSql(null, null,
                    "SELECT name FROM wf_dump WHERE id = 2").getRecords().getFirst().getValues().values().iterator().next()));
            assertTrue("目标库应重建普通索引",
                    target.selectIndexes(target.indexesParam(null, null, "wf_dump")).stream()
                            .anyMatch(index -> index.getName() != null
                                    && index.getName().toLowerCase(Locale.ROOT).endsWith("idx_wf_dump_name")));
        }
    }

    /**
     * 两个 Access 文件之间的表、索引、视图与记录传输
     */
    @Test
    public void transportTablesAndViews() throws Throwable {
        Path sourceFile = workDirectory.resolve("transport-source.accdb");
        Path targetFile = workDirectory.resolve("transport-target.accdb");
        try (ShellAccessClient source = open(sourceFile);
             ShellAccessClient target = open(targetFile)) {
            source.executeSqlSimple(null, null,
                    "CREATE TABLE wf_transport (id LONG NOT NULL PRIMARY KEY, name TEXT(20))");
            source.executeSqlSimple(null, null, "CREATE INDEX idx_wf_transport_name ON wf_transport (name)");
            source.executeSqlSimple(null, null, "INSERT INTO wf_transport (id, name) VALUES (1, 't-one')");
            source.executeSqlSimple(null, null, "INSERT INTO wf_transport (id, name) VALUES (2, 't-two')");
            createView(source, "wf_transport_view", "SELECT id, name FROM wf_transport");

            ShellDataAdapter adapter = ShellDataAdapters.of(source);
            DataTransportHandler handler = adapter.createTransportHandler();
            Map<ShellDataObjectType, List<DBDataTransportObject>> objects =
                    new EnumMap<>(ShellDataObjectType.class);
            objects.put(ShellDataObjectType.TABLE, List.of(transportObject("wf_transport")));
            objects.put(ShellDataObjectType.VIEW, List.of(transportObject("wf_transport_view")));
            adapter.applyTransportHandler(handler, source, target,
                    adapter.defaultScope(source), adapter.defaultScope(target), 0, objects);
            List<String> messages = new ArrayList<>();
            handler.setMessageHandler(messages::add);
            handler.doAction();

            assertEquals(2L, scalar(target, "SELECT COUNT(*) FROM wf_transport"));
            assertEquals("t-two", String.valueOf(target.executeSingleSql(null, null,
                    "SELECT name FROM wf_transport WHERE id = 2").getRecords().getFirst().getValues().values().iterator().next()));
            assertTrue("目标库应重建普通索引",
                    target.selectIndexes(target.indexesParam(null, null, "wf_transport")).stream()
                            .anyMatch(index -> index.getName() != null
                                    && index.getName().toLowerCase(Locale.ROOT).endsWith("idx_wf_transport_name")));
            assertNotNull("目标库应创建视图", target.selectView(target.viewParam(null, null, "wf_transport_view")));
            assertEquals(2L, scalar(target, "SELECT COUNT(*) FROM wf_transport_view"));
        }
    }

    /**
     * 传输视图兼容仅提供 createDefinition 的来源，与转储视图逻辑一致
     */
    @Test
    public void transportViewAcceptsCreateDefinitionOnlyFallback() throws Throwable {
        Path sourceFile = workDirectory.resolve("transport-create-source.accdb");
        Path targetFile = workDirectory.resolve("transport-create-target.accdb");
        ShellAccessClient source = new ShellAccessClient(connect(sourceFile)) {
            @SuppressWarnings("unchecked")
            @Override
            public <T extends DBView> T selectView(DBViewSelectParam param) {
                if (param != null && "tc_view".equalsIgnoreCase(param.getViewName())) {
                    AccessView view = new AccessView();
                    view.setName("tc_view");
                    view.setCreateDefinition("CREATE VIEW `tc_view` AS SELECT id, name FROM tc_t");
                    return (T) view;
                }
                return super.selectView(param);
            }
        };
        try (source; ShellAccessClient target = open(targetFile)) {
            source.start(15000);
            target.executeSqlSimple(null, null,
                    "CREATE TABLE tc_t (id LONG NOT NULL PRIMARY KEY, name TEXT(20))");
            target.executeSqlSimple(null, null, "INSERT INTO tc_t (id, name) VALUES (1, 'x')");
            AccessDataTransportHandler handler = new AccessDataTransportHandler();
            handler.setSourceClient(source);
            handler.setTargetClient(target);
            handler.setViews(List.of(transportObject("tc_view")));
            List<String> messages = new ArrayList<>();
            handler.setMessageHandler(messages::add);
            handler.doAction();
            assertNotNull("仅 createDefinition 的视图应可传输",
                    target.selectView(target.viewParam(null, null, "tc_view")));
            assertEquals(1L, scalar(target, "SELECT COUNT(*) FROM tc_view"));
        }
    }

    /**
     * 运行历史转储文件：超长外键约束名、带单引号的列名与 CREATE VIEW 都应成功恢复。
     */
    @Test
    public void runLegacyDumpFileWithLongConstraintQuotedColumnAndView() throws Throwable {
        Path sqlFile = workDirectory.resolve("legacy_dump.sql");
        String content = """
                -- Microsoft Access dump
                CREATE TABLE `dept_lookup` (
                    `id` COUNTER PRIMARY KEY,
                    `code` TEXT(20) NOT NULL,
                    `name` TEXT(50)
                );
                INSERT INTO `dept_lookup` (`id`, `code`, `name`) VALUES (1, 'D01', '研发部');
                CREATE TABLE `object_test` (
                    `id` LONG PRIMARY KEY,
                    `code` TEXT(50) NOT NULL,
                    `name` TEXT(100),
                    `dept_id` LONG,
                    `status` TEXT(20) DEFAULT 'NEW',
                    `amount` DECIMAL(14,2) DEFAULT 0,
                    `'ACTIVE'` YESNO,
                    `created_at` DATETIME,
                    `remark` MEMO,
                    CONSTRAINT `OBJECT_TEST_DEPT_LOOKUP__EASYSHELL_NEW_4DC53953C81648A282BC6246DD8199CA` FOREIGN KEY (`dept_id`) REFERENCES `dept_lookup` (`id`) ON DELETE CASCADE,
                    CONSTRAINT `OBJECT_TEST_Z__ES_6246DD8199CA_1_OBJECT_TEST_Z__ES_A0DB250A1` UNIQUE (`code`)
                );
                INSERT INTO `object_test` (`id`, `code`, `name`, `dept_id`, `status`, `amount`, `'ACTIVE'`, `created_at`, `remark`) VALUES (1, 'ROOT-1', 'root one', 1, 'ACTIVE', 10.50, true, '2026-11-29 09:30:00', '第一行/第二行');
                INSERT INTO `object_test` (`id`, `code`, `name`, `dept_id`, `status`, `amount`, `'ACTIVE'`, `created_at`, `remark`) VALUES (2, 'ROOT-2', 'root two', 1, 'NEW', 20.00, false, '2026-01-02 10:00:00', NULL);
                CREATE INDEX `OBJECT_TEST_IDX_OBJECT_NAME` ON `object_test` (`name`);
                CREATE VIEW `v1` AS
                SELECT *
                FROM object_test;
                -- Dump finished
                """;
        Files.writeString(sqlFile, content, StandardCharsets.UTF_8);

        Path targetFile = workDirectory.resolve("legacy-target.accdb");
        try (ShellAccessClient target = open(targetFile)) {
            ShellDataAdapter adapter = ShellDataAdapters.of(target);
            DataRunFileHandler runHandler = adapter.createRunFileHandler(target, adapter.defaultScope(target));
            ((DBDataRunFileHandler<?>) runHandler).file(sqlFile.toFile());
            List<String> messages = new ArrayList<>();
            runHandler.setMessageHandler(messages::add);
            runHandler.doAction();
            String joined = String.join("\n", messages);
            assertFalse("运行历史 SQL 文件不能出现异常: " + joined,
                    joined.toLowerCase(Locale.ROOT).contains("exception"));
            assertTrue("运行 SQL 文件应完成: " + joined,
                    joined.contains("Run SQL File Finished"));

            assertEquals(2L, scalar(target, "SELECT COUNT(*) FROM `object_test`"));
            assertEquals("root two", String.valueOf(target.executeSingleSql(null, null,
                            "SELECT `name` FROM `object_test` WHERE `id` = 2")
                    .getRecords().getFirst().getValues().values().iterator().next()));
            // 带单引号的列名被规整为安全标识符，数据保持可读
            assertTrue(target.<DBColumn>selectColumns(
                            new cn.oyzh.fx.db.param.DBColumnSelectParam(null, null, "object_test")).stream()
                    .anyMatch(column -> "ACTIVE".equalsIgnoreCase(column.getName())));
            // 超长历史约束名规整到 64 字符内，外键仍保留
            var foreignKeys = target.selectForeignKeys(
                    new cn.oyzh.fx.db.param.DBForeignKeySelectParam(null, null, "object_test"));
            assertEquals(1, foreignKeys.size());
            String fkName = foreignKeys.getFirst().getName();
            assertTrue("外键约束名应不超过 64 字符: " + fkName, fkName.length() <= 64);
            assertTrue("外键名应基于规整后的名称: " + fkName,
                    fkName.toUpperCase(Locale.ROOT).contains("OBJECT_TEST_DEPT_LOOKUP"));
            assertFalse("外键名不应保留历史临时标记: " + fkName,
                    fkName.toUpperCase(Locale.ROOT).contains("EASYSHELL_NEW"));
            assertEquals("CASCADE", foreignKeys.getFirst().getDeletePolicy());
            assertTrue("历史 SQL 中的视图应恢复",
                    target.selectViewsSimple(null, null).stream()
                            .anyMatch(view -> "v1".equalsIgnoreCase(view.getName())));
            assertEquals(2L, scalar(target, "SELECT COUNT(*) FROM `v1`"));
        }
    }

    /**
     * 转储输出应规整历史超长约束名与带单引号的列名，并可连视图一起恢复到新库。
     */
    @Test
    public void dumpNormalizesLegacyNamesAndRestoresViews() throws Throwable {
        Path sourceFile = workDirectory.resolve("dump-legacy-source.accdb");
        Path dumpFile = workDirectory.resolve("dump-legacy.sql");
        String legacyFkName = "DL_CHILD_FK__EASYSHELL_NEW_37CCA318B4CB";
        assertTrue(legacyFkName.length() <= 64);
        ShellDataAdapter adapter;
        try (ShellAccessClient source = open(sourceFile)) {
            source.executeSqlSimple(null, null,
                    "CREATE TABLE dl_parent (id COUNTER PRIMARY KEY, name TEXT(20))");
            // 先写视图再建表，避免 Jackcess 写视图清缓存重载时 UCanAccess 重新生成外键名，
            // 以便转储读取到建表时的历史外键名并验证输出已规整
            source.executeSqlSimple(null, null, "CREATE VIEW dl_view AS SELECT id, code, name FROM dl_child");
            source.executeSqlSimple(null, null, "CREATE TABLE dl_child ("
                    + "id COUNTER PRIMARY KEY, parent_id LONG, code TEXT(20), name TEXT(20), "
                    + "CONSTRAINT `" + legacyFkName + "` FOREIGN KEY (parent_id) REFERENCES dl_parent (id) ON DELETE CASCADE)");
            source.executeSqlSimple(null, null, "CREATE INDEX `DL_CHILD_IDX_DL_CHILD_NAME` ON dl_child (name)");
            source.executeSqlSimple(null, null, "INSERT INTO dl_parent (name) VALUES ('p1')");
            source.executeSqlSimple(null, null, "INSERT INTO dl_child (parent_id, code, name) VALUES (1, 'c1', 'n1')");
            source.executeSqlSimple(null, null, "INSERT INTO dl_child (parent_id, code, name) VALUES (1, 'c2', 'n2')");

            adapter = ShellDataAdapters.of(source);
            String scope = adapter.defaultScope(source);
            DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(source, scope);
            dumpHandler.dumpFile(dumpFile.toFile())
                    .setTableName("dl_child")
                    .setDumpType((byte) 1)
                    .setDataType((byte) 0);
            dumpHandler.setMessageHandler(message -> {
            });
            dumpHandler.doAction();
            assertTrue("dump 文件不存在", Files.isRegularFile(dumpFile));
            String content = Files.readString(dumpFile, StandardCharsets.UTF_8);
            assertTrue("完整库转储应包含表结构: " + content, content.contains("CREATE TABLE `dl_child`"));
            assertFalse("转储应剥离历史超长外键约束标记: " + content,
                    content.toUpperCase(Locale.ROOT).contains("EASYSHELL_NEW"));
            assertTrue("转储应输出规整后的外键约束名: " + content,
                    content.contains("CONSTRAINT `DL_CHILD_FK` FOREIGN KEY"));
            assertTrue("完整库转储应包含视图: " + content,
                    content.contains("CREATE VIEW `dl_view`") || content.contains("CREATE VIEW \"dl_view\""));
        }

        Path targetFile = workDirectory.resolve("dump-legacy-target.accdb");
        try (ShellAccessClient target = open(targetFile)) {
            DataRunFileHandler runHandler = adapter.createRunFileHandler(target, adapter.defaultScope(target));
            ((DBDataRunFileHandler<?>) runHandler).file(dumpFile.toFile());
            List<String> messages = new ArrayList<>();
            runHandler.setMessageHandler(messages::add);
            runHandler.doAction();
            String joined = String.join("\n", messages);
            assertFalse("运行转储 SQL 不能出现异常: " + joined,
                    joined.toLowerCase(Locale.ROOT).contains("exception"));
            assertEquals(2L, scalar(target, "SELECT COUNT(*) FROM `dl_child`"));
            assertTrue("转储中的视图应恢复",
                    target.selectViewsSimple(null, null).stream()
                            .anyMatch(view -> "dl_view".equalsIgnoreCase(view.getName())));
            assertEquals(2L, scalar(target, "SELECT COUNT(*) FROM `dl_view`"));
        }
    }

    /**
     * 单表转储脚本应处理依赖该表的保存查询：重复执行时先删依赖视图再删表，恢复后重建视图
     */
    @Test
    public void singleTableDumpDropsAndRestoresDependentViews() throws Throwable {
        Path sourceFile = workDirectory.resolve("single-dump-source.accdb");
        Path dumpFile = workDirectory.resolve("single-dump.sql");
        ShellDataAdapter adapter;
        try (ShellAccessClient source = open(sourceFile)) {
            source.executeSqlSimple(null, null,
                    "CREATE TABLE sd_t (id COUNTER PRIMARY KEY, name TEXT(20))");
            source.executeSqlSimple(null, null, "CREATE TABLE sd_other (id COUNTER PRIMARY KEY)");
            source.executeSqlSimple(null, null, "INSERT INTO sd_t (name) VALUES ('a')");
            source.executeSqlSimple(null, null, "INSERT INTO sd_t (name) VALUES ('b')");
            createView(source, "sd_view", "SELECT id, name FROM sd_t");
            createView(source, "sd_view2", "SELECT id FROM sd_view");
            createView(source, "sd_other_view", "SELECT id FROM sd_other");
            adapter = ShellDataAdapters.of(source);
            DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(
                    source, adapter.defaultScope(source));
            dumpHandler.dumpFile(dumpFile.toFile()).setTableName("sd_t")
                    .setDumpType((byte) 2).setDataType((byte) 0);
            dumpHandler.setMessageHandler(message -> {
            });
            dumpHandler.doAction();
        }
        String content = Files.readString(dumpFile, StandardCharsets.UTF_8);
        assertTrue("单表转储应输出间接依赖视图删除: " + content,
                content.contains("DROP VIEW IF EXISTS `sd_view2`;"));
        assertTrue("单表转储应输出直接依赖视图删除: " + content,
                content.contains("DROP VIEW IF EXISTS `sd_view`;"));
        assertFalse("单表转储不应删除无关视图: " + content,
                content.contains("DROP VIEW IF EXISTS `sd_other_view`;"));
        int dropView2 = content.indexOf("DROP VIEW IF EXISTS `sd_view2`;");
        int dropView = content.indexOf("DROP VIEW IF EXISTS `sd_view`;");
        int dropTable = content.indexOf("DROP TABLE IF EXISTS `sd_t`;");
        assertTrue("删视图顺序应先删上层视图再删下层: " + content,
                dropView2 >= 0 && dropView2 < dropView);
        assertTrue("应先删依赖视图再删表: " + content, dropView < dropTable);
        assertTrue("表恢复后应重建依赖视图: " + content, content.contains("CREATE VIEW `sd_view`"));
        assertTrue("表恢复后应重建间接依赖视图: " + content, content.contains("CREATE VIEW `sd_view2`"));

        Path targetFile = workDirectory.resolve("single-dump-target.accdb");
        try (ShellAccessClient target = open(targetFile)) {
            target.executeSqlSimple(null, null,
                    "CREATE TABLE sd_t (id COUNTER PRIMARY KEY, name TEXT(20))");
            target.executeSqlSimple(null, null, "CREATE TABLE sd_other (id COUNTER PRIMARY KEY)");
            target.executeSqlSimple(null, null, "INSERT INTO sd_t (name) VALUES ('old')");
            createView(target, "sd_view", "SELECT id, name FROM sd_t");
            createView(target, "sd_view2", "SELECT id FROM sd_view");
            createView(target, "sd_other_view", "SELECT id FROM sd_other");
            runDumpSqlFile(adapter, target, dumpFile, "单表恢复");
            assertEquals(2L, scalar(target, "SELECT COUNT(*) FROM `sd_t`"));
            assertEquals(2L, scalar(target, "SELECT COUNT(*) FROM `sd_view`"));
            assertEquals(2L, scalar(target, "SELECT COUNT(*) FROM `sd_view2`"));
            assertTrue("无关视图不应被删除",
                    target.selectViewsSimple(null, null).stream()
                            .anyMatch(view -> "sd_other_view".equalsIgnoreCase(view.getName())));
        }
    }

    /**
     * 转储文件应可重复运行在已有同名对象（含外键/视图）的库上
     */
    @Test
    public void dumpSqlFileCanBeRerunOnExistingDatabase() throws Throwable {
        Path sourceFile = workDirectory.resolve("dump-rerun-source.accdb");
        Path dumpFile = workDirectory.resolve("dump-rerun.sql");
        ShellDataAdapter adapter;
        try (ShellAccessClient source = open(sourceFile)) {
            source.executeSqlSimple(null, null,
                    "CREATE TABLE rr_parent (id COUNTER PRIMARY KEY, name TEXT(20))");
            source.executeSqlSimple(null, null,
                    "CREATE TABLE rr_child (id COUNTER PRIMARY KEY, parent_id LONG, code TEXT(20), "
                            + "CONSTRAINT rr_child_fk FOREIGN KEY (parent_id) REFERENCES rr_parent (id) ON DELETE CASCADE)");
            source.executeSqlSimple(null, null, "CREATE VIEW rr_view AS SELECT id, code FROM rr_child");
            source.executeSqlSimple(null, null, "INSERT INTO rr_parent (name) VALUES ('p1')");
            source.executeSqlSimple(null, null, "INSERT INTO rr_child (parent_id, code) VALUES (1, 'c1')");
            source.executeSqlSimple(null, null, "INSERT INTO rr_child (parent_id, code) VALUES (1, 'c2')");
            adapter = ShellDataAdapters.of(source);
            DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(source, adapter.defaultScope(source));
            dumpHandler.dumpFile(dumpFile.toFile()).setDumpType((byte) 1).setDataType((byte) 0);
            dumpHandler.setMessageHandler(message -> {
            });
            dumpHandler.doAction();
        }
        String content = Files.readString(dumpFile, StandardCharsets.UTF_8);
        assertTrue("完整库转储应先删除视图: " + content, content.contains("DROP VIEW IF EXISTS `rr_view`;"));
        int childDrop = content.indexOf("DROP TABLE IF EXISTS `rr_child`;");
        int parentDrop = content.indexOf("DROP TABLE IF EXISTS `rr_parent`;");
        assertTrue("完整库转储应包含删表语句: " + content, childDrop >= 0 && parentDrop >= 0);
        assertTrue("删表应按外键依赖逆序（先删子表）: " + content, childDrop < parentDrop);

        Path targetFile = workDirectory.resolve("dump-rerun-target.accdb");
        try (ShellAccessClient target = open(targetFile)) {
            runDumpSqlFile(adapter, target, dumpFile, "首次恢复");
            assertEquals(2L, scalar(target, "SELECT COUNT(*) FROM `rr_child`"));
            // 修改目标库数据，验证二次运行转储会覆盖为源库状态
            target.executeSqlSimple(null, null, "INSERT INTO rr_child (parent_id, code) VALUES (1, 'extra')");
            assertEquals(3L, scalar(target, "SELECT COUNT(*) FROM `rr_child`"));

            runDumpSqlFile(adapter, target, dumpFile, "已有库二次恢复");
            assertEquals(2L, scalar(target, "SELECT COUNT(*) FROM `rr_child`"));
            assertEquals(1L, scalar(target, "SELECT COUNT(*) FROM `rr_parent`"));
            assertTrue("二次恢复后视图应重建",
                    target.selectViewsSimple(null, null).stream()
                            .anyMatch(view -> "rr_view".equalsIgnoreCase(view.getName())));
            assertEquals(2L, scalar(target, "SELECT COUNT(*) FROM `rr_view`"));
        }
    }

    private static void runDumpSqlFile(ShellDataAdapter adapter, ShellAccessClient client,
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

    private static int countOccurrences(String content, String token) {
        int count = 0;
        int index = 0;
        while ((index = content.indexOf(token, index)) >= 0) {
            count++;
            index += token.length();
        }
        return count;
    }
}
