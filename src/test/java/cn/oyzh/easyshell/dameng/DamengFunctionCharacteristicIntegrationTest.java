package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.object.DamengFunction;
import cn.oyzh.easyshell.dameng.object.DamengRoutineParam;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 达梦函数高级特征真库回归测试。
 *
 * <p>复现用户日志：设计页勾选多个特征保存，达梦在 PARALLEL_ENABLE 处报“语法分析出错”。
 * 本用例用设计页改造后的 4 个合法特征 + 安全性保存，确认 DDL 被达梦接受且可回读。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class DamengFunctionCharacteristicIntegrationTest {

    private static final String HOST = property("dameng.host", "DAMENG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("dameng.port", "DAMENG_PORT", "25237"));
    private static final String USER = property("dameng.user", "DAMENG_USER", "SYSDBA");
    private static final String PASSWORD = property("dameng.password", "DAMENG_PASSWORD", "SYSDBA001");
    private static final String SCHEMA = "EASYSHELL_FN_FEATURE_IT";
    private static final String FUNCTION = "FN_ALL_FEATURES";
    private static final String FUNCTION_SCALAR = "FN_SCALAR_PARAMS";

    private static ShellDamengClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("Dameng endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        client = openClient();
        client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
        client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + SCHEMA + "\"");
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
            }
        } catch (Exception ignored) {
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    /**
     * 设计页 4 个合法特征 + DEFINER 新建并修改：生成的 DDL 必须被达梦接受。
     * 修复前 characteristic 顺序为 PIPELINED 开头且含 AGGREGATE，达梦在 PARALLEL_ENABLE 处报语法错。
     */
    @Test
    public void createAndAlertWithAllSupportedCharacteristics() throws Throwable {
        String characteristics = "PARALLEL_ENABLE,PIPELINED,DETERMINISTIC,RESULT_CACHE";
        DamengFunction function = new DamengFunction();
        function.setSchema(SCHEMA);
        function.setName(FUNCTION);
        DamengRoutineParam ret = new DamengRoutineParam();
        ret.setType("INT");
        function.setReturnParam(ret);
        function.setCharacteristic(characteristics);
        function.setSecurityType("DEFINER");
        DamengRoutineParam input = new DamengRoutineParam();
        input.setName("P_IN");
        input.setMode("IN");
        input.setType("INT");
        function.setParams(List.of(input));
        function.setDefinition("BEGIN RETURN P_IN; END;");

        DBFunctionCreateParam<DamengFunction> create = new DBFunctionCreateParam<>(null, SCHEMA);
        create.setSchema(SCHEMA);
        create.setFunction(function);
        client.createFunction(create);

        DamengFunction saved = client.selectFunction(client.functionParam(null, SCHEMA, FUNCTION));
        assertNotNull("函数未建成", saved);
        assertTrue("函数体未保存", saved.getDefinition().contains("RETURN P_IN"));
        assertEquals("创建后参数丢失", 1, saved.getParams().size());
        assertEquals("P_IN", saved.getParams().get(0).getName());

        // 修改：回读对象改特征后再次保存（走 CREATE OR REPLACE 生成器）
        // 设计页用独立返回类型字段保存，不把 DBMS_METADATA 的 V_RET OUT 参数带入 RETURN 子句
        DamengRoutineParam ret2 = new DamengRoutineParam();
        ret2.setType("INT");
        saved.setReturnParam(ret2);
        saved.setCharacteristic(characteristics);
        saved.setSecurityType("DEFINER");
        saved.setDefinition("BEGIN RETURN P_IN * 2; END;");
        DBFunctionAlertParam<DamengFunction> alert = new DBFunctionAlertParam<>(null, SCHEMA);
        alert.setSchema(SCHEMA);
        alert.setFunction(saved);
        client.alertFunction(alert);

        DamengFunction reloaded = client.selectFunction(client.functionParam(null, SCHEMA, FUNCTION));
        assertNotNull(reloaded);
        assertTrue("修改后的函数体未生效", reloaded.getDefinition().contains("RETURN P_IN * 2"));
        assertEquals("修改后参数丢失", 1, reloaded.getParams().size());
        assertEquals("P_IN", reloaded.getParams().get(0).getName());
    }

    /**
     * 普通函数仍走 ALL_ARGUMENTS 回读参数，新增的对象过滤不得造成回归。
     */
    @Test
    public void scalarFunctionParamsStillReadFromAllArguments() throws Throwable {
        DamengFunction function = new DamengFunction();
        function.setSchema(SCHEMA);
        function.setName(FUNCTION_SCALAR);
        DamengRoutineParam ret = new DamengRoutineParam();
        ret.setType("INT");
        function.setReturnParam(ret);
        function.setSecurityType("DEFINER");
        DamengRoutineParam input = new DamengRoutineParam();
        input.setName("P_IN");
        input.setMode("IN");
        input.setType("INT");
        function.setParams(List.of(input));
        function.setDefinition("BEGIN RETURN P_IN; END;");
        DBFunctionCreateParam<DamengFunction> create = new DBFunctionCreateParam<>(null, SCHEMA);
        create.setSchema(SCHEMA);
        create.setFunction(function);
        client.createFunction(create);

        DamengFunction saved = client.selectFunction(client.functionParam(null, SCHEMA, FUNCTION_SCALAR));
        assertNotNull("函数未建成", saved);
        assertEquals("普通函数参数丢失", 1, saved.getParams().size());
        assertEquals("P_IN", saved.getParams().get(0).getName());
        assertNotNull("普通函数返回值丢失", saved.getReturnParam());
    }

    private static ShellDamengClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DAMENG);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(15);
        ShellDamengClient client = new ShellDamengClient(connect);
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
