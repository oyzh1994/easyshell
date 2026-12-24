package cn.oyzh.easyshell.trees.kingbase.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTerminalTreeItemValue;
import cn.oyzh.easyshell.trees.kingbase.schema.ShellKingbaseSchemaTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * Kingbase数据库树终端节点
 *
 * @author oyzh
 * @since 2026-11-06
 */
public class ShellKingbaseTerminalTreeItem extends ShellDBTreeItem<ShellDBTerminalTreeItemValue, ShellKingbaseClient> {

    /**
     * 构造Kingbase数据库树终端节点
     *
     * @param treeView 树视图
     */
    public ShellKingbaseTerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBTerminalTreeItemValue(this));
    }

    /**
     * 获取所属模式节点
     *
     * @return 模式节点
     */
    public ShellKingbaseSchemaTreeItem parent() {
        return (ShellKingbaseSchemaTreeItem) super.parent();
    }

    @Override
    public void onPrimarySingleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
