package cn.oyzh.easyshell.trees.dragonfly.query;

import cn.oyzh.fx.plus.gui.svg.glyph.QuerySVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * dragonfly查询节点值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyQueryTreeItemValue extends RichTreeItemValue {

    /**
     * 构造查询节点值
     *
     * @param item 查询节点
     */
    public ShellDragonflyQueryTreeItemValue(ShellDragonflyQueryTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellDragonflyQueryTreeItem item() {
        return (ShellDragonflyQueryTreeItem) super.item();
    }

    @Override
    public String name() {
        return this.item().queryName();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new QuerySVGGlyph());
        }
        return super.graphic();
    }
}
