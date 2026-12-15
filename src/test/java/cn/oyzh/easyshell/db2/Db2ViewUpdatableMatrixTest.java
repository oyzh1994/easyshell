package cn.oyzh.easyshell.db2;

import cn.oyzh.easyshell.db.record.ShellRecordUtil;
import cn.oyzh.easyshell.db2.object.Db2Column;
import cn.oyzh.easyshell.db2.object.Db2View;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.query.db2.ShellDb2ExecuteResult;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.query.DBQueryResults;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.Locale;

import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.check;
import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.checkThrows;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * DB2 视图可更新性与“缺少主键”警告矩阵。
 *
 * <p>用户报告：db2-docker 下只读关联视图 V_EMP_DEPT（EMP JOIN DEPT，SYSCAT.VIEWS.READONLY='Y'）
 * 的记录页错误显示“缺少主键”警告并暴露编辑按钮。根因是 DB2 客户端在
 * {@code selectView}/{@code selectViews} 的 {@code full=false} 分支无条件 {@code setUpdatable(true)}，
 * 而视图树节点列表恰恰走 {@code selectViewsSimple(full=false)}，于是只读视图被误判为可编辑；
 * 记录页 {@code shouldWarnMissingPrimaryKey(editable, columns)} 因此误报。</p>
 *
 * <p>本矩阵固化修复后的正确行为：可更新性一律以目录 READONLY 为准，full 与否一致；
 * 只读关联视图不告警、不暴露主键；单表可更新视图补回基表主键仍不告警；可更新但无主键
 * 的视图仍告警（证明警告逻辑本身未被破坏）。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class Db2ViewUpdatableMatrixTest {

    private static final String DB2_HOST = System.getProperty("db2.host", "127.0.0.1");
    private static final int DB2_PORT = Integer.parseInt(System.getProperty("db2.port", "15000"));
    private static final String DB2_USER = System.getProperty("db2.user", "db2inst1");
    private static final String DB2_PASSWORD = System.getProperty("db2.password", "easyshell");
    private static final String DB2_DATABASE = System.getProperty("db2.database", "TESTDB");
    private static final String DB2_SCHEMA = System.getProperty("db2.schema", "DEMO").toUpperCase(Locale.ROOT);

    /** 独立夹具：只读关联视图（两表 JOIN，READONLY='Y'） */
    private static final String READONLY_JOIN_VIEW = "QA_DB2_VU_JOIN";
    /** 独立夹具：单表可更新视图（基表有主键，READONLY='N'） */
    private static final String SIMPLE_UPDATABLE_VIEW = "QA_DB2_VU_SIMPLE";
    private static final String FIX_JOIN_PARENT = "QA_DB2_VU_P";
    private static final String FIX_JOIN_CHILD = "QA_DB2_VU_C";
    private static final String FIX_PK_TABLE = "QA_DB2_VU_PK";
    /** 独立夹具：可更新但基表无主键的单表视图 */
    private static final String FIX_TABLE = "QA_DB2_VU_T";
    private static final String FIX_VIEW = "QA_DB2_VU_NOPK";

    private static final CoverageMatrix MATRIX = new CoverageMatrix();
    private static ShellDb2Client CLIENT;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        Assume.assumeTrue("DB2 endpoint is not reachable", reachable(DB2_HOST, DB2_PORT));
        CLIENT = open();
        // 独立夹具：不再依赖容器历史遗留 EMP/DEPT/V_EMP_DEPT/v1，本轮全部自建并清理
        dropFixtureObjects();
        exec("CREATE TABLE \"" + DB2_SCHEMA + "\".\"" + FIX_JOIN_PARENT + "\" (\"ID\" INT NOT NULL PRIMARY KEY, \"NAME\" VARCHAR(20))");
        exec("CREATE TABLE \"" + DB2_SCHEMA + "\".\"" + FIX_JOIN_CHILD + "\" (\"ID\" INT NOT NULL PRIMARY KEY, \"PARENT_ID\" INT, \"NOTE\" VARCHAR(20))");
        exec("CREATE VIEW \"" + DB2_SCHEMA + "\".\"" + READONLY_JOIN_VIEW + "\" AS SELECT \"C\".\"ID\", \"C\".\"NOTE\", \"P\".\"NAME\" FROM \""
                + DB2_SCHEMA + "\".\"" + FIX_JOIN_CHILD + "\" \"C\" JOIN \""
                + DB2_SCHEMA + "\".\"" + FIX_JOIN_PARENT + "\" \"P\" ON \"C\".\"PARENT_ID\" = \"P\".\"ID\"");
        exec("CREATE TABLE \"" + DB2_SCHEMA + "\".\"" + FIX_PK_TABLE + "\" (\"ID\" INT NOT NULL PRIMARY KEY, \"NAME\" VARCHAR(20))");
        exec("CREATE VIEW \"" + DB2_SCHEMA + "\".\"" + SIMPLE_UPDATABLE_VIEW + "\" AS SELECT \"ID\", \"NAME\" FROM \""
                + DB2_SCHEMA + "\".\"" + FIX_PK_TABLE + "\"");
        // 无主键单表 + 单表投影视图（DB2 单表投影视图 READONLY='N'，可更新）
        exec("CREATE TABLE \"" + DB2_SCHEMA + "\".\"" + FIX_TABLE + "\" (\"a\" INT, \"b\" VARCHAR(20))");
        exec("CREATE VIEW \"" + DB2_SCHEMA + "\".\"" + FIX_VIEW + "\" AS SELECT \"a\", \"b\" FROM \"" + DB2_SCHEMA + "\".\"" + FIX_TABLE + "\"");
    }

    @AfterClass
    public static void tearDown() {
        System.out.println(MATRIX.render("DB2 视图可更新性与警告矩阵"));
        if (CLIENT == null) {
            return;
        }
        dropFixtureObjects();
        CLIENT.close();
        assertFalse("存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    /**
     * 核心修复点：full=false（树节点列表加载）时，只读关联视图不得被标记为可编辑。
     */
    @Test
    public void readonlyJoinViewNotUpdatableInList() throws Throwable {
        checkThrows("DB2", MATRIX, "readonly-join-updatable", "full=false 只读关联视图不可编辑", () -> {
            Db2View view = findInList(READONLY_JOIN_VIEW);
            assertNotNull("未查询到视图 " + READONLY_JOIN_VIEW, view);
            assertFalse("READONLY='Y' 的关联视图不应可编辑（否则记录页误报告警）", view.isUpdatable());
        });
    }

    /**
     * 记录页判定：只读视图即使列上没有主键标记，也不应显示“缺少主键”警告。
     */
    @Test
    public void readonlyJoinViewHidesWarning() throws Throwable {
        checkThrows("DB2", MATRIX, "readonly-join-no-warning", "只读关联视图不显示缺少主键警告", () -> {
            List<Db2Column> columns = CLIENT.viewColumns(new DBColumnSelectParam(null, DB2_SCHEMA, READONLY_JOIN_VIEW));
            boolean hasPk = ShellRecordUtil.hasPrimaryKey(columns);
            boolean warn = ShellRecordUtil.shouldWarnMissingPrimaryKey(false, columns);
            assertFalse("只读关联视图不可编辑，不应告警（editable=false）", warn);
            // 关联视图无法确定单一基表主键，viewColumns 不应补出主键标记
            assertFalse("关联视图不应补出主键标记", hasPk);
        });
    }

    /**
     * 反向对照：单表可更新视图在 full=false 时仍必须可编辑，避免过度修复。
     */
    @Test
    public void simpleViewStillUpdatableInList() throws Throwable {
        checkThrows("DB2", MATRIX, "simple-view-updatable", "full=false 单表视图仍可编辑", () -> {
            Db2View view = findInList(SIMPLE_UPDATABLE_VIEW);
            assertNotNull("未查询到视图 " + SIMPLE_UPDATABLE_VIEW, view);
            assertTrue("READONLY='N' 的单表视图应可编辑", view.isUpdatable());
        });
    }

    /**
     * 单表可更新视图补回基表主键，记录页不应告警。
     */
    @Test
    public void simpleViewBackfillsPrimaryKey() throws Throwable {
        checkThrows("DB2", MATRIX, "simple-view-pk", "单表可更新视图补回基表主键", () -> {
            List<Db2Column> columns = CLIENT.viewColumns(new DBColumnSelectParam(null, DB2_SCHEMA, SIMPLE_UPDATABLE_VIEW));
            assertTrue("单表视图应补回基表主键", ShellRecordUtil.hasPrimaryKey(columns));
            assertFalse("有主键的可编辑视图不应告警",
                    ShellRecordUtil.shouldWarnMissingPrimaryKey(true, columns));
        });
    }

    /**
     * 可更新但基表无主键：仍应告警，证明警告逻辑本身未被破坏。
     */
    @Test
    public void updatableViewWithoutPrimaryKeyStillWarns() throws Throwable {
        check("DB2", MATRIX, "updatable-no-pk-warns", "可更新无主键视图仍告警", () -> {
            Db2View view = findInList(FIX_VIEW);
            assertNotNull("未查询到夹具视图 " + FIX_VIEW, view);
            assertTrue("夹具单表投影视图应可编辑（READONLY='N'）", view.isUpdatable());
            List<Db2Column> columns = CLIENT.viewColumns(new DBColumnSelectParam(null, DB2_SCHEMA, FIX_VIEW));
            assertFalse("无主键基表的视图不应补出主键", ShellRecordUtil.hasPrimaryKey(columns));
            assertTrue("可编辑且无主键的视图应告警",
                    ShellRecordUtil.shouldWarnMissingPrimaryKey(view.isUpdatable(), columns));
        });
    }

    /**
     * catalog 直接核验：两个视图的 READONLY 真值，作为上面断言的权威基准。
     */
    @Test
    public void catalogReadonlyGroundTruth() throws Throwable {
        checkThrows("DB2", MATRIX, "catalog-readonly", "catalog READONLY 真值是修复依据", () -> {
            assertEquals("关联视图 " + READONLY_JOIN_VIEW + " 应为只读", "Y", catalogReadonly(READONLY_JOIN_VIEW).trim());
            assertEquals("单表视图 " + SIMPLE_UPDATABLE_VIEW + " 应为可更新", "N", catalogReadonly(SIMPLE_UPDATABLE_VIEW).trim());
        });
    }

    // ---- helpers ----

    private static Db2View findInList(String viewName) {
        // 树节点加载路径：selectViewsSimple → selectViews(full=false)
        List<Db2View> views = CLIENT.<Db2View>selectViewsSimple(null, DB2_SCHEMA);
        return views.stream()
                .filter(v -> viewName.equalsIgnoreCase(v.getName()))
                .findFirst().orElse(null);
    }

    private static void dropFixtureObjects() {
        for (String view : List.of(READONLY_JOIN_VIEW, SIMPLE_UPDATABLE_VIEW, FIX_VIEW)) {
            execSoft("DROP VIEW \"" + DB2_SCHEMA + "\".\"" + view + "\"");
        }
        for (String table : List.of(FIX_JOIN_CHILD, FIX_JOIN_PARENT, FIX_PK_TABLE, FIX_TABLE)) {
            execSoft("DROP TABLE \"" + DB2_SCHEMA + "\".\"" + table + "\"");
        }
    }

    private static String catalogReadonly(String viewName) throws Throwable {
        DBQueryResults<ShellDb2ExecuteResult> rs = CLIENT.executeSql(null, DB2_SCHEMA,
                "SELECT READONLY FROM SYSCAT.VIEWS WHERE VIEWSCHEMA = '" + DB2_SCHEMA
                        + "' AND VIEWNAME = '" + viewName + "'");
        assertTrue("catalog 查询失败: " + rs.getErrMsg(), rs.isSuccess());
        Object value = rs.getResults().get(0).getRecords().get(0).getValue("READONLY");
        return String.valueOf(value);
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
}
