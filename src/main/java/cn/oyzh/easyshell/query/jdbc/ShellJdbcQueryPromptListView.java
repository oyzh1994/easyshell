package cn.oyzh.easyshell.query.jdbc;

import cn.oyzh.easyshell.query.ShellQueryPromptListView;
import cn.oyzh.fx.plus.gui.svg.glyph.KeywordsSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DatabaseSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.FunctionSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.ProcedureSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.TableSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.ViewSVGGlyph;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.svg.SVGLabel;
import javafx.scene.paint.Color;

/**
 * 通用 JDBC 查询提示列表。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class ShellJdbcQueryPromptListView extends ShellQueryPromptListView<ShellJdbcQueryPromptItem> {

    @Override
    protected SVGLabel initPromptLabel(ShellJdbcQueryPromptItem item) {
        SVGLabel label = null;
        if (item.isDatabaseType()) {
            label = new SVGLabel(item.getContent(), new DatabaseSVGGlyph());
        } else if (item.isKeywordType()) {
            label = new SVGLabel(item.getContent(), new KeywordsSVGGlyph());
        } else if (item.isTableType()) {
            label = new SVGLabel(item.getContent(), new TableSVGGlyph());
        } else if (item.isViewType()) {
            label = new SVGLabel(item.getContent(), new ViewSVGGlyph());
        } else if (item.isFunctionType()) {
            label = new SVGLabel(item.getContent(), new FunctionSVGGlyph());
        } else if (item.isProcedureType()) {
            label = new SVGLabel(item.getContent(), new ProcedureSVGGlyph());
        }
        if (label != null) {
            label.setTipText(item.getContent());
        }
        return label;
    }

    @Override
    protected FXLabel initExtLabel(ShellJdbcQueryPromptItem item) {
        FXLabel label = null;
        if (item.isTableType() || item.isViewType() || item.isFunctionType()
                || item.isProcedureType()) {
            label = new FXLabel(item.getExtContent());
            label.setTextFill(Color.valueOf("#D3D3D3"));
        }
        if (label != null) {
            label.setTipText(item.getContent());
        }
        return label;
    }
}
