package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.object.DamengFunction;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 达梦函数设计页保存的真实库回归测试。
 *
 * <p>用户日志：保存函数时生成 {@code ... AS\nCREATE OR REPLACE FUNCTION ...}，
 * 达梦报「CREATE 附近语法分析出错」。根因是 {@code DBMS_METADATA} 对行尾 AS 版式的 DDL
 * 未能提取函数体，导致整条 CREATE 语句被当作函数体。</p>
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class DamengFunctionBodyIntegrationTest {

    private static final String HOST = property("dameng.host", "DAMENG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("dameng.port", "DAMENG_PORT", "15237"));
    private static final String USER = property("dameng.user", "DAMENG_USER", "SYSDBA");
    private static final String PASSWORD = property("dameng.password", "DAMENG_PASSWORD", "SYSDBA");
    private static final String SCHEMA = "EASYSHELL_DAMENG_FN_BODY_IT";
    private static final String FUNCTION = "FN_INLINE_BODY_TEST";

    private static ShellDamengClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("Dameng endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellDamengColumnUtil.init();
        client = openClient();
        client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
        client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + SCHEMA + "\"");
        // 达梦 DBMS_METADATA 对这个函数返回行尾 AS 版式的 DDL
        client.executeSqlSimple(null, SCHEMA, """
                CREATE OR REPLACE FUNCTION "%s"."%s" (a INT) RETURN INT AS
                BEGIN
                    RETURN a + 1;
                END;
                """.formatted(SCHEMA, FUNCTION));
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
     * 读取行尾 AS 版式函数：definition 必须是函数体，不能是整条 CREATE 语句
     */
    @Test
    public void selectFunctionExtractsInlineAsBody() {
        DamengFunction function = client.selectFunction(client.functionParam(null, SCHEMA, FUNCTION));
        assertNotNull(function);
        String definition = function.getDefinition();
        assertFalse("函数体不应包含 CREATE", definition.contains("CREATE"));
        assertTrue("函数体应包含 BEGIN", definition.contains("BEGIN"));
        assertTrue("函数体应包含原语句", definition.contains("RETURN a +"));
    }

    /**
     * 用读取出的函数体直接保存：修复前会拼出两层 CREATE，保存失败
     */
    @Test
    public void alertFunctionWithInlineAsBodySucceeds() {
        DamengFunction function = client.selectFunction(client.functionParam(null, SCHEMA, FUNCTION));
        assertNotNull(function);
        function.setDefinition("BEGIN\n    RETURN a + 2;\nEND;");
        // 设计页用独立的返回类型字段保存，不把 DBMS_METADATA 的 V_RET OUT 参数带入 RETURN 子句
        if (function.getReturnParam() != null) {
            function.getReturnParam().setName(null);
            function.getReturnParam().setMode(null);
        }

        DBFunctionAlertParam<DamengFunction> param = new DBFunctionAlertParam<>(null, SCHEMA);
        param.setSchema(SCHEMA);
        param.setFunction(function);
        client.alertFunction(param);

        DamengFunction saved = client.selectFunction(client.functionParam(null, SCHEMA, FUNCTION));
        assertNotNull(saved);
        assertTrue("函数体未保存", saved.getDefinition().contains("RETURN a + 2"));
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

    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property,
                System.getenv().getOrDefault(environment, defaultValue));
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
