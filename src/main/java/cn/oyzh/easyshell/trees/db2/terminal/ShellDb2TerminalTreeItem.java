package cn.oyzh.easyshell.trees.db2.terminal;

import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.event.db2.ShellDb2EventUtil;
import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeView;

/**
 * Db2数据库树终端节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellDb2TerminalTreeItem extends RichTreeItem<ShellDb2TerminalTreeItemValue> {

    /**
     * 构造Db2数据库树终端节点
     *
     * @param treeView 树视图
     */
    public ShellDb2TerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDb2TerminalTreeItemValue());
    }

    /**
     * 获取所属模式节点
     *
     * @return 模式节点
     */
    public ShellDb2SchemaTreeItem parent() {
        return (ShellDb2SchemaTreeItem) super.parent();
    }

    /**
     * 获取Db2数据库客户端
     *
     * @return Db2数据库客户端
     */
    public ShellDb2Client client() {
        return this.parent().client();
    }

    @Override
    public void onPrimaryDoubleClick() {
        ShellDb2EventUtil.terminalOpen(this.parent());
    }

}
