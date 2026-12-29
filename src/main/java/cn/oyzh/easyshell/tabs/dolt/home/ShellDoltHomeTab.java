package cn.oyzh.easyshell.tabs.dolt.home;

import cn.oyzh.fx.plus.gui.svg.glyph.database.DoltSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * Dolt 主页标签页
 *
 * @author oyzh
 * @since 2025-11-10
 */
public class ShellDoltHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "dolt/home/shellDoltHomeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        DoltSVGGlyph graphic = (DoltSVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new DoltSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public ShellDoltHomeTabController controller() {
        return (ShellDoltHomeTabController) super.controller();
    }
}
