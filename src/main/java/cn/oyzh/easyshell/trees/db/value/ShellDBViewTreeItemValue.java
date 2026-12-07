package cn.oyzh.easyshell.trees.db.value;

import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.fx.gui.svg.glyph.database.ViewSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * 数据库树View节点值
 *
 * @author oyzh
 * @since 2026-12-07
 */
public class ShellDBViewTreeItemValue extends RichTreeItemValue {

    /**
     * 构造数据库树View节点值
     *
     * @param item View节点
     */
    public ShellDBViewTreeItemValue(ShellDBViewTreeItem<?, ?, ?, ?> item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellDBViewTreeItem<?, ?, ?, ?> item() {
        return (ShellDBViewTreeItem<?, ?, ?, ?>) super.item();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new ViewSVGGlyph());
        }
        return super.graphic();
    }

    @Override
    public String name() {
        return this.item().viewName();
    }
}
