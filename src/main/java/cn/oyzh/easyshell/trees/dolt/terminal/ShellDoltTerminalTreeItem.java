package cn.oyzh.easyshell.trees.dolt.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.dolt.ShellDoltClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTerminalTreeItemValue;
import cn.oyzh.easyshell.trees.dolt.database.ShellDoltDatabaseTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * dolt终端树节点
 *
 * @author oyzh
 * @since 2026-06-16
 */
public class ShellDoltTerminalTreeItem extends ShellDBTreeItem<ShellDBTerminalTreeItemValue, ShellDoltClient> {

    /**
     * 构造终端节点
     *
     * @param treeView 树视图
     */
    public ShellDoltTerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBTerminalTreeItemValue(this));
    }

    /**
     * 获取父节点
     *
     * @return 父节点
     */
    public ShellDoltDatabaseTreeItem parent() {
        return (ShellDoltDatabaseTreeItem) super.parent();
    }

    @Override
    public void onPrimarySingleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
