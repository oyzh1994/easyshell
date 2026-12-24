package cn.oyzh.easyshell.trees.polardb.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.polardb.ShellPolardbClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTerminalTreeItemValue;
import cn.oyzh.easyshell.trees.polardb.database.ShellPolardbDatabaseTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * polardb终端树节点
 *
 * @author oyzh
 * @since 2026-10-09
 */
public class ShellPolardbTerminalTreeItem extends ShellDBTreeItem<ShellDBTerminalTreeItemValue, ShellPolardbClient> {

    /**
     * 构造终端节点
     *
     * @param treeView 树视图
     */
    public ShellPolardbTerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBTerminalTreeItemValue(this));
    }

    /**
     * 获取父节点
     *
     * @return 父节点
     */
    public ShellPolardbDatabaseTreeItem parent() {
        return (ShellPolardbDatabaseTreeItem) super.parent();
    }

    @Override
    public void onPrimarySingleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
