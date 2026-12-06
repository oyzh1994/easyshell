package cn.oyzh.easyshell.trees.postgresql.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.event.postgresql.ShellPostgresqlEventUtil;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.fx.gui.svg.glyph.TerminalSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;

/**
 * Postgresql数据库树终端节点
 *
 * @author oyzh
 * @since 2026-11-06
 */
public class ShellPostgresqlTerminalTreeItem extends ShellDBTreeItem<ShellDBObjectTreeItemValue, ShellPostgresqlClient> {

    /**
     * 构造Postgresql数据库树终端节点
     *
     * @param treeView 树视图
     */
    public ShellPostgresqlTerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBObjectTreeItemValue(this, I18nHelper::terminal, TerminalSVGGlyph::new));
    }

    /**
     * 获取所属模式节点
     *
     * @return 模式节点
     */
    public ShellPostgresqlSchemaTreeItem parent() {
        return (ShellPostgresqlSchemaTreeItem) super.parent();
    }

    @Override
    public void onPrimaryDoubleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
