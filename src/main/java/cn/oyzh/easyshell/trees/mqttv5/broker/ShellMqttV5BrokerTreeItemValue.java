package cn.oyzh.easyshell.trees.mqttv5.broker;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.MonitorSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import javafx.scene.paint.Color;

/**
 * MQTT v5 Broker监控节点值
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5BrokerTreeItemValue extends RichTreeItemValue {

    /**
     * 构造Broker监控节点值
     *
     * @param item Broker监控节点
     */
    public ShellMqttV5BrokerTreeItemValue(ShellMqttV5BrokerTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellMqttV5BrokerTreeItem item() {
        return (ShellMqttV5BrokerTreeItem) super.item();
    }

    @Override
    public String name() {
        return ShellI18nHelper.mqttv5BrokerTitle();
    }

    @Override
    public Color extraColor() {
        return Color.web("#16A34A");
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new MonitorSVGGlyph());
            super.graphic().disableTheme();
        }
        return super.graphic();
    }
}