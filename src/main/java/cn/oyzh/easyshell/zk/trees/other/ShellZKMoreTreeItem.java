package cn.oyzh.easyshell.zk.trees.other;

import cn.oyzh.easyshell.zk.trees.ShellZKTreeItem;
import cn.oyzh.easyshell.zk.trees.ShellZKTreeView;
import cn.oyzh.easyshell.zk.trees.node.ShellZKNodeTreeItem;
import javafx.scene.control.TreeItem;

/**
 * zk加载更多节点
 *
 * @author oyzh
 * @since 2025-09-01
 */
public class ShellZKMoreTreeItem extends ShellZKTreeItem<ShellZKMoreTreeItemValue> {

    /**
     * 构造加载更多节点
     *
     * @param treeView 树视图
     */
    public ShellZKMoreTreeItem(ShellZKTreeView treeView) {
        super(treeView);
        super.setSortable(false);
        super.setFilterable(false);
        this.setValue(new ShellZKMoreTreeItemValue());
    }

    @Override
    public ShellZKNodeTreeItem parent() {
        TreeItem<?> parent = this.getParent();
        return (ShellZKNodeTreeItem) parent;
    }

    @Override
    public void onPrimaryDoubleClick() {
        ShellZKNodeTreeItem treeItem = this.parent();
        if (treeItem != null) {
            treeItem.loadChild();
        }
    }

    @Override
    public int compareTo(Object o) {
        if (o instanceof ShellZKMoreTreeItem) {
            return 0;
        }
        return 1;
    }
}
