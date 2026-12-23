package cn.oyzh.easyshell.trees.sqlite.root;

import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBScopeItem;
import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.db.trigger.ShellTriggerTarget;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.query.sqlite.ShellSQLiteExecuteResult;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlite.object.SQLiteIndex;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.easyshell.sqlite.object.SQLiteTrigger;
import cn.oyzh.easyshell.sqlite.object.SQLiteView;
import cn.oyzh.easyshell.tabs.sqlite.ShellSqliteTabPane;
import cn.oyzh.easyshell.trees.db.value.ShellDBRootTreeItemValue;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.sqlite.ShellSqliteTreeView;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.sqlite.terminal.ShellSqliteTerminalTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
import cn.oyzh.easyshell.util.sqlite.ShellSqliteViewFactory;
import cn.oyzh.easyshell.util.db.ShellDBCopyHelper;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DatabaseSVGGlyph;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.sqlite.view.ShellSqliteViewTreeItem;
import cn.oyzh.easyshell.trees.sqlite.table.ShellSqliteTableTreeItem;
import cn.oyzh.easyshell.db.view.ShellViewTarget;

/**
 * SQLite树根节点
 * <p>
 * SQLite 没有独立的库/模式层级，采用 FLAT 模式直接挂载分组节点。
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class ShellSqliteRootTreeItem extends ShellDBTreeItem<ShellDBRootTreeItemValue, ShellSqliteClient>
        // 旧实现曾额外实现 ShellDBDatabaseScopeItem，该标记接口已整段注释保留（见 ShellDBDatabaseScopeItem.java）
        implements ShellDBScopeItem, ShellIndexTarget, ShellTriggerTarget, ShellViewTarget<ShellSqliteClient> {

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

    @Override
    public String dbName() {
        return DEFAULT_DB_NAME;
    }

    // 旧实现：函数分组查找已由 ShellDBTreeItem#getFunctionTypeChild 统一提供，原文注释保留待清理

    /**
     * SQLite 的函数列表来自 PRAGMA function_list，均为不可持久化的内置函数，
     * 因此公共函数节点不展示重命名、删除与克隆入口。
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

    /**
     * 获取视图分组子节点（集中式视图设计页新建挂树用）
     *
     * @return 视图分组节点
     */
    @Override
    public ShellDBViewsTreeItem<ShellSqliteClient> getViewTypeChild() {
        return this.child(ShellDBViewsTreeItem.class);
    }

    /**
     * 新建 SQLite 视图对象
     *
     * @return 视图对象
     */
    @Override
    public DBView newView() {
        return new SQLiteView();
    }

    // 旧实现：库名经 ShellDBDatabaseScopeItem#databaseName() 回答，与 dbName() 重复，原文注释保留待清理
//    @Override
//    public String databaseName() {
//        return DEFAULT_DB_NAME;
//    }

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
        items.add(new ShellDBTablesTreeItem<ShellSqliteClient>(this.getTreeView()));
        items.add(new ShellDBViewsTreeItem<ShellSqliteClient>(this.getTreeView()));
        items.add(new ShellDBIndexesTreeItem(this.getTreeView(), this));
        items.add(new ShellDBTriggersTreeItem(this.getTreeView(), this));
        items.add(new ShellDBFunctionsTreeItem<ShellSqliteClient>(this.getTreeView()));
        items.add(new ShellDBQueriesTreeItem<ShellSqliteClient>(this.getTreeView()));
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
        super.loadChild();
    }

    /**
     * 新增或更新查询节点
     *
     * @param query 查询对象
     */
    public void upsertQuery(ShellQuery query) {
        ShellDBQueriesTreeItem<ShellSqliteClient> queryGroup = this.child(ShellDBQueriesTreeItem.class);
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
        ShellDBQueriesTreeItem<ShellSqliteClient> queryGroup = this.child(ShellDBQueriesTreeItem.class);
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
        ShellDBViewsTreeItem<ShellSqliteClient> viewGroup = this.child(ShellDBViewsTreeItem.class);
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
        this.addView(this.client().selectView(this.client().viewParam(null, null, viewName)));
    }

    /**
     * 新增表节点
     *
     * @param table 表对象
     */
    public void addTable(SQLiteTable table) {
        ShellDBTablesTreeItem<ShellSqliteClient> tableGroup = this.child(ShellDBTablesTreeItem.class);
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
        this.addTable(this.client().selectTable(this.client().tableParam(null, null, tableName)));
    }

    /**
     * 刷新视图数量
     */
    public void refreshViewCount() {
        ShellDBViewsTreeItem<ShellSqliteClient> viewGroup = this.child(ShellDBViewsTreeItem.class);
        if (viewGroup != null) {
            viewGroup.refreshCount();
        }
    }

    /**
     * 刷新表数量
     */
    public void refreshTableCount() {
        ShellDBTablesTreeItem<ShellSqliteClient> tableGroup = this.child(ShellDBTablesTreeItem.class);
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
        // SQLite 根节点同时承担库节点角色，按 MySQL 库节点菜单顺序：刷新前置，数据操作成组置后
        items.add(MenuItemHelper.reloadDatabase(this::reloadChild));
        items.add(MenuItemHelper.separator());
        items.add(MenuItemHelper.importData(() -> ShellSqliteViewFactory.importData(this.client())));
        items.add(MenuItemHelper.exportData(() -> ShellSqliteViewFactory.exportData(this.client(), null)));
        items.add(MenuItemHelper.dumpData(() -> ShellSqliteViewFactory.dumpData(this.client(), null)));
        items.add(MenuItemHelper.runSqlFile(() -> ShellSqliteViewFactory.runSqlFile(this.client())));
        items.add(MenuItemHelper.transportData(() -> ShellSqliteViewFactory.transportData(this.connect())));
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

    /**
     * 创建表节点
     *
     * @param table 表对象
     * @return 表节点
     */
    @Override
    public ShellDBTableTreeItem<?, ?, ShellSqliteClient, ?> newTableNode(DBTable table) {
        return new ShellSqliteTableTreeItem((SQLiteTable) table, this.getTreeView());
    }

    /**
     * 创建视图节点
     *
     * @param view 视图对象
     * @return 视图节点
     */
    @Override
    public ShellDBViewTreeItem<?, ?, ShellSqliteClient, ?> newViewNode(DBView view) {
        return new ShellSqliteViewTreeItem((SQLiteView) view, this.getTreeView());
    }

    @Override
    public DBIndex newIndex() {
        return new SQLiteIndex();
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
    public String triggerScope() {
        return this.indexScope();
    }

    @Override
    public List<? extends DBTrigger> selectTriggers() {
        return this.client().selectTriggers(DBTriggerSelectParam.of(this.dbName(), null, null));
    }

    @Override
    public String triggerDefinition(DBTrigger trigger) {
        return ShellTriggerHelper.stripTerminator(this.client().showCreateTrigger(trigger));
    }

    @Override
    public void executeTriggerSql(List<String> sqlList) {
        this.client().executeTriggerSql(this.dbName(), null, sqlList);
    }

    @Override
    public boolean existTrigger(String triggerName) {
        return this.client().existTrigger(this.client().trigger(this.dbName(), null, triggerName));
    }

    @Override
    public void dropTrigger(DBTrigger trigger) {
        this.client().dropTrigger(trigger);
    }

    @Override
    public DBTrigger newTrigger() {
        return new SQLiteTrigger();
    }

    @Override
    public void reloadTriggers() {
        ShellDBTriggersTreeItem typeChild = this.child(ShellDBTriggersTreeItem.class);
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
