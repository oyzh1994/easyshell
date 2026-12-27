package cn.oyzh.easyshell.qa.data;

import cn.oyzh.easyshell.db.data.adapter.H2DataAdapter;
import cn.oyzh.easyshell.db.data.adapter.PostgresqlDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.KingbaseDataAdapter;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.SqlServerDataAdapter;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Locale;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/**
 * 未指定作用域入口（连接标签页工具栏）的默认作用域真库回归。
 * <p>
 * 此前 H2 固定返回 PUBLIC、PostgreSQL 固定优先 public、SQLServer 固定优先 dbo，
 * 均未检查该模式是否包含表；业务表只建在自定义模式时，导出/传输页会选中空模式导致对象列表为空。
 * 修复后：默认模式为空时回退到首个含用户表的非系统模式，并保证在该作用域下能列出对象。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class DataExportDefaultScopeLiveTest {

    @BeforeClass
    public static void setUp() {
        ShellJdbcDriverContext.initialize();
        QaDefaults.loadDriver("PG");
        QaDefaults.loadDriver("SQLSERVER");
    }

    @Test
    public void h2DefaultScopeFallsBackToNonEmptySchema() throws Throwable {
        H2Driver driver = new H2Driver();
        String schema = "QA_SCOPE_H2_" + suffix();
        String table = "QA_SCOPE_T";
        try {
            driver.open();
            ShellH2Client client = driver.client();
            driver.execute("CREATE SCHEMA " + schema);
            driver.execute("CREATE TABLE " + schema + "." + table + " (ID INT PRIMARY KEY)");
            ShellDataAdapter adapter = new H2DataAdapter();
            String scope = adapter.defaultScope(client);
            assertEquals("PUBLIC 为空时应默认选中含表的用户模式", schema, scope);
            assertTrue("默认作用域应在可选列表中", adapter.scopes(client).stream()
                    .anyMatch(item -> item.equalsIgnoreCase(scope)));
            assertFalse("默认作用域下应能列出对象", adapter.exportObjects(client, scope).isEmpty());
            assertTrue("默认作用域下应包含夹具表", adapter.exportObjects(client, scope).stream()
                    .anyMatch(item -> item instanceof cn.oyzh.fx.db.DBName name && table.equals(name.getName())));
        } finally {
            driver.close();
        }
    }

    @Test
    public void postgresqlDefaultScopeFallsBackToNonEmptySchema() throws Throwable {
        QaDefaults.Endpoint endpoint = QaDefaults.endpoint("PG");
        if (!reachable(endpoint.host(), endpoint.port())) {
            return;
        }
        String database = "qa_scope_pg_" + suffix().toLowerCase(Locale.ROOT);
        String schema = "demo_scope";
        String table = "qa_scope_t";
        ShellPostgresqlClient admin = null;
        ShellPostgresqlClient client = null;
        try {
            admin = openPg(endpoint, "postgres");
            admin.executeSqlSimple(null, null, "CREATE DATABASE " + database);
            client = openPg(endpoint, database);
            client.executeSqlSimple(null, null, "CREATE SCHEMA " + schema);
            client.executeSqlSimple(null, null, "CREATE TABLE " + schema + "." + table + " (id INT PRIMARY KEY)");
            ShellDataAdapter adapter = new PostgresqlDataAdapter();
            String scope = adapter.defaultScope(client);
            assertEquals("public 为空时应默认选中含表的用户模式",
                    PostgresqlDataAdapter.scopeName(database, schema), scope);
            assertTrue("默认作用域应在可选列表中", adapter.scopes(client).stream()
                    .anyMatch(item -> item.equalsIgnoreCase(scope)));
            assertTrue("默认作用域下应包含夹具表", adapter.exportObjects(client, scope).stream()
                    .anyMatch(item -> item instanceof cn.oyzh.fx.db.DBName name && table.equals(name.getName())));
        } finally {
            closeQuietly(client);
            if (admin != null) {
                try {
                    admin.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS " + database + " WITH (FORCE)");
                } catch (Exception ignored) {
                }
                closeQuietly(admin);
            }
        }
    }

    @Test
    public void kingbaseDefaultScopeFallsBackToNonEmptySchema() throws Throwable {
        QaDefaults.Endpoint endpoint = QaDefaults.endpoint("KINGBASE");
        if (!reachable(endpoint.host(), endpoint.port())) {
            return;
        }
        String schema = "demo_scope_" + suffix().toLowerCase(Locale.ROOT);
        String table = "qa_scope_t";
        ShellKingbaseClient client = null;
        try {
            client = openKingbase(endpoint);
            client.executeSqlSimple(endpoint.database(), null, "CREATE SCHEMA " + schema);
            client.executeSqlSimple(endpoint.database(), schema, "CREATE TABLE " + schema + "." + table + " (id INT PRIMARY KEY)");
            ShellDataAdapter adapter = new KingbaseDataAdapter();
            String scope = adapter.defaultScope(client);
            String defaultSchema = KingbaseDataAdapter.scopeSchema(scope);
            assertNotEquals("public 为空时应默认选中含表的用户模式", "public", defaultSchema);
            assertFalse("默认作用域下必须包含可导出表", adapter.exportObjects(client, scope).isEmpty());
            assertTrue("默认作用域应在可选列表中", adapter.scopes(client).stream()
                    .anyMatch(item -> item.equalsIgnoreCase(scope)));
            String ownScope = KingbaseDataAdapter.scopeName(endpoint.database(), schema);
            assertTrue("夹具模式应包含夹具表", adapter.exportObjects(client, ownScope).stream()
                    .anyMatch(item -> item instanceof cn.oyzh.fx.db.DBName name && table.equals(name.getName())));
        } finally {
            if (client != null) {
                try {
                    client.executeSqlSimple(endpoint.database(), null,
                            "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
                } catch (Exception ignored) {
                }
            }
            closeQuietly(client);
        }
    }

    @Test
    public void sqlServerDefaultScopeFallsBackToNonEmptySchema() throws Throwable {
        QaDefaults.Endpoint endpoint = QaDefaults.endpoint("SQLSERVER");
        if (!reachable(endpoint.host(), endpoint.port())) {
            return;
        }
        String database = "QA_SCOPE_SS_" + suffix();
        String schema = "demo_scope";
        String table = "qa_scope_t";
        ShellSqlServerClient admin = null;
        ShellSqlServerClient client = null;
        try {
            admin = openSqlServer(endpoint, "master");
            admin.executeSqlSimple(null, null, "CREATE DATABASE [" + database + "]");
            client = openSqlServer(endpoint, database);
            client.executeSqlSimple(database, null, "CREATE SCHEMA [" + schema + "]");
            client.executeSqlSimple(database, schema, "CREATE TABLE [" + table + "] ([ID] INT PRIMARY KEY)");
            ShellDataAdapter adapter = new SqlServerDataAdapter();
            String scope = adapter.defaultScope(client);
            assertEquals("dbo 为空时应默认选中含表的用户模式",
                    SqlServerDataAdapter.scopeName(database, schema), scope);
            assertTrue("默认作用域应在可选列表中", adapter.scopes(client).stream()
                    .anyMatch(item -> item.equalsIgnoreCase(scope)));
            assertTrue("默认作用域下应包含夹具表", adapter.exportObjects(client, scope).stream()
                    .anyMatch(item -> item instanceof cn.oyzh.fx.db.DBName name && table.equals(name.getName())));
        } finally {
            closeQuietly(client);
            if (admin != null) {
                try {
                    admin.executeSqlSimple(null, null, "ALTER DATABASE [" + database + "] SET SINGLE_USER WITH ROLLBACK IMMEDIATE;"
                            + "DROP DATABASE [" + database + "]");
                } catch (Exception ignored) {
                }
                closeQuietly(admin);
            }
        }
    }

    private static ShellPostgresqlClient openPg(QaDefaults.Endpoint ep, String database) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.POSTGRESQL);
        connect.setHost(ep.host() + ":" + ep.port());
        connect.setUser(ep.user());
        connect.setPassword(ep.password());
        connect.setDatabase(database);
        connect.setConnectTimeOut(5);
        ShellPostgresqlClient client = new ShellPostgresqlClient(connect);
        client.start(5000);
        assertTrue("PostgreSQL client should connect: " + database, client.isConnected());
        return client;
    }

    private static ShellKingbaseClient openKingbase(QaDefaults.Endpoint ep) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.KINGBASE);
        connect.setHost(ep.host() + ":" + ep.port());
        connect.setUser(ep.user());
        connect.setPassword(ep.password());
        connect.setDatabase(ep.database());
        connect.setConnectTimeOut(5);
        ShellKingbaseClient client = new ShellKingbaseClient(connect);
        client.start(5000);
        assertTrue("Kingbase client should connect", client.isConnected());
        return client;
    }

    private static ShellSqlServerClient openSqlServer(QaDefaults.Endpoint ep, String database) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.SQLSERVER);
        connect.setHost(ep.host() + ":" + ep.port());
        connect.setUser(ep.user());
        connect.setPassword(ep.password());
        connect.setDatabase(database);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(10);
        ShellSqlServerClient client = new ShellSqlServerClient(connect);
        client.start(10000);
        assertTrue("SQL Server client should connect: " + database, client.isConnected());
        return client;
    }

    private static void closeQuietly(Object client) {
        try {
            if (client instanceof ShellPostgresqlClient c) {
                c.close();
            } else if (client instanceof ShellKingbaseClient c) {
                c.close();
            } else if (client instanceof ShellSqlServerClient c) {
                c.close();
            }
        } catch (Exception ignored) {
        }
    }

    private static boolean reachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1500);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static String suffix() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
    }
}
