package cn.oyzh.easyshell.tabs.mqttv5.subscriptions;

import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.llm.ChatSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import javafx.scene.Cursor;
import javafx.scene.paint.Color;

/**
 * MQTT v5 订阅管理标签页
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5SubscriptionsTab extends RichTab {

    @Override
    protected String url() {
        return "/tabs/mqttv5/subscriptions/shellMqttV5SubscriptionsTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return ShellI18nHelper.mqttv5TabSubscriptions();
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
    public ShellMqttV5SubscriptionsTabController controller() {
        return (ShellMqttV5SubscriptionsTabController) super.controller();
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