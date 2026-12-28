package cn.oyzh.easyshell.trees.mqtt.messages;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.MessageSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import javafx.scene.paint.Color;

/**
 * MQTT 消息节点值
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttMessagesTreeItemValue extends RichTreeItemValue {

    /**
     * 构造消息节点值
     *
     * @param item 消息节点
     */
    public ShellMqttMessagesTreeItemValue(ShellMqttMessagesTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellMqttMessagesTreeItem item() {
        return (ShellMqttMessagesTreeItem) super.item();
    }

    @Override
    public String name() {
        return ShellI18nHelper.mqttMessagesTitle();
    }

    @Override
    public Color extraColor() {
        return Color.web("#64748B");
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new MessageSVGGlyph());
            super.graphic().disableTheme();
        }
        return super.graphic();
    }
}