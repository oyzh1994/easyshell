package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.derby.ShellDerbyClient;
import cn.oyzh.easyshell.derby.object.DerbyView;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.h2.object.H2View;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.hsqldb.object.HsqldbView;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.DerbyDriver;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.qa.driver.HsqldbDriver;
import cn.oyzh.easyshell.qa.driver.SqliteDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlite.object.SQLiteView;
import cn.oyzh.easyshell.tabs.db.view.ShellDBViewDesignTab;
import cn.oyzh.easyshell.tabs.db.view.ShellDBViewDesignTabController;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.derby.view.ShellDerbyViewTreeItem;
import cn.oyzh.easyshell.trees.h2.view.ShellH2ViewTreeItem;
import cn.oyzh.easyshell.trees.hsqldb.view.ShellHsqldbViewTreeItem;
import cn.oyzh.easyshell.trees.sqlite.view.ShellSqliteViewTreeItem;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import org.junit.After;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import cn.oyzh.easyshell.db.view.ShellViewTarget;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.count;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.getField;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.invoke;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.rethrow;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.scalar;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.setField;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 组件生命周期矩阵 · 视图对象。
 *
 * <p>UI 设计页负责新增与编辑定义，树节点负责重命名、克隆与删除；
 * 每个场景用视图查询的行数和列值验证定义真正生效。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class ViewLifecycleMatrixTest {

    private static final String BASE = "QA_VIEW_BASE";
    private static final String VIEW = "QA_COMP_VIEW";
    private static final String RENAMED = "QA_COMP_VIEW_RENAMED";
    private static final String CLONE = "QA_COMP_VIEW_CLONE";
    private static final String CREATED = "QA_COMP_VIEW_CREATED";
    private static final String DEFINITION =
            "SELECT \"ID\", \"NAME\" FROM \"" + BASE + "\" WHERE \"ID\" >= 1";
    private static final String ALTERED_DEFINITION =
            "SELECT \"ID\", \"NAME\" FROM \"" + BASE + "\" WHERE \"ID\" = 2";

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
    public void viewLifecycleMatrix() throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        for (DbDriver d : List.of(new H2Driver(), new SqliteDriver(), new HsqldbDriver(), new DerbyDriver())) {
            this.driver = d;
            d.open();
            this.cleanup();
            this.prepareBase(d);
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
        assertFalse("视图生命周期矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }

    private void runScenarios(DbDriver d, CoverageMatrix matrix) throws Throwable {
        String id = d.id();

        ScenarioAssert.check(d, matrix, "view-create-from-design", "设计页新建视图并查询到数据", () -> {
            this.createFromDesignUnchecked(CREATED, DEFINITION);
            assertTrue("设计页新建视图未落库", this.viewExists(d, CREATED));
            ScenarioAssert.equals(3L, count(d, CREATED), "新建视图行数不正确");
            ScenarioAssert.equals("中文-view",
                    scalar(d, "SELECT \"NAME\" AS \"V\" FROM \"" + CREATED + "\" WHERE \"ID\"=1"),
                    "新建视图列值不正确");
        });

        ScenarioAssert.check(d, matrix, "view-ui-menu-wiring", "视图树节点包含设计/重命名/删除/克隆入口", () -> {
            ViewHandle handle = this.viewHandle(CREATED, "QA_UNUSED_CLONE");
            List<javafx.scene.control.MenuItem> items = runOnFx(handle::getMenuItems);
            assertTrue("视图节点菜单为空", items != null && items.size() >= 4);
        });

        ScenarioAssert.check(d, matrix, "view-clone", "树节点克隆视图保留定义与数据", () -> {
            ViewHandle handle = this.viewHandle(CREATED, CLONE);
            runOnFx(() -> {
                handle.uiClone();
                return null;
            });
            assertTrue("克隆视图未落库", this.viewExists(d, CLONE));
            ScenarioAssert.equals(3L, count(d, CLONE), "克隆视图行数不一致");
            ScenarioAssert.equals("中文-view",
                    scalar(d, "SELECT \"NAME\" AS \"V\" FROM \"" + CLONE + "\" WHERE \"ID\"=1"),
                    "克隆视图列值不一致");
        });

        ScenarioAssert.check(d, matrix, "view-alter-content-from-design", "设计页修改视图定义并生效", () -> {
            this.alterFromDesignUnchecked(CREATED, ALTERED_DEFINITION);
            ScenarioAssert.equals(1L, count(d, CREATED), "改视图定义后行数未变化");
            ScenarioAssert.equals(0L,
                    ((Number) scalar(d, "SELECT COUNT(*) AS \"V\" FROM \"" + CREATED + "\" WHERE \"ID\"=1")).longValue(),
                    "改视图定义后旧行仍可见");
            ScenarioAssert.equals("second",
                    scalar(d, "SELECT \"NAME\" AS \"V\" FROM \"" + CREATED + "\" WHERE \"ID\"=2"),
                    "改视图定义后新行不可见");
        });

        ScenarioAssert.check(d, matrix, "view-invalid-definition-keeps-old", "错误定义被拒绝且旧视图仍可查询", () -> {
            // SQLite 允许视图引用不存在的表，必须用语法错误定义才能在 CREATE 阶段被拒绝。
            String invalid = "SELECT \"ID\", \"NAME\" FROM \"QA_VIEW_BASE\" WHERE";
            boolean rejected = false;
            try {
                this.alterFromDesignUnchecked(CREATED, invalid);
            } catch (Throwable expected) {
                rejected = true;
            }
            assertTrue("错误视图定义不应保存成功", rejected);
            assertTrue("错误定义后旧视图丢失", this.viewExists(d, CREATED));
            ScenarioAssert.equals(1L, count(d, CREATED), "错误定义后旧视图行数变化");
        });

        ScenarioAssert.check(d, matrix, "view-retry-valid-definition", "错误定义后仍可正常修改视图", () -> {
            this.alterFromDesignUnchecked(CREATED, ALTERED_DEFINITION);
            ScenarioAssert.equals(1L, count(d, CREATED), "重试修改后视图行数变化");
        });

        ScenarioAssert.check(d, matrix, "view-rename", "树节点重命名视图后查询正常", () -> {
            ViewHandle handle = this.viewHandle(CREATED, RENAMED);
            runOnFx(() -> {
                handle.uiRename(CREATED, RENAMED);
                return null;
            });
            assertFalse("重命名后旧视图仍存在", this.viewExists(d, CREATED));
            assertTrue("重命名后新视图不存在", this.viewExists(d, RENAMED));
            ScenarioAssert.equals(1L, count(d, RENAMED), "重命名后行数变化");
        });

        ScenarioAssert.check(d, matrix, "view-drop", "树节点删除视图后目录与查询都消失", () -> {
            ViewHandle handle = this.viewHandle(RENAMED, "QA_UNUSED_DROP");
            runOnFx(() -> {
                handle.uiDrop();
                return null;
            });
            assertFalse("删除后视图仍存在", this.viewExists(d, RENAMED));
        });
    }

    private void prepareBase(DbDriver d) {
        d.execute("CREATE TABLE \"" + BASE + "\" (\"ID\" INT PRIMARY KEY, \"NAME\" VARCHAR(60))");
        d.execute("INSERT INTO \"" + BASE + "\" (\"ID\", \"NAME\") VALUES "
                + "(1, '中文-view'), (2, 'second'), (3, 'third')");
    }

    private void cleanup() {
        DbDriver d = this.driver;
        if (d == null) {
            return;
        }
        for (String name : List.of(VIEW, RENAMED, CLONE, CREATED, BASE)) {
            try {
                if (this.viewExists(d, name)) {
                    d.execute("DROP VIEW \"" + name + "\"");
                }
            } catch (Exception ignored) {
                // 不是视图时交由下面的 DROP TABLE 处理
            }
            d.dropTableIfExists(name);
        }
    }

    private boolean viewExists(DbDriver d, String name) {
        if ("h2".equals(d.id())) {
            return ((ShellH2Client) d.client()).selectView(
                    ((ShellH2Client) d.client()).viewParam(null, "PUBLIC", name)) != null;
        }
        if ("hsqldb".equals(d.id())) {
            return ((ShellHsqldbClient) d.client()).selectView(
                    ((ShellHsqldbClient) d.client()).viewParam(null, "PUBLIC", name)) != null;
        }
        if ("derby".equals(d.id())) {
            return ((ShellDerbyClient) d.client()).selectView(
                    ((ShellDerbyClient) d.client()).viewParam(null, "APP", name)) != null;
        }
        return ((ShellSqliteClient) d.client()).selectView(
                ((ShellSqliteClient) d.client()).viewParam("main", null, name)) != null;
    }

    private void createFromDesignUnchecked(String name, String definition) {
        try {
            this.editFromDesign(null, name, definition);
        } catch (Throwable ex) {
            throw rethrow(ex);
        }
    }

    private void alterFromDesignUnchecked(String name, String definition) {
        try {
            this.editFromDesign(name, name, definition);
        } catch (Throwable ex) {
            throw rethrow(ex);
        }
    }

    /** viewName 为空表示新建；否则加载已有视图并修改定义。 */
    private void editFromDesign(String existingName, String targetName, String definition) throws Throwable {
        AtomicReference<ShellDBViewDesignTabController> ref = new AtomicReference<>();
        runOnFx(() -> {
            TestableViewTab tab = new TestableViewTab();
            tab.loadForTest();
            ShellDBViewDesignTabController controller = tab.controllerForTest();
            setField(controller, "target", this.ui.scopeItem);
            DBView view = (DBView) ((ShellViewTarget) this.ui.scopeItem).newView();
            view.setName(targetName);
            setField(controller, "view", view);
            setField(controller, "newData", existingName == null);
            setField(controller, "viewName", targetName);
            ref.set(controller);
            return null;
        });
        AtomicReference<Throwable> error = new AtomicReference<>();
        Thread loader = new Thread(() -> {
            try {
                invoke(ref.get(), "doInit");
            } catch (Throwable ex) {
                error.set(ex);
            }
        }, "component-view-design-init");
        loader.start();
        loader.join(30_000);
        assertFalse("视图设计页初始化线程超时", loader.isAlive());
        if (error.get() != null) {
            throw error.get();
        }

        DBView temp = runOnFx(() -> {
            Object editor = getField(ref.get(), "definition");
            invoke(editor, "text", definition);
            return (DBView) invoke(ref.get(), "tempData");
        });
        temp.setName(targetName);
        runOnFx(() -> {
            ShellViewTarget target =
                    (ShellViewTarget) this.ui.scopeItem;
            if (existingName == null) {
                target.designCreateView(temp);
            } else {
                target.designAlertView(temp);
            }
            return null;
        });
    }

    private ViewHandle viewHandle(String name, String cloneName) {
        AtomicReference<ViewHandle> ref = new AtomicReference<>();
        runOnFx(() -> {
            if ("h2".equals(this.driver.id())) {
                H2View view = ((ShellH2Client) this.driver.client()).selectView(
                        ((ShellH2Client) this.driver.client()).viewParam(null, "PUBLIC", name));
                TestH2ViewTreeItem item = new TestH2ViewTreeItem(view, this.ui.treeView, cloneName);
                this.ui.scopeItem.addChild(item);
                ref.set(new ViewHandle(item));
            } else if ("hsqldb".equals(this.driver.id())) {
                HsqldbView view = ((ShellHsqldbClient) this.driver.client()).selectView(
                        ((ShellHsqldbClient) this.driver.client()).viewParam(null, "PUBLIC", name));
                TestHsqldbViewTreeItem item = new TestHsqldbViewTreeItem(view, this.ui.treeView, cloneName);
                this.ui.scopeItem.addChild(item);
                ref.set(new ViewHandle(item));
            } else if ("derby".equals(this.driver.id())) {
                ShellDerbyClient client = (ShellDerbyClient) this.driver.client();
                DerbyView view = client.selectView(client.viewParam(null, "APP", name));
                TestDerbyViewTreeItem item = new TestDerbyViewTreeItem(view, this.ui.treeView, cloneName);
                this.ui.scopeItem.addChild(item);
                ref.set(new ViewHandle(item));
            } else {
                SQLiteView view = ((ShellSqliteClient) this.driver.client()).selectView(
                        ((ShellSqliteClient) this.driver.client()).viewParam("main", null, name));
                TestSqliteViewTreeItem item = new TestSqliteViewTreeItem(view, this.ui.treeView, cloneName);
                this.ui.scopeItem.addChild(item);
                ref.set(new ViewHandle(item));
            }
            return null;
        });
        return ref.get();
    }

    private interface ViewActions {
        void uiClone();

        void uiDrop();

        void uiRename(String oldName, String newName);
    }

    private static final class ViewHandle implements ViewActions {
        private final ViewActions delegate;
        private final ShellDBViewTreeItem item;

        private ViewHandle(ViewActions delegate) {
            this.delegate = delegate;
            this.item = (ShellDBViewTreeItem) delegate;
        }

        private List<javafx.scene.control.MenuItem> getMenuItems() {
            return new ArrayList<>(this.item.getMenuItems());
        }

        @Override
        public void uiClone() {
            this.delegate.uiClone();
        }

        @Override
        public void uiDrop() {
            this.delegate.uiDrop();
        }

        @Override
        public void uiRename(String oldName, String newName) {
            this.delegate.uiRename(oldName, newName);
        }
    }

    private static final class TestH2ViewTreeItem extends ShellH2ViewTreeItem implements ViewActions {
        private final String cloneName;

        private TestH2ViewTreeItem(H2View view, RichTreeView treeView, String cloneName) {
            super(view, treeView);
            this.cloneName = cloneName;
        }

        @Override
        protected String cloneName() {
            return this.cloneName;
        }

        @Override
        public void uiClone() {
            this.doCloneView();
        }

        @Override
        public void uiDrop() {
            this.dropObject();
        }

        @Override
        public void uiRename(String oldName, String newName) {
            this.renameObject(oldName, newName);
        }
    }

    private static final class TestHsqldbViewTreeItem extends ShellHsqldbViewTreeItem implements ViewActions {
        private final String cloneName;

        private TestHsqldbViewTreeItem(HsqldbView view, RichTreeView treeView, String cloneName) {
            super(view, treeView);
            this.cloneName = cloneName;
        }

        @Override
        protected String cloneName() {
            return this.cloneName;
        }

        @Override
        public void uiClone() {
            this.doCloneView();
        }

        @Override
        public void uiDrop() {
            this.dropObject();
        }

        @Override
        public void uiRename(String oldName, String newName) {
            this.renameObject(oldName, newName);
        }
    }

    private static final class TestDerbyViewTreeItem extends ShellDerbyViewTreeItem implements ViewActions {
        private final String cloneName;

        private TestDerbyViewTreeItem(DerbyView view, RichTreeView treeView, String cloneName) {
            super(view, treeView);
            this.cloneName = cloneName;
        }

        @Override
        protected String cloneName() {
            return this.cloneName;
        }

        @Override
        public void uiClone() {
            this.doCloneView();
        }

        @Override
        public void uiDrop() {
            this.dropObject();
        }

        @Override
        public void uiRename(String oldName, String newName) {
            this.renameObject(oldName, newName);
        }
    }

    private static final class TestSqliteViewTreeItem extends ShellSqliteViewTreeItem implements ViewActions {
        private final String cloneName;

        private TestSqliteViewTreeItem(SQLiteView view, RichTreeView treeView, String cloneName) {
            super(view, treeView);
            this.cloneName = cloneName;
        }

        @Override
        protected String cloneName() {
            return this.cloneName;
        }

        @Override
        public void uiClone() {
            this.doCloneView();
        }

        @Override
        public void uiDrop() {
            this.dropObject();
        }

        @Override
        public void uiRename(String oldName, String newName) {
            this.renameObject(oldName, newName);
        }
    }

    private static final class TestableViewTab extends ShellDBViewDesignTab {
        private void loadForTest() {
            this.loadContent();
        }

        private ShellDBViewDesignTabController controllerForTest() {
            return this.controller();
        }
    }
}
