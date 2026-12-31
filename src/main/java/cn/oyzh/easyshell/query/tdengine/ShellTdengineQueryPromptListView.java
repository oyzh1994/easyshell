package cn.oyzh.easyshell.query.tdengine;

import cn.oyzh.easyshell.query.ShellQueryPromptListView;
import cn.oyzh.fx.plus.gui.svg.glyph.KeywordsSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.TableSVGGlyph;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.svg.SVGLabel;
import javafx.scene.paint.Color;

/**
 * Tdengine 查询提示列表。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellTdengineQueryPromptListView extends ShellQueryPromptListView<ShellTdengineQueryPromptItem> {

    @Override
    protected SVGLabel initPromptLabel(ShellTdengineQueryPromptItem item) {
        SVGLabel label = null;
        if (item.isKeywordType()) {
            label = new SVGLabel(item.getContent(), new KeywordsSVGGlyph());
        } else if (item.isTableType()) {
            label = new SVGLabel(item.getContent(), new TableSVGGlyph());
        }
        if (label != null) {
            label.setTipText(item.getContent());
        }
        return label;
    }

    @Override
    protected FXLabel initExtLabel(ShellTdengineQueryPromptItem item) {
        FXLabel label = null;
        if (item.isTableType() && item.getExtContent() != null) {
            label = new FXLabel(item.getExtContent());
            label.setTextFill(Color.valueOf("#D3D3D3"));
            label.setTipText(item.getContent());
        }
        return label;
    }
}
