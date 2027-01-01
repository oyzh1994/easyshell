package cn.oyzh.easyshell.trees.phoenix.root;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.phoenix.ShellPhoenixClient;
import cn.oyzh.easyshell.phoenix.object.PhoenixSchema;
import cn.oyzh.easyshell.query.phoenix.ShellPhoenixExecuteResult;
import cn.oyzh.easyshell.tabs.phoenix.ShellPhoenixTabPane;
import cn.oyzh.easyshell.trees.db.ShellDBScopeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBRootTreeItemValue;
import cn.oyzh.easyshell.trees.phoenix.ShellPhoenixTreeItem;
import cn.oyzh.easyshell.trees.phoenix.ShellPhoenixTreeView;
import cn.oyzh.easyshell.trees.phoenix.schema.ShellPhoenixSchemaTreeItem;
import cn.oyzh.easyshell.util.phoenix.ShellPhoenixViewFactory;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.database.PhoenixSVGGlyph;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Phoenix 树根节点。
 * <p>
 * Phoenix 为单 catalog、多 schema，树结构为「根（catalog）→ 模式 → 对象分组」，
 * 模式节点是表、视图、索引、检查约束、查询与终端的作用域。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellPhoenixRootTreeItem extends ShellPhoenixTreeItem<ShellDBRootTreeItemValue>
        implements ShellDBScopeItem {

    public ShellPhoenixRootTreeItem(ShellPhoenixTreeView treeView) {
        super(treeView);
        super.setSortable(false);
        this.setValue(new ShellDBRootTreeItemValue(this::dbName, PhoenixSVGGlyph::new));
    }

    @Override
    public ShellPhoenixTreeView getTreeView() {
        return (ShellPhoenixTreeView) super.getTreeView();
    }

    @Override
    public String dbName() {
        ShellPhoenixClient client = this.client();
        return client == null ? ShellPhoenixClient.DEFAULT_DB_NAME : client.defaultDatabaseName();
    }

    @Override
    public String scopeName() {
        return this.schema();
    }

    @Override
    public String schema() {
        ShellPhoenixClient client = this.client();
        return client == null ? ShellPhoenixClient.DEFAULT_SCHEMA : client.schema();
    }

    /**
     * 执行 tabPane 操作。
     *
     * @return 处理结果。
     */
    public ShellPhoenixTabPane tabPane() {
        return this.getTreeView().getTabPane();
    }

    /**
     * 执行 executeSql 操作。
     *
     * @param sql SQL。
     * @return 处理结果。
     */
    @SuppressWarnings("unchecked")
    public DBQueryResults<ShellPhoenixExecuteResult> executeSql(String sql) {
        return (DBQueryResults<ShellPhoenixExecuteResult>) this.client().executeSql(this.dbName(), this.schema(), sql);
    }

    /**
     * 执行 executeSql 操作。
     *
     * @param schema 模式。
     * @param sql SQL。
     * @return 处理结果。
     */
    public DBQueryResults<ShellPhoenixExecuteResult> executeSql(String schema, String sql) {
        return (DBQueryResults<ShellPhoenixExecuteResult>) this.client().executeSql(this.dbName(), schema, sql);
    }

    /**
     * 执行 executeSingleSql 操作。
     *
     * @param sql SQL。
     * @return 处理结果。
     */
    public ShellPhoenixExecuteResult executeSingleSql(String sql) {
        return this.client().executeSingleSql(this.dbName(), this.schema(), sql);
    }

    /**
     * 执行 executeSingleSql 操作。
     *
     * @param schema 模式。
     * @param sql SQL。
     * @return 处理结果。
     */
    public ShellPhoenixExecuteResult executeSingleSql(String schema, String sql) {
        return this.client().executeSingleSql(this.dbName(), schema, sql);
    }

    /**
     * 执行 explainSql 操作。
     *
     * @param sql SQL。
     * @return 处理结果。
     */
    public DBQueryResults<ShellPhoenixExecuteResult> explainSql(String sql) {
        return this.client().explainSql(this.dbName(), this.schema(), sql);
    }

    /**
     * 执行 explainSql 操作。
     *
     * @param schema 模式。
     * @param sql SQL。
     * @return 处理结果。
     */
    public DBQueryResults<ShellPhoenixExecuteResult> explainSql(String schema, String sql) {
        return this.client().explainSql(this.dbName(), schema, sql);
    }

    /**
     * 加载Scopes。
     *
     * @return 处理结果。
     */
    protected List<PhoenixSchema> loadScopes() {
        return this.client().selectSchemas();
    }

    /**
     * 加载作用域。
     *
     * @param name 名称。
     * @return 处理结果。
     */
    protected PhoenixSchema loadScope(String name) {
        return this.client().findSchema(name);
    }

    /**
     * 创建作用域节点。
     *
     * @param schema 模式。
     * @return 处理结果。
     */
    protected ShellPhoenixSchemaTreeItem createScopeNode(PhoenixSchema schema) {
        return new ShellPhoenixSchemaTreeItem(schema, this.getTreeView());
    }

    /**
     * 执行 showAddScope 操作。
     *
     * @return 处理结果。
     */
    protected String showAddScope() {
        return ShellPhoenixViewFactory.addSchema(this);
    }

    @Override
    public void loadChild() {
        this.clearChild();
        List<TreeItem<?>> list = new ArrayList<>();
        List<PhoenixSchema> schemas = this.loadScopes();
        if (schemas != null) {
            for (PhoenixSchema scope : schemas) {
                ShellPhoenixSchemaTreeItem node = this.createScopeNode(scope);
                if (node != null) {
                    list.add(node);
                }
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
            if (child instanceof ShellPhoenixSchemaTreeItem item) {
                item.closeDB();
            }
        }
        super.clearChild();
    }

    /**
     * 添加作用域。
     */
    protected void addScope() {
        String name = this.showAddScope();
        if (StringUtil.isNotBlank(name)) {
            this.addScopeNode(name);
        }
    }

    /**
     * 添加作用域节点。
     *
     * @param name 名称。
     */
    public void addScopeNode(String name) {
        PhoenixSchema scope = this.loadScope(name);
        if (scope != null) {
            ShellPhoenixSchemaTreeItem node = this.createScopeNode(scope);
            if (node != null) {
                this.addChild(node);
            }
        }
    }

    /**
     * 执行 schemaItem 操作。
     *
     * @param schema 模式。
     * @return 处理结果。
     */
    public ShellPhoenixSchemaTreeItem schemaItem(String schema) {
        String name = StringUtil.isBlank(schema) ? this.schema() : schema;
        for (TreeItem<?> child : this.unfilteredChildren()) {
            if (child instanceof ShellPhoenixSchemaTreeItem item && StringUtil.equalsIgnoreCase(item.schema(), name)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 添加表。
     *
     * @param tableName 表名称。
     */
    public void addTable(String tableName) {
        ShellPhoenixSchemaTreeItem item = this.schemaItem(null);
        if (item != null && StringUtil.isNotBlank(tableName)) {
            item.addTable(this.client().selectTable(this.client().tableParam(this.dbName(), item.schema(), tableName)));
        }
    }

    /**
     * 添加视图。
     *
     * @param viewName 视图名称。
     */
    public void addView(String viewName) {
        ShellPhoenixSchemaTreeItem item = this.schemaItem(null);
        if (item != null && StringUtil.isNotBlank(viewName)) {
            item.addView(this.client().selectView(this.client().viewParam(this.dbName(), item.schema(), viewName)));
        }
    }

    /**
     * 执行 refreshTableCount 操作。
     */
    public void refreshTableCount() {
        ShellPhoenixSchemaTreeItem item = this.schemaItem(null);
        if (item != null) {
            item.refreshTableCount();
        }
    }

    /**
     * 执行 refreshViewCount 操作。
     */
    public void refreshViewCount() {
        ShellPhoenixSchemaTreeItem item = this.schemaItem(null);
        if (item != null) {
            item.refreshViewCount();
        }
    }

    /**
     * 执行 upsertQuery 操作。
     *
     * @param query 参数 query。
     */
    public void upsertQuery(ShellQuery query) {
        ShellPhoenixSchemaTreeItem item = this.schemaItem(query == null ? null : query.getSchema());
        if (item != null) {
            item.upsertQuery(query);
        }
    }

    /**
     * 移除Query。
     *
     * @param query 参数 query。
     */
    public void removeQuery(ShellQuery query) {
        ShellPhoenixSchemaTreeItem item = this.schemaItem(query == null ? null : query.getSchema());
        if (item != null) {
            item.removeQuery(query);
        }
    }

    @Override
    public void onPrimaryDoubleClick() {
        this.tabPane().showHome();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        items.add(MenuItemHelper.addSchema(this::addScope));
        items.add(MenuItemHelper.reloadSchema(this::reloadChild));
        return items;
    }
}
