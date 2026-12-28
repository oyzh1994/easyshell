package cn.oyzh.easyshell.query.etcd;

import cn.oyzh.easyshell.query.ShellQueryPromptListView;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.controls.svg.SVGLabel;
import cn.oyzh.fx.plus.gui.svg.glyph.KeywordsSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.ParamSVGGlyph;

/**
 * etcd查询提示内容组件
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdQueryPromptListView extends ShellQueryPromptListView<ShellEtcdQueryPromptItem> {

    @Override
    protected SVGLabel initPromptLabel(ShellEtcdQueryPromptItem item) {
        SVGLabel label = null;
        if (item.isKeywordType()) {
            SVGGlyph svgGlyph = new KeywordsSVGGlyph();
            label = new SVGLabel(item.getContent(), svgGlyph);
        } else if (item.isParamType()) {
            SVGGlyph svgGlyph = new ParamSVGGlyph();
            label = new SVGLabel(item.getContent(), svgGlyph);
        }
        if (label != null) {
            label.setTipText(item.getContent());
        }
        return label;
    }

    @Override
    protected FXLabel initExtLabel(ShellEtcdQueryPromptItem item) {
        return null;
    }
}