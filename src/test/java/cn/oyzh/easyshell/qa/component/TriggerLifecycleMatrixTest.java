package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.db.trigger.ShellTriggerTarget;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.h2.generator.trigger.H2TriggerCreateSqlGenerator;
import cn.oyzh.easyshell.h2.object.H2Trigger;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.DerbyDriver;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.qa.driver.HsqldbDriver;
import cn.oyzh.easyshell.qa.driver.SqliteDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.trees.db.object.ShellDBTriggerTreeItem;
import cn.oyzh.fx.db.sql.DBSqlParser;
import cn.oyzh.fx.db.trigger.DBTrigger;
import org.junit.After;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.count;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.scalar;
import static org.junit.Assert.assertTrue;

/**
 * 组件生命周期矩阵 · 触发器对象。
 *
 * <p>设计页定义走 {@code executeTriggerSql}/{@code rebuildTrigger}；
 * 重命名、克隆、删除走菜单背后的 {@link ShellTriggerTarget} 方法。
 * 除目录回读外，还用真实 INSERT 触发审计表验证定义真正生效。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class TriggerLifecycleMatrixTest {

    private static final String BASE = "QA_TRG_BASE";
    private static final String AUDIT = "QA_TRG_AUDIT";
    private static final String TRIGGER = "QA_COMP_TRG";
    private static final String RENAMED = "QA_COMP_TRG_RENAMED";
    private static final String CLONE = "QA_COMP_TRG_CLONE";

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
    public void triggerLifecycleMatrix() throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        for (DbDriver d : List.of(new H2Driver(), new SqliteDriver(), new HsqldbDriver(), new DerbyDriver())) {
            this.driver = d;
            d.open();
            this.cleanup();
            d.execute("CREATE TABLE \"" + BASE + "\" (\"ID\" INT PRIMARY KEY, \"NAME\" VARCHAR(40))");
            d.execute("CREATE TABLE \"" + AUDIT + "\" (\"V\" VARCHAR(40))");
            this.ui = new ComponentTestSupport.UiContext(d);
            try {
                this.runScenarios(d, matrix);
            } finally {
                this.ui = null;
                this.cleanup();
                d.execute("DROP TABLE \"" + AUDIT + "\"");
                d.execute("DROP TABLE \"" + BASE + "\"");
                d.close();
                this.driver = null;
            }
        }
        System.out.println(matrix.render());
        assertTrue("触发器生命周期矩阵存在失败:\n" + matrix.failureSummary(), !matrix.hasFailure());
    }

    @Test
    public void h2TriggerCloneUsesScriptedDefinition() throws Throwable {
        this.driver = new H2Driver();
        this.driver.open();
        this.cleanup();
        this.driver.execute("CREATE TABLE \"" + BASE + "\" (\"ID\" INT PRIMARY KEY, \"NAME\" VARCHAR(40))");
        this.driver.execute("CREATE TABLE \"" + AUDIT + "\" (\"V\" VARCHAR(40))");
        this.ui = new ComponentTestSupport.UiContext(this.driver);
        try {
            this.executeTriggerDefinition(this.driver, this.definition(this.driver, TRIGGER, "script"));
            DBTrigger source = this.findTrigger(this.driver, TRIGGER);
            assertTrue("触发器未回读", source != null);
            String definition = this.target().triggerDefinition(source);
            assertTrue("未回读完整建触发器定义: " + definition,
                    definition != null && definition.contains("CREATE") && definition.contains("TRIGGER")
                            && definition.contains("AS"));
            runOnFx(() -> {
                this.target().cloneTrigger(source, CLONE);
                return null;
            });
            assertTrue("克隆触发器未回读", this.findTrigger(this.driver, CLONE) != null);
            this.driver.execute("INSERT INTO \"" + BASE + "\" (\"ID\", \"NAME\") VALUES (1, 'one')");
            ScenarioAssert.equals(2L, this.auditCount(this.driver, "script"), "克隆触发器动作未生效");
        } finally {
            this.ui = null;
            this.cleanup();
            this.driver.execute("DROP TABLE \"" + AUDIT + "\"");
            this.driver.execute("DROP TABLE \"" + BASE + "\"");
            this.driver.close();
            this.driver = null;
        }
    }

    @Test
    public void h2TriggerCloneThenRenameKeepsTrigger() throws Throwable {
        String cloneName = "QA_COMP_TRG_clone_a1b2c";
        this.driver = new H2Driver();
        this.driver.open();
        this.cleanup();
        this.driver.execute("CREATE TABLE \"" + BASE + "\" (\"ID\" INT PRIMARY KEY, \"NAME\" VARCHAR(40))");
        this.driver.execute("CREATE TABLE \"" + AUDIT + "\" (\"V\" VARCHAR(40))");
        this.ui = new ComponentTestSupport.UiContext(this.driver);
        try {
            this.executeTriggerDefinition(this.driver, this.definition(this.driver, TRIGGER, "script"));
            DBTrigger source = this.findTrigger(this.driver, TRIGGER);
            assertTrue("触发器未回读", source != null);
            runOnFx(() -> {
                this.target().cloneTrigger(source, cloneName);
                return null;
            });
            DBTrigger clone = this.findTrigger(this.driver, cloneName);
            assertTrue("克隆触发器未回读: " + cloneName, clone != null);
            String definition = this.target().triggerDefinition(clone);
            assertTrue("克隆触发器定义为空: " + definition, definition != null && !definition.isBlank());
            runOnFx(() -> {
                this.target().renameTrigger(clone, RENAMED);
                return null;
            });
            assertTrue("重命名后新触发器不存在", this.findTrigger(this.driver, RENAMED) != null);
        } finally {
            this.ui = null;
            this.cleanup();
            this.driver.execute("DROP TABLE \"" + AUDIT + "\"");
            this.driver.execute("DROP TABLE \"" + BASE + "\"");
            this.driver.close();
            this.driver = null;
        }
    }

    private void runScenarios(DbDriver d, CoverageMatrix matrix) {
        ScenarioAssert.check(d, matrix, "trigger-create-from-design", "设计页定义落库且真实触发", () -> {
            this.executeTriggerDefinition(d, this.definition(d, TRIGGER, "v1"));
            assertTrue("新建触发器未回读", this.findTrigger(d, TRIGGER) != null);
            d.execute("INSERT INTO \"" + BASE + "\" (\"ID\", \"NAME\") VALUES (1, 'one')");
            ScenarioAssert.equals(1L, this.auditCount(d, "v1"), "触发器未写入审计表");
        });

        ScenarioAssert.check(d, matrix, "trigger-ui-menu-wiring", "触发器树节点包含设计/重命名/删除/克隆入口", () -> {
            AtomicReference<List<javafx.scene.control.MenuItem>> ref = new AtomicReference<>();
            this.triggerHandle(TRIGGER);
            runOnFx(() -> {
                DBTrigger trigger = this.findTrigger(this.driver, TRIGGER);
                ShellDBTriggerTreeItem item = new ShellDBTriggerTreeItem(trigger, this.ui.treeView,
                        (ShellTriggerTarget) this.ui.scopeItem);
                ref.set(new ArrayList<>(item.getMenuItems()));
                return null;
            });
            assertTrue("触发器节点菜单为空", ref.get() != null && ref.get().size() >= 4);
        });

        ScenarioAssert.check(d, matrix, "trigger-alter-content", "设计页重建触发器后动作内容变化", () -> {
            DBTrigger before = this.findTrigger(d, TRIGGER);
            assertTrue("改触发器前不存在", before != null);
            runOnFx(() -> {
                d.client().rebuildTrigger(before, TRIGGER, this.definition(d, TRIGGER, "v2"));
                return null;
            });
            DBTrigger after = this.findTrigger(d, TRIGGER);
            assertTrue("重建后触发器消失", after != null);
            assertTrue("重建后定义未变化: " + this.target().triggerDefinition(after),
                    this.target().triggerDefinition(after).contains("v2"));
            d.execute("INSERT INTO \"" + BASE + "\" (\"ID\", \"NAME\") VALUES (2, 'two')");
            ScenarioAssert.equals(1L, this.auditCount(d, "v2"), "重建后触发器动作未生效");
        });

        ScenarioAssert.check(d, matrix, "trigger-invalid-definition-keeps-old", "错误定义被拒绝且旧触发器仍生效", () -> {
            DBTrigger before = this.findTrigger(d, TRIGGER);
            assertTrue("改触发器前不存在", before != null);
            String invalid = this.definition(d, TRIGGER, "v3", "QA_TRG_MISSING_BASE");
            boolean rejected = false;
            try {
                runOnFx(() -> {
                    d.client().rebuildTrigger(before, TRIGGER, invalid);
                    return null;
                });
            } catch (Throwable expected) {
                rejected = true;
            }
            assertTrue("错误触发器定义不应保存成功", rejected);
            DBTrigger after = this.findTrigger(d, TRIGGER);
            assertTrue("错误定义后旧触发器丢失", after != null);
            long beforeCount = this.auditCount(d, "v2");
            d.execute("INSERT INTO \"" + BASE + "\" (\"ID\", \"NAME\") VALUES (3, 'three')");
            ScenarioAssert.equals(beforeCount + 1, this.auditCount(d, "v2"), "错误定义后旧触发器停止工作");
        });

        ScenarioAssert.check(d, matrix, "trigger-retry-valid-definition", "错误定义后仍可正常重建触发器", () -> {
            DBTrigger before = this.findTrigger(d, TRIGGER);
            assertTrue("重试重建前触发器不存在", before != null);
            runOnFx(() -> {
                d.client().rebuildTrigger(before, TRIGGER, this.definition(d, TRIGGER, "v2"));
                return null;
            });
            DBTrigger after = this.findTrigger(d, TRIGGER);
            assertTrue("重试重建后触发器丢失", after != null);
            long beforeCount = this.auditCount(d, "v2");
            d.execute("INSERT INTO \"" + BASE + "\" (\"ID\", \"NAME\") VALUES (4, 'four')");
            ScenarioAssert.equals(beforeCount + 1, this.auditCount(d, "v2"), "重试重建后触发器未生效");
        });

        ScenarioAssert.check(d, matrix, "trigger-clone", "树节点菜单调用的克隆能力", () -> {
            DBTrigger source = this.findTrigger(d, TRIGGER);
            runOnFx(() -> {
                this.target().cloneTrigger(source, CLONE);
                return null;
            });
            DBTrigger cloned = this.findTrigger(d, CLONE);
            assertTrue("克隆触发器未回读", cloned != null);
            assertTrue("克隆触发器定义不正确", this.target().triggerDefinition(cloned).contains("v2"));
        });

        ScenarioAssert.check(d, matrix, "trigger-rename", "树节点菜单调用的重命名能力", () -> {
            DBTrigger source = this.findTrigger(d, TRIGGER);
            runOnFx(() -> {
                this.target().renameTrigger(source, RENAMED);
                return null;
            });
            assertTrue("重命名后旧触发器仍存在", this.findTrigger(d, TRIGGER) == null);
            assertTrue("重命名后新触发器不存在", this.findTrigger(d, RENAMED) != null);
        });

        ScenarioAssert.check(d, matrix, "trigger-drop", "树节点菜单调用的删除能力", () -> {
            DBTrigger source = this.findTrigger(d, RENAMED);
            runOnFx(() -> {
                this.target().dropTrigger(source);
                return null;
            });
            assertTrue("删除后触发器仍存在", this.findTrigger(d, RENAMED) == null);
        });
    }

    private ShellTriggerTarget target() {
        return (ShellTriggerTarget) this.ui.scopeItem;
    }

    private String definition(DbDriver d, String name, String value) {
        return this.definition(d, name, value, BASE);
    }

    private String definition(DbDriver d, String name, String value, String base) {
        if ("sqlite".equals(d.id())) {
            return "CREATE TRIGGER \"" + name + "\" AFTER INSERT ON \"" + base
                    + "\" BEGIN INSERT INTO \"" + AUDIT + "\" (\"V\") VALUES ('" + value + "'); END";
        }
        if ("hsqldb".equals(d.id())) {
            return "CREATE TRIGGER \"" + name + "\" AFTER INSERT ON \"" + base
                    + "\" FOR EACH STATEMENT BEGIN ATOMIC INSERT INTO \"" + AUDIT
                    + "\" (\"V\") VALUES ('" + value + "'); END";
        }
        if ("derby".equals(d.id())) {
            return "CREATE TRIGGER \"" + name + "\" AFTER INSERT ON \"" + base
                    + "\" FOR EACH ROW INSERT INTO \"" + AUDIT + "\" (\"V\") VALUES ('" + value + "')";
        }
        // H2 2.x 的 SQL 触发器需包装成 Java Trigger 源码，设计页生成器正是这么做的
        H2Trigger trigger = new H2Trigger(name);
        trigger.setDefinition("INSERT INTO \"" + AUDIT + "\" (\"V\") VALUES ('" + value + "')");
        return H2TriggerCreateSqlGenerator.generateSqlSingle(trigger, base);
    }

    private void executeTriggerDefinition(DbDriver d, String definition) {
        List<String> sqlList = DBSqlParser.getParser(definition, d.dialect()).parseSql().stream()
                .filter(s -> s != null && !s.isBlank()).toList();
        runOnFx(() -> {
            this.target().executeTriggerSql(sqlList);
            return null;
        });
    }

    private DBTrigger findTrigger(DbDriver d, String name) {
        return d.readTriggers(BASE).stream()
                .filter(trigger -> name.equalsIgnoreCase(trigger.getName()))
                .findFirst().orElse(null);
    }

    private long auditCount(DbDriver d, String value) {
        Object result = scalar(d, "SELECT COUNT(*) AS \"V\" FROM \"" + AUDIT
                + "\" WHERE \"V\"='" + value + "'");
        return ((Number) result).longValue();
    }

    private void cleanup() {
        DbDriver d = this.driver;
        if (d == null) {
            return;
        }
        for (String name : List.of(TRIGGER, RENAMED, CLONE)) {
            try {
                d.execute("DROP TRIGGER \"" + name + "\"");
            } catch (Exception ignored) {
                // 触发器不存在时忽略
            }
        }
    }

    private void triggerHandle(String name) {
        AtomicReference<Object> ref = new AtomicReference<>();
        runOnFx(() -> {
            DBTrigger trigger = this.findTrigger(this.driver, name);
            assertTrue("触发器不存在，无法构建树节点: " + name, trigger != null);
            ref.set(new ShellDBTriggerTreeItem(trigger, this.ui.treeView, this.target()));
            return null;
        });
    }
}
