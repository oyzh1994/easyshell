package cn.oyzh.easyshell.trees.jdbc;

import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.tabs.jdbc.ShellJdbcTabPane;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.jdbc.root.ShellJdbcRootTreeItem;
import cn.oyzh.easyshell.trees.jdbc.table.ShellJdbcTableTreeItem;
import cn.oyzh.easyshell.trees.jdbc.view.ShellJdbcViewTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import javafx.scene.control.TreeItem;

/**
 * 通用 JDBC 数据库树视图。
 * <p>
 * 按标准 JDBC 元数据层级展示：库（catalog）→ 模式（schema）→ 表/视图等对象；
 * 驱动不支持库或模式层级时自动降级（如 MySQL 为库下直接挂表/视图，SQLite 为根节点直接挂表/视图）。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ShellJdbcTreeView extends ShellDBTreeView<ShellJdbcClient> {

    /**
     * 数据库标签页
     */
    private ShellJdbcTabPane tabPane;

    /**
     * 构造通用 JDBC 数据库树视图
     */
    public ShellJdbcTreeView() {
        this.dragContent = "jdbc_tree_drag";
    }

    @Override
    protected ShellJdbcRootTreeItem createRoot() {
        return new ShellJdbcRootTreeItem(this);
    }

    /**
     * 设置数据库标签页
     *
     * @param tabPane 数据库标签页
     */
    public void setTabPane(ShellJdbcTabPane tabPane) {
        this.tabPane = tabPane;
    }

    /**
     * 获取数据库标签页
     *
     * @return 数据库标签页
     */
    public ShellJdbcTabPane getTabPane() {
        return this.tabPane;
    }

    @Override
    public ShellJdbcRootTreeItem root() {
        return (ShellJdbcRootTreeItem) super.root();
    }

    /**
     * 查找表节点
     *
     * @param tableName 表名称
     * @return 表节点
     */
    public ShellJdbcTableTreeItem findTableItem(String tableName) {
        return this.searchTableItem(this.root(), tableName);
    }

    /**
     * 在指定作用域节点下查找表节点
     *
     * @param scopeItem 作用域节点（库/模式/根节点）
     * @param tableName 表名称
     * @return 表节点
     */
    public ShellJdbcTableTreeItem findTableItem(cn.oyzh.easyshell.trees.db.ShellDBTreeItem<?, ?> scopeItem, String tableName) {
        return scopeItem == null ? this.findTableItem(tableName) : this.searchTableItem(scopeItem, tableName);
    }

    /**
     * 查找表节点
     *
     * @param parent    父节点
     * @param tableName 表名称
     * @return 表节点
     */
    private ShellJdbcTableTreeItem searchTableItem(TreeItem<?> parent, String tableName) {
        if (parent instanceof ShellDBTablesTreeItem<?> group && !group.isLoaded()) {
            group.loadChildSync();
        }
        for (TreeItem<?> child : parent.getChildren()) {
            if (child instanceof ShellJdbcTableTreeItem item && item.tableName().equals(tableName)) {
                return item;
            }
            ShellJdbcTableTreeItem result = this.searchTableItem(child, tableName);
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
    public ShellJdbcViewTreeItem findViewItem(String viewName) {
        return this.searchViewItem(this.root(), viewName);
    }

    /**
     * 在指定作用域节点下查找视图节点
     *
     * @param scopeItem 作用域节点（库/模式/根节点）
     * @param viewName  视图名称
     * @return 视图节点
     */
    public ShellJdbcViewTreeItem findViewItem(cn.oyzh.easyshell.trees.db.ShellDBTreeItem<?, ?> scopeItem, String viewName) {
        return scopeItem == null ? this.findViewItem(viewName) : this.searchViewItem(scopeItem, viewName);
    }

    /**
     * 查找视图节点
     *
     * @param parent   父节点
     * @param viewName 视图名称
     * @return 视图节点
     */
    private ShellJdbcViewTreeItem searchViewItem(TreeItem<?> parent, String viewName) {
        if (parent instanceof ShellDBViewsTreeItem<?> group && !group.isLoaded()) {
            group.loadChildSync();
        }
        for (TreeItem<?> child : parent.getChildren()) {
            if (child instanceof ShellJdbcViewTreeItem item && item.viewName().equals(viewName)) {
                return item;
            }
            ShellJdbcViewTreeItem result = this.searchViewItem(child, viewName);
            if (result != null) {
                return result;
            }
        }
        return null;
    }
}
