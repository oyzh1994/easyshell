package cn.oyzh.easyshell.trees.snippet;

import cn.oyzh.fx.plus.gui.svg.glyph.SnippetSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;

/**
 * shell片段根节点值
 *
 * @author oyzh
 * @since 2025-02-14
 */
public class ShellSnippetRootTreeItemValue extends RichTreeItemValue {

    @Override
    public String name() {
        return I18nHelper.snippetList();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new SnippetSVGGlyph());
        }
        return super.graphic();
    }
}
