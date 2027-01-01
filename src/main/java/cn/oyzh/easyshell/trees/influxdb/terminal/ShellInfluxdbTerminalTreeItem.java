package cn.oyzh.easyshell.trees.influxdb.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTerminalTreeItemValue;
import cn.oyzh.easyshell.trees.influxdb.database.ShellInfluxdbDatabaseTreeItem;
import cn.oyzh.easyshell.influxdb.ShellInfluxdbClient;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * InfluxDB 终端树节点。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellInfluxdbTerminalTreeItem extends ShellDBTreeItem<ShellDBTerminalTreeItemValue, ShellInfluxdbClient> {

    /**
     * 构造终端节点
     *
     * @param treeView 树视图
     */
    public ShellInfluxdbTerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBTerminalTreeItemValue(this));
    }

    /**
     * 获取父节点
     *
     * @return 父节点
     */
    public ShellInfluxdbDatabaseTreeItem parent() {
        return (ShellInfluxdbDatabaseTreeItem) super.parent();
    }

    @Override
    public void onPrimarySingleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
