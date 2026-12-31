package cn.oyzh.easyshell.tabs.tdengine.home;

import cn.oyzh.fx.plus.gui.svg.glyph.database.TDengineSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * TDengine 主页标签页
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellTdengineHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "tdengine/home/shellTdengineHomeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        TDengineSVGGlyph graphic = (TDengineSVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new TDengineSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public ShellTdengineHomeTabController controller() {
        return (ShellTdengineHomeTabController) super.controller();
    }
}
