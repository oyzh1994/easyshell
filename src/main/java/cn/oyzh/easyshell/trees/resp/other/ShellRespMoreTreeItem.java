package cn.oyzh.easyshell.trees.resp.other;

import cn.oyzh.easyshell.trees.resp.ShellRespTreeItem;
import cn.oyzh.easyshell.trees.resp.ShellRespTreeView;
import cn.oyzh.easyshell.trees.resp.key.ShellRespKeysTreeItem;
import javafx.scene.control.TreeItem;

/**
 * redis加载更多节点
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespMoreTreeItem extends ShellRespTreeItem<ShellRespMoreTreeItemValue> {

    /**
     * 构造加载更多节点
     *
     * @param treeView 树视图
     */
    public ShellRespMoreTreeItem(ShellRespTreeView treeView) {
        super(treeView);
        super.setSortable(false);
        super.setFilterable(false);
        this.setValue(new ShellRespMoreTreeItemValue());
    }

    @Override
    public ShellRespKeysTreeItem parent() {
        TreeItem<?> parent = this.getParent();
        return (ShellRespKeysTreeItem) parent;
    }

    @Override
    public void onPrimaryDoubleClick() {
        //        if (!this.isLoading()) {
        ShellRespKeysTreeItem treeItem = this.parent();
        if (treeItem != null) {
            treeItem.loadChild();
        }
        //        }
    }

    @Override
    public int compareTo(Object o) {
        if (o instanceof ShellRespMoreTreeItem) {
            return 0;
        }
        return 1;
    }

}
