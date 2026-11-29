package cn.oyzh.easyshell.trees.db2.function;

import cn.oyzh.fx.gui.svg.glyph.database.FunctionSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * Db2数据库树函数节点值
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDb2FunctionTreeItemValue extends RichTreeItemValue {

    /**
     * 构造Db2数据库树函数节点值
     *
     * @param item 函数节点
     */
    public ShellDb2FunctionTreeItemValue(ShellDb2FunctionTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellDb2FunctionTreeItem item() {
        return (ShellDb2FunctionTreeItem) super.item();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new FunctionSVGGlyph());
        }
        return super.graphic();
    }

    @Override
    public String name() {
        return this.item().functionName();
    }
}
