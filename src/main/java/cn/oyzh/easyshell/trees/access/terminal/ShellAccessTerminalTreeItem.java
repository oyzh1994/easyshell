package cn.oyzh.easyshell.trees.access.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.trees.access.ShellAccessTreeItem;
import cn.oyzh.easyshell.trees.access.root.ShellAccessRootTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTerminalTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * Access 终端树节点。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class ShellAccessTerminalTreeItem extends ShellAccessTreeItem<ShellDBTerminalTreeItemValue> {

    /**
     * 构造终端节点
     *
     * @param treeView 树视图
     */
    public ShellAccessTerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBTerminalTreeItemValue(this));
    }

    @Override
    public ShellAccessRootTreeItem parent() {
        return (ShellAccessRootTreeItem) super.parent();
    }

    @Override
    public void onPrimarySingleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
