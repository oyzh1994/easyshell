package cn.oyzh.easyshell.tabs.mqtt.subscriptions;

import cn.oyzh.easyshell.mqtt.ShellMqttClient;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.llm.ChatSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import javafx.scene.Cursor;
import javafx.scene.paint.Color;

/**
 * MQTT 订阅管理标签页
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttSubscriptionsTab extends RichTab {

    @Override
    protected String url() {
        return "/tabs/mqtt/subscriptions/shellMqttSubscriptionsTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return ShellI18nHelper.mqttTabSubscriptions();
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new ChatSVGGlyph();
            graphic.setColor(Color.web("#7C3AED"));
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public ShellMqttSubscriptionsTabController controller() {
        return (ShellMqttSubscriptionsTabController) super.controller();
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