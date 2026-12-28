package cn.oyzh.easyshell.tabs.mqtt;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.mqtt.ShellMqttClient;
import cn.oyzh.easyshell.tabs.ShellConnectTab;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.Cursor;

import java.util.Locale;

/**
 * MQTT连接标签页
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttTab extends ShellConnectTab {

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
        return "/tabs/mqtt/shellMqttTab.fxml";
    }

    @Override
    protected ShellMqttTabController controller() {
        return (ShellMqttTabController) super.controller();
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
    public ShellMqttClient client() {
        return this.controller().getClient();
    }

    /**
     * 创建MQTT连接标签页
     *
     * @param connect 连接
     * @return 连接标签页
     */
    public static ShellMqttTab of(ShellConnect connect) {
        ShellMqttTab tab = new ShellMqttTab();
        tab.init(connect);
        return tab;
    }
}