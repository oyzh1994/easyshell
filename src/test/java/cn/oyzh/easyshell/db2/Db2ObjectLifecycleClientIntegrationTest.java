package cn.oyzh.easyshell.db2;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.trigger.DBTriggers;

import cn.oyzh.easyshell.db2.object.Db2Check;
import cn.oyzh.easyshell.db2.object.Db2Column;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.db2.object.Db2ForeignKey;
import cn.oyzh.easyshell.db2.object.Db2Function;
import cn.oyzh.easyshell.db2.object.Db2Index;
import cn.oyzh.easyshell.db2.object.Db2Procedure;
import cn.oyzh.easyshell.db2.object.Db2Record;
import cn.oyzh.easyshell.db2.object.Db2RecordPrimaryKey;
import cn.oyzh.easyshell.db2.object.Db2RoutineParam;
import cn.oyzh.easyshell.db2.object.Db2Schema;
import cn.oyzh.easyshell.db2.object.Db2Sequence;
import cn.oyzh.easyshell.db2.object.Db2Table;
import cn.oyzh.easyshell.db2.object.Db2Trigger;
import cn.oyzh.easyshell.db2.object.Db2TypeDefinition;
import cn.oyzh.easyshell.db2.object.Db2View;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.query.db2.ShellDb2ExecuteResult;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverManager;
import cn.oyzh.fx.db.driver.JdbcDriverRegistry;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.query.DBQueryResults;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBRoutineParamSelectParam;
import cn.oyzh.easyshell.exception.ShellException;

/**
 * DB2 模式对象完整生命周期集成测试。
 *
 * @author oyzh
 * @since 2026-11-30
 */
public class Db2ObjectLifecycleClientIntegrationTest {

    private static JdbcDriver testDriver;

    private static final String HOST = property("db2.host", "DB2_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("db2.port", "DB2_PORT", "15000"));
    private static final String DATABASE = property("db2.database", "DB2_DATABASE", "TESTDB");
    private static final String USER = property("db2.user", "DB2_USER", "db2inst1");
    private static final String PASSWORD = property("db2.password", "DB2_PASSWORD", "easyshell");
    private static final String SCHEMA = "ESDB2OBJ";

    private static ShellDb2Client client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("DB2 endpoint is not reachable", isReachable(HOST, PORT));
        ShellDb2ColumnUtil.init();
        Path driverJar = Path.of(Class.forName("com.ibm.db2.jcc.DB2Driver")
                .getProtectionDomain().getCodeSource().getLocation().toURI());
        Path driverRoot = Files.createTempDirectory("easyshell-db2-object-provider-");
        JdbcDriverRegistry registry = new JdbcDriverRegistry(
                driverRoot.resolve("drivers"), ShellJdbcDriverContext.SEED_RESOURCE);
        JdbcDriverManager manager = new JdbcDriverManager(registry);
        JdbcDriver driver = manager.importCustom(
                "DB2 object driver", driverJar, "com.ibm.db2.jcc.DB2Driver", "DB2");
        assertNotNull(driver);
        testDriver = driver;
        DBConnManager.configureProvider(manager, ignored -> {
        });
        client = openClient();
        if (!client.existSchema(SCHEMA)) {
            Db2Schema schema = new Db2Schema();
            schema.setName(SCHEMA);
            client.createSchema(schema);
        }
    }

