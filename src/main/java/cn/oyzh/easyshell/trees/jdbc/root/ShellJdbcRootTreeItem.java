package cn.oyzh.easyshell.trees.jdbc.root;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.jdbc.ShellJdbcHelper;
import cn.oyzh.easyshell.jdbc.object.JdbcDatabase;
import cn.oyzh.easyshell.jdbc.object.JdbcSchema;
import cn.oyzh.easyshell.tabs.jdbc.ShellJdbcTabPane;
import cn.oyzh.easyshell.trees.db.ShellDBScopeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProceduresTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTypesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBRootTreeItemValue;
import cn.oyzh.easyshell.trees.jdbc.ShellJdbcScopeItemTreeItem;
import cn.oyzh.easyshell.trees.jdbc.ShellJdbcScopeTreeItem;
import cn.oyzh.easyshell.trees.jdbc.ShellJdbcTreeView;
import cn.oyzh.easyshell.trees.jdbc.database.ShellJdbcDatabaseTreeItem;
import cn.oyzh.easyshell.trees.jdbc.schema.ShellJdbcSchemaTreeItem;
import cn.oyzh.easyshell.trees.jdbc.table.ShellJdbcTablesTreeItem;
import cn.oyzh.easyshell.trees.jdbc.terminal.ShellJdbcTerminalTreeItem;
import cn.oyzh.easyshell.trees.jdbc.view.ShellJdbcViewsTreeItem;
import cn.oyzh.easyshell.util.db.ShellDBCopyHelper;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcViewFactory;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.database.DatabaseSVGGlyph;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * 通用 JDBC 树根节点。
 * <p>
 * 按标准 JDBC 元数据层级展示：连接根节点 → 库（catalog）节点 → 模式（schema）节点 → 表/视图等对象。
 * 驱动能力不同时自动降级：
 * <ul>
 *     <li>驱动提供库与模式：根 → 库 → 模式 → 分组；</li>
 *     <li>驱动只提供库（如 MySQL）：根 → 库 → 分组；</li>
 *     <li>驱动只提供模式（如 Oracle）：根 → 模式 → 分组；</li>
 *     <li>两者都不提供（如 SQLite）：根直接挂分组。</li>
 * </ul>
 * 根节点仍保留当前连接作用域能力，供主页新建查询、终端等未指定节点的入口回退使用。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ShellJdbcRootTreeItem extends ShellJdbcScopeItemTreeItem<ShellDBRootTreeItemValue> {

    /**
     * 构造通用 JDBC 树根节点
     *
     * @param treeView 树视图
     */
    public ShellJdbcRootTreeItem(ShellJdbcTreeView treeView) {
        super(treeView);
        super.setSortable(false);
        this.setValue(new ShellDBRootTreeItemValue(() -> ShellJdbcHelper.displayDatabase(this.dbName()),
                DatabaseSVGGlyph::new));
    }

    @Override
    public ShellJdbcTreeView getTreeView() {
        return (ShellJdbcTreeView) super.getTreeView();
    }

    @Override
    public String scopeName() {
        String dbName = this.dbName();
        if (StringUtil.isBlank(dbName)) {
            ShellConnect connect = this.connect();
            return connect == null ? null : connect.getName();
        }
        return dbName;
    }

    @Override
    public String dbName() {
        ShellJdbcClient client = this.client();
        if (client == null) {
            return null;
        }
        String catalog = client.currentCatalog();
        if (StringUtil.isBlank(catalog)) {
            catalog = client.currentSchema();
        }
        return catalog;
    }

    @Override
    public String schema() {
        ShellJdbcClient client = this.client();
        return client == null ? null : client.currentSchema();
    }

    @Override
    public String dataScope() {
        ShellJdbcClient client = this.client();
        if (client == null) {
            return this.dbName();
        }
        return ShellJdbcHelper.scopeName(
                client.supportCatalogs() ? this.dbName() : null,
                client.supportSchemas() ? this.schema() : null);
    }

    /**
     * 获取数据库标签页
     *
     * @return 数据库标签页
     */
    public ShellJdbcTabPane tabPane() {
        return this.getTreeView().getTabPane();
    }

    /**
     * 执行 SQL
     *
     * @param sql SQL
     * @return 执行结果
     */
    @SuppressWarnings("unchecked")
    public DBQueryResults<cn.oyzh.easyshell.query.jdbc.ShellJdbcExecuteResult> executeSql(String sql) {
        return (DBQueryResults<cn.oyzh.easyshell.query.jdbc.ShellJdbcExecuteResult>) this.client().executeSql(this.dbName(), this.schema(), sql);
    }

    /**
     * 执行单条 SQL
     *
     * @param sql SQL
     * @return 执行结果
     */
    public cn.oyzh.easyshell.query.jdbc.ShellJdbcExecuteResult executeSingleSql(String sql) {
        return this.client().executeSingleSql(this.dbName(), this.schema(), sql);
    }

    /**
     * 解释 SQL
     *
     * @param sql SQL
     * @return 解释结果
     */
    @SuppressWarnings("unchecked")
    public DBQueryResults<cn.oyzh.easyshell.query.jdbc.ShellJdbcExecuteResult> explainSql(String sql) {
        return (DBQueryResults<cn.oyzh.easyshell.query.jdbc.ShellJdbcExecuteResult>) this.client().explainSql(this.dbName(), this.schema(), sql);
    }

    /**
     * 创建当前作用域的分组节点（表、视图、查询、终端）
     *
     * @return 分组节点列表
     */
    protected List<TreeItem<?>> createGroupNodes() {
        List<TreeItem<?>> items = new ArrayList<>();
        items.add(new ShellJdbcTablesTreeItem(this.getTreeView()));
        items.add(new ShellJdbcViewsTreeItem(this.getTreeView()));
        items.add(new ShellDBIndexesTreeItem(this.getTreeView(), this));
        items.add(new ShellDBTriggersTreeItem(this.getTreeView(), this));
        items.add(new ShellDBFunctionsTreeItem<ShellJdbcClient>(this.getTreeView()));
        items.add(new ShellDBProceduresTreeItem<ShellJdbcClient>(this.getTreeView()));
        // 无模式层级的驱动（如 SQLite）在根节点同样提供类型分组
        items.add(new ShellDBTypesTreeItem(this.getTreeView(), this));
        items.add(new ShellDBQueriesTreeItem<ShellJdbcClient>(this.getTreeView()));
        items.add(new ShellJdbcTerminalTreeItem(this.getTreeView()));
        return items;
    }

    /**
     * 创建库节点列表
     *
     * @return 库节点列表
     */
    protected List<TreeItem<?>> createDatabaseNodes() {
        List<TreeItem<?>> list = new ArrayList<>();
        for (cn.oyzh.fx.db.DBDatabase database : this.client().selectDatabases()) {
            if (database instanceof JdbcDatabase jdbcDatabase) {
                list.add(new ShellJdbcDatabaseTreeItem(jdbcDatabase, this.getTreeView()));
            }
        }
        return list;
    }

    /**
     * 创建模式节点列表（无库层级的驱动直接挂根节点下）
     *
     * @return 模式节点列表
     */
    protected List<TreeItem<?>> createSchemaNodes() {
        List<TreeItem<?>> list = new ArrayList<>();
        for (cn.oyzh.fx.db.DBSchema schema : this.client().selectSchemas(null)) {
            if (schema instanceof JdbcSchema jdbcSchema) {
                list.add(new ShellJdbcSchemaTreeItem(jdbcSchema, this.getTreeView()));
            }
        }
        return list;
    }

    @Override
    public void loadChild() {
        this.clearChild();
        List<TreeItem<?>> list = new ArrayList<>();
        ShellJdbcClient client = this.client();
        if (client != null) {
            if (client.supportCatalogs()) {
                list.addAll(this.createDatabaseNodes());
            } else if (client.supportSchemas()) {
                list.addAll(this.createSchemaNodes());
            }
        }
        if (list.isEmpty()) {
            list.addAll(this.createGroupNodes());
        }
        this.setChild(list);
        this.expend();
        this.doFilter();
        this.doSort();
        super.loadChild();
    }

    /**
     * 按作用域递归查找查询分组
     *
     * @param node   当前节点
     * @param dbName 库名称
     * @param schema 模式名称
     * @return 查询分组
     */
    @SuppressWarnings("unchecked")
    private static ShellDBQueriesTreeItem<ShellJdbcClient> findQueryGroup(TreeItem<?> node, String dbName, String schema) {
        if (node instanceof ShellDBQueriesTreeItem<?> group) {
            if (group.getParent() instanceof ShellDBTreeItem<?, ?> parent
                    && StringUtil.equals(parent.dbName(), dbName)
                    && StringUtil.equals(parent.schema(), schema)) {
                return (ShellDBQueriesTreeItem<ShellJdbcClient>) group;
            }
        }
        for (TreeItem<?> child : node.getChildren()) {
            ShellDBQueriesTreeItem<ShellJdbcClient> found = findQueryGroup(child, dbName, schema);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    /**
     * 新增或更新查询节点
     *
     * @param query 查询对象
     */
    public void upsertQuery(ShellQuery query) {
        ShellDBQueriesTreeItem<ShellJdbcClient> queryGroup = findQueryGroup(this, query.getDbName(), query.getSchema());
        if (queryGroup == null) {
            queryGroup = this.child(ShellDBQueriesTreeItem.class);
        }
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
        ShellDBQueriesTreeItem<ShellJdbcClient> queryGroup = findQueryGroup(this, query.getDbName(), query.getSchema());
        if (queryGroup == null) {
            queryGroup = this.child(ShellDBQueriesTreeItem.class);
        }
        if (queryGroup != null) {
            queryGroup.removeQuery(query);
        }
    }

    /**
     * 递归查找指定类型的分组节点
     *
     * @param node 当前节点
     * @param type 分组类型
     * @param <T>  分组类型
     * @return 分组节点
     */
    @SuppressWarnings("unchecked")
    private static <T> T findGroup(TreeItem<?> node, Class<T> type) {
        if (type.isInstance(node)) {
            return (T) node;
        }
        for (TreeItem<?> child : node.getChildren()) {
            T found = findGroup(child, type);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    /**
     * 新增表节点
     *
     * @param table 表对象
     */
    public void addTable(DBTable table) {
        ShellDBTablesTreeItem<ShellJdbcClient> tableGroup = findGroup(this, ShellDBTablesTreeItem.class);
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
        this.addTable((DBTable) this.client().selectTable(this.client().tableParam(this.dbName(), this.schema(), tableName)));
    }

    /**
     * 新增视图节点
     *
     * @param view 视图对象
     */
    public void addView(DBView view) {
        ShellDBViewsTreeItem<ShellJdbcClient> viewGroup = findGroup(this, ShellDBViewsTreeItem.class);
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
        this.addView((DBView) this.client().selectView(this.client().viewParam(this.dbName(), this.schema(), viewName)));
    }

    /**
     * 刷新表数量
     */
    public void refreshTableCount() {
        ShellDBTablesTreeItem<ShellJdbcClient> tableGroup = findGroup(this, ShellDBTablesTreeItem.class);
        if (tableGroup != null) {
            tableGroup.refreshCount();
        }
    }

    /**
     * 刷新视图数量
     */
    public void refreshViewCount() {
        ShellDBViewsTreeItem<ShellJdbcClient> viewGroup = findGroup(this, ShellDBViewsTreeItem.class);
        if (viewGroup != null) {
            viewGroup.refreshCount();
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
        items.add(MenuItemHelper.runSqlFile(() -> ShellJdbcViewFactory.runSqlFile(this.client())));
        ShellDBCopyHelper.appendCopyMenu(items, this.dbName(), ShellDBCopyHelper.qualifiedName(
                this.getDialect(), this.dbName()));
        return items;
    }

    /**
     * 创建表节点
     *
     * @param table 表对象
     * @return 表节点
     */
    @Override
    public cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem<?, ?, ShellJdbcClient, ?> newTableNode(DBTable table) {
        return new cn.oyzh.easyshell.trees.jdbc.table.ShellJdbcTableTreeItem(table, this.getTreeView());
    }

    /**
     * 创建视图节点
     *
     * @param view 视图对象
     * @return 视图节点
     */
    @Override
    public cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem<?, ?, ShellJdbcClient, ?> newViewNode(DBView view) {
        return new cn.oyzh.easyshell.trees.jdbc.view.ShellJdbcViewTreeItem(view, this.getTreeView());
    }
}
