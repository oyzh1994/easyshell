package cn.oyzh.easyshell.tabs.opengauss.home;

import cn.oyzh.fx.plus.gui.svg.glyph.database.OpenGuassSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * opengauss主页tab
 *
 * @author oyzh
 * @since 2026-11-06
 */
public class ShellOpenGaussHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "opengauss/home/shellOpenGaussHomeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        OpenGuassSVGGlyph graphic = (OpenGuassSVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new OpenGuassSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public ShellOpenGaussHomeTabController controller() {
        return (ShellOpenGaussHomeTabController) super.controller();
    }
}
