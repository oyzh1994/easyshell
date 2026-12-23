package cn.oyzh.easyshell.tabs.kingbase.home;

import cn.oyzh.fx.plus.gui.svg.glyph.database.KingbaseSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * kingbase主页tab
 *
 * @author oyzh
 * @since 2026-11-06
 */
public class ShellKingbaseHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "kingbase/home/shellKingbaseHomeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        KingbaseSVGGlyph graphic = (KingbaseSVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new KingbaseSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public ShellKingbaseHomeTabController controller() {
        return (ShellKingbaseHomeTabController) super.controller();
    }
}
