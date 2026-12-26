package cn.oyzh.easyshell.tabs.mqttv5.home;

import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.HomeSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * MQTT v5 连接概览标签页
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5HomeTab extends RichTab {

    @Override
    protected String url() {
        return "/tabs/mqttv5/home/shellMqttV5HomeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new HomeSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public ShellMqttV5HomeTabController controller() {
        return (ShellMqttV5HomeTabController) super.controller();
    }
}