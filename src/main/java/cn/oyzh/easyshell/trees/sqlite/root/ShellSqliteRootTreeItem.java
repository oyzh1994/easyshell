package cn.oyzh.easyshell.trees.sqlite.root;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBDatabaseScopeItem;
import cn.oyzh.easyshell.trees.db.ShellDBScopeItem;
import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.db.trigger.ShellTriggerTarget;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.query.sqlite.ShellSQLiteExecuteResult;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlite.index.SQLiteIndex;
import cn.oyzh.easyshell.sqlite.table.SQLiteTable;
import cn.oyzh.easyshell.sqlite.trigger.SQLiteTrigger;
import cn.oyzh.easyshell.sqlite.view.SQLiteView;
import cn.oyzh.easyshell.tabs.sqlite.ShellSqliteTabPane;
import cn.oyzh.easyshell.trees.db.value.ShellDBRootTreeItemValue;
import cn.oyzh.easyshell.trees.index.ShellIndexesTreeItem;
import cn.oyzh.easyshell.trees.sqlite.ShellSqliteTreeView;
import cn.oyzh.easyshell.trees.sqlite.function.ShellSqliteFunctionsTreeItem;
import cn.oyzh.easyshell.trees.sqlite.query.ShellSqliteQueriesTreeItem;
import cn.oyzh.easyshell.trees.sqlite.table.ShellSqliteTablesTreeItem;
import cn.oyzh.easyshell.trees.sqlite.terminal.ShellSqliteTerminalTreeItem;
import cn.oyzh.easyshell.trees.sqlite.view.ShellSqliteViewsTreeItem;
import cn.oyzh.easyshell.trees.trigger.ShellTriggersTreeItem;
import cn.oyzh.easyshell.util.sqlite.ShellSqliteViewFactory;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.DBIndex;
import cn.oyzh.fx.db.DBTrigger;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.database.DatabaseSVGGlyph;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;

/**
 * SQLite树根节点
 * <p>
 * SQLite 没有独立的库/模式层级，采用 FLAT 模式直接挂载分组节点。
 *
 * @author oyzh
 * @since 2026-11-02
 */
