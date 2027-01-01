package cn.oyzh.easyshell.tabs.dragonfly.home;

import cn.oyzh.fx.plus.gui.svg.glyph.protol.DragonflySVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * dragonfly主页标签页
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "dragonfly/home/shellDragonflyHomeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new DragonflySVGGlyph();
            graphic.cursor(Cursor.DEFAULT);
            this.graphic(graphic);
        }
    }

    @Override
    public ShellDragonflyHomeTabController controller() {
        return (ShellDragonflyHomeTabController) super.controller();
    }
}
