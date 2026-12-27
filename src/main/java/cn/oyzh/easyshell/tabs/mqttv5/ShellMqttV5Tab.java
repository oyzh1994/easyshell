package cn.oyzh.easyshell.tabs.mqttv5;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
import cn.oyzh.easyshell.tabs.ShellConnectTab;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.Cursor;

import java.util.Locale;

/**
 * MQTT v5连接标签页
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5Tab extends ShellConnectTab {

    @Override
    public String getTabTitle() {
        return this.shellConnect().getName() + "(" + this.shellConnect().getType().toUpperCase(Locale.ROOT) + ")";
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = ShellOsTypeComboBox.getGlyph(this.shellConnect().getOsType());
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    protected String url() {
        return "/tabs/mqttv5/shellMqttV5Tab.fxml";
    }

    @Override
    protected ShellMqttV5TabController controller() {
        return (ShellMqttV5TabController) super.controller();
    }

    @Override
    public void init(ShellConnect connect) {
        try {
            this.controller().init(connect);
            super.init(connect);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
    }

    @Override
    public ShellMqttV5Client client() {
        return this.controller().getClient();
    }

    /**
     * 创建MQTT v5连接标签页
     *
     * @param connect 连接
     * @return 连接标签页
     */
    public static ShellMqttV5Tab of(ShellConnect connect) {
        ShellMqttV5Tab tab = new ShellMqttV5Tab();
        tab.init(connect);
        return tab;
    }
}