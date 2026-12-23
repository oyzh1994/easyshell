package cn.oyzh.easyshell.tabs.access.home;

import cn.oyzh.fx.plus.gui.svg.glyph.database.AccessSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * Access 主页标签页。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class ShellAccessHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "access/home/shellAccessHomeTab.fxml";
    }

    @Override
    public ShellAccessHomeTabController controller() {
        return (ShellAccessHomeTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new AccessSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }
}
