package cn.oyzh.easyshell.trees.clickhouse.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.clickhouse.ShellClickhouseClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTerminalTreeItemValue;
import cn.oyzh.easyshell.trees.clickhouse.database.ShellClickhouseDatabaseTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * clickhouse终端树节点
 *
 * @author oyzh
 * @since 2026-06-16
 */
public class ShellClickhouseTerminalTreeItem extends ShellDBTreeItem<ShellDBTerminalTreeItemValue, ShellClickhouseClient> {

    /**
     * 构造终端节点
     *
     * @param treeView 树视图
     */
    public ShellClickhouseTerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBTerminalTreeItemValue(this));
    }

    /**
     * 获取父节点
     *
     * @return 父节点
     */
    public ShellClickhouseDatabaseTreeItem parent() {
        return (ShellClickhouseDatabaseTreeItem) super.parent();
    }

    @Override
    public void onPrimarySingleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
