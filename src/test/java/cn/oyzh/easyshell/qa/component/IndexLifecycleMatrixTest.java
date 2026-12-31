package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.DerbyDriver;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.qa.driver.HsqldbDriver;
import cn.oyzh.easyshell.qa.driver.SqliteDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.tabs.db.ShellDBIndexDesignTab;
import cn.oyzh.easyshell.tabs.db.ShellDBIndexDesignTabController;
import cn.oyzh.easyshell.trees.db.object.ShellDBIndexTreeItem;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.sql.DBSqlParser;
import cn.oyzh.fx.plus.gui.tabs.RichTabPane;
import javafx.scene.control.Tab;
import org.junit.After;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import cn.oyzh.easyshell.event.db.index.ShellDBIndexRenamedEvent;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.invoke;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.setField;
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
    private static final String TAB_RENAMED = "QA_COMP_IDX_TAB_RENAMED";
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
        for (DbDriver d : List.of(new H2Driver(), new SqliteDriver(), new HsqldbDriver(), new DerbyDriver())) {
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
            if ("derby".equals(d.id())) {
                // Derby 会把同表同列同唯一性的重复索引静默合并，克隆必须显式拒绝而不是静默无效果
                boolean rejected = false;
                try {
                    runOnFx(() -> {
                        ShellIndexTarget target = (ShellIndexTarget) this.ui.scopeItem;
                        target.cloneIndex(this.findIndex(d, CREATED), CLONE);
                        return null;
                    });
                } catch (Throwable expected) {
                    rejected = true;
                }
                assertTrue("Derby 克隆同列索引应被拒绝", rejected);
                return;
            }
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

        ScenarioAssert.check(d, matrix, "index-rename-refresh-tab", "重命名后设计页原地刷新且保持选中", () -> {
            if ("derby".equals(d.id()) && this.findIndex(d, CLONE) == null) {
                // Derby 无法克隆同列索引，为刷新场景在另一列上建一个真实索引
                d.execute("CREATE INDEX \"" + CLONE + "\" ON \"" + TABLE + "\" (\"NAME\")");
            }
            this.assertRenameRefreshesTabInPlace(d);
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

    /**
     * 复现截图场景：设计页已打开并选中时重命名索引，设计页必须原地刷新（同一 tab 实例、保持选中），
     * 而不是关闭后让 TabPane 自动落到相邻旧页面。
     */
    private void assertRenameRefreshesTabInPlace(DbDriver d) {
        runOnFx(() -> {
            ShellIndexTarget target = (ShellIndexTarget) this.ui.scopeItem;
            DBIndex source = this.findIndex(d, CLONE);
            assertTrue("刷新测试源索引不存在", source != null);

            String paneClass = "h2".equals(d.id())
                    ? "cn.oyzh.easyshell.tabs.h2.ShellH2TabPane"
                    : "hsqldb".equals(d.id())
                    ? "cn.oyzh.easyshell.tabs.hsqldb.ShellHsqldbTabPane"
                    : "derby".equals(d.id())
                    ? "cn.oyzh.easyshell.tabs.derby.ShellDerbyTabPane"
                    : "cn.oyzh.easyshell.tabs.sqlite.ShellSqliteTabPane";
            RichTabPane pane = (RichTabPane) Class.forName(paneClass).getDeclaredConstructor().newInstance();
            invoke(pane, "setClient", d.client());

            ShellDBIndexDesignTab tab = this.newReadyIndexDesignTab(target, source);
            pane.addTab(tab);
            pane.select(tab);
            assertTrue("设计页未成为选中项", pane.getSelectionModel().getSelectedItem() == tab);

            // 与树节点 rename 一致：先改库，再同步派发仍持有旧名的事件
            target.renameIndex(source, TAB_RENAMED);
            ShellDBIndexRenamedEvent event =
                    new ShellDBIndexRenamedEvent();
            event.data(source);
            event.setTarget(target);
            event.setOldName(CLONE);
            event.setNewName(TAB_RENAMED);
            invoke(pane, "onIndexRenamed", event);

            Tab selected = pane.getSelectionModel().getSelectedItem();
            assertTrue("重命名后设计页被关闭或不再是选中项", selected == tab);
            assertTrue("设计页未被原地刷新为新名称: " + tab.indexName(),
                    TAB_RENAMED.equals(tab.indexName()));
            assertTrue("tab 标题未刷新为新名称: " + tab.getText(), tab.getText().contains(TAB_RENAMED));
            assertTrue("共享索引对象名未更新", TAB_RENAMED.equals(source.getName()));
            assertTrue("旧名索引设计页仍残留", pane.getTabs().stream()
                    .noneMatch(t -> t instanceof ShellDBIndexDesignTab design
                            && CLONE.equals(design.indexName())));
            return null;
        });
        this.assertRenameHandlersRefresh();
        this.assertSqliteFunctionReloadBindsOnce();
    }

    /** 免遮罩构造一个字段就绪、可用于重载的索引设计页。 */
    private ShellDBIndexDesignTab newReadyIndexDesignTab(ShellIndexTarget target, DBIndex index) throws Exception {
        ShellDBIndexDesignTab tab = new ShellDBIndexDesignTab();
        ShellDBIndexDesignTabController controller = tab.controller();
        assertTrue("索引设计页控制器未加载", controller != null);
        setField(controller, "target", target);
        setField(controller, "index", index);
        setField(controller, "newData", false);
        setField(controller, "listenersBound", true);
        tab.flush();
        return tab;
    }

    /** 源码守卫：九方言重命名处理器必须原地刷新，不得再关闭设计页。 */
    private void assertRenameHandlersRefresh() {
        List<String> panes = List.of(
                "h2/ShellH2TabPane.java",
                "hsqldb/ShellHsqldbTabPane.java",
                "sqlite/ShellSqliteTabPane.java",
                "mysql/ShellMysqlTabPane.java",
                "mariadb/ShellMariadbTabPane.java",
                "postgresql/ShellPostgresqlTabPane.java",
                "oracle/ShellOracleTabPane.java",
                "sqlserver/ShellSqlServerTabPane.java",
                "db2/ShellDb2TabPane.java",
                "dameng/ShellDamengTabPane.java",
                "oceanbase/ShellOceanbaseTabPane.java",
                "derby/ShellDerbyTabPane.java");
        List<String> kinds = List.of("Table", "View", "Sequence", "Function", "Procedure", "Trigger", "Index", "Event", "Type");
        for (String relative : panes) {
            Path path = Path.of("src/main/java/cn/oyzh/easyshell/tabs", relative);
            assertTrue("标签页容器不存在: " + relative, Files.isRegularFile(path));
            String source;
            try {
                source = Files.readString(path);
            } catch (IOException ex) {
                throw new AssertionError("读取标签页容器失败: " + relative, ex);
            }
            for (String kind : kinds) {
                String marker = "private void on" + kind + "Renamed(";
                int start = source.indexOf(marker);
                if (start < 0) {
                    continue; // 该方言不支持此对象
                }
                String body = source.substring(start);
                int end = body.indexOf("\n    }");
                assertTrue("重命名处理器不完整: " + relative + " " + kind, end > 0);
                body = body.substring(0, end);
                assertTrue("重命名处理器未使用原地刷新: " + relative + " " + kind,
                        body.contains("reloadRenamed(") || body.contains("reloadTableDesignTab")
                                || body.contains("reloadViewDesignTab") || body.contains("reloadFunctionDesignTabs")
                                || body.contains("reloadSequenceDesignTab")
                                // H2/SQLite 把函数与过程统一为 routine，改用 reloadRoutineDesignTabs 原地刷新
                                || body.contains("reloadRoutineDesignTabs"));
                // 表/视图同时可能打开记录页，也必须原地更新名称并刷新，不得再关闭记录页
                if ((kind.equals("Table") || kind.equals("View")) && body.contains("ShellDBRecordTab")) {
                    assertTrue("重命名处理器仍关闭记录页: " + relative + " " + kind,
                            !body.contains(".closeTab()") && !body.contains("closeTableRecordTabs(")
                                    && !body.contains("closeViewRecordTabs("));
                }
            }
        }
    }

    /**
     * 守卫：SQLite 函数设计页重命名重载会复用 doInit，若监听绑定不幂等，
     * 每次改名都会重复 addListener，导致一次编辑触发多次 markUnsaved。
     * 这里确保 doInit 的监听/补全绑定被 listenersBound 守卫包住。
     */
    private void assertSqliteFunctionReloadBindsOnce() {
        Path path = Path.of("src/main/java/cn/oyzh/easyshell/tabs/sqlite/function/ShellSqliteFunctionDesignTabController.java");
        assertTrue("SQLite 函数控制器不存在", Files.isRegularFile(path));
        String source;
        try {
            source = Files.readString(path);
        } catch (IOException ex) {
            throw new AssertionError("读取 SQLite 函数控制器失败", ex);
        }
        int start = source.indexOf("private void doInit(");
        assertTrue("未找到 SQLite 函数 doInit", start >= 0);
        int end = source.indexOf("\n    }", start);
        assertTrue("SQLite 函数 doInit 不完整", end > start);
        String body = source.substring(start, end);
        assertTrue("SQLite 函数页缺少 listenersBound 守卫字段",
                source.contains("private boolean listenersBound;"));
        assertTrue("SQLite 函数 doInit 未用 listenersBound 守卫包裹绑定",
                body.contains("if (!this.listenersBound)"));
        assertTrue("SQLite 函数 doInit 需在守卫内绑定监听",
                body.contains("this.listenersBound = true;") && body.contains(".addListener("));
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
        for (String name : List.of(INDEX, RENAMED, CLONE, TAB_RENAMED, CREATED)) {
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
