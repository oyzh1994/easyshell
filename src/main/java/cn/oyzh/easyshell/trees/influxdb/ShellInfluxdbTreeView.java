package cn.oyzh.easyshell.trees.influxdb;

import cn.oyzh.easyshell.influxdb.ShellInfluxdbClient;
import cn.oyzh.easyshell.tabs.influxdb.ShellInfluxdbTabPane;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.influxdb.root.ShellInfluxdbRootTreeItem;
import cn.oyzh.easyshell.trees.influxdb.table.ShellInfluxdbTableTreeItem;
import javafx.scene.control.TreeItem;

/**
 * InfluxDB 数据库树视图。
 * <p>
 * 根节点下按数据库分组，数据库节点下展开 measurement、查询与终端分组。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellInfluxdbTreeView extends ShellDBTreeView<ShellInfluxdbClient> {

    /**
     * 数据库标签页
     */
    private ShellInfluxdbTabPane tabPane;

    /**
     * 构造 InfluxDB 数据库树视图
     */
    public ShellInfluxdbTreeView() {
        this.dragContent = "influxdb_tree_drag";
    }

    @Override
    protected ShellInfluxdbRootTreeItem createRoot() {
        return new ShellInfluxdbRootTreeItem(this);
    }

    /**
     * 设置数据库标签页
     *
     * @param tabPane 数据库标签页
     */
    public void setTabPane(ShellInfluxdbTabPane tabPane) {
        this.tabPane = tabPane;
    }

    /**
     * 获取数据库标签页
     *
     * @return 数据库标签页
     */
    public ShellInfluxdbTabPane getTabPane() {
        return this.tabPane;
    }

    @Override
    public ShellInfluxdbRootTreeItem root() {
        return (ShellInfluxdbRootTreeItem) super.root();
    }

    /**
     * 查找表节点（优先当前数据库）
     *
     * @param tableName 表名称
     * @return 表节点
     */
    public ShellInfluxdbTableTreeItem findTableItem(String tableName) {
        if (this.root() == null) {
            return null;
        }
        ShellInfluxdbClient client = this.getClient();
        String dbName = client == null ? null : client.currentDatabase();
        ShellDBTreeItem<?, ?> scope = this.root().databaseItem(dbName);
        return scope == null ? this.searchTableItem(this.root(), tableName) : this.searchTableItem(scope, tableName);
    }

    /**
     * 在指定作用域节点下查找表节点
     *
     * @param scopeItem 作用域节点
     * @param tableName 表名称
     * @return 表节点
     */
    public ShellInfluxdbTableTreeItem findTableItem(ShellDBTreeItem<?, ?> scopeItem, String tableName) {
        if (scopeItem == null) {
            return this.findTableItem(tableName);
        }
        return this.searchTableItem(scopeItem, tableName);
    }

    /**
     * 递归查找表节点
     *
     * @param parent    父节点
     * @param tableName 表名称
     * @return 表节点
     */
    private ShellInfluxdbTableTreeItem searchTableItem(TreeItem<?> parent, String tableName) {
        if (parent instanceof ShellDBTablesTreeItem<?> group && !group.isLoaded()) {
            group.loadChildSync();
        }
        for (TreeItem<?> child : parent.getChildren()) {
            if (child instanceof ShellInfluxdbTableTreeItem item && item.tableName().equals(tableName)) {
                return item;
            }
            ShellInfluxdbTableTreeItem result = this.searchTableItem(child, tableName);
            if (result != null) {
                return result;
            }
        }
        return null;
    }
}
