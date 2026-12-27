package cn.oyzh.easyshell.postgresql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * PostgreSQL 跨库导入 GENERATED ALWAYS identity 列的真库测试。
 *
 * <p>运行 SQL 文件时，目标库可能不是连接的默认库。此时必须按目标库读取目录，
 * 才能识别 ALWAYS identity 列并补 OVERRIDING SYSTEM VALUE。</p>
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class PostgresqlIdentityImportDatabaseTest {

    private static final String HOST = property("pg.host", "PG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("pg.port", "PG_PORT", "15432"));
    private static final String USER = property("pg.user", "PG_USER", "postgres");
    private static final String PASSWORD = property("pg.password", "PG_PASSWORD", "postgres@2026");
    private static final String ADMIN_DATABASE = property("pg.database", "PG_DATABASE", "postgres");
    private static final String TARGET_DATABASE = "easyshell_identity_import_test";
    private static final String SCHEMA = "public";
    private static final String TABLE = "dt_identity_import";

    private static ShellPostgresqlClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        client = openClient();
        try {
            client.executeSql(ADMIN_DATABASE, null, "DROP DATABASE IF EXISTS " + TARGET_DATABASE + " WITH (FORCE)");
        } catch (Exception ignored) {
            // 首次执行时库不存在
        }
        client.executeSql(ADMIN_DATABASE, null, "CREATE DATABASE " + TARGET_DATABASE);
        client.executeSql(TARGET_DATABASE, null, "CREATE TABLE " + TABLE
                + " (id integer GENERATED ALWAYS AS IDENTITY, name varchar(32))");
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                client.executeSql(ADMIN_DATABASE, null,
                        "DROP DATABASE IF EXISTS " + TARGET_DATABASE + " WITH (FORCE)");
                client.close();
            }
        } catch (Exception ignored) {
            // 清理失败不影响测试结论
        }
    }

    @Test
    public void insertBatchShouldOverrideAlwaysIdentityInNonDefaultDatabase() throws Exception {
        String sql = "INSERT INTO \"" + SCHEMA + "\".\"" + TABLE + "\" (\"id\", \"name\") VALUES (42, 'explicit')";
        // 目标库与连接默认库不同，修复前会在默认库目录中查不到表，导致 BatchUpdateException
        client.insertBatch(TARGET_DATABASE, SCHEMA, List.of(sql), false);
        try (PreparedStatement statement = client.connection(TARGET_DATABASE, null).prepareStatement(
                "SELECT \"id\" FROM \"" + SCHEMA + "\".\"" + TABLE + "\" WHERE \"name\" = 'explicit'")) {
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue("显式 identity 值未写入目标库", resultSet.next());
                assertEquals("OVERRIDING SYSTEM VALUE 未生效", 42, resultSet.getInt(1));
            }
        }
    }

    private static ShellPostgresqlClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.POSTGRESQL);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(ADMIN_DATABASE);
        connect.setConnectTimeOut(5);
        ShellPostgresqlClient shellClient = new ShellPostgresqlClient(connect);
        shellClient.start(5000);
        assertTrue(shellClient.isConnected());
        return shellClient;
    }

    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property, System.getenv().getOrDefault(environment, defaultValue));
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
