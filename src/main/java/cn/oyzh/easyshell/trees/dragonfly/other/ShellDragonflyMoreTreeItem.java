package cn.oyzh.easyshell.trees.dragonfly.other;

import cn.oyzh.easyshell.trees.dragonfly.ShellDragonflyTreeItem;
import cn.oyzh.easyshell.trees.dragonfly.ShellDragonflyTreeView;
import cn.oyzh.easyshell.trees.dragonfly.key.ShellDragonflyKeysTreeItem;
import javafx.scene.control.TreeItem;

/**
 * dragonfly加载更多节点
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyMoreTreeItem extends ShellDragonflyTreeItem<ShellDragonflyMoreTreeItemValue> {

    /**
     * 构造加载更多节点
     *
     * @param treeView 树视图
     */
    public ShellDragonflyMoreTreeItem(ShellDragonflyTreeView treeView) {
        super(treeView);
        super.setSortable(false);
        super.setFilterable(false);
        this.setValue(new ShellDragonflyMoreTreeItemValue());
    }

    @Override
    public ShellDragonflyKeysTreeItem parent() {
        TreeItem<?> parent = this.getParent();
        return (ShellDragonflyKeysTreeItem) parent;
    }

    @Override
    public void onPrimaryDoubleClick() {
        //        if (!this.isLoading()) {
        ShellDragonflyKeysTreeItem treeItem = this.parent();
        if (treeItem != null) {
            treeItem.loadChild();
        }
        //        }
    }

    @Override
    public int compareTo(Object o) {
        if (o instanceof ShellDragonflyMoreTreeItem) {
            return 0;
        }
        return 1;
    }

}
