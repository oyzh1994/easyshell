package cn.oyzh.easyshell.derby;

import cn.oyzh.easyshell.derby.object.*;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.*;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.trigger.DBTriggers;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.*;

public class ShellDerbyFeatureTest {

    private static final String SCHEMA = "PROBE";
    private static Path dir;
    private static ShellDerbyClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Class.forName("cn.oyzh.easyshell.driver.ShellJdbcDriverContext");
        dir = Files.createTempDirectory("easyshell-derby-feature-").resolve("db");
        ShellConnect connect = new ShellConnect();
        connect.setName("derby-feature");
        connect.setType(ShellPrototype.DERBY);
        connect.setOsType(ShellPrototype.DERBY);
        connect.setHost(dir.toString());
        connect.setUser("APP");
        connect.setConnectTimeOut(10);
        connect.setEnvironment("urlMode=file\ncreateIfMissing=true\n");
        client = new ShellDerbyClient(connect);
        client.start(10000);
        client.createSchema(new DerbySchema(SCHEMA));
    }

    @AfterClass
    public static void tearDown() throws Throwable {
        if (client != null) {
            client.close();
        }
    }

    private DBTableSelectParam tableParam(String name) {
        DBTableSelectParam param = new DBTableSelectParam(null, SCHEMA);
        param.setTableName(name);
        return param;
    }

    private DerbyTable tableObj(String name, String... columnNames) {
        DerbyTable table = new DerbyTable(name);
        table.setSchema(SCHEMA);
        List<DerbyColumn> columns = new ArrayList<>();
        for (String columnName : columnNames) {
            DerbyColumn column = new DerbyColumn(columnName);
            column.setType("ID".equals(columnName) || "NAME".equals(columnName) ? "VARCHAR" : "INTEGER");
            if ("ID".equals(columnName) || "NAME".equals(columnName)) {
                column.setSize(50);
            }
            if ("ID".equals(columnName)) {
                column.setPrimaryKey(true);
                column.setNullable(false);
            }
            columns.add(column);
        }
        DBTableCreateParam<DerbyTable> param = new DBTableCreateParam<>(table);
        param.setColumns(DBColumns.of(columns));
        client.createTable(param);
        return table;
    }

    @Test
    public void schemaLifecycle() {
        client.createSchema(new DerbySchema("PROBE_S"));
        assertNotNull(client.findSchema("PROBE_S"));
        // Derby 不支持重命名模式，必须明确拒绝而不是生成非法 SQL
        DerbySchema schema = client.findSchema("PROBE_S");
        schema.initStatus();
        schema.setName("PROBE_S2");
        try {
            client.alterSchema(schema);
            fail("Derby should reject schema rename");
        } catch (Exception expected) {
            // expected
        }
        client.dropSchema(null, "PROBE_S");
        assertNull(client.findSchema("PROBE_S"));
    }

    @Test
    public void tableLifecycle() {
        DerbyTable table = tableObj("T_LIFE", "ID", "NAME");
        assertNotNull(client.selectTable(tableParam("T_LIFE")));
        String ddl = client.showCreateTable(table);
        System.out.println("DDL:\n" + ddl);
        assertTrue(ddl.toUpperCase(Locale.ROOT).contains("CREATE TABLE"));
        List<DerbyColumn> columns = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, "T_LIFE"));
        assertEquals(2, columns.size());
        assertEquals("VARCHAR", columns.stream().filter(c -> "NAME".equalsIgnoreCase(c.getName())).findFirst().orElseThrow().getType());
        assertEquals(50, columns.stream().filter(c -> "NAME".equalsIgnoreCase(c.getName())).findFirst().orElseThrow().getSize().intValue());

        client.renameTable(new DBRenameParam(null, SCHEMA, "T_LIFE", "T_LIFE2"));
        assertNotNull(client.selectTable(tableParam("T_LIFE2")));

        String cloneName = client.cloneTable(new DBCloneParam(null, SCHEMA, "T_LIFE2", "T_LIFE_CLONE", false));
        assertNotNull(cloneName);
        assertNotNull(client.selectTable(tableParam(cloneName)));

        client.dropTable(client.table(null, SCHEMA, cloneName));
        client.dropTable(client.table(null, SCHEMA, "T_LIFE2"));
        assertNull(client.selectTable(tableParam("T_LIFE2")));
    }

    @Test
    public void viewLifecycle() {
        tableObj("T_VIEW", "ID", "NAME");
        DerbyView view = new DerbyView("V_LIFE");
        view.setSchema(SCHEMA);
        view.setDefinition("SELECT ID, NAME FROM " + SCHEMA + ".T_VIEW");
        client.createView(new DBViewCreateParam<>(view));
        DBViewSelectParam viewParam = new DBViewSelectParam(null, SCHEMA, "V_LIFE");
        viewParam.setFull(true);
        DerbyView loaded = client.selectView(viewParam);
        System.out.println("VIEW DEF=" + (loaded == null ? null : loaded.getDefinition()));
        assertNotNull(loaded);
        assertFalse(client.viewColumns(new DBColumnSelectParam(null, SCHEMA, "V_LIFE")).isEmpty());
        String ddl = client.showCreateView(loaded);
        System.out.println("VIEW DDL=" + ddl);
        assertNotNull(ddl);
        assertTrue(ddl.toUpperCase(Locale.ROOT).contains("CREATE VIEW"));
        // alert
        loaded.setDefinition("SELECT ID FROM " + SCHEMA + ".T_VIEW");
        client.alertView(new DBViewAlertParam<>(loaded));
        DBViewSelectParam viewParam2 = new DBViewSelectParam(null, SCHEMA, "V_LIFE");
        viewParam2.setFull(true);
        DerbyView loaded2 = client.selectView(viewParam2);
        System.out.println("VIEW DEF2=" + loaded2.getDefinition());
        assertTrue(loaded2.getDefinition().toUpperCase(Locale.ROOT).contains("SELECT ID FROM"));
        client.dropView(loaded2);
        assertNull(client.selectView(new DBViewSelectParam(null, SCHEMA, "V_LIFE")));
    }

    @Test
    public void indexLifecycle() {
        tableObj("T_INDEX", "ID", "NAME");
        client.executeIndexSql(null, SCHEMA, List.of(
                "CREATE INDEX " + SCHEMA + ".IDX_T_INDEX ON " + SCHEMA + ".T_INDEX (NAME)"));
        List<DerbyIndex> indexes = client.selectIndexes(new DBIndexSelectParam(null, SCHEMA, null));
        System.out.println("INDEXES=" + indexes.stream().map(i -> i.getName() + " def=" + i.getDefinition()).toList());
        assertTrue(indexes.stream().anyMatch(i -> "IDX_T_INDEX".equalsIgnoreCase(i.getName())));
        DerbyIndex index = indexes.stream().filter(i -> "IDX_T_INDEX".equalsIgnoreCase(i.getName())).findFirst().orElseThrow();
        assertEquals("T_INDEX", index.getTableName());
        assertNotNull(client.selectIndexDefinition(index));
        client.dropIndex(index);
        assertTrue(client.selectIndexes(new DBIndexSelectParam(null, SCHEMA, null)).stream()
                .noneMatch(i -> "IDX_T_INDEX".equalsIgnoreCase(i.getName())));
    }

    @Test
    public void triggerLifecycle() {
        tableObj("T_TRG", "ID", "NAME");
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE T_TRG_LOG (ID INT, MSG VARCHAR(30))");
        DerbyTrigger trigger = DerbyTrigger.newTrigger("T_TRG");
        trigger.setName("TRG_LIFE");
        trigger.setSchema(SCHEMA);
        trigger.setPolicy("AFTER INSERT");
        trigger.setDefinition("INSERT INTO " + SCHEMA + ".T_TRG_LOG VALUES (1, 'x')");
        String createSql = trigger.toCreateSql("T_TRG");
        System.out.println("TRIGGER DDL=" + createSql);
        client.executeSqlSimple(null, SCHEMA, createSql);
        DerbyTable table = client.selectTable(tableParam("T_TRG"));
        List<DerbyTrigger> triggers = client.selectTriggers(DBTriggerSelectParam.of(null, SCHEMA, "T_TRG"));
        System.out.println("TRIGGERS=" + triggers.stream().map(t -> t.getName() + " policy=" + t.getPolicy() + " def=" + t.getDefinition() + " create=" + t.getCreateDefinition()).toList());
        assertEquals(1, triggers.size());
        DerbyTrigger loaded = triggers.get(0);
        assertEquals("AFTER INSERT", loaded.getPolicy());
        String ddl = client.showCreateTrigger(loaded);
        System.out.println("TRIGGER SHOW=" + ddl);
        assertNotNull(ddl);
        assertTrue(ddl.toUpperCase(Locale.ROOT).contains("CREATE TRIGGER"));
        client.dropTrigger(loaded);
        assertTrue(client.selectTriggers(DBTriggerSelectParam.of(null, SCHEMA, "T_TRG")).isEmpty());
    }

    @Test
    public void sequenceLifecycle() throws Exception {
        DerbySequence sequence = new DerbySequence("SEQ_LIFE");
        sequence.setSchema(SCHEMA);
        sequence.setCurrentVal(BigInteger.valueOf(10));
        sequence.setIncrementBy(BigInteger.ONE);
        sequence.setMinVal(BigInteger.ONE);
        sequence.setMaxVal(BigInteger.valueOf(1000));
        DBSequenceCreateParam<DerbySequence> createParam = new DBSequenceCreateParam<>(null, SCHEMA);
        createParam.setSequence(sequence);
        client.createSequence(createParam);
        DerbySequence loaded = client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_LIFE"));
        System.out.println("SEQ=" + loaded + " cur=" + (loaded == null ? null : loaded.getCurrentVal()) + " inc=" + (loaded == null ? null : loaded.getIncrementBy()));
        assertNotNull(loaded);
        assertEquals(BigInteger.valueOf(10), loaded.getCurrentVal());
        client.renameSequence(new DBRenameParam(null, SCHEMA, "SEQ_LIFE", "SEQ_LIFE2"));
        DerbySequence renamed = client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_LIFE2"));
        assertNotNull(renamed);
        client.restartSequence(new DBSequenceRestartParam(null, SCHEMA, "SEQ_LIFE2", BigInteger.valueOf(50)));
        DerbySequence restarted = client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_LIFE2"));
        System.out.println("SEQ RESTART cur=" + restarted.getCurrentVal());
        assertEquals(BigInteger.valueOf(50), restarted.getCurrentVal());
        client.dropSequence(restarted);
        assertNull(client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_LIFE2")));
    }

    @Test
    public void routineLifecycle() throws Exception {
        DerbyRoutine function = new DerbyRoutine();
        function.setSchema(SCHEMA);
        function.setName("FN_LIFE");
        function.setType("FUNCTION");
        function.setExternalName("java.lang.Math.abs");
        function.setExternalMethodMode(true);
        function.setDataType("INTEGER");
        List<DerbyRoutineParam> params = new ArrayList<>();
        DerbyRoutineParam p = new DerbyRoutineParam();
        p.setName("A");
        p.setMode("IN");
        p.setType("INTEGER");
        p.setPosition(0);
        params.add(p);
        function.setParams(params);
        DBFunctionCreateParam<DerbyRoutine> createParam = new DBFunctionCreateParam<>(null, SCHEMA);
        createParam.setFunction(function);
        client.createFunction(createParam);
        DerbyRoutine loaded = client.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "FN_LIFE"));
        System.out.println("FN=" + (loaded == null ? null : loaded.getName() + " ext=" + loaded.getExternalName() + " params=" + loaded.getParams() + " type=" + loaded.getType() + " dataType=" + loaded.getDataType()));
        assertNotNull(loaded);
        String ddl = client.showCreateFunction(loaded);
        System.out.println("FN DDL=" + ddl);
        assertNotNull(ddl);
        assertTrue(ddl.toUpperCase(Locale.ROOT).contains("CREATE FUNCTION"));
        assertEquals(7, client.queryLong(null, SCHEMA, "VALUES " + SCHEMA + ".FN_LIFE(-7)"));
        client.dropFunction(loaded);
        assertNull(client.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "FN_LIFE")));
    }
}
