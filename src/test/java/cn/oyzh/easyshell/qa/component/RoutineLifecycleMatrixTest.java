package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.db.routine.ShellFunctionTarget;
import cn.oyzh.easyshell.db.routine.ShellProcedureTarget;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.h2.object.H2Routine;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRoutine;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRoutineParam;
import cn.oyzh.easyshell.derby.object.DerbyRoutine;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.DerbyDriver;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.qa.driver.HsqldbDriver;
import cn.oyzh.easyshell.qa.driver.SqliteDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.trees.db.group.ShellDBProceduresTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.routine.DBProcedure;
import org.junit.After;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.rethrow;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.scalar;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 组件生命周期矩阵 · 函数与过程对象。
 *
 * <p>H2 以 ALIAS 承载函数与过程；SQLite 无此能力，统一显式 SKIP。
 * 除目录回读外，还直接调用函数验证定义内容确实生效。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class RoutineLifecycleMatrixTest {

    private static final String FUNC = "QA_COMP_FUNC";
    private static final String FUNC_RENAME = "QA_COMP_FUNC_RENAMED";
    private static final String FUNC_CLONE = "QA_COMP_FUNC_CLONE";
    private static final String PROC = "QA_COMP_PROC";
    private static final String PROC_RENAME = "QA_COMP_PROC_RENAMED";
    private static final String PROC_CLONE = "QA_COMP_PROC_CLONE";
    private static final String FUNC_TEMPLATE = "QA_COMP_FUNC_TEMPLATE";
    private static final String FUNC_ARGS = "QA_COMP_FUNC_ARGS";
    private static final String PROC_TEMPLATE = "QA_COMP_PROC_TEMPLATE";

    @BeforeClass
    public static void startJavaFx() {
        ShellJdbcDriverContext.initialize();
        JavaFxToolkitSupport.ensureStarted();
    }

    private DbDriver driver;
    private ComponentTestSupport.UiContext ui;

    @After
    public void tearDown() {
        this.ui = null;
        if (this.driver != null) {
            this.driver.close();
            this.driver = null;
        }
    }

    @Test
    public void routineLifecycleMatrix() throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        for (DbDriver d : List.of(new H2Driver(), new SqliteDriver(), new HsqldbDriver(), new DerbyDriver())) {
            this.driver = d;
            d.open();
            this.ui = new ComponentTestSupport.UiContext(d);
            try {
                if ("h2".equals(d.id()) || "hsqldb".equals(d.id()) || "derby".equals(d.id())) {
                    this.ensureProcedureGroupLoaded();
                }
                this.runScenarios(d, matrix);
            } finally {
                this.ui = null;
                this.cleanup();
                d.close();
                this.driver = null;
            }
        }
        System.out.println(matrix.render());
        assertFalse("函数过程生命周期矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }

    @Test
    public void h2ProcedureLifecycleMatrix() throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        this.driver = new H2Driver();
        this.driver.open();
        this.ui = new ComponentTestSupport.UiContext(this.driver);
        try {
            this.ensureProcedureGroupLoaded();
            this.runProcedureScenarios(this.driver, matrix);
        } finally {
            this.ui = null;
            this.cleanup();
            this.driver.close();
            this.driver = null;
        }
        System.out.println(matrix.render());
        assertFalse("H2 过程生命周期矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }

    private void runScenarios(DbDriver d, CoverageMatrix matrix) {
        if ("hsqldb".equals(d.id())) {
            this.runHsqldbScenarios(d, matrix);
            return;
        }
        if (!"h2".equals(d.id()) && !"derby".equals(d.id())) {
            for (String scenario : List.of("function-create-and-call", "function-alter-content",
                    "function-clone", "function-rename", "function-drop",
                    "procedure-create", "procedure-alter", "procedure-clone",
                    "procedure-rename", "procedure-drop")) {
                ScenarioAssert.skip(d, matrix, scenario, "capability", "方言不支持持久化函数/过程对象");
            }
            return;
        }

        ScenarioAssert.check(d, matrix, "function-create-and-call", "设计页新建函数并可直接调用", () -> {
            this.createFunction(FUNC, 1);
            assertTrue("新建函数未回读", this.function(FUNC) != null);
            ScenarioAssert.equals(1L, this.callFunction(FUNC), "函数调用结果不正确");
        });

        ScenarioAssert.check(d, matrix, "function-alter-content", "设计页修改函数定义后返回值变化", () -> {
            DBFunction before = this.function(FUNC);
            assertTrue("改函数前不存在", before != null);
            DBFunction temp = this.newRoutine(FUNC, 2);
            ((ShellFunctionTarget) this.ui.scopeItem).designAlertFunction(temp);
            ScenarioAssert.equals(2L, this.callFunction(FUNC), "改函数后返回值未变化");
        });

        ScenarioAssert.check(d, matrix, "function-ui-menu-wiring", "函数树节点包含设计/重命名/删除/克隆入口", () -> {
            List<javafx.scene.control.MenuItem> items = runOnFx(() -> {
                TestFunctionTreeItem item = new TestFunctionTreeItem(
                        this.function(FUNC), this.ui.treeView);
                return new ArrayList<>(item.getMenuItems());
            });
            assertTrue("函数节点菜单为空", items != null && items.size() >= 4);
        });

        ScenarioAssert.check(d, matrix, "function-clone", "树节点菜单调用的克隆能力", () -> {
            ((DBClient) this.ui.scopeItem.client()).cloneFunction(
                    new DBRenameParam(null, this.schema(d), FUNC, FUNC_CLONE));
            assertTrue("克隆函数未回读", this.function(FUNC_CLONE) != null);
            ScenarioAssert.equals(2L, this.callFunction(FUNC_CLONE), "克隆函数定义不正确");
        });

        ScenarioAssert.check(d, matrix, "function-rename", "树节点菜单调用的重命名能力", () -> {
            this.functionTreeItem(FUNC).renameObjectUnchecked(FUNC, FUNC_RENAME);
            assertTrue("重命名后旧函数仍存在", this.function(FUNC) == null);
            assertTrue("重命名后新函数不存在", this.function(FUNC_RENAME) != null);
        });

        ScenarioAssert.check(d, matrix, "function-drop", "树节点菜单调用的删除能力", () -> {
            this.functionTreeItem(FUNC_RENAME).dropObjectUnchecked();
            assertTrue("删除后函数仍存在", this.function(FUNC_RENAME) == null);
        });

        this.runProcedureScenarios(d, matrix);
    }

    private void runProcedureScenarios(DbDriver d, CoverageMatrix matrix) {
        DBClient client = (DBClient) this.ui.scopeItem.client();
        ScenarioAssert.check(d, matrix, "procedure-create", "设计页新建过程落库并回读为 PROCEDURE", () -> {
            this.createProcedure(PROC);
            DBProcedure created = this.procedure(PROC);
            assertTrue("新建过程未回读", created != null);
            assertTrue("新建过程类型不正确", created instanceof DBProcedure);
            runOnFx(() -> {
                Object child = ((ShellProcedureTarget) this.ui.scopeItem).getProcedureTypeChild();
                assertTrue("过程分组节点不存在", child instanceof ShellDBProceduresTreeItem);
                ShellDBProceduresTreeItem<?> group = (ShellDBProceduresTreeItem<?>) child;
                assertTrue("新建过程未即时挂到过程分组", group.richChildren().stream()
                        .anyMatch(item -> item.getValue() instanceof RichTreeItemValue value
                                && PROC.equalsIgnoreCase(value.name())));
                return null;
            });
        });

        ScenarioAssert.check(d, matrix, "procedure-alter", "设计页修改过程定义后回读变化", () -> {
            DBProcedure temp = this.newProcedure(PROC, 2);
            if ("h2".equals(d.id())) {
                ((H2Routine) temp).setDefinition("void run(int a) { }");
            }
            ((ShellProcedureTarget) this.ui.scopeItem).designAlertProcedure(temp);
            DBProcedure altered = this.procedure(PROC);
            assertTrue("修改后的过程未回读", altered != null);
            if ("derby".equals(d.id())) {
                assertTrue("修改后的外部方法未生效", ((DerbyRoutine) altered).getExternalName().contains("noop2"));
            } else {
                assertTrue("修改后的定义未生效", ((H2Routine) altered).getDefinition().contains("int a"));
            }
        });

        ScenarioAssert.check(d, matrix, "procedure-clone", "客户端克隆能力生成新过程", () -> {
            client.cloneProcedure(new DBRenameParam(null, this.schema(d), PROC, PROC_CLONE));
            assertTrue("克隆过程未回读", this.procedure(PROC_CLONE) != null);
        });

        ScenarioAssert.check(d, matrix, "procedure-rename", "客户端重命名能力换名", () -> {
            client.renameProcedure(new DBRenameParam(null, this.schema(d), PROC, PROC_RENAME));
            assertTrue("重命名后旧过程仍存在", this.procedure(PROC) == null);
            assertTrue("重命名后新过程不存在", this.procedure(PROC_RENAME) != null);
        });

        ScenarioAssert.check(d, matrix, "procedure-drop", "客户端删除能力移除过程", () -> {
            try {
                client.dropProcedure(this.procedure(PROC_RENAME));
            } catch (Exception ex) {
                throw rethrow(ex);
            }
            assertTrue("删除后过程仍存在", this.procedure(PROC_RENAME) == null);
        });
    }

    private void runHsqldbScenarios(DbDriver d, CoverageMatrix matrix) {
        DBClient client = (DBClient) this.ui.scopeItem.client();
        ScenarioAssert.check(d, matrix, "function-create-and-call", "设计页新建函数并可直接调用", () -> {
            ((ShellFunctionTarget) this.ui.scopeItem).designCreateFunction(
                    (DBFunction) this.newHsqldbFunction(FUNC, 1));
            assertTrue("新建函数未回读", this.function(FUNC) != null);
            HsqldbRoutine loaded = (HsqldbRoutine) this.function(FUNC);
            assertTrue("确定性选项未回读", loaded.isDeterministic());
            ScenarioAssert.equals("CONTAINS SQL", loaded.getDataAccess(), "数据访问特征回读");
            ScenarioAssert.equals(1L, this.callHsqldbFunction(FUNC), "函数调用结果不正确");
        });

        ScenarioAssert.check(d, matrix, "function-alter-content", "设计页修改函数定义后返回值变化", () -> {
            DBFunction temp = (DBFunction) this.newHsqldbFunction(FUNC, 2);
            ((ShellFunctionTarget) this.ui.scopeItem).designAlertFunction(temp);
            ScenarioAssert.equals(2L, this.callHsqldbFunction(FUNC), "改函数后返回值未变化");
        });

        ScenarioAssert.check(d, matrix, "function-default-template", "设计页默认函数模板可直接创建", () -> {
            ShellFunctionTarget target = (ShellFunctionTarget) this.ui.scopeItem;
            HsqldbRoutine routine = this.newHsqldbFunction(FUNC_TEMPLATE,
                    target.newFunctionDefinition(), "INTEGER", null);
            target.designCreateFunction((DBFunction) routine);
            assertTrue("默认模板函数未回读", this.function(FUNC_TEMPLATE) != null);
        });

        ScenarioAssert.check(d, matrix, "function-params-unquoted-ref", "小写参数在函数体内未加引号引用可创建并调用", () -> {
            ShellHsqldbClient hsqldbClient = (ShellHsqldbClient) this.ui.scopeItem.client();
            List<HsqldbRoutineParam> params = new ArrayList<>();
            HsqldbRoutineParam a = new HsqldbRoutineParam();
            a.setDbClient(hsqldbClient);
            a.setName("a");
            a.setMode("IN");
            a.setType("INTEGER");
            a.setFunctionParam(true);
            a.setPosition(1);
            params.add(a);
            HsqldbRoutineParam v = new HsqldbRoutineParam();
            v.setDbClient(hsqldbClient);
            v.setName("v");
            v.setMode("IN");
            v.setType("INTEGER");
            v.setFunctionParam(true);
            v.setPosition(2);
            params.add(v);
            ShellFunctionTarget target = (ShellFunctionTarget) this.ui.scopeItem;
            target.designCreateFunction((DBFunction) this.newHsqldbFunction(FUNC_ARGS,
                    "RETURN a + v;", "INTEGER", params));
            Object result = scalar(this.driver,
                    "SELECT \"PUBLIC\".\"" + FUNC_ARGS + "\"(2, 3) AS \"V\" FROM (VALUES(0))");
            ScenarioAssert.equals(5, ((Number) result).intValue(), "函数体内未加引号的小写参数引用未命中参数");
        });

        ScenarioAssert.check(d, matrix, "procedure-default-template", "设计页默认过程模板可直接创建", () -> {
            ShellProcedureTarget target = (ShellProcedureTarget) this.ui.scopeItem;
            HsqldbRoutine routine = new HsqldbRoutine();
            routine.setName(PROC_TEMPLATE);
            routine.setSchema("PUBLIC");
            routine.setType("PROCEDURE");
            routine.setDefinition(target.newProcedureDefinition());
            routine.setDataAccess("MODIFIES SQL DATA");
            routine.setParams(new ArrayList<>());
            target.designCreateProcedure((DBProcedure) routine);
            assertTrue("默认模板过程未回读", this.procedure(PROC_TEMPLATE) != null);
        });

        ScenarioAssert.check(d, matrix, "function-ui-menu-wiring", "函数树节点包含设计/重命名/删除/克隆入口", () -> {
            List<javafx.scene.control.MenuItem> items = runOnFx(() -> {
                TestFunctionTreeItem item = new TestFunctionTreeItem(
                        this.function(FUNC), this.ui.treeView);
                return new ArrayList<>(item.getMenuItems());
            });
            assertTrue("函数节点菜单为空", items != null && items.size() >= 4);
        });

        ScenarioAssert.check(d, matrix, "function-show-create", "函数定义预览包含 SQL/PSM 主体", () -> {
            String sql = client.showCreateFunction(this.function(FUNC));
            assertTrue("函数定义预览为空", sql != null && sql.contains("CREATE FUNCTION"));
            assertTrue("函数定义预览缺少返回类型", sql.contains("RETURNS INTEGER"));
        });

        ScenarioAssert.check(d, matrix, "function-clone", "树节点菜单调用的克隆能力", () -> {
            client.cloneFunction(new DBRenameParam(null, "PUBLIC", FUNC, FUNC_CLONE));
            assertTrue("克隆函数未回读", this.function(FUNC_CLONE) != null);
            ScenarioAssert.equals(2L, this.callHsqldbFunction(FUNC_CLONE), "克隆函数定义不正确");
        });

        ScenarioAssert.check(d, matrix, "function-rename", "树节点菜单调用的重命名能力", () -> {
            this.functionTreeItem(FUNC).renameObjectUnchecked(FUNC, FUNC_RENAME);
            assertTrue("重命名后旧函数仍存在", this.function(FUNC) == null);
            assertTrue("重命名后新函数不存在", this.function(FUNC_RENAME) != null);
            ScenarioAssert.equals(2L, this.callHsqldbFunction(FUNC_RENAME), "重命名函数结果不正确");
        });

        ScenarioAssert.check(d, matrix, "function-drop", "树节点菜单调用的删除能力", () -> {
            this.functionTreeItem(FUNC_RENAME).dropObjectUnchecked();
            assertTrue("删除后函数仍存在", this.function(FUNC_RENAME) == null);
        });

        ScenarioAssert.check(d, matrix, "procedure-create", "设计页新建过程落库并回读参数", () -> {
            ShellProcedureTarget target = (ShellProcedureTarget) this.ui.scopeItem;
            target.designCreateProcedure((DBProcedure) this.newHsqldbProcedure(PROC, 7));
            DBProcedure created = this.procedure(PROC);
            assertTrue("新建过程未回读", created != null);
            HsqldbRoutine routine = (HsqldbRoutine) created;
            assertTrue("新建过程类型不正确", routine.isProcedure());
            assertTrue("过程参数未回读", routine.getParams() != null && routine.getParams().size() == 2);
            assertTrue("过程 OUT 参数模式未回读", routine.getParams().stream()
                    .anyMatch(param -> "OUT".equalsIgnoreCase(param.getMode())));
            assertTrue("过程定义缺失", routine.getBody() != null && routine.getBody().contains("SET"));
        });

        ScenarioAssert.check(d, matrix, "procedure-alter", "设计页修改过程定义后回读变化", () -> {
            HsqldbRoutine temp = this.newHsqldbProcedure(PROC, 42);
            ((ShellProcedureTarget) this.ui.scopeItem).designAlertProcedure(temp);
            DBProcedure altered = this.procedure(PROC);
            assertTrue("修改后的过程未回读", altered != null);
            assertTrue("修改后的定义未生效", ((HsqldbRoutine) altered).getBody().contains("42"));
        });

        ScenarioAssert.check(d, matrix, "procedure-clone", "客户端克隆能力生成新过程", () -> {
            client.cloneProcedure(new DBRenameParam(null, "PUBLIC", PROC, PROC_CLONE));
            assertTrue("克隆过程未回读", this.procedure(PROC_CLONE) != null);
        });

        ScenarioAssert.check(d, matrix, "procedure-rename", "客户端重命名能力换名", () -> {
            client.renameProcedure(new DBRenameParam(null, "PUBLIC", PROC, PROC_RENAME));
            assertTrue("重命名后旧过程仍存在", this.procedure(PROC) == null);
            assertTrue("重命名后新过程不存在", this.procedure(PROC_RENAME) != null);
        });

        ScenarioAssert.check(d, matrix, "procedure-drop", "客户端删除能力移除过程", () -> {
            try {
                client.dropProcedure(this.procedure(PROC_RENAME));
            } catch (Exception ex) {
                throw rethrow(ex);
            }
            assertTrue("删除后过程仍存在", this.procedure(PROC_RENAME) == null);
        });
    }

    private HsqldbRoutine newHsqldbFunction(String name, int value) {
        return this.newHsqldbFunction(name, "RETURN " + value, "INTEGER", null);
    }

    private HsqldbRoutine newHsqldbFunction(String name, String definition, String returnType,
                                            List<HsqldbRoutineParam> params) {
        ShellHsqldbClient client = (ShellHsqldbClient) this.ui.scopeItem.client();
        HsqldbRoutine routine = new HsqldbRoutine();
        routine.setName(name);
        routine.setSchema("PUBLIC");
        routine.setType("FUNCTION");
        routine.setDefinition(definition);
        routine.setDataAccess("CONTAINS SQL");
        routine.setDeterministic(true);
        if (params != null) {
            routine.setParams(params);
        }
        HsqldbRoutineParam returnParam = new HsqldbRoutineParam();
        returnParam.setDbClient(client);
        returnParam.setReturnParam(true);
        returnParam.setFunctionParam(true);
        returnParam.setType(returnType);
        routine.setReturnParam(returnParam);
        return routine;
    }

    private HsqldbRoutine newHsqldbProcedure(String name, int value) {
        ShellHsqldbClient client = (ShellHsqldbClient) this.ui.scopeItem.client();
        HsqldbRoutine routine = new HsqldbRoutine();
        routine.setName(name);
        routine.setSchema("PUBLIC");
        routine.setType("PROCEDURE");
        routine.setDataAccess("MODIFIES SQL DATA");
        routine.setDefinition("SET \"Y\" = " + value + ";");
        List<HsqldbRoutineParam> params = new ArrayList<>();
        HsqldbRoutineParam input = new HsqldbRoutineParam();
        input.setDbClient(client);
        input.setName("X");
        input.setMode("IN");
        input.setType("INTEGER");
        input.setFunctionParam(false);
        input.setPosition(1);
        params.add(input);
        HsqldbRoutineParam output = new HsqldbRoutineParam();
        output.setDbClient(client);
        output.setName("Y");
        output.setMode("OUT");
        output.setType("INTEGER");
        output.setFunctionParam(false);
        output.setPosition(2);
        params.add(output);
        routine.setParams(params);
        return routine;
    }

    private long callHsqldbFunction(String name) {
        Object value = scalar(this.driver, "SELECT \"PUBLIC\".\"" + name + "\"() AS \"V\" FROM (VALUES(0))");
        return ((Number) value).longValue();
    }

    private String schema(DbDriver d) {
        return "derby".equals(d.id()) ? d.schema() : "PUBLIC";
    }

    private DBFunction newRoutine(String name, int value) {
        if ("derby".equals(this.driver.id())) {
            DerbyRoutine routine = new DerbyRoutine();
            routine.setSchema(this.schema(this.driver));
            routine.setName(name);
            routine.setType("FUNCTION");
            routine.setDataType("INTEGER");
            routine.setDeterministic(true);
            routine.setExternalName("cn.oyzh.easyshell.derby.DerbyRoutineFunctions."
                    + (value == 2 ? "two" : "one"));
            return routine;
        }
        H2Routine routine = new H2Routine();
        routine.setName(name);
        routine.setSchema("PUBLIC");
        routine.setDefinition("public static int value() { return " + value + "; }");
        return routine;
    }

    private DBProcedure newProcedure(String name) {
        return this.newProcedure(name, 0);
    }

    private DBProcedure newProcedure(String name, int value) {
        if ("derby".equals(this.driver.id())) {
            DerbyRoutine procedure = new DerbyRoutine();
            procedure.setSchema(this.schema(this.driver));
            procedure.setName(name);
            procedure.setType("PROCEDURE");
            procedure.setExternalName("cn.oyzh.easyshell.derby.DerbyRoutineFunctions."
                    + (value == 2 ? "noop2" : "noop"));
            return procedure;
        }
        H2Routine procedure = (H2Routine) this.newRoutine(name, 0);
        procedure.setType("PROCEDURE");
        procedure.setDefinition("void run() { }");
        return procedure;
    }

    private void ensureProcedureGroupLoaded() throws InterruptedException {
        runOnFx(() -> {
            this.ui.scopeItem.loadChild();
            return null;
        });
        for (int index = 0; index < 100; index++) {
            Object group = runOnFx(() -> ((ShellProcedureTarget) this.ui.scopeItem).getProcedureTypeChild());
            if (group != null) {
                return;
            }
            Thread.sleep(20);
        }
        throw new AssertionError("H2 过程分组节点未加载");
    }

    private void createFunction(String name, int value) {
        ((ShellFunctionTarget) this.ui.scopeItem).designCreateFunction(this.newRoutine(name, value));
    }

    private void createProcedure(String name) {
        ShellProcedureTarget target = (ShellProcedureTarget) this.ui.scopeItem;
        target.designCreateProcedure(this.newProcedure(name));
        target.addProcedureNode(target.designSelectProcedure(name));
    }

    private DBFunction function(String name) {
        return ((DBClient) this.ui.scopeItem.client()).selectFunction(
                new DBFunctionSelectParam(null, this.schema(this.driver), name));
    }

    private DBProcedure procedure(String name) {
        return ((DBClient) this.ui.scopeItem.client()).selectProcedure(
                new DBProcedureSelectParam(null, this.schema(this.driver), name));
    }

    private long callFunction(String name) {
        String schema = this.schema(this.driver);
        Object value;
        if ("derby".equals(this.driver.id())) {
            value = scalar(this.driver, "SELECT \"" + schema + "\".\"" + name
                    + "\"() AS \"V\" FROM SYSIBM.SYSDUMMY1");
        } else {
            value = scalar(this.driver, "SELECT \"PUBLIC\".\"" + name + "\"() AS \"V\"");
        }
        return ((Number) value).longValue();
    }

    private FunctionTreeHandle functionTreeItem(String name) {
        return runOnFx(() -> {
            TestFunctionTreeItem item = new TestFunctionTreeItem(
                    this.function(name), this.ui.treeView);
            return new FunctionTreeHandle(item);
        });
    }

    private static final class FunctionTreeHandle {
        private final TestFunctionTreeItem item;

        private FunctionTreeHandle(TestFunctionTreeItem item) {
            this.item = item;
        }

        private void renameObjectUnchecked(String oldName, String newName) {
            try {
                this.item.uiRename(oldName, newName);
            } catch (Exception ex) {
                throw rethrow(ex);
            }
        }

        private void dropObjectUnchecked() {
            try {
                this.item.uiDrop();
            } catch (Exception ex) {
                throw rethrow(ex);
            }
        }
    }

    private static final class TestFunctionTreeItem extends ShellDBFunctionTreeItem {
        private TestFunctionTreeItem(DBFunction function,
                                     RichTreeView treeView) {
            super(function, treeView);
        }

        private void uiRename(String oldName, String newName) throws Exception {
            this.renameObject(oldName, newName);
        }

        private void uiDrop() throws Exception {
            this.dropObject();
        }
    }

    private void cleanup() {
        DbDriver d = this.driver;
        if (d == null) {
            return;
        }
        for (String name : List.of(FUNC, FUNC_RENAME, FUNC_CLONE, PROC, PROC_RENAME, PROC_CLONE,
                FUNC_TEMPLATE, FUNC_ARGS, PROC_TEMPLATE)) {
            try {
                if ("hsqldb".equals(d.id())) {
                    d.execute("DROP PROCEDURE IF EXISTS \"PUBLIC\".\"" + name + "\"");
                    d.execute("DROP FUNCTION IF EXISTS \"PUBLIC\".\"" + name + "\"");
                } else if ("derby".equals(d.id())) {
                    try {
                        d.execute("DROP FUNCTION \"" + d.schema() + "\".\"" + name + "\"");
                    } catch (Exception ignored) {
                        d.execute("DROP PROCEDURE \"" + d.schema() + "\".\"" + name + "\"");
                    }
                } else {
                    d.execute("DROP ALIAS IF EXISTS \"" + name + "\"");
                }
            } catch (Exception ignored) {
                // 对象不存在时忽略
            }
        }
    }
}
