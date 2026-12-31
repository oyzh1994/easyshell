package cn.oyzh.easyshell.tabs.derby.home;

import cn.oyzh.fx.plus.gui.svg.glyph.database.DerbySVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * Derby 主页标签页
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class ShellDerbyHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "derby/home/shellDerbyHomeTab.fxml";
    }

    @Override
    public ShellDerbyHomeTabController controller() {
        return (ShellDerbyHomeTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new DerbySVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

}
