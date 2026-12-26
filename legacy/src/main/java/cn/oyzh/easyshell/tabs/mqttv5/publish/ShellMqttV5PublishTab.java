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

    /**
     * 当前主题
     */
    private String topic;

    @Override
    protected String url() {
        return "/tabs/mqttv5/publish/shellMqttV5PublishTab.fxml";
    }

    @Override
    public String getTabTitle() {
        String name = this.topic == null ? "" : this.topic.trim();
        if (name.isEmpty()) {
            return ShellI18nHelper.mqttv5TabPublish();
        }
        if (name.length() > 24) {
            name = "…" + name.substring(name.length() - 23);
        }
        return ShellI18nHelper.mqttv5TabPublish() + ": " + name;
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
        this.init(client, topic, false);
    }

    /**
     * 初始化
     *
     * @param client      客户端
     * @param topic       预填主题
     * @param topicLocked 是否锁定主题
     */
    public void init(ShellMqttV5Client client, String topic, boolean topicLocked) {
        this.topic = topic == null ? "" : topic.trim();
        this.controller().init(client);
        this.controller().setTopic(this.topic);
        this.controller().setTopicLocked(topicLocked);
        this.flush();
    }

    /**
     * 更新标题中的主题
     *
     * @param topic 主题
     */
    public void updateTitleTopic(String topic) {
        this.topic = topic == null ? "" : topic.trim();
        this.flushTitle();
    }
}