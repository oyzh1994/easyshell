package cn.oyzh.easyshell.sqlite.trees.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.trees.db.value.ShellDBTerminalTreeItemValue;
import cn.oyzh.easyshell.sqlite.trees.ShellSqliteTreeItem;
import cn.oyzh.easyshell.sqlite.trees.root.ShellSqliteRootTreeItem;
import cn.oyzh.fx.gui.svg.glyph.TerminalSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;

/**
 * SQLite终端树节点
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class ShellSqliteTerminalTreeItem extends ShellSqliteTreeItem<ShellDBTerminalTreeItemValue> {

    /**
     * 构造终端节点
     *
     * @param treeView 树视图
     */
    public ShellSqliteTerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBTerminalTreeItemValue(this));
    }

    @Override
    public ShellSqliteRootTreeItem parent() {
        return (ShellSqliteRootTreeItem) super.parent();
    }

//    /**
//     * 获取SQLite客户端
//     *
//     * @return SQLite客户端
//     */
//    public ShellSqliteClient client() {
//        return this.getTreeView().getClient();
//    }

    @Override
    public void onPrimaryDoubleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
