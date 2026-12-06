package cn.oyzh.easyshell.trees.db2.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.event.db2.ShellDb2EventUtil;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
import cn.oyzh.fx.gui.svg.glyph.TerminalSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;

/**
 * Db2数据库树终端节点
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDb2TerminalTreeItem extends ShellDBTreeItem<ShellDBObjectTreeItemValue, ShellDb2Client> {

    /**
     * 构造Db2数据库树终端节点
     *
     * @param treeView 树视图
     */
    public ShellDb2TerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBObjectTreeItemValue(this, I18nHelper::terminal, TerminalSVGGlyph::new));
    }

    /**
     * 获取所属模式节点
     *
     * @return 模式节点
     */
    public ShellDb2SchemaTreeItem parent() {
        return (ShellDb2SchemaTreeItem) super.parent();
    }

    @Override
    public void onPrimaryDoubleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
