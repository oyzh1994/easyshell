package cn.oyzh.easyshell.tabs.hive.home;

import cn.oyzh.fx.plus.gui.svg.glyph.database.HiveSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * Hive 主页标签页
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellHiveHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "hive/home/shellHiveHomeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        HiveSVGGlyph graphic = (HiveSVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new HiveSVGGlyph();
            graphic.cursor(Cursor.DEFAULT);
            this.graphic(graphic);
        }
    }

    @Override
    public ShellHiveHomeTabController controller() {
        return (ShellHiveHomeTabController) super.controller();
    }
}
