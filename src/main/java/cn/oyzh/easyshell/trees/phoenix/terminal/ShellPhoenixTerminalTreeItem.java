package cn.oyzh.easyshell.trees.phoenix.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.trees.phoenix.ShellPhoenixTreeItem;
import cn.oyzh.easyshell.trees.phoenix.schema.ShellPhoenixSchemaTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTerminalTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * Phoenix 终端树节点。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellPhoenixTerminalTreeItem extends ShellPhoenixTreeItem<ShellDBTerminalTreeItemValue> {

    /**
     * 构造终端节点
     *
     * @param treeView 树视图
     */
    public ShellPhoenixTerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBTerminalTreeItemValue(this));
    }

    @Override
    public ShellPhoenixSchemaTreeItem parent() {
        return (ShellPhoenixSchemaTreeItem) super.parent();
    }

    @Override
    public void onPrimarySingleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
