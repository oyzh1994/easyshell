package cn.oyzh.easyshell.tabs.polardbx.home;

import cn.oyzh.fx.plus.gui.svg.glyph.database.PolardbxSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * PolarDB-X 主页标签页
 *
 * @author oyzh
 * @since 2026-10-09
 */
public class ShellPolardbxHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "polardbx/home/shellPolardbxHomeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        PolardbxSVGGlyph graphic = (PolardbxSVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new PolardbxSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public ShellPolardbxHomeTabController controller() {
        return (ShellPolardbxHomeTabController) super.controller();
    }
}
