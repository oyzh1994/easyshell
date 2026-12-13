package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.object.DamengProcedure;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 达梦存储过程高级特征真库回归测试。
 *
 * <p>复现用户日志：过程设计页带 PARALLEL_ENABLE + AUTHID DEFINER 保存，达梦在
 * PARALLEL_ENABLE 处报“语法分析出错”。本用例确认移除特征后，安全性 AUTHID 仍能
 * 在 CREATE 和 CREATE OR REPLACE 中被达梦接受。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class DamengProcedureCharacteristicIntegrationTest {

    private static final String HOST = property("dameng.host", "DAMENG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("dameng.port", "DAMENG_PORT", "25237"));
    private static final String USER = property("dameng.user", "DAMENG_USER", "SYSDBA");
    private static final String PASSWORD = property("dameng.password", "DAMENG_PASSWORD", "SYSDBA001");
    private static final String SCHEMA = "EASYSHELL_PX_FEATURE_IT";
    private static final String PROCEDURE = "PX_ALL_FEATURES";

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
     * 过程带 AUTHID DEFINER 新建并修改：DDL 必须被达梦接受（修复前带 PARALLEL_ENABLE 报语法错）。
     */
    @Test
    public void createAndAlertProcedureWithAuthId() throws Throwable {
        DamengProcedure procedure = new DamengProcedure();
        procedure.setSchema(SCHEMA);
        procedure.setName(PROCEDURE);
        // 即使旧数据残留 PARALLEL_ENABLE，生成器也应剔除
        procedure.setCharacteristic("PARALLEL_ENABLE");
        procedure.setSecurityType("DEFINER");
        procedure.setDefinition("BEGIN NULL; END;");

        DBProcedureCreateParam<DamengProcedure> create = new DBProcedureCreateParam<>(null, SCHEMA);
        create.setSchema(SCHEMA);
        create.setProcedure(procedure);
        client.createProcedure(create);

        DamengProcedure saved = client.selectProcedure(client.procedureParam(null, SCHEMA, PROCEDURE));
        assertNotNull("过程未建成", saved);

        saved.setCharacteristic("PARALLEL_ENABLE");
        saved.setSecurityType("DEFINER");
        saved.setDefinition("BEGIN NULL; END;");
        DBProcedureAlertParam<DamengProcedure> alert = new DBProcedureAlertParam<>(null, SCHEMA);
        alert.setSchema(SCHEMA);
        alert.setProcedure(saved);
        client.alertProcedure(alert);

        DamengProcedure reloaded = client.selectProcedure(client.procedureParam(null, SCHEMA, PROCEDURE));
        assertNotNull("修改后的过程丢失", reloaded);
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
