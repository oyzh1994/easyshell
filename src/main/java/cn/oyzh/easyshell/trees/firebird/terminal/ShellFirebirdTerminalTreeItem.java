package cn.oyzh.easyshell.trees.firebird.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.firebird.ShellFirebirdClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTerminalTreeItemValue;
import cn.oyzh.easyshell.trees.firebird.schema.ShellFirebirdSchemaTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * Firebird数据库树终端节点
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class ShellFirebirdTerminalTreeItem extends ShellDBTreeItem<ShellDBTerminalTreeItemValue, ShellFirebirdClient> {

    /**
     * 构造Firebird数据库树终端节点
     *
     * @param treeView 树视图
     */
    public ShellFirebirdTerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBTerminalTreeItemValue(this));
    }

    /**
     * 获取所属模式节点
     *
     * @return 模式节点
     */
    public ShellFirebirdSchemaTreeItem parent() {
        return (ShellFirebirdSchemaTreeItem) super.parent();
    }

    @Override
    public void onPrimarySingleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
