package cn.oyzh.easyshell.trees.db.value;

import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
import cn.oyzh.fx.gui.svg.glyph.database.FunctionSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * 数据库树Function节点值
 *
 * @author oyzh
 * @since 2026-12-07
 */
public class ShellDBFunctionTreeItemValue extends RichTreeItemValue {

    /**
     * 构造数据库树Function节点值
     *
     * @param item Function节点
     */
    public ShellDBFunctionTreeItemValue(ShellDBFunctionTreeItem<?> item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellDBFunctionTreeItem<?> item() {
        return (ShellDBFunctionTreeItem<?>) super.item();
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
