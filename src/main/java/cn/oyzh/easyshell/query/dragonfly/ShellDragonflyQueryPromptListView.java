package cn.oyzh.easyshell.query.dragonfly;

import cn.oyzh.easyshell.fx.svg.glyph.dragonfly.KeysSVGGlyph;
import cn.oyzh.easyshell.query.ShellQueryPromptListView;
import cn.oyzh.fx.plus.gui.svg.glyph.KeywordsSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.ParamSVGGlyph;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.controls.svg.SVGLabel;

/**
 * dragonfly查询提示组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyQueryPromptListView extends ShellQueryPromptListView<ShellDragonflyQueryPromptItem> {

    @Override
    protected SVGLabel initPromptLabel(ShellDragonflyQueryPromptItem item) {
        SVGLabel label = null;
        if (item.isKeywordType()) {
            SVGGlyph svgGlyph = new KeywordsSVGGlyph();
            label = new SVGLabel(item.getContent(), svgGlyph);
        } else if (item.isParamType()) {
            SVGGlyph svgGlyph = new ParamSVGGlyph();
            label = new SVGLabel(item.getContent(), svgGlyph);
        } else if (item.isKeyType()) {
            SVGGlyph svgGlyph = new KeysSVGGlyph();
            label = new SVGLabel(item.getContent(), svgGlyph);
        }
        if (label != null) {
            label.tipText(item.getContent());
        }
        return label;
    }

    @Override
    protected FXLabel initExtLabel(ShellDragonflyQueryPromptItem item) {
        return null;
    }

}
