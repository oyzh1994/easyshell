package cn.oyzh.easyshell.trees.oracle;

import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.trees.db.DBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.DBTreeView;
import cn.oyzh.easyshell.trees.db.DBRootTreeItem;
import cn.oyzh.easyshell.trees.oracle.root.ShellOracleRootTreeItem;

/**
 * Oracle数据库树视图
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellOracleTreeView extends DBTreeView<ShellOracleClient> {

    /**
     * 构造Oracle数据库树视图
     */
    public ShellOracleTreeView() {
        this.dragContent = "oracle_tree_drag";
    }

    @Override
    protected DBRootTreeItem<?, ?, ShellOracleClient> createRoot() {
        return new ShellOracleRootTreeItem(this);
    }

    @Override
    protected DBTreeItemFilter<ShellOracleClient> createItemFilter() {
        return new DBTreeItemFilter<>();
    }

    @Override
    public ShellOracleRootTreeItem root() {
        return (ShellOracleRootTreeItem) super.root();
    }
}
