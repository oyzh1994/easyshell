package cn.oyzh.easyshell.trees.hsqldb.root;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.easyshell.trees.db.ShellDBScopeItem;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.hsqldb.object.HsqldbSchema;
import cn.oyzh.easyshell.hsqldb.object.HsqldbTable;
import cn.oyzh.easyshell.hsqldb.object.HsqldbView;
import cn.oyzh.easyshell.query.hsqldb.ShellHsqldbExecuteResult;
import cn.oyzh.easyshell.store.ShellQueryStore;
import cn.oyzh.easyshell.tabs.hsqldb.ShellHsqldbTabPane;
import cn.oyzh.easyshell.trees.db.value.ShellDBRootTreeItemValue;
import cn.oyzh.easyshell.trees.hsqldb.ShellHsqldbTreeView;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.hsqldb.schema.ShellHsqldbSchemaTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.util.hsqldb.ShellHsqldbViewFactory;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.plus.gui.svg.glyph.database.SchemaSVGGlyph;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.TreeItem;

import java.util.List;
import javafx.scene.control.MenuItem;
import java.util.ArrayList;

/**
 * Hsqldb树根节点
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellHsqldbRootTreeItem extends ShellDBTreeItem<ShellDBRootTreeItemValue, ShellHsqldbClient>
        // 旧实现曾额外实现 ShellDBDatabaseScopeItem，该标记接口已整段注释保留（见 ShellDBDatabaseScopeItem.java）
        implements ShellDBScopeItem {

    /**
     * 构造Hsqldb树根节点
     *
     * @param treeView 树视图
     */
    public ShellHsqldbRootTreeItem(ShellHsqldbTreeView treeView) {
        super(treeView);
        super.setSortable(false);
        this.setValue(new ShellDBRootTreeItemValue(I18nHelper::schema, SchemaSVGGlyph::new));
    }

    @Override
    public String dbName() {
        // 旧实现：return this.databaseName();（已内联，原文注释保留待清理）
        ShellHsqldbClient client = this.client();
        return client == null ? null : client.defaultDatabaseName();
    }

    // 旧实现：通过 ShellDBDatabaseScopeItem#databaseName() 提供库名，原文注释保留待清理
