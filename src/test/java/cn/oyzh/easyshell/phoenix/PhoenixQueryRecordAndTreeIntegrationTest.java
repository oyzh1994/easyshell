package cn.oyzh.easyshell.phoenix;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.db.info.ShellInfoTable;
import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.easyshell.db.query.ShellQueryTargets;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.phoenix.object.PhoenixColumn;
import cn.oyzh.easyshell.phoenix.object.PhoenixIndex;
import cn.oyzh.easyshell.phoenix.object.PhoenixRecord;
import cn.oyzh.easyshell.phoenix.object.PhoenixRecordPrimaryKey;
import cn.oyzh.easyshell.phoenix.object.PhoenixSchema;
import cn.oyzh.easyshell.phoenix.object.PhoenixSequence;
import cn.oyzh.easyshell.phoenix.object.PhoenixTable;
import cn.oyzh.easyshell.phoenix.object.PhoenixView;
import cn.oyzh.easyshell.query.phoenix.ShellPhoenixExecuteResult;
import cn.oyzh.easyshell.query.phoenix.ShellPhoenixQueryEditor;
import cn.oyzh.easyshell.query.phoenix.ShellPhoenixQueryUtil;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.phoenix.ShellPhoenixTreeView;
import cn.oyzh.easyshell.trees.phoenix.root.ShellPhoenixRootTreeItem;
import cn.oyzh.easyshell.trees.phoenix.schema.ShellPhoenixSchemaTreeItem;
import cn.oyzh.easyshell.trees.phoenix.table.ShellPhoenixTableTreeItem;
import cn.oyzh.easyshell.trees.phoenix.view.ShellPhoenixViewTreeItem;
import cn.oyzh.easyshell.util.phoenix.ShellPhoenixColumnUtil;
import cn.oyzh.easyshell.util.phoenix.ShellPhoenixConditionUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;

