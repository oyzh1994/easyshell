package cn.oyzh.easyshell.db2;

import cn.oyzh.easyshell.db2.generator.function.Db2FunctionAlertSqlGenerator;
import cn.oyzh.easyshell.db2.generator.function.Db2FunctionCreateSqlGenerator;
import cn.oyzh.easyshell.db2.generator.procedure.Db2ProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.db2.generator.procedure.Db2ProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.db2.object.Db2Function;
import cn.oyzh.easyshell.db2.object.Db2Procedure;
import cn.oyzh.easyshell.db2.object.Db2RoutineParam;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.query.db2.ShellDb2ExecuteResult;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.query.DBQueryResults;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.check;
import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.checkThrows;
import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.skip;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBFunctionAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBFunctionCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBProcedureAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBProcedureCreateSqlGenerator;

/**
 * DB2 例程（函数/过程）安全性能力矩阵。
 *
 * <p>用户报告：db2-docker 下函数设计页「高级」页签选择「安全性」DEFINER / CURRENT_USER 后，
 * 保存再打开下拉框始终为空，两种选项回显都丢失。根因是 DB2 LUW 11.5.8 的 CREATE FUNCTION /
 * CREATE PROCEDURE **不接受** Oracle 的 AUTHID 与 ANSI 的 SQL SECURITY 子句（真库实测 SQLCODE=-104），
 * SYSCAT.ROUTINES 也没有可写的安全属性列；但函数/过程高级面板仍复用了 Oracle 的安全性下拉框，
 * 选值仅写进临时对象、DDL 生成器明确忽略，目录回读又恒为 NULL，因此必然回显丢失。
 * 这不是「能设置但没回显」的普通 bug，而是**界面暴露了引擎不支持的能力**。</p>
 *
 * <p>修复：与 DB2 视图设计页一致，函数/过程高级面板整段停用「安全性」行（注释保留），
 * 客户端回退解析同步停用。矩阵固化：面板不再暴露无效选项、DDL 不产生非法子句、
 * 真库确实拒绝两种语法、其它方言（Oracle）不受影响。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class Db2RoutineSecurityMatrixTest {

    private static final String DB2_HOST = System.getProperty("db2.host", "127.0.0.1");
    private static final int DB2_PORT = Integer.parseInt(System.getProperty("db2.port", "15000"));
    private static final String DB2_USER = System.getProperty("db2.user", "db2inst1");
    private static final String DB2_PASSWORD = System.getProperty("db2.password", "easyshell");
    private static final String DB2_DATABASE = System.getProperty("db2.database", "TESTDB");
    private static final String DB2_SCHEMA = System.getProperty("db2.schema", "DEMO").toUpperCase(Locale.ROOT);

    private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

    private static final String[] SCENARIOS = {
            "ui.function-no-security", "ui.procedure-no-security", "ui.oracle-retains-security",
            "controller.no-security-writeback",
            "ddl.create-no-clause", "ddl.alert-no-clause",
            "engine.rejects-authid", "engine.rejects-sql-security", "catalog.no-security-column"
    };

    private static final CoverageMatrix MATRIX = new CoverageMatrix();
    private static ShellDb2Client CLIENT;

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
    }

    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render("DB2 例程安全性能力矩阵"));
        if (CLIENT != null) {
            CLIENT.close();
        }
        assertFalse("存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    /**
     * 核心修复点：DB2 函数高级面板不再暴露安全性下拉框。
     */
    @Test
    public void functionPanelHasNoSecurityControl() {
        check("DB2", MATRIX, "ui.function-no-security", "函数高级面板无安全性控件", () -> {
            String fxml = read("tabs/db2/function/shellDb2FunctionAdvanced.fxml");
            String active = stripComments(fxml);
            assertFalse("函数高级面板不应有 DBSecurityTypeComboBox（DB2 无 SQL SECURITY/AUTHID）",
                    active.contains("DBSecurityTypeComboBox"));
            assertFalse("函数高级面板不应有 securityType fx:id",
                    active.contains("fx:id=\"securityType\""));
            String controller = readJava("tabs/db2/function/ShellDb2FunctionAdvancedController.java");
            assertFalse("控制器不应保留活跃的 securityType 注入字段",
                    stripJavaComments(controller).contains("private DBSecurityTypeComboBox securityType"));
        });
    }

    /**
     * 过程面板同样不得暴露安全性下拉框。
     */
    @Test
    public void procedurePanelHasNoSecurityControl() {
        check("DB2", MATRIX, "ui.procedure-no-security", "过程高级面板无安全性控件", () -> {
            String fxml = read("tabs/db2/procedure/shellDb2ProcedureAdvanced.fxml");
            String active = stripComments(fxml);
            assertFalse("过程高级面板不应有 DBSecurityTypeComboBox",
                    active.contains("DBSecurityTypeComboBox"));
            assertFalse("过程高级面板不应有 securityType fx:id",
                    active.contains("fx:id=\"securityType\""));
            String controller = readJava("tabs/db2/procedure/ShellDb2ProcedureAdvancedController.java");
            assertFalse("控制器不应保留活跃的 securityType 注入字段",
                    stripJavaComments(controller).contains("private DBSecurityTypeComboBox securityType"));
        });
    }

    /**
     * 反向对照：Oracle 的高级面板仍保留安全性控件，证明修复未波及其它方言。
     */
    @Test
    public void oraclePanelRetainsSecurityControl() {
        check("ORACLE", MATRIX, "ui.oracle-retains-security", "修复不影响 Oracle 安全性控件", () -> {
            String fxml = read("tabs/oracle/function/shellOracleFunctionAdvanced.fxml");
            String active = stripComments(fxml);
            assertTrue("Oracle 函数高级面板应保留 DBSecurityTypeComboBox",
                    active.contains("DBSecurityTypeComboBox"));
            assertTrue("Oracle 函数高级面板应保留 securityType fx:id",
                    active.contains("fx:id=\"securityType\""));
        });
    }

    /**
     * 高级面板 apply 不再把安全性值写回临时对象。
     */
    @Test
    public void controllersDoNotWriteBackSecurity() {
        check("DB2", MATRIX, "controller.no-security-writeback", "apply 不写回 securityType", () -> {
            for (String path : List.of(
                    "tabs/db2/function/ShellDb2FunctionAdvancedController.java",
                    "tabs/db2/procedure/ShellDb2ProcedureAdvancedController.java")) {
                String active = stripJavaComments(readJava(path));
                assertFalse(path + " 不应再调用 setSecurityType",
                        active.contains("setSecurityType("));
            }
        });
    }

    /**
     * 即使调用方强行给临时对象设了 securityType，create DDL 也不得产生 AUTHID/SQL SECURITY 子句。
     */
    @Test
    public void createDdlNeverEmitsSecurityClause() {
        check("DB2", MATRIX, "ddl.create-no-clause", "create DDL 无非法安全性子句", () -> {
            for (String security : List.of("DEFINER", "CURRENT_USER", "INVOKER", "")) {
                Db2Function fn = function(security);
                DBFunctionCreateParam<Db2Function> p = new DBFunctionCreateParam<>(DB2_DATABASE, DB2_SCHEMA);
                p.setFunction(fn);
                String sql = DBFunctionCreateSqlGenerator.generateSqlSingle(p, Db2FunctionCreateSqlGenerator.class).toUpperCase(Locale.ROOT);
                assertFalse("function create 不应含 AUTHID（security=" + security + "）", sql.contains("AUTHID"));
                assertFalse("function create 不应含 SQL SECURITY（security=" + security + "）",
                        sql.contains("SQL SECURITY"));
            }
            for (String security : List.of("DEFINER", "CURRENT_USER")) {
                Db2Procedure proc = procedure(security);
                DBProcedureCreateParam<Db2Procedure> p = new DBProcedureCreateParam<>(DB2_DATABASE, DB2_SCHEMA);
                p.setProcedure(proc);
                String sql = DBProcedureCreateSqlGenerator.generateSqlSingle(p, Db2ProcedureCreateSqlGenerator.class).toUpperCase(Locale.ROOT);
                assertFalse("procedure create 不应含 AUTHID", sql.contains("AUTHID"));
                assertFalse("procedure create 不应含 SQL SECURITY", sql.contains("SQL SECURITY"));
            }
        });
    }

    /**
     * alert（改表/重建）路径同样不得产生非法子句。
     */
    @Test
    public void alertDdlNeverEmitsSecurityClause() {
        check("DB2", MATRIX, "ddl.alert-no-clause", "alert DDL 无非法安全性子句", () -> {
            Db2Function fn = function("CURRENT_USER");
            fn.setSpecificName("QA_SEC_F");
            DBFunctionAlertParam<Db2Function> fp = new DBFunctionAlertParam<>(DB2_DATABASE, DB2_SCHEMA);
            fp.setFunction(fn);
            String fsql = DBFunctionAlertSqlGenerator.generateSqlSingle(fp, Db2FunctionAlertSqlGenerator.class).toUpperCase(Locale.ROOT);
            assertFalse("function alert 不应含 AUTHID", fsql.contains("AUTHID"));
            assertFalse("function alert 不应含 SQL SECURITY", fsql.contains("SQL SECURITY"));

            Db2Procedure proc = procedure("DEFINER");
            proc.setSpecificName("QA_SEC_P");
            DBProcedureAlertParam<Db2Procedure> pp = new DBProcedureAlertParam<>(DB2_DATABASE, DB2_SCHEMA);
            pp.setProcedure(proc);
            String psq = DBProcedureAlertSqlGenerator.generateSqlSingle(pp, Db2ProcedureAlertSqlGenerator.class).toUpperCase(Locale.ROOT);
            assertFalse("procedure alert 不应含 AUTHID", psq.contains("AUTHID"));
            assertFalse("procedure alert 不应含 SQL SECURITY", psq.contains("SQL SECURITY"));
        });
    }

    /**
     * 真库事实基准：DB2 11.5.8 拒绝 AUTHID DEFINER / CURRENT_USER。
     */
    @Test
    public void engineRejectsAuthidClause() throws Throwable {
        if (!reachable()) {
            skip("DB2", MATRIX, "engine.rejects-authid", "AUTHID 子句被拒", "DB2 不可达");
            return;
        }
        ensureConnected();
        checkThrows("DB2", MATRIX, "engine.rejects-authid", "AUTHID 子句被真库拒绝", () -> {
            for (String value : List.of("DEFINER", "CURRENT_USER")) {
                String sql = "CREATE FUNCTION \"" + DB2_SCHEMA + "\".\"QA_SEC_AUTHID_"
                        + value + "\"() RETURNS INTEGER LANGUAGE SQL AUTHID " + value + " RETURN 1";
                DBQueryResults<ShellDb2ExecuteResult> rs = CLIENT.executeSql(null, DB2_SCHEMA, sql);
                assertFalse("AUTHID " + value + " 应被 DB2 拒绝: " + rs.getErrMsg(), rs.isSuccess());
                execSoft("DROP FUNCTION \"" + DB2_SCHEMA + "\".\"QA_SEC_AUTHID_" + value + "\"");
            }
        });
    }

    /**
     * 真库事实基准：DB2 11.5.8 拒绝 SQL SECURITY DEFINER / INVOKER。
     */
    @Test
    public void engineRejectsSqlSecurityClause() throws Throwable {
        if (!reachable()) {
            skip("DB2", MATRIX, "engine.rejects-sql-security", "SQL SECURITY 子句被拒", "DB2 不可达");
            return;
        }
        ensureConnected();
        checkThrows("DB2", MATRIX, "engine.rejects-sql-security", "SQL SECURITY 子句被真库拒绝", () -> {
            for (String value : List.of("DEFINER", "INVOKER")) {
                String sql = "CREATE FUNCTION \"" + DB2_SCHEMA + "\".\"QA_SEC_SS_"
                        + value + "\"() RETURNS INTEGER LANGUAGE SQL SQL SECURITY " + value + " RETURN 1";
                DBQueryResults<ShellDb2ExecuteResult> rs = CLIENT.executeSql(null, DB2_SCHEMA, sql);
                assertFalse("SQL SECURITY " + value + " 应被 DB2 拒绝: " + rs.getErrMsg(), rs.isSuccess());
                execSoft("DROP FUNCTION \"" + DB2_SCHEMA + "\".\"QA_SEC_SS_" + value + "\"");
            }
        });
    }

    /**
     * 目录事实基准：SYSCAT.ROUTINES 没有 SECURITY_TYPE 列（只有行级访问控制的 SECURE 标志）。
     */
    @Test
    public void catalogHasNoSecurityTypeColumn() throws Throwable {
        if (!reachable()) {
            skip("DB2", MATRIX, "catalog.no-security-column", "目录无安全性列", "DB2 不可达");
            return;
        }
        ensureConnected();
        checkThrows("DB2", MATRIX, "catalog.no-security-column", "SYSCAT.ROUTINES 无可写安全性列", () -> {
            DBQueryResults<ShellDb2ExecuteResult> rs = CLIENT.executeSql(null, DB2_SCHEMA,
                    "SELECT COUNT(*) AS C FROM SYSCAT.COLUMNS WHERE TABSCHEMA='SYSCAT' "
                            + "AND TABNAME='ROUTINES' AND COLNAME='SECURITY_TYPE'");
            assertTrue("catalog 查询失败: " + rs.getErrMsg(), rs.isSuccess());
            Object c = rs.getResults().get(0).getRecords().get(0).getValue("C");
            assertEquals("SYSCAT.ROUTINES 不应有 SECURITY_TYPE 列", 0, Integer.parseInt(String.valueOf(c)));
        });
    }

    // ---- helpers ----

    private static Db2Function function(String security) {
        Db2Function fn = new Db2Function();
        fn.setSchema(DB2_SCHEMA);
        fn.setName("QA_SEC_F");
        fn.setSecurityType(security);
        fn.setDefinition("RETURN 1");
        Db2RoutineParam ret = new Db2RoutineParam();
        ret.setType("INTEGER");
        fn.setReturnParam(ret);
        return fn;
    }

    private static Db2Procedure procedure(String security) {
        Db2Procedure proc = new Db2Procedure();
        proc.setSchema(DB2_SCHEMA);
        proc.setName("QA_SEC_P");
        proc.setSecurityType(security);
        proc.setDefinition("BEGIN END");
        return proc;
    }

    private static String read(String resource) {
        try {
            return Files.readString(RESOURCE_ROOT.resolve(resource));
        } catch (Exception ex) {
            throw new AssertionError("读取资源失败: " + resource, ex);
        }
    }

    private static String readJava(String relative) {
        return read("../java/cn/oyzh/easyshell/" + relative);
    }

    /** 去掉 FXML 注释，只保留会真正生效的控件声明。 */
    private static String stripComments(String xml) {
        return xml.replaceAll("<!--[\\s\\S]*?-->", "");
    }

    /** 去掉 Java // 与块注释，只保留活跃语句（含被注释掉的字段/调用）。 */
    private static String stripJavaComments(String java) {
        return java.replaceAll("/\\*[\\s\\S]*?\\*/", "")
                .replaceAll("(?m)^\\s*//.*$", "")
                .replaceAll("(?m)\\s+//.*$", "");
    }

    private static boolean reachable() {
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(DB2_HOST, DB2_PORT), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static void ensureConnected() throws Throwable {
        if (CLIENT != null) {
            return;
        }
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DB2);
        connect.setHost(DB2_HOST + ":" + DB2_PORT);
        connect.setUser(DB2_USER);
        connect.setPassword(DB2_PASSWORD);
        connect.setDatabase(DB2_DATABASE);
        connect.setConnectTimeOut(5);
        CLIENT = new ShellDb2Client(connect);
        CLIENT.start(5000);
        Assume.assumeTrue("DB2 未连接", CLIENT.isConnected());
    }

    private static void execSoft(String sql) {
        try {
            CLIENT.executeSql(null, DB2_SCHEMA, sql);
        } catch (Exception ignored) {
            // 清理用，对象可能不存在
        }
    }
}
