package cn.oyzh.easyshell.trees.oceanbase.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTerminalTreeItemValue;
import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * oceanbase终端树节点
 *
 * @author oyzh
 * @since 2026-10-09
 */
public class ShellOceanbaseTerminalTreeItem extends ShellDBTreeItem<ShellDBTerminalTreeItemValue, ShellOceanbaseClient> {

    /**
     * 构造终端节点
     *
     * @param treeView 树视图
     */
    public ShellOceanbaseTerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBTerminalTreeItemValue(this));
    }

    /**
     * 获取父节点
     *
     * @return 父节点
     */
    public ShellOceanbaseDatabaseTreeItem parent() {
        return (ShellOceanbaseDatabaseTreeItem) super.parent();
    }

    @Override
    public void onPrimarySingleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
