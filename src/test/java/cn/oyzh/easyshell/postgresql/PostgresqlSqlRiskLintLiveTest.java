package cn.oyzh.easyshell.postgresql;

import cn.oyzh.easyshell.db.ShellDBModelUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.postgresql.generator.table.PostgresqlTableAlertSqlGenerator;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.object.PostgresqlIndex;
import cn.oyzh.easyshell.postgresql.object.PostgresqlSchema;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTable;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.scenario.SqlRiskScanner;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.trigger.DBTriggers;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;

/**
 * PostgreSQL 真库 SQL 风险 lint lane。
 *
 * <p>把合成 SQL 自检升级到真实 PG：验证普通 CREATE INDEX 会被 PG101 标记且可执行，
 * CONCURRENTLY 不被标记且可执行；表设计页生成的预览 SQL 能被同一规则识别；
 * 并发唯一索引失败后能识别并清理 invalid index。所有对象落在独立 schema，结束时删除。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class PostgresqlSqlRiskLintLiveTest {

    private static final String HOST = property("pg.host", "PG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("pg.port", "PG_PORT", "15432"));
    private static final String USER = property("pg.user", "PG_USER", "postgres");
    private static final String PASSWORD = property("pg.password", "PG_PASSWORD", "postgres@2026");
    private static final String DATABASE = property("pg.database", "PG_DATABASE", "postgres");

    private static final String SCHEMA = "easyshell_pg_lint_live";
    private static final String TABLE = "lint_table";
    private static final String IDX_PLAIN = "idx_lint_plain";
    private static final String IDX_CONCURRENT = "idx_lint_concurrent";
    private static final String IDX_GENERATED = "idx_lint_generated";
    private static final String IDX_BAD = "idx_lint_unique_fail";

    private static ShellPostgresqlClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(HOST, PORT));
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        ShellPostgresqlColumnUtil.init();
        client = openClient();
        PostgresqlSchema schema = new PostgresqlSchema();
        schema.setDbName(DATABASE);
        schema.setName(SCHEMA);
        if (client.existSchema(DATABASE, SCHEMA)) {
            client.dropSchema(DATABASE, SCHEMA);
        }
        client.createSchema(schema);
        execute("CREATE TABLE " + qualified() + " ("
                + "id INTEGER PRIMARY KEY, "
                + "code VARCHAR(40), "
                + "payload VARCHAR(60))");
        execute("INSERT INTO " + qualified() + " (id,code,payload) VALUES (1,'A','dup')");
        execute("INSERT INTO " + qualified() + " (id,code,payload) VALUES (2,'B','dup')");
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null && client.existSchema(DATABASE, SCHEMA)) {
                client.dropSchema(DATABASE, SCHEMA);
            }
        } catch (Exception ignored) {
            // 清理失败不掩盖测试结论。
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    /**
     * 普通建索引被 lint 标记；CONCURRENTLY 不被标记；两条路径都能在真库执行。
     */
    @Test
    public void lintMatchesRealPostgresIndexStrategies() {
        String plain = "CREATE INDEX " + IDX_PLAIN + " ON " + qualified() + " (code);";
        String concurrent = "CREATE INDEX CONCURRENTLY " + IDX_CONCURRENT
                + " ON " + qualified() + " (code);";
        assertTrue("普通建索引应命中 PG101",
                SqlRiskScanner.hasCode(SqlRiskScanner.scan(plain, true), "PG101"));
        assertFalse("CONCURRENTLY 不应命中 PG101",
                SqlRiskScanner.hasCode(SqlRiskScanner.scan(concurrent, true), "PG101"));
        assertFalse("非 PG 模式不应启用 PG101",
                SqlRiskScanner.hasCode(SqlRiskScanner.scan(plain, false), "PG101"));

        execute(plain);
        execute(concurrent);
        assertEquals(1L, countIndex(IDX_PLAIN));
        assertEquals(1L, countIndex(IDX_CONCURRENT));
    }

    /**
     * 表设计页生成的预览 SQL 同样应命中 PG101，且经 alertTable 能真正落库。
     */
    @Test
    public void generatedDesignPreviewIsLintedAndExecutable() {
        PostgresqlTable target = new PostgresqlTable();
        target.setDbName(DATABASE);
        target.setSchema(SCHEMA);
        target.setName(TABLE);
        target.setOriginalName(TABLE);

        DBColumns<PostgresqlColumn> columns = new DBColumns<>();
        for (PostgresqlColumn column : client.selectColumns(
                new DBColumnSelectParam(DATABASE, SCHEMA, TABLE))) {
            columns.add(ShellDBModelUtil.copyOf(column));
        }

        PostgresqlIndex generated = new PostgresqlIndex();
        generated.setName(IDX_GENERATED);
        generated.setDbName(DATABASE);
        generated.setSchema(SCHEMA);
        generated.setTableName(TABLE);
        generated.addColumn("code");
        generated.setCreated(true);

        List<DBIndex> indexes = new ArrayList<>(client.selectIndexes(
                client.indexesParam(DATABASE, SCHEMA, null)));
        indexes.add(generated);

        DBTableAlertParam<PostgresqlTable> param = new DBTableAlertParam<>(target);
        param.setTable(target);
        param.setColumns(columns);
        param.setIndexes(DBIndexs.of(indexes));
        param.setChecks(DBChecks.of(new ArrayList<>(client.selectChecks(
                new DBCheckSelectParam(DATABASE, SCHEMA, TABLE)))));
        param.setForeignKeys(DBForeignKeys.of(new ArrayList<>(client.selectForeignKeys(
                new DBForeignKeySelectParam(DATABASE, SCHEMA, TABLE)))));
        param.setTriggers(DBTriggers.of(new ArrayList<>(client.selectTriggers(
                DBTriggerSelectParam.of(DATABASE, SCHEMA, TABLE)))));

        String preview = DBTableAlertSqlGenerator.generateSqlSingle(param, PostgresqlTableAlertSqlGenerator.class);
        assertTrue("表设计预览缺少 CREATE INDEX: " + preview,
                preview != null && preview.toUpperCase().contains("CREATE INDEX"));
        assertTrue("表设计预览未命中 PG101: " + preview,
                SqlRiskScanner.hasCode(SqlRiskScanner.scan(preview, true), "PG101"));

        client.alertTable(param);
        assertEquals(1L, countIndex(IDX_GENERATED));
    }

    /**
     * 并发唯一索引因重复数据失败后，能识别 invalid index 并用 DROP CONCURRENTLY 清理。
     */
    @Test
    public void invalidConcurrentIndexCanBeDetectedAndCleaned() {
        String create = "CREATE UNIQUE INDEX CONCURRENTLY " + IDX_BAD
                + " ON " + qualified() + " (payload);";
        assertRejected(create);
        assertTrue("重复数据应留下 invalid index", countInvalidIndexes() >= 1);

        execute("DROP INDEX CONCURRENTLY IF EXISTS " + qualifiedIndex(IDX_BAD));
        assertEquals(0L, countInvalidIndexes());
        assertEquals(2L, count("SELECT COUNT(*) AS value FROM " + qualified()));
    }

    private static String qualified() {
        return SCHEMA + "." + TABLE;
    }

    private static String qualifiedIndex(String name) {
        return SCHEMA + "." + name;
    }

    private static void execute(String sql) {
        client.executeSqlSimple(DATABASE, SCHEMA, sql);
    }

    private static Object scalar(String sql) {
        var results = client.executeSql(DATABASE, SCHEMA, sql);
        assertTrue(String.valueOf(results == null ? null : results.getErrMsg()),
                results != null && results.isSuccess());
        return results.getResults().getFirst().getRecords().getFirst().getValue("value");
    }

    private static long count(String sql) {
        Object value = scalar(sql);
        return value instanceof Number number ? number.longValue() : Long.parseLong(String.valueOf(value));
    }

    private static long countIndex(String name) {
        return count("SELECT COUNT(*) AS value FROM pg_indexes WHERE schemaname='" + SCHEMA
                + "' AND indexname='" + name + "'");
    }

    private static long countInvalidIndexes() {
        return count("SELECT COUNT(*) AS value FROM pg_index i "
                + "JOIN pg_class c ON c.oid=i.indexrelid "
                + "JOIN pg_namespace n ON n.oid=c.relnamespace "
                + "WHERE n.nspname='" + SCHEMA + "' AND NOT i.indisvalid");
    }

    private static void assertRejected(String sql) {
        try {
            var results = client.executeSql(DATABASE, SCHEMA, sql);
            boolean failed = results == null || results.getResults().stream()
                    .anyMatch(result -> !result.isSuccess());
            if (!failed) {
                fail("期望 SQL 被拒绝但执行成功: " + sql);
            }
        } catch (AssertionError ex) {
            throw ex;
        } catch (Exception ex) {
            // PG 抛出的异常即预期失败。
        }
    }

    private static ShellPostgresqlClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.POSTGRESQL);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(DATABASE);
        connect.setConnectTimeOut(5);
        ShellPostgresqlClient shellClient = new ShellPostgresqlClient(connect);
        shellClient.start(5000);
        assertTrue(shellClient.isConnected());
        return shellClient;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property, System.getenv().getOrDefault(environment, defaultValue));
    }
}
