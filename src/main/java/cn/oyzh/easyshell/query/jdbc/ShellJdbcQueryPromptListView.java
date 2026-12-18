package cn.oyzh.easyshell.query.jdbc;

import cn.oyzh.easyshell.query.ShellQueryPromptListView;
import cn.oyzh.fx.gui.svg.glyph.KeywordsSVGGlyph;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.svg.SVGLabel;

/**
 * 通用 JDBC 查询提示列表。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class ShellJdbcQueryPromptListView extends ShellQueryPromptListView<ShellJdbcQueryPromptItem> {

    @Override
    protected SVGLabel initPromptLabel(ShellJdbcQueryPromptItem item) {
        if (item.isKeywordType()) {
            SVGLabel label = new SVGLabel(item.getContent(), new KeywordsSVGGlyph());
            label.setTipText(item.getContent());
            return label;
        }
        return null;
    }

    @Override
    protected FXLabel initExtLabel(ShellJdbcQueryPromptItem item) {
        return null;
    }
}
