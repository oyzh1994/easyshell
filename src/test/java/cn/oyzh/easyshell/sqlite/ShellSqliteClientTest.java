package cn.oyzh.easyshell.sqlite;

import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlite.object.SQLiteIndex;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.llm.LLMDBToolsUtil;
import cn.oyzh.easyshell.query.sqlite.ShellSQLiteExecuteResult;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.object.SQLiteDatabase;
import cn.oyzh.easyshell.sqlite.object.SQLiteFunction;
import cn.oyzh.easyshell.sqlite.object.SQLiteRecord;
import cn.oyzh.easyshell.sqlite.object.SQLiteRecordPrimaryKey;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.easyshell.sqlite.object.SQLiteView;
import cn.oyzh.easyshell.util.sqlite.ShellSqliteDataUtil;
import cn.oyzh.fx.db.DBRawQueryResults;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordProperty;
import org.junit.After;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.ResultSet;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;

/**
 * SQLite 客户端、元数据、SQL 与生命周期测试。
 *
 * @since 2026-11-03
 *
 * @author oyzh
 */
public class ShellSqliteClientTest {

    static {
        // 单个测试类运行时不会经过应用启动流程，需手动初始化 JDBC Provider
        try {
            Class.forName("cn.oyzh.easyshell.driver.ShellJdbcDriverContext");
        } catch (ClassNotFoundException ignored) {
        }
    }

    private Path workDirectory;

