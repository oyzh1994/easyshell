package cn.oyzh.easyshell.db2;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.trigger.DBTriggers;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.db2.object.Db2Check;
import cn.oyzh.easyshell.db2.object.Db2Column;
import cn.oyzh.easyshell.db2.object.Db2ForeignKey;
import cn.oyzh.easyshell.db2.generator.table.Db2TableAlertSqlGenerator;
import cn.oyzh.easyshell.db2.generator.table.Db2TableCreateSqlGenerator;
import cn.oyzh.easyshell.db2.object.Db2Index;
import cn.oyzh.easyshell.db2.object.Db2Record;
import cn.oyzh.easyshell.db2.object.Db2Schema;
import cn.oyzh.easyshell.db2.object.Db2Table;
import cn.oyzh.easyshell.db2.object.Db2Trigger;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.query.db2.ShellDb2ExecuteResult;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverManager;
import cn.oyzh.fx.db.driver.JdbcDriverRegistry;
import cn.oyzh.fx.db.query.DBQueryResults;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;

/**
 * DB2 表设计完整生命周期集成测试。
 *
 * <p>所有表结构操作都通过 {@link ShellDb2Client#createTable} 和
 * {@link ShellDb2Client#alertTable} 执行，并通过客户端目录查询和真实数据操作
 * 验证结构、注释、约束及触发器行为。</p>
 *
 * @author oyzh
 * @since 2026-11-30
 */
public class Db2TableDesignClientIntegrationTest {

