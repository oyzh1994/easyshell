package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.dameng.object.DamengColumn;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.dameng.object.DamengTrigger;
import cn.oyzh.easyshell.db.trigger.ShellDBTrigger;
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.object.OracleColumn;
import cn.oyzh.easyshell.oracle.object.OracleTable;
import cn.oyzh.easyshell.oracle.object.OracleTrigger;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.util.kingbase.ShellKingbaseColumnUtil;
import cn.oyzh.easyshell.kingbase.object.KingbaseColumn;
import cn.oyzh.easyshell.kingbase.object.KingbaseTable;
import cn.oyzh.easyshell.kingbase.object.KingbaseTrigger;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTable;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTrigger;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.sqlserver.object.SqlServerColumn;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTable;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTrigger;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.easyshell.util.oracle.ShellOracleColumnUtil;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerColumnUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggers;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.scalar;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 表设计新建表并创建初始禁用触发器的真机测试。
 *
 * <p>覆盖建表 SQL 生成器（{@code *TableCreateSqlGenerator}）与客户端真实建表执行：
 * 创建初始禁用的触发器后表与触发器成功建成、回读为未启用、不触发；
 * 执行启用语句后回读为启用并恢复触发。仅覆盖支持原生启停 DDL 的四种方言。</p>
 *
 * @author oyzh
 * @since 2026-12-17
 */
