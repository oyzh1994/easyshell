package cn.oyzh.easyshell.query.memcached;

import cn.oyzh.easyshell.query.ShellQueryPromptListView;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.controls.svg.SVGLabel;
import cn.oyzh.fx.plus.gui.svg.glyph.KeywordsSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.ParamSVGGlyph;

/**
 * memcached查询提示内容组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedQueryPromptListView extends ShellQueryPromptListView<ShellMemcachedQueryPromptItem> {

    @Override
    protected SVGLabel initPromptLabel(ShellMemcachedQueryPromptItem item) {
        SVGLabel label = null;
        if (item.isKeywordType()) {
            SVGGlyph svgGlyph = new KeywordsSVGGlyph();
            label = new SVGLabel(item.getContent(), svgGlyph);
        } else if (item.isParamType()) {
            SVGGlyph svgGlyph = new ParamSVGGlyph();
            label = new SVGLabel(item.getContent(), svgGlyph);
        }
        if (label != null) {
            label.tipText(item.getContent());
        }
        return label;
    }

    @Override
    protected FXLabel initExtLabel(ShellMemcachedQueryPromptItem item) {
        return null;
    }
}