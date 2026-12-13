package cn.oyzh.easyshell.oracle;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.oracle.object.OracleFunction;
import cn.oyzh.easyshell.oracle.object.OracleRoutineParam;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Oracle 函数高级特征真库回归测试（11g / 23c）。
 *
 * <p>复现用户日志：函数设计页把 PARALLEL_ENABLE / AGGREGATE / PIPELINED /
 * DETERMINISTIC / RESULT_CACHE 全部勾选后保存，Oracle 报 PLS-00630 / PLS-00999。
 * 本用例走产品客户端 createFunction / alertFunction，确保保存路径按真库元数据
 * 归一化非法组合，生成的 DDL 能被 Oracle 接受且函数状态为 VALID。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class OracleFunctionCharacteristicIntegrationTest {

    private static final String HOST = property("oracle.host", "ORACLE_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("oracle.port", "ORACLE_PORT", "21521"));
    private static final String USER = property("oracle.user", "ORACLE_USER", "DEMO");
    private static final String PASSWORD = property("oracle.password", "ORACLE_PASSWORD", "Demo2026");
    private static final String DATABASE = property("oracle.database", "ORACLE_DATABASE", "XE");
    private static final String SCHEMA = property("oracle.schema", "ORACLE_SCHEMA", "DEMO");

    private static final String TYPE = "QA_CHAR_NUM_LIST";
    private static final String SCALAR_FN = "QA_FN_CHAR_SCALAR";
    private static final String OUT_FN = "QA_FN_CHAR_OUT";
    private static final String PIPE_FN = "QA_FN_CHAR_PIPE";
    private static final String BIGINT_FN = "QA_FN_CHAR_BIGINT";

    private static ShellOracleClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("Oracle endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        client = openClient();
        dropFunction(SCALAR_FN);
        dropFunction(OUT_FN);
        dropFunction(PIPE_FN);
        dropFunction(BIGINT_FN);
        execute("CREATE OR REPLACE TYPE " + TYPE + " AS TABLE OF NUMBER");
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                dropFunction(SCALAR_FN);
                dropFunction(OUT_FN);
                dropFunction(PIPE_FN);
                dropFunction(BIGINT_FN);
                execute("DROP TYPE " + TYPE);
            }
        } catch (Exception ignored) {
            // 清理失败不掩盖测试结论
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    /**
     * 标量返回 + 全部特征：PIPELINED 被裁掉，RESULT_CACHE/PARALLEL_ENABLE/DETERMINISTIC 生效，
     * 新建与修改都必须成功（修复前在 assertFunctionValid 处抛 PLS-00630）。
     */
    @Test
    public void scalarReturnWithAllCharacteristicsSurvivesCreateAndAlert() throws Exception {
        String characteristics = "PARALLEL_ENABLE,AGGREGATE,PIPELINED,DETERMINISTIC,RESULT_CACHE";
        OracleFunction function = function(SCALAR_FN, "NUMBER", characteristics, List.of(),
                "BEGIN\n    RETURN 1;\nEND;");
        create(function);
        assertValid(SCALAR_FN);

        function = function(SCALAR_FN, "NUMBER", characteristics, List.of(),
                "BEGIN\n    RETURN 2;\nEND;");
        alert(function);
        assertValid(SCALAR_FN);
        OracleFunction loaded = client.selectFunction(client.functionParam(null, SCHEMA, SCALAR_FN));
        assertNotNull(loaded);
        assertTrue(loaded.getDefinition().contains("RETURN 2"));
        assertFalse("标量函数不应回读 PIPELINED", containsIgnoreCase(loaded.getCharacteristic(), "PIPELINED"));
        assertTrue("标量函数应保留 RESULT_CACHE", containsIgnoreCase(loaded.getCharacteristic(), "RESULT_CACHE"));
    }

    /**
     * OUT 参数 + RESULT_CACHE：Oracle 报 PLS-00999，保存路径必须裁掉 RESULT_CACHE。
     */
    @Test
    public void outParamDropsResultCache() throws Exception {
        OracleRoutineParam out = param("P_OUT", "NUMBER", "OUT");
        OracleFunction function = function(OUT_FN, "NUMBER", "PARALLEL_ENABLE,RESULT_CACHE", List.of(out),
                "BEGIN\n    p_out := 1;\n    RETURN 1;\nEND;");
        create(function);
        assertValid(OUT_FN);
        OracleFunction loaded = client.selectFunction(client.functionParam(null, SCHEMA, OUT_FN));
        assertNotNull(loaded);
        assertFalse("OUT 参数函数不应回读 RESULT_CACHE",
                containsIgnoreCase(loaded.getCharacteristic(), "RESULT_CACHE"));
    }

    /**
     * 集合返回 + PIPELINED + RESULT_CACHE：保留管道特征、裁掉 RESULT_CACHE，函数体真实执行。
     */
    @Test
    public void pipelinedCollectionDropsResultCache() throws Exception {
        OracleFunction function = function(PIPE_FN, TYPE,
                "PIPELINED,PARALLEL_ENABLE,DETERMINISTIC,RESULT_CACHE", List.of(),
                "BEGIN\n    PIPE ROW(1);\n    RETURN;\nEND;");
        create(function);
        assertValid(PIPE_FN);
        OracleFunction loaded = client.selectFunction(client.functionParam(null, SCHEMA, PIPE_FN));
        assertNotNull(loaded);
        assertTrue("集合返回应保留 PIPELINED", containsIgnoreCase(loaded.getCharacteristic(), "PIPELINED"));
        assertFalse("管道函数不应回读 RESULT_CACHE",
                containsIgnoreCase(loaded.getCharacteristic(), "RESULT_CACHE"));
    }

    /**
     * 用户反馈：返回值选 BIGINT 保存报 PLS-00201: 必须声明标识符 'BIGINT'。
     * Oracle DDL 本身能执行但函数编译 INVALID；create/alert 两条路径都必须
     * 把 BIGINT 参数与返回值映射为无精度 NUMBER，最终对象状态为 VALID。
     */
    @Test
    public void bigintReturnAndParamCompileValid() throws Exception {
        OracleRoutineParam bigintParam = param("P_BIG", "BIGINT", "IN");
        OracleFunction function = function(BIGINT_FN, "BIGINT", "", List.of(bigintParam),
                "BEGIN\n    RETURN P_BIG;\nEND;");
        create(function);
        assertValid(BIGINT_FN);

        function = function(BIGINT_FN, "BIGINT", "", List.of(bigintParam),
                "BEGIN\n    RETURN P_BIG + 1;\nEND;");
        alert(function);
        assertValid(BIGINT_FN);
        OracleFunction loaded = client.selectFunction(client.functionParam(null, SCHEMA, BIGINT_FN));
        assertNotNull(loaded);
        assertTrue(loaded.getDefinition().contains("P_BIG + 1"));
    }

    private static void create(OracleFunction function) {
        DBFunctionCreateParam<OracleFunction> param = new DBFunctionCreateParam<>(null, SCHEMA);
        param.setSchema(SCHEMA);
        param.setFunction(function);
        client.createFunction(param);
    }

    private static void alert(OracleFunction function) {
        DBFunctionAlertParam<OracleFunction> param = new DBFunctionAlertParam<>(null, SCHEMA);
        param.setSchema(SCHEMA);
        param.setFunction(function);
        client.alertFunction(param);
    }

    private static OracleFunction function(String name, String returnType, String characteristics,
                                           List<OracleRoutineParam> params, String definition) {
        OracleFunction function = new OracleFunction();
        function.setSchema(SCHEMA);
        function.setName(name);
        function.setCharacteristic(characteristics);
        function.setParams(params);
        OracleRoutineParam ret = new OracleRoutineParam();
        ret.setType(returnType);
        function.setReturnParam(ret);
        function.setDefinition(definition);
        return function;
    }

    private static OracleRoutineParam param(String name, String type, String mode) {
        OracleRoutineParam param = new OracleRoutineParam();
        param.setName(name);
        param.setType(type);
        param.setMode(mode);
        return param;
    }

    private static void assertValid(String name) throws Exception {
        try (PreparedStatement statement = client.getConnManager().connection(SCHEMA).prepareStatement(
                "SELECT STATUS FROM ALL_OBJECTS WHERE OWNER = ? AND OBJECT_NAME = ? AND OBJECT_TYPE = 'FUNCTION'")) {
            statement.setString(1, SCHEMA);
            statement.setString(2, name);
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue("函数未创建: " + name, resultSet.next());
                assertEquals("函数应为 VALID: " + name, "VALID", resultSet.getString(1));
            }
        }
    }

    private static void execute(String sql) {
        try (Statement statement = client.getConnManager().connection(SCHEMA).createStatement()) {
            statement.execute(sql);
        } catch (Exception ex) {
            throw new AssertionError("Oracle DDL failed: " + sql, ex);
        }
    }

    private static void dropFunction(String name) {
        try (Statement statement = client.getConnManager().connection(SCHEMA).createStatement()) {
            statement.execute("DROP FUNCTION " + name);
        } catch (Exception ignored) {
            // 对象不存在时忽略
        }
    }

    private static boolean containsIgnoreCase(String value, String token) {
        return value != null && value.toUpperCase(java.util.Locale.ROOT).contains(token);
    }

    private static ShellOracleClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ORACLE);
        connect.setHost(HOST + ":" + PORT);
        connect.setDatabase(DATABASE);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(15);
        ShellOracleClient client = new ShellOracleClient(connect);
        client.start(15000);
        assertTrue(client.isConnected());
        return client;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static String property(String property, String environment, String defaultValue) {
        String value = System.getProperty(property);
        if (value == null || value.isEmpty()) {
            value = System.getenv(environment);
        }
        return value == null || value.isEmpty() ? defaultValue : value;
    }
}
