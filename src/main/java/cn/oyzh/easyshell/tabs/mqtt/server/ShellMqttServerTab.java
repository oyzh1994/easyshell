package cn.oyzh.easyshell.tabs.mqtt.server;

import cn.oyzh.easyshell.mqtt.ShellMqttClient;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.ServerSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * MQTT 服务标签页
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttServerTab extends RichTab {

    @Override
    protected String url() {
        return "/tabs/mqtt/server/shellMqttServerTab.fxml";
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
    public ShellMqttServerTabController controller() {
        return (ShellMqttServerTabController) super.controller();
    }

    /**
     * 初始化
     *
     * @param client 客户端
     */
    public void init(ShellMqttClient client) {
        this.controller().init(client);
        this.flush();
    }
}