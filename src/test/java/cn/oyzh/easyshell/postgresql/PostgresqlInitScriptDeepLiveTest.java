package cn.oyzh.easyshell.postgresql;

import cn.oyzh.easyshell.db.ShellDBModelUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.postgresql.object.PostgresqlCheck;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.object.PostgresqlSchema;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTable;
import cn.oyzh.easyshell.qa.SqlScriptSupport;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 使用项目 docker/postgresql/init.sql 初始化真实库后，按表设计页保存路径深度改表。
 *
 * <p>覆盖：从 init 脚本创建 schema/复杂类型表/自引用外键/检查/索引，
 * 再一次保存同时改字段长度、新增字段、替换检查约束，并验证样例数据保留。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class PostgresqlInitScriptDeepLiveTest {

    private static final String HOST = property("pg.host", "PG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("pg.port", "PG_PORT", "15432"));
    private static final String USER = property("pg.user", "PG_USER", "postgres");
    private static final String PASSWORD = property("pg.password", "PG_PASSWORD", "postgres@2026");
    private static final String DATABASE = property("pg.database", "PG_DATABASE", "postgres");
    private static final String SCHEMA = "easyshell_pg_init_deep";
    private static final String TABLE = "object_test";

    private static ShellPostgresqlClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(HOST, PORT));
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

        Path script = Path.of("docker", "postgresql", "init.sql");
        assertTrue("缺少 PG init 脚本: " + script, Files.exists(script));
        String sql = Files.readString(script).replace("demo.", SCHEMA + ".")
                .replace("CREATE SCHEMA IF NOT EXISTS demo;", "CREATE SCHEMA IF NOT EXISTS " + SCHEMA + ";");
        List<String> statements = SqlScriptSupport.statements(sql);
        assertTrue("init 脚本语句过少: " + statements.size(), statements.size() > 30);
        for (String statement : statements) {
            client.executeSqlSimple(DATABASE, SCHEMA, statement);
        }
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null && client.existSchema(DATABASE, SCHEMA)) {
                client.dropSchema(DATABASE, SCHEMA);
            }
        } catch (Exception ignored) {
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    @Test
    public void alterTableInitializedByScript() {
        assertEquals(4L, count("SELECT COUNT(*) AS value FROM " + SCHEMA + "." + TABLE));
        assertEquals(3L, count("SELECT COUNT(*) AS value FROM " + SCHEMA + ".complex_types"));

        PostgresqlTable target = new PostgresqlTable();
        target.setDbName(DATABASE);
        target.setSchema(SCHEMA);
        target.setName(TABLE);
        target.setOriginalName(TABLE);

        DBColumns<PostgresqlColumn> columns = new DBColumns<>();
        for (PostgresqlColumn column : client.selectColumns(new DBColumnSelectParam(DATABASE, SCHEMA, TABLE))) {
            PostgresqlColumn copy = ShellDBModelUtil.copyOf(column);
            columns.add(copy);
        }
        PostgresqlColumn note = new PostgresqlColumn("note");
        note.setDbName(DATABASE);
        note.setSchema(SCHEMA);
        note.setTableName(TABLE);
        note.setType("VARCHAR");
        note.setSize(50);
        note.setDefaultValue("'init'");
        note.setCreated(true);
        columns.add(note);

        DBChecks<PostgresqlCheck> checks = new DBChecks<>();
        for (PostgresqlCheck check : client.selectChecks(new DBCheckSelectParam(DATABASE, SCHEMA, TABLE))) {
            PostgresqlCheck copy = ShellDBModelUtil.copyOf(check);
            copy.setDeleted(true);
            checks.add(copy);
        }
        PostgresqlCheck newCheck = new PostgresqlCheck("ck_init_amount_floor");
        newCheck.setDbName(DATABASE);
        newCheck.setSchema(SCHEMA);
        newCheck.setTableName(TABLE);
        newCheck.setClause("amount >= -100");
        newCheck.setCreated(true);
        checks.add(newCheck);

        DBTableAlertParam<PostgresqlTable> param = new DBTableAlertParam<>(target);
        param.setTable(target);
        param.setColumns(columns);
        param.setChecks(checks);
        param.setForeignKeys(DBForeignKeys.of(client.selectForeignKeys(
                new DBForeignKeySelectParam(DATABASE, SCHEMA, TABLE))));
        param.setIndexes(DBIndexs.of(client.selectIndexes(
                new DBIndexSelectParam(DATABASE, SCHEMA, null))));
        param.setExistAutoIncrement(true);
        client.alertTable(param);

        assertNotNull(ScenarioAssertLike.column("note",
                client.selectColumns(new DBColumnSelectParam(DATABASE, SCHEMA, TABLE))));
        assertNotNull(ScenarioAssertLike.column("name",
                client.selectColumns(new DBColumnSelectParam(DATABASE, SCHEMA, TABLE))));
        assertTrue(client.selectChecks(new DBCheckSelectParam(DATABASE, SCHEMA, TABLE)).stream()
                .anyMatch(item -> "ck_init_amount_floor".equalsIgnoreCase(item.getName())));
        assertTrue(client.selectForeignKeys(
                new DBForeignKeySelectParam(DATABASE, SCHEMA, TABLE)).size() >= 2);

        assertTrue("init 数据丢失", "root one".equals(scalar(
                "SELECT name AS value FROM " + SCHEMA + "." + TABLE + " WHERE code='ROOT-1'")));
        assertAccepted("INSERT INTO " + SCHEMA + "." + TABLE
                + " (code,name,note,amount) VALUES ('NEW-1','new','given',10)");
        assertAccepted("INSERT INTO " + SCHEMA + "." + TABLE
                + " (code,name,amount) VALUES ('NEW-2','new2',10)");
        assertEquals("given", scalar("SELECT note AS value FROM " + SCHEMA + "." + TABLE + " WHERE code='NEW-1'"));
        assertEquals("init", scalar("SELECT note AS value FROM " + SCHEMA + "." + TABLE + " WHERE code='NEW-2'"));
        assertRejected("INSERT INTO " + SCHEMA + "." + TABLE
                + " (code,name,amount) VALUES ('BAD-1','bad',-200)");
    }

    private static Object scalar(String sql) {
        var results = client.executeSql(DATABASE, SCHEMA, sql);
        assertTrue(String.valueOf(results.getErrMsg()), results.isSuccess());
        return results.getResults().getFirst().getRecords().getFirst().getValue("value");
    }

    private static long count(String sql) {
        Object value = scalar(sql);
        return value instanceof Number number ? number.longValue() : Long.parseLong(String.valueOf(value));
    }

    private static void assertAccepted(String sql) {
        var results = client.executeSql(DATABASE, SCHEMA, sql);
        assertNotNull(results);
        assertTrue(sql + " -> " + results.getErrMsg(), results.getResults().stream()
                .allMatch(item -> item.isSuccess()));
    }

    private static void assertRejected(String sql) {
        var results = client.executeSql(DATABASE, SCHEMA, sql);
        assertNotNull(results);
        assertFalse("期望被拒绝但成功: " + sql, results.getResults().stream()
                .allMatch(item -> item.isSuccess()));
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

    /** 避免与 qa 包场景断言工具类产生跨包依赖的极简查找。 */
    private static final class ScenarioAssertLike {
        private static PostgresqlColumn column(String name, List<PostgresqlColumn> columns) {
            return columns.stream().filter(item -> name.equalsIgnoreCase(item.getName())).findFirst().orElse(null);
        }
    }
}
