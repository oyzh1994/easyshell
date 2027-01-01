package cn.oyzh.easyshell.trees.tendis.other;

import cn.oyzh.easyshell.trees.tendis.ShellTendisTreeItem;
import cn.oyzh.easyshell.trees.tendis.ShellTendisTreeView;
import cn.oyzh.easyshell.trees.tendis.key.ShellTendisKeysTreeItem;
import javafx.scene.control.TreeItem;

/**
 * redis加载更多节点
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTendisMoreTreeItem extends ShellTendisTreeItem<ShellTendisMoreTreeItemValue> {

    /**
     * 构造加载更多节点
     *
     * @param treeView 树视图
     */
    public ShellTendisMoreTreeItem(ShellTendisTreeView treeView) {
        super(treeView);
        super.setSortable(false);
        super.setFilterable(false);
        this.setValue(new ShellTendisMoreTreeItemValue());
    }

    @Override
    public ShellTendisKeysTreeItem parent() {
        TreeItem<?> parent = this.getParent();
        return (ShellTendisKeysTreeItem) parent;
    }

    @Override
    public void onPrimaryDoubleClick() {
        //        if (!this.isLoading()) {
        ShellTendisKeysTreeItem treeItem = this.parent();
        if (treeItem != null) {
            treeItem.loadChild();
        }
        //        }
    }

    @Override
    public int compareTo(Object o) {
        if (o instanceof ShellTendisMoreTreeItem) {
            return 0;
        }
        return 1;
    }

}
