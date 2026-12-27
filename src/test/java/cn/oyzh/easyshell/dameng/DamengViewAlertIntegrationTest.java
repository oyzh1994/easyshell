package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.object.DamengView;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 达梦视图设计页保存的真实库回归测试。
 *
 * <p>用户日志：设计页保存视图时生成 {@code ... AS SELECT ... BEQUEATH CURRENT_USER}，
 * 达梦报「CURRENT_USER 附近语法分析出错」。修复后安全性字段被忽略，保存成功。</p>
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class DamengViewAlertIntegrationTest {

    private static final String HOST = property("dameng.host", "DAMENG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("dameng.port", "DAMENG_PORT", "15237"));
    private static final String USER = property("dameng.user", "DAMENG_USER", "SYSDBA");
    private static final String PASSWORD = property("dameng.password", "DAMENG_PASSWORD", "SYSDBA");
    private static final String SCHEMA = "EASYSHELL_DAMENG_VIEW_BEQ_IT";
    private static final String VIEW = "v_beq_test";

    private static ShellDamengClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("Dameng endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellDamengColumnUtil.init();
        client = openClient();
        client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
        client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + SCHEMA + "\"");
        client.executeSqlSimple(null, SCHEMA,
                "CREATE TABLE \"" + SCHEMA + "\".\"complex_types\" (\"id\" INT, \"c_varchar\" VARCHAR(64))");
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
     * 带安全性 CURRENT_USER 的视图保存：不得生成 BEQUEATH，保存后视图可查询
     */
    @Test
    public void alertViewWithSecurityTypeSucceeds() {
        client.executeSqlSimple(null, SCHEMA,
                "CREATE OR REPLACE VIEW \"" + SCHEMA + "\".\"" + VIEW + "\" AS SELECT id FROM complex_types");

        DamengView view = new DamengView();
        view.setSchema(SCHEMA);
        view.setName(VIEW);
        view.setSecurityType("CURRENT_USER");
        view.setUpdatable(true);
        view.setDefinition("SELECT id, c_varchar FROM complex_types");
        DBViewAlertParam<DamengView> param = new DBViewAlertParam<>(view);
        param.setSchema(SCHEMA);
        param.setView(view);

        // 修复前这里会发 BEQUEATH CURRENT_USER，达梦报语法错误
        client.alertView(param);

        List<DamengView> views = client.selectViews(new DBViewSelectParam(null, SCHEMA, VIEW));
        assertEquals("视图未保存成功", 1, views.size());
        assertTrue("视图定义未更新", views.get(0).getDefinition().contains("c_varchar"));
    }

    private static ShellDamengClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DAMENG);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(5);
        ShellDamengClient client = new ShellDamengClient(connect);
        client.start(5000);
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
