package cn.oyzh.easyshell.tabs.tdsql.home;

import cn.oyzh.fx.plus.gui.svg.glyph.database.TdsqlSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * TDSQL 主页标签页
 *
 * @author oyzh
 * @since 2025-11-10
 */
public class ShellTdsqlHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "tdsql/home/shellTdsqlHomeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        TdsqlSVGGlyph graphic = (TdsqlSVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new TdsqlSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public ShellTdsqlHomeTabController controller() {
        return (ShellTdsqlHomeTabController) super.controller();
    }
}
