package cn.oyzh.easyshell.trees.mqttv5.server;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.MonitorSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import javafx.scene.paint.Color;

/**
 * MQTT v5 服务器节点值
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5ServerTreeItemValue extends RichTreeItemValue {

    /**
     * 构造服务器节点值
     *
     * @param item 服务器节点
     */
    public ShellMqttV5ServerTreeItemValue(ShellMqttV5ServerTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellMqttV5ServerTreeItem item() {
        return (ShellMqttV5ServerTreeItem) super.item();
    }

    @Override
    public String name() {
        return ShellI18nHelper.mqttv5ServerTitle();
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