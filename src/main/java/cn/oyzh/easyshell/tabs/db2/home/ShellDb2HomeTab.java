package cn.oyzh.easyshell.tabs.db2.home;

import cn.oyzh.fx.plus.gui.svg.glyph.database.DB2SVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * db2主页tab
 *
 * @author oyzh
 * @since 2025-11-10
 */
public class ShellDb2HomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "db2/home/shellDb2HomeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        DB2SVGGlyph graphic = (DB2SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new DB2SVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public ShellDb2HomeTabController controller() {
        return (ShellDb2HomeTabController) super.controller();
    }
}