    /**
     * 清理测试环境
     *
     * @throws Exception 异常
     */
    @After
    public void tearDown() throws Exception {
        if (this.workDirectory != null && Files.exists(this.workDirectory)) {
            try (Stream<Path> paths = Files.walk(this.workDirectory)) {
                paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (Exception ignored) {
                    }
                });
            }
        }
    }

    /**
     * 测试创建OpenReopen
     *
     * @throws Throwable 异常
     */
    @Test
    public void testCreateOpenAndReopen() throws Throwable {
        Path file = this.path("lifecycle.db");
        ShellSqliteClient client = this.client(file, false, true);
        client.start();
        assertTrue(Files.isRegularFile(file));
        this.assertSuccess(client.executeSql("CREATE TABLE item (id INTEGER PRIMARY KEY, name TEXT)"));

        client.close();
        assertFalse(client.isConnected());
        client.start();
        assertTrue(client.isConnected());
        assertEquals(1, client.tableSize("main", null));
        assertEquals(2, client.selectColumns(new DBColumnSelectParam(null, null, "item")).size());
        client.close();

        ShellSqliteClient readOnly = this.client(file, true, false);
        readOnly.start();
        assertTrue(readOnly.isConnected());
        assertEquals(1, readOnly.<SQLiteTable>selectTables(null, null).size());
        DBQueryResults<?> failed = readOnly.executeSql("INSERT INTO item(name) VALUES('blocked')");
        assertFalse(failed.isSuccess());
        readOnly.close();
    }

    /**
     * 测试MetadataQuotedObjects
     *
     * @throws Throwable 异常
     */
    @Test
    public void testMetadataWithQuotedObjects() throws Throwable {
        Path file = this.path("metadata.db");
        ShellSqliteClient client = this.client(file, false, true);
        client.start();
        this.assertSuccess(client.executeSql(
                "CREATE TABLE \"order\" (\"select\" TEXT NOT NULL DEFAULT 'x', \"a\"\"b\" BLOB);"
                        + "CREATE VIEW \"view order\" AS SELECT \"select\" FROM \"order\";"));

        assertEquals(List.of("order"), client.<SQLiteTable>selectTables(null, null).stream().map(SQLiteTable::getName).toList());
        assertEquals(List.of("view order"), client.<SQLiteView>selectViews(null, null).stream().map(SQLiteView::getName).toList());
        assertEquals(1, client.tableSize("main", null));
        assertEquals(1, client.viewSize("main", null));
        assertNull(client.selectTable(client.tableParam(null, null, "view order")));
        assertNull(client.selectView(client.viewParam(null, null, "order")));
        List<SQLiteColumn> columns = client.selectColumns(new DBColumnSelectParam(null, null, "order"));
        assertEquals(2, columns.size());
        assertEquals("select", columns.get(0).getName());
        assertFalse(columns.get(0).isNullable());
        assertEquals("a\"b", columns.get(1).getName());
        assertNotNull(client.showCreate("order"));
        SQLiteDatabase database = client.database(client.defaultDatabaseName());
        assertNotNull(database);
        assertTrue(database.isForeignKeys());
        assertEquals(0, client.selectRowCount("order"));
        List<String> collations = client.selectCollations();
        assertTrue(collations.contains("BINARY"));
        assertTrue(collations.contains("NOCASE"));
        assertTrue(collations.contains("RTRIM"));
        assertEquals(collations.size(), collations.stream()
                .map(item -> item.toUpperCase(java.util.Locale.ROOT)).distinct().count());
        client.close();
    }

    /**
     * 测试查询结果EditingMetadata
     *
     * @throws Throwable 异常
     */
    @Test
    public void testQueryResultEditingMetadata() throws Throwable {
        Path file = this.path("query-editing.db");
        ShellSqliteClient client = this.client(file, false, true);
        client.start();
        this.assertSuccess(client.executeSql(
                "CREATE TABLE item (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, age INTEGER);"
                        + "CREATE TABLE typed_item (code TEXT PRIMARY KEY, value TEXT);"
                        + "CREATE VIEW item_view AS SELECT name FROM item;"
                        + "INSERT INTO item(name, age) VALUES('first', 18);"));

        ShellSQLiteExecuteResult allColumns = client.executeSingleSql(null, null, "SELECT * FROM item");
        assertTrue(allColumns.isUpdatable());
        assertTrue(allColumns.isFullColumn());
        assertEquals("main", allColumns.dbName());
        assertEquals("item", allColumns.tableName());
        assertNotNull(allColumns.getPrimaryKey());
        assertEquals("id", allColumns.getPrimaryKey().getName());
        assertTrue(allColumns.getPrimaryKey().isPrimaryKey());
        assertEquals("first", allColumns.getRecords().getFirst().getValue("name"));
        this.assertSuccess(client.executeSql(
                "CREATE TABLE jdbc_types (text_value VARCHAR(20), integer_value BIGINT, "
                        + "real_value DOUBLE, numeric_value DECIMAL(10,2), blob_value BLOB, "
                        + "date_value DATE, time_value TIME, datetime_value DATETIME, "
                        + "boolean_value BOOLEAN, json_value JSON);"));
        ShellSQLiteExecuteResult typedResult = client.executeSingleSql(null, null, "SELECT * FROM jdbc_types");
        assertEquals("VARCHAR", typedResult.getColumns().column("text_value").getType());
        assertEquals(Integer.valueOf(20), typedResult.getColumns().column("text_value").getSize());
        assertEquals("BIGINT", typedResult.getColumns().column("integer_value").getType());
        assertEquals("DOUBLE", typedResult.getColumns().column("real_value").getType());
        assertEquals("DECIMAL", typedResult.getColumns().column("numeric_value").getType());
        assertEquals("BLOB", typedResult.getColumns().column("blob_value").getType());
        assertEquals("DATE", typedResult.getColumns().column("date_value").getType());
        assertEquals("TIME", typedResult.getColumns().column("time_value").getType());
        assertEquals("DATETIME", typedResult.getColumns().column("datetime_value").getType());
        assertEquals("BOOLEAN", typedResult.getColumns().column("boolean_value").getType());
        assertEquals("JSON", typedResult.getColumns().column("json_value").getType());

        ShellSQLiteExecuteResult withoutPrimaryKey = client.executeSingleSql(null, null, "SELECT name FROM item");
        assertFalse(withoutPrimaryKey.isUpdatable());
        assertFalse(withoutPrimaryKey.isFullColumn());

        ShellSQLiteExecuteResult partialColumns = client.executeSingleSql(null, null, "SELECT id, name FROM item");
        assertTrue(partialColumns.isUpdatable());
        assertFalse(partialColumns.isFullColumn());

        ShellSQLiteExecuteResult nonAutoIncrementKey = client.executeSingleSql(null, null, "SELECT * FROM typed_item");
        assertTrue(nonAutoIncrementKey.isUpdatable());
        assertNotNull(nonAutoIncrementKey.getPrimaryKey());
        assertEquals("code", nonAutoIncrementKey.getPrimaryKey().getName());
        assertFalse(nonAutoIncrementKey.getPrimaryKey().isAutoIncrement());

        ShellSQLiteExecuteResult viewResult = client.executeSingleSql(null, null, "SELECT * FROM item_view");
        assertFalse(viewResult.isUpdatable());
        assertTrue(viewResult.isFullColumn());
        client.close();
    }

    /**
     * 测试视图RecordsAreReadonly
     *
     * @throws Throwable 异常
     */
    @Test
    public void testViewRecordsAreReadonly() throws Throwable {
        Path file = this.path("view-readonly.db");
        ShellSqliteClient client = this.client(file, false, true);
        client.start();
        try {
            this.assertSuccess(client.executeSql(
                    "CREATE TABLE item (id INTEGER PRIMARY KEY, name TEXT);"
                            + "INSERT INTO item(name) VALUES('view row'), (NULL), ('NULL');"
                            + "CREATE VIEW item_view AS SELECT id, name FROM item;"));

            DBRecordSelectParam<SQLiteColumn, SQLiteRecordPrimaryKey> viewParam = new DBRecordSelectParam<>("main", null);
            viewParam.setTableName("item_view");
            viewParam.setStart(0L);
            viewParam.setLimit(10L);
            List<SQLiteRecord> records = client.viewRecords(viewParam);
            assertEquals(3, records.size());
            SQLiteRecord record = records.stream()
                    .filter(item -> "view row".equals(item.getProperty("name").getValue()))
                    .findFirst()
                    .orElseThrow();
            assertTrue(record.getProperty("id").isReadonly());
            assertTrue(record.getProperty("name").isReadonly());
            assertEquals("view row", record.getProperty("name").getValue());
            assertFalse(record.getProperty("name").getValue() instanceof javafx.scene.Node);
            assertEquals(1, records.stream()
                    .filter(item -> item.getProperty("name").getValue() == null)
                    .count());
            assertEquals(1, records.stream()
                    .filter(item -> "NULL".equals(item.getProperty("name").getValue()))
                    .count());
        } finally {
            client.close();
        }
    }

    /**
     * 测试GeneratedColumnsAreReadonlyIn表查询Results
     *
     * @throws Throwable 异常
     */
    @Test
    public void testGeneratedColumnsAreReadonlyInTableAndQueryResults() throws Throwable {
        Path file = this.path("generated-readonly.db");
        ShellSqliteClient client = this.client(file, false, true);
        client.start();
        try {
            this.assertSuccess(client.executeSql(
                    "CREATE TABLE item (id INTEGER PRIMARY KEY, price REAL, "
                            + "total REAL GENERATED ALWAYS AS (price * 2) VIRTUAL);"
                            + "INSERT INTO item(price) VALUES(12.5);"));

            DBRecordSelectParam<SQLiteColumn, SQLiteRecordPrimaryKey> param = new DBRecordSelectParam<>("main", null);
            param.setDbName("main");
            param.setTableName("item");
            param.setStart(0L);
            param.setLimit(10L);
            SQLiteRecord tableRecord = client.selectRecords(param).getFirst();
            DBRecordProperty price = tableRecord.getProperty("price");
            DBRecordProperty total = tableRecord.getProperty("total");
            assertFalse(price.isReadonly());
            assertTrue(total.isReadonly());
            assertFalse(total.getValue() instanceof javafx.scene.Node);

            ShellSQLiteExecuteResult result = client.executeSingleSql(null, null, "SELECT * FROM item");
            assertTrue(result.getColumns().column("total").isGenerated());
            SQLiteRecord queryRecord = result.getRecords().getFirst();
            DBRecordProperty queryPrice = queryRecord.getProperty("price");
            DBRecordProperty queryTotal = queryRecord.getProperty("total");
            assertFalse(queryPrice.isReadonly());
            assertTrue(queryTotal.isReadonly());
            assertFalse(queryTotal.getValue() instanceof javafx.scene.Node);
        } finally {
            client.close();
        }
    }

    /**
     * 测试表视图信息Metadata
     *
     * @throws Throwable 异常
     */
    @Test
    public void testTableAndViewInfoMetadata() throws Throwable {
        Path file = this.path("object-info.db");
        ShellSqliteClient client = this.client(file, false, true);
        client.start();
        this.assertSuccess(client.executeSql(
                "CREATE TABLE report (id INTEGER PRIMARY KEY, amount REAL, "
                        + "total REAL GENERATED ALWAYS AS (amount * 2) VIRTUAL, "
                        + "CONSTRAINT amount_positive CHECK (amount >= 0)) WITHOUT ROWID; "
                        + "CREATE VIEW report_view AS SELECT id, total FROM report;"));

        SQLiteTable table = client.selectTable(client.tableParam(null, null, "report"));
        assertNotNull(table);
        assertEquals("report", table.getName());
        assertEquals("table", table.getType());
        assertTrue(table.isWithoutRowid());
        assertFalse(table.isStrict());
        assertEquals(3, table.getColumns().size());
        assertTrue(table.getConstraints().contains("CONSTRAINT amount_positive CHECK"));
        assertEquals(3, client.selectColumns(new DBColumnSelectParam(null, null, table.getName())).size());
        assertEquals(0, client.selectRowCount(table.getName()));
        assertNotNull(client.showCreate(table.getName()));

        SQLiteView view = client.selectView(client.viewParam(null, null, "report_view"));
        assertNotNull(view);
        assertEquals("report_view", view.getName());
        assertEquals("SELECT id, total FROM report", view.getDefinition());
        assertEquals(2, client.selectColumns(new DBColumnSelectParam(null, null, view.getName())).size());
        assertEquals("CREATE VIEW report_view AS SELECT id, total FROM report", client.showCreate(view.getName()));

        List<SQLiteFunction> functions = client.<SQLiteFunction>selectFunctions(null, null);
        assertFalse(functions.isEmpty());
        SQLiteFunction function = functions.stream()
                .filter(item -> "abs".equals(item.getName()))
                .findFirst()
                .orElse(functions.getFirst());
        assertNotNull(function.getName());
        assertEquals(SQLiteFunction.KIND_BUILTIN, function.getKind());
        assertEquals(1, function.getArgumentCount());
        assertTrue(function.isDeterministic());
        assertFalse(function.isDirectOnly());
        assertFalse(function.isFinalFunction());
        client.close();
    }

    /**
     * 测试SQLTransactionResults
     *
     * @throws Throwable 异常
     */
    @Test
    public void testSqlTransactionAndResults() throws Throwable {
        Path file = this.path("sql.db");
        ShellSqliteClient client = this.client(file, false, true);
        client.start();
        this.assertSuccess(client.executeSql("CREATE TABLE item (id INTEGER PRIMARY KEY, name TEXT, data BLOB)"));
        DBQueryResults<ShellSQLiteExecuteResult> explain = client.explainSql("SELECT * FROM item WHERE id = 1");
        assertTrue(explain.getErrMsg(), explain.isSuccess());
        assertFalse(explain.getResults().isEmpty());
        assertFalse(explain.getResults().getFirst().getColumns().isEmpty());

        DBQueryResults<?> rolledBack = client.executeSql(
                "INSERT INTO item(name) VALUES('rollback'); INSERT INTO missing VALUES(1)");
        assertFalse(rolledBack.isSuccess());
        assertEquals(0, client.selectRowCount("item"));

        DBQueryResults<?> committed = client.executeSql(
                "INSERT INTO item(name,data) VALUES('中文', X'00FF');"
                        + "INSERT INTO item(name,data) VALUES(NULL, NULL);"
                        + "SELECT * FROM item ORDER BY id");
        assertTrue(committed.isSuccess());
        assertEquals(3, committed.getResults().size());
        ShellSQLiteExecuteResult result = (ShellSQLiteExecuteResult) committed.getResults().get(2);
        assertEquals(2, result.getCount());
        assertEquals("中文", result.getRecords().getFirst().getValue("name"));
        assertArrayEquals(new byte[]{0, (byte) 0xFF}, (byte[]) result.getRecords().getFirst().getValue("data"));
        assertTrue(LLMDBToolsUtil.format(committed).contains("name"));
        assertTrue(LLMDBToolsUtil.format(committed).contains("中文"));
        ShellSqliteLLMTools llmTools = new ShellSqliteLLMTools();
        llmTools.setClient(client);
        assertTrue(llmTools.executeSql("SELECT name FROM item WHERE id = 1").contains("中文"));
        String raw = llmTools.executeSqlRaw("SELECT name, data FROM item WHERE id = 1");
        assertTrue(raw.contains("\"resultSets\""));
        assertTrue(raw.contains("中文"));
        assertTrue(raw.contains("\"encoding\":\"base64\""));
        llmTools.close();
        assertEquals("NULL", ShellSqliteHelper.displayValue(result.getRecords().get(1).getValue("name")));

        DBQueryResults<?> explicit = client.executeSql(
                "BEGIN; INSERT INTO item(name) VALUES('explicit'); COMMIT;");
        assertTrue(explicit.isSuccess());
        assertEquals(3, client.selectRowCount("item"));

        DBQueryResults<?> savepoint = client.executeSql(
                "SAVEPOINT s1; INSERT INTO item(name) VALUES('savepoint rollback'); "
                        + "ROLLBACK TO s1; INSERT INTO item(name) VALUES('savepoint commit'); RELEASE s1; COMMIT;");
        assertTrue(savepoint.isSuccess());
        assertEquals(4, client.selectRowCount("item"));
        client.close();
    }

    /**
     * 测试RawResults错误Paths
     *
     * @throws Throwable 异常
     */
    @Test
    public void testRawResultsAndErrorPaths() throws Throwable {
        Path file = this.path("raw.db");
        ShellSqliteClient client = this.client(file, false, true);
        client.start();
        this.assertSuccess(client.executeSql("CREATE TABLE item (id INTEGER PRIMARY KEY)"));
        try (DBRawQueryResults raw = client.executeSqlRaw("main", "SELECT 1 AS value")) {
            assertEquals(1, raw.getResultSets().size());
            ResultSet resultSet = raw.getResultSets().getFirst();
            assertTrue(resultSet.next());
            assertEquals(1, resultSet.getInt("value"));
        }

        DBQueryResults<?> invalid = client.executeSql("SELECT * FROM");
        assertFalse(invalid.isSuccess());
        assertNotNull(invalid.getErrMsg());
        client.close();

        try {
            this.client(this.path("missing.db"), false, false).start();
            fail("Missing database must fail");
        } catch (ShellException expected) {
            assertTrue(expected.getMessage().contains("does not exist"));
        }

        Path corrupt = this.path("corrupt.db");
        Files.writeString(corrupt, "not a sqlite database");
        try {
            ShellSqliteClient corruptClient = this.client(corrupt, true, false);
            corruptClient.start();
            fail("Corrupt database must fail");
        } catch (ShellException expected) {
            assertTrue(expected.getMessage().contains("not a database"));
        }
    }

    /**
     * 测试EnvironmentValidationTransaction控件
     */
    @Test
    public void testEnvironmentValidationAndTransactionControl() {
        ShellSqliteConnConfig config = new ShellSqliteConnConfig();
        config.setHost(Path.of("data", "sample.db").toString());
        config.setReadOnly(true);
        config.setCreateIfMissing(false);
        config.setBusyTimeout(2500);
        assertEquals(Path.of("data", "sample.db").toAbsolutePath().normalize(), config.resolveFilePath());
        assertTrue(config.isReadOnly());
        assertEquals(2500, config.getBusyTimeout());

        assertEquals("NORMAL", ShellSqliteHelper.parseEnvironment("synchronous=NORMAL").getProperty("synchronous"));
        assertTrue(ShellSqliteHelper.environmentBoolean("createIfMissing=1", "createIfMissing", false));
        assertFalse(ShellSqliteHelper.environmentBoolean(
                ShellSqliteHelper.setEnvironmentValue("createIfMissing=1", "createIfMissing", "false"),
                "createIfMissing", true));
        assertTrue(ShellSqliteHelper.isTransactionControl("BEGIN"));
        assertEquals("BEGIN", ShellSqliteHelper.transactionCommand("-- comment\nBEGIN"));
        assertEquals("ROLLBACK_TO", ShellSqliteHelper.transactionCommand("ROLLBACK TO savepoint_1"));
        assertFalse(ShellSqliteHelper.isTransactionControl("BEGINNING"));
        assertTrue(ShellSqliteHelper.isTransactionControl("SAVEPOINT s1"));
        assertFalse(ShellSqliteHelper.isTransactionControl("SELECT 1"));
        assertTrue(ShellSqliteHelper.isForeignKeysPragma("PRAGMA foreign_keys=OFF"));
        assertTrue(ShellSqliteHelper.isForeignKeysPragma("-- comment\nPRAGMA foreign_keys = ON"));
        assertFalse(ShellSqliteHelper.isForeignKeysPragma("PRAGMA foreign_keys_enable=OFF"));
        assertFalse(ShellSqliteHelper.isForeignKeysPragma("SELECT 1"));
        try {
            ShellSqliteHelper.parseEnvironment("invalid");
            fail("Invalid environment must fail");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("Invalid SQLite environment"));
        }
    }

    /**
     * 测试ExplicitTransactionLifecycleRestores连接状态
     *
     * @throws Throwable 异常
     */
    @Test
    public void testExplicitTransactionLifecycleRestoresConnectionState() throws Throwable {
        Path file = this.path("explicit-state.db");
        ShellSqliteClient client = this.client(file, false, true);
        client.start();
        this.assertSuccess(client.executeSql("CREATE TABLE item (id INTEGER PRIMARY KEY)"));

        this.assertSuccess(client.executeSql("-- comment\nBEGIN; INSERT INTO item DEFAULT VALUES;"));
        assertFalse(client.getConnManager().getServerConnection().getAutoCommit());
        this.assertSuccess(client.executeSql("COMMIT"));
        assertTrue(client.getConnManager().getServerConnection().getAutoCommit());

        this.assertSuccess(client.executeSql("BEGIN; INSERT INTO item DEFAULT VALUES;"));
        assertFalse(client.getConnManager().getServerConnection().getAutoCommit());
        DBQueryResults<?> failed = client.executeSql("INSERT INTO missing VALUES(1)");
        assertFalse(failed.isSuccess());
        assertTrue(client.getConnManager().getServerConnection().getAutoCommit());
        assertEquals(1, client.selectRowCount("item"));
        client.close();
    }

    /**
     * 测试表LifecycleOperationsClone
     *
     * @throws Throwable 异常
     */
    @Test
    public void testTableLifecycleOperationsAndClone() throws Throwable {
        Path file = this.path("table-lifecycle.db");
        ShellSqliteClient client = this.client(file, false, true);
        client.start();
        this.assertSuccess(client.executeSql(
                "CREATE TABLE item (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT DEFAULT 'default', data BLOB);"
                        + "CREATE INDEX idx_item_name ON item(name);"
                        + "INSERT INTO item(name) VALUES ('one');"));

        client.renameTable(new DBRenameParam(null, null, "item", "renamed"));
        assertNotNull(client.selectTable(client.tableParam(null, null, "renamed")));
        assertTrue(client.showCreate("idx_item_name").contains("renamed"));

        client.clearTable(client.table(null, null, "renamed"));
        assertEquals(0, client.selectRowCount("renamed"));
        client.executeSqlSimple(null, null, "DELETE FROM sqlite_sequence WHERE name = 'renamed'");
        client.executeSqlSimple(null, null, "INSERT INTO renamed(name) VALUES ('before truncate')");
        client.truncateTable(client.table(null, null, "renamed"));
        assertEquals(0, client.selectRowCount("renamed"));
        client.executeSqlSimple(null, null, "INSERT INTO renamed(name) VALUES ('after truncate')");
        List<Map<String, Object>> records = client.selectRecords(
                null, null, "renamed", client.selectColumns(new DBColumnSelectParam(null, null, "renamed")), 0, 10);
        assertEquals(1, records.size());
        assertEquals(1L, ((Number) records.getFirst().get("id")).longValue());
        assertEquals(1, client.selectRowCount("renamed", "name LIKE 'after%'"));
        assertEquals(1, client.selectRecords(null, null, "renamed", client.selectColumns(new DBColumnSelectParam(null, null, "renamed")),
                0, 10, "name LIKE 'after%'").size());

        client.cloneTable(new DBCloneParam(null, null, "renamed", "renamed_empty", false));
        assertEquals(0, client.selectRowCount("renamed_empty"));
        client.cloneTable(new DBCloneParam(null, null, "renamed", "renamed_copy", true));
        assertEquals(1, client.selectRowCount("renamed_copy"));
        assertEquals(1, client.selectIndexes(client.indexesParam("main", null, null)).stream()
                .filter(index -> "renamed_copy".equalsIgnoreCase(index.getTableName()))
                .count());

        client.dropTable(client.table(null, null, "renamed_copy"));
        assertNull(client.selectTable(client.tableParam(null, null, "renamed_copy")));
        client.dropTable(client.table(null, null, "renamed_empty"));
        assertNull(client.selectTable(client.tableParam(null, null, "renamed_empty")));
        client.close();
    }

    /**
     * 测试视图LifecyclePreservesTriggerDependencies
     *
     * @throws Throwable 异常
     */
    @Test
    public void testViewLifecyclePreservesTriggerAndDependencies() throws Throwable {
        Path file = this.path("view-lifecycle.db");
        ShellSqliteClient client = this.client(file, false, true);
        client.start();
        this.assertSuccess(client.executeSql(
                "CREATE TABLE item (id INTEGER PRIMARY KEY, name TEXT);"
                        + "CREATE VIEW item_view AS SELECT id, name FROM item;"
                        + "CREATE VIEW item_view_dependent AS SELECT name FROM item_view;"
                        + "CREATE TRIGGER item_view_insert INSTEAD OF INSERT ON item_view "
                        + "BEGIN INSERT INTO item(name) VALUES (NEW.name); END;"
                        + "CREATE TRIGGER item_view_dependent_insert INSTEAD OF INSERT ON item_view_dependent "
                        + "BEGIN INSERT INTO item(name) VALUES (NEW.name); END;"));

        client.renameView(new DBRenameParam(null, null, "item_view", "renamed_view"));
        assertNull(client.selectView(client.viewParam(null, null, "item_view")));
        assertNotNull(client.selectView(client.viewParam(null, null, "renamed_view")));
        assertTrue(client.showCreate("item_view_dependent").contains("renamed_view"));
        assertTrue(client.showCreate("item_view_insert").contains("ON renamed_view"));
        assertTrue(client.showCreate("item_view_dependent_insert").contains("ON item_view_dependent"));
        client.executeSqlSimple(null, null, "INSERT INTO renamed_view(name) VALUES ('through trigger')");
        assertEquals(1, client.selectRowCount("item"));

        client.cloneView(new DBCloneParam(null, null, "renamed_view", "renamed_view_copy", false));
        assertNotNull(client.selectView(client.viewParam(null, null, "renamed_view_copy")));
        SQLiteView dropTarget = new SQLiteView();
        dropTarget.setDbName("main");
        dropTarget.setName("renamed_view_copy");
        client.dropView(dropTarget);
        assertNull(client.selectView(client.viewParam(null, null, "renamed_view_copy")));
        client.close();
    }

    /**
     * 测试Empty字符串NullBlobDefaultsRemainDistinct
     *
     * @throws Throwable 异常
     */
    @Test
    public void testEmptyStringNullBlobAndDefaultsRemainDistinct() throws Throwable {
        Path file = this.path("record-values.db");
        ShellSqliteClient client = this.client(file, false, true);
        client.start();
        this.assertSuccess(client.executeSql(
                "CREATE TABLE value_item (id INTEGER PRIMARY KEY, name TEXT DEFAULT 'fallback', "
                        + "empty_text TEXT, nullable_text TEXT, data BLOB)"));
        List<SQLiteColumn> columns = client.selectColumns(new DBColumnSelectParam(null, null, "value_item"));
        String insert = ShellSqliteDataUtil.toInsertSql("value_item", columns, List.of(Map.of(
                "name", "",
                "empty_text", "",
                "nullable_text", "NULL",
                "data", new byte[]{0, (byte) 0xFF}
        ))).getFirst();
        assertTrue(insert.contains("\"name\""));
        client.executeSqlSimple(null, null, insert);
        Map<String, Object> record = client.selectRecords(null, null, "value_item", columns, 0, 1).getFirst();
        assertEquals("", record.get("name"));
        assertEquals("", record.get("empty_text"));
        assertEquals("NULL", record.get("nullable_text"));
        assertArrayEquals(new byte[]{0, (byte) 0xFF}, (byte[]) record.get("data"));

        String defaults = ShellSqliteDataUtil.toInsertSql(
                "value_item", columns, List.of(new java.util.HashMap<>())).getFirst();
        assertEquals("INSERT INTO \"value_item\" DEFAULT VALUES;", defaults);
        client.executeSqlSimple(null, null, defaults);
        List<Map<String, Object>> rows = client.selectRecords(null, null, "value_item", columns, 0, 10);
        assertEquals("fallback", rows.get(1).get("name"));
        assertNotNull(rows.get(1).get("id"));
        client.close();
    }

    /**
     * 获取客户端
     *
     * @param file 文件
     * @param readOnly 读取Only
     * @param createIfMissing 创建IfMissing
     * @return 处理结果
     */
    private ShellSqliteClient client(Path file, boolean readOnly, boolean createIfMissing) {
        ShellConnect connect = new ShellConnect();
        connect.setName(file.getFileName().toString());
        connect.setType(ShellPrototype.SQLITE);
        connect.setOsType(ShellPrototype.SQLITE);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setReadonly(readOnly);
        connect.setEnvironment("journal_mode=DELETE\nforeign_keys=1\nsynchronous=NORMAL\ncreateIfMissing="
                + createIfMissing + "\n");
        return new ShellSqliteClient(connect);
    }

    /**
     * 获取路径
     *
     * @param name 名称
     * @return 处理结果
     * @throws Exception 异常
     */
    private Path path(String name) throws Exception {
        if (this.workDirectory == null) {
            this.workDirectory = Files.createTempDirectory("easyshell-sqlite-test-");
        }
        return this.workDirectory.resolve(name);
    }

    /**
     * 断言Success
     *
     * @param results 参数
     */
    private void assertSuccess(DBQueryResults<?> results) {
        assertNotNull(results);
        assertTrue(results.getErrMsg(), results.isSuccess());
    }
}
