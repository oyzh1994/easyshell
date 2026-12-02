package cn.oyzh.easyshell.trees.oracle;

import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.oracle.root.ShellOracleRootTreeItem;

/**
 * Oracle数据库树视图
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellOracleTreeView extends ShellDBTreeView<ShellOracleClient> {

    /**
     * 构造Oracle数据库树视图
     */
    public ShellOracleTreeView() {
        this.dragContent = "oracle_tree_drag";
    }

    @Override
    protected ShellDBTreeItem<?, ShellOracleClient> createRoot() {
        return new ShellOracleRootTreeItem(this);
    }

    @Override
    protected ShellDBTreeItemFilter<ShellOracleClient> createItemFilter() {
        return new ShellDBTreeItemFilter<>();
    }

    @Override
    public ShellOracleRootTreeItem root() {
        return (ShellOracleRootTreeItem) super.root();
    }
}
