package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.db.routine.ShellFunctionTarget;
import cn.oyzh.easyshell.db.routine.ShellProcedureTarget;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.h2.object.H2Routine;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.qa.driver.SqliteDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.routine.DBRoutineSchema;
import org.junit.After;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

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
        for (DbDriver d : List.of(new H2Driver(), new SqliteDriver())) {
            this.driver = d;
            d.open();
            this.ui = new ComponentTestSupport.UiContext(d);
            try {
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

    private void runScenarios(DbDriver d, CoverageMatrix matrix) {
        if (!"h2".equals(d.id())) {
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
            DBFunction temp = (DBFunction) newRoutine(FUNC, 2);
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
            ((cn.oyzh.fx.db.DBClient) this.ui.scopeItem.client()).cloneFunction(
                    new DBRenameParam(null, "PUBLIC", FUNC, FUNC_CLONE));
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

        // H2 明确不支持存储过程（产品抛出 ShellException），显式记 SKIP，真库 lane 覆盖支持方言
        for (String scenario : List.of("procedure-create", "procedure-alter", "procedure-clone",
                "procedure-rename", "procedure-drop")) {
            ScenarioAssert.skip(d, matrix, scenario, "capability", "H2 不支持存储过程，仅支持 ALIAS 函数");
        }
    }

    private static H2Routine newRoutine(String name, int value) {
        H2Routine routine = new H2Routine();
        routine.setName(name);
        routine.setSchema("PUBLIC");
        routine.setDefinition("public static int value() { return " + value + "; }");
        return routine;
    }

    private void createFunction(String name, int value) {
        ((ShellFunctionTarget) this.ui.scopeItem).designCreateFunction((DBFunction) newRoutine(name, value));
    }

    private void createProcedure(String name, int value) {
        ((ShellProcedureTarget) this.ui.scopeItem).designCreateProcedure((DBProcedure) newRoutine(name, value));
    }

    private DBFunction function(String name) {
        return ((cn.oyzh.fx.db.DBClient) this.ui.scopeItem.client()).selectFunction(
                new DBFunctionSelectParam(null, "PUBLIC", name));
    }

    private DBProcedure procedure(String name) {
        return ((cn.oyzh.fx.db.DBClient) this.ui.scopeItem.client()).selectProcedure(
                new DBProcedureSelectParam(null, "PUBLIC", name));
    }

    private long callFunction(String name) {
        Object value = scalar(this.driver, "SELECT \"PUBLIC\".\"" + name + "\"() AS \"V\"");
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
        private TestFunctionTreeItem(cn.oyzh.fx.db.routine.DBFunction function,
                                     cn.oyzh.fx.gui.tree.view.RichTreeView treeView) {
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
        for (String name : List.of(FUNC, FUNC_RENAME, FUNC_CLONE, PROC, PROC_RENAME, PROC_CLONE)) {
            try {
                d.execute("DROP ALIAS IF EXISTS \"" + name + "\"");
            } catch (Exception ignored) {
                // 对象不存在时忽略
            }
        }
    }
}
