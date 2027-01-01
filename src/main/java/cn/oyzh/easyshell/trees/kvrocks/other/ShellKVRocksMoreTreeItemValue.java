package cn.oyzh.easyshell.trees.kvrocks.other;

import cn.oyzh.fx.plus.gui.svg.glyph.MoreSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;

/**
 * redis加载更多节点值
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksMoreTreeItemValue extends RichTreeItemValue {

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
