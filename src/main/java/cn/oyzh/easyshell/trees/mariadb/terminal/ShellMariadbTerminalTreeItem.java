package cn.oyzh.easyshell.trees.mariadb.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.event.mariadb.ShellMariadbEventUtil;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
import cn.oyzh.fx.gui.svg.glyph.TerminalSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;

/**
 * mariadb终端树节点
 *
 * @author oyzh
 * @since 2026-10-09
 */
public class ShellMariadbTerminalTreeItem extends ShellDBTreeItem<ShellDBObjectTreeItemValue, ShellMariadbClient> {

    /**
     * 构造终端节点
     *
     * @param treeView 树视图
     */
    public ShellMariadbTerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBObjectTreeItemValue(this, I18nHelper::terminal, TerminalSVGGlyph::new));
    }

    /**
     * 获取父节点
     *
     * @return 父节点
     */
    public ShellMariadbDatabaseTreeItem parent() {
        return (ShellMariadbDatabaseTreeItem) super.parent();
    }

    @Override
    public void onPrimaryDoubleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
