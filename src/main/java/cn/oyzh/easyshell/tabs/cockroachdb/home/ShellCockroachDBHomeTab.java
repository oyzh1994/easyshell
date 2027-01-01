package cn.oyzh.easyshell.tabs.cockroachdb.home;

import cn.oyzh.fx.plus.gui.svg.glyph.database.CockroachDBSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * cockroachdb主页tab
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellCockroachDBHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "cockroachdb/home/shellCockroachDBHomeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        CockroachDBSVGGlyph graphic = (CockroachDBSVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new CockroachDBSVGGlyph();
            graphic.cursor(Cursor.DEFAULT);
            this.graphic(graphic);
        }
    }

    @Override
    public ShellCockroachDBHomeTabController controller() {
        return (ShellCockroachDBHomeTabController) super.controller();
    }
}
