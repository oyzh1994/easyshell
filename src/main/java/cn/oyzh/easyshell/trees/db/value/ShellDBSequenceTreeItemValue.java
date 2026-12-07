package cn.oyzh.easyshell.trees.db.value;

import cn.oyzh.easyshell.trees.db.object.ShellDBSequenceTreeItem;
import cn.oyzh.fx.gui.svg.glyph.database.SequenceSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * 数据库树Sequence节点值
 *
 * @author oyzh
 * @since 2026-12-07
 */
public class ShellDBSequenceTreeItemValue extends RichTreeItemValue {

    /**
     * 构造数据库树Sequence节点值
     *
     * @param item Sequence节点
     */
    public ShellDBSequenceTreeItemValue(ShellDBSequenceTreeItem<?> item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellDBSequenceTreeItem<?> item() {
        return (ShellDBSequenceTreeItem<?>) super.item();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new SequenceSVGGlyph());
        }
        return super.graphic();
    }

    @Override
    public String name() {
        return this.item().sequenceName();
    }
}
