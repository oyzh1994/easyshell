package cn.oyzh.easyshell.trees.derby;

import cn.oyzh.easyshell.derby.ShellDerbyClient;
import cn.oyzh.easyshell.tabs.derby.ShellDerbyTabPane;
//import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.derby.root.ShellDerbyRootTreeItem;
import cn.oyzh.easyshell.trees.derby.schema.ShellDerbySchemaTreeItem;
import cn.oyzh.easyshell.trees.derby.table.ShellDerbyTableTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.derby.view.ShellDerbyViewTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import javafx.scene.control.TreeItem;

/**
 * Derby数据库树视图
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDerbyTreeView extends ShellDBTreeView<ShellDerbyClient> {

    /**
     * 数据库标签页
     */
    private ShellDerbyTabPane tabPane;

    /**
     * 构造Derby数据库树视图
     */
    public ShellDerbyTreeView() {
        this.dragContent = "derby_tree_drag";
    }

    @Override
    protected ShellDerbyRootTreeItem createRoot() {
        return new ShellDerbyRootTreeItem(this);
    }

    // 旧实现：与基类完全一致（只返回 new ShellDBTreeItemFilter<>()），已由 ShellDBTreeView#createItemFilter() 提供默认实现，原文注释保留待清理
//    @Override
//    protected ShellDBTreeItemFilter<ShellDerbyClient> createItemFilter() {
//        return new ShellDBTreeItemFilter<>();
//    }

    /**
     * 设置数据库标签页
     *
     * @param tabPane 数据库标签页
     */
    public void setTabPane(ShellDerbyTabPane tabPane) {
        this.tabPane = tabPane;
    }

    /**
     * 获取数据库标签页
     *
     * @return 数据库标签页
     */
    public ShellDerbyTabPane getTabPane() {
        return this.tabPane;
    }

    @Override
    public ShellDerbyRootTreeItem root() {
        return (ShellDerbyRootTreeItem) super.root();
    }

    /**
     * 查找表节点
     *
     * @param tableName 表名称
     * @return 表节点
     */
    public ShellDerbyTableTreeItem findTableItem(String tableName) {
        return this.findTableItem(this.root(), this.getClient() == null ? null : this.getClient().schema(), tableName);
    }

    /**
     * 查找指定模式中的表节点。
     *
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 表节点
     */
    public ShellDerbyTableTreeItem findTableItem(String schema, String tableName) {
        ShellDerbySchemaTreeItem schemaItem = schema == null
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
    private ShellDerbyTableTreeItem findTableItem(TreeItem<?> parent, String schema, String tableName) {
        if (parent instanceof ShellDerbySchemaTreeItem schemaItem && !schemaItem.isLoaded()) {
            schemaItem.loadChild();
        }
        if (parent instanceof ShellDBTablesTreeItem<?> group && !group.isLoaded()) {
            group.loadChildSync();
        }
        for (TreeItem<?> child : parent.getChildren()) {
            if (child instanceof ShellDerbyTableTreeItem item
                    && item.tableName().equals(tableName)
                    && (schema == null || schema.equalsIgnoreCase(item.schema()))) {
                return item;
            }
            ShellDerbyTableTreeItem result = this.findTableItem(child, schema, tableName);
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
    public ShellDerbyViewTreeItem findViewItem(String viewName) {
        return this.findViewItem(this.root(), this.getClient() == null ? null : this.getClient().schema(), viewName);
    }

    /**
     * 查找视图节点
     *
     * @param schema   模式名称
     * @param viewName 视图名称
     * @return 视图节点
     */
    public ShellDerbyViewTreeItem findViewItem(String schema, String viewName) {
        ShellDerbySchemaTreeItem schemaItem = schema == null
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
    private ShellDerbyViewTreeItem findViewItem(TreeItem<?> parent, String schema, String viewName) {
        if (parent instanceof ShellDerbySchemaTreeItem schemaItem && !schemaItem.isLoaded()) {
            schemaItem.loadChild();
        }
        if (parent instanceof ShellDBViewsTreeItem<?> group && !group.isLoaded()) {
            group.loadChildSync();
        }
        for (TreeItem<?> child : parent.getChildren()) {
            if (child instanceof ShellDerbyViewTreeItem item
                    && item.viewName().equals(viewName)
                    && (schema == null || schema.equalsIgnoreCase(item.schema()))) {
                return item;
            }
            ShellDerbyViewTreeItem result = this.findViewItem(child, schema, viewName);
            if (result != null) {
                return result;
            }
        }
        return null;
    }
}
