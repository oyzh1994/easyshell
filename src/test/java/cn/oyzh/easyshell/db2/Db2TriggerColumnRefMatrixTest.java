package cn.oyzh.easyshell.db2;

import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.object.Db2Trigger;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.query.db2.ShellDb2ExecuteResult;
import cn.oyzh.fx.db.object.DBObjects;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.query.DBQueryResults;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;

import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.check;
import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.checkThrows;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * DB2 触发器列引用保真矩阵。
 *
 * <p>用户报告：表设计保存时重建触发器报 SQLCODE=-206/SQLERRMC=a2，
 * 日志里 CREATE TRIGGER 的 body 是 {@code insert into "t1"("a2") values('a')}。
 * 真库 catalog TEXT 与产品 API 回读均为 {@code ("a")}（t1 有 a 列、无 a2 列），
 * 全链路不改写列引用；本矩阵固化这一正确行为，并反向证明把列引用改成不存在的
 * a2 时 DB2 会精确报 -206，从而定位根因为「提交的 definition 内容」而非产品回读。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class Db2TriggerColumnRefMatrixTest {

    private static final String DB2_HOST = System.getProperty("db2.host", "127.0.0.1");
    private static final int DB2_PORT = Integer.parseInt(System.getProperty("db2.port", "15000"));
    private static final String DB2_USER = System.getProperty("db2.user", "db2inst1");
    private static final String DB2_PASSWORD = System.getProperty("db2.password", "easyshell");
    private static final String DB2_DATABASE = System.getProperty("db2.database", "TESTDB");
    private static final String DB2_SCHEMA = System.getProperty("db2.schema", "DEMO").toUpperCase(java.util.Locale.ROOT);

    private static final CoverageMatrix MATRIX = new CoverageMatrix();
    private static ShellDb2Client CLIENT;

    private static final String SRC = "QA_DB2_CREF_SRC";
    private static final String EVT = "QA_DB2_CREF_EVT";
    private static final String TRG = "QA_DB2_CREF_TRG";
    // t1 里真实存在的列：a；不存在的列：a2
    private static final String VALID_DEF = "insert into \"" + SRC + "\"(\"a\") values('x')";
    private static final String INVALID_DEF = "insert into \"" + SRC + "\"(\"a2\") values('x')";

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        Assume.assumeTrue("DB2 endpoint is not reachable", reachable(DB2_HOST, DB2_PORT));
        CLIENT = open();
        // 独立夹具，避免污染库里既有的 t1/t2 与 trigger_ca543_c
        execSoft("DROP TRIGGER \"" + DB2_SCHEMA + "\".\"" + TRG + "\"");
        execSoft("DROP TABLE \"" + DB2_SCHEMA + "\".\"" + EVT + "\"");
        execSoft("DROP TABLE \"" + DB2_SCHEMA + "\".\"" + SRC + "\"");
        exec("CREATE TABLE \"" + DB2_SCHEMA + "\".\"" + SRC + "\" (\"id\" INT, \"a\" VARCHAR(20))");
        exec("CREATE TABLE \"" + DB2_SCHEMA + "\".\"" + EVT + "\" (\"id\" INT)");
    }

    @AfterClass
    public static void tearDown() {
        System.out.println(MATRIX.render("DB2 触发器列引用保真矩阵"));
        if (CLIENT == null) {
            return;
        }
        execSoft("DROP TRIGGER \"" + DB2_SCHEMA + "\".\"" + TRG + "\"");
        execSoft("DROP TABLE \"" + DB2_SCHEMA + "\".\"" + EVT + "\"");
        execSoft("DROP TABLE \"" + DB2_SCHEMA + "\".\"" + SRC + "\"");
        CLIENT.close();
        assertFalse("存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    @Test
    public void catalogRoundtripKeepsColumnRef() throws Throwable {
        checkThrows("DB2", MATRIX, "catalog-roundtrip", "catalog 回读保持合法列引用", () -> {
            ShellDb2HelperTestHook.createTrigger(CLIENT, DB2_SCHEMA, TRG, EVT, VALID_DEF);
            DBTriggerSelectParam p = DBTriggerSelectParam.of(null, DB2_SCHEMA, EVT);
            p.setFull(true);
            DBObjects<Db2Trigger> list = CLIENT.selectTriggers(p);
            Db2Trigger found = list.stream()
                    .filter(t -> TRG.equalsIgnoreCase(t.getName())).findFirst().orElse(null);
            assertTrue("目标触发器未回读", found != null);
            String def = found.getDefinition();
            assertTrue("回读 definition 应保留列引用 (\"a\"): " + def, def.contains("\"a\""));
            assertFalse("回读 definition 不应出现 a2: " + def, def.contains("a2"));
        });
    }

    @Test
    public void ddlGenerationKeepsColumnRef() {
        check("DB2", MATRIX, "ddl-keeps-ref", "DDL 生成不改列引用", () -> {
            String ddl = ShellDb2Helper.buildTriggerDdl(DB2_SCHEMA, TRG, "AFTER INSERT", EVT, VALID_DEF);
            assertTrue("DDL 应含合法列引用: " + ddl, ddl.contains("(\"a\")"));
            assertFalse("DDL 不应含 a2: " + ddl, ddl.contains("a2"));
            assertTrue("应带 BEGIN ATOMIC", ddl.toUpperCase(java.util.Locale.ROOT).contains("BEGIN ATOMIC"));
        });
    }

    @Test
    public void liveValidColumnExecutes() throws Throwable {
        checkThrows("DB2", MATRIX, "live-valid-col", "合法列引用的触发器真库可执行且生效", () -> {
            // 重建：DROP + CREATE（用产品 buildTriggerDdl）
            execSoft("DROP TRIGGER \"" + DB2_SCHEMA + "\".\"" + TRG + "\"");
            String ddl = ShellDb2Helper.buildTriggerDdl(DB2_SCHEMA, TRG, "AFTER INSERT", EVT, VALID_DEF);
            exec(ddl);
            exec("INSERT INTO \"" + DB2_SCHEMA + "\".\"" + EVT + "\"(\"id\") VALUES (1)");
            // 审计表应有触发器写入的一行，值=x
            DBQueryResults<ShellDb2ExecuteResult> rs = CLIENT.executeSql(null, DB2_SCHEMA,
                    "SELECT \"a\" AS v FROM \"" + DB2_SCHEMA + "\".\"" + SRC + "\" WHERE \"a\"='x'");
            assertTrue("合法触发器查询失败: " + rs.getErrMsg(), rs.isSuccess());
            assertTrue("触发器应写入审计行，实际无结果", rs.getResults() != null && !rs.getResults().isEmpty());
            assertTrue("触发器应写入审计行，实际无记录",
                    rs.getResults().get(0).getRecords() != null && !rs.getResults().get(0).getRecords().isEmpty());
        });
    }

    @Test
    public void reverseInvalidColumnFailsPrecisely() throws Throwable {
        checkThrows("DB2", MATRIX, "reverse-invalid-col", "不存在的 a2 列引用被 DB2 精确拒绝", () -> {
            execSoft("DROP TRIGGER \"" + DB2_SCHEMA + "\".\"" + TRG + "\"");
            String ddl = ShellDb2Helper.buildTriggerDdl(DB2_SCHEMA, TRG, "AFTER INSERT", EVT, INVALID_DEF);
            DBQueryResults<ShellDb2ExecuteResult> rs = CLIENT.executeSql(null, DB2_SCHEMA, ddl);
            String err = String.valueOf(rs.getErrMsg());
            assertTrue("应因 a2 列无效失败，实际: " + err,
                    err.contains("-206") || err.toUpperCase(java.util.Locale.ROOT).contains("A2"));
            // 失败后触发器不应存在
            DBTriggerSelectParam p = DBTriggerSelectParam.of(null, DB2_SCHEMA, EVT);
            DBObjects<Db2Trigger> list = CLIENT.selectTriggers(p);
            assertFalse("失败的 CREATE 不应留下触发器",
                    list.stream().anyMatch(t -> TRG.equalsIgnoreCase(t.getName())));
        });
    }

    // ---- helpers ----

    private static ShellDb2Client open() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DB2);
        connect.setHost(DB2_HOST + ":" + DB2_PORT);
        connect.setUser(DB2_USER);
        connect.setPassword(DB2_PASSWORD);
        connect.setDatabase(DB2_DATABASE);
        connect.setConnectTimeOut(5);
        ShellDb2Client client = new ShellDb2Client(connect);
        client.start(5000);
        assertTrue("DB2 未连接", client.isConnected());
        return client;
    }

    private static void exec(String sql) {
        DBQueryResults<ShellDb2ExecuteResult> rs = CLIENT.executeSql(null, DB2_SCHEMA, sql);
        assertTrue("SQL 执行失败: " + sql + " -> " + rs.getErrMsg(), rs.isSuccess());
    }

    /** 清理用的宽松执行：对象不存在等失败不影响流程。 */
    private static void execSoft(String sql) {
        try {
            CLIENT.executeSql(null, DB2_SCHEMA, sql);
        } catch (Exception ignored) {
            // 清理/重建前的 DROP，对象可能不存在
        }
    }

    private static boolean reachable(String host, int port) {
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    /** 测试钩子：用产品 DDL 生成器创建触发器（供 catalog 回读场景）。 */
    private static final class ShellDb2HelperTestHook {
        static void createTrigger(ShellDb2Client client, String schema, String name,
                                  String table, String definition) {
            execSoft("DROP TRIGGER \"" + schema + "\".\"" + name + "\"");
            exec(ShellDb2Helper.buildTriggerDdl(schema, name, "AFTER INSERT", table, definition));
        }
    }
}
