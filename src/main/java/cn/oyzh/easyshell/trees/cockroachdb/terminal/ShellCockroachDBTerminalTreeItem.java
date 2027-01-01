package cn.oyzh.easyshell.trees.cockroachdb.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTerminalTreeItemValue;
import cn.oyzh.easyshell.trees.cockroachdb.schema.ShellCockroachDBSchemaTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * CockroachDB数据库树终端节点
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellCockroachDBTerminalTreeItem extends ShellDBTreeItem<ShellDBTerminalTreeItemValue, ShellCockroachDBClient> {

    /**
     * 构造CockroachDB数据库树终端节点
     *
     * @param treeView 树视图
     */
    public ShellCockroachDBTerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBTerminalTreeItemValue(this));
    }

    /**
     * 获取所属模式节点
     *
     * @return 模式节点
     */
    public ShellCockroachDBSchemaTreeItem parent() {
        return (ShellCockroachDBSchemaTreeItem) super.parent();
    }

    @Override
    public void onPrimarySingleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
