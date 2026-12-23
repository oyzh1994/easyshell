package cn.oyzh.easyshell.tabs.tidb.home;

import cn.oyzh.fx.plus.gui.svg.glyph.database.TidbSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * TiDB 主页标签页
 *
 * @author oyzh
 * @since 2025-11-10
 */
public class ShellTidbHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "tidb/home/shellTidbHomeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        TidbSVGGlyph graphic = (TidbSVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new TidbSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public ShellTidbHomeTabController controller() {
        return (ShellTidbHomeTabController) super.controller();
    }
}
