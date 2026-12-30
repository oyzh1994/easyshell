package cn.oyzh.easyshell.trees.hsqldb.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTerminalTreeItemValue;
import cn.oyzh.easyshell.trees.hsqldb.schema.ShellHsqldbSchemaTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * Hsqldb终端树节点
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellHsqldbTerminalTreeItem extends ShellDBTreeItem<ShellDBTerminalTreeItemValue, ShellHsqldbClient> {

    /**
     * 构造终端节点
     *
     * @param treeView 树视图
     */
    public ShellHsqldbTerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBTerminalTreeItemValue(this));
    }

    @Override
    public ShellHsqldbSchemaTreeItem parent() {
        return (ShellHsqldbSchemaTreeItem) super.parent();
    }

    @Override
    public void onPrimarySingleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
