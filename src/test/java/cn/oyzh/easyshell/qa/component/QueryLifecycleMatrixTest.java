package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.easyshell.db.query.ShellQueryTargets;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.derby.ShellDerbyClient;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.DerbyDriver;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.qa.driver.SqliteDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.store.ShellQueryStore;
import cn.oyzh.easyshell.store.ShellStoreUtil;
import cn.oyzh.easyshell.tabs.db.query.ShellDBQueryMainTabController;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueryTreeItem;
import cn.oyzh.easyshell.trees.derby.ShellDerbyTreeView;
import cn.oyzh.easyshell.trees.derby.root.ShellDerbyRootTreeItem;
import cn.oyzh.easyshell.trees.h2.ShellH2TreeView;
import cn.oyzh.easyshell.trees.h2.root.ShellH2RootTreeItem;
import cn.oyzh.easyshell.trees.sqlite.ShellSqliteTreeView;
import cn.oyzh.easyshell.trees.sqlite.root.ShellSqliteRootTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.scene.control.MenuItem;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.UUID;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.qa.driver.HsqldbDriver;
import cn.oyzh.easyshell.trees.hsqldb.ShellHsqldbTreeView;
import cn.oyzh.easyshell.trees.hsqldb.root.ShellHsqldbRootTreeItem;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.count;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.getField;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.invoke;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.rethrow;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 组件生命周期矩阵 · 查询对象（H2 / SQLite）。
 *
 * <p>查询对象保存在本地 store，但创建/编辑内容走真实查询主标签页的编辑器与保存方法，
 * 克隆/重命名/删除走真实树节点契约；保存后的 SQL 还会实际执行，避免只回读文本。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class QueryLifecycleMatrixTest {

    private static final String TABLE = "QA_QUERY_T";
    private static final String NAME = "QA_QUERY_LIFECYCLE";
    private static final String RENAMED = "QA_QUERY_LIFECYCLE_RENAMED";
    private static final String CREATE_SQL = "INSERT INTO " + TABLE + " (NAME) VALUES ('created')";
    private static final String EDIT_SQL = "INSERT INTO " + TABLE + " (NAME) VALUES ('edited')";

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        ShellStoreUtil.init();
    }

    @Test
    public void h2QueryScenarios() throws Throwable {
        this.run(new H2Driver());
    }

    @Test
    public void hsqldbQueryScenarios() throws Throwable {
        this.run(new HsqldbDriver());
    }

    @Test
    public void sqliteQueryScenarios() throws Throwable {
        this.run(new SqliteDriver());
    }

    @Test
    public void derbyQueryScenarios() throws Throwable {
        this.run(new DerbyDriver());
    }

    private void run(DbDriver driver) throws Throwable {
        driver.open();
        String iid = "qa-comp-query-" + driver.id() + "-" + UUID.randomUUID();
        try {
            ShellConnect connect = (ShellConnect) getField(driver.client(), "shellConnect");
            connect.setId(iid);
            driver.dropTableIfExists(TABLE);
            driver.execute("CREATE TABLE " + TABLE + " (NAME VARCHAR(20))");

            CoverageMatrix matrix = new CoverageMatrix();
            QueryUiContext ui = newQueryUi(driver, iid);

            ScenarioAssert.check(driver, matrix, "query-create-from-main-tab", "查询页编辑器新建并实际执行", () -> {
                try {
                    ShellQuery query = newQuery(iid, NAME, "SELECT 1");
                    saveFromMainTab(ui, query, CREATE_SQL);
                    ShellQuery stored = findQuery(iid, NAME);
                    assertNotNull("新建查询未回读", stored);
                    assertEquals("查询页编辑器内容未保存", CREATE_SQL, stored.getContent());
                    driver.execute(stored.getContent());
                    assertEquals("保存的 SQL 未真实执行", 1L, count(driver, TABLE));
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "query-ui-menu-wiring", "查询树节点暴露打开/重命名/删除/克隆菜单", () -> {
                try {
                    ShellDBQueryTreeItem item = addQueryItem(ui, findQuery(iid, NAME));
                    List<MenuItem> items = runOnFx(item::getMenuItems);
                    assertEquals("查询节点菜单数量不正确", 6, items.size());
                    assertTrue("查询菜单没有可触发动作",
                            items.stream().anyMatch(menuItem -> menuItem.getOnAction() != null));
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "query-clone", "查询树节点克隆并保留内容", () -> {
                try {
                    ShellQuery source = findQuery(iid, NAME);
                    assertNotNull("克隆前源查询不存在", source);
                    ShellDBQueryTreeItem item = addQueryItem(ui, source);
                    runOnFx(() -> {
                        invoke(item, "cloneQuery");
                        return null;
                    });
                    ShellQuery clone = ShellQueryStore.INSTANCE.list(iid).stream()
                            .filter(q -> q.getName() != null && q.getName().startsWith(NAME + "_clone_"))
                            .findFirst().orElse(null);
                    assertNotNull("克隆查询未回读", clone);
                    assertEquals("克隆查询未保留 SQL 内容", source.getContent(), clone.getContent());
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "query-rename", "查询重命名后按新名称回读", () -> {
                try {
                    ShellQuery query = findQuery(iid, NAME);
                    assertNotNull("重命名前查询不存在", query);
                    ShellDBQueryTreeItem item = addQueryItem(ui, query);
                    runOnFx(() -> {
                        String oldName = item.value().getName();
                        item.value().setName(RENAMED);
                        ShellQueryStore.INSTANCE.update(item.value());
                        // 与设计页重命名后的树刷新/事件通知保持一致，跳过无头弹窗。
                        invoke(item, "onRenamed", oldName);
                        item.refresh();
                        return null;
                    });
                    assertNotNull("重命名后新名称未回读", findQuery(iid, RENAMED));
                    assertEquals("重命名后旧名称仍存在", null, findQuery(iid, NAME));
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "query-edit-content-from-main-tab", "查询页编辑 SQL 并真实执行", () -> {
                try {
                    ShellQuery query = findQuery(iid, RENAMED);
                    assertNotNull("编辑前查询不存在", query);
                    saveFromMainTab(ui, query, EDIT_SQL);
                    ShellQuery stored = findQuery(iid, RENAMED);
                    assertNotNull("编辑后查询丢失", stored);
                    assertEquals("查询页编辑内容未保存", EDIT_SQL, stored.getContent());
                    driver.execute(stored.getContent());
                    assertEquals("编辑后的 SQL 未真实执行", 2L, count(driver, TABLE));
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "query-drop", "删除查询后本地 store 不再回读", () -> {
                try {
                    ShellQuery query = findQuery(iid, RENAMED);
                    assertNotNull("删除前查询不存在", query);
                    assertTrue("删除查询失败", ShellQueryStore.INSTANCE.delete(query));
                    assertEquals("删除后查询仍存在", null, findQuery(iid, RENAMED));
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            System.out.println(matrix.render());
            assertFalse("查询矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            ShellQueryStore.INSTANCE.deleteByIid(iid);
            driver.dropTableIfExists(TABLE);
            driver.close();
        }
    }

    private static QueryUiContext newQueryUi(DbDriver driver, String iid) throws Throwable {
        return runOnFx(() -> {
            RichTreeView treeView;
            ShellDBTreeItem root;
            if ("h2".equals(driver.id())) {
                ShellH2TreeView h2View = new ShellH2TreeView();
                h2View.setClient((ShellH2Client) driver.client());
                root = new ShellH2RootTreeItem(h2View);
                treeView = h2View;
            } else if ("hsqldb".equals(driver.id())) {
                ShellHsqldbTreeView hsqldbView = new ShellHsqldbTreeView();
                hsqldbView.setClient((ShellHsqldbClient) driver.client());
                root = new ShellHsqldbRootTreeItem(hsqldbView);
                treeView = hsqldbView;
            } else if ("derby".equals(driver.id())) {
                ShellDerbyTreeView derbyView = new ShellDerbyTreeView();
                derbyView.setClient((ShellDerbyClient) driver.client());
                root = new ShellDerbyRootTreeItem(derbyView);
                treeView = derbyView;
            } else {
                ShellSqliteTreeView sqliteView = new ShellSqliteTreeView();
                sqliteView.setClient((ShellSqliteClient) driver.client());
                root = new ShellSqliteRootTreeItem(sqliteView);
                treeView = sqliteView;
            }
            treeView.root().addChild(root);
            ShellDBQueriesTreeItem queries = new ShellDBQueriesTreeItem(treeView);
            root.addChild(queries);
            ShellQueryTarget target = ShellQueryTargets.of(root);
            return new QueryUiContext(treeView, root, queries, target);
        });
    }

    private static void saveFromMainTab(QueryUiContext ui, ShellQuery query, String sql) throws Throwable {
        ShellDBQueryMainTabController controller = runOnFx(() -> {
            FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/db/query/shellDBQueryMainTab.fxml");
            ShellDBQueryMainTabController loaded = (ShellDBQueryMainTabController) result.getController();
            loaded.init(query, ui.target);
            return loaded;
        });
        runOnFx(() -> {
            Object queryArea = getField(controller, "queryArea");
            invoke(queryArea, "text", sql);
            invoke(controller, "save");
            return null;
        });
    }

    private static ShellDBQueryTreeItem addQueryItem(QueryUiContext ui, ShellQuery query) throws Throwable {
        return runOnFx(() -> {
            ShellDBQueryTreeItem item = new ShellDBQueryTreeItem(query, ui.treeView);
            ui.queries.addChild(item);
            return item;
        });
    }

    private static ShellQuery newQuery(String iid, String name, String content) {
        ShellQuery query = new ShellQuery();
        query.setIid(iid);
        query.setName(name);
        query.setContent(content);
        return query;
    }

    private static ShellQuery findQuery(String iid, String name) {
        if (name == null) {
            return null;
        }
        return ShellQueryStore.INSTANCE.list(iid).stream()
                .filter(query -> name.equalsIgnoreCase(query.getName()))
                .findFirst().orElse(null);
    }

    private static final class QueryUiContext {
        private final RichTreeView treeView;
        private final ShellDBTreeItem root;
        private final ShellDBQueriesTreeItem queries;
        private final ShellQueryTarget target;

        private QueryUiContext(RichTreeView treeView, ShellDBTreeItem root,
                               ShellDBQueriesTreeItem queries, ShellQueryTarget target) {
            this.treeView = treeView;
            this.root = root;
            this.queries = queries;
            this.target = target;
        }
    }
}
