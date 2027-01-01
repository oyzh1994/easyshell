package cn.oyzh.easyshell.query.influxdb;

import cn.oyzh.easyshell.query.ShellQueryPromptListView;
import cn.oyzh.fx.plus.gui.svg.glyph.KeywordsSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.TableSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.ViewSVGGlyph;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.svg.SVGLabel;
import javafx.scene.paint.Color;

/**
 * InfluxDB 查询提示列表。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellInfluxdbQueryPromptListView extends ShellQueryPromptListView<ShellInfluxdbQueryPromptItem> {

    @Override
    protected SVGLabel initPromptLabel(ShellInfluxdbQueryPromptItem item) {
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
    protected FXLabel initExtLabel(ShellInfluxdbQueryPromptItem item) {
        FXLabel label = null;
        if ((item.isTableType() || item.isViewType()) && item.getExtContent() != null) {
            label = new FXLabel(item.getExtContent());
            label.textFill(Color.valueOf("#D3D3D3"));
            label.tipText(item.getContent());
        }
        return label;
    }
}
