package cn.oyzh.easyshell.query.hive;

import cn.oyzh.easyshell.query.ShellQueryPromptListView;
import cn.oyzh.fx.plus.gui.svg.glyph.KeywordsSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.TableSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.ViewSVGGlyph;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.svg.SVGLabel;
import javafx.scene.paint.Color;

/**
 * Hive 查询提示列表。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellHiveQueryPromptListView extends ShellQueryPromptListView<ShellHiveQueryPromptItem> {

    @Override
    protected SVGLabel initPromptLabel(ShellHiveQueryPromptItem item) {
        SVGLabel label = null;
        if (item.isKeywordType()) {
            label = new SVGLabel(item.getContent(), new KeywordsSVGGlyph());
        } else if (item.isTableType()) {
            label = new SVGLabel(item.getContent(), new TableSVGGlyph());
        } else if (item.isViewType()) {
            label = new SVGLabel(item.getContent(), new ViewSVGGlyph());
        }
        if (label != null) {
            label.tipText(item.getContent());
        }
        return label;
    }

    @Override
    protected FXLabel initExtLabel(ShellHiveQueryPromptItem item) {
        FXLabel label = null;
        if ((item.isTableType() || item.isViewType()) && item.getExtContent() != null) {
            label = new FXLabel(item.getExtContent());
            label.textFill(Color.valueOf("#D3D3D3"));
            label.tipText(item.getContent());
        }
        return label;
    }
}
