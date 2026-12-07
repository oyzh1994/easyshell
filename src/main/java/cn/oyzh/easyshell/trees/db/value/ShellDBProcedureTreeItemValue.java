package cn.oyzh.easyshell.trees.db.value;

import cn.oyzh.easyshell.trees.db.object.ShellDBProcedureTreeItem;
import cn.oyzh.fx.gui.svg.glyph.database.ProcedureSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * 数据库树Procedure节点值
 *
 * @author oyzh
 * @since 2026-12-07
 */
public class ShellDBProcedureTreeItemValue extends RichTreeItemValue {

    /**
     * 构造数据库树Procedure节点值
     *
     * @param item Procedure节点
     */
    public ShellDBProcedureTreeItemValue(ShellDBProcedureTreeItem<?> item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellDBProcedureTreeItem<?> item() {
        return (ShellDBProcedureTreeItem<?>) super.item();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new ProcedureSVGGlyph());
        }
        return super.graphic();
    }

    @Override
    public String name() {
        return this.item().procedureName();
    }
}
