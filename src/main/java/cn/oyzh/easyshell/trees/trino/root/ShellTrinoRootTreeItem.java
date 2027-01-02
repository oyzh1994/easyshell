package cn.oyzh.easyshell.trees.trino.root;

import cn.oyzh.easyshell.trino.ShellTrinoClient;
import cn.oyzh.easyshell.trino.ShellTrinoHelper;
import cn.oyzh.easyshell.trino.object.TrinoDatabase;
import cn.oyzh.easyshell.trees.db.ShellDBScopeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBRootTreeItemValue;
import cn.oyzh.easyshell.trees.trino.ShellTrinoTreeView;
import cn.oyzh.easyshell.trees.trino.database.ShellTrinoDatabaseTreeItem;
import cn.oyzh.easyshell.trees.trino.schema.ShellTrinoSchemaTreeItem;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DatabaseSVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Trino 树根节点。
 * <p>
 * 根节点下挂载 Trino catalog（SHOW CATALOGS），每个 catalog 节点下再挂载 schema 节点；
 * catalog 由服务端 connectors 配置决定，不提供通过 SQL 新建/修改/删除 catalog 的菜单入口。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellTrinoRootTreeItem extends ShellDBTreeItem<ShellDBRootTreeItemValue, ShellTrinoClient> implements ShellDBScopeItem {

    /**
     * 构造 Trino 树根节点
     *
     * @param treeView 树视图
     */
    public ShellTrinoRootTreeItem(ShellTrinoTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBRootTreeItemValue(I18nHelper::database, DatabaseSVGGlyph::new));
    }

    /**
     * 加载全部 catalog
     *
     * @return catalog 列表
     */
    protected List<TrinoDatabase> loadScopes() {
        return this.client().selectDatabases();
    }

    /**
     * 创建 catalog 节点
     *
     * @param scope catalog
     * @return catalog 节点
     */
    protected ShellTrinoDatabaseTreeItem createScopeNode(TrinoDatabase scope) {
        return new ShellTrinoDatabaseTreeItem(scope, this.getTreeView());
    }

    @Override
    public void loadChild() {
        this.clearChild();
        List<TreeItem<?>> list = new ArrayList<>();
        for (TrinoDatabase scope : this.loadScopes()) {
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
            if (child instanceof ShellTrinoDatabaseTreeItem item) {
                item.closeDB();
            }
        }
        super.clearChild();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        // catalog 由 Trino 服务端 connectors 配置文件决定，不能通过 SQL 创建/修改/删除
        items.add(MenuItemHelper.reloadDatabase(this::reloadChild));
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

    /**
     * 查找指定作用域的 schema 节点
     * <p>
     * dbName 可传 catalog、catalog/schema 或空；为空时优先当前连接 catalog 与 schema。
     *
     * @param dbName catalog 或 catalog/schema
     * @return schema 节点
     */
    public ShellTrinoSchemaTreeItem schemaItem(String dbName) {
        String catalog;
        String schema;
        if (StringUtil.isBlank(dbName)) {
            ShellTrinoClient client = this.client();
            catalog = client == null ? null : client.currentDatabase();
            schema = client == null ? null : client.currentSchema();
        } else {
            catalog = StringUtil.blankToDefault(ShellTrinoHelper.catalogOf(dbName), dbName);
            schema = ShellTrinoHelper.schemaOf(dbName);
        }
        ShellTrinoDatabaseTreeItem fallbackCatalog = null;
        for (TreeItem<?> child : this.unfilteredChildren()) {
            if (!(child instanceof ShellTrinoDatabaseTreeItem databaseItem)) {
                continue;
            }
            if (StringUtil.isBlank(catalog) && fallbackCatalog == null
                    && !ShellTrinoHelper.isSystemDatabase(databaseItem.dbName())) {
                fallbackCatalog = databaseItem;
            }
            if (StringUtil.isNotBlank(catalog) && StringUtil.equalsIgnoreCase(databaseItem.dbName(), catalog)) {
                ShellTrinoSchemaTreeItem resolved = schemaItemOf(databaseItem, schema);
                if (resolved != null) {
                    return resolved;
                }
                fallbackCatalog = databaseItem;
            }
        }
        if (fallbackCatalog != null) {
            return schemaItemOf(fallbackCatalog, schema);
        }
        return null;
    }

    private ShellTrinoSchemaTreeItem schemaItemOf(ShellTrinoDatabaseTreeItem databaseItem, String schema) {
        if (!databaseItem.isLoaded()) {
            databaseItem.ensureSchemas();
        }
        ShellTrinoSchemaTreeItem fallback = null;
        for (TreeItem<?> child : databaseItem.unfilteredChildren()) {
            if (child instanceof ShellTrinoSchemaTreeItem schemaItem) {
                if (StringUtil.isNotBlank(schema) && StringUtil.equalsIgnoreCase(schemaItem.schema(), schema)) {
                    return schemaItem;
                }
                if (fallback == null) {
                    fallback = schemaItem;
                }
            }
        }
        return StringUtil.isBlank(schema) ? fallback : null;
    }
}
