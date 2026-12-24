package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.db.trigger.ShellDBTrigger;
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.h2.object.H2Trigger;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.easyshell.util.oceanbase.ShellOceanbaseColumnUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.easyshell.util.oracle.ShellOracleColumnUtil;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerColumnUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.trigger.DBTrigger;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.scalar;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.easyshell.opengauss.ShellOpenGaussClient;
import cn.oyzh.easyshell.util.opengauss.ShellOpenGaussColumnUtil;

/**
 * 触发器启用/禁用真机矩阵测试。
 *
 * <p>覆盖全部 9 种方言：</p>
 * <ul>
 *     <li>支持原生启停 DDL 的 Oracle / 达梦 / PostgreSQL / SQL Server：
 *     真实执行 {@link ShellTriggerHelper#enabledSql} 生成的禁用与启用语句，
 *     通过客户端 {@code selectTriggers} 回读启用状态，并用基表 INSERT 验证触发器
 *     禁用后不再执行、重新启用后恢复执行。</li>
 *     <li>不支持原生启停 DDL 的 MySQL / MariaDB / DB2 / H2 / SQLite：
 *     验证模型启用状态仍可维护，不生成任何启停 SQL，真实触发器执行不受影响。</li>
 * </ul>
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class TriggerEnabledLiveMatrixTest {

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        ShellSqlServerColumnUtil.init();
        ShellOpenGaussColumnUtil.init();
        ShellDb2ColumnUtil.init();
        ShellDamengColumnUtil.init();
        ShellOceanbaseColumnUtil.init();
        ShellOracleColumnUtil.init();
    }

    // ===== 支持原生启停 DDL 的方言 =====

    @Test
    public void postgresqlTriggerEnabledLive() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_trg_en_live";
        ShellPostgresqlClient client = null;
        try {
            client = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
            try {
                client.executeSqlSimple(ep.database, null, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
            } catch (Exception ignored) {
            }
            client.executeSqlSimple(ep.database, null, "CREATE SCHEMA " + schema);

            Lane lane = new Lane();
            lane.id = "postgresql";
            lane.dialect = DBDialect.POSTGRESQL;
            lane.supportsEnabled = true;
            lane.database = ep.database;
            lane.schema = schema;
            lane.table = "base_trg";
            lane.audit = "audit_trg";
            lane.trigger = "trg_en_it";
            lane.quote = "\"";
            lane.prepareSql = List.of(
                    "CREATE FUNCTION \"" + schema + "\".\"trg_en_fn\"() RETURNS trigger AS $$ "
                            + "BEGIN INSERT INTO \"" + schema + "\".\"audit_trg\" (\"v\") VALUES ('x'); RETURN NEW; END; "
                            + "$$ LANGUAGE plpgsql");
            lane.createTableSql = "CREATE TABLE \"" + schema + "\".\"base_trg\" ("
                    + "\"id\" INT NOT NULL PRIMARY KEY, \"name\" VARCHAR(60))";
            lane.createAuditSql = "CREATE TABLE \"" + schema + "\".\"audit_trg\" (\"v\" VARCHAR(60))";
            lane.createTriggerSql = "CREATE TRIGGER \"trg_en_it\" AFTER INSERT ON \"" + schema + "\".\"base_trg\" "
                    + "FOR EACH ROW EXECUTE FUNCTION \"" + schema + "\".\"trg_en_fn\"()";
            lane.insertSql = id -> "INSERT INTO \"" + schema + "\".\"base_trg\" (\"id\", \"name\") VALUES ("
                    + id + ", 'row" + id + "')";
            lane.countSql = "SELECT COUNT(*) AS \"V\" FROM \"" + schema + "\".\"audit_trg\"";
            run(lane, client);
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    public void openGaussTriggerEnabledLive() throws Throwable {
        Endpoint ep = endpoint("OPENGUASS", "127.0.0.1", 15434, "gaussdb", "gaussdb");
        Assume.assumeTrue("openGauss endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_trg_en_live";
        ShellOpenGaussClient client = null;
        try {
            client = open(ep, ShellPrototype.OPENGAUSS, ShellOpenGaussClient::new);
            try {
                client.executeSqlSimple(ep.database, null, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
            } catch (Exception ignored) {
            }
            client.executeSqlSimple(ep.database, null, "CREATE SCHEMA " + schema);

            Lane lane = new Lane();
            lane.id = "openGauss";
            lane.dialect = DBDialect.OPENGAUSS;
            lane.supportsEnabled = true;
            lane.database = ep.database;
            lane.schema = schema;
            lane.table = "base_trg";
            lane.audit = "audit_trg";
            lane.trigger = "trg_en_it";
            lane.quote = "\"";
            lane.prepareSql = List.of(
                    "CREATE FUNCTION \"" + schema + "\".\"trg_en_fn\"() RETURNS trigger AS $$ "
                            + "BEGIN INSERT INTO \"" + schema + "\".\"audit_trg\" (\"v\") VALUES ('x'); RETURN NEW; END; "
                            + "$$ LANGUAGE plpgsql");
            lane.createTableSql = "CREATE TABLE \"" + schema + "\".\"base_trg\" ("
                    + "\"id\" INT NOT NULL PRIMARY KEY, \"name\" VARCHAR(60))";
            lane.createAuditSql = "CREATE TABLE \"" + schema + "\".\"audit_trg\" (\"v\" VARCHAR(60))";
            lane.createTriggerSql = "CREATE TRIGGER \"trg_en_it\" AFTER INSERT ON \"" + schema + "\".\"base_trg\" "
                    + "FOR EACH ROW EXECUTE PROCEDURE \"" + schema + "\".\"trg_en_fn\"()";
            lane.insertSql = id -> "INSERT INTO \"" + schema + "\".\"base_trg\" (\"id\", \"name\") VALUES ("
                    + id + ", 'row" + id + "')";
            lane.countSql = "SELECT COUNT(*) AS \"V\" FROM \"" + schema + "\".\"audit_trg\"";
            run(lane, client);
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    public void kingbaseTriggerEnabledLive() throws Throwable {
        Endpoint ep = endpoint("KINGBASE", "127.0.0.1", 15433, "system", "kingbase");
        Assume.assumeTrue("Kingbase endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_trg_en_live";
        ShellKingbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.KINGBASE, ShellKingbaseClient::new);
            try {
                client.executeSqlSimple(ep.database, null, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
            } catch (Exception ignored) {
            }
            client.executeSqlSimple(ep.database, null, "CREATE SCHEMA " + schema);

            Lane lane = new Lane();
            lane.id = "kingbase";
            lane.dialect = DBDialect.KINGBASE;
            lane.supportsEnabled = true;
            lane.database = ep.database;
            lane.schema = schema;
            lane.table = "base_trg";
            lane.audit = "audit_trg";
            lane.trigger = "trg_en_it";
            lane.quote = "\"";
            lane.prepareSql = List.of(
                    "CREATE FUNCTION \"" + schema + "\".\"trg_en_fn\"() RETURNS trigger AS $$ "
                            + "BEGIN INSERT INTO \"" + schema + "\".\"audit_trg\" (\"v\") VALUES ('x'); RETURN NEW; END; "
                            + "$$ LANGUAGE plpgsql");
            lane.createTableSql = "CREATE TABLE \"" + schema + "\".\"base_trg\" ("
                    + "\"id\" INT NOT NULL PRIMARY KEY, \"name\" VARCHAR(60))";
            lane.createAuditSql = "CREATE TABLE \"" + schema + "\".\"audit_trg\" (\"v\" VARCHAR(60))";
            lane.createTriggerSql = "CREATE TRIGGER \"trg_en_it\" AFTER INSERT ON \"" + schema + "\".\"base_trg\" "
                    + "FOR EACH ROW EXECUTE FUNCTION \"" + schema + "\".\"trg_en_fn\"()";
            lane.insertSql = id -> "INSERT INTO \"" + schema + "\".\"base_trg\" (\"id\", \"name\") VALUES ("
                    + id + ", 'row" + id + "')";
            lane.countSql = "SELECT COUNT(*) AS \"V\" FROM \"" + schema + "\".\"audit_trg\"";
            run(lane, client);
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    public void sqlServerTriggerEnabledLive() throws Throwable {
        Endpoint ep = endpoint("SQLSERVER", "127.0.0.1", 14333, "sa", "master");
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_trg_en_live";
        ShellSqlServerClient client = null;
        try {
            client = open(ep, ShellPrototype.SQLSERVER, ShellSqlServerClient::new);
            try {
                client.executeSqlSimple(ep.database, null, "DROP SCHEMA IF EXISTS [" + schema + "]");
            } catch (Exception ignored) {
            }
            try {
                client.executeSqlSimple(ep.database, null, "CREATE SCHEMA [" + schema + "]");
            } catch (Exception ignored) {
                // 上一次失败清理残留时可能已存在
            }

            Lane lane = new Lane();
            lane.id = "sqlserver";
            lane.dialect = DBDialect.SQLSERVER;
            lane.supportsEnabled = true;
            lane.database = ep.database;
            lane.schema = schema;
            lane.table = "base_trg";
            lane.audit = "audit_trg";
            lane.trigger = "trg_en_it";
            lane.quote = "[";
            lane.prepareSql = List.of();
            lane.createTableSql = "CREATE TABLE [" + schema + "].[base_trg] ("
                    + "[id] INT NOT NULL PRIMARY KEY, [name] VARCHAR(60))";
            lane.createAuditSql = "CREATE TABLE [" + schema + "].[audit_trg] ([v] VARCHAR(60))";
            lane.createTriggerSql = "CREATE TRIGGER [" + schema + "].[trg_en_it] ON [" + schema
                    + "].[base_trg] AFTER INSERT AS BEGIN INSERT INTO [" + schema
                    + "].[audit_trg] ([v]) VALUES ('x'); END";
            lane.insertSql = id -> "INSERT INTO [" + schema + "].[base_trg] ([id], [name]) VALUES ("
                    + id + ", 'row" + id + "')";
            lane.countSql = "SELECT COUNT(*) AS [V] FROM [" + schema + "].[audit_trg]";
            run(lane, client);
        } finally {
            if (client != null) {
                try {
                    client.executeSqlSimple(ep.database, null,
                            "DROP TRIGGER IF EXISTS [" + schema + "].[trg_en_it] ON [" + schema + "].[base_trg]");
                } catch (Exception ignored) {
                }
                try {
                    client.executeSqlSimple(ep.database, null, "DROP TABLE IF EXISTS [" + schema + "].[audit_trg]");
                    client.executeSqlSimple(ep.database, null, "DROP TABLE IF EXISTS [" + schema + "].[base_trg]");
                } catch (Exception ignored) {
                }
                try {
                    client.executeSqlSimple(ep.database, null, "DROP SCHEMA IF EXISTS [" + schema + "]");
                } catch (Exception ignored) {
                }
                try {
                    client.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    @Test
    public void oracleTriggerEnabledLive() throws Throwable {
        Endpoint ep = endpoint("ORACLE", "127.0.0.1", 31521, "SYSTEM", "FREEPDB1");
        String schema = "SYSTEM";
        String table = "EASTRG_EN_BASE";
        String audit = "EASTRG_EN_AUDIT";
        String trigger = "EASTRG_EN_IT";
        Assume.assumeTrue("Oracle endpoint is not reachable", isReachable(ep.host, ep.port));
        ShellOracleClient client = null;
        try {
            client = open(ep, ShellPrototype.ORACLE, ShellOracleClient::new);
            dropQuietly(client, ep.database, schema, "DROP TRIGGER \"" + schema + "\".\"" + trigger + "\"");
            dropQuietly(client, ep.database, schema, "DROP TABLE \"" + schema + "\".\"" + audit + "\" PURGE");
            dropQuietly(client, ep.database, schema, "DROP TABLE \"" + schema + "\".\"" + table + "\" PURGE");

            Lane lane = new Lane();
            lane.id = "oracle";
            lane.dialect = DBDialect.ORACLE;
            lane.supportsEnabled = true;
            lane.database = ep.database;
            lane.schema = schema;
            lane.table = table;
            lane.audit = audit;
            lane.trigger = trigger;
            lane.quote = "\"";
            lane.prepareSql = List.of();
            lane.createTableSql = "CREATE TABLE \"" + schema + "\".\"" + table + "\" ("
                    + "\"ID\" INT NOT NULL PRIMARY KEY, \"NAME\" VARCHAR(60))";
            lane.createAuditSql = "CREATE TABLE \"" + schema + "\".\"" + audit + "\" (\"V\" VARCHAR(60))";
            lane.createTriggerSql = "CREATE OR REPLACE TRIGGER \"" + schema + "\".\"" + trigger
                    + "\" AFTER INSERT ON \"" + schema + "\".\"" + table + "\" FOR EACH ROW BEGIN INSERT INTO \""
                    + schema + "\".\"" + audit + "\" (\"V\") VALUES ('x'); END;";
            lane.insertSql = id -> "INSERT INTO \"" + schema + "\".\"" + table + "\" (\"ID\", \"NAME\") VALUES ("
                    + id + ", 'row" + id + "')";
            lane.countSql = "SELECT COUNT(*) AS \"V\" FROM \"" + schema + "\".\"" + audit + "\"";
            run(lane, client);
        } finally {
            if (client != null) {
                dropQuietly(client, ep.database, schema, "DROP TRIGGER \"" + schema + "\".\"" + trigger + "\"");
                dropQuietly(client, ep.database, schema, "DROP TABLE \"" + schema + "\".\"" + audit + "\" PURGE");
                dropQuietly(client, ep.database, schema, "DROP TABLE \"" + schema + "\".\"" + table + "\" PURGE");
                try {
                    client.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    @Test
    public void damengTriggerEnabledLive() throws Throwable {
        Endpoint ep = endpoint("DAMENG", "127.0.0.1", 15237, "SYSDBA", null);
        String schema = "EASYSHELL_TRG_EN_LIVE";
        String table = "BASE_TRG";
        String audit = "AUDIT_TRG";
        String trigger = "TRG_EN_IT";
        Assume.assumeTrue("达梦 endpoint is not reachable", isReachable(ep.host, ep.port));
        ShellDamengClient client = null;
        try {
            client = open(ep, ShellPrototype.DAMENG, ShellDamengClient::new);
            dropQuietly(client, null, null, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
            client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + schema + "\"");

            Lane lane = new Lane();
            lane.id = "dameng";
            lane.dialect = DBDialect.DAMENG;
            lane.supportsEnabled = true;
            lane.database = null;
            lane.schema = schema;
            lane.table = table;
            lane.audit = audit;
            lane.trigger = trigger;
            lane.quote = "\"";
            lane.prepareSql = List.of();
            lane.createTableSql = "CREATE TABLE \"" + schema + "\".\"" + table + "\" ("
                    + "\"ID\" INT NOT NULL PRIMARY KEY, \"NAME\" VARCHAR(60))";
            lane.createAuditSql = "CREATE TABLE \"" + schema + "\".\"" + audit + "\" (\"V\" VARCHAR(60))";
            lane.createTriggerSql = "CREATE TRIGGER \"" + schema + "\".\"" + trigger + "\" AFTER INSERT ON \""
                    + schema + "\".\"" + table + "\" FOR EACH ROW BEGIN INSERT INTO \"" + schema + "\".\""
                    + audit + "\" (\"V\") VALUES ('x'); END;";
            lane.insertSql = id -> "INSERT INTO \"" + schema + "\".\"" + table + "\" (\"ID\", \"NAME\") VALUES ("
                    + id + ", 'row" + id + "')";
            lane.countSql = "SELECT COUNT(*) AS \"V\" FROM \"" + schema + "\".\"" + audit + "\"";
            run(lane, client);
        } finally {
            if (client != null) {
                dropQuietly(client, null, null, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
                try {
                    client.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    // ===== 不支持原生启停 DDL 的方言：仅保留 UI 状态，不影响触发器实际执行 =====

    @Test
    public void mysqlTriggerEnabledLive() throws Throwable {
        Endpoint ep = endpoint("MYSQL", "127.0.0.1", 13306, "root", null);
        Assume.assumeTrue("MySQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_trg_en_live";
        ShellMysqlClient client = null;
        try {
            client = open(ep, ShellPrototype.MYSQL, ShellMysqlClient::new);
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
            client.executeSqlSimple(null, null, "CREATE DATABASE `" + database + "`");

            Lane lane = mysqlLikeLane("mysql", DBDialect.MYSQL, database, "base_trg", "audit_trg", "trg_en_it");
            run(lane, client);
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + database + "`");
        }
    }

    @Test
    public void mariadbTriggerEnabledLive() throws Throwable {
        Endpoint ep = endpoint("MARIADB", "127.0.0.1", 33306, "root", null);
        Assume.assumeTrue("MariaDB endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_trg_en_live";
        ShellMariadbClient client = null;
        try {
            client = open(ep, ShellPrototype.MARIADB, ShellMariadbClient::new);
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
            client.executeSqlSimple(null, null, "CREATE DATABASE `" + database + "`");

            Lane lane = mysqlLikeLane("mariadb", DBDialect.MARIADB, database, "base_trg", "audit_trg", "trg_en_it");
            run(lane, client);
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + database + "`");
        }
    }

    @Test
    public void oceanbaseTriggerEnabledLive() throws Throwable {
        Endpoint ep = endpoint("OCEANBASE", "127.0.0.1", 2881, "root@test", null);
        Assume.assumeTrue("OceanBase endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_trg_en_live";
        ShellOceanbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.OCEANBASE, ShellOceanbaseClient::new);
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
            client.executeSqlSimple(null, null, "CREATE DATABASE `" + database + "`");

            Lane lane = mysqlLikeLane("oceanbase", DBDialect.OCEANBASE, database, "base_trg", "audit_trg", "trg_en_it");
            run(lane, client);
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + database + "`");
        }
    }

    @Test
    public void db2TriggerEnabledLive() throws Throwable {
        Endpoint ep = endpoint("DB2", "127.0.0.1", 15000, "db2inst1", "TESTDB");
        String schema = "EASYSHELL_TRG_EN_LIVE";
        Assume.assumeTrue("DB2 endpoint is not reachable", isReachable(ep.host, ep.port));
        ShellDb2Client client = null;
        try {
            client = open(ep, ShellPrototype.DB2, ShellDb2Client::new);
            dropQuietly(client, ep.database, schema, "DROP TRIGGER \"" + schema + "\".\"TRG_EN_IT\"");
            dropQuietly(client, ep.database, schema, "DROP TABLE \"" + schema + "\".\"AUDIT_TRG\"");
            dropQuietly(client, ep.database, schema, "DROP TABLE \"" + schema + "\".\"BASE_TRG\"");
            dropQuietly(client, ep.database, schema, "DROP SCHEMA \"" + schema + "\" RESTRICT");
            client.executeSqlSimple(ep.database, schema, "CREATE SCHEMA \"" + schema + "\"");

            Lane lane = new Lane();
            lane.id = "db2";
            lane.dialect = DBDialect.DB2;
            lane.supportsEnabled = false;
            lane.database = ep.database;
            lane.schema = schema;
            lane.table = "BASE_TRG";
            lane.audit = "AUDIT_TRG";
            lane.trigger = "TRG_EN_IT";
            lane.quote = "\"";
            lane.prepareSql = List.of();
            lane.createTableSql = "CREATE TABLE \"" + schema + "\".\"BASE_TRG\" ("
                    + "\"ID\" INT NOT NULL PRIMARY KEY, \"NAME\" VARCHAR(60))";
            lane.createAuditSql = "CREATE TABLE \"" + schema + "\".\"AUDIT_TRG\" (\"V\" VARCHAR(60))";
            lane.createTriggerSql = "CREATE TRIGGER \"" + schema + "\".\"TRG_EN_IT\" AFTER INSERT ON \""
                    + schema + "\".\"BASE_TRG\" REFERENCING NEW AS N FOR EACH ROW MODE DB2SQL BEGIN ATOMIC "
                    + "INSERT INTO \"" + schema + "\".\"AUDIT_TRG\" (\"V\") VALUES ('x'); END";
            lane.insertSql = id -> "INSERT INTO \"" + schema + "\".\"BASE_TRG\" (\"ID\", \"NAME\") VALUES ("
                    + id + ", 'row" + id + "')";
            lane.countSql = "SELECT COUNT(*) AS \"V\" FROM \"" + schema + "\".\"AUDIT_TRG\"";
            run(lane, client);
        } finally {
            if (client != null) {
                dropQuietly(client, ep.database, null, "DROP TRIGGER \"" + schema + "\".\"TRG_EN_IT\"");
                dropQuietly(client, ep.database, null, "DROP TABLE \"" + schema + "\".\"AUDIT_TRG\"");
                dropQuietly(client, ep.database, null, "DROP TABLE \"" + schema + "\".\"BASE_TRG\"");
                dropQuietly(client, ep.database, null, "DROP SCHEMA \"" + schema + "\" RESTRICT");
                try {
                    client.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    @Test
    public void h2TriggerEnabledLive() throws Throwable {
        Path dir = Files.createTempDirectory("easyshell-h2-trg-en-");
        ShellH2Client client = null;
        try {
            ShellConnect connect = new ShellConnect();
            connect.setName("h2-trg-en");
            connect.setType(ShellPrototype.H2);
            connect.setOsType(ShellPrototype.H2);
            connect.setHost(dir.resolve("trg_en").toString());
            connect.setConnectTimeOut(5);
            connect.setReadonly(false);
            connect.setEnvironment("urlMode=file\nschema=PUBLIC\ncreateIfMissing=true\n");
            client = new ShellH2Client(connect);
            client.start(5000);

            String schema = "PUBLIC";
            String table = "BASE_TRG_EN";
            String audit = "AUDIT_TRG_EN";
            String trigger = "TRG_EN_IT";
            dropQuietly(client, null, schema, "DROP TRIGGER \"" + schema + "\".\"" + trigger + "\"");
            dropQuietly(client, null, schema, "DROP TABLE \"" + schema + "\".\"" + audit + "\"");
            dropQuietly(client, null, schema, "DROP TABLE \"" + schema + "\".\"" + table + "\"");

            Lane lane = new Lane();
            lane.id = "h2";
            lane.dialect = DBDialect.H2;
            lane.supportsEnabled = false;
            lane.database = null;
            lane.schema = schema;
            lane.table = table;
            lane.audit = audit;
            lane.trigger = trigger;
            lane.quote = "\"";
            lane.prepareSql = List.of();
            lane.createTableSql = "CREATE TABLE \"" + schema + "\".\"" + table + "\" ("
                    + "\"ID\" INT NOT NULL PRIMARY KEY, \"NAME\" VARCHAR(60))";
            lane.createAuditSql = "CREATE TABLE \"" + schema + "\".\"" + audit + "\" (\"V\" VARCHAR(60))";
            H2Trigger h2Trigger = new H2Trigger(trigger);
            h2Trigger.setPolicy("AFTER INSERT");
            h2Trigger.setDefinition("INSERT INTO \"" + schema + "\".\"" + audit + "\" (\"V\") VALUES ('x');");
            lane.createTriggerSql = h2Trigger.toCreateSql(table);
            lane.insertSql = id -> "INSERT INTO \"" + schema + "\".\"" + table + "\" (\"ID\", \"NAME\") VALUES ("
                    + id + ", 'row" + id + "')";
            lane.countSql = "SELECT COUNT(*) AS \"V\" FROM \"" + schema + "\".\"" + audit + "\"";
            run(lane, client);
        } finally {
            if (client != null) {
                try {
                    client.close();
                } catch (Exception ignored) {
                }
            }
            deleteQuietly(dir);
        }
    }

    @Test
    public void sqliteTriggerEnabledLive() throws Throwable {
        Path dir = Files.createTempDirectory("easyshell-sqlite-trg-en-");
        ShellSqliteClient client = null;
        try {
            ShellConnect connect = new ShellConnect();
            connect.setName("sqlite-trg-en");
            connect.setType(ShellPrototype.SQLITE);
            connect.setOsType(ShellPrototype.SQLITE);
            connect.setHost(dir.resolve("trg_en.db").toString());
            connect.setConnectTimeOut(5);
            connect.setReadonly(false);
            connect.setEnvironment("journal_mode=DELETE\nforeign_keys=1\nsynchronous=NORMAL\ncreateIfMissing=true\n");
            client = new ShellSqliteClient(connect);
            client.start(5000);

            String database = "main";
            String table = "base_trg_en";
            String audit = "audit_trg_en";
            String trigger = "trg_en_it";
            dropQuietly(client, database, null, "DROP TRIGGER IF EXISTS " + trigger);
            dropQuietly(client, database, null, "DROP TABLE IF EXISTS " + table);
            dropQuietly(client, database, null, "DROP TABLE IF EXISTS " + audit);

            Lane lane = new Lane();
            lane.id = "sqlite";
            lane.dialect = DBDialect.SQLITE;
            lane.supportsEnabled = false;
            lane.database = database;
            lane.schema = null;
            lane.table = table;
            lane.audit = audit;
            lane.trigger = trigger;
            lane.quote = "\"";
            lane.prepareSql = List.of();
            lane.createTableSql = "CREATE TABLE " + table + " (id INTEGER PRIMARY KEY, name TEXT)";
            lane.createAuditSql = "CREATE TABLE " + audit + " (v TEXT)";
            lane.createTriggerSql = "CREATE TRIGGER " + trigger + " AFTER INSERT ON " + table
                    + " FOR EACH ROW BEGIN INSERT INTO " + audit + " (v) VALUES ('x'); END";
            lane.insertSql = id -> "INSERT INTO " + table + " (id, name) VALUES (" + id + ", 'row" + id + "')";
            lane.countSql = "SELECT COUNT(*) AS \"V\" FROM " + audit;
            run(lane, client);
        } finally {
            if (client != null) {
                try {
                    client.close();
                } catch (Exception ignored) {
                }
            }
            deleteQuietly(dir);
        }
    }

    // ===== 公共矩阵执行逻辑 =====

    private static void run(Lane lane, DBClient client) {
        SimpleLiveDbDriver driver = new SimpleLiveDbDriver(lane.id, lane.dialect, client,
                lane.database, lane.schema, lane.quote);
        int row = 1;
        // 准备对象与触发器
        for (String sql : lane.prepareSql) {
            driver.execute(sql);
        }
        driver.execute(lane.createTableSql);
        driver.execute(lane.createAuditSql);
        driver.execute(lane.createTriggerSql);

        DBTrigger loaded = findTrigger(client, lane);
        assertNotNull(lane.id + ": 新建触发器应能回读", loaded);
        assertTrue(lane.id + ": 触发器应实现 ShellDBTrigger", loaded instanceof ShellDBTrigger);
        ShellDBTrigger shell = (ShellDBTrigger) loaded;
        assertTrue(lane.id + ": 新建触发器初始应启用", shell.isEnabled());
        assertTrue(lane.id + ": 初始 originalEnabled 应为 true", shell.originalEnabled());
        assertFalse(lane.id + ": 初始不应标记启用变化", shell.isEnabledChanged());
        String full = ShellTriggerHelper.fullDefinition(loaded);
        assertTrue(lane.id + ": 完整定义不应为空: " + full, full != null && !full.isBlank());

        // 启用状态下触发器真实执行
        long before = count(driver, lane);
        driver.execute(lane.insertSql.apply(row++));
        assertEquals(lane.id + ": 启用状态下触发器应执行", before + 1, count(driver, lane));

        if (lane.supportsEnabled) {
            String disableSql = ShellTriggerHelper.enabledSql(lane.dialect, lane.schema, lane.table,
                    lane.trigger, false);
            assertNotNull(lane.id + ": 应生成禁用 SQL", disableSql);
            assertTrue(lane.id + ": 禁用 SQL 应包含 DISABLE: " + disableSql,
                    disableSql.toUpperCase(Locale.ROOT).contains("DISABLE"));
            // 改表保存路径会先去掉语句终止符再执行（Oracle 裸 JDBC 执行 ALTER TRIGGER ...; 会报 ORA-03048）
            driver.execute(executableSql(disableSql));

            DBTrigger disabled = findTrigger(client, lane);
            assertNotNull(lane.id + ": 禁用后触发器仍应可回读", disabled);
            ShellDBTrigger disabledShell = (ShellDBTrigger) disabled;
            assertFalse(lane.id + ": 禁用后应回读为未启用", disabledShell.isEnabled());
            assertFalse(lane.id + ": 禁用后 originalEnabled 应为 false", disabledShell.originalEnabled());
            assertFalse(lane.id + ": 禁用后不应标记启用变化", disabledShell.isEnabledChanged());
            String disabledFull = ShellTriggerHelper.fullDefinition(disabled);
            assertTrue(lane.id + ": 禁用后完整定义仍不应为空", disabledFull != null && !disabledFull.isBlank());

            // 数据库层：禁用后不再执行
            long disabledCount = count(driver, lane);
            driver.execute(lane.insertSql.apply(row++));
            assertEquals(lane.id + ": 禁用后触发器不应执行", disabledCount, count(driver, lane));

            String enableSql = ShellTriggerHelper.enabledSql(lane.dialect, lane.schema, lane.table,
                    lane.trigger, true);
            assertNotNull(lane.id + ": 应生成启用 SQL", enableSql);
            assertTrue(lane.id + ": 启用 SQL 应包含 ENABLE: " + enableSql,
                    enableSql.toUpperCase(Locale.ROOT).contains("ENABLE"));
            driver.execute(executableSql(enableSql));

            DBTrigger enabled = findTrigger(client, lane);
            assertNotNull(lane.id + ": 重新启用后触发器仍应可回读", enabled);
            ShellDBTrigger enabledShell = (ShellDBTrigger) enabled;
            assertTrue(lane.id + ": 重新启用后应回读为启用", enabledShell.isEnabled());
            assertTrue(lane.id + ": 重新启用后 originalEnabled 应为 true", enabledShell.originalEnabled());
            assertFalse(lane.id + ": 重新启用后不应标记启用变化", enabledShell.isEnabledChanged());

            // 重新启用后恢复执行
            long enabledCount = count(driver, lane);
            driver.execute(lane.insertSql.apply(row));
            assertEquals(lane.id + ": 重新启用后触发器应恢复执行", enabledCount + 1, count(driver, lane));

            // 仅切换启用状态：模型层面不重建，只生成启停语句
            ShellDBTrigger model = (ShellDBTrigger) findTrigger(client, lane);
            model.setEnabled(false);
            model.setChangedFlag("enabled", model.isEnabledChanged());
            assertTrue(lane.id + ": 启用状态应标记变化", model.isEnabledChanged());
            assertFalse(lane.id + ": 仅切换启用状态不应视为定义变化",
                    ShellTriggerHelper.isDefinitionChanged(model));
            assertFalse(lane.id + ": 仅切换启用状态不应需要删除",
                    ShellTriggerHelper.isDropRequired(model));
            assertFalse(lane.id + ": 仅切换启用状态不应需要重建",
                    ShellTriggerHelper.isCreateRequired(model));
            assertTrue(lane.id + ": 仅切换启用状态应生成启停语句",
                    ShellTriggerHelper.shouldApplyEnabledSql(model));
            assertEquals(lane.id + ": 模型生成的禁用 SQL 应一致", disableSql,
                    ShellTriggerHelper.enabledSql(lane.dialect, lane.schema, lane.table, lane.trigger, false));
        } else {
            assertNull(lane.id + ": 不支持原生禁用，不应生成禁用 SQL",
                    ShellTriggerHelper.enabledSql(lane.dialect, lane.schema, lane.table, lane.trigger, false));
            assertNull(lane.id + ": 不支持原生启用，不应生成启用 SQL",
                    ShellTriggerHelper.enabledSql(lane.dialect, lane.schema, lane.table, lane.trigger, true));

            // UI 状态可维护，但数据库层与生成器都不产生启停动作
            ShellDBTrigger model = (ShellDBTrigger) findTrigger(client, lane);
            model.setEnabled(false);
            model.setChangedFlag("enabled", model.isEnabledChanged());
            assertTrue(lane.id + ": UI 启用状态应可置为禁用", model.isEnabledChanged());
            assertFalse(lane.id + ": 仅切换启用状态不应视为定义变化",
                    ShellTriggerHelper.isDefinitionChanged(model));
            assertFalse(lane.id + ": 仅切换启用状态不应需要删除",
                    ShellTriggerHelper.isDropRequired(model));
            assertFalse(lane.id + ": 仅切换启用状态不应需要重建",
                    ShellTriggerHelper.isCreateRequired(model));
            assertNull(lane.id + ": 不支持方言即使状态变化也不生成启停 SQL",
                    ShellTriggerHelper.enabledSql(lane.dialect, lane.schema, lane.table, lane.trigger, false));

            long beforeDisabledInsert = count(driver, lane);
            driver.execute(lane.insertSql.apply(row++));
            assertEquals(lane.id + ": 不支持方言仅保留 UI，真实触发器不应受影响",
                    beforeDisabledInsert + 1, count(driver, lane));
            DBTrigger reloaded = findTrigger(client, lane);
            assertNotNull(lane.id + ": 再次查询触发器应存在", reloaded);
            assertTrue(lane.id + ": 数据库层触发器应保持启用", ((ShellDBTrigger) reloaded).isEnabled());
        }
    }

    /**
     * 去掉语句终止符，与表设计保存路径 stripStatementTerminator 的行为保持一致
     */
    private static String executableSql(String sql) {
        String value = sql == null ? "" : sql.trim();
        while (value.endsWith(";")) {
            value = value.substring(0, value.length() - 1).trim();
        }
        return value;
    }

    private static DBTrigger findTrigger(DBClient client, Lane lane) {
        List<? extends DBTrigger> triggers = client.selectTriggers(
                DBTriggerSelectParam.of(lane.database, lane.schema, lane.table));
        return triggers.stream()
                .filter(t -> lane.trigger.equalsIgnoreCase(t.getName()))
                .findFirst()
                .orElse(null);
    }

    private static long count(SimpleLiveDbDriver driver, Lane lane) {
        Object value = scalar(driver, lane.countSql);
        return ((Number) value).longValue();
    }

    private static Lane mysqlLikeLane(String id, DBDialect dialect, String database,
                                      String table, String audit, String trigger) {
        Lane lane = new Lane();
        lane.id = id;
        lane.dialect = dialect;
        lane.supportsEnabled = false;
        lane.database = database;
        lane.schema = null;
        lane.table = table;
        lane.audit = audit;
        lane.trigger = trigger;
        lane.quote = "`";
        lane.prepareSql = List.of();
        lane.createTableSql = "CREATE TABLE `" + database + "`.`" + table + "` ("
                + "`id` INT NOT NULL PRIMARY KEY, `name` VARCHAR(60))";
        lane.createAuditSql = "CREATE TABLE `" + database + "`.`" + audit + "` (`v` VARCHAR(60))";
        lane.createTriggerSql = "CREATE TRIGGER `" + database + "`.`" + trigger + "` AFTER INSERT ON `"
                + database + "`.`" + table + "` FOR EACH ROW INSERT INTO `" + database + "`.`" + audit
                + "` (`v`) VALUES ('x')";
        lane.insertSql = row -> "INSERT INTO `" + database + "`.`" + table + "` (`id`, `name`) VALUES ("
                + row + ", 'row" + row + "')";
        lane.countSql = "SELECT COUNT(*) AS `V` FROM `" + database + "`.`" + audit + "`";
        return lane;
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
        int timeout = "Oceanbase".equalsIgnoreCase(prototype) ? 120 : 5;
        connect.setConnectTimeOut(timeout);
        T client = factory.apply(connect);
        client.start(timeout * 1000);
        assertTrue("真库连接失败: " + prototype, client.isConnected());
        return client;
    }

    private static void close(DBClient client, String database, String dropSql) {
        if (client == null) {
            return;
        }
        try {
            client.executeSqlSimple(database, null, dropSql);
        } catch (Exception ignored) {
        }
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

    private static void deleteQuietly(Path dir) {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        try {
            List<Path> paths = new ArrayList<>();
            Files.walk(dir).forEach(paths::add);
            paths.sort(Comparator.reverseOrder());
            for (Path path : paths) {
                path.toFile().delete();
            }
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
        private boolean supportsEnabled;
        private String database;
        private String schema;
        private String table;
        private String audit;
        private String trigger;
        private String quote;
        private List<String> prepareSql;
        private String createTableSql;
        private String createAuditSql;
        private String createTriggerSql;
        private java.util.function.IntFunction<String> insertSql;
        private String countSql;
    }
}
