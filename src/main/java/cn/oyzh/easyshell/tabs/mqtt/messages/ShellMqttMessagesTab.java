package cn.oyzh.easyshell.tabs.mqtt.messages;

import cn.oyzh.easyshell.mqtt.ShellMqttClient;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.MessageSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import javafx.scene.Cursor;
import javafx.scene.paint.Color;

/**
 * MQTT 消息标签页
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttMessagesTab extends RichTab {

    @Override
    protected String url() {
        return "/tabs/mqtt/messages/shellMqttMessagesTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return ShellI18nHelper.mqttMessagesTitle();
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new MessageSVGGlyph();
            graphic.setColor(Color.web("#2563EB"));
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public ShellMqttMessagesTabController controller() {
        return (ShellMqttMessagesTabController) super.controller();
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