    /**
     * 清理测试环境
     */
    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                try {
                    for (Connection connection : client.getConnManager().getConnections().values()) {
                        if (!connection.getAutoCommit()) {
                            connection.setAutoCommit(true);
                        }
                    }
                    for (Db2Trigger trigger : client.<Db2Trigger>selectTriggers(DBTriggerSelectParam.of(null, SCHEMA, null))) {
                        { DBTrigger t = new DBTriggerBase(client.getDialect()); t.setDbName(null); t.setSchema(SCHEMA); t.setName(trigger.getName()); t.setTableName(trigger.getTableName()); client.dropTrigger(t); }
                    }
                    client.dropSchema(null, SCHEMA);
                } catch (Exception ignored) {
                }
                client.close();
            }
        } finally {
            DBConnManager.configureProvider(ShellJdbcDriverContext.MANAGER, ignored -> {
            });
        }
    }

    /**
     * 执行表LifecycleCoversClone清空Truncate重命名Drop处理
     */
    @Test
    public void tableLifecycleCoversCloneClearTruncateRenameDrop() {
        String source = "OBJ_TABLE";
        String structure = "OBJ_TABLE_STRUCTURE";
        String data = "OBJ_TABLE_DATA";
        String renamed = "OBJ_TABLE_STRUCTURE_RENAMED";
        String log = "OBJ_TABLE_LOG";
        dropTable(source);
        dropTable(structure);
        dropTable(data);
        dropTable(renamed);
        dropTable(log);
        try {
            createSimpleTable(log, false, null, null);
            createSimpleTable(source, true, log, "OBJ_TABLE_INDEX");
            execute("INSERT INTO " + quoted(source) + "(\"name\") VALUES ('one')");
            execute("INSERT INTO " + quoted(source) + "(\"name\") VALUES ('two')");

            client.cloneTable(new DBCloneParam(null, SCHEMA, source, structure, false));
            client.cloneTable(new DBCloneParam(null, SCHEMA, source, data, true));
            assertEquals(0, rowCount(structure));
            assertEquals(2, rowCount(data));
            assertTrue(client.selectIndexes(client.indexesParam(null, SCHEMA, structure)).stream()
                    .anyMatch(item -> item.getName().toUpperCase(Locale.ROOT).startsWith("OBJ_TABLE_INDEX")));
                    assertTrue(client.selectTriggers(DBTriggerSelectParam.of(null, SCHEMA, structure)).stream()
                    .anyMatch(item -> item.getName().toUpperCase(Locale.ROOT).startsWith("OBJ_TRIGGER")));
                    assertEquals("cloned table", client.selectTable(client.tableParam(null, SCHEMA, structure)).getComment());
                    assertTrue(client.selectChecks(new DBCheckSelectParam(null, SCHEMA, structure)).stream()
                    .anyMatch(item -> item.getName().toUpperCase(Locale.ROOT).startsWith("OBJ_CHECK")));

                    client.renameTable(new DBRenameParam(null, SCHEMA, structure, renamed));
            assertTrue(client.existObject(SCHEMA, renamed, "TABLE"));
            assertFalse(client.existObject(SCHEMA, structure, "TABLE"));
            execute("INSERT INTO " + quoted(renamed) + "(\"name\") VALUES ('renamed')");
            assertEquals(1, rowCount(renamed));

            client.clearTable(client.table(null, SCHEMA, source));
            assertEquals(0, rowCount(source));
            execute("INSERT INTO " + quoted(source) + "(\"name\") VALUES ('three')");
            client.truncateTable(client.table(null, SCHEMA, source));
            assertEquals(0, rowCount(source));

            client.dropTable(client.table(null, SCHEMA, renamed));
            client.dropTable(client.table(null, SCHEMA, data));
            client.dropTable(client.table(null, SCHEMA, source));
            assertFalse(client.existObject(SCHEMA, source, "TABLE"));
        } finally {
            dropTable(source);
            dropTable(structure);
            dropTable(data);
            dropTable(renamed);
            dropTable(log);
        }
    }

    /**
     * 插入记录Includes用户EnteredPrimary键
     */
    @Test
    public void insertRecordIncludesUserEnteredPrimaryKey() {
        String table = "OBJ_MANUAL_PK";
        dropTable(table);
        try {
            execute("CREATE TABLE " + quoted(table)
                    + " (\"CODE\" VARCHAR(1) NOT NULL PRIMARY KEY, \"LABEL\" VARCHAR(40))");
            DBColumns<Db2Column> columns = new DBColumns<>(client.selectColumns(
                    new DBColumnSelectParam(SCHEMA, SCHEMA, table)));
            Db2Record record = new Db2Record(columns);
            record.putValue("CODE", "C");
            record.putValue("LABEL", "aa");

            Db2RecordPrimaryKey primaryKey = new Db2RecordPrimaryKey();
            primaryKey.init(columns.column("CODE"), record);
            DBRecordInsertParam<Db2RecordPrimaryKey> param = new DBRecordInsertParam<>(null, SCHEMA);
            param.setSchema(SCHEMA);
            param.setTableName(table);
            param.setRecord(record.getRecordData());
            param.setPrimaryKey(primaryKey);

            assertEquals(1, client.insertRecord(param));
            assertEquals("aa", scalarString("SELECT \"LABEL\" AS \"value\" FROM "
                    + quoted(table) + " WHERE \"CODE\" = 'C'"));
        } finally {
            dropTable(table);
        }
    }

    /**
     * 执行complex表重命名PreservesDependentsBehavior处理
     */
    @Test
    public void complexTableRenamePreservesDependentsAndBehavior() {
        String parent = "OBJ_RENAME_PARENT";
        String log = "OBJ_RENAME_LOG";
        String source = "OBJ_RENAME_SOURCE";
        String renamed = "OBJ_RENAME_SOURCE_RENAMED";
        String child = "OBJ_RENAME_CHILD";
        String view = "OBJ_RENAME_VIEW";
        String derivedView = "OBJ_RENAME_VIEW_DERIVED";
        dropView(derivedView);
        dropView(view);
        dropTable(child);
        dropTable(renamed);
        dropTable(source);
        dropTable(log);
        dropTable(parent);
        try {
            createSimpleTable(parent, false, null, null);
            createSimpleTable(log, false, null, null);

            Db2Table table = new Db2Table();
            table.setSchema(SCHEMA);
            table.setName(source);
            table.setComment("rename source");
            Db2Column id = new Db2Column("id");
            id.setType("INTEGER");
            id.setPrimaryKey(true);
            id.setAutoIncrement(true);
            id.setAutoIncrementType("IDENTITY");
            id.setNullable(false);
            Db2Column parentIdColumn = new Db2Column("parent_id");
            parentIdColumn.setType("INTEGER");
            parentIdColumn.setNullable(false);
            Db2Column age = new Db2Column("age");
            age.setType("INTEGER");
            age.setNullable(false);
            age.setComment("valid age");
            Db2Check check = new Db2Check();
            check.setName("OBJ_RENAME_CHECK");
            check.setClause("\"age\" >= 0");
            Db2ForeignKey outbound = new Db2ForeignKey();
            outbound.setName("OBJ_RENAME_FK_OUT");
            outbound.setColumns(List.of("parent_id"));
            outbound.setReferencedDatabase(SCHEMA);
            outbound.setReferencedTable(parent);
            outbound.setReferencedColumns(List.of("id"));
            outbound.setDeletePolicy("CASCADE");
            Db2Trigger trigger = new Db2Trigger();
            trigger.setName("OBJ_RENAME_TRIGGER");
            trigger.setPolicy("AFTER INSERT");
            trigger.setDefinition("INSERT INTO " + quoted(log)
                    + "(\"name\") VALUES ('renamed trigger')");
            DBTableCreateParam<Db2Table> sourceParam = new DBTableCreateParam<>(table);
            sourceParam.setTable(table);
            sourceParam.setColumns(DBColumns.of(List.of(id, parentIdColumn, age)));
            sourceParam.setChecks(DBChecks.of(List.of(check)));
            sourceParam.setForeignKeys(DBForeignKeys.of(List.of(outbound)));
            sourceParam.setTriggers(DBTriggers.of(List.of(trigger)));
            client.createTable(sourceParam);

            Db2Table childTable = new Db2Table();
            childTable.setSchema(SCHEMA);
            childTable.setName(child);
            Db2Column childId = new Db2Column("id");
            childId.setType("INTEGER");
            childId.setPrimaryKey(true);
            childId.setAutoIncrement(true);
            childId.setAutoIncrementType("IDENTITY");
            childId.setNullable(false);
            Db2Column sourceId = new Db2Column("source_id");
            sourceId.setType("INTEGER");
            sourceId.setNullable(false);
            Db2ForeignKey inbound = new Db2ForeignKey();
            inbound.setName("OBJ_RENAME_FK_IN");
            inbound.setColumns(List.of("source_id"));
            inbound.setReferencedDatabase(SCHEMA);
            inbound.setReferencedTable(source);
            inbound.setReferencedColumns(List.of("id"));
            inbound.setDeletePolicy("CASCADE");
            DBTableCreateParam<Db2Table> childParam = new DBTableCreateParam<>(childTable);
            childParam.setTable(childTable);
            childParam.setColumns(DBColumns.of(List.of(childId, sourceId)));
            childParam.setForeignKeys(DBForeignKeys.of(List.of(inbound)));
            client.createTable(childParam);

            execute("INSERT INTO " + quoted(parent) + "(\"name\") VALUES ('parent')");
            long parentKey = scalar("SELECT \"id\" AS \"value\" FROM " + quoted(parent));
            execute("INSERT INTO " + quoted(source)
                    + "(\"parent_id\",\"age\") VALUES (" + parentKey + ",18)");
            long sourceIdValue = scalar("SELECT \"id\" AS \"value\" FROM " + quoted(source));
            execute("INSERT INTO " + quoted(child)
                    + "(\"source_id\") VALUES (" + sourceIdValue + ")");
            createView(view, "SELECT \"id\", \"age\" FROM " + quoted(source),
                    "dependent view");
            createView(derivedView, "SELECT \"id\" FROM " + quoted(view),
                    "transitive view");
            assertEquals(1, rowCount(view));
            assertEquals(1, rowCount(derivedView));

            client.renameTable(new DBRenameParam(null, SCHEMA, source, renamed));

            assertFalse(client.existObject(SCHEMA, source, "TABLE"));
            assertTrue(client.existObject(SCHEMA, renamed, "TABLE"));
            assertEquals("rename source", client.selectTable(client.tableParam(null, SCHEMA, renamed)).getComment());
            assertEquals(1, rowCount(renamed));
            assertEquals("valid age", client.selectColumns(
                    new DBColumnSelectParam(SCHEMA, SCHEMA, renamed))
                    .stream().filter(item -> item.getName().equalsIgnoreCase("age"))
                    .findFirst().orElseThrow().getComment());
            assertEquals(1, rowCount(view));
            assertEquals(1, rowCount(derivedView));
            assertTrue(client.selectChecks(new DBCheckSelectParam(null, SCHEMA, renamed)).stream()
                    .anyMatch(item -> item.getName().equals("OBJ_RENAME_CHECK")));
                    assertTrue(client.selectForeignKeys(new DBForeignKeySelectParam(null, SCHEMA, renamed)).stream()
                    .anyMatch(item -> item.getName().equals("OBJ_RENAME_FK_OUT")));
                    assertTrue(client.selectForeignKeys(new DBForeignKeySelectParam(null, SCHEMA, child)).stream()
                    .anyMatch(item -> item.getName().equals("OBJ_RENAME_FK_IN")
                            && item.getReferencedTable().equals(renamed)));
                            assertTrue(client.selectTriggers(DBTriggerSelectParam.of(null, SCHEMA, renamed)).stream()
                    .anyMatch(item -> item.getName().equals("OBJ_RENAME_TRIGGER")));

            execute("INSERT INTO " + quoted(renamed)
                    + "(\"parent_id\",\"age\") VALUES (" + parentKey + ",19)");
            assertEquals(2, rowCount(log));
            assertFalse(executeResult("INSERT INTO " + quoted(renamed)
                    + "(\"parent_id\",\"age\") VALUES (" + parentKey + ",-1)").isSuccess());
            assertFalse(executeResult("INSERT INTO " + quoted(renamed)
                    + "(\"parent_id\",\"age\") VALUES (999999,20)").isSuccess());
            assertFalse(executeResult("INSERT INTO " + quoted(child)
                    + "(\"source_id\") VALUES (999999)").isSuccess());
        } finally {
            dropView(derivedView);
            dropView(view);
            dropTable(child);
            dropTable(renamed);
            dropTable(source);
            dropTable(log);
            dropTable(parent);
        }
    }

    /**
     * 执行索引LifecycleCovers创建ModifyClone重命名Drop处理
     */
    @Test
    public void indexLifecycleCoversCreateModifyCloneRenameDrop() {
        String table = "OBJ_INDEX_TABLE";
        String index = "OBJ_INDEX_ORIGINAL";
        String clone = "OBJ_INDEX_CLONE";
        String modified = "OBJ_INDEX_MODIFIED";
        String renamed = "OBJ_INDEX_RENAMED";
        dropIndex(index);
        dropIndex(clone);
        dropIndex(modified);
        dropIndex(renamed);
        dropTable(table);
        try {
            createSimpleTable(table, false, null, null);
            execute("CREATE INDEX " + quoted(index) + " ON " + quoted(table) + "(\"name\")");
            assertTrue(client.existIndex(client.index(null, SCHEMA, index)));
            String definition = client.selectIndexDefinition(client.index(null, SCHEMA, index));
            assertTrue(definition.toUpperCase(Locale.ROOT).contains("CREATE"));

            String cloneDefinition = ShellIndexHelper.renameDefinition(definition, clone);
            try {
                client.executeIndexSql(null, SCHEMA,
                        ShellIndexHelper.parseSqlList(cloneDefinition, DBDialect.DB2));
                throw new AssertionError("DB2 should reject an index with a matching definition");
            } catch (ShellException expected) {
                assertTrue(expected.getMessage(), expected.getMessage().contains("SQL0605W")
                        || expected.getMessage().contains("01550"));
            }
            assertFalse(client.existIndex(client.index(null, SCHEMA, clone)));

            execute("CREATE UNIQUE INDEX " + quoted(modified) + " ON " + quoted(table)
                    + "(\"name\")");
            execute("INSERT INTO " + quoted(table) + "(\"name\") VALUES ('unique')");
            assertFalse(executeResult("INSERT INTO " + quoted(table)
                    + "(\"name\") VALUES ('unique')").isSuccess());

            String renamedDefinition = ShellIndexHelper.renameDefinition(
            client.selectIndexDefinition(client.index(null, SCHEMA, modified)), renamed);
            client.dropIndex(selectIndex(SCHEMA, modified));
            client.executeIndexSql(null, SCHEMA,
                    ShellIndexHelper.parseSqlList(renamedDefinition, DBDialect.DB2));
                    assertFalse(client.existIndex(client.index(null, SCHEMA, modified)));
                    assertTrue(client.existIndex(client.index(null, SCHEMA, renamed)));

            client.dropIndex(selectIndex(SCHEMA, index));
            client.dropIndex(selectIndex(SCHEMA, renamed));
            assertFalse(client.existIndex(client.index(null, SCHEMA, index)));
            assertFalse(client.existIndex(client.index(null, SCHEMA, renamed)));
        } finally {
            dropIndex(index);
            dropIndex(clone);
            dropIndex(modified);
            dropIndex(renamed);
            dropTable(table);
        }
    }

    /**
     * 执行triggerLifecycleCovers创建ModifyClone重命名Drop处理
     */
    @Test
    public void triggerLifecycleCoversCreateModifyCloneRenameDrop() {
        String table = "OBJ_TRIGGER_TABLE";
        String log = "OBJ_TRIGGER_LOG";
        String trigger = "OBJ_TRIGGER_ORIGINAL";
        String clone = "OBJ_TRIGGER_CLONE";
        String renamed = "OBJ_TRIGGER_RENAMED";
        dropTrigger(trigger);
        dropTrigger(clone);
        dropTrigger(renamed);
        dropTable(table);
        dropTable(log);
        try {
            createSimpleTable(table, false, null, null);
            createSimpleTable(log, false, null, null);
            String original = ShellDb2Helper.buildTriggerDdl(SCHEMA, trigger, "AFTER INSERT",
                    table, "INSERT INTO " + quoted(log) + "(\"name\") VALUES ('original')");
                    client.executeTriggerSql(null, SCHEMA, List.of(original));
            execute("INSERT INTO " + quoted(table) + "(\"name\") VALUES ('one')");
            assertEquals("original", scalarString("SELECT \"name\" AS \"value\" FROM "
                    + quoted(log)));

                    { DBTrigger t = new DBTriggerBase(client.getDialect()); t.setDbName(null); t.setSchema(SCHEMA); t.setName(trigger); t.setTableName(table); client.dropTrigger(t); }
            String modified = ShellDb2Helper.buildTriggerDdl(SCHEMA, trigger, "AFTER INSERT",
                    table, "INSERT INTO " + quoted(log) + "(\"name\") VALUES ('modified')");
                    client.executeTriggerSql(null, SCHEMA, List.of(modified));
            execute("INSERT INTO " + quoted(table) + "(\"name\") VALUES ('two')");
            assertEquals("modified", scalarString("SELECT \"name\" AS \"value\" FROM "
                    + quoted(log) + " ORDER BY \"id\" DESC FETCH FIRST 1 ROW ONLY"));

            String cloneDefinition = ShellTriggerHelper.renameDefinition(
            client.showCreateTrigger(client.trigger(null, SCHEMA, trigger)), clone);
            client.executeTriggerSql(null, SCHEMA,
                    ShellIndexHelper.parseSqlList(cloneDefinition, DBDialect.DB2));
                    assertTrue(client.existTrigger(client.trigger(null, SCHEMA, clone)));

            String renamedDefinition = ShellTriggerHelper.renameDefinition(
            client.showCreateTrigger(client.trigger(null, SCHEMA, clone)), renamed);
            { DBTrigger t = new DBTriggerBase(client.getDialect()); t.setDbName(null); t.setSchema(SCHEMA); t.setName(clone); t.setTableName(table); client.dropTrigger(t); }
            client.executeTriggerSql(null, SCHEMA,
                    ShellIndexHelper.parseSqlList(renamedDefinition, DBDialect.DB2));
                    assertFalse(client.existTrigger(client.trigger(null, SCHEMA, clone)));
                    assertTrue(client.existTrigger(client.trigger(null, SCHEMA, renamed)));

                    { DBTrigger t = new DBTriggerBase(client.getDialect()); t.setDbName(null); t.setSchema(SCHEMA); t.setName(trigger); t.setTableName(table); client.dropTrigger(t); }
                    { DBTrigger t = new DBTriggerBase(client.getDialect()); t.setDbName(null); t.setSchema(SCHEMA); t.setName(renamed); t.setTableName(table); client.dropTrigger(t); }
                    assertFalse(client.existTrigger(client.trigger(null, SCHEMA, trigger)));
                    assertFalse(client.existTrigger(client.trigger(null, SCHEMA, renamed)));
        } finally {
            dropTrigger(trigger);
            dropTrigger(clone);
            dropTrigger(renamed);
            dropTable(table);
            dropTable(log);
        }
    }

    /**
     * 执行cloneCleanupDropsDb2表WithoutOracleOnlyClauses处理
     *
     * @throws Exception 异常
     */
    @Test
    public void cloneCleanupDropsDb2TableWithoutOracleOnlyClauses() throws Exception {
        String table = "OBJ_CLONE_CLEANUP";
        dropTable(table);
        try {
            createSimpleTable(table, false, null, null);
            Connection connection = client.getConnManager().connection(SCHEMA);
            client.dropCloneTableQuietly(connection, SCHEMA, table);
            assertFalse(client.existObject(SCHEMA, table, "TABLE"));
        } finally {
            dropTable(table);
        }
    }

    /**
     * 执行clonesExistingComplexDemo表WithoutGenerated列CheckFailure处理
     */
    @Test
    public void clonesExistingComplexDemoTableWithoutGeneratedColumnCheckFailure() {
        String clone = "COMPLEX_TYPES_CLONE_REGRESSION";
        dropDemoTable(clone);
        Assume.assumeTrue("DEMO.COMPLEX_TYPES fixture is not available",
                client.existObject("DEMO", "COMPLEX_TYPES", "TABLE"));
        try {
            client.cloneTable(new DBCloneParam(null, "DEMO", "COMPLEX_TYPES", clone, false));
            assertTrue(client.existObject("DEMO", clone, "TABLE"));
            Db2Column generated = client.selectColumns(
                    new DBColumnSelectParam("DEMO", "DEMO", clone))
                    .stream()
                    .filter(item -> item.getName().equalsIgnoreCase("VIRTUAL_TEXT"))
                    .findFirst().orElse(null);
            assertNotNull(generated);
            assertTrue(generated.isGenerated());
        } finally {
            dropDemoTable(clone);
        }
    }

    /**
     * 执行recognizesDemo视图Primary键Generated列处理
     */
    @Test
    public void recognizesDemoViewPrimaryKeyAndGeneratedColumn() {
        Assume.assumeTrue("DEMO.v1 fixture is not available",
                client.existObject("DEMO", "v1", "VIEW"));
                Db2View view = client.selectView(client.viewParam(null, "DEMO", "v1"));
        assertTrue(view.isUpdatable());
        DBColumns<Db2Column> columns = DBColumns.of(
                client.viewColumns(new DBColumnSelectParam(null, "DEMO", "v1")));
        assertEquals(1, columns.primaryKeys().size());
        assertTrue(columns.column("ID").isPrimaryKey());
        assertTrue(columns.column("VIRTUAL_TEXT").isGenerated());
        assertNotNull(columns.column("VIRTUAL_TEXT").getGeneratedExpression());
    }

    /**
     * 执行视图LifecycleCovers创建AlertClone重命名Drop处理
     */
    @Test
    public void viewLifecycleCoversCreateAlertCloneRenameDrop() {
        String table = "OBJ_VIEW_TABLE";
        String view = "OBJ_VIEW";
        String clone = "OBJ_VIEW_CLONE";
        String renamed = "OBJ_VIEW_RENAMED";
        String readOnly = "OBJ_VIEW_READ_ONLY";
        dropView(view);
        dropView(clone);
        dropView(renamed);
        dropView(readOnly);
        dropTable(table);
        try {
            createSimpleTable(table, false, null, null);
            execute("INSERT INTO " + quoted(table) + "(\"name\") VALUES ('alpha')");
            createView(view, "SELECT \"id\", \"name\" FROM " + quoted(table), "view original");
            assertTrue(client.selectView(client.viewParam(null, SCHEMA, view)).isUpdatable());
            assertEquals("alpha", scalarString("SELECT \"name\" AS \"value\" FROM "
                    + quoted(view)));

            createView(readOnly, "SELECT MAX(\"id\") AS \"id\" FROM " + quoted(table), null);
            assertFalse(client.selectView(client.viewParam(null, SCHEMA, readOnly)).isUpdatable());

            Db2View changed = client.selectView(client.viewParam(null, SCHEMA, view));
            changed.setDefinition("SELECT \"id\", UPPER(\"name\") AS \"name\" FROM "
                    + quoted(table));
            changed.setComment("view updated");
            DBViewAlertParam<Db2View> alert = new DBViewAlertParam<>(changed);
            alert.setSchema(SCHEMA);
            alert.setView(changed);
            client.alertView(alert);
            assertEquals("ALPHA", scalarString("SELECT \"name\" AS \"value\" FROM "
                    + quoted(view)));
                    assertEquals("view updated", client.selectView(client.viewParam(null, SCHEMA, view)).getComment());

                    client.cloneView(new DBCloneParam(null, SCHEMA, view, clone, false));
            assertEquals("ALPHA", scalarString("SELECT \"name\" AS \"value\" FROM "
                    + quoted(clone)));
            client.renameView(new DBRenameParam(null, SCHEMA, clone, renamed));
            assertTrue(client.existView(client.view(null, SCHEMA, renamed)));
            client.dropView(client.selectView(client.viewParam(null, SCHEMA, renamed)));
            assertFalse(client.existView(client.view(null, SCHEMA, renamed)));
        } finally {
            dropView(view);
            dropView(clone);
            dropView(renamed);
            dropView(readOnly);
            dropTable(table);
        }
    }

    /**
     * 执行sequenceLifecycleCovers创建AlertClone重命名Drop处理
     *
     * @throws Exception 异常
     */
    @Test
    public void sequenceLifecycleCoversCreateAlertCloneRenameDrop() throws Exception {
        String sequence = "OBJ_SEQ";
        String clone = "OBJ_SEQ_CLONE";
        String renamed = "OBJ_SEQ_RENAMED";
        dropSequence(sequence);
        dropSequence(clone);
        dropSequence(renamed);
        try {
            Db2Sequence created = sequence(sequence, 101, 2, 0, false);
            createSequence(created);
            assertEquals(101, nextSequence(sequence));
            assertEquals(103, nextSequence(sequence));

            Db2Sequence changed = client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, sequence));
            changed.setIncrementBy(BigInteger.valueOf(5));
            changed.setCurrentVal(BigInteger.valueOf(500));
            changed.setCacheSize(BigInteger.TEN);
            DBSequenceAlertParam<Db2Sequence> alert = new DBSequenceAlertParam<>(null, SCHEMA);
            alert.setSchema(SCHEMA);
            alert.setSequence(changed);
            client.alertSequence(alert);
            assertEquals(500, nextSequence(sequence));

            client.cloneSequence(new DBCloneParam(null, SCHEMA, sequence, clone, false));
            assertNotNull(client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, clone)));
            client.renameSequence(new DBRenameParam(null, SCHEMA, clone, renamed));
            assertTrue(client.existObject(SCHEMA, renamed, "SEQUENCE"));
            client.dropSequence(client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, renamed)));
            assertFalse(client.existObject(SCHEMA, renamed, "SEQUENCE"));
        } finally {
            dropSequence(sequence);
            dropSequence(clone);
            dropSequence(renamed);
        }
    }

    /**
     * 执行functionLifecycleCovers创建AlertClone重命名Drop处理
     *
     * @throws Exception 异常
     */
    @Test
    public void functionLifecycleCoversCreateAlertCloneRenameDrop() throws Exception {
        String function = "OBJ_FUNCTION";
        String clone = "OBJ_FUNCTION_CLONE";
        String renamed = "OBJ_FUNCTION_RENAMED";
        dropFunction(function);
        dropFunction(clone);
        dropFunction(renamed);
        try {
            createFunction(function, 1);
            assertEquals(6, scalar("VALUES " + routineName(function) + "(5)"));
            Db2Function loaded = client.selectFunction(client.functionParam(null, SCHEMA, function));
            assertNotNull(loaded.getCreateDefinition());

            Db2Function changed = function(function, 2);
            DBFunctionAlertParam<Db2Function> alert = new DBFunctionAlertParam<>(null, SCHEMA);
            alert.setSchema(SCHEMA);
            alert.setFunction(changed);
            client.alertFunction(alert);
            assertEquals(7, scalar("VALUES " + routineName(function) + "(5)"));

            client.cloneFunction(new DBRenameParam(null, SCHEMA, function, clone));
            assertEquals(7, scalar("VALUES " + routineName(clone) + "(5)"));
            client.renameFunction(new DBRenameParam(null, SCHEMA, clone, renamed));
            assertEquals(7, scalar("VALUES " + routineName(renamed) + "(5)"));
            client.dropFunction(client.selectFunction(client.functionParam(null, SCHEMA, renamed)));
            assertFalse(client.existObject(SCHEMA, renamed, "FUNCTION"));
        } finally {
            dropFunction(function);
            dropFunction(clone);
            dropFunction(renamed);
        }
    }

    /**
     * DB2 编译型 SQL 标量函数支持 OUT/INOUT 参数：DDL 使用 BEGIN...END、目录回读模式。
     */
    @Test
    public void functionWithOutputParamsSupportsModes() throws Exception {
        String functionName = "OBJ_FUNC_OUTPUT";
        dropFunction(functionName);
        try {
            Db2Function function = new Db2Function();
            function.setSchema(SCHEMA);
            function.setName(functionName);
            Db2RoutineParam pIn = routineParam("P_IN", "INTEGER", "IN", 1);
            Db2RoutineParam pOut = routineParam("P_OUT", "INTEGER", "OUT", 2);
            Db2RoutineParam pInOut = routineParam("P_INOUT", "INTEGER", "IN/OUT", 3);
            pIn.setFunctionParam(true);
            pOut.setFunctionParam(true);
            pInOut.setFunctionParam(true);
            function.setParams(List.of(pIn, pOut, pInOut));
            function.setReturnParam(routineParam(null, "INTEGER", "OUT", 0));
            function.setDefinition("BEGIN SET P_OUT = P_IN + P_INOUT; SET P_INOUT = P_INOUT + 1; RETURN P_OUT; END");
            DBFunctionCreateParam<Db2Function> param = new DBFunctionCreateParam<>(null, SCHEMA);
            param.setSchema(SCHEMA);
            param.setFunction(function);
            client.createFunction(param);

            Db2Function loaded = client.selectFunction(client.functionParam(null, SCHEMA, functionName));
            assertNotNull(loaded);
            String definition = loaded.getCreateDefinition();
            assertTrue(definition, definition.contains("\"P_OUT\" INTEGER"));
            assertTrue(definition, definition.contains("OUT \"P_OUT\" INTEGER"));
            assertTrue(definition, definition.contains("INOUT \"P_INOUT\" INTEGER"));
            // 含输出参数的函数体必须是 BEGIN...END，不能是 BEGIN ATOMIC
            assertTrue(definition, definition.contains("BEGIN SET P_OUT"));
            assertFalse(definition, definition.contains("BEGIN ATOMIC"));

            List<Db2RoutineParam> params = client.listRoutineParam(
                    new DBRoutineParamSelectParam(null, SCHEMA, functionName, "FUNCTION"));
            boolean sawIn = false;
            boolean sawOut = false;
            boolean sawInOut = false;
            for (Db2RoutineParam item : params) {
                if (item.getName() == null) {
                    continue;
                }
                if ("P_IN".equalsIgnoreCase(item.getName())) {
                    sawIn = "IN".equalsIgnoreCase(item.getMode());
                } else if ("P_OUT".equalsIgnoreCase(item.getName())) {
                    sawOut = "OUT".equalsIgnoreCase(item.getMode());
                } else if ("P_INOUT".equalsIgnoreCase(item.getName())) {
                    sawInOut = "IN/OUT".equalsIgnoreCase(item.getMode());
                }
            }
            assertTrue("P_IN mode", sawIn);
            assertTrue("P_OUT mode", sawOut);
            assertTrue("P_INOUT mode", sawInOut);
        } finally {
            dropFunction(functionName);
        }
    }

    /**
     * 执行procedureLifecycleCovers创建AlertClone重命名Drop处理
     *
     * @throws Exception 异常
     */
    @Test
    public void procedureLifecycleCoversCreateAlertCloneRenameDrop() throws Exception {
        String table = "OBJ_PROC_TABLE";
        String procedure = "OBJ_PROCEDURE";
        String clone = "OBJ_PROCEDURE_CLONE";
        String renamed = "OBJ_PROCEDURE_RENAMED";
        dropProcedure(procedure);
        dropProcedure(clone);
        dropProcedure(renamed);
        dropTable(table);
        try {
            createSimpleTable(table, false, null, null);
            createProcedure(procedure, table, "value + 1");
            execute("CALL " + routineName(procedure) + "(5)");
            assertEquals(6, scalar("SELECT \"id\" AS \"value\" FROM " + quoted(table)));

            Db2Procedure changed = procedure(procedure, table, "value + 2");
            DBProcedureAlertParam<Db2Procedure> alert = new DBProcedureAlertParam<>(null, SCHEMA);
            alert.setSchema(SCHEMA);
            alert.setProcedure(changed);
            client.alertProcedure(alert);
            execute("CALL " + routineName(procedure) + "(10)");
            assertEquals(12, scalar("SELECT MAX(\"id\") AS \"value\" FROM " + quoted(table)));

            client.cloneProcedure(new DBRenameParam(null, SCHEMA, procedure, clone));
            execute("CALL " + routineName(clone) + "(20)");
            assertEquals(22, scalar("SELECT MAX(\"id\") AS \"value\" FROM " + quoted(table)));
            client.renameProcedure(new DBRenameParam(null, SCHEMA, clone, renamed));
            execute("CALL " + routineName(renamed) + "(30)");
            assertEquals(32, scalar("SELECT MAX(\"id\") AS \"value\" FROM " + quoted(table)));
            client.dropProcedure(client.selectProcedure(client.procedureParam(null, SCHEMA, renamed)));
            assertFalse(client.existObject(SCHEMA, renamed, "PROCEDURE"));
        } finally {
            dropProcedure(procedure);
            dropProcedure(clone);
            dropProcedure(renamed);
            dropTable(table);
        }
    }

    /**
     * 执行类型LifecycleCovers创建AlertClone重命名Drop处理
     */
    @Test
    public void typeLifecycleCoversCreateAlertCloneRenameDrop() {
        String type = "OBJ_TYPE";
        String clone = "OBJ_TYPE_CLONE";
        String renamed = "OBJ_TYPE_RENAMED";
        dropType(type);
        dropType(clone);
        dropType(renamed);
        try {
            client.createType(typeInSchema(SCHEMA, type(type, "INTEGER")));
            assertTrue(client.existType(client.type(null, SCHEMA, type)));
            assertTrue(client.showCreateType(client.type(null, SCHEMA, type)).toUpperCase(Locale.ROOT)
                    .contains("INTEGER"));

            client.alertType(typeInSchema(SCHEMA, type(type, "BIGINT")));
            assertTrue(client.showCreateType(client.type(null, SCHEMA, type)).toUpperCase(Locale.ROOT)
                    .contains("BIGINT"));
            client.cloneType(new DBCloneParam(null, SCHEMA, type, clone, false));
            assertTrue(client.existType(client.type(null, SCHEMA, clone)));
            client.renameType(new DBRenameParam(null, SCHEMA, clone, renamed));
            assertTrue(client.existType(client.type(null, SCHEMA, renamed)));
            var renamedType = client.type(null, SCHEMA, renamed);
            renamedType.setObjectType("T");
            client.dropType(renamedType);
            assertFalse(client.existType(client.type(null, SCHEMA, renamed)));
        } finally {
            dropType(type);
            dropType(clone);
            dropType(renamed);
        }
    }

    /**
     * 隐式类型（distinct type）会自动生成 SYSTEM GENERATED 函数（ORIGIN='S'，TEXT 为空），
     * 这些不是用户函数，不应出现在函数列表或按名查询结果中，否则打开/克隆会报定义为空。
     */
    @Test
    public void distinctTypeGeneratedFunctionsAreNotListedAsFunctions() {
        String type = "OBJ_TYPE_GEN";
        String function = "OBJ_FUNC_GEN";
        dropType(type);
        dropFunction(function);
        try {
            client.createType(typeInSchema(SCHEMA, type(type, "INTEGER")));
            assertTrue("隐式类型生成的系统函数不应出现在函数列表",
                    client.selectFunctions(new DBFunctionSelectParam(null, SCHEMA, type)).isEmpty());
            assertNull("隐式类型生成的系统函数不应可按名选中",
                    client.selectFunction(client.functionParam(null, SCHEMA, type)));

            // 用户函数仍应正常出现在列表，确保过滤不会误伤 ORIGIN='Q'
            createFunction(function, 1);
            List<Db2Function> functions = client.selectFunctions(new DBFunctionSelectParam(null, SCHEMA, null));
            assertTrue(functions.stream().anyMatch(item -> function.equalsIgnoreCase(item.getName())));
        } finally {
            dropFunction(function);
            dropType(type);
        }
    }

    /**
     * 三级参数契约入口：父表查询、批量插入与例程参数。
     *
     * <p>{@code selectParentTables} 走共享模板，{@code insertBatch} 与
     * {@code listRoutineParam} 走本轮迁移后的四参签名。</p>
     */
    @Test
    public void contractEntriesUseThreeLevelParameters() throws Exception {
        String parent = "CONTRACT_PARENT";
        String child = "CONTRACT_CHILD";
        String functionName = "CONTRACT_FUNCTION";
        dropTable(child);
        dropTable(parent);
        dropFunction(functionName);
        try {
            execute("CREATE TABLE " + quoted(parent) + " (\"id\" INTEGER NOT NULL PRIMARY KEY)");
            execute("CREATE TABLE " + quoted(child) + " (\"id\" INTEGER NOT NULL PRIMARY KEY,"
                    + " \"parent_id\" INTEGER,"
                    + " CONSTRAINT \"FK_CONTRACT_PARENT\" FOREIGN KEY (\"parent_id\")"
                    + " REFERENCES " + quoted(parent) + " (\"id\"))");

            List<String> parents = client.selectParentTables(client.table(null, SCHEMA, child));
            assertTrue(parents.toString(), parents.stream()
                    .anyMatch(name -> name.equalsIgnoreCase(parent)));

            int result = client.insertBatch(null, SCHEMA, List.of(
                    "INSERT INTO " + quoted(parent) + " (\"id\") VALUES (1)",
                    "INSERT INTO " + quoted(parent) + " (\"id\") VALUES (2)"), false);
            assertTrue("insertBatch result=" + result, result >= 2);
            assertEquals(2, number(scalarValue(
                    "SELECT COUNT(*) FROM " + quoted(parent))).intValue());

            createFunction(functionName, 7);
            List<Db2RoutineParam> params =
                    client.listRoutineParam(new DBRoutineParamSelectParam(null, SCHEMA, functionName, "FUNCTION"));
            assertNotNull(params);
            assertFalse(params.isEmpty());
            assertFalse(client.listFunctionParam(new DBRoutineParamSelectParam(null, SCHEMA, functionName, "FUNCTION")).isEmpty());
        } finally {
            dropFunction(functionName);
            dropTable(child);
            dropTable(parent);
        }
    }

    /**
     * 创建Simple表
     *
     * @param name 名称
     * @param withObjects Objects
     * @param logTable 日志表
     * @param indexName 索引名称
     */
    private static void createSimpleTable(String name, boolean withObjects,
                                          String logTable, String indexName) {
        Db2Table table = new Db2Table();
        table.setSchema(SCHEMA);
        table.setName(name);
        if (withObjects) {
            table.setComment("cloned table");
        }
        Db2Column id = new Db2Column("id");
        id.setType("INTEGER");
        id.setPrimaryKey(true);
        id.setAutoIncrement(true);
        id.setAutoIncrementType("IDENTITY");
        id.setNullable(false);
        Db2Column value = new Db2Column("name");
        value.setType("VARCHAR");
        value.setSize(64);
        value.setNullable(true);
        DBTableCreateParam<Db2Table> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(id, value)));
        if (withObjects) {
            Db2Check check = new Db2Check();
            check.setCreated(true);
            check.setName("OBJ_CHECK");
            check.setClause("LENGTH(\"name\") > 0");
            param.setChecks(DBChecks.of(List.of(check)));
            Db2Index index = new Db2Index();
            index.setCreated(true);
            index.setName(indexName);
            index.setColumns(List.of(new DBIndexColumn("name")));
            param.setIndexes(DBIndexs.of(List.of(index)));
            Db2Trigger trigger = new Db2Trigger();
            trigger.setCreated(true);
            trigger.setName("OBJ_TRIGGER");
            trigger.setPolicy("AFTER INSERT");
            trigger.setDefinition("INSERT INTO " + quoted(logTable)
                    + "(\"name\") VALUES ('triggered')");
            param.setTriggers(DBTriggers.of(List.of(trigger)));
        }
        client.createTable(param);
    }

    /**
     * 创建视图
     *
     * @param name 名称
     * @param definition 参数
     * @param comment 参数
     */
    private static void createView(String name, String definition, String comment) {
        Db2View view = new Db2View();
        view.setSchema(SCHEMA);
        view.setName(name);
        view.setDefinition(definition);
        view.setComment(comment);
        DBViewCreateParam<Db2View> param = new DBViewCreateParam<>(view);
        param.setSchema(SCHEMA);
        param.setView(view);
        client.createView(param);
    }

    /**
     * 获取sequence
     *
     * @param name 名称
     * @param start 参数
     * @param increment 参数
     * @param cache 缓存
     * @param cycle 参数
     * @return 处理结果
     */
    private static Db2Sequence sequence(String name, long start, long increment,
                                        long cache, boolean cycle) {
        Db2Sequence sequence = new Db2Sequence(name);
        sequence.setSchema(SCHEMA);
        sequence.setCurrentVal(BigInteger.valueOf(start));
        sequence.setIncrementBy(BigInteger.valueOf(increment));
        sequence.setMinVal(BigInteger.ONE);
        sequence.setMaxVal(BigInteger.valueOf(1_000_000));
        sequence.setCacheSize(BigInteger.valueOf(cache));
        sequence.setCycle(cycle);
        sequence.setOrder(false);
        return sequence;
    }

    /**
     * 创建Sequence
     *
     * @param sequence 参数
     */
    private static void createSequence(Db2Sequence sequence) {
        DBSequenceCreateParam<Db2Sequence> param = new DBSequenceCreateParam<>(null, SCHEMA);
        param.setSchema(SCHEMA);
        param.setSequence(sequence);
        client.createSequence(param);
    }

    /**
     * 获取function
     *
     * @param name 名称
     * @param delta 参数
     * @return 处理结果
     */
    private static Db2Function function(String name, int delta) {
        Db2Function function = new Db2Function();
        function.setSchema(SCHEMA);
        function.setName(name);
        function.setDefinition("RETURN P_VALUE + " + delta);
        function.setParams(List.of(routineParam("P_VALUE", "INTEGER", "IN", 1)));
        function.setReturnParam(routineParam(null, "INTEGER", "OUT", 0));
        return function;
    }

    /**
     * 创建Function
     *
     * @param name 名称
     * @param delta 参数
     */
    private static void createFunction(String name, int delta) {
        DBFunctionCreateParam<Db2Function> param = new DBFunctionCreateParam<>(null, SCHEMA);
        param.setSchema(SCHEMA);
        param.setFunction(function(name, delta));
        client.createFunction(param);
    }

    /**
     * 获取procedure
     *
     * @param name 名称
     * @param table 表
     * @param expression 参数
     * @return 处理结果
     */
    private static Db2Procedure procedure(String name, String table, String expression) {
        Db2Procedure procedure = new Db2Procedure();
        procedure.setSchema(SCHEMA);
        procedure.setName(name);
        procedure.setDefinition("INSERT INTO " + quoted(table)
                + "(\"id\") VALUES (" + expression + ")");
        procedure.setParams(List.of(routineParam("VALUE", "INTEGER", "IN", 1)));
        return procedure;
    }

    /**
     * 创建Procedure
     *
     * @param name 名称
     * @param table 表
     * @param expression 参数
     */
    private static void createProcedure(String name, String table, String expression) {
        DBProcedureCreateParam<Db2Procedure> param = new DBProcedureCreateParam<>(null, SCHEMA);
        param.setSchema(SCHEMA);
        param.setProcedure(procedure(name, table, expression));
        client.createProcedure(param);
    }

    /**
     * 获取routine参数
     *
     * @param name 名称
     * @param type 类型
     * @param mode 模式
     * @param position 位置
     * @return 处理结果
     */
    private static Db2RoutineParam routineParam(String name, String type,
                                                String mode, int position) {
        Db2RoutineParam param = new Db2RoutineParam();
        param.setName(name);
        param.setType(type);
        param.setMode(mode);
        param.setPosition(position);
        return param;
    }

    /**
     * 获取类型InSchema
     *
     * @param schema 参数
     * @param type 类型
     * @return 处理结果
     */
    private static Db2TypeDefinition typeInSchema(String schema, Db2TypeDefinition type) {
        type.setSchema(schema);
        return type;
    }

    /**
     * 获取类型
     *
     * @param name 名称
     * @param sourceType 来源类型
     * @return 处理结果
     */
    private static Db2TypeDefinition type(String name, String sourceType) {
        Db2TypeDefinition type = new Db2TypeDefinition();
        type.setName(name);
        type.setObjectType("T");
        type.setCreateDefinition("CREATE TYPE " + quoted(name)
                + " AS " + sourceType);
        return type;
    }

    /**
     * 获取下一个Sequence
     *
     * @param name 名称
     * @return 处理结果
     */
    private static long nextSequence(String name) {
        return scalar("VALUES NEXT VALUE FOR " + quoted(name));
    }

    /**
     * 获取行数量
     *
     * @param table 表
     * @return 处理结果
     */
    private static long rowCount(String table) {
        return scalar("SELECT COUNT(*) AS \"value\" FROM " + quoted(table));
    }

    /**
     * 获取scalar
     *
     * @param sql SQL
     * @return 处理结果
     */
    private static long scalar(String sql) {
        Object value = scalarValue(sql);
        return number(value).longValue();
    }

    /**
     * 获取scalar字符串
     *
     * @param sql SQL
     * @return 结果字符串
     */
    private static String scalarString(String sql) {
        return Objects.toString(scalarValue(sql), null);
    }

    /**
     * 获取scalar值
     *
     * @param sql SQL
     * @return 处理结果
     */
    private static Object scalarValue(String sql) {
        var record = execute(sql).getRecords().getFirst();
        return record.getValue(record.columns().iterator().next());
    }

    /**
     * 执行
     *
     * @param sql SQL
     * @return 处理结果
     */
    private static ShellDb2ExecuteResult execute(String sql) {
        DBQueryResults<ShellDb2ExecuteResult> results = client.executeSql(null, SCHEMA, sql);
        assertTrue(results.getErrMsg(), results.isSuccess());
        ShellDb2ExecuteResult result = results.getResults().getFirst();
        assertTrue(result.getMsg(), result.isSuccess());
        return result;
    }

    /**
     * 执行结果
     *
     * @param sql SQL
     * @return 处理结果
     */
    private static ShellDb2ExecuteResult executeResult(String sql) {
        DBQueryResults<ShellDb2ExecuteResult> results = client.executeSql(null, SCHEMA, sql);
        return results.getResults().getFirst();
    }

    /**
     * 获取数值
     *
     * @param value 值
     * @return 处理结果
     */
    private static Number number(Object value) {
        return Objects.requireNonNull((Number) value);
    }

    /**
     * 获取quoted
     *
     * @param name 名称
     * @return 结果字符串
     */
    private static String quoted(String name) {
        return "\"" + SCHEMA + "\".\"" + name + "\"";
    }

    /**
     * 获取routine名称
     *
     * @param name 名称
     * @return 结果字符串
     */
    private static String routineName(String name) {
        return quoted(name);
    }

    /**
     * 查找索引
     *
     * @param indexes 参数
     * @param name 名称
     * @return 处理结果
     */
    private static Db2Index findIndex(List<Db2Index> indexes, String name) {
        return indexes.stream().filter(item -> item.getName().equalsIgnoreCase(name))
                .findFirst().orElse(null);
    }

    /**
     * 执行drop表处理
     *
     * @param name 名称
     */
    private static void dropTable(String name) {
        try { client.dropTable(client.table(null, SCHEMA, name)); } catch (Exception ignored) { }
    }

    /**
     * 执行dropDemo表处理
     *
     * @param name 名称
     */
    private static void dropDemoTable(String name) {
        try { client.dropTable(client.table(null, "DEMO", name)); } catch (Exception ignored) { }
    }

    /**
     * 执行drop视图处理
     *
     * @param name 名称
     */
    private static void dropView(String name) {
        try {
            Db2View view = new Db2View();
            view.setSchema(SCHEMA);
            view.setName(name);
            client.dropView(view);
        } catch (Exception ignored) { }
    }

    /**
     * 执行drop索引处理
     *
     * @param name 名称
     */
    private static void dropIndex(String name) {
        try {
            Db2Index index = selectIndex(SCHEMA, name);
            if (index != null) {
                client.dropIndex(index);
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * 执行dropTrigger处理
     *
     * @param name 名称
     */
    private static void dropTrigger(String name) {
        try {
            DBTrigger t = new DBTriggerBase(client.getDialect());
            t.setSchema(SCHEMA);
            t.setName(name);
            client.dropTrigger(t);
        } catch (Exception ignored) {
        }
    }

    /**
     * 执行dropSequence处理
     *
     * @param name 名称
     */
    private static void dropSequence(String name) {
        try {
            Db2Sequence sequence = new Db2Sequence(name);
            sequence.setSchema(SCHEMA);
            client.dropSequence(sequence);
        } catch (Exception ignored) { }
    }

    /**
     * 执行dropFunction处理
     *
     * @param name 名称
     */
    private static void dropFunction(String name) {
        try {
            Db2Function function = new Db2Function();
            function.setSchema(SCHEMA);
            function.setName(name);
            client.dropFunction(function);
        } catch (Exception ignored) { }
    }

    /**
     * 执行dropProcedure处理
     *
     * @param name 名称
     */
    private static void dropProcedure(String name) {
        try {
            Db2Procedure procedure = new Db2Procedure();
            procedure.setSchema(SCHEMA);
            procedure.setName(name);
            client.dropProcedure(procedure);
        } catch (Exception ignored) { }
    }

    /**
     * 执行drop类型处理
     *
     * @param name 名称
     */
    private static void dropType(String name) {
        try {
            var object = client.type(null, SCHEMA, name);
            object.setObjectType("T");
            client.dropType(object);
        } catch (Exception ignored) { }
    }

    /**
     * 打开客户端
     *
     * @return 处理结果
     * @throws Throwable 异常
     */
    private static ShellDb2Client openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        if (testDriver != null) {
            var driverVersions = testDriver.getVersions();
            var driverVersion = driverVersions == null || driverVersions.isEmpty()
                    ? null : driverVersions.get(0);
            ShellDBProviderConfig.select(connect, testDriver.getId(),
                    driverVersion == null ? null : driverVersion.getVersion(),
                    driverVersion == null ? null : driverVersion.getSource());
        }
        connect.setType(ShellPrototype.DB2);
        connect.setHost(HOST + ":" + PORT);
        connect.setDatabase(DATABASE);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellDb2Client db2Client = new ShellDb2Client(connect);
        db2Client.start(10_000);
        assertTrue(db2Client.isConnected());
        return db2Client;
    }

    /**
     * 获取属性
     *
     * @param property 属性
     * @param environment 参数
     * @param defaultValue 默认值值
     * @return 结果字符串
     */
    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property,
                System.getenv().getOrDefault(environment, defaultValue));
    }

    /**
     * 判断是否为Reachable
     *
     * @param host 主机
     * @param port 端口
     * @return 是否满足条件
     */
    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    /**
     * 按名称查询索引
     *
     * @param schema 模式名称
     * @param name   索引名称
     * @return 索引，不存在时返回null
     */
    private static Db2Index selectIndex(String schema, String name) {
        return client.selectIndexes(client.indexesParam(null, schema, null)).stream()
                .filter(index -> name.equalsIgnoreCase(index.getName()))
                .findFirst()
                .orElse(null);
    }

}