//    @Override
//    public String databaseName() {
//        ShellHsqldbClient client = this.client();
//        return client == null ? null : client.defaultDatabaseName();
//    }

    @Override
    public String scopeName() {
        ShellHsqldbClient client = this.client();
        return client == null ? null : client.schema();
    }

    @Override
    public String schema() {
        return this.scopeName();
    }

    @Override
    public ShellHsqldbTreeView getTreeView() {
        return (ShellHsqldbTreeView) super.getTreeView();
    }

    /**
     * 获取数据库标签页
     *
     * @return 数据库标签页
     */
    public ShellHsqldbTabPane tabPane() {
        return this.getTreeView().getTabPane();
    }

    /**
     * 执行SQL
     *
     * @param sql SQL
     * @return 执行结果
     */
    public DBQueryResults<ShellHsqldbExecuteResult> executeSql(String sql) {
        return this.client().executeSql(
                this.dbName(), this.scopeName(), sql);
    }

    /**
     * 执行SQL
     *
     * @param schema 模式名称
     * @param sql    SQL
     * @return 执行结果
     */
    public DBQueryResults<ShellHsqldbExecuteResult> executeSql(String schema, String sql) {
        return this.client().executeSql(this.dbName(), schema, sql);
    }

    /**
     * 执行单条SQL
     *
     * @param sql SQL
     * @return 执行结果
     */
    public ShellHsqldbExecuteResult executeSingleSql(String sql) {
        return this.client().executeSingleSql(this.dbName(), this.scopeName(), sql);
    }

    /**
     * 执行单条SQL
     *
     * @param schema 模式名称
     * @param sql    SQL
     * @return 执行结果
     */
    public ShellHsqldbExecuteResult executeSingleSql(String schema, String sql) {
        return this.client().executeSingleSql(this.dbName(), schema, sql);
    }

    /**
     * 解释SQL
     *
     * @param sql SQL
     * @return 解释结果
     */
    public DBQueryResults<ShellHsqldbExecuteResult> explainSql(String sql) {
        return this.client().explainSql(this.dbName(), this.scopeName(), sql);
    }

    /**
     * 解释SQL
     *
     * @param schema 模式名称
     * @param sql    SQL
     * @return 解释结果
     */
    public DBQueryResults<ShellHsqldbExecuteResult> explainSql(String schema, String sql) {
        return this.client().explainSql(this.dbName(), schema, sql);
    }

    /**
     * 加载Scopes
     *
     * @return 结果集合
     */
    protected List<HsqldbSchema> loadScopes() {
        return this.client().selectSchemas();
    }

    /**
     * 加载作用域
     *
     * @param name 名称
     * @return 处理结果
     */
    protected HsqldbSchema loadScope(String name) {
        return this.client().findSchema(name);
    }

    /**
     * 创建作用域节点
     *
     * @param schema 参数
     * @return 处理结果
     */
    protected ShellHsqldbSchemaTreeItem createScopeNode(HsqldbSchema schema) {
        return new ShellHsqldbSchemaTreeItem(schema, this.getTreeView());
    }

    /**
     * 获取show添加作用域
     *
     * @return 结果字符串
     */
    protected String showAddScope() {
        StageAdapter adapter = ShellHsqldbViewFactory.addSchema(this);
        return adapter == null ? null : adapter.getProp("databaseName");
    }

    @Override
    public void loadChild() {
        this.clearChild();
        List<TreeItem<?>> list = new ArrayList<>();
        for (HsqldbSchema scope : this.loadScopes()) {
            TreeItem<?> node = this.createScopeNode(scope);
            if (node != null) {
                list.add(node);
            }
        }
        this.setChild(list);
        this.expend();
        this.doFilter();
        this.doSort();
        super.loadChild();
    }

    @Override
    public void clearChild() {
        for (TreeItem<?> child : this.unfilteredChildren()) {
            if (child instanceof ShellHsqldbSchemaTreeItem item) {
                item.closeDB();
            }
        }
        super.clearChild();
    }

    /**
     * 新增模式
     */
    protected void addScope() {
        String name = this.showAddScope();
        if (StringUtil.isNotBlank(name)) {
            this.addScopeNode(name);
        }
    }

    /**
     * 新增模式节点
     *
     * @param name 模式名称
     */
    public void addScopeNode(String name) {
        HsqldbSchema scope = this.loadScope(name);
        if (scope != null) {
            TreeItem<?> node = this.createScopeNode(scope);
            if (node != null) {
                this.addChild(node);
            }
        }
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        items.add(MenuItemHelper.addSchema(this::addScope));
        items.add(MenuItemHelper.reloadSchema(this::reloadChild));
        this.appendMenuItems(items);
        return items;
    }

    /**
     * 追加其他菜单
     *
     * @param items 菜单列表
     */
    protected void appendMenuItems(List<MenuItem> items) {
    }

    @Override
    public void onPrimaryDoubleClick() {
        this.tabPane().showHome();
    }

    /**
     * 新增或更新查询节点
     *
     * @param query 查询对象
     */
    public void upsertQuery(ShellQuery query) {
        // 旧实现：this.queryGroup(query.getDbName())（把库名当模式名，找不到 PUBLIC 查询分组）。
        // 查询按「库+模式」存储，这里按模式维度定位分组；历史查询 schema 为空时回退默认模式。
        ShellDBQueriesTreeItem<ShellHsqldbClient> queryGroup = this.queryGroup(query.getSchema());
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
        // 旧实现：this.queryGroup(query.getDbName())（同上，库名不能当模式名）。
        ShellDBQueriesTreeItem<ShellHsqldbClient> queryGroup = this.queryGroup(query.getSchema());
        if (queryGroup != null) {
            queryGroup.removeQuery(query);
        }
    }

    /**
     * 获取查询分组节点
     *
     * @param schema 模式名称
     * @return 查询分组节点
     */
    private ShellDBQueriesTreeItem<ShellHsqldbClient> queryGroup(String schema) {
        ShellHsqldbSchemaTreeItem schemaItem = this.schemaGroup(
                StringUtil.blankToDefault(schema, this.client().schema()));
        if (schemaItem == null) {
            return null;
        }
        if (!schemaItem.isLoaded()) {
            schemaItem.loadChild();
        }
        return schemaItem.child(ShellDBQueriesTreeItem.class);
    }

    /**
     * 判断模式是否存在
     *
     * @param schema 模式名称
     * @return 是否存在
     */
    public boolean existSchema(String schema) {
        return this.client().findSchema(schema) != null;
    }

    /**
     * 添加模式节点
     *
     * @param schema 模式
     */
    public void addSchema(HsqldbSchema schema) {
        if (schema != null && this.schemaGroup(schema.getName()) == null) {
            this.addChild(new ShellHsqldbSchemaTreeItem(schema, this.getTreeView()));
            this.doFilter();
            this.doSort();
            this.expend();
        }
    }

    @Override
    public void schemaRenamed(String oldName, String newName) {
        List<ShellQuery> queries = ShellQueryStore.INSTANCE.list(
                this.connect().getId(), oldName);
        this.tabPane().closeSchemaTabs(oldName);
        ShellHsqldbSchemaTreeItem item = this.schemaGroup(newName);
        if (item != null) {
            item.setSchemaName(newName);
        }
        if (queries != null) {
            for (ShellQuery query : queries) {
                query.setDbName(newName);
                ShellQueryStore.INSTANCE.update(query);
            }
        }
        this.doSort();
    }

    /**
     * 执行 renameSchema 操作。
     *
     * @param originalName original名称。
     * @param targetName 目标名称。
     */
    public void renameSchema(String originalName, String targetName) {
        this.client().renameSchema(originalName, targetName);
    }

    /**
     * 删除模式
     *
     * @param schema 模式名称
     */
    public void dropSchema(String schema) {
        this.client().dropSchema(null, schema);
    }

    /**
     * 新增视图节点
     *
     * @param view 视图对象
     */
    public void addView(HsqldbView view) {
        String schema = view == null ? this.client().schema()
                : StringUtil.blankToDefault(view.getSchema(), this.client().schema());
        ShellDBViewsTreeItem<ShellHsqldbClient> viewGroup = this.viewGroup(schema);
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
        this.addView(this.client().schema(), viewName);
    }

    /**
     * 新增视图节点
     *
     * @param schema   模式名称
     * @param viewName 视图名称
     */
    public void addView(String schema, String viewName) {
        this.addView(this.client().selectView(this.client().viewParam(null, schema, viewName)));
    }

    /**
     * 新增表节点
     *
     * @param table 表对象
     */
    public void addTable(HsqldbTable table) {
        String schema = table == null ? this.client().schema()
                : StringUtil.blankToDefault(table.getSchema(), this.client().schema());
        ShellDBTablesTreeItem<ShellHsqldbClient> tableGroup = this.tableGroup(schema);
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
        this.addTable(this.client().schema(), tableName);
    }

    /**
     * 新增表节点
     *
     * @param schema    模式名称
     * @param tableName 表名称
     */
    public void addTable(String schema, String tableName) {
        this.addTable(this.client().selectTable(this.client().tableParam(null, schema, tableName)));
    }

    /**
     * 刷新视图数量
     */
    public void refreshViewCount() {
        this.refreshViewCount(this.client().schema());
    }

    /**
     * 刷新视图数量
     *
     * @param schema 模式名称
     */
    public void refreshViewCount(String schema) {
        ShellDBViewsTreeItem<ShellHsqldbClient> viewGroup = this.viewGroup(schema);
        if (viewGroup != null) {
            viewGroup.refreshCount();
        }
    }

    /**
     * 刷新表数量
     */
    public void refreshTableCount() {
        this.refreshTableCount(this.client().schema());
    }

    /**
     * 刷新表数量
     *
     * @param schema 模式名称
     */
    public void refreshTableCount(String schema) {
        ShellDBTablesTreeItem<ShellHsqldbClient> tableGroup = this.tableGroup(schema);
        if (tableGroup != null) {
            tableGroup.refreshCount();
        }
    }

    /**
     * 获取表分组节点
     *
     * @param schema 模式名称
     * @return 表分组节点
     */
    private ShellDBTablesTreeItem<ShellHsqldbClient> tableGroup(String schema) {
        ShellHsqldbSchemaTreeItem schemaItem = this.schemaGroup(schema);
        return schemaItem == null ? null : schemaItem.child(ShellDBTablesTreeItem.class);
    }

    /**
     * 获取视图分组节点
     *
     * @param schema 模式名称
     * @return 视图分组节点
     */
    private ShellDBViewsTreeItem<ShellHsqldbClient> viewGroup(String schema) {
        ShellHsqldbSchemaTreeItem schemaItem = this.schemaGroup(schema);
        return schemaItem == null ? null : schemaItem.child(ShellDBViewsTreeItem.class);
    }

    /**
     * 查找模式节点。
     *
     * @param schema 模式名称
     * @return 模式节点
     */
    public ShellHsqldbSchemaTreeItem schemaGroup(String schema) {
        for (TreeItem<?> child : this.unfilteredChildren()) {
            if (child instanceof ShellHsqldbSchemaTreeItem item
                    && StringUtil.equalsIgnoreCase(item.schema(), schema)) {
                return item;
            }
        }
        return null;
    }
}
