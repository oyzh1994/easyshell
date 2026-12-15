package cn.oyzh.easyshell.db2;

import cn.oyzh.easyshell.db2.object.Db2Index;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.query.db2.ShellDb2ExecuteResult;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.query.DBQueryResults;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.Locale;

import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.checkThrows;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * DB2 聚簇索引 DDL 真库矩阵。
 *
 * <p>回归用户报告：表设计保存报 SQLCODE=-104，日志是 CREATE CLUSTER INDEX "DEMO"."index_xxx" ...；
 * DB2 聚簇索引语法应为 CREATE [UNIQUE] INDEX ... (cols) CLUSTER。
 * 本矩阵走产品 {@link ShellDb2Client#executeSql} 真库执行：新语法成功且 catalog INDEXTYPE=CLUS，
 * 旧语法精确报 -104（证明这正是用户日志的根因）。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class Db2ClusterIndexDdlLiveTest {

    private static final String DB2_HOST = System.getProperty("db2.host", "127.0.0.1");
    private static final int DB2_PORT = Integer.parseInt(System.getProperty("db2.port", "15000"));
    private static final String DB2_USER = System.getProperty("db2.user", "db2inst1");
    private static final String DB2_PASSWORD = System.getProperty("db2.password", "easyshell");
    private static final String DB2_DATABASE = System.getProperty("db2.database", "TESTDB");
    private static final String DB2_SCHEMA = System.getProperty("db2.schema", "DEMO").toUpperCase(Locale.ROOT);

    private static final CoverageMatrix MATRIX = new CoverageMatrix();
    private static ShellDb2Client CLIENT;

    private static final String T = "QA_DB2_CIDX_T";
    private static final String IDX = "QA_DB2_CIDX_I";

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        Assume.assumeTrue("DB2 endpoint is not reachable", reachable(DB2_HOST, DB2_PORT));
        CLIENT = open();
        execSoft("DROP INDEX \"" + DB2_SCHEMA + "\".\"" + IDX + "\"");
        execSoft("DROP TABLE \"" + DB2_SCHEMA + "\".\"" + T + "\"");
        exec("CREATE TABLE \"" + DB2_SCHEMA + "\".\"" + T + "\" (\"id\" INT NOT NULL, \"a\" INT)");
    }

    @AfterClass
    public static void tearDown() {
        System.out.println(MATRIX.render("DB2 聚簇索引 DDL 真库矩阵"));
        if (CLIENT == null) {
            return;
        }
        execSoft("DROP INDEX \"" + DB2_SCHEMA + "\".\"" + IDX + "\"");
        execSoft("DROP TABLE \"" + DB2_SCHEMA + "\".\"" + T + "\"");
        CLIENT.close();
        assertFalse("存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    /**
     * 产品生成的新语法在真库可执行，catalog 原始 INDEXTYPE=CLUS。
     */
    @Test
    public void liveClusterSuffixExecutes() throws Throwable {
        checkThrows("DB2", MATRIX, "live.cluster-suffix", "CREATE INDEX ... CLUSTER 真库可执行", () -> {
            execSoft("DROP INDEX \"" + DB2_SCHEMA + "\".\"" + IDX + "\"");
            Db2Index index = new Db2Index();
            index.setName(IDX);
            index.setTableName(T);
            index.setMethod("CLUS");
            index.setColumns(List.of(new DBIndexColumn("a")));
            String ddl = ShellDb2Helper.buildCreateIndexSql(DB2_SCHEMA, index);
            assertTrue("产品 DDL 应为列后 CLUSTER: " + ddl, ddl.endsWith("(\"a\") CLUSTER"));
            exec(ddl);
            assertEquals("catalog INDEXTYPE 应为 CLUS", "CLUS", indexType());
            // 设计页保存后重载走 selectIndexes：CLUS 不能回显成 BTREE
            List<Db2Index> loaded = CLIENT.selectIndexes(CLIENT.indexesParam(null, DB2_SCHEMA, T));
            Db2Index reloaded = loaded.stream()
                    .filter(item -> IDX.equalsIgnoreCase(item.getName()))
                    .findFirst().orElse(null);
            assertTrue("selectIndexes 应能查到新建索引", reloaded != null);
            assertEquals("重载后索引方式应保持 CLUS", "CLUS", reloaded.methodName());
        });
    }

    /**
     * 唯一 + 聚簇组合在真库可执行。
     */
    @Test
    public void liveUniqueClusterExecutes() throws Throwable {
        checkThrows("DB2", MATRIX, "live.unique-cluster", "CREATE UNIQUE INDEX ... CLUSTER 可执行", () -> {
            execSoft("DROP INDEX \"" + DB2_SCHEMA + "\".\"" + IDX + "\"");
            Db2Index index = new Db2Index();
            index.setName(IDX);
            index.setTableName(T);
            index.setMethod("CLUS");
            index.setUnique(true);
            index.setColumns(List.of(new DBIndexColumn("id")));
            String ddl = ShellDb2Helper.buildCreateIndexSql(DB2_SCHEMA, index);
            assertTrue("应为 CREATE UNIQUE INDEX ... CLUSTER: " + ddl,
                    ddl.startsWith("CREATE UNIQUE INDEX") && ddl.endsWith("(\"id\") CLUSTER"));
            exec(ddl);
            assertEquals("catalog INDEXTYPE 应为 CLUS", "CLUS", indexType());
        });
    }

    /**
     * 反向验证：旧语法 CREATE CLUSTER INDEX 精确报 -104，与用户日志一致。
     */
    @Test
    public void liveOldSyntaxRejected() throws Throwable {
        checkThrows("DB2", MATRIX, "live.old-syntax-rejected", "旧语法精确报 SQLCODE=-104", () -> {
            execSoft("DROP INDEX \"" + DB2_SCHEMA + "\".\"" + IDX + "\"");
            String oldDdl = "CREATE CLUSTER INDEX \"" + DB2_SCHEMA + "\".\"" + IDX
                    + "\" ON \"" + DB2_SCHEMA + "\".\"" + T + "\" (\"a\")";
            DBQueryResults<ShellDb2ExecuteResult> rs = CLIENT.executeSql(null, DB2_SCHEMA, oldDdl);
            assertFalse("旧语法应执行失败", rs.isSuccess());
            String err = String.valueOf(rs.getErrMsg());
            assertTrue("应报 -104/42601，实际: " + err,
                    err.contains("-104") || err.toUpperCase(Locale.ROOT).contains("42601"));
        });
    }

    // ---- helpers ----

    private static String indexType() {
        String sql = "SELECT INDEXTYPE FROM SYSCAT.INDEXES WHERE INDSCHEMA='" + DB2_SCHEMA
                + "' AND INDNAME='" + IDX + "' AND TABNAME='" + T + "'";
        DBQueryResults<ShellDb2ExecuteResult> rs = CLIENT.executeSql(null, DB2_SCHEMA, sql);
        assertTrue("查询 catalog 失败: " + rs.getErrMsg(), rs.isSuccess());
        assertTrue("catalog 未回读索引", rs.getResults() != null && !rs.getResults().isEmpty()
                && rs.getResults().get(0).getRecords() != null
                && !rs.getResults().get(0).getRecords().isEmpty());
        Object v = rs.getResults().get(0).getRecords().get(0).getValue("INDEXTYPE");
        return v == null ? null : String.valueOf(v).trim();
    }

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

    private static void execSoft(String sql) {
        try {
            CLIENT.executeSql(null, DB2_SCHEMA, sql);
        } catch (Exception ignored) {
            // 清理用 DROP，对象可能不存在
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
}
