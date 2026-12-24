package cn.oyzh.easyshell.trees.duckdb.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.trees.duckdb.ShellDuckdbTreeItem;
import cn.oyzh.easyshell.trees.duckdb.schema.ShellDuckdbSchemaTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTerminalTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * Duckdb 终端树节点。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class ShellDuckdbTerminalTreeItem extends ShellDuckdbTreeItem<ShellDBTerminalTreeItemValue> {

    /**
     * 构造终端节点
     *
     * @param treeView 树视图
     */
    public ShellDuckdbTerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBTerminalTreeItemValue(this));
    }

    @Override
    public ShellDuckdbSchemaTreeItem parent() {
        return (ShellDuckdbSchemaTreeItem) super.parent();
    }

    @Override
    public void onPrimarySingleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
