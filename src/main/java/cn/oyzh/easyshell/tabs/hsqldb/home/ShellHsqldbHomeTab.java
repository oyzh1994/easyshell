package cn.oyzh.easyshell.tabs.hsqldb.home;

import cn.oyzh.fx.plus.gui.svg.glyph.database.HSqlDBSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * Hsqldb 主页标签页
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellHsqldbHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "hsqldb/home/shellHsqldbHomeTab.fxml";
    }

    @Override
    public ShellHsqldbHomeTabController controller() {
        return (ShellHsqldbHomeTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new HSqlDBSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

}
