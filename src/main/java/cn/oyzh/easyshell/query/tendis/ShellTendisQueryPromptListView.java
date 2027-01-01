package cn.oyzh.easyshell.query.tendis;

import cn.oyzh.easyshell.fx.svg.glyph.tendis.KeysSVGGlyph;
import cn.oyzh.easyshell.query.ShellQueryPromptListView;
import cn.oyzh.fx.plus.gui.svg.glyph.KeywordsSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.ParamSVGGlyph;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.controls.svg.SVGLabel;

/**
 * redis查询提示组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTendisQueryPromptListView extends ShellQueryPromptListView<ShellTendisQueryPromptItem> {

    @Override
    protected SVGLabel initPromptLabel(ShellTendisQueryPromptItem item) {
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
    protected FXLabel initExtLabel(ShellTendisQueryPromptItem item) {
        return null;
    }

}
