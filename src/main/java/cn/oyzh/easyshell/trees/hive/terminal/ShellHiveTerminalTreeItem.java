package cn.oyzh.easyshell.trees.hive.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.hive.ShellHiveClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTerminalTreeItemValue;
import cn.oyzh.easyshell.trees.hive.database.ShellHiveDatabaseTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * hive终端树节点
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellHiveTerminalTreeItem extends ShellDBTreeItem<ShellDBTerminalTreeItemValue, ShellHiveClient> {

    /**
     * 构造终端节点
     *
     * @param treeView 树视图
     */
    public ShellHiveTerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBTerminalTreeItemValue(this));
    }

    /**
     * 获取父节点
     *
     * @return 父节点
     */
    public ShellHiveDatabaseTreeItem parent() {
        return (ShellHiveDatabaseTreeItem) super.parent();
    }

    @Override
    public void onPrimarySingleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