public class TriggerEnabledCreatePathLiveTest {

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        ShellSqlServerColumnUtil.init();
        ShellKingbaseColumnUtil.init();
        ShellDb2ColumnUtil.init();
        ShellDamengColumnUtil.init();
        ShellOracleColumnUtil.init();
    }

    @Test
    public void oracleCreateTableDisabledTriggerLive() throws Throwable {
        Endpoint ep = endpoint("ORACLE", "127.0.0.1", 31521, "SYSTEM", "FREEPDB1");
        Assume.assumeTrue("Oracle endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "SYSTEM";
        String tableName = "EASTRG_CRT_BASE";
        String auditName = "EASTRG_CRT_AUDIT";
        String triggerName = "EASTRG_CRT_TRG";
        ShellOracleClient client = null;
        try {
            client = open(ep, ShellPrototype.ORACLE, ShellOracleClient::new);
            dropQuietly(client, ep.database, schema, "DROP TRIGGER \"" + schema + "\".\"" + triggerName + "\"");
            dropQuietly(client, ep.database, schema, "DROP TABLE \"" + schema + "\".\"" + auditName + "\" PURGE");
            dropQuietly(client, ep.database, schema, "DROP TABLE \"" + schema + "\".\"" + tableName + "\" PURGE");
            client.executeSqlSimple(ep.database, schema, "CREATE TABLE \"" + schema + "\".\"" + auditName
                    + "\" (\"V\" VARCHAR(60))");

            OracleTrigger trigger = new OracleTrigger(triggerName);
            trigger.setSchema(schema);
            trigger.setTableName(tableName);
            trigger.setPolicy("AFTER INSERT");
            trigger.setDefinition("INSERT INTO \"" + schema + "\".\"" + auditName + "\" (\"V\") VALUES ('x');");
            trigger.setOriginalPolicy(trigger.getPolicy());
            trigger.setOriginalDefinition(trigger.getDefinition());
            trigger.initEnabled(false);
            trigger.setCreated(true);

            OracleTable table = new OracleTable();
            table.setSchema(schema);
            table.setName(tableName);
            OracleColumn id = new OracleColumn("ID");
            id.setSchema(schema);
            id.setTableName(tableName);
            id.setType("NUMBER");
            id.setSize(19);
            id.setNullable(false);
            id.setPrimaryKey(true);
            OracleColumn name = new OracleColumn("NAME");
            name.setSchema(schema);
            name.setTableName(tableName);
            name.setType("VARCHAR2");
            name.setSize(100);
            DBTableCreateParam<OracleTable> param = new DBTableCreateParam<>(table);
            param.setTable(table);
            param.setColumns(DBColumns.of(List.of(id, name)));
            param.setTriggers(DBTriggers.of(List.of(trigger)));

            client.createTable(param);
            verifyCreated(laneFor("oracle", ep.database, schema, tableName, auditName, triggerName,
                    "\"", (rid) -> "INSERT INTO \"" + schema + "\".\"" + tableName
                            + "\" (\"ID\", \"NAME\") VALUES (" + rid + ", 'row" + rid + "')",
                    "SELECT COUNT(*) AS \"V\" FROM \"" + schema + "\".\"" + auditName + "\"",
                    DBDialect.ORACLE), client);
        } finally {
            if (client != null) {
                dropQuietly(client, ep.database, schema, "DROP TRIGGER \"" + schema + "\".\"" + triggerName + "\"");
                dropQuietly(client, ep.database, schema, "DROP TABLE \"" + schema + "\".\"" + auditName + "\" PURGE");
                dropQuietly(client, ep.database, schema, "DROP TABLE \"" + schema + "\".\"" + tableName + "\" PURGE");
                closeQuietly(client);
            }
        }
    }

    @Test
    public void damengCreateTableDisabledTriggerLive() throws Throwable {
        Endpoint ep = endpoint("DAMENG", "127.0.0.1", 25237, "SYSDBA", null);
        Assume.assumeTrue("达梦 endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "EASYSHELL_TRG_CRT_LIVE";
        String tableName = "BASE_TRG";
        String auditName = "AUDIT_TRG";
        String triggerName = "TRG_CRT";
        ShellDamengClient client = null;
        try {
            client = open(ep, ShellPrototype.DAMENG, ShellDamengClient::new);
            dropQuietly(client, null, null, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
            client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + schema + "\"");
            client.executeSqlSimple(null, schema, "CREATE TABLE \"" + schema + "\".\"" + auditName
                    + "\" (\"V\" VARCHAR(60))");

            DamengTrigger trigger = new DamengTrigger(triggerName);
            trigger.setSchema(schema);
            trigger.setTableName(tableName);
            trigger.setPolicy("AFTER INSERT");
            trigger.setDefinition("INSERT INTO \"" + schema + "\".\"" + auditName + "\" (\"V\") VALUES ('x');");
            trigger.setOriginalPolicy(trigger.getPolicy());
            trigger.setOriginalDefinition(trigger.getDefinition());
            trigger.initEnabled(false);
            trigger.setCreated(true);

            DamengTable table = new DamengTable();
            table.setSchema(schema);
            table.setName(tableName);
            DamengColumn id = new DamengColumn();
            id.setName("ID");
            id.setSchema(schema);
            id.setTableName(tableName);
            id.setType("BIGINT");
            id.setNullable(false);
            id.setPrimaryKey(true);
            DamengColumn name = new DamengColumn();
            name.setName("NAME");
            name.setSchema(schema);
            name.setTableName(tableName);
            name.setType("VARCHAR");
            name.setSize(100);
            DBTableCreateParam<DamengTable> param = new DBTableCreateParam<>(table);
            param.setTable(table);
            param.setColumns(new DBColumns<>(List.of(id, name)));
            param.setTriggers(DBTriggers.of(List.of(trigger)));

            client.createTable(param);
            verifyCreated(laneFor("dameng", null, schema, tableName, auditName, triggerName,
                    "\"", (rid) -> "INSERT INTO \"" + schema + "\".\"" + tableName
                            + "\" (\"ID\", \"NAME\") VALUES (" + rid + ", 'row" + rid + "')",
                    "SELECT COUNT(*) AS \"V\" FROM \"" + schema + "\".\"" + auditName + "\"",
                    DBDialect.DAMENG), client);
        } finally {
            if (client != null) {
                dropQuietly(client, null, null, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
                closeQuietly(client);
            }
        }
    }

    @Test
    public void postgresqlCreateTableDisabledTriggerLive() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_trg_crt_live";
        String tableName = "base_trg";
        String auditName = "audit_trg";
        String triggerName = "trg_crt";
        ShellPostgresqlClient client = null;
        try {
            client = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
            dropQuietly(client, ep.database, null, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
            client.executeSqlSimple(ep.database, null, "CREATE SCHEMA \"" + schema + "\"");
            client.executeSqlSimple(ep.database, null, "CREATE TABLE \"" + schema + "\".\"" + auditName
                    + "\" (\"v\" VARCHAR(60))");

            PostgresqlTrigger trigger = new PostgresqlTrigger(triggerName);
            trigger.setDbName(ep.database);
            trigger.setSchema(schema);
            trigger.setTableName(tableName);
            trigger.setPolicy("AFTER INSERT");
            trigger.setDefinition("BEGIN INSERT INTO \"" + schema + "\".\"" + auditName
                    + "\" (\"v\") VALUES ('x'); RETURN NEW; END;");
            trigger.setOriginalPolicy(trigger.getPolicy());
            trigger.setOriginalDefinition(trigger.getDefinition());
            trigger.initEnabled(false);
            trigger.setCreated(true);

            PostgresqlTable table = new PostgresqlTable();
            table.setDbName(ep.database);
            table.setSchema(schema);
            table.setName(tableName);
            PostgresqlColumn id = new PostgresqlColumn();
            id.setName("id");
            id.setSchema(schema);
            id.setTableName(tableName);
            id.setType("BIGINT");
            id.setNullable(false);
            id.setPrimaryKey(true);
            PostgresqlColumn name = new PostgresqlColumn();
            name.setName("name");
            name.setSchema(schema);
            name.setTableName(tableName);
            name.setType("VARCHAR");
            name.setSize(100);
            DBTableCreateParam<PostgresqlTable> param = new DBTableCreateParam<>(table);
            param.setTable(table);
            param.setColumns(DBColumns.of(List.of(id, name)));
            param.setTriggers(DBTriggers.of(List.of(trigger)));

            client.createTable(param);
            verifyCreated(laneFor("postgresql", ep.database, schema, tableName, auditName, triggerName,
                    "\"", (rid) -> "INSERT INTO \"" + schema + "\".\"" + tableName
                            + "\" (\"id\", \"name\") VALUES (" + rid + ", 'row" + rid + "')",
                    "SELECT COUNT(*) AS \"V\" FROM \"" + schema + "\".\"" + auditName + "\"",
                    DBDialect.POSTGRESQL), client);
        } finally {
            if (client != null) {
                dropQuietly(client, ep.database, null, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
                closeQuietly(client);
            }
        }
    }

    @Test
    public void kingbaseCreateTableDisabledTriggerLive() throws Throwable {
        Endpoint ep = endpoint("KINGBASE", "127.0.0.1", 15433, "system", "kingbase");
        Assume.assumeTrue("Kingbase endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_trg_crt_live";
        String tableName = "base_trg";
        String auditName = "audit_trg";
        String triggerName = "trg_crt";
        ShellKingbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.KINGBASE, ShellKingbaseClient::new);
            dropQuietly(client, ep.database, null, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
            client.executeSqlSimple(ep.database, null, "CREATE SCHEMA \"" + schema + "\"");
            client.executeSqlSimple(ep.database, null, "CREATE TABLE \"" + schema + "\".\"" + auditName
                    + "\" (\"v\" VARCHAR(60))");

            KingbaseTrigger trigger = new KingbaseTrigger(triggerName);
            trigger.setDbName(ep.database);
            trigger.setSchema(schema);
            trigger.setTableName(tableName);
            trigger.setPolicy("AFTER INSERT");
            trigger.setDefinition("BEGIN INSERT INTO \"" + schema + "\".\"" + auditName
                    + "\" (\"v\") VALUES ('x'); RETURN NEW; END;");
            trigger.setOriginalPolicy(trigger.getPolicy());
            trigger.setOriginalDefinition(trigger.getDefinition());
            trigger.initEnabled(false);
            trigger.setCreated(true);

            KingbaseTable table = new KingbaseTable();
            table.setDbName(ep.database);
            table.setSchema(schema);
            table.setName(tableName);
            KingbaseColumn id = new KingbaseColumn();
            id.setName("id");
            id.setSchema(schema);
            id.setTableName(tableName);
            id.setType("BIGINT");
            id.setNullable(false);
            id.setPrimaryKey(true);
            KingbaseColumn name = new KingbaseColumn();
            name.setName("name");
            name.setSchema(schema);
            name.setTableName(tableName);
            name.setType("VARCHAR");
            name.setSize(100);
            DBTableCreateParam<KingbaseTable> param = new DBTableCreateParam<>(table);
            param.setTable(table);
            param.setColumns(DBColumns.of(List.of(id, name)));
            param.setTriggers(DBTriggers.of(List.of(trigger)));

            client.createTable(param);
            verifyCreated(laneFor("kingbase", ep.database, schema, tableName, auditName, triggerName,
                    "\"", (rid) -> "INSERT INTO \"" + schema + "\".\"" + tableName
                            + "\" (\"id\", \"name\") VALUES (" + rid + ", 'row" + rid + "')",
                    "SELECT COUNT(*) AS \"V\" FROM \"" + schema + "\".\"" + auditName + "\"",
                    DBDialect.KINGBASE), client);
        } finally {
            if (client != null) {
                dropQuietly(client, ep.database, null, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
                closeQuietly(client);
            }
        }
    }

    @Test
    public void sqlServerCreateTableDisabledTriggerLive() throws Throwable {
        Endpoint ep = endpoint("SQLSERVER", "127.0.0.1", 14333, "sa", "master");
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_trg_crt_live";
        String tableName = "base_trg";
        String auditName = "audit_trg";
        String triggerName = "trg_crt";
        ShellSqlServerClient client = null;
        try {
            client = open(ep, ShellPrototype.SQLSERVER, ShellSqlServerClient::new);
            dropQuietly(client, ep.database, null, "DROP SCHEMA IF EXISTS [" + schema + "]");
            try {
                client.executeSqlSimple(ep.database, null, "CREATE SCHEMA [" + schema + "]");
            } catch (Exception ignored) {
            }
            client.executeSqlSimple(ep.database, null, "CREATE TABLE [" + schema + "].[" + auditName
                    + "] ([v] VARCHAR(60))");

            SqlServerTrigger trigger = new SqlServerTrigger(triggerName);
            trigger.setDbName(ep.database);
            trigger.setSchema(schema);
            trigger.setTableName(tableName);
            trigger.setPolicy("AFTER INSERT");
            trigger.setDefinition("BEGIN INSERT INTO [" + schema + "].[" + auditName
                    + "] ([v]) VALUES ('x'); END");
            trigger.setOriginalPolicy(trigger.getPolicy());
            trigger.setOriginalDefinition(trigger.getDefinition());
            trigger.initEnabled(false);
            trigger.setCreated(true);

            SqlServerTable table = new SqlServerTable();
            table.setDbName(ep.database);
            table.setSchema(schema);
            table.setName(tableName);
            SqlServerColumn id = new SqlServerColumn();
            id.setName("id");
            id.setSchema(schema);
            id.setTableName(tableName);
            id.setType("BIGINT");
            id.setNullable(false);
            id.setPrimaryKey(true);
            SqlServerColumn name = new SqlServerColumn();
            name.setName("name");
            name.setSchema(schema);
            name.setTableName(tableName);
            name.setType("NVARCHAR");
            name.setSize(100);
            DBTableCreateParam<SqlServerTable> param = new DBTableCreateParam<>(table);
            param.setTable(table);
            param.setColumns(DBColumns.of(List.of(id, name)));
            param.setTriggers(DBTriggers.of(List.of(trigger)));

            client.createTable(param);
            verifyCreated(laneFor("sqlserver", ep.database, schema, tableName, auditName, triggerName,
                    "[", (rid) -> "INSERT INTO [" + schema + "].[" + tableName
                            + "] ([id], [name]) VALUES (" + rid + ", 'row" + rid + "')",
                    "SELECT COUNT(*) AS [V] FROM [" + schema + "].[" + auditName + "]",
                    DBDialect.SQLSERVER), client);
        } finally {
            if (client != null) {
                dropQuietly(client, ep.database, null, "DROP TRIGGER IF EXISTS [" + schema + "].[" + triggerName + "]");
                dropQuietly(client, ep.database, null, "DROP TABLE IF EXISTS [" + schema + "].[" + auditName + "]");
                dropQuietly(client, ep.database, null, "DROP TABLE IF EXISTS [" + schema + "].[" + tableName + "]");
                dropQuietly(client, ep.database, null, "DROP SCHEMA IF EXISTS [" + schema + "]");
                closeQuietly(client);
            }
        }
    }

    // ===== 公共验证流程 =====

    private static void verifyCreated(Lane lane, DBClient client) {
        SimpleLiveDbDriver driver = new SimpleLiveDbDriver(lane.id, lane.dialect, client,
                lane.database, lane.schema, lane.quote);
        DBTrigger loaded = load(lane, client);
        assertNotNull(lane.id + ": 新建表应创建初始禁用触发器", loaded);
        assertTrue(lane.id + ": 触发器应实现 ShellDBTrigger", loaded instanceof ShellDBTrigger);
        assertFalse(lane.id + ": 初始禁用触发器回读应为未启用", ((ShellDBTrigger) loaded).isEnabled());
        String full = ShellTriggerHelper.fullDefinition(loaded);
        assertTrue(lane.id + ": 新建触发器完整定义不应为空", full != null && !full.isBlank());

        long c1 = count(driver, lane);
        driver.execute(lane.insertSql.apply(1));
        assertEquals(lane.id + ": 初始禁用触发器不应执行", c1, count(driver, lane));

        String enableSql = ShellTriggerHelper.enabledSql(lane.dialect, lane.schema, lane.table, lane.trigger, true);
        assertNotNull(lane.id + ": 应生成启用 SQL", enableSql);
        driver.execute(stripTerminator(enableSql));
        DBTrigger enabled = load(lane, client);
        assertNotNull(lane.id + ": 启用后触发器仍应存在", enabled);
        assertTrue(lane.id + ": 启用后回读应为启用", ((ShellDBTrigger) enabled).isEnabled());
        long c2 = count(driver, lane);
        driver.execute(lane.insertSql.apply(2));
        assertEquals(lane.id + ": 启用后触发器应恢复执行", c2 + 1, count(driver, lane));
    }

    private static String stripTerminator(String sql) {
        String value = sql == null ? "" : sql.trim();
        while (value.endsWith(";")) {
            value = value.substring(0, value.length() - 1).trim();
        }
        return value;
    }

    private static Lane laneFor(String id, String database, String schema, String table, String audit,
                                String trigger, String quote,
                                java.util.function.IntFunction<String> insertSql,
                                String countSql, DBDialect dialect) {
        Lane lane = new Lane();
        lane.id = id;
        lane.dialect = dialect;
        lane.database = database;
        lane.schema = schema;
        lane.table = table;
        lane.audit = audit;
        lane.trigger = trigger;
        lane.quote = quote;
        lane.insertSql = insertSql;
        lane.countSql = countSql;
        return lane;
    }

    private static DBTrigger load(Lane lane, DBClient client) {
        DBTriggerSelectParam param = DBTriggerSelectParam.of(lane.database, lane.schema, lane.table);
        param.setFull(true);
        List<? extends DBTrigger> triggers = client.selectTriggers(param);
        return triggers.stream()
                .filter(t -> lane.trigger.equalsIgnoreCase(t.getName()))
                .findFirst()
                .orElse(null);
    }

    private static long count(SimpleLiveDbDriver driver, Lane lane) {
        return ((Number) scalar(driver, lane.countSql)).longValue();
    }

    // ===== 连接与清理辅助 =====

    private static <T extends ShellBaseClient & DBClient> T open(Endpoint ep, String prototype,
                                                                  Function<ShellConnect, T> factory) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(prototype);
        connect.setHost(ep.host + ":" + ep.port);
        connect.setUser(ep.user);
        connect.setPassword(ep.password);
        connect.setDatabase(ep.database);
        connect.setConnectTimeOut(5);
        T client = factory.apply(connect);
        client.start(5000);
        assertTrue("真库连接失败: " + prototype, client.isConnected());
        return client;
    }

    private static void closeQuietly(DBClient client) {
        try {
            ((AutoCloseable) client).close();
        } catch (Exception ignored) {
        }
    }

    private static void dropQuietly(DBClient client, String database, String schema, String sql) {
        try {
            client.executeSqlSimple(database, schema, sql);
        } catch (Exception ignored) {
        }
    }

    private static Endpoint endpoint(String prefix, String host, int port, String user, String database) {
        return new Endpoint(
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".host", env(prefix + "_HOST", host)),
                Integer.parseInt(System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".port",
                        env(prefix + "_PORT", String.valueOf(port)))),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".user", env(prefix + "_USER", user)),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".password",
                        env(prefix + "_PASSWORD", QaDefaults.password(prefix))),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".database",
                        env(prefix + "_DATABASE", database)));
    }

    private static String env(String key, String defaultValue) {
        String value = System.getenv(key);
        return value == null || value.isEmpty() ? defaultValue : value;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static final class Endpoint {
        private final String host;
        private final int port;
        private final String user;
        private final String password;
        private final String database;

        private Endpoint(String host, int port, String user, String password, String database) {
            this.host = host;
            this.port = port;
            this.user = user;
            this.password = password;
            this.database = database;
        }
    }

    private static final class Lane {
        private String id;
        private DBDialect dialect;
        private String database;
        private String schema;
        private String table;
        private String audit;
        private String trigger;
        private String quote;
        private java.util.function.IntFunction<String> insertSql;
        private String countSql;
    }
}
