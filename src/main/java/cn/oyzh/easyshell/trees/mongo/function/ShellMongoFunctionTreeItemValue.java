package cn.oyzh.easyshell.trees.mongo.function;

import cn.oyzh.fx.plus.gui.svg.glyph.database.FunctionSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * mongodb树函数节点值
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMongoFunctionTreeItemValue extends RichTreeItemValue {

    /**
     * 构造函数节点值
     *
     * @param item 函数节点
     */
    public ShellMongoFunctionTreeItemValue(ShellMongoFunctionTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellMongoFunctionTreeItem item() {
        return (ShellMongoFunctionTreeItem) super.item();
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
