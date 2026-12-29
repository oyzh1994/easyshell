package cn.oyzh.easyshell.firebird;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.query.firebird.ShellFirebirdExecuteResult;
import cn.oyzh.easyshell.firebird.object.FirebirdColumn;
import cn.oyzh.easyshell.firebird.object.FirebirdForeignKey;
import cn.oyzh.easyshell.firebird.object.FirebirdFunction;
import cn.oyzh.easyshell.firebird.object.FirebirdIndex;
import cn.oyzh.easyshell.firebird.object.FirebirdProcedure;
import cn.oyzh.easyshell.firebird.object.FirebirdRecord;
import cn.oyzh.easyshell.firebird.object.FirebirdRecordPrimaryKey;
import cn.oyzh.easyshell.firebird.object.FirebirdSequence;
import cn.oyzh.easyshell.firebird.object.FirebirdTable;
import cn.oyzh.easyshell.firebird.object.FirebirdTrigger;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.firebird.ShellFirebirdColumnUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.object.DBObjects;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.easyshell.firebird.object.FirebirdRoutineParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Firebird 初始化脚本通过查询页执行链路（DBSqlParser + executeSql）的真库验证。
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class FirebirdInitScriptIntegrationTest {

    private static final String HOST = property("firebird.host", "FIREBIRD_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("firebird.port", "FIREBIRD_PORT", "13050"));

    private static final String USER = property("firebird.user", "FIREBIRD_USER", "SYSDBA");

    private static final String PASSWORD = property("firebird.password", "FIREBIRD_PASSWORD", "masterkey");

    private static final String DATABASE = property("firebird.database", "FIREBIRD_DATABASE", "/firebird/data/easyshell.fdb");

    private static ShellFirebirdClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("Firebird endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellFirebirdColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.FIREBIRD);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(DATABASE);
        connect.setConnectTimeOut(5);
        client = new ShellFirebirdClient(connect);
        client.start(5000);
        assertTrue(client.isConnected());
    }

    @AfterClass
    public static void tearDown() {
        if (client != null) {
            client.close();
        }
    }

    @Test
    public void executeInitScriptThroughQueryPipeline() throws Exception {
        Path script = Path.of("docker", "firebird", "init.sql");
        assertTrue("缺少 Firebird init 脚本: " + script, Files.exists(script));
        String sql = Files.readString(script);
        DBQueryResults<ShellFirebirdExecuteResult> results = client.executeSql(null, "SYSDBA", sql);
        assertTrue(String.valueOf(results.getErrMsg()), results.isSuccess());
        assertNotNull(results.getResults());
        for (ShellFirebirdExecuteResult result : results.getResults()) {
            assertTrue(result.getContent() + " -> " + result.getMsg(), result.isSuccess());
        }
        assertEquals(4L, count("SELECT COUNT(*) AS CNT FROM object_test"));
        assertEquals(4L, count("SELECT COUNT(*) AS CNT FROM trigger_target"));
        assertEquals(3L, count("SELECT COUNT(*) AS CNT FROM complex_types"));
        assertEquals(3L, count("SELECT COUNT(*) AS CNT FROM RDB$RELATIONS WHERE COALESCE(RDB$SYSTEM_FLAG, 0) = 0 AND RDB$VIEW_BLR IS NULL"));
        assertEquals(3L, count("SELECT COUNT(*) AS CNT FROM RDB$RELATIONS WHERE COALESCE(RDB$SYSTEM_FLAG, 0) = 0 AND RDB$VIEW_BLR IS NOT NULL"));
        assertEquals(2L, count("SELECT COUNT(*) AS CNT FROM RDB$TRIGGERS WHERE COALESCE(RDB$SYSTEM_FLAG, 0) = 0"));
        assertEquals(2L, count("SELECT COUNT(*) AS CNT FROM RDB$PROCEDURES WHERE COALESCE(RDB$SYSTEM_FLAG, 0) = 0"));
        assertEquals(2L, count("SELECT COUNT(*) AS CNT FROM RDB$FUNCTIONS WHERE COALESCE(RDB$SYSTEM_FLAG, 0) = 0"));
        assertEquals(2L, count("SELECT COUNT(*) AS CNT FROM RDB$GENERATORS WHERE COALESCE(RDB$SYSTEM_FLAG, 0) = 0"));
        verifyMetadataNavigation();
        verifyRecordUpdate();
        verifyRoutineCreateAndAlert();
    }

    private static void verifyRoutineCreateAndAlert() {
        FirebirdProcedure procedure = new FirebirdProcedure();
        procedure.setName("P_CREATE_UI_TEST");
        FirebirdRoutineParam input = new FirebirdRoutineParam();
        input.setName("A");
        input.setType("INTEGER");
        input.setMode("IN");
        input.setPosition(1);
        FirebirdRoutineParam output = new FirebirdRoutineParam();
        output.setName("B");
        output.setType("INTEGER");
        output.setMode("OUT");
        output.setPosition(0);
        procedure.setParams(List.of(input, output));
        procedure.setDefinition("BEGIN\n    -- Routine body goes here...\n\n    B = A * 2;\n    SUSPEND;\nEND");
        DBProcedureCreateParam<FirebirdProcedure> create = new DBProcedureCreateParam<>(null, "SYSDBA");
        create.setProcedure(procedure);
        client.createProcedure(create);
        FirebirdProcedure created = client.selectProcedure(new DBProcedureSelectParam(null, "SYSDBA", "P_CREATE_UI_TEST"));
        assertNotNull(created);
        assertNotNull(created.getCreateDefinition());
        assertTrue(created.getCreateDefinition(), created.getCreateDefinition().toUpperCase().contains("RETURNS"));
        assertTrue(created.getCreateDefinition(), created.getCreateDefinition().toUpperCase().contains("\"B\""));
        assertEquals(2, created.getParams().size());
        try {
            created.setDefinition("BEGIN\n    B = A * 3;\n    SUSPEND;\nEND");
            DBProcedureAlertParam<FirebirdProcedure> alert = new DBProcedureAlertParam<>(null, "SYSDBA");
            alert.setProcedure(created);
            client.alertProcedure(alert);
            FirebirdProcedure alerted = client.selectProcedure(new DBProcedureSelectParam(null, "SYSDBA", "P_CREATE_UI_TEST"));
            assertNotNull(alerted);
            assertTrue(alerted.getDefinition(), alerted.getDefinition().contains("A * 3"));
            FirebirdFunction function = new FirebirdFunction();
            function.setName("F_CREATE_UI_TEST");
            FirebirdRoutineParam fin = new FirebirdRoutineParam();
            fin.setName("A");
            fin.setType("INTEGER");
            fin.setMode("IN");
            fin.setPosition(1);
            FirebirdRoutineParam ret = new FirebirdRoutineParam();
            ret.setName("RETURN_VALUE");
            ret.setType("INTEGER");
            ret.setMode("OUT");
            ret.setPosition(0);
            ret.setReturnParam(true);
            function.setParams(new ArrayList<>(List.of(fin, ret)));
            function.setReturnParam(ret);
            function.setDefinition("BEGIN\n    RETURN A * 2;\nEND");
            DBFunctionCreateParam<FirebirdFunction> fcreate = new DBFunctionCreateParam<>(null, "SYSDBA");
            fcreate.setFunction(function);
            client.createFunction(fcreate);
            FirebirdFunction fcreated = client.selectFunction(new DBFunctionSelectParam(null, "SYSDBA", "F_CREATE_UI_TEST"));
            assertNotNull(fcreated);
            assertNotNull(fcreated.getReturnParam());
            fcreated.setDefinition("BEGIN\n    RETURN A * 3;\nEND");
            DBFunctionAlertParam<FirebirdFunction> falert = new DBFunctionAlertParam<>(null, "SYSDBA");
            falert.setFunction(fcreated);
            client.alertFunction(falert);
            FirebirdFunction falerted = client.selectFunction(new DBFunctionSelectParam(null, "SYSDBA", "F_CREATE_UI_TEST"));
            assertNotNull(falerted);
            assertTrue(falerted.getDefinition(), falerted.getDefinition().contains("A * 3"));
            client.dropFunction(falerted);
        } finally {
            FirebirdProcedure drop = client.selectProcedure(new DBProcedureSelectParam(null, "SYSDBA", "P_CREATE_UI_TEST"));
            if (drop != null) {
                client.dropProcedure(drop);
            }
        }
    }

    private static void verifyRecordUpdate() {
        List<FirebirdColumn> columns = client.selectColumns(new DBColumnSelectParam("SYSDBA", null, "COMPLEX_TYPES"));
        DBRecordSelectParam<FirebirdColumn, FirebirdRecordPrimaryKey> select = new DBRecordSelectParam<>("SYSDBA", null, "COMPLEX_TYPES");
        select.setColumns(columns);
        List<FirebirdRecord> records = client.selectRecords(select);
        FirebirdRecord record = records.stream()
                .filter(item -> String.valueOf(item.getValue("ID")).equals("1"))
                .findFirst()
                .orElseThrow();
        FirebirdColumn idColumn = columns.stream()
                .filter(column -> "ID".equalsIgnoreCase(column.getName()))
                .findFirst()
                .orElseThrow();
        FirebirdRecordPrimaryKey primaryKey = new FirebirdRecordPrimaryKey();
        primaryKey.setColumn(idColumn);
        primaryKey.setData(1L);
        primaryKey.setOriginalData(1L);
        DBRecordData update = new DBRecordData();
        Date uiDate = Date.from(LocalDate.of(2026, 12, 2).atStartOfDay(ZoneId.systemDefault()).toInstant());
        Timestamp uiTime = Timestamp.valueOf(LocalDateTime.of(1970, 1, 1, 12, 34, 56));
        Date uiTimestamp = Date.from(LocalDateTime.of(2026, 12, 1, 12, 34, 56)
                .atZone(ZoneId.systemDefault()).toInstant());
        OffsetDateTime uiTimestampTz = OffsetDateTime.of(2026, 12, 1, 12, 34, 56, 0, ZoneOffset.ofHours(8));
        update.put(column(columns, "C_DATE"), uiDate);
        update.put(column(columns, "C_TIME"), uiTime);
        update.put(column(columns, "C_TIMETZ"), "12:34:56.1234+08:00");
        update.put(column(columns, "C_TIMESTAMP"), uiTimestamp);
        update.put(column(columns, "C_TIMESTAMPTZ"), uiTimestampTz);
        DBRecordData original = new DBRecordData();
        for (FirebirdColumn column : columns) {
            original.put(column, record.getValue(column));
        }
        DBRecordUpdateParam<FirebirdRecordPrimaryKey> param = new DBRecordUpdateParam<>("SYSDBA", null);
        param.setTableName("COMPLEX_TYPES");
        param.setPrimaryKey(primaryKey);
        param.setRecord(original);
        param.setUpdateRecord(update);
        assertEquals(1L, client.updateRecord(param));
        FirebirdRecord updated = client.selectRecords(select).stream()
                .filter(item -> String.valueOf(item.getValue("ID")).equals("1"))
                .findFirst()
                .orElseThrow();
        assertEquals("2026-12-02", String.valueOf(updated.getValue("C_DATE")));
        assertTrue(String.valueOf(updated.getValue("C_TIME")), String.valueOf(updated.getValue("C_TIME")).startsWith("12:34:56"));
        assertTrue(String.valueOf(updated.getValue("C_TIMETZ")), String.valueOf(updated.getValue("C_TIMETZ")).contains("12:34:56"));
        assertTrue(String.valueOf(updated.getValue("C_TIMESTAMP")), String.valueOf(updated.getValue("C_TIMESTAMP")).contains("2026-12-01"));
        assertTrue(String.valueOf(updated.getValue("C_TIMESTAMPTZ")), String.valueOf(updated.getValue("C_TIMESTAMPTZ")).contains("2026-12-01"));
    }

    private static FirebirdColumn column(List<FirebirdColumn> columns, String name) {
        return columns.stream()
                .filter(column -> name.equalsIgnoreCase(column.getName()))
                .findFirst()
                .orElseThrow();
    }

    private static void verifyMetadataNavigation() {
        DBTableSelectParam single = new DBTableSelectParam(null, "SYSDBA");
        single.setTableName("OBJECT_TEST");
        FirebirdTable table = client.selectTable(single);
        assertNotNull(table);
        assertNotNull(table.getDefinition());
        assertTrue(table.getDefinition(), table.getDefinition().toUpperCase().contains("UNIQUE"));
        assertTrue(table.getDefinition(), table.getDefinition().toUpperCase().contains("FOREIGN KEY"));
        DBTableSelectParam full = new DBTableSelectParam(null, "SYSDBA");
        full.setFull(true);
        List<FirebirdTable> tables = client.selectTables(full);
        assertEquals(3, tables.size());
        for (FirebirdTable item : tables) {
            assertNotNull(item.getName(), item.getDefinition());
        }
        List<FirebirdForeignKey> foreignKeys = client.selectForeignKeys(new DBForeignKeySelectParam(null, "SYSDBA", "OBJECT_TEST"));
        assertEquals(1, foreignKeys.size());
        FirebirdForeignKey foreignKey = foreignKeys.getFirst();
        assertEquals("OBJECT_TEST", foreignKey.getReferencedTable());
        assertEquals("CODE", foreignKey.getReferencedColumns().getFirst());
        assertEquals("SET NULL", foreignKey.getDeletePolicy());
        assertEquals("NO ACTION", foreignKey.getUpdatePolicy());
        assertTrue(client.existSchema("SYSDBA"));
        assertFalse(client.existSchema("test1"));
        assertEquals(1, client.selectSchemas().size());
        assertEquals("SYSDBA", client.selectSchemas().getFirst().getName());
        assertEquals(3, client.selectTablesSimple(null, "SYSDBA").size());
        List<FirebirdColumn> referencedColumns = client.selectColumns(new DBColumnSelectParam("SYSDBA", null, "OBJECT_TEST"));
        assertTrue(referencedColumns.stream().anyMatch(column -> "CODE".equalsIgnoreCase(column.getName())));
        List<FirebirdIndex> indexes = client.selectIndexes(new DBIndexSelectParam(null, "SYSDBA", null));
        assertTrue(String.valueOf(indexes), !indexes.isEmpty());
        DBObjects<FirebirdSequence> sequences = client.selectSequences(new DBSequenceSelectParam(null, "SYSDBA", null));
        assertEquals(2, sequences.size());
        List<FirebirdFunction> functions = client.selectFunctions(new DBFunctionSelectParam(null, "SYSDBA", null));
        assertEquals(2, functions.size());
        List<FirebirdProcedure> procedures = client.selectProcedures(new DBProcedureSelectParam(null, "SYSDBA", null));
        assertEquals(2, procedures.size());
        DBObjects<FirebirdTrigger> triggers = client.selectTriggers(new DBTriggerSelectParam(null, "SYSDBA", null));
        assertEquals(2, triggers.size());
        verifyIndexDefinitionAndClone();
    }

    private static void verifyIndexDefinitionAndClone() {
        DBIndex query = client.index("SYSDBA", "SYSDBA", "IDX_OBJECT_TEST_PARENT_CODE");
        String definition = client.selectIndexDefinition(query);
        assertNotNull(definition);
        assertTrue(definition, definition.contains("IDX_OBJECT_TEST_PARENT_CODE"));
        String cloneName = "IDX_OBJECT_TEST_PARENT_CODE_CLONE";
        String cloneDefinition = ShellIndexHelper.renameDefinition(definition, cloneName);
        assertTrue(cloneDefinition, cloneDefinition.contains(cloneName));
        assertTrue(cloneDefinition, !cloneDefinition.contains("INDEX \"" + "IDX_OBJECT_TEST_PARENT_CODE" + "\""));
        DBIndexSelectParam tableParam = new DBIndexSelectParam(null, "SYSDBA", null);
        tableParam.setTableName("OBJECT_TEST");
        client.executeIndexSql("SYSDBA", "SYSDBA", List.of(cloneDefinition));
        try {
            List<FirebirdIndex> indexes = client.selectIndexes(tableParam);
            assertTrue(indexes.stream().anyMatch(index -> cloneName.equalsIgnoreCase(index.getName())));
        } finally {
            FirebirdIndex clone = client.selectIndexes(tableParam).stream()
                    .filter(index -> cloneName.equalsIgnoreCase(index.getName()))
                    .findFirst()
                    .orElse(null);
            if (clone != null) {
                client.dropIndex(clone);
            }
        }
    }

    private static long count(String sql) {
        DBQueryResults<ShellFirebirdExecuteResult> results = client.executeSql(null, "SYSDBA", sql);
        assertTrue(String.valueOf(results.getErrMsg()), results.isSuccess());
        ShellFirebirdExecuteResult result = results.getResults().getFirst();
        assertTrue(result.getMsg(), result.isSuccess());
        Object value = result.getRecords().getFirst().getValue("CNT");
        return value instanceof Number number ? number.longValue() : Long.parseLong(String.valueOf(value));
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property, System.getenv().getOrDefault(environment, defaultValue));
    }
}