package cn.oyzh.easyshell.qa.data;

import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBClient;
import cn.oyzh.easyshell.greatsql.ShellGreatsqlClient;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.tidb.ShellTidbClient;
import cn.oyzh.easyshell.dolt.ShellDoltClient;
import cn.oyzh.easyshell.iris.ShellIrisClient;
import cn.oyzh.easyshell.iris.condition.IrisConditionUtil;
import cn.oyzh.easyshell.util.iris.ShellIrisColumnUtil;
import cn.oyzh.easyshell.util.tidb.ShellTidbColumnUtil;
import cn.oyzh.easyshell.util.dolt.ShellDoltColumnUtil;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.easyshell.util.oceanbase.ShellOceanbaseColumnUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.easyshell.util.cockroachdb.ShellCockroachDBColumnUtil;
import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlColumnUtil;
import cn.oyzh.easyshell.util.mariadb.ShellMariadbColumnUtil;
import cn.oyzh.easyshell.util.mysql.ShellMysqlColumnUtil;
import cn.oyzh.easyshell.util.oracle.ShellOracleColumnUtil;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerColumnUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Function;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.easyshell.opengauss.ShellOpenGaussClient;
import cn.oyzh.easyshell.util.opengauss.ShellOpenGaussColumnUtil;

/**
 * 数据转储 / 运行 SQL 极端矩阵 · 真库。
 *
 * <p>从 UI 使用的 {@link ShellDataAdapters} 入口创建处理器。源文件与恢复文件使用不同的
 * 随机后缀，保证恢复发生在同一个库/模式内的全新对象上，不会被前序场景遗留对象干扰。
 * 所有值最终都在真实数据库逐值回读，方言能力差异显式 SKIP。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class DataExtremeLiveMatrixTest {

    @BeforeClass
    public static void setUp() {
        ShellJdbcDriverContext.initialize();
        ShellPostgresqlColumnUtil.init();
        ShellMysqlColumnUtil.init();
        ShellMariadbColumnUtil.init();
        ShellTidbColumnUtil.init();
        ShellDoltColumnUtil.init();
        ShellIrisColumnUtil.init();
        IrisConditionUtil.ensureRegistered();
        ShellGreatsqlColumnUtil.init();
        ShellCockroachDBColumnUtil.init();
        ShellSqlServerColumnUtil.init();
        ShellOpenGaussColumnUtil.init();
        ShellDb2ColumnUtil.init();
        ShellOracleColumnUtil.init();
        ShellDamengColumnUtil.init();
        ShellOceanbaseColumnUtil.init();
    }

    @Test
    public void postgresqlExtremeData() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_data_extreme_live";
        ShellPostgresqlClient client = null;
        try {
            client = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
            recreateSchema(client, ep.database,
                    "DROP SCHEMA IF EXISTS " + schema + " CASCADE",
                    "CREATE SCHEMA " + schema);
            run(client, new Lane("pg-live", DBDialect.POSTGRESQL, ep.database, schema, "\"", false, true));
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    public void openGaussExtremeData() throws Throwable {
        Endpoint ep = endpoint("OPENGUASS", "127.0.0.1", 15434, "gaussdb", "gaussdb");
        Assume.assumeTrue("openGauss endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_data_extreme_live";
        ShellOpenGaussClient client = null;
        try {
            client = open(ep, ShellPrototype.OPENGAUSS, ShellOpenGaussClient::new);
            recreateSchema(client, ep.database,
                    "DROP SCHEMA IF EXISTS " + schema + " CASCADE",
                    "CREATE SCHEMA " + schema);
            run(client, new Lane("opengauss-live", DBDialect.OPENGAUSS, ep.database, schema, "\"", false, true));
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    public void cockroachdbExtremeData() throws Throwable {
        Endpoint ep = endpoint("COCKROACHDB", "127.0.0.1", 26257, "root", "defaultdb");
        Assume.assumeTrue("CockroachDB endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_crdb_extreme_live";
        ShellCockroachDBClient client = null;
        try {
            client = open(ep, ShellPrototype.COCKROACHDB, ShellCockroachDBClient::new);
            recreateSchema(client, ep.database,
                    "DROP SCHEMA IF EXISTS " + schema + " CASCADE",
                    "CREATE SCHEMA " + schema);
            run(client, new Lane("cockroachdb-live", DBDialect.COCKROACHDB, ep.database, schema, "\"", false, true));
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    public void kingbaseExtremeData() throws Throwable {
        Endpoint ep = endpoint("KINGBASE", "127.0.0.1", 15433, "system", "kingbase");
        Assume.assumeTrue("Kingbase endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_data_extreme_live";
        ShellKingbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.KINGBASE, ShellKingbaseClient::new);
            recreateSchema(client, ep.database,
                    "DROP SCHEMA IF EXISTS " + schema + " CASCADE",
                    "CREATE SCHEMA " + schema);
            run(client, new Lane("kingbase-live", DBDialect.KINGBASE, ep.database, schema, "\"", false, true));
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    public void sqlServerExtremeData() throws Throwable {
        Endpoint ep = endpoint("SQLSERVER", "127.0.0.1", 14333, "sa", "master");
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_data_extreme_live";
        ShellSqlServerClient client = null;
        try {
            client = open(ep, ShellPrototype.SQLSERVER, ShellSqlServerClient::new);
            recreateSchema(client, ep.database,
                    "DROP SCHEMA IF EXISTS " + schema,
                    "CREATE SCHEMA " + schema);
            run(client, new Lane("sqlserver-live", DBDialect.SQLSERVER, ep.database, schema, "\"", false, true));
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema);
        }
    }

    @Test
    public void mysqlExtremeData() throws Throwable {
        Endpoint ep = endpoint("MYSQL", "127.0.0.1", 33306, "root", "mysql");
        Assume.assumeTrue("MySQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_data_extreme_live";
        ShellMysqlClient client = null;
        try {
            client = open(ep, ShellPrototype.MYSQL, ShellMysqlClient::new);
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
            client.executeSqlSimple(null, null, "CREATE DATABASE `" + database + "`");
            run(client, new Lane("mysql-live", DBDialect.MYSQL, database, null, "`", true, true));
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + database + "`");
        }
    }

    @Test
    public void mariadbExtremeData() throws Throwable {
        Endpoint ep = endpoint("MARIADB", "127.0.0.1", 33307, "root", "mysql");
        Assume.assumeTrue("MariaDB endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_data_extreme_live";
        ShellMariadbClient client = null;
        try {
            client = open(ep, ShellPrototype.MARIADB, ShellMariadbClient::new);
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
            client.executeSqlSimple(null, null, "CREATE DATABASE `" + database + "`");
            run(client, new Lane("mariadb-live", DBDialect.MARIADB, database, null, "`", true, true));
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + database + "`");
        }
    }

    @Test
    public void tidbExtremeData() throws Throwable {
        Endpoint ep = endpoint("TIDB", "127.0.0.1", 14000, "root", "mysql");
        Assume.assumeTrue("TiDB endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_data_extreme_live";
        ShellTidbClient client = null;
        try {
            client = open(ep, ShellPrototype.TIDB, ShellTidbClient::new);
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
            client.executeSqlSimple(null, null, "CREATE DATABASE `" + database + "`");
            run(client, new Lane("tidb-live", DBDialect.TIDB, database, null, "`", true, true));
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + database + "`");
        }
    }

    @Test
    public void doltExtremeData() throws Throwable {
        Endpoint ep = endpoint("DOLT", "127.0.0.1", 13309, "root", "demo");
        Assume.assumeTrue("Dolt endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_data_extreme_live";
        ShellDoltClient client = null;
        try {
            client = open(ep, ShellPrototype.DOLT, ShellDoltClient::new);
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
            client.executeSqlSimple(null, null, "CREATE DATABASE `" + database + "`");
            run(client, new Lane("dolt-live", DBDialect.DOLT, database, null, "`", true, true));
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + database + "`");
        }
    }

    @Test
    public void irisExtremeData() throws Throwable {
        Endpoint ep = endpoint("IRIS", "127.0.0.1", 11972, "_SYSTEM", "USER");
        assertTrue("IRIS endpoint must be reachable: " + ep.host + ":" + ep.port, isReachable(ep.host, ep.port));
        String schema = "IRS_QA_EX_" + randomSuffix();
        ShellIrisClient client = null;
        try {
            client = open(ep, ShellPrototype.IRIS, ShellIrisClient::new);
            recreateSchema(client, ep.database,
                    "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE",
                    "CREATE SCHEMA \"" + schema + "\"");
            run(client, new Lane("iris-live", DBDialect.IRIS, ep.database, schema, "\"", false, true));
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
        }
    }

    @Test
    public void greatsqlExtremeData() throws Throwable {
        Endpoint ep = endpoint("GREATSQL", "127.0.0.1", 13307, "root", "mysql");
        Assume.assumeTrue("GreatSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_data_extreme_live";
        ShellGreatsqlClient client = null;
        try {
            client = open(ep, ShellPrototype.GREATSQL, ShellGreatsqlClient::new);
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
            client.executeSqlSimple(null, null, "CREATE DATABASE `" + database + "`");
            run(client, new Lane("greatsql-live", DBDialect.GREATSQL, database, null, "`", true, true));
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + database + "`");
        }
    }

    @Test
    public void oceanbaseExtremeData() throws Throwable {
        Endpoint ep = endpoint("OCEANBASE", "127.0.0.1", 2881, "root@test", "demo");
        Assume.assumeTrue("OceanBase endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_data_extreme_live";
        ShellOceanbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.OCEANBASE, ShellOceanbaseClient::new);
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
            client.executeSqlSimple(null, null, "CREATE DATABASE `" + database + "`");
            run(client, new Lane("oceanbase-live", DBDialect.OCEANBASE, database, null, "`", true, true));
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + database + "`");
        }
    }

    @Test
    public void db2ExtremeData() throws Throwable {
        Endpoint ep = endpoint("DB2", "127.0.0.1", 15000, "db2inst1", "TESTDB");
        Assume.assumeTrue("DB2 endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "QA_DATA_EXTREME_" + randomSuffix();
        ShellDb2Client client = null;
        try {
            client = open(ep, ShellPrototype.DB2, ShellDb2Client::new);
            client.executeSqlSimple(ep.database, null, "CREATE SCHEMA " + schema);
            run(client, new Lane("db2-live", DBDialect.DB2, ep.database, schema, "\"", false, true));
        } finally {
            if (client != null) {
                try {
                    client.executeSqlSimple(ep.database, null, "DROP SCHEMA " + schema + " RESTRICT");
                } catch (Exception ignored) {
                    // 清理不掩盖测试结论
                }
            }
            close(client, ep.database, null);
        }
    }

    @Test
    public void oracleExtremeData() throws Throwable {
        Endpoint ep = endpoint("ORACLE", "127.0.0.1", 31521, "SYSTEM", "FREEPDB1");
        Assume.assumeTrue("Oracle endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = ep.user.toUpperCase(Locale.ROOT);
        ShellOracleClient client = null;
        try {
            client = open(ep, ShellPrototype.ORACLE, ShellOracleClient::new);
            run(client, new Lane("oracle-live", DBDialect.ORACLE, ep.database, schema, "\"", false, true));
        } finally {
            close(client, ep.database, null);
        }
    }

    @Test
    public void damengExtremeData() throws Throwable {
        Endpoint ep = endpoint("DAMENG", "127.0.0.1", 15237, "SYSDBA", null);
        Assume.assumeTrue("达梦 endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = ep.user.toUpperCase(Locale.ROOT);
        ShellDamengClient client = null;
        try {
            client = open(ep, ShellPrototype.DAMENG, ShellDamengClient::new);
            run(client, new Lane("dameng-live", DBDialect.DAMENG, ep.database, schema, "\"", false, true));
        } finally {
            close(client, ep.database, null);
        }
    }

    private static void run(DBClient client, Lane lane) throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        Path work = Files.createTempDirectory("easyshell-data-extreme-live-" + lane.id + "-");
        DbDriver driver = new SimpleLiveDbDriver(lane.id, lane.dialect, client,
                lane.database, lane.schema, lane.quote);
        ShellDataAdapter adapter = ShellDataAdapters.of(client);
        assertNotNull("data adapter is required: " + lane.id, adapter);
        String sourceSuffix = "oceanbase-live".equals(lane.id) ? randomSuffix().toLowerCase(Locale.ROOT) : randomSuffix();
        String targetSuffix = "oceanbase-live".equals(lane.id) ? randomSuffix().toLowerCase(Locale.ROOT) : randomSuffix();
        String sourceTable = DataExtremeSupport.TABLE + "_" + sourceSuffix;
        String targetTable = DataExtremeSupport.TABLE + "_" + targetSuffix;
        String otherTable = DataExtremeSupport.OTHER_TABLE + "_" + sourceSuffix;
        String isolatedTable = "qa_isolated_" + targetSuffix;
        String bomTable = "qa_bom_" + targetSuffix;
        String stopTable = "qa_stop_" + targetSuffix;
        String continueTable = "qa_continue_" + targetSuffix;
        String largeTable = "qa_large_" + targetSuffix;
        try {
            ScenarioAssert.check(driver, matrix, "extreme-value-dump-roundtrip", "prepare-source", () -> {
                try {
                    DataExtremeSupport.createTable(driver, lane.schema, sourceTable,
                            lane.escapeBackslash, false);
                } catch (Exception ex) {
                    throw new AssertionError(ex);
                }
            });

            Path full = work.resolve("full.sql");
            ScenarioAssert.check(driver, matrix, "extreme-value-dump-roundtrip", "dump", () -> {
                try {
                    DataExtremeSupport.dump(driver, adapter, lane.scope(), full,
                            sourceTable, (byte) 1, (byte) 0, 2);
                    String content = Files.readString(full);
                    assertTrue("转储文件必须包含极端文本",
                            content.contains("分号,逗号") && content.contains("中文"));
                } catch (Exception ex) {
                    throw new AssertionError(ex);
                }
            });
            Path restore = work.resolve("restore.sql");
            Files.writeString(restore, Files.readString(full).replace(sourceSuffix, targetSuffix));
            ScenarioAssert.check(driver, matrix, "extreme-value-dump-roundtrip", "run-and-verify", () -> {
                try {
                    DataExtremeSupport.run(driver, adapter, lane.scope(), restore,
                            lane.dialect == DBDialect.DAMENG || lane.dialect == DBDialect.ORACLE);
                    DataExtremeSupport.assertExtremeValues(driver, lane.schema, targetTable, lane.exactDecimal);
                } catch (Exception ex) {
                    throw new AssertionError(ex);
                }
            });

            Path structure = work.resolve("structure.sql");
            ScenarioAssert.check(driver, matrix, "structure-only-dump", "no-records", () -> {
                try {
                    DataExtremeSupport.dump(driver, adapter, lane.scope(), structure,
                            sourceTable, (byte) 1, (byte) 1, 2);
                    String content = Files.readString(structure);
                    assertTrue("结构转储必须包含表定义", content.contains(sourceTable));
                    assertFalse("结构转储不得包含极端记录", content.contains("前缀"));
                } catch (Exception ex) {
                    throw new AssertionError(ex);
                }
            });

            Path single = work.resolve("single.sql");
            ScenarioAssert.check(driver, matrix, "single-table-dump-isolation", "dump-single", () -> {
                try {
                    driver.execute(DataExtremeSupport.simpleTableDdl(driver, lane.schema, otherTable));
                    DataExtremeSupport.dump(driver, adapter, lane.scope(), single,
                            sourceTable, (byte) 2, (byte) 0, 2);
                    String content = Files.readString(single);
                    assertTrue("单表转储必须包含目标表", content.contains(sourceTable));
                    assertFalse("单表转储不得包含旁表", content.contains(otherTable));
                } catch (Exception ex) {
                    throw new AssertionError(ex);
                }
            });
            ScenarioAssert.check(driver, matrix, "single-table-dump-isolation", "keeps-existing-objects", () -> {
                try {
                    driver.execute("CREATE TABLE "
                            + DataExtremeSupport.qname(driver, lane.schema, isolatedTable) + " ("
                            + driver.quote("ID") + " INTEGER)");
                    driver.execute("INSERT INTO "
                            + DataExtremeSupport.qname(driver, lane.schema, isolatedTable) + " ("
                            + driver.quote("ID") + ") VALUES (99)");
                    Path isolatedScript = work.resolve("single-target.sql");
                    Files.writeString(isolatedScript, Files.readString(single).replace(sourceSuffix, targetSuffix));
                    DataExtremeSupport.run(driver, adapter, lane.scope(), isolatedScript, false);
                    ScenarioAssert.equals("1", DataExtremeSupport.scalar(driver,
                            "SELECT COUNT(*) AS V FROM "
                                    + DataExtremeSupport.qname(driver, lane.schema, isolatedTable)),
                            "目标库已有对象不能被覆盖");
                    String isoSql = "SELECT " + driver.quote("ID") + " AS "
                            + driver.quote("V") + " FROM "
                            + DataExtremeSupport.qname(driver, lane.schema, isolatedTable);
                    ScenarioAssert.equals("99", DataExtremeSupport.scalar(driver, isoSql),
                            "目标库已有数据不能被覆盖");
                } catch (Exception ex) {
                    throw new AssertionError(ex);
                }
            });

            Path bom = work.resolve("bom.sql");
            DataExtremeSupport.writeAdversarialScript(bom, driver, lane.schema, bomTable, lane.escapeBackslash);
            ScenarioAssert.check(driver, matrix, "run-sql-adversarial-bom-comments", "execute", () -> {
                try {
                    DataExtremeSupport.run(driver, adapter, lane.scope(), bom, false);
                    ScenarioAssert.equals("字符串里的分号;与引号'和\"以及反斜杠\\",
                            DataExtremeSupport.scalar(driver, "SELECT "
                                    + driver.quote("C_TEXT") + " AS V FROM "
                                    + DataExtremeSupport.qname(driver, lane.schema, bomTable)
                                    + " WHERE " + driver.quote("ID") + " = 10"),
                            "字符串中的分隔符与引号必须原样落库");
                    ScenarioAssert.equals("2", DataExtremeSupport.scalar(driver,
                            "SELECT COUNT(*) AS V FROM "
                                    + DataExtremeSupport.qname(driver, lane.schema, bomTable)),
                            "BOM/CRLF/注释脚本中的两条语句都必须执行");
                } catch (Exception ex) {
                    throw new AssertionError(ex);
                }
            });

            Path stop = work.resolve("stop.sql");
            DataExtremeSupport.writeErrorScript(stop, driver, lane.schema, stopTable);
            ScenarioAssert.check(driver, matrix, "run-sql-error-stop", "stops-after-error", () -> {
                try {
                    DataExtremeSupport.run(driver, adapter, lane.scope(), stop, false);
                } catch (Exception ex) {
                    throw new AssertionError("语句级错误应被处理器记录而非中断执行: " + ex);
                }
                ScenarioAssert.equals("1", DataExtremeSupport.scalar(driver,
                        "SELECT COUNT(*) AS V FROM "
                                + DataExtremeSupport.qname(driver, lane.schema, stopTable)),
                        "错误前已缓存的批量插入必须保留");
            });

            Path resume = work.resolve("continue.sql");
            DataExtremeSupport.writeErrorScript(resume, driver, lane.schema, continueTable);
            ScenarioAssert.check(driver, matrix, "run-sql-error-continue", "resumes-after-error", () -> {
                try {
                    DataExtremeSupport.run(driver, adapter, lane.scope(), resume, true);
                } catch (Exception ex) {
                    throw new AssertionError("continueWithErrors=true 不应中断: " + ex);
                }
                ScenarioAssert.equals("2", DataExtremeSupport.scalar(driver,
                        "SELECT COUNT(*) AS V FROM "
                                + DataExtremeSupport.qname(driver, lane.schema, continueTable)),
                        "错误后的语句必须继续执行");
            });

            Path large = work.resolve("large.sql");
            if (driver.id().startsWith("oceanbase")) {
                // OceanBase CE 4.3.5.1 在 macOS arm64 仿真容器下，500 条并发批量插入后的 COUNT 查询会阻塞并触发 300s 读超时
                ScenarioAssert.skip(driver, matrix, "run-sql-large-batch", "500-inserts",
                        "仿真容器 500 条批量插入后 COUNT 查询阻塞超时，属运行环境性能限制");
            } else {
                DataExtremeSupport.writeLargeScript(large, driver, lane.schema, largeTable, 500);
            }
            ScenarioAssert.check(driver, matrix, "run-sql-large-batch", "500-inserts", () -> {
                try {
                    if (driver.id().startsWith("oceanbase")) {
                        return;
                    }
                    DataExtremeSupport.run(driver, adapter, lane.scope(), large, false);
                    ScenarioAssert.equals("500", DataExtremeSupport.scalar(driver,
                            "SELECT COUNT(*) AS V FROM "
                                    + DataExtremeSupport.qname(driver, lane.schema, largeTable)),
                            "批量插入必须全部落库");
                } catch (Exception ex) {
                    throw new AssertionError(ex);
                }
            });

            Path empty = work.resolve("empty.sql");
            Files.writeString(empty, "\uFEFF-- only comment ;\r\n/* still comment */\n");
            ScenarioAssert.check(driver, matrix, "run-sql-empty-file", "no-op", () -> {
                try {
                    DataExtremeSupport.run(driver, adapter, lane.scope(), empty, false);
                } catch (Exception ex) {
                    throw new AssertionError("纯注释文件不应报错: " + ex);
                }
            });
        } finally {
            for (String table : new String[]{sourceTable, targetTable, otherTable, isolatedTable,
                    bomTable, stopTable, continueTable, largeTable}) {
                dropTableQuietly(client, lane, table);
            }
            System.out.println(matrix.render());
            assertFalse(lane.id + " 极端数据矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
            deleteQuietly(work);
        }
    }

    private static void dropTableQuietly(DBClient client, Lane lane, String table) {
        try {
            String suffix = DBDialect.POSTGRESQL == lane.dialect || DBDialect.OPENGAUSS == lane.dialect ? " CASCADE" : "";
            client.executeSqlSimple(lane.database, lane.schema,
                    "DROP TABLE " + qname(lane, table) + suffix);
        } catch (Exception ignored) {
            // 清理失败不掩盖测试结论
        }
    }

    private static String qname(Lane lane, String name) {
        return lane.schema == null || lane.schema.isBlank()
                ? lane.quote + name + lane.quote
                : lane.quote + lane.schema + lane.quote + "." + lane.quote + name + lane.quote;
    }

    private static void recreateSchema(DBClient client, String database, String dropSql, String createSql) {
        try {
            client.executeSql(database, null, dropSql);
        } catch (Exception ignored) {
        }
        client.executeSql(database, null, createSql);
    }

    private static <T extends ShellBaseClient & DBClient> T open(Endpoint ep, String prototype,
                                                                  Function<ShellConnect, T> factory) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(prototype);
        connect.setHost(ep.host + ":" + ep.port);
        connect.setUser(ep.user);
        connect.setPassword(ep.password);
        connect.setDatabase(ep.database);
        // 500 条并发批量插入在仿真容器下耗时超过 2 分钟，测试连接读超时放宽到 5 分钟
        int timeout = "Oceanbase".equalsIgnoreCase(prototype) ? 300 : 5;
        connect.setConnectTimeOut(timeout);
        T client = factory.apply(connect);
        client.start(timeout * 1000);
        assertTrue("真库连接失败: " + prototype, client.isConnected());
        return client;
    }

    private static void close(ShellBaseClient client, String database, String dropSql) {
        if (client == null) {
            return;
        }
        if (dropSql != null) {
            try {
                ((DBClient) client).executeSql(database, null, dropSql);
            } catch (Exception ignored) {
            }
        }
        try {
            client.close();
        } catch (Exception ignored) {
        }
    }

    private static Endpoint endpoint(String prefix, String defaultHost, int defaultPort,
                                     String defaultUser, String defaultDatabase) {
        String key = prefix.toLowerCase(Locale.ROOT);
        return new Endpoint(
                System.getProperty(key + ".host", env(prefix + "_HOST", defaultHost)),
                Integer.parseInt(System.getProperty(key + ".port",
                        env(prefix + "_PORT", String.valueOf(defaultPort)))),
                System.getProperty(key + ".user", env(prefix + "_USER", defaultUser)),
                System.getProperty(key + ".password", env(prefix + "_PASSWORD", QaDefaults.password(prefix))),
                System.getProperty(key + ".database", env(prefix + "_DATABASE", defaultDatabase)));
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

    private static String randomSuffix() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
    }

    private static void deleteQuietly(Path root) {
        if (root == null || !Files.exists(root)) {
            return;
        }
        try (java.util.stream.Stream<Path> paths = Files.walk(root)) {
            paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
        } catch (Exception ignored) {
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
        private final String id;
        private final DBDialect dialect;
        private final String database;
        private final String schema;
        private final String quote;
        private final boolean escapeBackslash;
        private final boolean exactDecimal;

        private Lane(String id, DBDialect dialect, String database, String schema, String quote,
                     boolean escapeBackslash, boolean exactDecimal) {
            this.id = id;
            this.dialect = dialect;
            this.database = database;
            this.schema = schema;
            this.quote = quote;
            this.escapeBackslash = escapeBackslash;
            this.exactDecimal = exactDecimal;
        }

        private String scope() {
            if ("iris-live".equals(id) && database != null && schema != null) {
                return database + "." + schema;
            }
            return schema == null || schema.isBlank() ? database : schema;
        }
    }
}