import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import javafx.application.Platform;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * Phoenix 查询目标、查询结果记录、记录类型、树节点信息页与补全索引的真库集成测试。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class PhoenixQueryRecordAndTreeIntegrationTest {

    private static final String SCH = "PHX_QR";

    private static final String TABLE = "t_qr_type";

    private static final String VIEW = "v_qr_type";

    private static ShellPhoenixClient client;

    @BeforeClass
    public static void setUpClass() throws Throwable {
        startJavaFx();
        ShellJdbcDriverContext.initialize();
        ShellPhoenixColumnUtil.init();
        ShellPhoenixConditionUtil.ensureRegistered();
        ShellConnect connect = new ShellConnect();
        connect.setId("phoenix-query-" + UUID.randomUUID());
        connect.setType(ShellPrototype.PHOENIX);
        connect.setOsType(ShellPrototype.PHOENIX);
        connect.setHost("127.0.0.1:18765");
        connect.setUser("phoenix");
        connect.setPassword("");
        connect.setConnectTimeOut(15);
        ShellDBProviderConfig.select(connect, "phoenix-jdbc", "6.0.0", "remote");
        client = new ShellPhoenixClient(connect);
        client.start(15000);
        cleanup();
        client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + SCH + "\"");
        client.executeSqlSimple(null, SCH, "CREATE TABLE \"" + SCH + "\".\"" + TABLE + "\" ("
                + "\"id\" INTEGER PRIMARY KEY, \"tag\" VARCHAR(64), \"amount\" DECIMAL(10, 2), \"flag\" BOOLEAN, "
                + "\"born\" DATE, \"created\" TIMESTAMP, \"nums\" INTEGER ARRAY, \"payload\" VARBINARY)");
        client.executeSqlSimple(null, SCH, "UPSERT INTO \"" + SCH + "\".\"" + TABLE
                + "\" (\"id\", \"tag\", \"amount\", \"flag\", \"born\", \"created\", \"nums\", \"payload\") VALUES "
                + "(1, 'alpha', 12.34, true, DATE '2024-02-03', TIMESTAMP '2024-02-03 04:05:06', ARRAY[1,2], X'0AFF')");
        client.executeSqlSimple(null, SCH, "UPSERT INTO \"" + SCH + "\".\"" + TABLE
                + "\" (\"id\", \"tag\", \"amount\", \"flag\") VALUES (2, 'beta', 56.78, false)");
        client.executeSqlSimple(null, SCH, "CREATE VIEW \"" + SCH + "\".\"" + VIEW
                + "\" AS SELECT * FROM \"" + SCH + "\".\"" + TABLE + "\"");
    }

    private static void cleanup() {
        try {
            client.executeSqlSimple(null, null, "DROP VIEW IF EXISTS \"" + SCH + "\".\"" + VIEW + "\"");
        } catch (Exception ignored) {
        }
        for (String suffix : new String[]{"t_tree_q", "t_lifecycle"}) {
            try {
                client.executeSqlSimple(null, null, "DROP TABLE IF EXISTS \"" + SCH + "\".\"" + suffix + "\"");
            } catch (Exception ignored) {
            }
        }
        try {
            client.executeSqlSimple(null, null, "DROP TABLE IF EXISTS \"" + SCH + "\".\"" + TABLE + "\"");
        } catch (Exception ignored) {
        }
        try {
            client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCH + "\"");
        } catch (Exception ignored) {
        }
    }

    @AfterClass
    public static void tearDownClass() {
        if (client != null) {
            try {
                cleanup();
            } catch (Exception ignored) {
            }
            try {
                client.close();
            } catch (Exception ignored) {
            }
        }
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
    public void q01QueryExecutionResultClassificationAndUpdateDelete() {
        DBQueryResults<? extends DBQueryResult> results = client.executeSql(null, SCH,
                "SELECT \"id\", \"tag\", \"amount\", \"flag\", \"born\", \"created\", \"nums\", \"payload\" FROM \""
                        + SCH + "\".\"" + TABLE + "\" ORDER BY \"id\"");
        assertTrue(results.isSuccess());
        assertEquals(1, results.getResults().size());
        ShellPhoenixExecuteResult result = (ShellPhoenixExecuteResult) results.getResults().getFirst();
        assertNotNull(result.getColumns());
        assertNotNull(result.getRecords());
        assertEquals(2, result.getRecords().size());
        assertEquals(8, result.getColumns().size());
        assertEquals("INTEGER", result.getColumns().column("id").getType().toUpperCase());
        assertEquals("VARCHAR", result.getColumns().column("tag").getType().toUpperCase());
        assertTrue(result.getColumns().column("amount").getType().toUpperCase().startsWith("DECIMAL"));
        assertEquals("BOOLEAN", result.getColumns().column("flag").getType().toUpperCase());
        assertEquals("DATE", result.getColumns().column("born").getType().toUpperCase());
        assertTrue(result.getColumns().column("created").getType().toUpperCase().startsWith("TIMESTAMP"));
        assertTrue(result.getColumns().column("nums").getType().toUpperCase().contains("ARRAY"));
        assertEquals("VARBINARY", result.getColumns().column("payload").getType().toUpperCase());
        assertTrue("query result must be updatable", result.isUpdatable());
        assertNotNull("query result must expose primary key", result.getPrimaryKey());
        assertEquals("id", result.getPrimaryKey().getName());
        assertEquals(SCH, result.schema());
        assertEquals(TABLE, result.tableName());

        PhoenixRecord row = result.getRecords().stream()
                .filter(r -> "1".equals(String.valueOf(r.getValue("id")))).findFirst().orElseThrow();
        row.putValue("amount", new BigDecimal("100.50")).setChanged(true);
        row.putValue("tag", "updated").setChanged(true);
        DBRecordData changed = row.getChangedRecordData();
        assertFalse(changed.isEmpty());
        PhoenixRecordPrimaryKey rowKey = (PhoenixRecordPrimaryKey) ShellRecordTargets.createKey(result.getPrimaryKey(), row);
        DBRecordUpdateParam<PhoenixRecordPrimaryKey> update = new DBRecordUpdateParam<>(null, result.schema());
        update.setTableName(result.tableName());
        update.setPrimaryKey(rowKey);
        update.setUpdateRecord(changed);
        assertEquals(1L, client.updateRecord(update));
        assertEquals("100.5", client.queryString(null, SCH,
                "SELECT \"amount\" FROM \"" + SCH + "\".\"" + TABLE + "\" WHERE \"id\" = 1"));
        assertEquals("updated", client.queryString(null, SCH,
                "SELECT \"tag\" FROM \"" + SCH + "\".\"" + TABLE + "\" WHERE \"id\" = 1"));

        List<PhoenixColumn> columns = client.selectColumns(new DBColumnSelectParam(null, SCH, TABLE));
        PhoenixRecord newRecord = new PhoenixRecord(new ArrayList<>(columns));
        newRecord.putValue("id", 3);
        newRecord.putValue("tag", "gamma");
        newRecord.putValue("amount", new BigDecimal("9.99"));
        newRecord.putValue("flag", false);
        PhoenixRecordPrimaryKey key = new PhoenixRecordPrimaryKey();
        key.init(columns.stream().filter(c -> "id".equalsIgnoreCase(c.getName())).findFirst().orElseThrow(), newRecord);
        DBRecordInsertParam<PhoenixRecordPrimaryKey> insert = new DBRecordInsertParam<>(null, SCH);
        insert.setTableName(TABLE);
        insert.setRecord(newRecord.getRecordData());
        insert.setPrimaryKey(key);
        assertEquals(1L, client.insertRecord(insert));
        assertEquals("1", client.queryString(null, SCH,
                "SELECT COUNT(*) FROM \"" + SCH + "\".\"" + TABLE + "\" WHERE \"id\" = 3"));

        DBRecordDeleteParam<PhoenixRecordPrimaryKey> delete = new DBRecordDeleteParam<>(null, SCH);
        delete.setTableName(TABLE);
        delete.setPrimaryKey(key);
        assertEquals(1L, client.deleteRecord(delete));
        assertEquals("0", client.queryString(null, SCH,
                "SELECT COUNT(*) FROM \"" + SCH + "\".\"" + TABLE + "\" WHERE \"id\" = 3"));

        // DML 不得被识别为查询结果（列必须为空）
        DBQueryResults<? extends DBQueryResult> dml = client.executeSql(null, SCH,
                "UPSERT INTO \"" + SCH + "\".\"" + TABLE + "\" (\"id\", \"tag\") VALUES (4, 'delta')");
        assertTrue(dml.isSuccess());
        if (!dml.getResults().isEmpty()) {
            assertTrue(dml.getResults().getFirst().getColumns() == null
                    || dml.getResults().getFirst().getColumns().isEmpty());
        }
        assertTrue(client.explainSql(null, SCH, "SELECT * FROM \"" + SCH + "\".\"" + TABLE + "\"").isSuccess());
    }

    @Test
    public void q02RecordTypesTargetsAndTemporalArrayUpdate() {
        assertTrue(ShellRecordTargets.createRecord(DBDialect.PHOENIX, List.of()) instanceof PhoenixRecord);

        List<PhoenixColumn> columns = client.selectColumns(new DBColumnSelectParam(null, SCH, TABLE));
        PhoenixRecord record = new PhoenixRecord(new ArrayList<>(columns));
        PhoenixRecordPrimaryKey key = new PhoenixRecordPrimaryKey();
        record.putValue("id", 1);
        key.init(columns.stream().filter(c -> "id".equalsIgnoreCase(c.getName())).findFirst().orElseThrow(), record);
        DBRecordData changed = new DBRecordData();
        changed.put(columns.stream().filter(c -> "id".equalsIgnoreCase(c.getName())).findFirst().orElseThrow(), 1);
        changed.put(columns.stream().filter(c -> "created".equalsIgnoreCase(c.getName())).findFirst().orElseThrow(),
                Timestamp.valueOf(LocalDateTime.of(2026, 8, 2, 9, 30)));
        changed.put(columns.stream().filter(c -> "born".equalsIgnoreCase(c.getName())).findFirst().orElseThrow(),
                Date.valueOf(LocalDate.of(2026, 8, 3)));
        DBRecordUpdateParam<PhoenixRecordPrimaryKey> update = new DBRecordUpdateParam<>(null, SCH);
        update.setTableName(TABLE);
        update.setPrimaryKey(key);
        update.setUpdateRecord(changed);
        assertEquals(1L, client.updateRecord(update));

        DBRecordSelectParam<PhoenixColumn, PhoenixRecordPrimaryKey> select = new DBRecordSelectParam<>(null, SCH);
        select.setTableName(TABLE);
        select.setPrimaryKey(key);
        select.setColumns(columns);
        PhoenixRecord updated = client.selectRecord(select);
        assertNotNull(updated);
        assertEquals(LocalDateTime.of(2026, 8, 2, 9, 30), ((Timestamp) updated.getValue("created")).toLocalDateTime());
        assertEquals("2026-08-03", String.valueOf(updated.getValue("born")).substring(0, 10));
    }

    @Test
    public void q03TableTargetAndViewTargetCapabilities() {
        PhoenixTable table = (PhoenixTable) client.selectTable(tableParam(SCH, TABLE));
        assertNotNull(table);
        PhoenixView view = (PhoenixView) client.selectView(viewParam(SCH, VIEW));
        assertNotNull(view);
        assertEquals(SCH, table.getSchema());
        assertEquals(SCH, view.getSchema());
        assertNotNull(client.showCreateTable(table));
        assertNotNull(client.showCreateView(view));
    }

    @Test
    public void q04QueryTargetSchemaScopeAndQuerySave() {
        AtomicReference<ShellPhoenixTreeView> treeRef = new AtomicReference<>();
        AtomicReference<ShellPhoenixRootTreeItem> rootRef = new AtomicReference<>();
        AtomicReference<ShellPhoenixSchemaTreeItem> schemaRef = new AtomicReference<>();
        AtomicReference<ShellPhoenixTableTreeItem> tableRef = new AtomicReference<>();
        AtomicReference<ShellPhoenixViewTreeItem> viewRef = new AtomicReference<>();
        try {
            runFx(() -> {
                ShellPhoenixTreeView treeView = new ShellPhoenixTreeView();
                treeView.setClient(client);
                treeRef.set(treeView);
                ShellPhoenixRootTreeItem root = new ShellPhoenixRootTreeItem(treeView);
                treeView.root().addChild(root);
                rootRef.set(root);
                ShellPhoenixSchemaTreeItem schemaItem = new ShellPhoenixSchemaTreeItem(new PhoenixSchema(SCH), treeView);
                root.addChild(schemaItem);
                schemaRef.set(schemaItem);
                ShellDBTablesTreeItem<ShellPhoenixClient> tablesGroup = new ShellDBTablesTreeItem<>(treeView);
                schemaItem.addChild(tablesGroup);
                PhoenixTable table = client.selectTable(tableParam(SCH, TABLE));
                assertNotNull(table);
                ShellPhoenixTableTreeItem tableItem = new ShellPhoenixTableTreeItem(table, treeView);
                tablesGroup.addChild(tableItem);
                tableRef.set(tableItem);
                ShellDBViewsTreeItem<ShellPhoenixClient> viewsGroup = new ShellDBViewsTreeItem<>(treeView);
                schemaItem.addChild(viewsGroup);
                PhoenixView view = client.selectView(viewParam(SCH, VIEW));
                assertNotNull(view);
                ShellPhoenixViewTreeItem viewItem = new ShellPhoenixViewTreeItem(view, treeView);
                viewsGroup.addChild(viewItem);
                viewRef.set(viewItem);
                return null;
            });

            ShellQueryTarget schemaTarget = ShellQueryTargets.of(schemaRef.get());
            assertEquals(DBDialect.PHOENIX, schemaTarget.getDialect());
            assertEquals(SCH, schemaTarget.scope());
            assertTrue(schemaTarget.newQueryEditor() instanceof ShellPhoenixQueryEditor);
            assertTrue(schemaTarget.executeSql("SELECT COUNT(*) FROM \"" + TABLE + "\"").isSuccess());
            assertTrue(schemaTarget.explainSql("SELECT * FROM \"" + TABLE + "\"").isSuccess());
            assertNotNull(schemaTarget.executeSingleSql("SELECT * FROM \"" + TABLE + "\" WHERE \"id\" = 1"));
            ShellPhoenixQueryEditor editor = (ShellPhoenixQueryEditor) schemaTarget.newQueryEditor();
            assertNotNull(editor);
            runFx(() -> {
                try {
                    schemaTarget.activateIndex();
                    schemaTarget.refreshIndex();
                    ShellInfoTable tableInfo = (ShellInfoTable) invoke(tableRef.get(), "loadTableInfo");
                    assertNotNull(tableInfo);
                    assertNotNull(tableInfo.getCreateDefinition());
                    ShellInfoDefinition viewInfo = (ShellInfoDefinition) invoke(viewRef.get(), "loadViewInfo");
                    assertNotNull(viewInfo);
                    assertNotNull(viewInfo.getDefinition());
                    assertNotNull(viewInfo.getCreateDefinition());
                    return null;
                } catch (Exception ex) {
                    throw new RuntimeException(ex);
                }
            });
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    @Test
    public void q05IndexAndSequenceAndCompletionRefresh() {
        String indexName = "IDX_QR_TAG";
        PhoenixTable table = (PhoenixTable) client.selectTable(tableParam(SCH, TABLE));
        PhoenixIndex index = new PhoenixIndex();
        index.setName(indexName);
        index.setTableName(TABLE);
        index.setSchema(SCH);
        DBIndexSelectParam indexParam = new DBIndexSelectParam(null, SCH, null);
        indexParam.setTableName(TABLE);
        try {
            client.dropIndex(index);
        } catch (Exception ignored) {
        }
        client.executeSqlSimple(null, SCH, "CREATE INDEX \"" + indexName + "\" ON \"" + SCH + "\".\"" + TABLE + "\" (\"tag\")");
        assertTrue(client.selectIndexes(indexParam).stream()
                .anyMatch(i -> indexName.equalsIgnoreCase(i.getName())));
        client.dropIndex(index);
        assertTrue(client.selectIndexes(indexParam).stream()
                .noneMatch(i -> indexName.equalsIgnoreCase(i.getName())));
        PhoenixSequence sequence = new PhoenixSequence();
        sequence.setName("seq_qr");
        sequence.setSchema(SCH);
        sequence.setCurrentVal(BigInteger.ONE);
        sequence.setIncrementBy(BigInteger.TWO);
        try {
            client.dropSequence(sequence);
        } catch (Exception ignored) {
        }
        DBSequenceCreateParam<PhoenixSequence> createParam = new DBSequenceCreateParam<>(null, SCH);
        createParam.setSequence(sequence);
        client.createSequence(createParam);
        assertTrue(client.selectSequences(new DBSequenceSelectParam(null, SCH, null))
                .stream().anyMatch(s -> "seq_qr".equalsIgnoreCase(s.getName())));
        client.dropSequence(sequence);

        ShellPhoenixQueryUtil.refreshIndex(client);
        assertNotNull(ShellPhoenixQueryUtil.index(client.getShellConnect().getId()));
    }

    @Test
    public void q06ErrorsExposePhoenixServerCause() {
        // 预编译失败时 Avatica 客户端只返回通用包装信息，实际根因在服务端调用栈中
        DBQueryResults<? extends DBQueryResult> syntax = client.executeSql(null, SCH, "SELECT FROM WHERE");
        assertFalse(syntax.isSuccess());
        String syntaxError = syntax.getErrMsg();
        assertNotNull(syntaxError);
        assertTrue("syntax error should expose Phoenix cause: " + syntaxError, syntaxError.contains("ERROR 601"));
        assertTrue("syntax error should expose cause detail: " + syntaxError, syntaxError.contains("Syntax error"));
        assertFalse("syntax error should not keep Avatica wrapper only: " + syntaxError,
                syntaxError.contains("while preparing SQL"));

        // 记录新增缺少主键：Phoenix 在预编译阶段以约束冲突拒绝，需要展示主键非空原因
        List<PhoenixColumn> columns = client.selectColumns(new DBColumnSelectParam(null, SCH, TABLE));
        PhoenixRecord record = new PhoenixRecord(new ArrayList<>(columns));
        record.putValue("tag", "missing-pk");
        DBRecordInsertParam<PhoenixRecordPrimaryKey> insert = new DBRecordInsertParam<>(null, SCH);
        insert.setTableName(TABLE);
        insert.setRecord(record.getRecordData());
        ShellException insertError = assertThrows(ShellException.class, () -> client.insertRecord(insert));
        assertNotNull(insertError.getMessage());
        assertTrue("missing PK error should expose Phoenix cause: " + insertError.getMessage(),
                insertError.getMessage().contains("ERROR 218"));
        assertTrue("missing PK error should name the primary key: " + insertError.getMessage(),
                insertError.getMessage().contains("id"));
        assertTrue("missing PK error should explain non-null constraint: " + insertError.getMessage(),
                insertError.getMessage().contains("may not be null"));

        // 表不存在等查询错误同样应展示 Phoenix 原始错误码
        ShellException queryError = assertThrows(ShellException.class,
                () -> client.executeSqlSimple(null, SCH, "SELECT * FROM \"" + SCH + "\".\"NO_SUCH_TABLE\""));
        assertTrue("undefined table error should expose Phoenix cause: " + queryError.getMessage(),
                queryError.getMessage().contains("ERROR 1012"));
    }

    @Test
    public void q07SelectRecordBindsBigIntegerPrimaryKey() {
        // 记录页单元格输入的数字会以 BigInteger 进入记录，新增后回查主键时 Avatica 无法直接序列化 BigInteger
        List<PhoenixColumn> columns = client.selectColumns(new DBColumnSelectParam(null, SCH, TABLE));
        PhoenixColumn idColumn = columns.stream().filter(c -> "id".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
        PhoenixRecord record = new PhoenixRecord(new ArrayList<>(columns));
        record.putValue("id", BigInteger.valueOf(10));
        record.putValue("tag", "bigint-key");
        PhoenixRecordPrimaryKey key = new PhoenixRecordPrimaryKey();
        key.init(idColumn, record);
        DBRecordInsertParam<PhoenixRecordPrimaryKey> insert = new DBRecordInsertParam<>(null, SCH);
        insert.setTableName(TABLE);
        insert.setRecord(record.getRecordData());
        insert.setPrimaryKey(key);
        assertEquals(1L, client.insertRecord(insert));

        DBRecordSelectParam<PhoenixColumn, PhoenixRecordPrimaryKey> select = new DBRecordSelectParam<>(null, SCH);
        select.setTableName(TABLE);
        select.setPrimaryKey(key);
        PhoenixRecord loaded = client.selectRecord(select);
        assertNotNull(loaded);
        assertEquals("bigint-key", String.valueOf(loaded.getValue("tag")));

        // 仅带主键列名、未携带列对象时，也要按元数据列类型转换 BigInteger
        PhoenixRecordPrimaryKey nameOnlyKey = new PhoenixRecordPrimaryKey();
        nameOnlyKey.setColumnName("id");
        nameOnlyKey.setData(BigInteger.valueOf(10));
        DBRecordSelectParam<PhoenixColumn, PhoenixRecordPrimaryKey> nameOnlySelect = new DBRecordSelectParam<>(null, SCH);
        nameOnlySelect.setTableName(TABLE);
        nameOnlySelect.setPrimaryKey(nameOnlyKey);
        PhoenixRecord nameOnlyLoaded = client.selectRecord(nameOnlySelect);
        assertNotNull(nameOnlyLoaded);
        assertEquals("bigint-key", String.valueOf(nameOnlyLoaded.getValue("tag")));

        DBRecordDeleteParam<PhoenixRecordPrimaryKey> delete = new DBRecordDeleteParam<>(null, SCH);
        delete.setTableName(TABLE);
        delete.setPrimaryKey(key);
        assertEquals(1L, client.deleteRecord(delete));
    }

    private static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
        Platform.setImplicitExit(false);
    }

    private static Object invoke(Object target, String name) throws Exception {
        Method method = findMethod(target.getClass(), name);
        method.setAccessible(true);
        return method.invoke(target);
    }

    private static Method findMethod(Class<?> cls, String name) throws NoSuchMethodException {
        Class<?> current = cls;
        while (current != null) {
            try {
                return current.getDeclaredMethod(name);
            } catch (NoSuchMethodException ignored) {
                current = current.getSuperclass();
            }
        }
        throw new NoSuchMethodException(name);
    }

    private static <T> T runFx(FxTask<T> task) throws Exception {
        if (Platform.isFxApplicationThread()) {
            return task.call();
        }
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                result.set(task.call());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue("FX task timed out", latch.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            Throwable ex = error.get();
            if (ex instanceof Exception exception) {
                throw exception;
            }
            throw new RuntimeException(ex);
        }
        return result.get();
    }

    private interface FxTask<T> {
        T call() throws Exception;
    }
}
