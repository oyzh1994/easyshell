package cn.oyzh.easyshell.tabs.mqttv5.publish;

import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.llm.SendSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import javafx.scene.Cursor;
import javafx.scene.paint.Color;

/**
 * MQTT v5 发布消息标签页
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5PublishTab extends RichTab {

    @Override
    protected String url() {
        return "/tabs/mqttv5/publish/shellMqttV5PublishTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return ShellI18nHelper.mqttv5TabPublish();
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new SendSVGGlyph();
            graphic.setColor(Color.web("#D97706"));
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public ShellMqttV5PublishTabController controller() {
        return (ShellMqttV5PublishTabController) super.controller();
    }

    /**
     * 初始化
     *
     * @param client 客户端
     * @param topic  预填主题
     */
    public void init(ShellMqttV5Client client, String topic) {
        this.controller().init(client);
        if (topic != null && !topic.isEmpty()) {
            this.controller().setTopic(topic);
        }
        this.flush();
    }

    /**
     * 设置主题
     *
     * @param topic 主题
     */
    public void setTopic(String topic) {
        if (this.controller() != null) {
            this.controller().setTopic(topic);
        }
    }
}