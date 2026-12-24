package cn.oyzh.easyshell.tabs.oceanbase.home;

import cn.oyzh.fx.plus.gui.svg.glyph.database.OceanbaseSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * OceanBase 主页标签页
 *
 * @author oyzh
 * @since 2026-10-09
 */
public class ShellOceanbaseHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "oceanbase/home/shellOceanbaseHomeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        OceanbaseSVGGlyph graphic = (OceanbaseSVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new OceanbaseSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public ShellOceanbaseHomeTabController controller() {
        return (ShellOceanbaseHomeTabController) super.controller();
    }
}
