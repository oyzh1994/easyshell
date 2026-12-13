package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.qa.driver.SqliteDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.trees.db.object.ShellDBIndexTreeItem;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.sql.DBSqlParser;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import org.junit.After;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 组件生命周期矩阵 · 索引对象。
 *
 * <p>设计页提交的定义由 DBSqlParser 拆成语句后经 {@code executeIndexSql} 落库；
 * 同名重建走 {@code client.rebuildIndex}；重命名、克隆、删除走真实树节点。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class IndexLifecycleMatrixTest {

    private static final String TABLE = "QA_INDEX_BASE";
    private static final String INDEX = "QA_COMP_IDX";
    private static final String RENAMED = "QA_COMP_IDX_RENAMED";
    private static final String CLONE = "QA_COMP_IDX_CLONE";
    private static final String CREATED = "QA_COMP_IDX_CREATED";
    private static final String DEF_CREATED = "CREATE INDEX \"" + CREATED + "\" ON \"" + TABLE + "\" (\"NAME\")";
    private static final String DEF_ALTERED = "CREATE INDEX \"" + CREATED + "\" ON \"" + TABLE + "\" (\"QTY\")";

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
    public void indexLifecycleMatrix() throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        for (DbDriver d : List.of(new H2Driver(), new SqliteDriver())) {
            this.driver = d;
            d.open();
            this.cleanup();
            d.execute("CREATE TABLE \"" + TABLE + "\" (\"ID\" INT PRIMARY KEY, "
                    + "\"NAME\" VARCHAR(40), \"QTY\" INT)");
            this.ui = new ComponentTestSupport.UiContext(d);
            try {
                this.runScenarios(d, matrix);
            } finally {
                this.ui = null;
                this.cleanup();
                d.execute("DROP TABLE \"" + TABLE + "\"");
                d.close();
                this.driver = null;
            }
        }
        System.out.println(matrix.render());
        assertFalse("索引生命周期矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }

    private void runScenarios(DbDriver d, CoverageMatrix matrix) {
        ScenarioAssert.check(d, matrix, "index-create-from-design", "设计页定义落库后目录回读索引", () -> {
            this.executeIndexDefinition(d, DEF_CREATED);
            DBIndex index = this.findIndex(d, CREATED);
            assertTrue("新建索引未回读", index != null);
            assertTrue("索引定义未回读列名: " + this.indexDefinition(index),
                    this.indexDefinition(index).contains("NAME"));
        });

        ScenarioAssert.check(d, matrix, "index-ui-menu-wiring", "索引树节点包含设计/重命名/删除/克隆入口", () -> {
            IndexHandle handle = this.indexHandle(CREATED);
            List<javafx.scene.control.MenuItem> items = runOnFx(handle::getMenuItems);
            assertTrue("索引节点菜单为空", items != null && items.size() >= 4);
        });

        ScenarioAssert.check(d, matrix, "index-alter-content", "设计页重建索引后列定义生效", () -> {
            DBIndex before = this.findIndex(d, CREATED);
            assertTrue("改索引前索引不存在", before != null);
            d.client().rebuildIndex(before, CREATED, DEF_ALTERED);
            DBIndex after = this.findIndex(d, CREATED);
            assertTrue("重建后索引消失", after != null);
            assertTrue("重建后索引列未变化: " + this.indexDefinition(after),
                    this.indexDefinition(after).contains("QTY"));
        });

        ScenarioAssert.check(d, matrix, "index-invalid-definition-keeps-old", "错误定义被拒绝且旧索引仍存在", () -> {
            DBIndex before = this.findIndex(d, CREATED);
            assertTrue("改索引前索引不存在", before != null);
            String invalid = "CREATE INDEX \"" + CREATED + "\" ON \"QA_INDEX_MISSING_BASE\" (\"NAME\")";
            boolean rejected = false;
            try {
                d.client().rebuildIndex(before, CREATED, invalid);
            } catch (Throwable expected) {
                rejected = true;
            }
            assertTrue("错误索引定义不应保存成功", rejected);
            DBIndex after = this.findIndex(d, CREATED);
            assertTrue("错误定义后旧索引丢失", after != null);
            assertTrue("旧索引列定义未保留: " + this.indexDefinition(after),
                    this.indexDefinition(after).contains("QTY"));
        });

        ScenarioAssert.check(d, matrix, "index-retry-valid-definition", "错误定义后仍可正常重建索引", () -> {
            DBIndex before = this.findIndex(d, CREATED);
            assertTrue("重试重建前索引不存在", before != null);
            d.client().rebuildIndex(before, CREATED, DEF_ALTERED);
            DBIndex after = this.findIndex(d, CREATED);
            assertTrue("重试重建后索引丢失", after != null);
            assertTrue("重试后列定义不正确", this.indexDefinition(after).contains("QTY"));
        });

        ScenarioAssert.check(d, matrix, "index-clone", "树节点克隆索引", () -> {
            this.indexHandle(CREATED);
            runOnFx(() -> {
                ShellIndexTarget target = (ShellIndexTarget) this.ui.scopeItem;
                target.cloneIndex(this.findIndex(d, CREATED), CLONE);
                return null;
            });
            DBIndex cloned = this.findIndex(d, CLONE);
            assertTrue("克隆索引未回读", cloned != null);
            assertTrue("克隆索引列不正确: " + this.indexDefinition(cloned),
                    this.indexDefinition(cloned).contains("QTY"));
        });

        ScenarioAssert.check(d, matrix, "index-rename", "树节点重命名索引", () -> {
            this.indexHandle(CREATED);
            runOnFx(() -> {
                ShellIndexTarget target = (ShellIndexTarget) this.ui.scopeItem;
                target.renameIndex(this.findIndex(d, CREATED), RENAMED);
                return null;
            });
            assertTrue("重命名后旧索引仍存在", this.findIndex(d, CREATED) == null);
            assertTrue("重命名后新索引不存在", this.findIndex(d, RENAMED) != null);
        });

        ScenarioAssert.check(d, matrix, "index-drop", "树节点删除索引", () -> {
            this.indexHandle(RENAMED);
            runOnFx(() -> {
                ShellIndexTarget target = (ShellIndexTarget) this.ui.scopeItem;
                target.dropIndex(this.findIndex(d, RENAMED));
                return null;
            });
            assertTrue("删除后索引仍存在", this.findIndex(d, RENAMED) == null);
        });

        // 方言不支持索引克隆时显式记 SKIP（真实库 lane 会用到）
        if (!"h2".equals(d.id()) && !"sqlite".equals(d.id())) {
            ScenarioAssert.skip(d, matrix, "index-clone-capability", "clone", "方言不支持索引克隆");
        }
    }

    private String indexDefinition(DBIndex index) {
        String definition = ((ShellIndexTarget) this.ui.scopeItem).selectIndexDefinition(index);
        return definition == null ? "" : definition;
    }

    private void executeIndexDefinition(DbDriver d, String definition) {
        ShellIndexTarget target = (ShellIndexTarget) this.ui.scopeItem;
        List<String> sqlList = DBSqlParser.getParser(definition, d.dialect()).parseSql().stream()
                .filter(s -> s != null && !s.isBlank()).toList();
        runOnFx(() -> {
            target.executeIndexSql(sqlList);
            return null;
        });
    }

    private DBIndex findIndex(DbDriver d, String name) {
        return d.readIndexes(TABLE).stream()
                .filter(index -> name.equalsIgnoreCase(index.getName()))
                .findFirst().orElse(null);
    }

    private void cleanup() {
        DbDriver d = this.driver;
        if (d == null) {
            return;
        }
        for (String name : List.of(INDEX, RENAMED, CLONE, CREATED)) {
            try {
                d.execute("DROP INDEX \"" + name + "\"");
            } catch (Exception ignored) {
                // 索引不存在时忽略
            }
        }
    }

    private IndexHandle indexHandle(String name) {
        AtomicReference<IndexHandle> ref = new AtomicReference<>();
        runOnFx(() -> {
            DBIndex index = this.findIndex(this.driver, name);
            assertTrue("索引不存在，无法构建树节点: " + name, index != null);
            ShellDBIndexTreeItem item = new ShellDBIndexTreeItem(index, this.ui.treeView,
                    (ShellIndexTarget) this.ui.scopeItem);
            this.ui.scopeItem.addChild(item);
            ref.set(new IndexHandle(item));
            return null;
        });
        return ref.get();
    }

    /** 索引树节点只用于验证菜单接线；实际操作走菜单调用的同一个 target 方法。 */
    private static final class IndexHandle {
        private final ShellDBIndexTreeItem item;

        private IndexHandle(ShellDBIndexTreeItem item) {
            this.item = item;
        }

        private List<javafx.scene.control.MenuItem> getMenuItems() {
            return new ArrayList<>(this.item.getMenuItems());
        }
    }
}
