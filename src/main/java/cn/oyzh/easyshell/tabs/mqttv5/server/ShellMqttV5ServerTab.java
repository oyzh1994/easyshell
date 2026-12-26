package cn.oyzh.easyshell.tabs.mqttv5.server;

import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.ServerSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * MQTT v5 服务标签页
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
        return I18nHelper.server();
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new ServerSVGGlyph();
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