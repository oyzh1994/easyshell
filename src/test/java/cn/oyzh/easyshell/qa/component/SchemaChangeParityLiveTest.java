package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.fx.db.DBDialect;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Locale;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 结构变更数据保全 · PostgreSQL 真库 lane。
 *
 * <p>把本地 H2/SQLite 的「旧形状进、新形状出」案例放到真库复核：不规整行在改列后
 * 逐行保全、CHECK 与依赖视图在 ALTER 后仍生效、重复 DDL 被显式拒绝且不破坏已有对象。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class SchemaChangeParityLiveTest {

    private static final String SCHEMA = "easyshell_component_parity_live";

    private final CoverageMatrix matrix = new CoverageMatrix();

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
    }

    @Test
    public void postgresqlParityScenarios() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        ShellPostgresqlClient client = null;
        try {
            client = open(ep);
            try {
                client.executeSql(ep.database, null, "DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
            } catch (Exception ignored) {
                // 首次执行时 schema 不存在
            }
            client.executeSql(ep.database, null, "CREATE SCHEMA " + SCHEMA);
            DbDriver driver = new SimpleLiveDbDriver("pg-live", DBDialect.POSTGRESQL, client,
                    ep.database, SCHEMA, "\"");
            try {
                awkwardRowsPreserved(driver);
                checkAndDependentViewAfterAlter(driver);
                idempotentReapply(driver);
            } finally {
                System.out.println(matrix.render());
                assertFalse("PG 数据保全矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
            }
        } finally {
            if (client != null) {
                try {
                    client.executeSql(ep.database, null, "DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
                } catch (Exception ignored) {
                    // 清理失败不掩盖测试结论
                }
                client.close();
            }
        }
    }

    private void awkwardRowsPreserved(DbDriver driver) {
        String table = SCHEMA + ".QA_PARITY_ROWS";
        String longName = "x".repeat(55);
        try {
            driver.execute("CREATE TABLE " + q(table)
                    + " (\"id\" INTEGER NOT NULL PRIMARY KEY, \"full_name\" VARCHAR(60), \"age\" INTEGER)");
            driver.execute("INSERT INTO " + q(table)
                    + " (\"id\",\"full_name\",\"age\") VALUES (1,'Ada Lovelace',30),(2,'Plato',NULL),(3,NULL,200),(4,'"
                    + longName + "',1)");
            ScenarioAssert.check(driver, matrix, "parity-awkward-rows", "alter-execute", () -> {
                driver.execute("ALTER TABLE " + q(table) + " ALTER COLUMN \"full_name\" TYPE VARCHAR(120)");
                // Kingbase SQL Server 兼容模式不支持 ADD COLUMN 关键字
                String addColumn = driver.dialect() == DBDialect.KINGBASE ? " ADD " : " ADD COLUMN ";
                driver.execute("ALTER TABLE " + q(table) + addColumn + "\"first_name\" VARCHAR(40)");
            });
            ScenarioAssert.check(driver, matrix, "parity-awkward-rows", "rows-preserved", () -> {
                ScenarioAssert.equals("Ada Lovelace", scalar(driver, table, 1, "full_name"), "多段姓名丢失");
                ScenarioAssert.equals("Plato", scalar(driver, table, 2, "full_name"), "单词姓名丢失");
                ScenarioAssert.equals(null, scalar(driver, table, 3, "full_name"), "NULL 被改写");
                ScenarioAssert.equals(longName, scalar(driver, table, 4, "full_name"), "超长值被截断");
                for (int rowId = 1; rowId <= 4; rowId++) {
                    ScenarioAssert.equals(null, scalar(driver, table, rowId, "first_name"), "新列异常回填");
                }
                ScenarioAssert.equals(4L, ScenarioAssert.queryLong(driver,
                        "SELECT COUNT(*) AS \"value\" FROM " + q(table)), "行数变化");
            });
        } finally {
            try {
                driver.execute("DROP TABLE IF EXISTS " + q(table));
            } catch (Exception ignored) {
                // 清理失败不掩盖测试结论
            }
        }
    }

    private void checkAndDependentViewAfterAlter(DbDriver driver) {
        String table = SCHEMA + ".QA_PARITY_VIEW";
        String view = SCHEMA + ".QA_PARITY_VIEW_V";
        try {
            ScenarioAssert.check(driver, matrix, "parity-dependent-objects", "baseline", () -> {
                driver.execute("CREATE TABLE " + q(table)
                        + " (\"id\" INTEGER NOT NULL PRIMARY KEY, \"age\" INTEGER,"
                        + " CONSTRAINT ck_parity_positive CHECK (\"age\" >= 0), CHECK (\"age\" < 100))");
                driver.execute("INSERT INTO " + q(table) + " (\"id\",\"age\") VALUES (1,20)");
                driver.execute("CREATE VIEW " + q(view) + " AS SELECT \"id\", \"age\" AS \"value\" FROM " + q(table));
            });
            ScenarioAssert.check(driver, matrix, "parity-dependent-objects", "alter-with-dependent-view", () -> {
                String addColumn = driver.dialect() == DBDialect.KINGBASE ? " ADD " : " ADD COLUMN ";
                driver.execute("ALTER TABLE " + q(table) + addColumn + "\"note\" VARCHAR(20)");
            });
            ScenarioAssert.check(driver, matrix, "parity-dependent-objects", "view-still-queryable", () -> {
                ScenarioAssert.equals(20L, ScenarioAssert.queryLong(driver,
                        "SELECT \"value\" AS \"value\" FROM " + q(view) + " WHERE \"id\"=1"), "视图数据变化");
            });
            ScenarioAssert.check(driver, matrix, "parity-dependent-objects", "checks-still-enforce", () -> {
                ScenarioAssert.assertAccepted(driver,
                        "INSERT INTO " + q(table) + " (\"id\",\"age\") VALUES (2,30)");
                ScenarioAssert.isTrue(rejected(driver,
                        "INSERT INTO " + q(table) + " (\"id\",\"age\") VALUES (3,-1)"),
                        "命名 CHECK 未拒绝非法值");
                ScenarioAssert.isTrue(rejected(driver,
                        "INSERT INTO " + q(table) + " (\"id\",\"age\") VALUES (4,1000)"),
                        "匿名 CHECK 未拒绝非法值");
            });
        } finally {
            try {
                driver.execute("DROP VIEW IF EXISTS " + q(view));
                driver.execute("DROP TABLE IF EXISTS " + q(table));
            } catch (Exception ignored) {
                // 清理失败不掩盖测试结论
            }
        }
    }

    private void idempotentReapply(DbDriver driver) {
        String table = SCHEMA + ".QA_PARITY_IDEMP";
        String index = "QA_PARITY_IDEMP_IDX";
        try {
            ScenarioAssert.check(driver, matrix, "parity-idempotent", "baseline", () -> {
                driver.execute("CREATE TABLE " + q(table)
                        + " (\"id\" INTEGER NOT NULL PRIMARY KEY, \"code\" VARCHAR(20))");
                driver.execute("CREATE UNIQUE INDEX \"" + index + "\" ON " + q(table) + "(\"code\")");
                driver.execute("INSERT INTO " + q(table) + " (\"id\",\"code\") VALUES (1,'A')");
            });
            ScenarioAssert.check(driver, matrix, "parity-idempotent", "duplicate-ddl-rejected", () ->
                    ScenarioAssert.isTrue(rejected(driver,
                            "CREATE UNIQUE INDEX \"" + index + "\" ON " + q(table) + "(\"code\")"),
                            "重复 CREATE INDEX 未被拒绝"));
            ScenarioAssert.check(driver, matrix, "parity-idempotent", "original-index-enforces", () -> {
                ScenarioAssert.isTrue(rejected(driver,
                        "INSERT INTO " + q(table) + " (\"id\",\"code\") VALUES (2,'A')"),
                        "唯一索引未拒绝重复值");
                ScenarioAssert.equals(1L, ScenarioAssert.queryLong(driver,
                        "SELECT COUNT(*) AS \"value\" FROM " + q(table)), "重复 DDL 破坏数据");
            });
        } finally {
            try {
                driver.execute("DROP TABLE IF EXISTS " + q(table));
            } catch (Exception ignored) {
                // 清理失败不掩盖测试结论
            }
        }
    }

    /**
     * executeSql 的错误可能只体现在 result.msg 上，isSuccess 仍为 true，
     * 因此和组件真库 lane 一样同时检查 results、errMsg、result 与 records。
     */
    private static boolean rejected(DbDriver driver, String sql) {
        try {
            var results = driver.executeResult(sql);
            if (results == null || !results.isSuccess()) {
                return true;
            }
            if (results.getErrMsg() != null && !results.getErrMsg().trim().isEmpty()) {
                return true;
            }
            if (results.getResults() == null || results.getResults().isEmpty()) {
                return true;
            }
            for (var result : results.getResults()) {
                if (!result.isSuccess()
                        || result.getMsg() != null && !result.getMsg().trim().isEmpty()
                        || result.getRecords() == null
                        || result.getRecords().isEmpty()) {
                    return true;
                }
            }
            return false;
        } catch (Exception ex) {
            return true;
        }
    }

    private static String scalar(DbDriver driver, String table, int id, String column) {
        return ScenarioAssert.queryString(driver,
                "SELECT \"" + column + "\" AS \"value\" FROM " + q(table) + " WHERE \"id\"=" + id);
    }

    private static String q(String name) {
        if (name.contains(".")) {
            String[] parts = name.split("\\.", 2);
            return "\"" + parts[0] + "\".\"" + parts[1] + "\"";
        }
        return "\"" + name + "\"";
    }

    @Test
    public void kingbaseParityScenarios() throws Throwable {
        Endpoint ep = endpoint("KINGBASE", "127.0.0.1", 15433, "system", "kingbase");
        Assume.assumeTrue("Kingbase endpoint is not reachable", isReachable(ep.host, ep.port));
        ShellKingbaseClient client = null;
        try {
            client = openKingbase(ep);
            try {
                client.executeSql(ep.database, null, "DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
            } catch (Exception ignored) {
                // 首次执行时 schema 不存在
            }
            client.executeSql(ep.database, null, "CREATE SCHEMA " + SCHEMA);
            DbDriver driver = new SimpleLiveDbDriver("kingbase-live", DBDialect.KINGBASE, client,
                    ep.database, SCHEMA, "\"");
            try {
                awkwardRowsPreserved(driver);
                checkAndDependentViewAfterAlter(driver);
                idempotentReapply(driver);
            } finally {
                System.out.println(matrix.render());
                assertFalse("Kingbase 数据保全矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
            }
        } finally {
            if (client != null) {
                try {
                    client.executeSql(ep.database, null, "DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
                } catch (Exception ignored) {
                    // 清理失败不掩盖测试结论
                }
                client.close();
            }
        }
    }

    private static ShellKingbaseClient openKingbase(Endpoint ep) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.KINGBASE);
        connect.setHost(ep.host + ":" + ep.port);
        connect.setUser(ep.user);
        connect.setPassword(ep.password);
        connect.setDatabase(ep.database);
        connect.setConnectTimeOut(5);
        ShellKingbaseClient client = new ShellKingbaseClient(connect);
        client.start(5000);
        assertTrue("Kingbase 真库连接失败", client.isConnected());
        return client;
    }

    private static ShellPostgresqlClient open(Endpoint ep) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.POSTGRESQL);
        connect.setHost(ep.host + ":" + ep.port);
        connect.setUser(ep.user);
        connect.setPassword(ep.password);
        connect.setDatabase(ep.database);
        connect.setConnectTimeOut(5);
        ShellPostgresqlClient client = new ShellPostgresqlClient(connect);
        client.start(5000);
        assertTrue("PostgreSQL 真库连接失败", client.isConnected());
        return client;
    }

    private static Endpoint endpoint(String prefix, String host, int port, String user, String database) {
        return new Endpoint(
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".host", env(prefix + "_HOST", host)),
                Integer.parseInt(System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".port",
                        env(prefix + "_PORT", String.valueOf(port)))),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".user", env(prefix + "_USER", user)),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".password", env(prefix + "_PASSWORD", QaDefaults.password(prefix))),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".database", env(prefix + "_DATABASE", database)));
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
}
