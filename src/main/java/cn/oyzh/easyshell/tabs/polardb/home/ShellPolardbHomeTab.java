package cn.oyzh.easyshell.tabs.polardb.home;

import cn.oyzh.fx.plus.gui.svg.glyph.database.PolarDBSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * PolarDB 主页标签页
 *
 * @author oyzh
 * @since 2026-10-09
 */
public class ShellPolardbHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "polardb/home/shellPolardbHomeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        PolarDBSVGGlyph graphic = (PolarDBSVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new PolarDBSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public ShellPolardbHomeTabController controller() {
        return (ShellPolardbHomeTabController) super.controller();
    }
}
