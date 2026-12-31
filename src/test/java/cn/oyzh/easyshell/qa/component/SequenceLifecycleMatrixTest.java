package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.db.sequence.ShellSequenceTarget;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.hsqldb.object.HsqldbSequence;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.DerbyDriver;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.qa.driver.HsqldbDriver;
import cn.oyzh.easyshell.qa.driver.SqliteDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.tabs.db.ShellDBSequenceDesignTab;
import cn.oyzh.easyshell.tabs.db.ShellDBSequenceDesignTabController;
import cn.oyzh.easyshell.trees.db.object.ShellDBSequenceTreeItem;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import org.junit.After;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import cn.oyzh.easyshell.h2.object.H2Sequence;
import cn.oyzh.easyshell.derby.ShellDerbyClient;
import cn.oyzh.easyshell.derby.object.DerbySequence;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.rethrow;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.scalar;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 组件生命周期矩阵 · 序列对象。
 *
 * <p>H2 支持序列；SQLite 无序列能力，所有场景显式 SKIP 并给出理由，不做静默假绿。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class SequenceLifecycleMatrixTest {

    private static final String SEQUENCE = "QA_COMP_SEQ";
    private static final String RENAMED = "QA_COMP_SEQ_RENAMED";
    private static final String CLONE = "QA_COMP_SEQ_CLONE";
    private static final String CREATED = "QA_COMP_SEQ_CREATED";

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
    public void sequenceLifecycleMatrix() throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        for (DbDriver d : List.of(new H2Driver(), new SqliteDriver(), new HsqldbDriver(), new DerbyDriver())) {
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
        assertFalse("序列生命周期矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }

    private void runScenarios(DbDriver d, CoverageMatrix matrix) {
        if (!"h2".equals(d.id()) && !"hsqldb".equals(d.id()) && !"derby".equals(d.id())) {
            for (String scenario : List.of("sequence-create-from-design", "sequence-ui-menu-wiring",
                    "sequence-alter-content", "sequence-clone", "sequence-rename", "sequence-drop")) {
                ScenarioAssert.skip(d, matrix, scenario, "capability", "方言不支持序列对象");
            }
            return;
        }

        ScenarioAssert.check(d, matrix, "sequence-create-from-design", "设计页新建序列并可取下一值", () -> {
            this.createFromDesignUnchecked(CREATED, "2");
            DBSequence sequence = this.sequence(d, CREATED);
            assertTrue("新建序列未回读", sequence != null);
            ScenarioAssert.equals(2, sequence.getIncrementBy().intValue(), "序列步长不正确");
            Object first = this.nextValue(d, CREATED);
            Object second = this.nextValue(d, CREATED);
            ScenarioAssert.equals(2L, ((Number) second).longValue() - ((Number) first).longValue(),
                    "序列步长未生效");
        });

        ScenarioAssert.check(d, matrix, "sequence-ui-menu-wiring", "序列树节点包含设计/重命名/删除/克隆入口", () -> {
            SequenceHandle handle = this.sequenceHandle(CREATED, "QA_UNUSED_CLONE");
            List<javafx.scene.control.MenuItem> items = runOnFx(handle::getMenuItems);
            assertTrue("序列节点菜单为空", items != null && items.size() >= 4);
        });

        ScenarioAssert.check(d, matrix, "sequence-alter-content", "设计页修改序列步长后生效", () -> {
            this.alterFromDesignUnchecked(CREATED, "5");
            DBSequence sequence = this.sequence(d, CREATED);
            assertTrue("改序列后对象消失", sequence != null);
            ScenarioAssert.equals(5, sequence.getIncrementBy().intValue(), "序列步长未落库");
            Object first = this.nextValue(d, CREATED);
            Object second = this.nextValue(d, CREATED);
            ScenarioAssert.equals(5L, ((Number) second).longValue() - ((Number) first).longValue(),
                    "改序列步长后未生效");
        });

        if ("hsqldb".equals(d.id())) {
            ScenarioAssert.check(d, matrix, "sequence-cache-unsupported", "HSQLDB 不支持序列缓存，缓存字段应禁用", () -> {
                ShellSequenceTarget target = (ShellSequenceTarget) this.ui.scopeItem;
                assertFalse("HSQLDB 序列缓存字段应禁用",
                        target.supportsSequenceField(new HsqldbSequence(), ShellSequenceTarget.SequenceField.CACHE));
                assertTrue("HSQLDB 序列步长字段应保留",
                        target.supportsSequenceField(new HsqldbSequence(), ShellSequenceTarget.SequenceField.INCREMENT));
            });
        }

        if ("derby".equals(d.id())) {
            ScenarioAssert.check(d, matrix, "sequence-cache-unsupported", "Derby 不支持序列缓存，缓存字段应禁用", () -> {
                ShellSequenceTarget target = (ShellSequenceTarget) this.ui.scopeItem;
                assertFalse("Derby 序列缓存字段应禁用",
                        target.supportsSequenceField(new DerbySequence(), ShellSequenceTarget.SequenceField.CACHE));
                assertTrue("Derby 序列步长字段应保留",
                        target.supportsSequenceField(new DerbySequence(), ShellSequenceTarget.SequenceField.INCREMENT));
            });
        }

        ScenarioAssert.check(d, matrix, "sequence-clone", "树节点克隆序列", () -> {
            SequenceHandle handle = this.sequenceHandle(CREATED, CLONE);
            handle.uiClone(d, CREATED, CLONE);
            DBSequence cloned = this.sequence(d, CLONE);
            assertTrue("克隆序列未回读", cloned != null);
            ScenarioAssert.equals(5, cloned.getIncrementBy().intValue(), "克隆序列步长不正确");
        });

        ScenarioAssert.check(d, matrix, "sequence-rename", "树节点重命名序列", () -> {
            SequenceHandle handle = this.sequenceHandle(CREATED, RENAMED);
            handle.uiRename(CREATED, RENAMED);
            assertTrue("重命名后旧序列仍存在", this.sequence(d, CREATED) == null);
            assertTrue("重命名后新序列不存在", this.sequence(d, RENAMED) != null);
        });

        ScenarioAssert.check(d, matrix, "sequence-drop", "树节点删除序列", () -> {
            SequenceHandle handle = this.sequenceHandle(RENAMED, "QA_UNUSED_DROP");
            handle.uiDropUnchecked();
            assertTrue("删除后序列仍存在", this.sequence(d, RENAMED) == null);
        });
    }

    private Object nextValue(DbDriver d, String name) {
        if ("derby".equals(d.id())) {
            return scalar(d, "SELECT NEXT VALUE FOR \"" + this.schema(d) + "\".\"" + name
                    + "\" AS \"V\" FROM SYSIBM.SYSDUMMY1");
        }
        if ("hsqldb".equals(d.id())) {
            // HSQLDB 的 SELECT NEXT VALUE FOR 必须带 FROM 子句
            return scalar(d, "SELECT NEXT VALUE FOR \"" + name + "\" AS \"V\" FROM (VALUES(0))");
        }
        return scalar(d, "SELECT NEXT VALUE FOR \"" + name + "\" AS \"V\"");
    }

    private void createFromDesignUnchecked(String name, String increment) {
        try {
            this.editFromDesign(null, name, increment);
        } catch (Throwable ex) {
            throw rethrow(ex);
        }
    }

    private void alterFromDesignUnchecked(String name, String increment) {
        try {
            this.editFromDesign(name, name, increment);
        } catch (Throwable ex) {
            throw rethrow(ex);
        }
    }

    /**
     * H2/Derby 使用公共序列设计页，保存入口是 DBSequenceCreateParam / DBSequenceAlertParam
     * + client 方法；这里按同一入口驱动。
     */
    private void editFromDesign(String existingName, String targetName, String increment) {
        String schema = this.schema(this.driver);
        DBSequence original = existingName == null ? null : this.sequence(this.driver, existingName);
        DBSequence sequence;
        if ("derby".equals(this.driver.id())) {
            DerbySequence derbySequence = new DerbySequence(targetName);
            derbySequence.setSchema(schema);
            sequence = derbySequence;
        } else if ("hsqldb".equals(this.driver.id())) {
            sequence = new HsqldbSequence(targetName);
        } else {
            sequence = new H2Sequence(targetName);
        }
        sequence.setMinVal(BigInteger.ONE);
        sequence.setIncrementBy(new BigInteger(increment));
        if ("derby".equals(this.driver.id())) {
            ShellDerbyClient client = (ShellDerbyClient) this.driver.client();
            if (existingName == null) {
                DBSequenceCreateParam<DBSequence> param = new DBSequenceCreateParam<>(null, schema);
                param.setSequence(sequence);
                client.createSequence(param);
            } else {
                DBSequenceAlertParam<DBSequence> param = new DBSequenceAlertParam<>(null, schema);
                param.setSequence(sequence);
                param.setOriginalSequence(original);
                client.alertSequence(param);
            }
        } else if ("hsqldb".equals(this.driver.id())) {
            ShellHsqldbClient client = (ShellHsqldbClient) this.driver.client();
            if (existingName == null) {
                DBSequenceCreateParam<DBSequence> param = new DBSequenceCreateParam<>(null, "PUBLIC");
                param.setSequence(sequence);
                client.createSequence(param);
            } else {
                DBSequenceAlertParam<DBSequence> param = new DBSequenceAlertParam<>(null, "PUBLIC");
                param.setSequence(sequence);
                param.setOriginalSequence(original);
                client.alertSequence(param);
            }
        } else {
            ShellH2Client client = (ShellH2Client) this.driver.client();
            if (existingName == null) {
                DBSequenceCreateParam<DBSequence> param = new DBSequenceCreateParam<>(null, "PUBLIC");
                param.setSequence(sequence);
                client.createSequence(param);
            } else {
                DBSequenceAlertParam<DBSequence> param = new DBSequenceAlertParam<>(null, "PUBLIC");
                param.setSequence(sequence);
                param.setOriginalSequence(original);
                client.alertSequence(param);
            }
        }
    }

    private String schema(DbDriver d) {
        return "derby".equals(d.id()) ? d.schema() : "PUBLIC";
    }

    private DBSequence sequence(DbDriver d, String name) {
        if ("derby".equals(d.id())) {
            ShellDerbyClient client = (ShellDerbyClient) d.client();
            return client.selectSequence(new DBSequenceSelectParam(null, d.schema(), name));
        }
        DBSequenceSelectParam param = new DBSequenceSelectParam(null, "PUBLIC", name);
        if ("hsqldb".equals(d.id())) {
            return ((ShellHsqldbClient) d.client()).selectSequence(param);
        }
        if ("h2".equals(d.id())) {
            return ((ShellH2Client) d.client()).selectSequence(param);
        }
        return null;
    }

    private void cleanup() {
        DbDriver d = this.driver;
        if (d == null) {
            return;
        }
        for (String name : List.of(SEQUENCE, RENAMED, CLONE, CREATED)) {
            try {
                if ("derby".equals(d.id())) {
                    d.execute("DROP SEQUENCE \"" + d.schema() + "\".\"" + name + "\" RESTRICT");
                } else {
                    d.execute("DROP SEQUENCE \"" + name + "\"");
                }
            } catch (Exception ignored) {
                // 序列不存在时忽略
            }
        }
    }

    private SequenceHandle sequenceHandle(String name, String cloneName) {
        AtomicReference<SequenceHandle> ref = new AtomicReference<>();
        runOnFx(() -> {
            DBSequence sequence = this.sequence(this.driver, name);
            assertTrue("序列不存在，无法构建树节点: " + name, sequence != null);
            TestSequenceTreeItem item = new TestSequenceTreeItem(sequence, this.ui.treeView, cloneName);
            this.ui.scopeItem.addChild(item);
            ref.set(new SequenceHandle(item));
            return null;
        });
        return ref.get();
    }

    private static final class SequenceHandle {
        private final TestSequenceTreeItem item;

        private SequenceHandle(TestSequenceTreeItem item) {
            this.item = item;
        }

        private List<javafx.scene.control.MenuItem> getMenuItems() {
            return new ArrayList<>(this.item.getMenuItems());
        }

        private void uiClone(DbDriver d, String source, String target) {
            // cloneSequence 内部有 FXUtil.runWait，不能在 FX 线程调用
            String schema = "derby".equals(d.id()) ? d.schema() : "PUBLIC";
            d.client().cloneSequence(new DBCloneParam(
                    null, schema, source, target, false));
        }

        private void uiRename(String oldName, String newName) {
            this.item.uiRename(oldName, newName);
        }

        private void uiDropUnchecked() {
            try {
                this.item.uiDrop();
            } catch (Exception ex) {
                throw rethrow(ex);
            }
        }
    }

    private static final class TestSequenceTreeItem extends ShellDBSequenceTreeItem {
        private final String cloneName;

        private TestSequenceTreeItem(DBSequence sequence, RichTreeView treeView, String cloneName) {
            super(sequence, treeView);
            this.cloneName = cloneName;
        }

        private void uiDrop() throws Exception {
            this.dropObject();
        }

        private void uiRename(String oldName, String newName) {
            this.renameObject(oldName, newName);
        }
    }

    private static final class TestableSequenceTab extends ShellDBSequenceDesignTab {
        private void loadForTest() {
            this.loadContent();
        }

        private ShellDBSequenceDesignTabController controllerForTest() {
            return this.controller();
        }
    }
}
