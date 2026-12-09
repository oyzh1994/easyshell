package cn.oyzh.easyshell.mysql.trees;

import cn.oyzh.easyshell.mysql.ShellMysqlClient;
//import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.mysql.trees.root.ShellMysqlRootTreeItem;

/**
 * mysql树视图
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMysqlTreeView extends ShellDBTreeView<ShellMysqlClient> {

    /**
     * 构造mysql树视图
     */
    public ShellMysqlTreeView() {
        this.dragContent = "mysql_tree_drag";
    }

    @Override
    protected ShellDBTreeItem<?, ShellMysqlClient> createRoot() {
        return new ShellMysqlRootTreeItem(this);
    }

    // 旧实现：与基类完全一致（只返回 new ShellDBTreeItemFilter<>()），已由 ShellDBTreeView#createItemFilter() 提供默认实现，原文注释保留待清理
//    @Override
//    protected ShellDBTreeItemFilter<ShellMysqlClient> createItemFilter() {
//        return new ShellDBTreeItemFilter<>();
//    }

    @Override
    public ShellMysqlRootTreeItem root() {
        return (ShellMysqlRootTreeItem) super.root();
    }
}
