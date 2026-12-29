package cn.oyzh.easyshell.firebird;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.exception.ShellExceptionParser;
import cn.oyzh.easyshell.firebird.object.FirebirdColumn;
import cn.oyzh.easyshell.firebird.object.FirebirdFunction;
import cn.oyzh.easyshell.firebird.object.FirebirdIndex;
import cn.oyzh.easyshell.firebird.object.FirebirdProcedure;
import cn.oyzh.easyshell.firebird.object.FirebirdRoutineParam;
import cn.oyzh.easyshell.firebird.object.FirebirdSequence;
import cn.oyzh.easyshell.firebird.object.FirebirdTable;
import cn.oyzh.easyshell.firebird.object.FirebirdTypeDefinition;
import cn.oyzh.easyshell.firebird.object.FirebirdView;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.query.firebird.ShellFirebirdExplainResult;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBRoutineParamSelectParam;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.*;

/**
 * Firebird 客户端真库集成测试。
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class FirebirdClientIntegrationTest {

    private static final String HOST = property("firebird.host", "FIREBIRD_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("firebird.port", "FIREBIRD_PORT", "13050"));
    private static final String USER = property("firebird.user", "FIREBIRD_USER", "SYSDBA");
    private static final String PASSWORD = property("firebird.password", "FIREBIRD_PASSWORD", "masterkey");
    private static final String DATABASE = property("firebird.database", "FIREBIRD_DATABASE", "/firebird/data/easyshell.fdb");
    private static final String SCHEMA = "SYSDBA";

    private static ShellFirebirdClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("Firebird endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        cn.oyzh.easyshell.util.firebird.ShellFirebirdColumnUtil.init();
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
    public void connectionAndMetadata() {
        assertTrue(client.selectProduct().toUpperCase(Locale.ROOT).contains("FIREBIRD"));
        assertTrue(client.selectVersion(), !client.selectVersion().isBlank());
        assertEquals(1, client.selectSchemas(null).size());
        assertEquals(SCHEMA, client.selectSchemas(null).get(0).getName());
        List<FirebirdTypeDefinition> types = client.selectTypes(new DBTypeSelectParam(null, SCHEMA));
        FirebirdTypeDefinition tCode = types.stream()
                .filter(type -> "T_CODE".equalsIgnoreCase(type.getName()))
                .findFirst().orElseThrow();
        assertTrue(tCode.getCreateDefinition(), tCode.getCreateDefinition().toUpperCase(Locale.ROOT).contains("CREATE DOMAIN"));
        assertTrue(client.existType(tCode));
        assertTrue(client.showCreateType(tCode).toUpperCase(Locale.ROOT).contains("CREATE DOMAIN"));
    }

    @Test
    public void dropTableWithDependentViewReportsDatabaseError() {
        for (String cleanup : List.of("DROP VIEW V_DROP_ERROR_VIEW", "DROP TABLE DROP_ERROR_TABLE")) {
            try {
                client.executeSqlSimple(null, SCHEMA, cleanup);
            } catch (Exception ignored) {
            }
        }
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE DROP_ERROR_TABLE (ID INTEGER PRIMARY KEY)");
        client.executeSqlSimple(null, SCHEMA, "CREATE VIEW V_DROP_ERROR_VIEW AS SELECT ID FROM DROP_ERROR_TABLE");
        Throwable error = null;
        try {
            client.dropTable(client.selectTable(tableParam("DROP_ERROR_TABLE")));
        } catch (Exception ex) {
            error = ex;
        } finally {
            try {
                client.executeSqlSimple(null, SCHEMA, "DROP VIEW V_DROP_ERROR_VIEW");
            } catch (Exception ignored) {
            }
            try {
                client.executeSqlSimple(null, SCHEMA, "DROP TABLE DROP_ERROR_TABLE");
            } catch (Exception ignored) {
            }
        }
        assertNotNull(error);
        String message = ShellExceptionParser.INSTANCE.apply(error);
        assertTrue(message, message.contains("dependencies"));
        assertFalse(message, message.contains("UndeclaredThrowableException"));
    }

    @Test
    public void tableLifecycle() throws Exception {
        for (String cleanup : List.of("DROP VIEW VIEW_CONTRACT_RENAMED", "DROP VIEW VIEW_CONTRACT_CLONE", "DROP VIEW VIEW_CONTRACT",
                "DROP PROCEDURE P_CONTRACT", "DROP FUNCTION F_CONTRACT_PARAMS", "DROP FUNCTION F_CONTRACT", "DROP SEQUENCE SEQ_CONTRACT", "DROP TABLE CONTRACT_TABLE_RENAMED",
                "DROP TABLE CONTRACT_TABLE_CLONE", "DROP TABLE CONTRACT_TABLE")) {
            try {
                client.executeSqlSimple(null, SCHEMA, cleanup);
            } catch (Exception ignored) {
            }
        }
        String tableName = "CONTRACT_TABLE";
        client.executeSqlSimple(null, SCHEMA, "RECREATE TABLE " + tableName + " (ID INTEGER GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, NAME VARCHAR(100), AMOUNT DECIMAL(18,4), NOTE VARCHAR(50) DEFAULT 'x')");
        FirebirdTable table = new FirebirdTable();
        table.setSchema(SCHEMA);
        table.setName(tableName);
        List<FirebirdColumn> columns = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, tableName));
        assertEquals(4, columns.size());
        FirebirdColumn id = columns.stream().filter(c -> "ID".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
        assertNotNull(id.getType());
        assertTrue(id.isAutoIncrement());
        String ddl = client.showCreateTable(table);
        assertTrue(ddl, ddl.toUpperCase(Locale.ROOT).contains("CREATE TABLE"));
        assertTrue(ddl, ddl.toUpperCase(Locale.ROOT).contains("IDENTITY"));
        assertNotNull(client.selectTable(tableParam(tableName)));
        assertTrue(client.selectTablesSimple(null, SCHEMA).stream().anyMatch(t -> tableName.equalsIgnoreCase(t.getName())));

        client.executeSqlSimple(null, SCHEMA, "CREATE INDEX IDX_CONTRACT_NAME ON " + tableName + " (NAME)");
        DBIndexSelectParam idxParam = new DBIndexSelectParam(null, SCHEMA, null);
        idxParam.setTableName(tableName);
        List<FirebirdIndex> indexes = client.selectIndexes(idxParam);
        assertFalse(indexes.isEmpty());
        FirebirdIndex indexProbe = new FirebirdIndex();
        indexProbe.setSchema(SCHEMA);
        indexProbe.setTableName(tableName);
        indexProbe.setName(indexes.get(0).getName());
        String indexDefinition = client.selectIndexDefinition(indexProbe);
        assertNotNull(indexDefinition);
        assertTrue(indexDefinition, indexDefinition.toUpperCase(Locale.ROOT).contains("IDX_CONTRACT_NAME"));
        client.executeSqlSimple(null, SCHEMA, "CREATE SEQUENCE SEQ_CONTRACT");
        FirebirdSequence sequence = client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_CONTRACT"));
        assertNotNull(sequence);
        assertNull(sequence.getMinVal());
        assertEquals(BigInteger.ONE, sequence.getInitialVal());
        assertTrue(sequence.getCreateDefinition().toUpperCase(Locale.ROOT).contains("START WITH"));
        FirebirdSequence sequenceUpdate = new FirebirdSequence("SEQ_CONTRACT");
        sequenceUpdate.setSchema(SCHEMA);
        sequenceUpdate.setCurrentVal(BigInteger.valueOf(1000));
        sequenceUpdate.setIncrementBy(BigInteger.TEN);
        DBSequenceAlertParam<FirebirdSequence> sequenceAlertParam = new DBSequenceAlertParam<>(null, SCHEMA);
        sequenceAlertParam.setSequence(sequenceUpdate);
        sequenceAlertParam.setOriginalSequence(sequence);
        client.alertSequence(sequenceAlertParam);
        FirebirdSequence updatedSequence = client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_CONTRACT"));
        assertEquals(BigInteger.valueOf(1000), updatedSequence.getCurrentVal());
        assertEquals(BigInteger.TEN, updatedSequence.getIncrementBy());
        DBQueryResults<ShellFirebirdExplainResult> explainResults = client.explainSql(null, SCHEMA, "SELECT * FROM " + tableName + " WHERE ID = 1");
        assertNotNull(explainResults);
        assertFalse(explainResults.isEmpty());
        ShellFirebirdExplainResult explainResult = explainResults.getResults().get(0);
        assertTrue(explainResult.isSuccess());
        assertEquals(1, explainResult.getColumns().size());
        assertFalse(explainResult.getRecords().isEmpty());
        client.executeSqlSimple(null, SCHEMA, "CREATE OR ALTER VIEW VIEW_CONTRACT (ID, NAME) AS SELECT ID, NAME FROM " + tableName);
        FirebirdView view = client.selectView(new DBViewSelectParam(null, SCHEMA, "VIEW_CONTRACT"));
        assertNotNull(view);
        assertTrue(client.existView(view));
        List<FirebirdColumn> viewColumns = client.viewColumns(new DBColumnSelectParam(null, SCHEMA, "VIEW_CONTRACT"));
        assertFalse(viewColumns.isEmpty());
        assertTrue(viewColumns.stream().filter(c -> "ID".equalsIgnoreCase(c.getName())).findFirst().orElseThrow().isPrimaryKey());
        String viewDdl = client.showCreateView(view);
        assertTrue(viewDdl, viewDdl.toUpperCase(Locale.ROOT).contains("VIEW"));

        client.executeSqlSimple(null, SCHEMA, "CREATE OR ALTER FUNCTION F_CONTRACT () RETURNS INTEGER AS BEGIN RETURN 42; END");
        FirebirdFunction function = client.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "F_CONTRACT"));
        assertNotNull(function);
        assertNotNull(client.listFunctionParam(new DBRoutineParamSelectParam(null, SCHEMA, "F_CONTRACT", "FUNCTION")));
        assertTrue(client.showCreateFunction(function).toUpperCase(Locale.ROOT).contains("FUNCTION"));

        FirebirdFunction paramsFunction = new FirebirdFunction();
        paramsFunction.setName("F_CONTRACT_PARAMS");
        paramsFunction.setSchema(SCHEMA);
        paramsFunction.setDefinition("BEGIN RETURN 32; END");
        FirebirdRoutineParam inputParam = new FirebirdRoutineParam();
        inputParam.setName("P_TEXT");
        inputParam.setType("VARCHAR");
        paramsFunction.setParams(List.of(inputParam));
        FirebirdRoutineParam returnParam = new FirebirdRoutineParam();
        returnParam.setType("VARCHAR");
        paramsFunction.setReturnParam(returnParam);
        DBFunctionCreateParam<FirebirdFunction> createParam = new DBFunctionCreateParam<>(null, SCHEMA);
        createParam.setFunction(paramsFunction);
        client.createFunction(createParam);
        FirebirdFunction createdParamsFunction = client.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "F_CONTRACT_PARAMS"));
        assertNotNull(createdParamsFunction);
        assertTrue(client.showCreateFunction(createdParamsFunction).toUpperCase(Locale.ROOT).contains("VARCHAR"));
        client.dropFunction(createdParamsFunction);

        client.executeSqlSimple(null, SCHEMA, "CREATE OR ALTER PROCEDURE P_CONTRACT (A INTEGER) RETURNS (B INTEGER) AS BEGIN B = A + 1; SUSPEND; END");
        FirebirdProcedure procedure = client.selectProcedure(new DBProcedureSelectParam(null, SCHEMA, "P_CONTRACT"));
        assertNotNull(procedure);
        assertNotNull(client.listProcedureParam(new DBRoutineParamSelectParam(null, SCHEMA, "P_CONTRACT", "PROCEDURE")));
        assertTrue(client.showCreateProcedure(procedure).toUpperCase(Locale.ROOT).contains("PROCEDURE"));

        client.cloneTable(new DBCloneParam(null, SCHEMA, tableName, "CONTRACT_TABLE_CLONE", true));
        assertNotNull(client.selectTable(tableParam("CONTRACT_TABLE_CLONE")));
        client.renameTable(new DBRenameParam(null, SCHEMA, "CONTRACT_TABLE_CLONE", "CONTRACT_TABLE_RENAMED"));
        assertNotNull(client.selectTable(tableParam("CONTRACT_TABLE_RENAMED")));
        client.dropTable(client.selectTable(tableParam("CONTRACT_TABLE_RENAMED")));

        client.cloneView(new DBCloneParam(null, SCHEMA, "VIEW_CONTRACT", "VIEW_CONTRACT_CLONE", false));
        assertNotNull(client.selectView(new DBViewSelectParam(null, SCHEMA, "VIEW_CONTRACT_CLONE")));
        client.renameView(new DBRenameParam(null, SCHEMA, "VIEW_CONTRACT_CLONE", "VIEW_CONTRACT_RENAMED"));
        assertNotNull(client.selectView(new DBViewSelectParam(null, SCHEMA, "VIEW_CONTRACT_RENAMED")));
        client.dropView(client.selectView(new DBViewSelectParam(null, SCHEMA, "VIEW_CONTRACT_RENAMED")));
        client.dropView(view);

        client.dropProcedure(procedure);
        client.dropFunction(function);
        client.executeSqlSimple(null, SCHEMA, "DROP SEQUENCE SEQ_CONTRACT");
        client.executeSqlSimple(null, SCHEMA, "DROP INDEX IDX_CONTRACT_NAME");
        client.dropTable(table);
    }

    private static DBTableSelectParam tableParam(String tableName) {
        DBTableSelectParam param = new DBTableSelectParam(null, SCHEMA);
        param.setTableName(tableName);
        return param;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static String property(String key, String envKey, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(envKey);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }
}