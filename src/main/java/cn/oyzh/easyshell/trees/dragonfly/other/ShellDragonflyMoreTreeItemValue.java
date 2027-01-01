package cn.oyzh.easyshell.trees.dragonfly.other;

import cn.oyzh.fx.plus.gui.svg.glyph.MoreSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;

/**
 * dragonfly加载更多节点值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyMoreTreeItemValue extends RichTreeItemValue {

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new MoreSVGGlyph());
        }
        return super.graphic();
    }

    @Override
    public String name() {
        return I18nHelper.loadMore();
    }
}
