package cn.oyzh.easyshell.tabs.tendis.home;

import cn.oyzh.fx.plus.gui.svg.glyph.protol.TendisSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * tendis主页标签页
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTendisHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "tendis/home/shellTendisHomeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new TendisSVGGlyph();
            graphic.cursor(Cursor.DEFAULT);
            this.graphic(graphic);
        }
    }

    @Override
    public ShellTendisHomeTabController controller() {
        return (ShellTendisHomeTabController) super.controller();
    }
}
