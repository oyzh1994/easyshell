package cn.oyzh.easyshell.trees.duckdb.root;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.duckdb.ShellDuckdbClient;
import cn.oyzh.easyshell.duckdb.object.DuckdbSchema;
import cn.oyzh.easyshell.duckdb.query.DuckdbExecuteResult;
import cn.oyzh.easyshell.tabs.duckdb.ShellDuckdbTabPane;
import cn.oyzh.easyshell.trees.db.ShellDBScopeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBRootTreeItemValue;
import cn.oyzh.easyshell.trees.duckdb.ShellDuckdbTreeItem;
import cn.oyzh.easyshell.trees.duckdb.ShellDuckdbTreeView;
import cn.oyzh.easyshell.trees.duckdb.schema.ShellDuckdbSchemaTreeItem;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DuckdbSVGGlyph;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * DuckDB 树根节点。
 * <p>
 * DuckDB 为单文件单 catalog、多 schema，树结构为「根（catalog 文件）→ 模式 → 对象分组」，
 * 模式节点是表、视图、索引、序列、查询与终端的作用域。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellDuckdbRootTreeItem extends ShellDuckdbTreeItem<ShellDBRootTreeItemValue>
        implements ShellDBScopeItem {

    public ShellDuckdbRootTreeItem(ShellDuckdbTreeView treeView) {
        super(treeView);
        super.setSortable(false);
        this.setValue(new ShellDBRootTreeItemValue(this::dbName, DuckdbSVGGlyph::new));
    }

    @Override
    public ShellDuckdbTreeView getTreeView() {
        return (ShellDuckdbTreeView) super.getTreeView();
    }

    @Override
    public String dbName() {
        ShellDuckdbClient client = this.client();
        return client == null ? ShellDuckdbClient.DEFAULT_DB_NAME : client.defaultDatabaseName();
    }

    @Override
    public String scopeName() {
        return this.schema();
    }

    @Override
    public String schema() {
        ShellDuckdbClient client = this.client();
        return client == null ? ShellDuckdbClient.DEFAULT_SCHEMA : client.schema();
    }

    public ShellDuckdbTabPane tabPane() {
        return this.getTreeView().getTabPane();
    }

    @SuppressWarnings("unchecked")
    public DBQueryResults<DuckdbExecuteResult> executeSql(String sql) {
        return (DBQueryResults<DuckdbExecuteResult>) this.client().executeSql(this.dbName(), this.schema(), sql);
    }

    public DBQueryResults<DuckdbExecuteResult> executeSql(String schema, String sql) {
        return (DBQueryResults<DuckdbExecuteResult>) this.client().executeSql(this.dbName(), schema, sql);
    }

    public DuckdbExecuteResult executeSingleSql(String sql) {
        return this.client().executeSingleSql(this.dbName(), this.schema(), sql);
    }

    public DuckdbExecuteResult executeSingleSql(String schema, String sql) {
        return this.client().executeSingleSql(this.dbName(), schema, sql);
    }

    public DBQueryResults<DuckdbExecuteResult> explainSql(String sql) {
        return this.client().explainSql(this.dbName(), this.schema(), sql);
    }

    public DBQueryResults<DuckdbExecuteResult> explainSql(String schema, String sql) {
        return this.client().explainSql(this.dbName(), schema, sql);
    }

    protected List<DuckdbSchema> loadScopes() {
        return this.client().selectSchemas();
    }

    protected DuckdbSchema loadScope(String name) {
        return this.client().findSchema(name);
    }

    protected ShellDuckdbSchemaTreeItem createScopeNode(DuckdbSchema schema) {
        return new ShellDuckdbSchemaTreeItem(schema, this.getTreeView());
    }

    protected String showAddScope() {
        return MessageBox.prompt("新增模式", this.getWindow());
    }

    @Override
    public void loadChild() {
        this.clearChild();
        List<TreeItem<?>> list = new ArrayList<>();
        List<DuckdbSchema> schemas = this.loadScopes();
        if (schemas != null) {
            for (DuckdbSchema scope : schemas) {
                ShellDuckdbSchemaTreeItem node = this.createScopeNode(scope);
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
            if (child instanceof ShellDuckdbSchemaTreeItem item) {
                item.closeDB();
            }
        }
        super.clearChild();
    }

    protected void addScope() {
        String name = this.showAddScope();
        if (StringUtil.isNotBlank(name)) {
            try {
                name = name.trim();
                if (this.client().existSchema(name)) {
                    MessageBox.warn("模式已存在：" + name, this.getWindow());
                    return;
                }
                DuckdbSchema schema = new DuckdbSchema(name);
                schema.setDbName(this.dbName());
                this.client().createSchema(schema);
                this.addScopeNode(name);
            } catch (Exception ex) {
                MessageBox.exception(ex, this.getWindow());
            }
        }
    }

    public void addScopeNode(String name) {
        DuckdbSchema scope = this.loadScope(name);
        if (scope != null) {
            ShellDuckdbSchemaTreeItem node = this.createScopeNode(scope);
            if (node != null) {
                this.addChild(node);
            }
        }
    }

    public ShellDuckdbSchemaTreeItem schemaItem(String schema) {
        String name = StringUtil.isBlank(schema) ? this.schema() : schema;
        for (TreeItem<?> child : this.unfilteredChildren()) {
            if (child instanceof ShellDuckdbSchemaTreeItem item && StringUtil.equalsIgnoreCase(item.schema(), name)) {
                return item;
            }
        }
        return null;
    }

    public void addTable(String tableName) {
        ShellDuckdbSchemaTreeItem item = this.schemaItem(null);
        if (item != null && StringUtil.isNotBlank(tableName)) {
            item.addTable(this.client().selectTable(this.client().tableParam(this.dbName(), item.schema(), tableName)));
        }
    }

    public void addView(String viewName) {
        ShellDuckdbSchemaTreeItem item = this.schemaItem(null);
        if (item != null && StringUtil.isNotBlank(viewName)) {
            item.addView(this.client().selectView(this.client().viewParam(this.dbName(), item.schema(), viewName)));
        }
    }

    public void refreshTableCount() {
        ShellDuckdbSchemaTreeItem item = this.schemaItem(null);
        if (item != null) {
            item.refreshTableCount();
        }
    }

    public void refreshViewCount() {
        ShellDuckdbSchemaTreeItem item = this.schemaItem(null);
        if (item != null) {
            item.refreshViewCount();
        }
    }

    public void upsertQuery(ShellQuery query) {
        ShellDuckdbSchemaTreeItem item = this.schemaItem(query == null ? null : query.getSchema());
        if (item != null) {
            item.upsertQuery(query);
        }
    }

    public void removeQuery(ShellQuery query) {
        ShellDuckdbSchemaTreeItem item = this.schemaItem(query == null ? null : query.getSchema());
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