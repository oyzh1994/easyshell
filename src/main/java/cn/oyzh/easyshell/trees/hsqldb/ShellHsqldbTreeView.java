package cn.oyzh.easyshell.trees.hsqldb;

import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.tabs.hsqldb.ShellHsqldbTabPane;
//import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.hsqldb.root.ShellHsqldbRootTreeItem;
import cn.oyzh.easyshell.trees.hsqldb.schema.ShellHsqldbSchemaTreeItem;
import cn.oyzh.easyshell.trees.hsqldb.table.ShellHsqldbTableTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.hsqldb.view.ShellHsqldbViewTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import javafx.scene.control.TreeItem;

/**
 * Hsqldb数据库树视图
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellHsqldbTreeView extends ShellDBTreeView<ShellHsqldbClient> {

    /**
     * 数据库标签页
     */
    private ShellHsqldbTabPane tabPane;

    /**
     * 构造Hsqldb数据库树视图
     */
    public ShellHsqldbTreeView() {
        this.dragContent = "hsqldb_tree_drag";
    }

    @Override
    protected ShellHsqldbRootTreeItem createRoot() {
        return new ShellHsqldbRootTreeItem(this);
    }

    // 旧实现：与基类完全一致（只返回 new ShellDBTreeItemFilter<>()），已由 ShellDBTreeView#createItemFilter() 提供默认实现，原文注释保留待清理
//    @Override
//    protected ShellDBTreeItemFilter<ShellHsqldbClient> createItemFilter() {
//        return new ShellDBTreeItemFilter<>();
//    }

    /**
     * 设置数据库标签页
     *
     * @param tabPane 数据库标签页
     */
    public void setTabPane(ShellHsqldbTabPane tabPane) {
        this.tabPane = tabPane;
    }

    /**
     * 获取数据库标签页
     *
     * @return 数据库标签页
     */
    public ShellHsqldbTabPane getTabPane() {
        return this.tabPane;
    }

    @Override
    public ShellHsqldbRootTreeItem root() {
        return (ShellHsqldbRootTreeItem) super.root();
    }

    /**
     * 查找表节点
     *
     * @param tableName 表名称
     * @return 表节点
     */
    public ShellHsqldbTableTreeItem findTableItem(String tableName) {
        return this.findTableItem(this.root(), this.getClient() == null ? null : this.getClient().schema(), tableName);
    }

    /**
     * 查找指定模式中的表节点。
     *
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 表节点
     */
    public ShellHsqldbTableTreeItem findTableItem(String schema, String tableName) {
        ShellHsqldbSchemaTreeItem schemaItem = schema == null
                ? null : this.root().schemaGroup(schema);
        return schemaItem == null
                ? this.findTableItem(this.root(), schema, tableName)
                : this.findTableItem(schemaItem, schema, tableName);
    }

    /**
     * 查找表节点
     *
     * @param parent    父节点
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 表节点
     */
    private ShellHsqldbTableTreeItem findTableItem(TreeItem<?> parent, String schema, String tableName) {
        if (parent instanceof ShellHsqldbSchemaTreeItem schemaItem && !schemaItem.isLoaded()) {
            schemaItem.loadChild();
        }
        if (parent instanceof ShellDBTablesTreeItem<?> group && !group.isLoaded()) {
            group.loadChildSync();
        }
        for (TreeItem<?> child : parent.getChildren()) {
            if (child instanceof ShellHsqldbTableTreeItem item
                    && item.tableName().equals(tableName)
                    && (schema == null || schema.equalsIgnoreCase(item.schema()))) {
                return item;
            }
            ShellHsqldbTableTreeItem result = this.findTableItem(child, schema, tableName);
            if (result != null) {
                return result;
            }
        }
        return null;
    }

    /**
     * 查找视图节点
     *
     * @param viewName 视图名称
     * @return 视图节点
     */
    public ShellHsqldbViewTreeItem findViewItem(String viewName) {
        return this.findViewItem(this.root(), this.getClient() == null ? null : this.getClient().schema(), viewName);
    }

    /**
     * 查找视图节点
     *
     * @param schema   模式名称
     * @param viewName 视图名称
     * @return 视图节点
     */
    public ShellHsqldbViewTreeItem findViewItem(String schema, String viewName) {
        ShellHsqldbSchemaTreeItem schemaItem = schema == null
                ? null : this.root().schemaGroup(schema);
        return schemaItem == null
                ? this.findViewItem(this.root(), schema, viewName)
                : this.findViewItem(schemaItem, schema, viewName);
    }

    /**
     * 查找视图节点
     *
     * @param parent   父节点
     * @param schema   模式名称
     * @param viewName 视图名称
     * @return 视图节点
     */
    private ShellHsqldbViewTreeItem findViewItem(TreeItem<?> parent, String schema, String viewName) {
        if (parent instanceof ShellHsqldbSchemaTreeItem schemaItem && !schemaItem.isLoaded()) {
            schemaItem.loadChild();
        }
        if (parent instanceof ShellDBViewsTreeItem<?> group && !group.isLoaded()) {
            group.loadChildSync();
        }
        for (TreeItem<?> child : parent.getChildren()) {
            if (child instanceof ShellHsqldbViewTreeItem item
                    && item.viewName().equals(viewName)
                    && (schema == null || schema.equalsIgnoreCase(item.schema()))) {
                return item;
            }
            ShellHsqldbViewTreeItem result = this.findViewItem(child, schema, viewName);
            if (result != null) {
                return result;
            }
        }
        return null;
    }
}
