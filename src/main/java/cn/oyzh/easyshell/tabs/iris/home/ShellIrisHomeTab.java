package cn.oyzh.easyshell.tabs.iris.home;

import cn.oyzh.fx.plus.gui.svg.glyph.database.IrisSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * iris主页tab
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "iris/home/shellIrisHomeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        IrisSVGGlyph graphic = (IrisSVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new IrisSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public ShellIrisHomeTabController controller() {
        return (ShellIrisHomeTabController) super.controller();
    }
}
