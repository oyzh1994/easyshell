package cn.oyzh.easyshell.tabs.garnet.home;

import cn.oyzh.fx.plus.gui.svg.glyph.protol.GarnetSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * garnet主页标签页
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellGarnetHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "garnet/home/shellGarnetHomeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new GarnetSVGGlyph();
            graphic.cursor(Cursor.DEFAULT);
            this.graphic(graphic);
        }
    }

    @Override
    public ShellGarnetHomeTabController controller() {
        return (ShellGarnetHomeTabController) super.controller();
    }
}
