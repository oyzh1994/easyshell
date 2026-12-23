package cn.oyzh.easyshell.trees.oracle.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTerminalTreeItemValue;
import cn.oyzh.easyshell.trees.oracle.schema.ShellOracleSchemaTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * Oracle数据库树终端节点
 *
 * @author oyzh
 * @since 2026-11-18
 */
public class ShellOracleTerminalTreeItem extends ShellDBTreeItem<ShellDBTerminalTreeItemValue, ShellOracleClient> {

    /**
     * 构造Oracle数据库树终端节点
     *
     * @param treeView 树视图
     */
    public ShellOracleTerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBTerminalTreeItemValue(this));
    }

    /**
     * 获取所属模式节点
     *
     * @return 模式节点
     */
    public ShellOracleSchemaTreeItem parent() {
        return (ShellOracleSchemaTreeItem) super.parent();
    }

    @Override
    public void onPrimarySingleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
