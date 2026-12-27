package cn.oyzh.easyshell.data.db2;

import cn.oyzh.easyshell.db.data.adapter.Db2DataAdapter;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.object.Db2Schema;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * DB2 同名重载函数/过程转储后重新运行的真库测试。
 *
 * <p>转储必须为重载生成 {@code DROP SPECIFIC}，否则还原时 DROP FUNCTION name
 * 会因同名重载报 SQLCODE=-476 歧义。</p>
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class Db2OverloadDumpRunTest {

    private static final String HOST = System.getProperty("db2.host", "127.0.0.1");
    private static final int PORT = Integer.parseInt(System.getProperty("db2.port", "15000"));
    private static final String USER = System.getProperty("db2.user", "db2inst1");
    private static final String PASSWORD = System.getProperty("db2.password", "easyshell");
    private static final String DATABASE = System.getProperty("db2.database", "TESTDB");
    private static final String SOURCE_SCHEMA = "QA_OVL_DUMP_SRC";
    private static final String TARGET_SCHEMA = "QA_OVL_DUMP_DST";
    private static final String FN = "FN_OVL_DUMP";
    private static final String PROC = "PR_OVL_DUMP";

    private static ShellDb2Client client;
    private static Path workDirectory;

    @BeforeClass
    public static void setUp() throws Throwable {
        ShellJdbcDriverContext.initialize();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DB2);
        connect.setHost(HOST + ":" + PORT);
        connect.setDatabase(DATABASE);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(15);
        client = new ShellDb2Client(connect);
        client.start(15000);
        workDirectory = Files.createTempDirectory("db2-overload-dump-");
        createSchema(SOURCE_SCHEMA);
        createSchema(TARGET_SCHEMA);
        clean(SOURCE_SCHEMA);
        clean(TARGET_SCHEMA);
    }

    @AfterClass
    public static void tearDown() {
        try {
            clean(SOURCE_SCHEMA);
            clean(TARGET_SCHEMA);
            if (client != null) {
                client.close();
            }
        } catch (Exception ignored) {
        }
    }

    @Test
    public void dumpAndRunOverloadedRoutines() throws Throwable {
        execute(SOURCE_SCHEMA, "CREATE FUNCTION " + q(FN)
                + "(\"X\" INTEGER) RETURNS INTEGER SPECIFIC \"QA_FN_OVL_INT\" LANGUAGE SQL RETURN \"X\" + 1");
        execute(SOURCE_SCHEMA, "CREATE FUNCTION " + q(FN)
                + "(\"X\" VARCHAR(20)) RETURNS INTEGER SPECIFIC \"QA_FN_OVL_STR\" LANGUAGE SQL RETURN 100");
        execute(SOURCE_SCHEMA, "CREATE PROCEDURE " + q(PROC)
                + "(\"X\" INTEGER) SPECIFIC \"QA_PR_OVL_INT\" LANGUAGE SQL BEGIN END");
        // EXPLAIN_* 随库示例函数：转储必须过滤，否则目标库缺依赖表会还原失败
        execute(SOURCE_SCHEMA, "CREATE FUNCTION \"EXPLAIN_QA_DUMP\"(\"X\" INTEGER) "
                + "RETURNS INTEGER LANGUAGE SQL RETURN \"X\"");

        Path dump = workDirectory.resolve("overload.sql");
        Db2DataAdapter adapter = new Db2DataAdapter();
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, SOURCE_SCHEMA);
        dumpHandler.dumpFile(dump.toFile());
        dumpHandler.setDumpType((byte) 1);
        dumpHandler.setDataType((byte) 1);
        dumpHandler.doAction();

        String content = Files.readString(dump);
        assertTrue("重载函数必须按 SPECIFIC 删除", content.contains("DROP SPECIFIC FUNCTION"));
        assertTrue("过程也必须按 SPECIFIC 删除", content.contains("DROP SPECIFIC PROCEDURE"));
        assertTrue("CREATE FUNCTION 必须保留 SPECIFIC", content.contains("SPECIFIC \""));
        assertTrue("不能出现按名称删除的歧义语句",
                !content.contains("DROP FUNCTION " + q(FN)) && !content.contains("DROP PROCEDURE " + q(PROC)));
        assertTrue("EXPLAIN_* 系统函数不应被转储", !content.contains("EXPLAIN_QA_DUMP"));

        DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, TARGET_SCHEMA);
        runHandler.file(dump.toFile());
        runHandler.doAction();

        assertEquals("2", query(TARGET_SCHEMA, "SELECT COUNT(*) FROM SYSCAT.ROUTINES WHERE ROUTINESCHEMA = '"
                + TARGET_SCHEMA + "' AND ROUTINENAME = '" + FN + "' AND ROUTINETYPE = 'F'"));
        assertEquals("1", query(TARGET_SCHEMA, "SELECT COUNT(*) FROM SYSCAT.ROUTINES WHERE ROUTINESCHEMA = '"
                + TARGET_SCHEMA + "' AND ROUTINENAME = '" + PROC + "' AND ROUTINETYPE = 'P'"));

        // 二次运行验证幂等：不会因重载歧义中断
        runHandler.doAction();
        assertEquals("2", query(TARGET_SCHEMA, "SELECT COUNT(*) FROM SYSCAT.ROUTINES WHERE ROUTINESCHEMA = '"
                + TARGET_SCHEMA + "' AND ROUTINENAME = '" + FN + "' AND ROUTINETYPE = 'F'"));
    }

    private static String q(String name) {
        return "\"" + name + "\"";
    }

    private static void execute(String schema, String sql) throws Exception {
        client.executeSqlSimple(null, schema, sql);
    }

    private static String query(String schema, String sql) throws Exception {
        try (java.sql.PreparedStatement statement = client.connection(null, schema).prepareStatement(sql);
             java.sql.ResultSet rs = statement.executeQuery()) {
            return rs.next() ? rs.getString(1) : null;
        }
    }

    private static void createSchema(String schema) {
        try {
            if (!client.existSchema(schema)) {
                Db2Schema object = new Db2Schema();
                object.setName(schema);
                client.createSchema(object);
            }
        } catch (Exception ex) {
            throw new IllegalStateException("failed to create schema " + schema, ex);
        }
    }

    private static void clean(String schema) {
        String sql = "SELECT ROUTINETYPE, SPECIFICNAME FROM SYSCAT.ROUTINES WHERE ROUTINESCHEMA = ?";
        try (java.sql.PreparedStatement statement = client.connection(null, null).prepareStatement(sql)) {
            statement.setString(1, schema);
            try (java.sql.ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    String type = "F".equals(rs.getString(1)) ? "FUNCTION" : "PROCEDURE";
                    String specific = rs.getString(2);
                    client.executeSqlSimple(null, schema,
                            "DROP SPECIFIC " + type + " " + q(schema) + "." + q(specific));
                }
            }
        } catch (Exception ignored) {
        }
    }
}
