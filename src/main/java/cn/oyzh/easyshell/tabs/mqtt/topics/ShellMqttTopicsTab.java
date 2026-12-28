package cn.oyzh.easyshell.tabs.mqtt.topics;

import cn.oyzh.easyshell.mqtt.ShellMqttClient;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.MessageSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import javafx.scene.Cursor;
import javafx.scene.paint.Color;

/**
 * MQTT 主题列表标签页
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttTopicsTab extends RichTab {

    @Override
    protected String url() {
        return "/tabs/mqtt/topics/shellMqttTopicsTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return ShellI18nHelper.mqttTopicsTitle();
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
    public ShellMqttTopicsTabController controller() {
        return (ShellMqttTopicsTabController) super.controller();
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