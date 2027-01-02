package cn.oyzh.easyshell.tabs.influxdb.home;

import cn.oyzh.fx.plus.gui.svg.glyph.database.InfluxDBSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * InfluxDB 主页标签页。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellInfluxdbHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "influxdb/home/shellInfluxdbHomeTab.fxml";
    }

    @Override
    public ShellInfluxdbHomeTabController controller() {
        return (ShellInfluxdbHomeTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new InfluxDBSVGGlyph();
            graphic.cursor(Cursor.DEFAULT);
            this.graphic(graphic);
        }
    }
}
