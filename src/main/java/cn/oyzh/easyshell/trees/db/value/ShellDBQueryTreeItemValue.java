package cn.oyzh.easyshell.trees.db.value;

import cn.oyzh.easyshell.trees.db.query.ShellDBQueryTreeItem;
import cn.oyzh.fx.gui.svg.glyph.QuerySVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * 数据库树Query节点值
 *
 * @author oyzh
 * @since 2026-12-07
 */
public class ShellDBQueryTreeItemValue extends RichTreeItemValue {

    /**
     * 构造数据库树Query节点值
     *
     * @param item Query节点
     */
    public ShellDBQueryTreeItemValue(ShellDBQueryTreeItem<?> item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellDBQueryTreeItem<?> item() {
        return (ShellDBQueryTreeItem<?>) super.item();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new QuerySVGGlyph());
        }
        return super.graphic();
    }

    @Override
    public String name() {
        return this.item().queryName();
    }
}
