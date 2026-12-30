package cn.oyzh.easyshell.trees.tdengine.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.tdengine.ShellTdengineClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTerminalTreeItemValue;
import cn.oyzh.easyshell.trees.tdengine.database.ShellTdengineDatabaseTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * tdengine终端树节点
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellTdengineTerminalTreeItem extends ShellDBTreeItem<ShellDBTerminalTreeItemValue, ShellTdengineClient> {

    /**
     * 构造终端节点
     *
     * @param treeView 树视图
     */
    public ShellTdengineTerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBTerminalTreeItemValue(this));
    }

    /**
     * 获取父节点
     *
     * @return 父节点
     */
    public ShellTdengineDatabaseTreeItem parent() {
        return (ShellTdengineDatabaseTreeItem) super.parent();
    }

    @Override
    public void onPrimarySingleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
