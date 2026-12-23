package cn.oyzh.easyshell.trees.jdbc.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.trees.db.value.ShellDBTerminalTreeItemValue;
import cn.oyzh.easyshell.trees.jdbc.ShellJdbcTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * 通用 JDBC 终端树节点。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ShellJdbcTerminalTreeItem extends ShellJdbcTreeItem<ShellDBTerminalTreeItemValue> {

    /**
     * 构造终端节点
     *
     * @param treeView 树视图
     */
    public ShellJdbcTerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBTerminalTreeItemValue(this));
    }

    @Override
    public ShellDBTreeItem<?, ?> parent() {
        return (ShellDBTreeItem<?, ?>) super.parent();
    }

    @Override
    public void onPrimarySingleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
