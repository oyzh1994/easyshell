package cn.oyzh.easyshell.query.questdb;

import cn.oyzh.easyshell.query.ShellQueryPromptListView;
import cn.oyzh.fx.plus.gui.svg.glyph.KeywordsSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.TableSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.ViewSVGGlyph;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.svg.SVGLabel;
import javafx.scene.paint.Color;

/**
 * QuestDB 查询提示列表。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellQuestdbQueryPromptListView extends ShellQueryPromptListView<ShellQuestdbQueryPromptItem> {

    @Override
    protected SVGLabel initPromptLabel(ShellQuestdbQueryPromptItem item) {
        SVGLabel label = null;
        if (item.isKeywordType()) {
            label = new SVGLabel(item.getContent(), new KeywordsSVGGlyph());
        } else if (item.isTableType()) {
            label = new SVGLabel(item.getContent(), new TableSVGGlyph());
        } else if (item.isViewType()) {
            label = new SVGLabel(item.getContent(), new ViewSVGGlyph());
        }
        if (label != null) {
            label.setTipText(item.getContent());
        }
        return label;
    }

    @Override
    protected FXLabel initExtLabel(ShellQuestdbQueryPromptItem item) {
        FXLabel label = null;
        if ((item.isTableType() || item.isViewType()) && item.getExtContent() != null) {
            label = new FXLabel(item.getExtContent());
            label.setTextFill(Color.valueOf("#D3D3D3"));
            label.setTipText(item.getContent());
        }
        return label;
    }
}
