package cn.oyzh.easyshell.trees.polardbx.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.polardbx.ShellPolardbxClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTerminalTreeItemValue;
import cn.oyzh.easyshell.trees.polardbx.database.ShellPolardbxDatabaseTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * polardbx终端树节点
 *
 * @author oyzh
 * @since 2026-10-09
 */
public class ShellPolardbxTerminalTreeItem extends ShellDBTreeItem<ShellDBTerminalTreeItemValue, ShellPolardbxClient> {

    /**
     * 构造终端节点
     *
     * @param treeView 树视图
     */
    public ShellPolardbxTerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBTerminalTreeItemValue(this));
    }

    /**
     * 获取父节点
     *
     * @return 父节点
     */
    public ShellPolardbxDatabaseTreeItem parent() {
        return (ShellPolardbxDatabaseTreeItem) super.parent();
    }

    @Override
    public void onPrimarySingleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
