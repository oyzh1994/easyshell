package cn.oyzh.easyshell.tabs.mqttv5.server;

import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.MonitorSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import javafx.scene.Cursor;
import javafx.scene.paint.Color;

/**
 * MQTT v5 服务器标签页
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5ServerTab extends RichTab {

    @Override
    protected String url() {
        return "/tabs/mqttv5/server/shellMqttV5ServerTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return ShellI18nHelper.mqttv5TabServer();
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new MonitorSVGGlyph();
            graphic.setColor(Color.web("#16A34A"));
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public ShellMqttV5ServerTabController controller() {
        return (ShellMqttV5ServerTabController) super.controller();
    }

    /**
     * 初始化
     *
     * @param client 客户端
     */
    public void init(ShellMqttV5Client client) {
        this.controller().init(client);
        this.flush();
    }
}