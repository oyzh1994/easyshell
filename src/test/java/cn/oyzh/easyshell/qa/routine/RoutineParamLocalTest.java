package cn.oyzh.easyshell.qa.routine;

import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.h2.object.H2Routine;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.qa.driver.SqliteDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBProcedure;
import org.junit.After;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.UUID;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.scalar;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 函数/过程参数深入矩阵 · 本地方言。
 *
 * <p>H2 用 ALIAS 的 Java 方法签名承载参数与返回值，覆盖参数新增、类型/名称/签名删除、
 * 返回值类型变化和定义变化；SQLite 的“函数”只是设计期 SQL 表达式，不是持久化例程，
 * 因此显式 SKIP 并验证其能力边界。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class RoutineParamLocalTest {

    private DbDriver driver;

    @BeforeClass
    public static void setUp() {
        ShellJdbcDriverContext.initialize();
    }

    @After
    public void tearDown() {
        if (this.driver != null) {
            this.driver.close();
            this.driver = null;
        }
    }

    @Test
    public void h2AliasParamLifecycle() throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        this.driver = new H2Driver();
        this.driver.open();
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        String name = "QA_ROUTINE_PARAM_" + suffix;
        try {
            ScenarioAssert.check(this.driver, matrix, "h2-create-in-param", "H2 单参数 ALIAS 新建并调用", () -> {
                this.create(name, "public static int calc(int a) { return a + 1; }");
                ScenarioAssert.equals(6L, this.call("SELECT \"" + name + "\"(5) AS \"V\""), "H2 单参数函数返回值不正确");
            });
            ScenarioAssert.check(this.driver, matrix, "h2-add-param", "H2 新增参数后调用新签名", () -> {
                this.alter(name, "public static int calc(int a, int b) { return a + b; }");
                ScenarioAssert.equals(12L, this.call("SELECT \"" + name + "\"(5, 7) AS \"V\""), "H2 新增参数未生效");
            });
            ScenarioAssert.check(this.driver, matrix, "h2-change-param-type", "H2 修改参数/返回类型为 String", () -> {
                this.alter(name, "public static java.lang.String calc(java.lang.String a, java.lang.String b) { return a + b; }");
                ScenarioAssert.equals("ab", this.call("SELECT \"" + name + "\"('a', 'b') AS \"V\""), "H2 参数类型变更未生效");
            });
            ScenarioAssert.check(this.driver, matrix, "h2-delete-param", "H2 删除参数后恢复单参数签名", () -> {
                this.alter(name, "public static java.lang.String calc(java.lang.String a) { return a + \"!\"; }");
                ScenarioAssert.equals("x!", this.call("SELECT \"" + name + "\"('x') AS \"V\""), "H2 参数删除未生效");
            });
            ScenarioAssert.check(this.driver, matrix, "h2-return-and-definition-change", "H2 返回值类型与定义同时变更", () -> {
                this.alter(name, "public static long calc(long a) { return a * 2; }");
                ScenarioAssert.equals(20L, this.call("SELECT \"" + name + "\"(10) AS \"V\""), "H2 返回值/定义变更未生效");
            });
            ScenarioAssert.check(this.driver, matrix, "h2-catalog-roundtrip", "H2 目录回读保留最终定义", () -> {
                DBFunction function = ((ShellH2Client) this.driver.client()).selectFunction(new DBFunctionSelectParam(null, "PUBLIC", name));
                assertNotNull("H2 函数未回读", function);
                assertTrue("H2 函数定义未回读", ((H2Routine) function).getDefinition().contains("a * 2"));
            });
        } finally {
            this.cleanup(name);
        }
        System.out.println(matrix.render());
        assertTrue("H2 函数参数矩阵存在失败:\n" + matrix.failureSummary(), !matrix.hasFailure());
    }

    @Test
    public void h2ProcedureAliasLifecycle() throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        this.driver = new H2Driver();
        this.driver.open();
        String name = "QA_H2_PROC";
        String renamed = name + "_RENAMED";
        try {
            ShellH2Client client = (ShellH2Client) this.driver.client();
            ScenarioAssert.check(this.driver, matrix, "h2-procedure-create", "H2 过程以 ALIAS 落库并回读为 PROCEDURE", () -> {
                DBProcedureCreateParam<H2Routine> param = new DBProcedureCreateParam<>(null, "PUBLIC");
                param.setProcedure(procedure(name, "void run() { }"));
                client.createProcedure(param);
                DBProcedure actual = client.selectProcedure(new DBProcedureSelectParam(null, "PUBLIC", name));
                assertNotNull("H2 过程未回读", actual);
                assertTrue("H2 过程类型不正确", ((H2Routine) actual).isProcedure());
            });
            ScenarioAssert.check(this.driver, matrix, "h2-procedure-alter", "H2 过程修改后定义回读变化", () -> {
                DBProcedureAlertParam<H2Routine> param = new DBProcedureAlertParam<>(null, "PUBLIC");
                param.setProcedure(procedure(name, "void run(int a) { }"));
                client.alertProcedure(param);
                DBProcedure actual = client.selectProcedure(new DBProcedureSelectParam(null, "PUBLIC", name));
                assertNotNull("修改后的 H2 过程未回读", actual);
                assertTrue("修改后的定义未生效", ((H2Routine) actual).getDefinition().contains("int a"));
            });
            ScenarioAssert.check(this.driver, matrix, "h2-procedure-rename", "H2 过程重命名后旧名消失新名可用", () -> {
                client.renameProcedure(new DBRenameParam(null, "PUBLIC", name, renamed));
                assertNull("旧过程名仍存在", client.selectProcedure(new DBProcedureSelectParam(null, "PUBLIC", name)));
                assertNotNull("新过程名未回读", client.selectProcedure(new DBProcedureSelectParam(null, "PUBLIC", renamed)));
            });
        } finally {
            this.cleanup(name);
            this.cleanup(renamed);
            this.driver.close();
            this.driver = null;
        }
        System.out.println(matrix.render());
        assertTrue("H2 过程矩阵存在失败:\n" + matrix.failureSummary(), !matrix.hasFailure());
    }

    @Test
    public void sqliteRoutineExclusion() throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        this.driver = new SqliteDriver();
        this.driver.open();
        try {
            for (String scenario : List.of("function-create-in-param", "function-add-param",
                    "function-change-param-type", "function-change-param-mode", "function-delete-param",
                    "function-return-change", "procedure-param-lifecycle")) {
                ScenarioAssert.skip(this.driver, matrix, scenario, "capability",
                        "SQLite 的函数是设计期 SQL 表达式，不提供持久化函数/过程对象与参数签名");
            }
            ScenarioAssert.check(this.driver, matrix, "sqlite-no-stored-routine", "SQLite 不回读持久化函数对象", () -> {
                ShellSqliteClient client = (ShellSqliteClient) this.driver.client();
                assertNull("SQLite 不应回读持久化函数",
                        client.selectFunction(new DBFunctionSelectParam(null, null, "QA_SQLITE_NO_ROUTINE")));
            });
        } finally {
            this.driver.close();
            this.driver = null;
        }
        System.out.println(matrix.render());
        assertTrue("SQLite 能力矩阵存在失败:\n" + matrix.failureSummary(), !matrix.hasFailure());
    }

    private void create(String name, String definition) {
        H2Routine routine = routine(name, definition);
        DBFunctionCreateParam<H2Routine> param = new DBFunctionCreateParam<>(null, "PUBLIC");
        param.setFunction(routine);
        ((ShellH2Client) this.driver.client()).createFunction(param);
    }

    private void alter(String name, String definition) {
        H2Routine routine = routine(name, definition);
        DBFunctionAlertParam<H2Routine> param = new DBFunctionAlertParam<>(null, "PUBLIC");
        param.setFunction(routine);
        ((ShellH2Client) this.driver.client()).alertFunction(param);
    }

    private static H2Routine routine(String name, String definition) {
        H2Routine routine = new H2Routine();
        routine.setName(name);
        routine.setSchema("PUBLIC");
        routine.setDefinition(definition);
        return routine;
    }

    private static H2Routine procedure(String name, String definition) {
        H2Routine procedure = routine(name, definition);
        procedure.setType("PROCEDURE");
        return procedure;
    }

    private Object call(String sql) {
        return scalar(this.driver, sql);
    }

    private void cleanup(String name) {
        try {
            this.driver.execute("DROP ALIAS IF EXISTS \"" + name + "\"");
        } catch (Exception ignored) {
            // 对象不存在时忽略
        }
    }
}