    private static final String HOST = property("db2.host", "DB2_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("db2.port", "DB2_PORT", "15000"));
    private static final String DATABASE = property("db2.database", "DB2_DATABASE", "TESTDB");
    private static final String USER = property("db2.user", "DB2_USER", "db2inst1");
    private static final String PASSWORD = property("db2.password", "DB2_PASSWORD", "easyshell");
    private static final String SCHEMA = "ESDB2DESIGN";

    private static ShellDb2Client client;
    private static JdbcDriverManager testDriverManager;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("DB2 endpoint is not reachable", isReachable(HOST, PORT));
        ShellDb2ColumnUtil.init();
        // DB2Client 按内置 provider id（db2-jcc）取驱动，必须走应用真实驱动上下文；
        // 之前这里改用隔离 manager 会导致 connect 时找不到 db2-jcc。
        ShellJdbcDriverContext.initialize();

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
     * 创建表时同时建立字段、主键、注释、索引、检查、外键和触发器。
     */
    @Test
    public void createsCompleteTableDesignThroughClientEntry() {
        String parentName = "DESIGN_PARENT";
        String logName = "DESIGN_LOG";
        String tableName = "DESIGN_FULL";
        dropObject(parentName);
        dropObject(logName);
        dropObject(tableName);
        try {
            Db2Table parent = table(parentName, "parent table");
            Db2Column parentId = identityColumn("id", true);
            Db2Column parentCode = column("code", "VARCHAR", 20, false, null);
            client.createTable(createParam(parent, List.of(parentId, parentCode)));

            Db2Table log = table(logName, "trigger log");
            Db2Column logId = identityColumn("id", true);
            Db2Column event = column("event", "VARCHAR", 40, true, null);
            client.createTable(createParam(log, List.of(logId, event)));

            Db2Table design = table(tableName, "complete design table");
            Db2Column id = identityColumn("id", true);
            id.setComment("identity primary key");
            Db2Column parentIdColumn = column("parent_id", "INTEGER", 4, false, null);
            Db2Column age = column("age", "INTEGER", 4, true, null);
            age.setComment("age in years");
            Db2Column name = column("name", "VARCHAR", 40, true, "design name");

            Db2Check check = check("check_design_age", "\"age\" > 0");
            Db2Index index = index("idx_design_name", false, "name");
            Db2ForeignKey foreignKey = foreignKey("fk_design_parent", "parent_id",
                    parentName, "id", "CASCADE");
            Db2Trigger trigger = trigger("trg_design_after_insert", "AFTER INSERT",
                    "INSERT INTO " + quoted(logName) + "(\"event\") VALUES ('created')");

            DBTableCreateParam<Db2Table> param = createParam(design,
                    List.of(id, parentIdColumn, age, name));
            param.setChecks(DBChecks.of(List.of(check)));
            param.setIndexes(DBIndexs.of(List.of(index)));
            param.setForeignKeys(DBForeignKeys.of(List.of(foreignKey)));
            param.setTriggers(DBTriggers.of(List.of(trigger)));

            String preview = String.join("\n", DBTableCreateSqlGenerator.generateSql(param, Db2TableCreateSqlGenerator.class));
            assertTrue(preview, preview.contains("PRIMARY KEY (\"id\")"));
            assertTrue(preview, preview.contains("CHECK (\"age\" > 0)"));
            assertTrue(preview, preview.contains("CREATE INDEX"));
            assertTrue(preview, preview.contains("FOREIGN KEY"));
            assertTrue(preview, preview.contains("CREATE TRIGGER"));
            assertTrue(preview, preview.contains("COMMENT ON TABLE"));
            assertTrue(preview, preview.contains("COMMENT ON COLUMN"));

            client.createTable(param);

            Db2Table loaded = client.selectTable(client.tableParam(null, SCHEMA, tableName));
            assertEquals("complete design table", loaded.getComment());
            DBColumns<Db2Column> columns = columns(tableName);
            assertEquals(4, columns.size());
            assertTrue(columns.column("id").isPrimaryKey());
            assertTrue(columns.column("id").isAutoIncrement());
            assertEquals("identity primary key", columns.column("id").getComment());
            assertEquals("age in years", columns.column("age").getComment());
            assertEquals("design name", columns.column("name").getComment());
            assertEquals(1, columns.primaryKeys().size());
            assertTrue(equalsName(columns.primaryKeys().getFirst().getName(), "id"));

            Db2Index loadedIndex = findIndex(client.selectIndexes(client.indexesParam(null, SCHEMA, tableName)), "idx_design_name");
            assertNotNull(loadedIndex);
            assertEquals(List.of("name"), loadedIndex.getColumns().stream()
                    .map(DBIndexColumn::getColumnName).toList());

                    Db2Check loadedCheck = findCheck(client.selectChecks(new DBCheckSelectParam(null, SCHEMA, tableName)), "check_design_age");
            assertNotNull(loadedCheck);
            assertTrue(loadedCheck.getClause().toUpperCase(Locale.ROOT).contains("AGE"));

            Db2ForeignKey loadedForeignKey = findForeignKey(
            client.selectForeignKeys(new DBForeignKeySelectParam(null, SCHEMA, tableName)), "fk_design_parent");
            assertNotNull(loadedForeignKey);
            assertEquals(List.of("parent_id"), loadedForeignKey.getColumns());
            assertEquals(parentName, loadedForeignKey.getReferencedTable());
            assertEquals("CASCADE", loadedForeignKey.getDeletePolicy().toUpperCase(Locale.ROOT));

            Db2Trigger loadedTrigger = findTrigger(
            client.selectTriggers(DBTriggerSelectParam.of(null, SCHEMA, tableName)), "trg_design_after_insert");
            assertNotNull(loadedTrigger);
            assertEquals("AFTER INSERT", loadedTrigger.getPolicy());

            execute("INSERT INTO " + quoted(parentName) + "(\"code\") VALUES ('P')");
            long parentIdValue = queryLong("SELECT \"id\" AS \"value\" FROM " + quoted(parentName));
            execute("INSERT INTO " + quoted(tableName)
                    + "(\"parent_id\",\"age\",\"name\") VALUES ("
                    + parentIdValue + ",18,'Alice')");
            assertEquals(1, queryLong("SELECT COUNT(*) AS \"value\" FROM " + quoted(logName)));
            assertFalse(executeSql("INSERT INTO " + quoted(tableName)
                    + "(\"parent_id\",\"age\",\"name\") VALUES ("
                    + parentIdValue + ",0,'Invalid')").isSuccess());
        } finally {
            dropObject(tableName);
            dropObject(logName);
            dropObject(parentName);
        }
    }

    /**
     * 覆盖字段新增、改名、类型/长度修改、删除、默认值及表/字段注释修改。
     */
    @Test
    public void updatesColumnsDefaultsAndCommentsThroughClientEntry() {
        String tableName = "DESIGN_COLUMNS";
        dropObject(tableName);
        try {
            Db2Table table = table(tableName, "columns original");
            Db2Column id = identityColumn("id", true);
            Db2Column name = column("name", "VARCHAR", 20, false, null);
            name.setComment("name original");
            Db2Column obsolete = column("obsolete", "VARCHAR", 20, true, null);
            Db2Column dropMe = column("drop_me", "INTEGER", 4, true, null);
            client.createTable(createParam(table, List.of(id, name, obsolete, dropMe)));
            execute("INSERT INTO " + quoted(tableName)
                    + "(\"name\",\"obsolete\",\"drop_me\") VALUES ('alpha','remove',7)");

                    Db2Table alteredTable = client.selectTable(client.tableParam(null, SCHEMA, tableName));
            alteredTable.setComment("columns updated");
            List<Db2Column> allColumns = new ArrayList<>(client.selectColumns(
                    new DBColumnSelectParam(SCHEMA, SCHEMA, tableName)));
            Db2Column loadedName = findColumn(allColumns, "name");
            loadedName.setSize(40);
            loadedName.setComment("name updated");
            Db2Column loadedDropMe = findColumn(allColumns, "drop_me");
            loadedDropMe.setName("legacy_name");
            loadedDropMe.setComment("renamed column");
            findColumn(allColumns, "obsolete").setDeleted(true);

            Db2Column note = column("note", "VARCHAR", 120, true, "optional note");
            note.setCreated(true);
            Db2Column status = column("status", "VARCHAR", 10, true, "row status");
            status.setCreated(true);
            status.setDefaultValue("new");
            allColumns.add(note);
            allColumns.add(status);

            DBTableAlertParam<Db2Table> param = alterParam(alteredTable, allColumns);
            param.setIdentitySupported(client.supportsIdentity());
            String preview = String.join("\n", DBTableAlertSqlGenerator.generateSql(param, Db2TableAlertSqlGenerator.class));
            assertTrue(preview, preview.contains("\"name\" SET DATA TYPE VARCHAR(40)"));
            assertTrue(preview, preview.contains("\"legacy_name\""));
            assertTrue(preview, preview.contains("\"status\""));
            assertTrue(preview, preview.contains("REORG TABLE"));
            client.alertTable(param);

            Db2Table loadedTable = client.selectTable(client.tableParam(null, SCHEMA, tableName));
            assertEquals("columns updated", loadedTable.getComment());
            DBColumns<Db2Column> updated = columns(tableName);
            assertNull(updated.column("obsolete"));
            assertNotNull(updated.column("legacy_name"));
            assertNotNull(updated.column("note"));
            assertNotNull(updated.column("status"));
            assertEquals(Integer.valueOf(40), updated.column("name").getSize());
            assertEquals("name updated", updated.column("name").getComment());
            assertEquals("renamed column", updated.column("legacy_name").getComment());
            assertEquals("optional note", updated.column("note").getComment());
            assertTrue(updated.column("status").getDefaultValueString().contains("new"));

            Db2Record row = queryFirst("SELECT \"name\",\"legacy_name\",\"status\",\"note\" FROM "
                    + quoted(tableName));
            assertEquals("alpha", row.getValue("name"));
            assertEquals(7, number(row.getValue("legacy_name")).intValue());
            assertEquals("new", row.getValue("status"));
            assertNull(row.getValue("note"));
        } finally {
            dropObject(tableName);
        }
    }

    /**
     * 覆盖主键从 id 切换到 code，并验证新主键约束真实生效。
     */
    @Test
    public void changesPrimaryKeyThroughClientEntry() {
        String tableName = "DESIGN_PRIMARY_KEY";
        dropObject(tableName);
        try {
            Db2Table table = table(tableName, null);
            Db2Column id = identityColumn("id", true);
            Db2Column code = column("code", "VARCHAR", 20, false, null);
            Db2Column payload = column("payload", "VARCHAR", 40, true, null);
            client.createTable(createParam(table, List.of(id, code, payload)));

            List<Db2Column> allColumns = new ArrayList<>(client.selectColumns(
                    new DBColumnSelectParam(SCHEMA, SCHEMA, tableName)));
            Db2Column loadedId = findColumn(allColumns, "id");
            Db2Column loadedCode = findColumn(allColumns, "code");
            loadedId.setPrimaryKey(false);
            loadedCode.setPrimaryKey(true);

            DBTableAlertParam<Db2Table> param = alterParam(
            client.selectTable(client.tableParam(null, SCHEMA, tableName)), allColumns);
            param.setPrimaryKeys(client.selectPrimaryKeys(client.table(null, SCHEMA, tableName)));
            param.setExistAutoIncrement(client.existAutoIncrement(client.table(null, SCHEMA, tableName)));
            client.alertTable(param);

            DBColumns<Db2Column> alteredColumns = columns(tableName);
            assertFalse(alteredColumns.column("id").isPrimaryKey());
            assertTrue(alteredColumns.column("code").isPrimaryKey());
            execute("INSERT INTO " + quoted(tableName)
                    + "(\"code\",\"payload\") VALUES ('K1','first')");
            assertFalse(executeSql("INSERT INTO " + quoted(tableName)
                    + "(\"code\",\"payload\") VALUES ('K1','duplicate')").isSuccess());
        } finally {
            dropObject(tableName);
        }
    }

    /**
     * 覆盖索引新增、改名/改列/唯一性修改和删除。
     */
    @Test
    public void managesIndexesThroughClientEntry() {
        String tableName = "DESIGN_INDEX";
        dropObject(tableName);
        try {
            Db2Table table = table(tableName, null);
            Db2Column id = identityColumn("id", true);
            Db2Column name = column("name", "VARCHAR", 40, true, null);
            Db2Column age = column("age", "INTEGER", 4, true, null);
            Db2Index nameIndex = index("idx_design_col_name", false, "name");
            Db2Index ageIndex = index("idx_design_col_age", false, "age");
            DBTableCreateParam<Db2Table> createParam = createParam(table, List.of(id, name, age));
            createParam.setIndexes(DBIndexs.of(List.of(nameIndex, ageIndex)));
            client.createTable(createParam);

            List<Db2Index> indexes = new ArrayList<>(client.selectIndexes(client.indexesParam(null, SCHEMA, tableName)));
            Db2Index changed = findIndex(indexes, "idx_design_col_name");
            assertNotNull(changed);
            changed.setName("idx_design_col_name_v2");
            changed.setUnique(true);
            changed.setColumns(List.of(
                    new DBIndexColumn("name"),
                    new DBIndexColumn("age")));
            Db2Index deleted = findIndex(indexes, "idx_design_col_age");
            assertNotNull(deleted);
            deleted.setDeleted(true);
            Db2Index created = index("idx_design_col_age_v2", false, "age");
            indexes.add(created);

            DBTableAlertParam<Db2Table> param = alterParam(
            client.selectTable(client.tableParam(null, SCHEMA, tableName)), columns(tableName));
            param.setIndexes(DBIndexs.of(indexes));
            client.alertTable(param);

            List<Db2Index> loaded = client.selectIndexes(client.indexesParam(null, SCHEMA, tableName));
            assertNull(findIndex(loaded, "idx_design_col_name"));
            assertNull(findIndex(loaded, "idx_design_col_age"));
            Db2Index loadedChanged = findIndex(loaded, "idx_design_col_name_v2");
            assertNotNull(loadedChanged);
            assertTrue(loadedChanged.isUnique());
            assertEquals(2, loadedChanged.getColumns().size());
            assertNotNull(findIndex(loaded, "idx_design_col_age_v2"));

            execute("INSERT INTO " + quoted(tableName)
                    + "(\"name\",\"age\") VALUES ('same',1)");
            assertFalse(executeSql("INSERT INTO " + quoted(tableName)
                    + "(\"name\",\"age\") VALUES ('same',1)").isSuccess());
        } finally {
            dropObject(tableName);
        }
    }

    /**
     * DB2 删除列后必须 REORG，否则同批次新建索引会因 REORG PENDING 失败。
     */
    @Test
    public void dropsColumnBeforeCreatingUniqueIndexThroughClientEntry() {
        String tableName = "DESIGN_DROP_INDEX";
        dropObject(tableName);
        try {
            Db2Table table = table(tableName, null);
            Db2Column id = identityColumn("id", true);
            Db2Column c = column("c", "VARCHAR", 20, false, null);
            Db2Column d1 = column("d1", "VARCHAR", 20, true, null);
            client.createTable(createParam(table, List.of(id, c, d1)));

            Db2Table loadedTable = client.selectTable(client.tableParam(null, SCHEMA, tableName));
            List<Db2Column> allColumns = new ArrayList<>(columns(tableName));
            findColumn(allColumns, "d1").setDeleted(true);
            Db2Index created = index("idx_design_unique_c", true, "c");

            DBTableAlertParam<Db2Table> param = alterParam(loadedTable, allColumns);
            param.setIndexes(DBIndexs.of(List.of(created)));
            String preview = String.join("\n", DBTableAlertSqlGenerator.generateSql(param, Db2TableAlertSqlGenerator.class));
            assertTrue(preview, preview.contains("REORG TABLE"));
            client.alertTable(param);

            assertNull(columns(tableName).column("d1"));
            Db2Index loadedIndex = findIndex(
                    client.selectIndexes(client.indexesParam(null, SCHEMA, tableName)),
                    "idx_design_unique_c");
            assertNotNull(loadedIndex);
            assertTrue(loadedIndex.isUnique());
            execute("INSERT INTO " + quoted(tableName) + "(\"c\") VALUES ('same')");
            assertFalse(executeSql("INSERT INTO " + quoted(tableName)
                    + "(\"c\") VALUES ('same')").isSuccess());
        } finally {
            dropObject(tableName);
        }
    }

    /**
     * 覆盖检查约束新增、改名/改表达式、删除以及真实校验行为。
     */
    @Test
    public void managesChecksThroughClientEntry() {
        String tableName = "DESIGN_CHECK";
        dropObject(tableName);
        try {
            Db2Table table = table(tableName, null);
            Db2Column id = identityColumn("id", true);
            Db2Column name = column("name", "VARCHAR", 40, true, null);
            Db2Column age = column("age", "INTEGER", 4, true, null);
            Db2Check ageCheck = check("check_design_min_age", "\"age\" > 0");
            Db2Check nameCheck = check("check_design_name", "LENGTH(\"name\") >= 1");
            DBTableCreateParam<Db2Table> createParam = createParam(table, List.of(id, name, age));
            createParam.setChecks(DBChecks.of(List.of(ageCheck, nameCheck)));
            client.createTable(createParam);

            List<Db2Check> checks = new ArrayList<>(client.selectChecks(new DBCheckSelectParam(null, SCHEMA, tableName)));
            Db2Check changed = findCheck(checks, "check_design_min_age");
            assertNotNull(changed);
            changed.setName("check_design_min_age_v2");
            changed.setClause("\"age\" > 10");
            findCheck(checks, "check_design_name").setDeleted(true);
            checks.add(check("check_design_name_length", "LENGTH(\"name\") >= 2"));

            DBTableAlertParam<Db2Table> param = alterParam(
            client.selectTable(client.tableParam(null, SCHEMA, tableName)), columns(tableName));
            param.setChecks(DBChecks.of(checks));
            client.alertTable(param);

            List<Db2Check> loaded = client.selectChecks(new DBCheckSelectParam(null, SCHEMA, tableName));
            assertNull(findCheck(loaded, "check_design_min_age"));
            assertNull(findCheck(loaded, "check_design_name"));
            assertNotNull(findCheck(loaded, "check_design_min_age_v2"));
            assertNotNull(findCheck(loaded, "check_design_name_length"));

            assertFalse(executeSql("INSERT INTO " + quoted(tableName)
                    + "(\"name\",\"age\") VALUES ('ab',10)").isSuccess());
            assertFalse(executeSql("INSERT INTO " + quoted(tableName)
                    + "(\"name\",\"age\") VALUES ('a',11)").isSuccess());
            execute("INSERT INTO " + quoted(tableName)
                    + "(\"name\",\"age\") VALUES ('ab',11)");
        } finally {
            dropObject(tableName);
        }
    }

    /**
     * 覆盖外键新增、修改、删除及级联删除行为。
     */
    @Test
    public void managesForeignKeysThroughClientEntry() {
        String parentOne = "DESIGN_FK_PARENT_1";
        String parentTwo = "DESIGN_FK_PARENT_2";
        String parentThree = "DESIGN_FK_PARENT_3";
        String child = "DESIGN_FK_CHILD";
        dropObject(child);
        dropObject(parentOne);
        dropObject(parentTwo);
        dropObject(parentThree);
        try {
            createIdentityKeyTable(parentOne);
            createIdentityKeyTable(parentTwo);
            createIdentityKeyTable(parentThree);
            long parentOneId = insertIdentityKeyRow(parentOne);
            long parentTwoId = insertIdentityKeyRow(parentTwo);
            long parentThreeId = insertIdentityKeyRow(parentThree);

            Db2Table table = table(child, null);
            Db2Column id = identityColumn("id", true);
            Db2Column p1 = column("parent_1_id", "INTEGER", 4, true, null);
            Db2Column p2 = column("parent_2_id", "INTEGER", 4, true, null);
            Db2Column p3 = column("parent_3_id", "INTEGER", 4, true, null);
            Db2ForeignKey first = foreignKey("fk_design_parent_1",
                    "parent_1_id", parentOne, "id", "CASCADE");
            Db2ForeignKey second = foreignKey("fk_design_parent_2",
                    "parent_2_id", parentTwo, "id", "NO ACTION");
            DBTableCreateParam<Db2Table> createParam = createParam(table, List.of(id, p1, p2, p3));
            createParam.setForeignKeys(DBForeignKeys.of(List.of(first, second)));
            client.createTable(createParam);

            execute("INSERT INTO " + quoted(child)
                    + "(\"parent_1_id\",\"parent_2_id\") VALUES ("
                    + parentOneId + "," + parentTwoId + ")");
            assertFalse(executeSql("INSERT INTO " + quoted(child)
                    + "(\"parent_1_id\") VALUES (999999)").isSuccess());

            List<Db2ForeignKey> foreignKeys = new ArrayList<>(
            client.selectForeignKeys(new DBForeignKeySelectParam(null, SCHEMA, child)));
            Db2ForeignKey changed = findForeignKey(foreignKeys, "fk_design_parent_1");
            assertNotNull(changed);
            changed.setDeletePolicy("RESTRICT");
            Db2ForeignKey deleted = findForeignKey(foreignKeys, "fk_design_parent_2");
            assertNotNull(deleted);
            deleted.setDeleted(true);
            foreignKeys.add(foreignKey("fk_design_parent_3",
                    "parent_3_id", parentThree, "id", "CASCADE"));

            DBTableAlertParam<Db2Table> param = alterParam(
            client.selectTable(client.tableParam(null, SCHEMA, child)), columns(child));
            param.setForeignKeys(DBForeignKeys.of(foreignKeys));
            client.alertTable(param);

            List<Db2ForeignKey> loaded = client.selectForeignKeys(new DBForeignKeySelectParam(null, SCHEMA, child));
            assertNotNull(findForeignKey(loaded, "fk_design_parent_1"));
            assertNull(findForeignKey(loaded, "fk_design_parent_2"));
            Db2ForeignKey cascade = findForeignKey(loaded, "fk_design_parent_3");
            assertNotNull(cascade);
            assertEquals("CASCADE", cascade.getDeletePolicy().toUpperCase(Locale.ROOT));

            execute("INSERT INTO " + quoted(child)
                    + "(\"parent_1_id\",\"parent_3_id\") VALUES ("
                    + parentOneId + "," + parentThreeId + ")");
            long beforeDelete = queryLong("SELECT COUNT(*) AS \"value\" FROM " + quoted(child));
            execute("DELETE FROM " + quoted(parentThree) + " WHERE \"id\" = " + parentThreeId);
            long afterDelete = queryLong("SELECT COUNT(*) AS \"value\" FROM " + quoted(child));
            assertEquals(beforeDelete - 1, afterDelete);
        } finally {
            dropObject(child);
            dropObject(parentOne);
            dropObject(parentTwo);
            dropObject(parentThree);
        }
    }

    /**
     * 覆盖 BEFORE/AFTER × INSERT/UPDATE/DELETE 六类触发器，以及触发器修改、
     * 删除和新增。
     */
    @Test
    public void managesTriggerTypesThroughClientEntry() {
        String source = "DESIGN_TRIGGER_SOURCE";
        String log = "DESIGN_TRIGGER_LOG";
        dropObject(source);
        dropObject(log);
        try {
            Db2Table logTable = table(log, null);
            Db2Column logId = identityColumn("id", true);
            Db2Column event = column("event", "VARCHAR", 20, true, null);
            client.createTable(createParam(logTable, List.of(logId, event)));

            Db2Table sourceTable = table(source, null);
            Db2Column id = identityColumn("id", true);
            Db2Column value = column("value", "INTEGER", 4, true, null);
            List<Db2Trigger> triggers = new ArrayList<>();
            triggers.add(trigger("trg_design_bi", "BEFORE INSERT",
                    insertLog(log, "BI")));
            triggers.add(trigger("trg_design_ai", "AFTER INSERT",
                    insertLog(log, "AI")));
            triggers.add(trigger("trg_design_bu", "BEFORE UPDATE",
                    insertLog(log, "BU")));
            triggers.add(trigger("trg_design_au", "AFTER UPDATE",
                    insertLog(log, "AU")));
            triggers.add(trigger("trg_design_bd", "BEFORE DELETE",
                    insertLog(log, "BD")));
            triggers.add(trigger("trg_design_ad", "AFTER DELETE",
                    insertLog(log, "AD")));
            DBTableCreateParam<Db2Table> createParam = createParam(sourceTable, List.of(id, value));
            createParam.setTriggers(DBTriggers.of(triggers));
            client.createTable(createParam);

            List<Db2Trigger> initial = client.selectTriggers(DBTriggerSelectParam.of(null, SCHEMA, source));
            Set<String> expectedTriggerNames = Set.of("trg_design_bi", "trg_design_ai",
                    "trg_design_bu", "trg_design_au", "trg_design_bd", "trg_design_ad");
            assertTrue(initial.stream().map(Db2Trigger::getName)
                    .map(String::toLowerCase).toList().containsAll(expectedTriggerNames));
            assertEquals(Set.of("BEFORE INSERT", "AFTER INSERT", "BEFORE UPDATE",
                            "AFTER UPDATE", "BEFORE DELETE", "AFTER DELETE"),
                    new HashSet<>(initial.stream()
                            .filter(item -> expectedTriggerNames.contains(
                                    item.getName().toLowerCase(Locale.ROOT)))
                            .map(Db2Trigger::getPolicy).toList()));

            execute("INSERT INTO " + quoted(source) + "(\"value\") VALUES (1)");
            execute("UPDATE " + quoted(source) + " SET \"value\" = 2");
            execute("DELETE FROM " + quoted(source));
            Set<String> initialEvents = new HashSet<>(queryStrings(
                    "SELECT \"event\" AS \"value\" FROM " + quoted(log)));
            assertTrue(initialEvents.containsAll(Set.of("BI", "AI", "BU", "AU", "BD", "AD")));

            execute("DELETE FROM " + quoted(log));
            List<Db2Trigger> changedTriggers = new ArrayList<>(
            client.selectTriggers(DBTriggerSelectParam.of(null, SCHEMA, source)));
            Db2Trigger changed = findTrigger(changedTriggers, "trg_design_bi");
            assertNotNull(changed);
            changed.setDefinition(insertLog(log, "BI2"));
            Db2Trigger deleted = findTrigger(changedTriggers, "trg_design_ad");
            assertNotNull(deleted);
            deleted.setDeleted(true);
            changedTriggers.add(trigger("trg_design_au2", "AFTER UPDATE",
                    insertLog(log, "AU2")));

                    DBTableAlertParam<Db2Table> param = new DBTableAlertParam<>(client.selectTable(client.tableParam(null, SCHEMA, source)));
                    param.setTable(client.selectTable(client.tableParam(null, SCHEMA, source)));
            param.setTriggers(DBTriggers.of(changedTriggers));
            client.alertTable(param);

            List<Db2Trigger> loaded = client.selectTriggers(DBTriggerSelectParam.of(null, SCHEMA, source));
            assertNotNull(findTrigger(loaded, "trg_design_bi"));
            assertNull(findTrigger(loaded, "trg_design_ad"));
            assertNotNull(findTrigger(loaded, "trg_design_au2"));

            execute("INSERT INTO " + quoted(source) + "(\"value\") VALUES (3)");
            execute("UPDATE " + quoted(source) + " SET \"value\" = 4");
            execute("DELETE FROM " + quoted(source));
            Set<String> updatedEvents = new HashSet<>(queryStrings(
                    "SELECT \"event\" AS \"value\" FROM " + quoted(log)));
            assertTrue(updatedEvents.containsAll(
                    Set.of("BI2", "AI", "BU", "AU", "AU2", "BD")));
        } finally {
            dropObject(source);
            dropObject(log);
        }
    }

    /**
     * 表设计执行失败时必须整体回滚，不能留下新增字段或部分注释更新。
     */
    @Test
    public void rollsBackFailedTableDesignChange() {
        String tableName = "DESIGN_ROLLBACK";
        dropObject(tableName);
        try {
            Db2Table table = table(tableName, "rollback original");
            Db2Column id = identityColumn("id", true);
            Db2Column name = column("name", "VARCHAR", 40, true, null);
            client.createTable(createParam(table, List.of(id, name)));

            Db2Table alteredTable = client.selectTable(client.tableParam(null, SCHEMA, tableName));
            alteredTable.setComment("must roll back");
            List<Db2Column> allColumns = new ArrayList<>(client.selectColumns(
                    new DBColumnSelectParam(SCHEMA, SCHEMA, tableName)));
            Db2Column note = column("note", "VARCHAR", 100, true, null);
            note.setCreated(true);
            allColumns.add(note);
            DBTableAlertParam<Db2Table> param = alterParam(alteredTable, allColumns);
            param.setChecks(DBChecks.of(List.of(
                    check("check_invalid_rollback", "MISSING_COLUMN > 0"))));

            try {
                client.alertTable(param);
                throw new AssertionError("invalid table design should fail");
            } catch (ShellException expected) {
                assertTrue(expected.getMessage(), expected.getMessage().contains("SQL"));
            }

            DBColumns<Db2Column> loadedColumns = columns(tableName);
            assertNull(loadedColumns.column("note"));
            assertEquals("rollback original",
            client.selectTable(client.tableParam(null, SCHEMA, tableName)).getComment());
        } finally {
            dropObject(tableName);
        }
    }

    /**
     * 获取identity列
     *
     * @param name 名称
     * @param primaryKey primary键
     * @return 处理结果
     */
    private static Db2Column identityColumn(String name, boolean primaryKey) {
        Db2Column column = new Db2Column(name);
        column.setType("INTEGER");
        column.setSize(4);
        column.setPrimaryKey(primaryKey);
        column.setAutoIncrement(true);
        column.setAutoIncrementType("IDENTITY");
        column.setNullable(false);
        return column;
    }

    /**
     * 获取列
     *
     * @param name 名称
     * @param type 类型
     * @param size 大小
     * @param nullable 参数
     * @param comment 参数
     * @return 处理结果
     */
    private static Db2Column column(String name, String type, int size,
                                    boolean nullable, String comment) {
        Db2Column column = new Db2Column(name);
        column.setType(type);
        column.setSize(size);
        column.setNullable(nullable);
        column.setComment(comment);
        return column;
    }

    /**
     * 检查
     *
     * @param name 名称
     * @param clause 参数
     * @return 处理结果
     */
    private static Db2Check check(String name, String clause) {
        Db2Check check = new Db2Check(name);
        check.setCreated(true);
        check.setClause(clause);
        return check;
    }

    /**
     * 获取索引
     *
     * @param name 名称
     * @param unique 参数
     * @param columns 参数
     * @return 处理结果
     */
    private static Db2Index index(String name, boolean unique, String... columns) {
        Db2Index index = new Db2Index();
        index.setCreated(true);
        index.setName(name);
        index.setUnique(unique);
        index.setColumns(java.util.Arrays.stream(columns)
                .map(DBIndexColumn::new).toList());
        return index;
    }

    /**
     * 获取foreign键
     *
     * @param name 名称
     * @param column 列
     * @param referencedTable referenced表
     * @param referencedColumn referenced列
     * @param deletePolicy 删除Policy
     * @return 处理结果
     */
    private static Db2ForeignKey foreignKey(String name, String column,
                                            String referencedTable,
                                            String referencedColumn,
                                            String deletePolicy) {
        Db2ForeignKey foreignKey = new Db2ForeignKey();
        foreignKey.setCreated(true);
        foreignKey.setName(name);
        foreignKey.setColumns(List.of(column));
        foreignKey.setReferencedDatabase(SCHEMA);
        foreignKey.setReferencedTable(referencedTable);
        foreignKey.setReferencedColumns(List.of(referencedColumn));
        foreignKey.setDeletePolicy(deletePolicy);
        foreignKey.setUpdatePolicy("NO ACTION");
        return foreignKey;
    }

    /**
     * 获取trigger
     *
     * @param name 名称
     * @param policy 参数
     * @param definition 参数
     * @return 处理结果
     */
    private static Db2Trigger trigger(String name, String policy, String definition) {
        Db2Trigger trigger = new Db2Trigger();
        trigger.setCreated(true);
        trigger.setName(name);
        trigger.setPolicy(policy);
        trigger.setDefinition(definition);
        return trigger;
    }

    /**
     * 插入日志
     *
     * @param logTable 日志表
     * @param event 事件
     * @return 结果字符串
     */
    private static String insertLog(String logTable, String event) {
        return "INSERT INTO " + quoted(logTable)
                + "(\"event\") VALUES ('" + event + "')";
    }

    /**
     * 获取表
     *
     * @param name 名称
     * @param comment 参数
     * @return 处理结果
     */
    private static Db2Table table(String name, String comment) {
        Db2Table table = new Db2Table();
        table.setSchema(SCHEMA);
        table.setName(name);
        table.setComment(comment);
        return table;
    }

    /**
     * 创建参数
     *
     * @param table 表
     * @param columns 参数
     * @return 处理结果
     */
    private static DBTableCreateParam<Db2Table> createParam(Db2Table table, List<Db2Column> columns) {
        for (Db2Column column : columns) {
            column.setSchema(table.getSchema());
            column.setTableName(table.getName());
        }
        DBTableCreateParam<Db2Table> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(columns));
        return param;
    }

