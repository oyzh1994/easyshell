package cn.oyzh.easyshell.tabs.clickhouse.home;

import cn.oyzh.fx.plus.gui.svg.glyph.database.ClickhouseSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * ClickHouse 主页标签页
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ShellClickhouseHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "clickhouse/home/shellClickhouseHomeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        ClickhouseSVGGlyph graphic = (ClickhouseSVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new ClickhouseSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public ShellClickhouseHomeTabController controller() {
        return (ShellClickhouseHomeTabController) super.controller();
    }
}
