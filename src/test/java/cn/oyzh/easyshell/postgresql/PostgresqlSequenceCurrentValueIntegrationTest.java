package cn.oyzh.easyshell.postgresql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.postgresql.object.PostgresqlSequence;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.Socket;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

/**
 * PostgreSQL 序列当前值回读集成测试。
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class PostgresqlSequenceCurrentValueIntegrationTest {

    private static final String HOST = property("pg.host", "PG_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("pg.port", "PG_PORT", "15432"));

    private static final String USER = property("pg.user", "PG_USER", "postgres");

    private static final String PASSWORD = property("pg.password", "PG_PASSWORD", "postgres@2026");

    private static final String SCHEMA = "easyshell_pg_sequence_current_it";

    private static final String SEQUENCE = "current_seq";

    private static ShellPostgresqlClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(HOST, PORT));
        Assume.assumeFalse("PostgreSQL password was not provided", PASSWORD.isBlank());
        ShellJdbcDriverContext.initialize();
        client = openClient();
        dropSchema();
        client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + SCHEMA + "\"");
    }

    /**
     * 清理测试环境
     */
    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                dropSchema();
            }
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    /**
     * RESET 之后尚未调用 NEXTVAL 时仍能回读当前值
     */
    @Test
    public void readsRestartValueBeforeFirstNextval() {
        client.executeSqlSimple(null, null, "CREATE SEQUENCE \"" + SCHEMA + "\".\"" + SEQUENCE + "\""
                + " INCREMENT 10 MINVALUE 2 MAXVALUE 1000000 START 2 CACHE 11");
        DBSequenceSelectParam param = new DBSequenceSelectParam(null, SCHEMA, SEQUENCE);

        PostgresqlSequence beforeRestart = client.selectSequence(param);
        assertNotNull(beforeRestart);
        assertEquals(BigInteger.valueOf(2), beforeRestart.getCurrentVal());

        client.executeSqlSimple(null, null, "ALTER SEQUENCE \"" + SCHEMA + "\".\"" + SEQUENCE + "\" RESTART WITH 11");

        PostgresqlSequence afterRestart = client.selectSequence(param);
        assertNotNull(afterRestart);
        assertEquals(BigInteger.valueOf(11), afterRestart.getCurrentVal());

        PostgresqlSequence listed = client.selectSequences(param).getFirst();
        assertEquals(BigInteger.valueOf(11), listed.getCurrentVal());
    }

    /**
     * 打开数据库连接
     *
     * @return PostgreSQL 客户端
     * @throws Throwable 异常
     */
    private static ShellPostgresqlClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.POSTGRESQL);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(5);
        ShellPostgresqlClient postgresqlClient = new ShellPostgresqlClient(connect);
        postgresqlClient.start(5000);
        return postgresqlClient;
    }

    /**
     * 清理测试模式
     */
    private static void dropSchema() {
        client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
    }

    /**
     * 判断端点是否可达
     *
     * @param host 主机
     * @param port 端口
     * @return 是否可达
     */
    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 800);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    /**
     * 读取配置
     *
     * @param key          属性键
     * @param envKey       环境变量键
     * @param defaultValue 默认值
     * @return 配置值
     */
    private static String property(String key, String envKey, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(envKey);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
