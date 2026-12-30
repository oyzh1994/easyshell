package cn.oyzh.easyshell.trees.iris.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.iris.ShellIrisClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTerminalTreeItemValue;
import cn.oyzh.easyshell.trees.iris.schema.ShellIrisSchemaTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * Iris数据库树终端节点
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisTerminalTreeItem extends ShellDBTreeItem<ShellDBTerminalTreeItemValue, ShellIrisClient> {

    /**
     * 构造Iris数据库树终端节点
     *
     * @param treeView 树视图
     */
    public ShellIrisTerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBTerminalTreeItemValue(this));
    }

    /**
     * 获取所属模式节点
     *
     * @return 模式节点
     */
    public ShellIrisSchemaTreeItem parent() {
        return (ShellIrisSchemaTreeItem) super.parent();
    }

    @Override
    public void onPrimarySingleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
