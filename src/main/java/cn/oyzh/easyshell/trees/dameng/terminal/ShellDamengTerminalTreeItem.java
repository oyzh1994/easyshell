package cn.oyzh.easyshell.trees.dameng.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTerminalTreeItemValue;
import cn.oyzh.easyshell.trees.dameng.schema.ShellDamengSchemaTreeItem;
import cn.oyzh.fx.gui.svg.glyph.TerminalSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;

/**
 * Dameng数据库树终端节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellDamengTerminalTreeItem extends ShellDBTreeItem<ShellDBTerminalTreeItemValue, ShellDamengClient> {

    /**
     * 构造Dameng数据库树终端节点
     *
     * @param treeView 树视图
     */
    public ShellDamengTerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBTerminalTreeItemValue(this));
    }

    /**
     * 获取所属模式节点
     *
     * @return 模式节点
     */
    public ShellDamengSchemaTreeItem parent() {
        return (ShellDamengSchemaTreeItem) super.parent();
    }

    @Override
    public void onPrimaryDoubleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
