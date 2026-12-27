package cn.oyzh.easyshell.qa.data;

import cn.oyzh.easyshell.db.data.adapter.OracleDataAdapter;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.column.DBColumn;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Oracle 大小写敏感/引号用户名与默认作用域真库回归。
 * <p>
 * 此前 {@link OracleDataAdapter#defaultScope} 原样返回连接配置的登录名：
 * 引号用户名（如 {@code "demo2"}）带引号回显，既无法与 ALL_USERS.USERNAME 匹配，
 * 又会被 {@code ShellOracleConnManager.useSchema} 的正则拒绝；未加引号的小写登录名
 * 在 Oracle 中实际折叠为大写，转储等直接使用默认作用域的入口查不到 OWNER。
 * 修复后默认作用域还原为实际模式名，useSchema 按 Oracle 引号标识符安全转义，
 * 支持大小写敏感、含空格/引号的合法模式名。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class OracleQuotedScopeLiveTest {

    @BeforeClass
    public static void setUp() {
        ShellJdbcDriverContext.initialize();
        QaDefaults.loadDriver("ORACLE");
    }

    @Test
    public void oracle23QuotedLowercaseUserScopeWorks() throws Throwable {
        verifyQuotedUser("ORACLE23");
    }

    @Test
    public void oracle11gQuotedLowercaseUserScopeWorks() throws Throwable {
        verifyQuotedUser("ORACLE11G");
    }

    @Test
    public void oracle23LowercaseUnquotedLoginResolvesToUppercaseSchema() throws Throwable {
        QaDefaults.Endpoint ep = QaDefaults.endpoint("ORACLE23");
        Assume.assumeTrue("Oracle 23c 不可达", reachable(ep.host(), ep.port()));
        String suffix = suffix();
        String schema = "QA_LOWER_" + suffix;
        String loginUser = schema.toLowerCase(Locale.ROOT);
        String table = "T_LOWER";
        String password = "QaPass123";
        try {
            admin(ep, "CREATE USER \"" + schema + "\" IDENTIFIED BY \"" + password
                    + "\" DEFAULT TABLESPACE USERS TEMPORARY TABLESPACE TEMP QUOTA UNLIMITED ON USERS");
            admin(ep, "GRANT CREATE SESSION, CREATE TABLE TO \"" + schema + "\"");
            admin(ep, "CREATE TABLE \"" + schema + "\".\"" + table + "\" (ID NUMBER(10) PRIMARY KEY, NAME VARCHAR2(20))");
            verifyClient(ep, loginUser, password, schema, table);
        } finally {
            dropQuietly(ep, schema);
        }
    }

    @Test
    public void oracle23QuotedSchemaWithSpaceWorks() throws Throwable {
        QaDefaults.Endpoint ep = QaDefaults.endpoint("ORACLE23");
        Assume.assumeTrue("Oracle 23c 不可达", reachable(ep.host(), ep.port()));
        String suffix = suffix().toLowerCase(Locale.ROOT);
        // 合法 Oracle 引号标识符：含空格
        String schema = "qa sp " + suffix;
        String loginUser = "\"" + schema + "\"";
        String table = "t space";
        String password = "QaPass123";
        try {
            admin(ep, "CREATE USER " + loginUser + " IDENTIFIED BY \"" + password
                    + "\" DEFAULT TABLESPACE USERS TEMPORARY TABLESPACE TEMP QUOTA UNLIMITED ON USERS");
            admin(ep, "GRANT CREATE SESSION, CREATE TABLE TO " + loginUser);
            admin(ep, "CREATE TABLE " + loginUser + ".\"" + table + "\" (ID NUMBER(10) PRIMARY KEY)");
            verifyClient(ep, loginUser, password, schema, table);
        } finally {
            dropQuietly(ep, schema);
        }
    }

    private static void verifyQuotedUser(String prefix) throws Throwable {
        QaDefaults.Endpoint ep = QaDefaults.endpoint(prefix);
        Assume.assumeTrue(prefix + " 不可达", reachable(ep.host(), ep.port()));
        String suffix = suffix().toLowerCase(Locale.ROOT);
        String schema = "qa_quoted_" + suffix;
        String loginUser = "\"" + schema + "\"";
        String table = "T_QUOTED";
        String password = "QaPass123";
        try {
            admin(ep, "CREATE USER " + loginUser + " IDENTIFIED BY \"" + password
                    + "\" DEFAULT TABLESPACE USERS TEMPORARY TABLESPACE TEMP QUOTA UNLIMITED ON USERS");
            admin(ep, "GRANT CREATE SESSION, CREATE TABLE TO " + loginUser);
            admin(ep, "CREATE TABLE " + loginUser + "." + table + " (ID NUMBER(10) PRIMARY KEY, NAME VARCHAR2(20))");
            verifyClient(ep, loginUser, password, schema, table);
        } finally {
            dropQuietly(ep, schema);
        }
    }

    private static void verifyClient(QaDefaults.Endpoint ep, String loginUser, String password,
                                     String expectedSchema, String table) throws Throwable {
        ShellOracleClient client = null;
        try {
            ShellConnect connect = new ShellConnect();
            connect.setType(ShellPrototype.ORACLE);
            connect.setHost(ep.host() + ":" + ep.port());
            connect.setDatabase(ep.database());
            connect.setUser(loginUser);
            connect.setPassword(password);
            connect.setConnectTimeOut(10);
            client = new ShellOracleClient(connect);
            client.start(15000);
            assertTrue("Oracle 连接应成功: " + loginUser, client.isConnected());
            OracleDataAdapter adapter = new OracleDataAdapter();
            String scope = adapter.defaultScope(client);
            assertEquals("默认作用域应还原为 ALL_USERS 中的实际模式名", expectedSchema, scope);
            assertTrue("默认作用域应在可选模式列表中", adapter.scopes(client).stream()
                    .anyMatch(item -> item.equals(scope)));
            List<? extends DBName> exported = adapter.exportObjects(client, scope);
            assertFalse("默认作用域下应能列出对象", exported.isEmpty());
            assertTrue("默认作用域下应包含夹具表", exported.stream()
                    .anyMatch(item -> item instanceof DBName name && table.equals(name.getName())));
            List<? extends DBColumn> columns = adapter.columns(client, scope, table);
            assertTrue("默认作用域下应能读取表列", columns != null && !columns.isEmpty());
        } finally {
            if (client != null) {
                try {
                    client.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static void admin(QaDefaults.Endpoint ep, String sql) throws Exception {
        try (Connection connection = connection(ep); Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private static void dropQuietly(QaDefaults.Endpoint ep, String schema) {
        try {
            admin(ep, "DROP USER \"" + schema.replace("\"", "\"\"") + "\" CASCADE");
        } catch (Exception ignored) {
        }
    }

    private static Connection connection(QaDefaults.Endpoint ep) throws Exception {
        QaDefaults.loadDriver("ORACLE");
        Properties properties = new Properties();
        properties.setProperty("user", ep.user());
        properties.setProperty("password", ep.password());
        return DriverManager.getConnection("jdbc:oracle:thin:@//" + ep.host() + ":" + ep.port()
                + "/" + ep.database(), properties);
    }

    private static boolean reachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1500);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static String suffix() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
    }
}
