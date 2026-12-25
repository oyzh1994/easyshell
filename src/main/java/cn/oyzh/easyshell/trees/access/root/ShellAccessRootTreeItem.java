package cn.oyzh.easyshell.trees.access.root;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.access.ShellAccessClient;
import cn.oyzh.easyshell.access.object.AccessIndex;
import cn.oyzh.easyshell.access.object.AccessView;
import cn.oyzh.easyshell.query.access.ShellAccessExecuteResult;
import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.db.view.ShellViewTarget;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.tabs.access.ShellAccessTabPane;
import cn.oyzh.easyshell.trees.access.ShellAccessTreeItem;
import cn.oyzh.easyshell.trees.access.ShellAccessTreeView;
import cn.oyzh.easyshell.trees.access.table.ShellAccessTableTreeItem;
import cn.oyzh.easyshell.trees.access.terminal.ShellAccessTerminalTreeItem;
import cn.oyzh.easyshell.trees.access.view.ShellAccessViewTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBScopeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBRootTreeItemValue;
import cn.oyzh.easyshell.util.access.ShellAccessViewFactory;
import cn.oyzh.easyshell.util.db.ShellDBCopyHelper;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.database.AccessSVGGlyph;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Access 树根节点。
 * <p>
 * 与 SQLite 类似的 FLAT 结构：根节点挂载表、视图、索引、查询与终端分组。
 * Access/Jet 不支持触发器、函数与过程，故不提供这些分组。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class ShellAccessRootTreeItem extends ShellAccessTreeItem<ShellDBRootTreeItemValue>
        implements ShellDBScopeItem, ShellIndexTarget, ShellViewTarget<ShellAccessClient> {

    /**
     * 构造 Access 树根节点
     *
     * @param treeView 树视图
     */
    public ShellAccessRootTreeItem(ShellAccessTreeView treeView) {
        super(treeView);
        super.setSortable(false);
        this.setValue(new ShellDBRootTreeItemValue(this::dbName, AccessSVGGlyph::new));
    }

    @Override
    public ShellAccessTreeView getTreeView() {
        return (ShellAccessTreeView) super.getTreeView();
    }

    @Override
    public String scopeName() {
        return this.dbName();
    }

    @Override
    public String dbName() {
        ShellAccessClient client = this.client();
        return client == null ? ShellAccessClient.DEFAULT_DB_NAME : client.scopeName();
    }

    @Override
    public String schema() {
        return null;
    }

    /**
     * Access 的函数列表不受支持，公共函数节点不展示重命名、删除与克隆入口。
     */
    @Override
    public boolean supportFunctionRename() {
        return false;
    }

    @Override
    public boolean supportFunctionDrop() {
        return false;
    }

    @Override
    public boolean supportFunctionClone() {
        return false;
    }

    @Override
    public ShellDBViewsTreeItem<ShellAccessClient> getViewTypeChild() {
        return this.child(ShellDBViewsTreeItem.class);
    }

    @Override
    public DBView newView() {
        return new AccessView();
    }

    /**
     * 获取数据库标签页
     *
     * @return 数据库标签页
     */
    public ShellAccessTabPane tabPane() {
        return this.getTreeView().getTabPane();
    }

    /**
     * 执行 SQL
     *
     * @param sql SQL
     * @return 执行结果
     */
    @SuppressWarnings("unchecked")
    public DBQueryResults<ShellAccessExecuteResult> executeSql(String sql) {
        return (DBQueryResults<ShellAccessExecuteResult>) this.client().executeSql(this.dbName(), this.schema(), sql);
    }

    /**
     * 执行单条 SQL
     *
     * @param sql SQL
     * @return 执行结果
     */
    public ShellAccessExecuteResult executeSingleSql(String sql) {
        return this.client().executeSingleSql(this.dbName(), this.schema(), sql);
    }

    /**
     * 解释 SQL
     *
     * @param sql SQL
     * @return 解释结果
     */
    @SuppressWarnings("unchecked")
    public DBQueryResults<ShellAccessExecuteResult> explainSql(String sql) {
        return (DBQueryResults<ShellAccessExecuteResult>) this.client().explainSql(this.dbName(), this.schema(), sql);
    }

    /**
     * 创建扁平分组节点
     *
     * @return 分组节点列表
     */
    protected List<TreeItem<?>> createFlatChildNodes() {
        List<TreeItem<?>> items = new ArrayList<>();
        items.add(new ShellDBTablesTreeItem<ShellAccessClient>(this.getTreeView()));
        items.add(new ShellDBViewsTreeItem<ShellAccessClient>(this.getTreeView()));
        items.add(new ShellDBIndexesTreeItem(this.getTreeView(), this));
        items.add(new ShellDBQueriesTreeItem<ShellAccessClient>(this.getTreeView()));
        items.add(new ShellAccessTerminalTreeItem(this.getTreeView()));
        return items;
    }

    @Override
    public void loadChild() {
        this.clearChild();
        this.setChild(this.createFlatChildNodes());
        this.expend();
        this.doFilter();
        this.doSort();
        super.loadChild();
    }

    /**
     * 新增或更新查询节点
     *
     * @param query 查询对象
     */
    public void upsertQuery(ShellQuery query) {
        ShellDBQueriesTreeItem<ShellAccessClient> queryGroup = this.child(ShellDBQueriesTreeItem.class);
        if (queryGroup != null) {
            queryGroup.upsertQuery(query);
        }
    }

    /**
     * 删除查询节点
     *
     * @param query 查询对象
     */
    public void removeQuery(ShellQuery query) {
        ShellDBQueriesTreeItem<ShellAccessClient> queryGroup = this.child(ShellDBQueriesTreeItem.class);
        if (queryGroup != null) {
            queryGroup.removeQuery(query);
        }
    }

    /**
     * 新增视图节点
     *
     * @param view 视图对象
     */
    public void addView(DBView view) {
        ShellDBViewsTreeItem<ShellAccessClient> viewGroup = this.child(ShellDBViewsTreeItem.class);
        if (viewGroup != null && view != null) {
            viewGroup.addView(view);
        }
    }

    /**
     * 新增视图节点
     *
     * @param viewName 视图名称
     */
    public void addView(String viewName) {
        if (StringUtil.isBlank(viewName)) {
            return;
        }
        this.addView((DBView) this.client().selectView(this.client().viewParam(null, null, viewName)));
    }

    /**
     * 新增表节点
     *
     * @param table 表对象
     */
    public void addTable(DBTable table) {
        ShellDBTablesTreeItem<ShellAccessClient> tableGroup = this.child(ShellDBTablesTreeItem.class);
        if (tableGroup != null && table != null) {
            tableGroup.addTable(table);
        }
    }

    /**
     * 新增表节点
     *
     * @param tableName 表名称
     */
    public void addTable(String tableName) {
        if (StringUtil.isBlank(tableName)) {
            return;
        }
        this.addTable((DBTable) this.client().selectTable(this.client().tableParam(null, null, tableName)));
    }

    /**
     * 刷新视图数量
     */
    public void refreshViewCount() {
        ShellDBViewsTreeItem<ShellAccessClient> viewGroup = this.child(ShellDBViewsTreeItem.class);
        if (viewGroup != null) {
            viewGroup.refreshCount();
        }
    }

    /**
     * 刷新表数量
     */
    public void refreshTableCount() {
        ShellDBTablesTreeItem<ShellAccessClient> tableGroup = this.child(ShellDBTablesTreeItem.class);
        if (tableGroup != null) {
            tableGroup.refreshCount();
        }
    }

    @Override
    public void onPrimaryDoubleClick() {
        this.tabPane().showHome();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        items.add(MenuItemHelper.reloadDatabase(this::reloadChild));
        items.add(MenuItemHelper.separator());
        items.add(MenuItemHelper.importData(() -> ShellAccessViewFactory.importData(this.client())));
        items.add(MenuItemHelper.exportData(() -> ShellAccessViewFactory.exportData(this.client(), null)));
        items.add(MenuItemHelper.dumpData(() -> ShellAccessViewFactory.dumpData(this.client(), null)));
        items.add(MenuItemHelper.runSqlFile(() -> ShellAccessViewFactory.runSqlFile(this.client())));
        items.add(MenuItemHelper.transportData(() -> ShellAccessViewFactory.transportData(this.connect())));
        ShellDBCopyHelper.appendCopyMenu(items, this.dbName(), ShellDBCopyHelper.qualifiedName(
                this.getDialect(), this.dbName()));
        return items;
    }

    @Override
    public String indexScope() {
        return this.dbName();
    }

    @Override
    public List<? extends DBIndex> selectIndexes() {
        return this.client().selectIndexes(this.client().indexesParam(this.dbName(), null, null));
    }

    @Override
    public String selectIndexDefinition(DBIndex index) {
        return this.client().selectIndexDefinition(this.client().index(this.dbName(), null, index.getName()));
    }

    @Override
    public void dropIndex(DBIndex index) {
        this.client().dropIndex(index);
    }

    @Override
    public void executeIndexSql(List<String> sqlList) {
        this.client().executeIndexSql(this.dbName(), null, sqlList);
    }

    @Override
    public boolean existIndex(String indexName) {
        return this.client().existIndex(this.client().index(this.dbName(), null, indexName));
    }

    @Override
    public DBIndex newIndex() {
        return new AccessIndex();
    }

    @Override
    public void reloadIndexes() {
        ShellDBIndexesTreeItem typeChild = this.child(ShellDBIndexesTreeItem.class);
        if (typeChild == null) {
            return;
        }
        if (typeChild.isLoaded()) {
            typeChild.reloadChild();
        } else {
            typeChild.refresh();
        }
    }

    @Override
    public ShellDBTableTreeItem<?, ?, ShellAccessClient, ?> newTableNode(DBTable table) {
        return new ShellAccessTableTreeItem(table, this.getTreeView());
    }

    @Override
    public ShellDBViewTreeItem<?, ?, ShellAccessClient, ?> newViewNode(DBView view) {
        return new ShellAccessViewTreeItem(view, this.getTreeView());
    }
}
