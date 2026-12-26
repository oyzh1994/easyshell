package cn.oyzh.easyshell.tabs.mqttv5.topic;

import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5TopicInfo;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.MessageSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import javafx.scene.Cursor;
import javafx.scene.paint.Color;

/**
 * MQTT v5 主题详情标签页
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5TopicTab extends RichTab {

    /**
     * 主题
     */
    private String topic;

    @Override
    protected String url() {
        return "/tabs/mqttv5/topic/shellMqttV5TopicTab.fxml";
    }

    @Override
    public String getTabTitle() {
        String name = this.topic == null ? "" : this.topic;
        if (name.length() > 24) {
            name = "…" + name.substring(name.length() - 23);
        }
        return ShellI18nHelper.mqttv5TabTopic() + ": " + name;
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new MessageSVGGlyph();
            graphic.setColor(Color.web("#7C3AED"));
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public ShellMqttV5TopicTabController controller() {
        return (ShellMqttV5TopicTabController) super.controller();
    }

    /**
     * 获取主题
     *
     * @return 主题
     */
    public String topic() {
        return this.topic;
    }

    /**
     * 初始化
     *
     * @param client 客户端
     * @param topic  主题
     * @param info   主题信息
     */
    public void init(ShellMqttV5Client client, String topic, ShellMqttV5TopicInfo info) {
        this.topic = topic;
        this.controller().init(client, topic);
        this.controller().updateInfo(info);
        this.flush();
    }

    /**
     * 更新主题信息
     *
     * @param info 主题信息
     */
    public void updateInfo(ShellMqttV5TopicInfo info) {
        if (this.controller() != null) {
            this.controller().updateInfo(info);
        }
    }
}