public class ShellSqliteRootTreeItem extends ShellDBTreeItem<ShellDBRootTreeItemValue, ShellSqliteClient>
        implements ShellDBScopeItem, ShellDBDatabaseScopeItem, ShellIndexTarget, ShellTriggerTarget {

    /**
     * SQLite 默认数据库名称
     */
    public static final String DEFAULT_DB_NAME = "main";

    /**
     * 构造SQLite树根节点
     *
     * @param treeView 树视图
     */
    public ShellSqliteRootTreeItem(ShellSqliteTreeView treeView) {
        super(treeView);
        super.setSortable(false);
        this.setValue(new ShellDBRootTreeItemValue(this::dbName, DatabaseSVGGlyph::new));
    }

    @Override
    public ShellSqliteTreeView getTreeView() {
        return (ShellSqliteTreeView) super.getTreeView();
    }

    @Override
    public String scopeName() {
        return DEFAULT_DB_NAME;
    }

    /**
     * 获取数据库名称。
     * <p>SQLite 单文件数据库没有独立数据库节点，根节点即默认库 main。</p>
     *
     * @return 数据库名称
     */
    @Override
    public String databaseName() {
        return DEFAULT_DB_NAME;
    }

    /**
     * 获取库名称。
     *
     * @return 库名称
     */
    @Override
    public String dbName() {
        return DEFAULT_DB_NAME;
    }

    /**
     * 获取数据库标签页
     *
     * @return 数据库标签页
     */
    public ShellSqliteTabPane tabPane() {
        return this.getTreeView().getTabPane();
    }

    /**
     * 执行SQL
     *
     * @param sql SQL
     * @return 执行结果
     */
    public DBQueryResults<ShellSQLiteExecuteResult> executeSql(String sql) {
        return (DBQueryResults<ShellSQLiteExecuteResult>) this.client().executeSql(this.dbName(),this.schema(),sql);
    }

    /**
     * 执行单条SQL
     *
     * @param sql SQL
     * @return 执行结果
     */
    public ShellSQLiteExecuteResult executeSingleSql(String sql) {
        return this.client().executeSingleSql(null, null, sql);
    }

    /**
     * 解释SQL
     *
     * @param sql SQL
     * @return 解释结果
     */
    public DBQueryResults<ShellSQLiteExecuteResult> explainSql(String sql) {
        return this.client().explainSql(sql);
    }

    /**
     * 创建扁平分组节点
     *
     * @return 分组节点列表
     */
    protected List<TreeItem<?>> createFlatChildNodes() {
        List<TreeItem<?>> items = new ArrayList<>();
        items.add(new ShellSqliteTablesTreeItem(this.getTreeView()));
        items.add(new ShellSqliteViewsTreeItem(this.getTreeView()));
        items.add(new ShellIndexesTreeItem(this.getTreeView(), this));
        items.add(new ShellTriggersTreeItem(this.getTreeView(), this));
        items.add(new ShellSqliteFunctionsTreeItem(this.getTreeView()));
        items.add(new ShellSqliteQueriesTreeItem(this.getTreeView()));
        items.add(new ShellSqliteTerminalTreeItem(this.getTreeView()));
        return items;
    }

    @Override
    public void loadChild() {
        this.clearChild();
        this.setChild(this.createFlatChildNodes());
        this.expend();
        this.doFilter();
        this.doSort();
    }

    @Override
    public void reloadChild() {
        this.loadChild();
    }

    /**
     * 新增或更新查询节点
     *
     * @param query 查询对象
     */
    public void upsertQuery(ShellQuery query) {
        ShellSqliteQueriesTreeItem queryGroup = this.child(ShellSqliteQueriesTreeItem.class);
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
        ShellSqliteQueriesTreeItem queryGroup = this.child(ShellSqliteQueriesTreeItem.class);
        if (queryGroup != null) {
            queryGroup.removeQuery(query);
        }
    }

    /**
     * 新增视图节点
     *
     * @param view 视图对象
     */
    public void addView(SQLiteView view) {
        ShellSqliteViewsTreeItem viewGroup = this.child(ShellSqliteViewsTreeItem.class);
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
        this.addView(this.client().<SQLiteView>selectView(null, null, viewName));
    }

    /**
     * 新增表节点
     *
     * @param table 表对象
     */
    public void addTable(SQLiteTable table) {
        ShellSqliteTablesTreeItem tableGroup = this.child(ShellSqliteTablesTreeItem.class);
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
        this.addTable(this.client().<SQLiteTable>selectTable(null, null, tableName));
    }

    /**
     * 刷新视图数量
     */
    public void refreshViewCount() {
        ShellSqliteViewsTreeItem viewGroup = this.child(ShellSqliteViewsTreeItem.class);
        if (viewGroup != null) {
            viewGroup.refreshCount();
        }
    }

    /**
     * 刷新表数量
     */
    public void refreshTableCount() {
        ShellSqliteTablesTreeItem tableGroup = this.child(ShellSqliteTablesTreeItem.class);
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
        FXMenuItem importData = MenuItemHelper.importData(() -> ShellSqliteViewFactory.importData(this.client()));
        FXMenuItem exportData = MenuItemHelper.exportData(() -> ShellSqliteViewFactory.exportData(this.client(), null));
        FXMenuItem dumpData = MenuItemHelper.dumpData(() -> ShellSqliteViewFactory.dumpData(this.client(), null));
        FXMenuItem runSqlFile = MenuItemHelper.runSqlFile(() -> ShellSqliteViewFactory.runSqlFile(this.client()));
        FXMenuItem transportData = MenuItemHelper.transportData(() -> ShellSqliteViewFactory.transportData(this.info()));
        items.add(importData);
        items.add(exportData);
        items.add(dumpData);
        items.add(runSqlFile);
        items.add(transportData);
        items.add(MenuItemHelper.separator());
        items.add(MenuItemHelper.reloadDatabase(this::reloadChild));
        return items;
    }

    @Override
    public String indexScope() {
        return this.dbName();
    }

    @Override
    public List<? extends DBIndex> selectIndexes() {
        return this.client().selectIndexes(this.dbName(), null, null);
    }

    @Override
    public String selectIndexDefinition(String indexName) {
        return this.client().selectIndexDefinition(this.dbName(), null, indexName);
    }

    @Override
    public void executeIndexSql(List<String> sqlList) {
        this.client().executeIndexSql(this.dbName(), null, sqlList);
    }

    @Override
    public boolean existIndex(String indexName) {
        return this.client().existIndex(this.dbName(), null, indexName);
    }

    @Override
    public void dropIndex(String indexName, String tableName) {
        this.client().dropIndex(this.dbName(), null, indexName);
    }

    @Override
    public DBIndex newIndex() {
        return new SQLiteIndex();
    }

    @Override
    public void reloadIndexes() {
        ShellIndexesTreeItem typeChild = this.child(ShellIndexesTreeItem.class);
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
    public String triggerScope() {
        return this.indexScope();
    }

    @Override
    public List<? extends DBTrigger> selectTriggers() {
        return this.client().selectTriggers(DBTriggerSelectParam.of(this.dbName(), null, null));
    }

    @Override
    public String triggerDefinition(String triggerName) {
        return ShellTriggerHelper.stripTerminator(this.client().showCreateTrigger(this.dbName(), null, triggerName));
    }

    @Override
    public void executeTriggerSql(List<String> sqlList) {
        this.client().executeTriggerSql(this.dbName(), null, sqlList);
    }

    @Override
    public boolean existTrigger(String triggerName) {
        return this.client().existTrigger(this.dbName(), null, triggerName);
    }

    @Override
    public void dropTrigger(String triggerName, String tableName) {
        this.client().dropTrigger(this.dbName(), null, triggerName, tableName);
    }

    @Override
    public DBTrigger newTrigger() {
        return new SQLiteTrigger();
    }

    @Override
    public void reloadTriggers() {
        ShellTriggersTreeItem typeChild = this.child(ShellTriggersTreeItem.class);
        if (typeChild == null) {
            return;
        }
        if (typeChild.isLoaded()) {
            typeChild.reloadChild();
        } else {
            typeChild.refresh();
        }
    }
}
