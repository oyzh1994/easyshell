package cn.oyzh.easyshell.tabs.firebird.home;

import cn.oyzh.fx.plus.gui.svg.glyph.database.FirebirdSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * Firebird主页tab
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class ShellFirebirdHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "Firebird/home/ShellFirebirdHomeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        FirebirdSVGGlyph graphic = (FirebirdSVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new FirebirdSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public ShellFirebirdHomeTabController controller() {
        return (ShellFirebirdHomeTabController) super.controller();
    }
}
