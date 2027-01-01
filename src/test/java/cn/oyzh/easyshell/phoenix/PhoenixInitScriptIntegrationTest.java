package cn.oyzh.easyshell.phoenix;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.phoenix.object.PhoenixColumn;
import cn.oyzh.easyshell.phoenix.object.PhoenixIndex;
import cn.oyzh.easyshell.phoenix.object.PhoenixRecord;
import cn.oyzh.easyshell.phoenix.object.PhoenixSequence;
import cn.oyzh.easyshell.phoenix.object.PhoenixTable;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.phoenix.ShellPhoenixColumnUtil;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Phoenix 初始化脚本通过查询页执行链路（DBSqlParser + executeSql）的真库验证。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class PhoenixInitScriptIntegrationTest {

    private static final String SCHEMA = "DEMO";

    private static ShellPhoenixClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("Phoenix endpoint is not reachable", isReachable("127.0.0.1", 18765));
        ShellJdbcDriverContext.initialize();
        ShellPhoenixColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.PHOENIX);
        connect.setName("phoenix-init-it");
        connect.setHost("127.0.0.1:18765");
        connect.setUser("phoenix");
        connect.setPassword("");
        connect.setConnectTimeOut(10);
        ShellDBProviderConfig.select(connect, "phoenix-jdbc", "6.0.0", "remote");
        client = new ShellPhoenixClient(connect);
        client.start(15000);
        assertTrue("Phoenix client should connect", client.isConnected());
    }

    @AfterClass
    public static void tearDown() {
        if (client != null) {
            client.close();
        }
    }

    @Test
    public void executeInitScriptThroughQueryPipeline() throws Throwable {
        Path script = Path.of("docker", "phoenix", "init.sql");
        assertTrue("缺少 Phoenix init 脚本: " + script, Files.exists(script));
        String sql = Files.readString(script, StandardCharsets.UTF_8);
        // 连续执行两次：覆盖首次初始化与已有视图/依赖场景下的重复执行
        for (int round = 1; round <= 2; round++) {
            DBQueryResults<? extends DBQueryResult> results = client.executeSql(null, SCHEMA, sql);
            assertTrue("round " + round + ": " + results.getErrMsg(), results.isSuccess());
            assertNotNull(results.getResults());
            for (DBQueryResult result : results.getResults()) {
                assertTrue("round " + round + " " + result.getContent() + " -> " + result.getMsg(), result.isSuccess());
            }
            verifyPersistedData(round);
        }
    }

    private static void verifyPersistedData(int round) throws Throwable {
        ShellPhoenixClient observer = new ShellPhoenixClient(client.getShellConnect());
        observer.start(15000);
        try {
            DBRecordSelectParam<?, ?> objectParam = new DBRecordSelectParam<>(null, SCHEMA, "OBJECT_TEST");
            objectParam.setLimit(50L);
            objectParam.setStart(0L);
            assertEquals("round " + round + " OBJECT_TEST", 6L, observer.selectRecordCount(objectParam));
            List<PhoenixRecord> objects = observer.selectRecords(objectParam);
            assertEquals("round " + round + " OBJECT_TEST records", 6, objects.size());
            PhoenixRecord first = objects.stream()
                    .filter(r -> String.valueOf(r.getValue("ID")).equals("1"))
                    .findFirst().orElseThrow();
            assertEquals("ROOT", String.valueOf(first.getValue("CODE")));
            assertEquals("Root Node", String.valueOf(first.getValue("NAME")));

            DBRecordSelectParam<?, ?> complexParam = new DBRecordSelectParam<>(null, SCHEMA, "COMPLEX_TYPES");
            complexParam.setLimit(50L);
            complexParam.setStart(0L);
            assertEquals("round " + round + " COMPLEX_TYPES", 1L, observer.selectRecordCount(complexParam));
            List<PhoenixRecord> complexRecords = observer.selectRecords(complexParam);
            assertEquals("round " + round + " COMPLEX_TYPES records", 1, complexRecords.size());
            List<PhoenixColumn> complexColumns = observer.selectColumns(new DBColumnSelectParam(null, SCHEMA, "COMPLEX_TYPES"));
            PhoenixColumn tinyint = complexColumns.stream()
                    .filter(c -> "C_TINYINT".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
            assertTrue("TINYINT column should support integer editing", tinyint.supportInteger());
            assertTrue("TINYINT should be recognized as integer type", PhoenixColumn.isIntegerType("TINYINT"));
            Object tinyintValue = complexRecords.getFirst().getValue("C_TINYINT");
            assertTrue("TINYINT value should stay numeric instead of string: " + tinyintValue, tinyintValue instanceof Number);
            assertEquals(12, ((Number) tinyintValue).intValue());
            PhoenixColumn cFloat = complexColumns.stream()
                    .filter(c -> "C_FLOAT".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
            assertEquals("FLOAT", cFloat.getType());
            DBTableSelectParam complexTableParam = new DBTableSelectParam(null, SCHEMA);
            complexTableParam.setTableName("COMPLEX_TYPES");
            PhoenixTable complexTable = observer.selectTable(complexTableParam);
            String createDdl = observer.showCreateTable(complexTable);
            assertFalse("Phoenix DDL should not emit unsupported REAL: " + createDdl, createDdl.contains("\"C_FLOAT\" REAL"));
            assertTrue("FLOAT column DDL should use FLOAT: " + createDdl, createDdl.contains("\"C_FLOAT\" FLOAT"));

            List<PhoenixIndex> indexes = observer.selectIndexes(new DBIndexSelectParam(null, SCHEMA, null));
            assertTrue("IDX_OBJECT_TEST_NAME should exist: " + indexes, indexes.stream()
                    .anyMatch(i -> "IDX_OBJECT_TEST_NAME".equalsIgnoreCase(i.getName())
                            && "OBJECT_TEST".equalsIgnoreCase(i.getTableName())));
            List<PhoenixSequence> sequences = observer.selectSequences(new DBSequenceSelectParam(null, SCHEMA, null));
            assertTrue("SEQ_OBJECT_ID should exist: " + sequences, sequences.stream()
                    .anyMatch(s -> "SEQ_OBJECT_ID".equalsIgnoreCase(s.getName())));
        } finally {
            observer.close();
        }
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1500);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
