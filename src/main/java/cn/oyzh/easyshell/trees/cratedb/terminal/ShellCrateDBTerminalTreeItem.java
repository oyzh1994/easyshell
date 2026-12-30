package cn.oyzh.easyshell.trees.cratedb.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.trees.cratedb.ShellCrateDBTreeItem;
import cn.oyzh.easyshell.trees.cratedb.schema.ShellCrateDBSchemaTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTerminalTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * CrateDB 终端树节点。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellCrateDBTerminalTreeItem extends ShellCrateDBTreeItem<ShellDBTerminalTreeItemValue> {

    /**
     * 构造终端节点
     *
     * @param treeView 树视图
     */
    public ShellCrateDBTerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBTerminalTreeItemValue(this));
    }

    @Override
    public ShellCrateDBSchemaTreeItem parent() {
        return (ShellCrateDBSchemaTreeItem) super.parent();
    }

    @Override
    public void onPrimarySingleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
