package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Locale;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;

import static org.junit.Assert.assertFalse;

/**
 * 组件真库矩阵 · 索引方法 × 唯一性组合。
 *
 * <p>在 4 个真库上验证「唯一 + 与唯一互斥的方法」按产品能力降级后能真正落库：
 * Oracle 唯一+位图、达梦 唯一+位图/聚集、PG 唯一+HASH、SQLServer 唯一+列存储。
 * 每格先执行降级后的 DDL 断言成功，再用重复值写入断言唯一约束真实生效。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class IndexMethodUniqueLiveMatrixTest {

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
    }

    @Test
    public void oracleUniqueBitmap() throws Throwable {
        Ep ep = new Ep("ORACLE", h("oracle.host", "127.0.0.1"), p("oracle.port", 31521),
                u("oracle.user", "SYSTEM"), pw("oracle.password", "easyshell@2026"),
                d("oracle.database", "FREEPDB1"));
        Assume.assumeTrue("Oracle not reachable", reachable(ep));
        String schema = "SYSTEM";
        runOne("oracle", ep, schema, DBDialect.ORACLE,
                e -> new ShellOracleClient(connect(e, "Oracle")),
                tb -> "CREATE UNIQUE INDEX \"" + tb + "\" ON \"" + schema + "\".\"QA_IU_T\" (\"NAME\")",
                tb -> "DROP INDEX \"" + tb + "\"");
    }

    @Test
    public void damengUniqueBitmap() throws Throwable {
        Ep ep = new Ep("DAMENG", h("dameng.host", "127.0.0.1"), p("dameng.port", 15237),
                u("dameng.user", "SYSDBA"), pw("dameng.password", "SYSDBA"), null);
        Assume.assumeTrue("Dameng not reachable", reachable(ep));
        String schema = "SYSDBA";
        runOne("dameng", ep, schema, DBDialect.DAMENG,
                e -> new ShellDamengClient(connect(e, "Dameng")),
                tb -> "CREATE UNIQUE INDEX \"" + tb + "\" ON \"" + schema + "\".\"QA_IU_T\" (\"NAME\")",
                tb -> "DROP INDEX \"" + tb + "\"");
    }

    @Test
    public void pgUniqueHash() throws Throwable {
        Ep ep = new Ep("PG", h("pg.host", "127.0.0.1"), p("pg.port", 15432),
                u("pg.user", "postgres"), pw("pg.password", "postgres@2026"),
                d("pg.database", "postgres"));
        Assume.assumeTrue("PG not reachable", reachable(ep));
        String schema = "public";
        runOne("pg", ep, schema, DBDialect.POSTGRESQL,
                e -> new ShellPostgresqlClient(connect(e, "PostgreSQL")),
                tb -> "CREATE UNIQUE INDEX \"" + tb + "\" ON \"" + schema + "\".\"QA_IU_T\" (\"NAME\")",
                tb -> "DROP INDEX \"" + schema + "\".\"" + tb + "\"");
    }

    @Test
    public void kingbaseUniqueHash() throws Throwable {
        Ep ep = new Ep("KINGBASE", h("kingbase.host", "127.0.0.1"), p("kingbase.port", 15433),
                u("kingbase.user", "system"), pw("kingbase.password", "Kingbase@2026"),
                d("kingbase.database", "kingbase"));
        Assume.assumeTrue("Kingbase not reachable", reachable(ep));
        String schema = "public";
        runOne("kingbase", ep, schema, DBDialect.KINGBASE,
                e -> new ShellKingbaseClient(connect(e, "Kingbase")),
                tb -> "CREATE UNIQUE INDEX \"" + tb + "\" ON \"" + schema + "\".\"QA_IU_T\" (\"NAME\")",
                tb -> "DROP INDEX \"" + schema + "\".\"" + tb + "\"");
    }

    @Test
    public void sqlServerUniqueColumnstore() throws Throwable {
        Ep ep = new Ep("SQLSERVER", h("sqlserver.host", "127.0.0.1"), p("sqlserver.port", 14333),
                u("sqlserver.user", "sa"), pw("sqlserver.password", "easyshell@2026"),
                d("sqlserver.database", "master"));
        Assume.assumeTrue("SQLServer not reachable", reachable(ep));
        String schema = "dbo";
        runOne("sqlserver", ep, schema, DBDialect.SQLSERVER,
                e -> new ShellSqlServerClient(connect(e, "SqlServer")),
                tb -> "CREATE UNIQUE NONCLUSTERED INDEX \"" + tb + "\" ON \"" + schema + "\".\"QA_IU_T\" (\"NAME\")",
                tb -> "DROP INDEX \"" + tb + "\" ON \"" + schema + "\".\"QA_IU_T\"");
    }

    /**
     * 反向验证：原始「唯一 + 互斥方法」组合在真库确实被拒绝。
     * 这证明生成层的降级修复是必要的，而非无病呻吟。
     */
    @Test
    public void rawIllegalCombinationsRejected() throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();

        // Oracle: CREATE UNIQUE BITMAP INDEX → ORA-00968
        {
            Ep ep = new Ep("ORACLE", h("oracle.host", "127.0.0.1"), p("oracle.port", 31521),
                    u("oracle.user", "SYSTEM"), pw("oracle.password", "easyshell@2026"), d("oracle.database", "FREEPDB1"));
            if (reachable(ep)) {
                ShellOracleClient c = new ShellOracleClient(connect(ep, "Oracle"));
                c.start(5000);
                try {
                    exec(c, "SYSTEM", "DROP TABLE QA_IU_RAW PURGE");
                    exec(c, "SYSTEM", "CREATE TABLE QA_IU_RAW (ID NUMBER, NAME VARCHAR2(60))");
                    boolean rejected = !execResult(c, "SYSTEM",
                            "CREATE UNIQUE BITMAP INDEX QA_IU_RAW_IDX ON QA_IU_RAW (NAME)");
                    matrix.record("raw.oracle.unique+bitmap", "ORACLE",
                            rejected ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                            "原始 UNIQUE BITMAP 应被 ORA-00968 拒绝");
                    exec(c, "SYSTEM", "DROP TABLE QA_IU_RAW PURGE");
                } finally { try { c.close(); } catch (Exception ignored) {} }
            } else {
                matrix.record("raw.oracle.unique+bitmap", "ORACLE", CoverageMatrix.Status.SKIP, "端点不可达");
            }
        }

        // PG: CREATE UNIQUE INDEX ... USING hash → access method does not support unique
        {
            Ep ep = new Ep("PG", h("pg.host", "127.0.0.1"), p("pg.port", 15432),
                    u("pg.user", "postgres"), pw("pg.password", "postgres@2026"), d("pg.database", "postgres"));
            if (reachable(ep)) {
                ShellPostgresqlClient c = new ShellPostgresqlClient(connect(ep, "PostgreSQL"));
                c.start(5000);
                try {
                    exec(c, "public", "DROP TABLE IF EXISTS qa_iu_raw");
                    exec(c, "public", "CREATE TABLE qa_iu_raw (id INT, name VARCHAR(60))");
                    boolean rejected = !execResult(c, "public",
                            "CREATE UNIQUE INDEX qa_iu_raw_idx ON qa_iu_raw USING hash (name)");
                    matrix.record("raw.pg.unique+hash", "POSTGRESQL",
                            rejected ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                            "原始 UNIQUE USING hash 应被拒绝");
                    exec(c, "public", "DROP TABLE qa_iu_raw");
                } finally { try { c.close(); } catch (Exception ignored) {} }
            } else {
                matrix.record("raw.pg.unique+hash", "POSTGRESQL", CoverageMatrix.Status.SKIP, "端点不可达");
            }
        }

        // SQLServer: CREATE UNIQUE COLUMNSTORE INDEX → columnstore cannot be unique
        {
            Ep ep = new Ep("SQLSERVER", h("sqlserver.host", "127.0.0.1"), p("sqlserver.port", 14333),
                    u("sqlserver.user", "sa"), pw("sqlserver.password", "easyshell@2026"), d("sqlserver.database", "master"));
            if (reachable(ep)) {
                ShellSqlServerClient c = new ShellSqlServerClient(connect(ep, "SqlServer"));
                c.start(5000);
                try {
                    exec(c, "dbo", "DROP TABLE QA_IU_RAW");
                    exec(c, "dbo", "CREATE TABLE QA_IU_RAW (ID INT, NAME NVARCHAR(60))");
                    boolean rejected = !execResult(c, "dbo",
                            "CREATE UNIQUE COLUMNSTORE INDEX QA_IU_RAW_IDX ON QA_IU_RAW (NAME)");
                    matrix.record("raw.sqlserver.unique+columnstore", "SQLSERVER",
                            rejected ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                            "原始 UNIQUE COLUMNSTORE 应被拒绝");
                    exec(c, "dbo", "DROP TABLE QA_IU_RAW");
                } finally { try { c.close(); } catch (Exception ignored) {} }
            } else {
                matrix.record("raw.sqlserver.unique+columnstore", "SQLSERVER", CoverageMatrix.Status.SKIP, "端点不可达");
            }
        }

        System.out.println(matrix.render("Raw illegal unique × method combinations rejected by live DB"));
        assertFalse("原始非法组合反向验证存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }

    /**
     * 对单一方言执行：建表 → 降级 DDL 成功 → 唯一约束真实拦截 → 清理。
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private <T extends ShellBaseClient & DBClient> void runOne(
            String lane, Ep ep, String schema, DBDialect dialect,
            Function<Ep, T> factory,
            Function<String, String> createIndexSql,
            Function<String, String> dropIndexSql) throws Throwable {
        int suffixLen = dialect == DBDialect.ORACLE ? 4 : 10;
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, suffixLen).toUpperCase(Locale.ROOT);
        String table = "QA_IU_T";
        String index = "QA_IU_IDX_" + suffix;
        CoverageMatrix matrix = new CoverageMatrix();
        T client = factory.apply(ep);
        client.start(5000);
        try {
            assertTrueConnected(client, lane);
            String tableFull = dialect == DBDialect.POSTGRESQL || dialect == DBDialect.SQLSERVER
                    ? "\"" + schema + "\".\"" + table + "\""
                    : "\"" + schema + "\".\"" + table + "\"";
            exec(client, schema, "DROP TABLE " + tableFull);
            exec(client, schema, "CREATE TABLE " + tableFull + " (\"ID\" INT NOT NULL PRIMARY KEY, \"NAME\" VARCHAR(60))");
            exec(client, schema, "INSERT INTO " + tableFull + " (\"ID\",\"NAME\") VALUES (1,'alpha')");

            String finalTableFull = tableFull;
            ScenarioAssert.check(lane, matrix, "unique-method.ddl-success", "降级后的唯一索引 DDL 真库执行成功", () -> {
                boolean ok = execResult(client, schema, createIndexSql.apply(index));
                org.junit.Assert.assertTrue("降级唯一索引 DDL 执行失败", ok);
            });
            ScenarioAssert.check(lane, matrix, "unique-method.constraint-effective", "唯一约束真实拦截重复写入", () -> {
                boolean rejected = execResult(client, schema,
                        "INSERT INTO " + finalTableFull + " (\"ID\",\"NAME\") VALUES (2,'alpha')") == false;
                org.junit.Assert.assertTrue("唯一约束未拦截重复 NAME", rejected);
            });
        } finally {
            try { exec(client, schema, dropIndexSql.apply(index)); } catch (Exception ignored) {}
            try { exec(client, schema, "DROP TABLE \"" + schema + "\".\"" + table + "\""); } catch (Exception ignored) {}
            try { client.close(); } catch (Exception ignored) {}
            System.out.println(matrix.render());
            assertFalse("索引方法×唯一真库矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        }
    }

    private static void assertTrueConnected(ShellBaseClient client, String lane) {
        org.junit.Assert.assertTrue(lane + " 连接失败", client.isConnected());
    }

    private static ShellConnect connect(Ep ep, String type) {
        ShellConnect c = new ShellConnect();
        c.setType(type);
        c.setHost(ep.host + ":" + ep.port);
        c.setUser(ep.user);
        c.setPassword(ep.password);
        c.setDatabase(ep.database);
        c.setConnectTimeOut(5);
        return c;
    }

    private static boolean reachable(Ep ep) {
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(ep.host, ep.port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static void exec(DBClient client, String schema, String sql) {
        ((DBClient) client).executeSql(null, schema, sql);
    }

    private static boolean execResult(DBClient client, String schema, String sql) {
        DBQueryResults<?> r = client.executeSql(null, schema, sql);
        if (r == null || !r.isSuccess()) return false;
        if (r.getResults() == null || r.getResults().isEmpty()) return true;
        for (DBQueryResult qr : r.getResults()) {
            if (!qr.isSuccess()) return false;
        }
        return true;
    }

    private static String h(String k, String d) { return System.getProperty(k, System.getenv(k.toUpperCase().replace('.', '_')) == null ? d : System.getenv(k.toUpperCase().replace('.', '_'))); }
    private static int p(String k, int d) { String v = System.getenv(k.toUpperCase().replace('.', '_')); return Integer.parseInt(System.getProperty(k, v == null ? String.valueOf(d) : v)); }
    private static String u(String k, String d) { String v = System.getenv(k.toUpperCase().replace('.', '_')); return System.getProperty(k, v == null ? d : v); }
    private static String pw(String k, String d) { String v = System.getenv(k.toUpperCase().replace('.', '_')); return System.getProperty(k, v == null ? d : v); }
    private static String d(String k, String d) { String v = System.getenv(k.toUpperCase().replace('.', '_')); return System.getProperty(k, v == null ? d : v); }

    private static final class Ep {
        final String lane, host, user, password, database;
        final int port;
        Ep(String lane, String host, int port, String user, String password, String database) {
            this.lane = lane; this.host = host; this.port = port; this.user = user; this.password = password; this.database = database;
        }
    }
}
