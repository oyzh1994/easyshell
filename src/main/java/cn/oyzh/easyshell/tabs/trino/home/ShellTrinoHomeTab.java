package cn.oyzh.easyshell.tabs.trino.home;

import cn.oyzh.fx.plus.gui.svg.glyph.database.TrinoSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * Trino 主页标签页
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTrinoHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "trino/home/shellTrinoHomeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        TrinoSVGGlyph graphic = (TrinoSVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new TrinoSVGGlyph();
            graphic.cursor(Cursor.DEFAULT);
            this.graphic(graphic);
        }
    }

    @Override
    public ShellTrinoHomeTabController controller() {
        return (ShellTrinoHomeTabController) super.controller();
    }
}
