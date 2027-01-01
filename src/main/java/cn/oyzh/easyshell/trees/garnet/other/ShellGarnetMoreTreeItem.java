package cn.oyzh.easyshell.trees.garnet.other;

import cn.oyzh.easyshell.trees.garnet.ShellGarnetTreeItem;
import cn.oyzh.easyshell.trees.garnet.ShellGarnetTreeView;
import cn.oyzh.easyshell.trees.garnet.key.ShellGarnetKeysTreeItem;
import javafx.scene.control.TreeItem;

/**
 * redis加载更多节点
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellGarnetMoreTreeItem extends ShellGarnetTreeItem<ShellGarnetMoreTreeItemValue> {

    /**
     * 构造加载更多节点
     *
     * @param treeView 树视图
     */
    public ShellGarnetMoreTreeItem(ShellGarnetTreeView treeView) {
        super(treeView);
        super.setSortable(false);
        super.setFilterable(false);
        this.setValue(new ShellGarnetMoreTreeItemValue());
    }

    @Override
    public ShellGarnetKeysTreeItem parent() {
        TreeItem<?> parent = this.getParent();
        return (ShellGarnetKeysTreeItem) parent;
    }

    @Override
    public void onPrimaryDoubleClick() {
        //        if (!this.isLoading()) {
        ShellGarnetKeysTreeItem treeItem = this.parent();
        if (treeItem != null) {
            treeItem.loadChild();
        }
        //        }
    }

    @Override
    public int compareTo(Object o) {
        if (o instanceof ShellGarnetMoreTreeItem) {
            return 0;
        }
        return 1;
    }

}
