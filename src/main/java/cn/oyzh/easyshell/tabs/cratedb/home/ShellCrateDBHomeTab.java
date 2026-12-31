package cn.oyzh.easyshell.tabs.cratedb.home;

import cn.oyzh.fx.plus.gui.svg.glyph.database.CrateDBSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * CrateDB 主页标签页。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellCrateDBHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "cratedb/home/shellCrateDBHomeTab.fxml";
    }

    @Override
    public ShellCrateDBHomeTabController controller() {
        return (ShellCrateDBHomeTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new CrateDBSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }
}
