package cn.oyzh.easyshell.tabs.mqtt.home;

import cn.oyzh.easyshell.mqtt.ShellMqttClient;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.HomeSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * MQTT 连接概览标签页
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttHomeTab extends RichTab {

    @Override
    protected String url() {
        return "/tabs/mqtt/home/shellMqttHomeTab.fxml";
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
    public ShellMqttHomeTabController controller() {
        return (ShellMqttHomeTabController) super.controller();
    }
}