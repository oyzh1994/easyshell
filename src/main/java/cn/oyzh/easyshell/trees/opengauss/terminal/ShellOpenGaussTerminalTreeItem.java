package cn.oyzh.easyshell.trees.opengauss.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.opengauss.ShellOpenGaussClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTerminalTreeItemValue;
import cn.oyzh.easyshell.trees.opengauss.schema.ShellOpenGaussSchemaTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * OpenGauss数据库树终端节点
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellOpenGaussTerminalTreeItem extends ShellDBTreeItem<ShellDBTerminalTreeItemValue, ShellOpenGaussClient> {

    /**
     * 构造OpenGauss数据库树终端节点
     *
     * @param treeView 树视图
     */
    public ShellOpenGaussTerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBTerminalTreeItemValue(this));
    }

    /**
     * 获取所属模式节点
     *
     * @return 模式节点
     */
    public ShellOpenGaussSchemaTreeItem parent() {
        return (ShellOpenGaussSchemaTreeItem) super.parent();
    }

    @Override
    public void onPrimarySingleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