    /**
     * 获取alter参数
     *
     * @param table 表
     * @param columns 参数
     * @return 处理结果
     */
    private static DBTableAlertParam<Db2Table> alterParam(Db2Table table, List<Db2Column> columns) {
        DBTableAlertParam<Db2Table> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(columns));
        param.setPrimaryKeys(client.selectPrimaryKeys(client.table(null, SCHEMA, table.getName())));
        param.setExistAutoIncrement(client.existAutoIncrement(client.table(null, SCHEMA, table.getName())));
        return param;
    }

    /**
     * 创建Identity键表
     *
     * @param tableName 表名称
     */
    private static void createIdentityKeyTable(String tableName) {
        Db2Table table = table(tableName, null);
        client.createTable(createParam(table, List.of(
                identityColumn("id", true),
                column("name", "VARCHAR", 20, false, null))));
    }

    /**
     * 插入Identity键行
     *
     * @param tableName 表名称
     * @return 处理结果
     */
    private static long insertIdentityKeyRow(String tableName) {
        execute("INSERT INTO " + quoted(tableName) + "(\"name\") VALUES ('parent')");
        return queryLong("SELECT \"id\" AS \"value\" FROM " + quoted(tableName)
                + " ORDER BY \"id\" DESC FETCH FIRST 1 ROW ONLY");
    }

    /**
     * 获取columns
     *
     * @param tableName 表名称
     * @return 处理结果
     */
    private static DBColumns<Db2Column> columns(String tableName) {
        return new DBColumns<>(client.selectColumns(
                new DBColumnSelectParam(SCHEMA, SCHEMA, tableName)));
    }

    /**
     * 查找列
     *
     * @param columns 参数
     * @param name 名称
     * @return 处理结果
     */
    private static Db2Column findColumn(List<Db2Column> columns, String name) {
        return columns.stream().filter(column -> equalsName(column.getName(), name))
                .findFirst().orElse(null);
    }

    /**
     * 查找索引
     *
     * @param indexes 参数
     * @param name 名称
     * @return 处理结果
     */
    private static Db2Index findIndex(List<Db2Index> indexes, String name) {
        return indexes.stream().filter(index -> equalsName(index.getName(), name))
                .findFirst().orElse(null);
    }

    /**
     * 查找Check
     *
     * @param checks 参数
     * @param name 名称
     * @return 处理结果
     */
    private static Db2Check findCheck(List<Db2Check> checks, String name) {
        return checks.stream().filter(check -> equalsName(check.getName(), name))
                .findFirst().orElse(null);
    }

    /**
     * 查找Foreign键
     *
     * @param foreignKeys foreignKeys
     * @param name 名称
     * @return 处理结果
     */
    private static Db2ForeignKey findForeignKey(List<Db2ForeignKey> foreignKeys, String name) {
        return foreignKeys.stream().filter(fk -> equalsName(fk.getName(), name))
                .findFirst().orElse(null);
    }

    /**
     * 查找Trigger
     *
     * @param triggers 参数
     * @param name 名称
     * @return 处理结果
     */
    private static Db2Trigger findTrigger(List<Db2Trigger> triggers, String name) {
        return triggers.stream().filter(trigger -> equalsName(trigger.getName(), name))
                .findFirst().orElse(null);
    }

    /**
     * 比较名称
     *
     * @param left 参数
     * @param right 参数
     * @return 是否满足条件
     */
    private static boolean equalsName(String left, String right) {
        return left != null && right != null && left.equalsIgnoreCase(right);
    }

    /**
     * 执行
     *
     * @param sql SQL
     * @return 处理结果
     */
    private static ShellDb2ExecuteResult execute(String sql) {
        DBQueryResults<ShellDb2ExecuteResult> results = executeSql(sql);
        assertTrue(results.getErrMsg(), results.isSuccess());
        return results.getResults().getFirst();
    }

    /**
     * 执行SQL
     *
     * @param sql SQL
     * @return 处理结果
     */
    private static DBQueryResults<ShellDb2ExecuteResult> executeSql(String sql) {
        return client.executeSql(null, SCHEMA, sql);
    }

    /**
     * 查询First
     *
     * @param sql SQL
     * @return 处理结果
     */
    private static Db2Record queryFirst(String sql) {
        return execute(sql).getRecords().getFirst();
    }

    /**
     * 查询Long
     *
     * @param sql SQL
     * @return 处理结果
     */
    private static long queryLong(String sql) {
        return number(queryFirst(sql).getValue("value")).longValue();
    }

    /**
     * 查询Strings
     *
     * @param sql SQL
     * @return 结果字符串
     */
    private static List<String> queryStrings(String sql) {
        return execute(sql).getRecords().stream()
                .map(record -> Objects.toString(record.getValue("value"), null))
                .toList();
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
     * @param tableName 表名称
     * @return 结果字符串
     */
    private static String quoted(String tableName) {
        return "\"" + SCHEMA + "\".\"" + tableName + "\"";
    }

    /**
     * 打开客户端
     *
     * @return 处理结果
     * @throws Throwable 异常
     */
    private static ShellDb2Client openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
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
     * 执行drop对象处理
     *
     * @param tableName 表名称
     */
    private static void dropObject(String tableName) {
        try {
            client.executeSqlSimple(null, SCHEMA, "DROP TABLE " + quoted(tableName));
        } catch (Exception ignored) {
        }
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
}
