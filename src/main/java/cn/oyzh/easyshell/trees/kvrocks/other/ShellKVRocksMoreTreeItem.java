package cn.oyzh.easyshell.trees.kvrocks.other;

import cn.oyzh.easyshell.trees.kvrocks.ShellKVRocksTreeItem;
import cn.oyzh.easyshell.trees.kvrocks.ShellKVRocksTreeView;
import cn.oyzh.easyshell.trees.kvrocks.key.ShellKVRocksKeysTreeItem;
import javafx.scene.control.TreeItem;

/**
 * redis加载更多节点
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksMoreTreeItem extends ShellKVRocksTreeItem<ShellKVRocksMoreTreeItemValue> {

    /**
     * 构造加载更多节点
     *
     * @param treeView 树视图
     */
    public ShellKVRocksMoreTreeItem(ShellKVRocksTreeView treeView) {
        super(treeView);
        super.setSortable(false);
        super.setFilterable(false);
        this.setValue(new ShellKVRocksMoreTreeItemValue());
    }

    @Override
    public ShellKVRocksKeysTreeItem parent() {
        TreeItem<?> parent = this.getParent();
        return (ShellKVRocksKeysTreeItem) parent;
    }

    @Override
    public void onPrimaryDoubleClick() {
        //        if (!this.isLoading()) {
        ShellKVRocksKeysTreeItem treeItem = this.parent();
        if (treeItem != null) {
            treeItem.loadChild();
        }
        //        }
    }

    @Override
    public int compareTo(Object o) {
        if (o instanceof ShellKVRocksMoreTreeItem) {
            return 0;
        }
        return 1;
    }

}
