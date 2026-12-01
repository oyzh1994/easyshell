package cn.oyzh.easyshell.trees.mysql;

import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.trees.db.DBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.DBTreeView;
import cn.oyzh.easyshell.trees.db.DBRootTreeItem;
import cn.oyzh.easyshell.trees.mysql.root.ShellMysqlRootTreeItem;

/**
 * mysql树视图
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMysqlTreeView extends DBTreeView<ShellMysqlClient> {

    /**
     * 构造mysql树视图
     */
    public ShellMysqlTreeView() {
        this.dragContent = "mysql_tree_drag";
    }

    @Override
    protected DBRootTreeItem<?, ?, ShellMysqlClient> createRoot() {
        return new ShellMysqlRootTreeItem(this);
    }

    @Override
    protected DBTreeItemFilter<ShellMysqlClient> createItemFilter() {
        return new DBTreeItemFilter<>();
    }

    @Override
    public ShellMysqlRootTreeItem root() {
        return (ShellMysqlRootTreeItem) super.root();
    }
}
